package com.fyq.shallowcloudlibrarybackend.config;

import com.fyq.shallowcloudlibrarybackend.websocket.PictureEditHandler;
import com.fyq.shallowcloudlibrarybackend.websocket.WsHandshakeInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket 配置
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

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
}
