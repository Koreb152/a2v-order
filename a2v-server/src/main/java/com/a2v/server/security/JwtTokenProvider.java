package com.a2v.server.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * 签发与验证Token
 */
@Data
@Component
@ConfigurationProperties(prefix = "jwt") //通过前缀将环境变量注入到变量
public class JwtTokenProvider {
    //配置密钥
    private String secret;
    //token有效期
    private Long expirationMs;

    /**
     * 生成Token
     *
     * @param userId   用户Id
     * @param username 用户名
     * @param role     用户权限
     * @return Token字符串
     */
    public String generateToken(Long userId, String username, String role) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
            .subject(userId.toString()) //
            .claim("username", username) //存入claims
            .claim("role", role) //存入claims
            .issuedAt(now) //签发时间
            .expiration(expiration) //结束时间
            .signWith(Keys.hmacShaKeyFor(secret.getBytes()), Jwts.SIG.HS256)
            .compact();
    }

    /**
     * 从token中提取userId
     *
     * @param token 传入token
     * @return userId
     */
    public Long getUserIdFromToken(String token) {
        // 1.解析token，拿到claims
        Claims claims = Jwts.parser() //创建解析器
            .verifyWith(Keys.hmacShaKeyFor(secret.getBytes())) //确定密钥
            .build() //构建解析器
            .parseSignedClaims(token)  //验证之前确定的密钥验证token
            .getPayload(); //获取内容数据

        // 2.从subject上取出userId字符串，转为Long
        return Long.parseLong(claims.getSubject());
    }

    /**
     *
     * @param token token
     * @return Username
     */
    public String getUsernameFromToken(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(Keys.hmacShaKeyFor(secret.getBytes()))
            .build()
            .parseSignedClaims(token)
            .getPayload();

        return claims.get("username").toString();
    }

    /**
     *
     * @param token token
     * @return Role
     */
    public String getRoleFromToken(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(Keys.hmacShaKeyFor(secret.getBytes()))
            .build()
            .parseSignedClaims(token)
            .getPayload();

        return claims.get("role").toString();
    }

    /**
     * 检查token是否有效
     *
     * @param token 传入token
     * @return 是否有效
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser() //创建解析器
                .verifyWith(Keys.hmacShaKeyFor(secret.getBytes())) //设置验证密钥（记住这个密钥，等下解析要用）
                .build() //构建解析器
                .parseSignedClaims(token); //用之前确定的密钥验证token
            return true; //没有抛出异常->有效
        } catch (Exception e) {
            return false; //抛出异常->过期或伪造
        }
    }


}
