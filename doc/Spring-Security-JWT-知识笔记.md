# Spring Security + JWT 知识笔记

## 一、核心概念

### 1.1 Spring Security 是什么

一个**过滤器链（Filter Chain）**，在请求到达 Controller 之前做认证和鉴权。

```
请求 → Filter1 → Filter2 → ... → FilterN → DispatcherServlet → Controller
         ↑___________________________↑
              Security Filter Chain
```

### 1.2 认证 vs 鉴权

|  | 认证（Authentication） | 鉴权（Authorization） |
|---|---|---|
| 问题 | "你是谁？" | "你能干什么？" |
| 时机 | 登录时 | 每次请求 |
| 本项目 | JWT Token 验证 | @PreAuthorize 注解 |
| 失败 | 401 Unauthorized | 403 Forbidden |

### 1.3 Session vs JWT

|  | Session | JWT |
|---|---|---|
| 状态 | 服务端存储 | 无状态，客户端持有 |
| 验证方式 | 查内存/Redis | 验签名 |
| 多服务器 | 需要共享存储 | 任何服务器都能独立验证 |
| 本项目 | ❌ | ✅ |

### 1.4 JWT 结构

```
xxxxx.yyyyy.zzzzz
  ↑      ↑      ↑
Header  Payload  Signature（防篡改核心）

Payload 里存的东西叫 Claims：
  sub  = userId        ← 标准字段：Token 属于谁
  iat  = 签发时间       ← 标准字段
  exp  = 过期时间       ← 标准字段：硬性过期
  role = "EDITOR"      ← 自定义字段
```

---

## 二、6 步接入流程

### 第 1 步：JwtTokenProvider — 签发与验证 Token

**定位**：工具类，封装 JJWT 库的 API。

```
签发: builder → claims → sign → compact
解析: parser → verifyWith → parseSignedClaims → getPayload
```

三个核心方法：

| 方法 | 输入 | 输出 | 用途 |
|---|---|---|---|
| `generateToken(userId, username, role)` | 用户信息 | Token 字符串 | 登录成功时调用 |
| `validateToken(token)` | Token 字符串 | true/false | 每次请求验证 |
| `getUserIdFromToken(token)` | Token 字符串 | userId | 反查用户 |

关键细节：

- `sub` 存 userId（不可变的身份标识）
- `claim` 存 username、role（高频业务数据，放 Token 里省一次数据库查询）
- `signWith` 用 HMAC-SHA256 签名，secret 必须 ≥256 位
- JJWT 0.12.x API：`parser()` 代替 `parserBuilder()`，`verifyWith()` 代替 `setSigningKey()`

```java
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtTokenProvider {

    private String secret;
    private Long expirationMs;

    // 生成 Token：放入 userId + username + role → 签名 → 输出字符串
    public String generateToken(Long userId, String username, String role) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
            .subject(userId.toString())
            .claim("username", username)
            .claim("role", role)
            .issuedAt(now)
            .expiration(expiration)
            .signWith(Keys.hmacShaKeyFor(secret.getBytes()), Jwts.SIG.HS256)
            .compact();
    }

    // 从 Token 取 userId
    public Long getUserIdFromToken(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(Keys.hmacShaKeyFor(secret.getBytes()))
            .build().parseSignedClaims(token).getPayload();
        return Long.parseLong(claims.getSubject());
    }

    // 验证 Token：验签名 + 检查是否过期
    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(Keys.hmacShaKeyFor(secret.getBytes()))
                .build().parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
```

### 第 2 步：UserDetailsServiceImpl — 从数据库查用户

**定位**：适配层，让你的 `user` 表对接 Spring Security。

实现 `UserDetailsService` 接口，唯一方法 `loadUserByUsername`：

1. 调 `userMapper.selectOne` 查用户
2. 不存在 → `throw new UsernameNotFoundException`
3. `enabled = false` → `throw new DisabledException`
4. 返回 `org.springframework.security.core.userdetails.User`

返回的 UserDetails 对象被 `AuthenticationManager` 拿去比对密码。

**为什么需要这个类**：Spring Security 不认识你的数据库。这个类告诉它"去这张表查，密码是这个，角色是这个"。

```java
@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private UserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) {
        User user = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) throw new UsernameNotFoundException(username + "不存在");
        if (!user.getEnabled()) throw new DisabledException("账号已被禁用");

        return new org.springframework.security.core.userdetails.User(
            user.getUsername(),
            user.getPassword(),
            user.getEnabled(), true, true, true,
            List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()))
        );
    }
}
```

### 第 3 步：JwtAuthenticationFilter — 拦截请求验 Token

**定位**：安检门，每个请求进来先过这里。

继承 `OncePerRequestFilter`，保证每个请求只执行一次。

