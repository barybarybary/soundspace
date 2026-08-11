package com.itheima.soundscape1.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import javax.servlet.http.HttpSession;
import java.util.Map;

@Component
@Slf4j
public class WebSocketAuthInterceptor implements HandshakeInterceptor {

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {

        if (request instanceof ServletServerHttpRequest) {
            ServletServerHttpRequest servletRequest = (ServletServerHttpRequest) request;

            String userIdStr = servletRequest.getServletRequest().getParameter("userId");
            String token = servletRequest.getServletRequest().getParameter("token");

            // 从header尝试获取
            if (userIdStr == null) {
                userIdStr = servletRequest.getServletRequest().getHeader("X-User-Id");
            }

            log.debug("WebSocket连接请求参数: userId={}, token={}, URL={}",
                    userIdStr, token, servletRequest.getURI());

            if (userIdStr != null && !userIdStr.isEmpty()) {
                try {
                    Long userId = Long.parseLong(userIdStr);

                    if (token == null || token.isEmpty()) {
                        log.warn("WebSocket连接未提供Token，用户ID: {}", userId);

                        if (isDevelopmentEnvironment()) {
                            log.warn("开发环境：允许空Token连接，用户ID: {}", userId);
                            token = "development_token";
                        } else {
                            return false;
                        }
                    }

                    if (!isValidToken(userId, token)) {
                        log.warn("WebSocket连接Token无效，用户ID: {}, Token: {}", userId, token);

                        if (isDevelopmentEnvironment() &&
                                ("test".equals(token) || "development_token".equals(token))) {
                            log.warn("开发环境：允许测试Token，用户ID: {}", userId);
                        } else {
                            return false;
                        }
                    }

                    if (!isValidUserId(userId)) {
                        log.warn("WebSocket连接用户ID无效: {}", userId);
                        return false;
                    }

                    // 关键修改：将用户ID同时存储在attributes和headers中
                    attributes.put("userId", userId);
                    attributes.put("token", token);

                    // 设置自定义header，确保WebSocketEventListener能获取到
                    response.getHeaders().add("X-User-Id", userIdStr);
                    response.getHeaders().add("X-Username", "用户" + userId);

                    log.info("WebSocket连接建立成功，用户ID: {}", userId);
                    return true;

                } catch (NumberFormatException e) {
                    log.error("WebSocket连接提供非法的用户ID格式: {}", userIdStr, e);
                    return false;
                } catch (Exception e) {
                    log.error("WebSocket连接验证过程中发生错误", e);
                    return false;
                }
            } else {
                HttpSession session = (HttpSession) servletRequest.getServletRequest().getSession(false);
                if (session != null) {
                    Object sessionUserId = session.getAttribute("userId");
                    if (sessionUserId != null) {
                        try {
                            Long userId = Long.parseLong(sessionUserId.toString());
                            log.info("从Session获取用户ID: {}", userId);

                            attributes.put("userId", userId);
                            attributes.put("token", "session_token");

                            // 设置自定义header
                            response.getHeaders().add("X-User-Id", userId.toString());
                            response.getHeaders().add("X-Username", "用户" + userId);

                            return true;
                        } catch (NumberFormatException e) {
                            log.error("Session中的用户ID格式非法: {}", sessionUserId, e);
                        }
                    }
                }

                log.warn("WebSocket连接未提供用户ID");
                return false;
            }
        }

        log.error("WebSocket请求不是ServletServerHttpRequest类型");
        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        if (exception == null) {
            log.debug("WebSocket握手成功");
        } else {
            log.error("WebSocket握手失败", exception);
        }
    }

    private boolean isValidToken(Long userId, String token) {
        return "valid_token_placeholder".equals(token) ||
                "test".equals(token) ||
                "development_token".equals(token) ||
                (token != null && token.startsWith("eyJ"));
    }

    private boolean isValidUserId(Long userId) {
        return userId != null && userId > 0;
    }

    private boolean isDevelopmentEnvironment() {
        String activeProfile = System.getProperty("spring.profiles.active");
        return "dev".equalsIgnoreCase(activeProfile) ||
                "development".equalsIgnoreCase(activeProfile) ||
                activeProfile == null;
    }
}