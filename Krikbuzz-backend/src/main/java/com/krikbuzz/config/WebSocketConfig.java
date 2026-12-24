package com.krikbuzz.config;

import com.krikbuzz.component.MatchSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Turns on plain WebSocket (not STOMP) at /ws.
 * Fans connect with: ws://host/ws?matchId=demo&since=40   (no token needed, watching is public)
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final MatchSocketHandler matchSocketHandler;

    public WebSocketConfig(MatchSocketHandler matchSocketHandler) {
        this.matchSocketHandler = matchSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // "*": any website may open the socket. It only sends public match data, so this is safe.
        registry.addHandler(matchSocketHandler, "/ws").setAllowedOriginPatterns("*");
    }
}