```
1. 从 Authorization header 取 token（去掉 "Bearer " 前缀）
2. token 为空 → 放行 + return
3. token 无效 → 放行 + return
4. token 有效 → 取出 username/role → 构建 Authentication 对象
5. SecurityContextHolder.getContext().setAuthentication(authToken) ← 注册到全局
6. filterChain.doFilter(request, response) ← 放行
```

关键点：

- `new UsernamePasswordAuthenticationToken(主体, null, 权限列表)` — 密码传 null，Token 已验证
- `new SimpleGrantedAuthority("ROLE_" + role)` — **必须加 ROLE_ 前缀**
- 放行后 Controller 里 `SecurityContextHolder` 已经装着当前用户
- token 为空/无效时也必须 `return`，否则继续执行会 NPE

```java
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired private JwtTokenProvider jwtProvider;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain filterChain) {

        String token = getTokenFromRequest(request);

        if (token == null || !jwtProvider.validateToken(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        String username = jwtProvider.getUsernameFromToken(token);
        String role = jwtProvider.getRoleFromToken(token);

        SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + role);
        UsernamePasswordAuthenticationToken authentication =
            new UsernamePasswordAuthenticationToken(username, null, List.of(authority));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }

    private String getTokenFromRequest(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        if (bearer != null && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return null;
    }
}
```

### 第 4 步：SecurityConfig — 总控中心

**定位**：所有安全规则的入口。三个核心 Bean：

| Bean | 用途 |
|---|---|
| `SecurityFilterChain` | 定义过滤链：放行哪些路径、Session 策略、插哪些 Filter |
| `PasswordEncoder` | BCrypt 单向加密，存密码和比对密码都用它 |
| `AuthenticationManager` | 认证调度中心，LoginController 登录时调用 |

```java
@Configuration
@EnableMethodSecurity              // 开启 @PreAuthorize
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())           // JWT 无状态，不需要 CSRF
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/auth/**").permitAll()   // 登录接口放行
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter,
                UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
```

几个设计决策的解释：

| 配置 | 为什么 |
|---|---|
| `csrf.disable()` | JWT 存 Header，第三方网站拿不到 Token，CSRF 攻击不成立 |
| `SessionCreationPolicy.STATELESS` | JWT 无状态，不需要 HttpSession |
| `addFilterBefore(jwtFilter, ...)` | JWT 先执行，装好认证信息后表单登录 Filter 看到已认证直接跳过 |

### 第 5 步：LoginController — 登录接口

**定位**：唯一放行的接口，负责认证 + 签发 Token。

```
POST /auth/login { username, password }
  ├→ authenticationManager.authenticate(token)    // Spring Security 校验密码
  │     └→ UserDetailsServiceImpl.loadUserByUsername()
  │     └→ BCryptPasswordEncoder.matches()         // 密码匹配
  ├→ userMapper.selectOne(username)               // 查 userId
  ├→ jwtProvider.generateToken(userId, username, role)  // 签发 Token
  └→ 返回 { token, username, realName, role }
```

```java
@RestController
@RequestMapping("/auth")
public class LoginController {

    @Autowired
    private LoginService loginService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(
            @Validated @RequestBody LoginDTO loginDTO) {
        return Result.success(loginService.login(
            loginDTO.getUsername(), loginDTO.getPassword()));
    }
}
```

```java
// LoginServiceImpl
public Map<String, Object> login(String username, String password) {
    // 1. 认证（内部调 UserDetailsServiceImpl + 比对密码）
    authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(username, password));

    // 2. 查 userId 和 role
    User user = userMapper.selectOne(
        new LambdaQueryWrapper<User>().eq(User::getUsername, username));

    // 3. 签发 Token
    String token = jwtProvider.generateToken(
        (long) user.getId(), user.getUsername(), user.getRole());

    // 4. 返回
    Map<String, Object> result = new HashMap<>();
    result.put("token", token);
    result.put("username", user.getUsername());
    result.put("realName", user.getRealName());
    result.put("role", user.getRole());
    return result;
}
```

### 第 6 步：Controller 加 @PreAuthorize

| 注解 | 效果 |
|---|---|
| `@PreAuthorize("hasRole('EDITOR')")` | 只有 ROLE_EDITOR 可以 |
| `@PreAuthorize("hasAnyRole('EDITOR','VIEWER')")` | 两个角色均可 |
| 不加注解 | 只要认证通过就能访问 |

`hasRole('EDITOR')` 内部查找的是 `ROLE_EDITOR`（Spring Security 自动加 `ROLE_` 前缀）。

```java
@RestController
@RequestMapping("/user")
public class UserController {

    @PreAuthorize("hasRole('EDITOR')")                    // 编辑/管理员可操作
    @PostMapping("/add")
    public Result<Boolean> add(@Validated @RequestBody UserDTO userDTO) { ... }

    @PreAuthorize("hasRole('EDITOR')")
    @PostMapping("/update/{id}")
    public Result<Boolean> update(...) { ... }

    @PreAuthorize("hasAnyRole('EDITOR','VIEWER')")        // 所有角色可查看
    @PostMapping("/list")
    public Result<Page<User>> list(...) { ... }

    @PreAuthorize("hasRole('EDITOR')")
    @DeleteMapping("/delete/{id}")
    public Result<Boolean> delete(@PathVariable Long id) { ... }
}
```

