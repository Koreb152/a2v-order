package com.a2v.server.websocket;


import com.a2v.server.security.JwtTokenProvider;
import io.micrometer.common.lang.Nullable;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
public class AuthHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtTokenProvider jwtTokenProvider;

    // 构造器注入
    public AuthHandshakeInterceptor(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }


    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        // 1.从query string中获取token参数 (SockJS不支持自定义header)
        String token = null;
        if (request instanceof ServletServerHttpRequest) {
            token = ((ServletServerHttpRequest) request).getServletRequest().getParameter("token");
        }
        // 2.用jwtTokenProvider验证token
        if (token != null && jwtTokenProvider.validateToken(token)) {
            // 3.有效->把userId添加到attributes中，返回true
            attributes.put("userId", jwtTokenProvider.getUserIdFromToken(token));
            return true;
        }
        // 4.无效->返回false拒绝连接
        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, @Nullable Exception exception) {

    }
}
