package com.omni.omniagent.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.Map;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /** Session attribute key used to stash the Authentication across STOMP messages. */
    public static final String AUTH_SESSION_KEY = "SPRING_SECURITY_AUTHENTICATION";

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic"); // For AI responses
        config.setApplicationDestinationPrefixes("/app"); // For User prompts
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Plain WebSocket endpoint for @stomp/stompjs
        registry.addEndpoint("/ws-agent").setAllowedOriginPatterns("*");
        // SockJS fallback endpoint
        registry.addEndpoint("/ws-agent").setAllowedOriginPatterns("*").withSockJS();
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor =
                        MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null) {
                    return message;
                }

                StompCommand command = accessor.getCommand();

                if (StompCommand.CONNECT.equals(command)) {
                    // On CONNECT the HTTP session's Authentication is available via accessor.getUser().
                    // Store it in the STOMP session attributes so it survives thread hops.
                    Authentication auth = (Authentication) accessor.getUser();
                    if (auth != null) {
                        Map<String, Object> sessionAttrs = accessor.getSessionAttributes();
                        if (sessionAttrs != null) {
                            sessionAttrs.put(AUTH_SESSION_KEY, auth);
                        }
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    }

                } else if (StompCommand.SEND.equals(command)) {
                    // On SEND the handler runs on a worker thread with an empty SecurityContext.
                    // Restore the Authentication from the STOMP session attributes.
                    Map<String, Object> sessionAttrs = accessor.getSessionAttributes();
                    if (sessionAttrs != null) {
                        Authentication auth = (Authentication) sessionAttrs.get(AUTH_SESSION_KEY);
                        if (auth != null) {
                            SecurityContext ctx = SecurityContextHolder.createEmptyContext();
                            ctx.setAuthentication(auth);
                            SecurityContextHolder.setContext(ctx);
                        }
                    }
                }

                return message;
            }
        });
    }
}