---

## 三、请求全链路

```
没有 Token 的请求：
  请求 → JwtAuthenticationFilter(跳过) → SecurityConfig(未认证) → 401

登录请求 POST /auth/login：
  请求 → SecurityConfig(permitAll,放行) → LoginController
  → authenticate → loadUserByUsername → 密码匹配
  → generateToken → 返回 { token: "..." }

有 Token 的请求 GET /user/list：
  请求 → JwtAuthenticationFilter(验Token,装填SecurityContext)
  → SecurityConfig(已认证,放行) → @PreAuthorize(角色匹配)
  → Controller.list() → 返回数据

有 Token 但权限不够 DELETE /user/delete/3 (VIEWER)：
  请求 → JwtAuthenticationFilter(验Token,装填ROLE_VIEWER)
  → @PreAuthorize(hasRole('EDITOR')) → VIEWER 不匹配
  → 403 Forbidden
```

---

## 四、常见问题

### Q1：`hasRole('EDITOR')` 为什么不起作用

存入角色时**必须加 `ROLE_` 前缀**：

```java
new SimpleGrantedAuthority("ROLE_" + role);  // ✅ 正确
new SimpleGrantedAuthority(role);            // ❌ 匹配不上
```

`hasRole('EDITOR')` 内部自动加前缀，查找的就是 `ROLE_EDITOR`。

### Q2：Token 过期后会发生什么

`validateToken` 返回 false → Filter 放行（SecurityContext 为空）→ 后续 `SecurityConfig` 发现未认证 → 返回 401。前端收到 401 后应跳转登录页。

### Q3：为什么要 `csrf().disable()`

CSRF 攻击的原理：用户登录了网站 A，浏览器自动携带 A 的 Cookie 去访问恶意网站 B，B 利用 Cookie 冒充用户发请求到 A。JWT 存 Header 里而非 Cookie，第三方网站拿不到 Token，CSRF 攻击不成立。禁用它没有安全隐患。

### Q4：为什么是 `STATELESS`

JWT 自身无状态，每个请求独立携带完整认证信息。不使用 HttpSession，服务端重启不影响已登录用户，多台服务器无需共享 Session。

### Q5：`UsernamePasswordAuthenticationToken` 三个参数的含义

| 参数 | 含义 | 本项目传值 |
|---|---|---|
| `principal` | 当前用户标识 | `username` |
| `credentials` | 密码凭证 | `null`（Token 已验证，不需要） |
| `authorities` | 权限列表 | `[ROLE_EDITOR]` |

### Q6：Token 里能放密码吗

绝对不能。Token 的 Header + Payload 是 base64 编码，**任何人都能解码看到内容**。签名只能防篡改，不能防读取。只能放非敏感信息。

### Q7：JWT 签名密钥怎么设置

`application.yaml` 配置：

```yaml
jwt:
  secret: ${JWT_SECRET}          # 生产环境通过环境变量注入
  expiration-ms: 86400000        # 24 小时
```

开发环境本地可以写死一个测试值（≥256 位 = 32 字节）：

```yaml
jwt:
  secret: a2v-dev-secret-key-2024-at-least-32-chars!!
```

---

## 五、本项目文件清单

```
a2v-server/src/main/java/com/a2v/server/
├── security/
│   ├── JwtTokenProvider.java          ← 第1步：签发 + 验证
│   ├── UserDetailsServiceImpl.java    ← 第2步：查数据库
│   └── JwtAuthenticationFilter.java   ← 第3步：请求拦截
├── config/
│   └── SecurityConfig.java            ← 第4步：总控
├── controller/
│   ├── LoginController.java           ← 第5步：登录
│   └── UserController.java            ← 第6步：@PreAuthorize
├── service/
│   ├── LoginService.java
│   └── impl/
│       ├── LoginServiceImpl.java
│       └── UserServiceImpl.java
└── mapper/
    └── UserMapper.java

a2v-common/src/main/java/com/a2v/common/
└── dto/
    ├── LoginDTO.java                   ← { username, password }
    └── UserDTO.java                    ← { username, password, realName, role, enabled }
```

---

## 六、技术栈版本

| 组件 | 版本 | 备注 |
|---|---|---|
| Spring Boot | 3.4.3 | |
| Spring Security | 6.4.3 | 随 Boot 版本自动管理 |
| JJWT | 0.12.6 | API 与旧版不同，无 `parserBuilder()` |
| MyBatis-Plus | 3.5.9 | 所有模块版本必须一致 |
| MySQL | 8.0+ | |
| JDK | 17 | |
