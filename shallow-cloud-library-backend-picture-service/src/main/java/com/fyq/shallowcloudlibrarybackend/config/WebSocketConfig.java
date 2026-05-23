package com.fyq.shallowcloudlibrarybackend.config;

import com.fyq.shallowcloudlibrarybackend.websocket.PictureEditHandler;
import com.fyq.shallowcloudlibrarybackend.websocket.WsHandshakeInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;

/**
 * WebSocket 配置
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private static final int MAX_IMAGE_MESSAGE_SIZE = 10 * 1024 * 1024;

    private final PictureEditHandler pictureEditHandler;

    private final WsHandshakeInterceptor wsHandshakeInterceptor;

    public WebSocketConfig(PictureEditHandler pictureEditHandler, WsHandshakeInterceptor wsHandshakeInterceptor) {
        this.pictureEditHandler = pictureEditHandler;
        this.wsHandshakeInterceptor = wsHandshakeInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(pictureEditHandler, "/ws/picture/edit")
                .addInterceptors(wsHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }

    @Bean
    public ServletServerContainerFactoryBean webSocketContainer() {
        ServletServerContainerFactoryBean container = new ServletServerContainerFactoryBean();
        container.setMaxTextMessageBufferSize(MAX_IMAGE_MESSAGE_SIZE);
        container.setMaxBinaryMessageBufferSize(MAX_IMAGE_MESSAGE_SIZE);
        return container;
    }
}
