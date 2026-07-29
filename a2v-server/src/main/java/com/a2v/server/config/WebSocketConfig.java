package com.a2v.server.config;

import com.a2v.server.websocket.AuthHandshakeInterceptor;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker // 启用STOMP代理
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {


    private final AuthHandshakeInterceptor authHandshakeInterceptor;
    public WebSocketConfig(AuthHandshakeInterceptor authHandshakeInterceptor) {
        this.authHandshakeInterceptor = authHandshakeInterceptor;
    }

    // 重写configureMessageBroker方法，配置消息代理，指定消息代理的前缀
    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // 内存消息代理，服务端->客户端 广播消息到前缀为/topic的订阅者
        registry.enableSimpleBroker("/topic");
        // 发送前缀，客户端->服务端 发送消息的前缀
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 注册STOMP端点，允许通过WebSocket访问，指定端点路径为/ws，允许跨域
        registry.addEndpoint("/ws")
            .addInterceptors(authHandshakeInterceptor)
            .setAllowedOriginPatterns("*")
            .withSockJS(); // 启用SockJS，允许通过HTTP访问
    }
}
