package com.a2v.server.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Slf4j

/**
 * 将传入的Token翻译成Spring Security认识的身份对象，然后放行。
 * 当请求到Controller层时，安全上下文装着当前用户是谁了
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {//OncePerRequestFilter保证每个请求只执行一次
    @Autowired
    private JwtTokenProvider jwtTokenProvider; //Token生成与解析
    @Autowired
    private UserDetailsServiceImpl userDetailsService; //将要管理的用户存入


    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String token = getTokenFromRequest(request);
        // 兜底：也尝试从 URL 参数取（方便 Knife4j 等工具调试）
        if (token == null) {
            token = request.getParameter("token");
        }
        if (token == null) {
            log.debug("JWT 过滤: 无 Token, path={}", path);
            filterChain.doFilter(request, response);
            return;
        }
        if (!jwtTokenProvider.validateToken(token)) {
            log.warn("JWT 过滤: Token 校验失败, path={}, token={}...", path,
                    token.length() > 20 ? token.substring(0, 20) : token);
            filterChain.doFilter(request, response);
            return;
        }
        String username = jwtTokenProvider.getUsernameFromToken(token);
        String role = jwtTokenProvider.getRoleFromToken(token);
        log.debug("JWT 过滤: Token 有效, username={}, role={}, path={}", username, role, path);

        SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + role);
        UsernamePasswordAuthenticationToken authenticationToken =
            new UsernamePasswordAuthenticationToken(username, null, List.of(authority));
        SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        filterChain.doFilter(request, response);
    }

    private String getTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7); //去除Bearer前缀
        }
        return null;
    }
}
