package com.itheima.soundscape1.config;

import com.itheima.soundscape1.service.OnlineUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

import java.time.LocalDateTime;
import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketEventListener {

    private final OnlineUserService onlineUserService;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 应用启动完成后初始化
     */
    @EventListener(ApplicationReadyEvent.class)
    public void initAfterStartup() {
        // 注册状态变化监听器
        onlineUserService.addStatusChangeListener(new OnlineUserService.OnlineStatusChangeListener() {
            @Override
            public void onStatusChange(Long userId, boolean isOnline) {
                // 当用户状态变化时，立即广播给所有在线用户
                if (isOnline) {
                    broadcastUserOnline(userId, "用户" + userId);
                } else {
                    broadcastUserOffline(userId);
                }
            }
        });

        log.info("WebSocket事件监听器初始化完成");
    }

    /**
     * 处理WebSocket连接事件
     */
    @EventListener
    public void handleWebSocketConnect(SessionConnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());

        // 尝试从多个来源获取用户ID
        String userIdStr = null;
        String username = null;

        // 1. 从STOMP header中获取
        List<String> userIdHeaders = headerAccessor.getNativeHeader("userId");
        if (userIdHeaders != null && !userIdHeaders.isEmpty()) {
            userIdStr = userIdHeaders.get(0);
        }

        // 2. 从自定义header中获取
        if (userIdStr == null) {
            List<String> customUserIdHeaders = headerAccessor.getNativeHeader("X-User-Id");
            if (customUserIdHeaders != null && !customUserIdHeaders.isEmpty()) {
                userIdStr = customUserIdHeaders.get(0);
            }
        }

        // 3. 从session attributes中获取
        if (userIdStr == null) {
            Map<String, Object> sessionAttributes = headerAccessor.getSessionAttributes();
            if (sessionAttributes != null) {
                Object userIdObj = sessionAttributes.get("userId");
                if (userIdObj != null) {
                    userIdStr = userIdObj.toString();
                }
            }
        }

        // 获取用户名
        List<String> usernameHeaders = headerAccessor.getNativeHeader("username");
        if (usernameHeaders != null && !usernameHeaders.isEmpty()) {
            username = usernameHeaders.get(0);
        }

        if (username == null) {
            List<String> customUsernameHeaders = headerAccessor.getNativeHeader("X-Username");
            if (customUsernameHeaders != null && !customUsernameHeaders.isEmpty()) {
                username = customUsernameHeaders.get(0);
            }
        }

        String sessionId = headerAccessor.getSessionId();

        if (userIdStr != null && sessionId != null) {
            try {
                Long userId = Long.parseLong(userIdStr);

                // 记录用户连接
                onlineUserService.userConnected(userId, sessionId);

                // 广播用户上线通知
                broadcastUserOnline(userId, username);

                // 发送当前在线用户列表给新连接的用户
                sendOnlineUsersToUser(userId);

                log.info("WebSocket连接建立: userId={}, username={}, sessionId={}, 在线用户数={}",
                        userId, username, sessionId, onlineUserService.getOnlineCount());
            } catch (NumberFormatException e) {
                log.error("无效的用户ID格式: {}", userIdStr);
            }
        } else {
            log.warn("连接事件缺少用户ID或会话ID, userIdStr={}, sessionId={}", userIdStr, sessionId);
        }
    }

    /**
     * 处理WebSocket断开事件
     */
    @EventListener
    public void handleWebSocketDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();

        log.info("WebSocket连接断开: sessionId={}", sessionId);

        if (sessionId != null) {
            // 从在线用户中查找并移除该会话
            onlineUserService.userDisconnected(sessionId);
        }
    }

    /**
     * 处理订阅事件（可选，用于调试）
     */
    @EventListener
    public void handleSubscribeEvent(SessionSubscribeEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String destination = headerAccessor.getDestination();
        String sessionId = headerAccessor.getSessionId();

        log.debug("用户订阅频道: sessionId={}, destination={}",
                sessionId, destination);
    }

    /**
     * 广播用户上线通知
     */
    private void broadcastUserOnline(Long userId, String username) {
        Map<String, Object> onlineNotification = new HashMap<>();
        onlineNotification.put("type", "USER_ONLINE");
        onlineNotification.put("userId", userId);
        onlineNotification.put("username", username != null ? username : "用户" + userId);
        onlineNotification.put("timestamp", LocalDateTime.now());
        onlineNotification.put("onlineCount", onlineUserService.getOnlineCount());

        // 广播给所有订阅了在线状态主题的用户
        messagingTemplate.convertAndSend("/topic/online.users", onlineNotification);

        log.info("广播用户上线通知: userId={}, username={}, 在线用户数={}",
                userId, username, onlineUserService.getOnlineCount());
    }

    /**
     * 广播用户离线通知
     */
    private void broadcastUserOffline(Long userId) {
        Map<String, Object> offlineNotification = new HashMap<>();
        offlineNotification.put("type", "USER_OFFLINE");
        offlineNotification.put("userId", userId);
        offlineNotification.put("timestamp", LocalDateTime.now());
        offlineNotification.put("onlineCount", onlineUserService.getOnlineCount());

        messagingTemplate.convertAndSend("/topic/online.users", offlineNotification);

        log.info("广播用户离线通知: userId={}, 在线用户数={}",
                userId, onlineUserService.getOnlineCount());
    }

    /**
     * 发送当前在线用户列表给指定用户
     */
    private void sendOnlineUsersToUser(Long userId) {
        try {
            Set<Long> onlineUsers = onlineUserService.getAllOnlineUsers();

            Map<String, Object> onlineList = new HashMap<>();
            onlineList.put("type", "ONLINE_USERS_LIST");
            onlineList.put("onlineUsers", onlineUsers);
            onlineList.put("count", onlineUsers.size());
            onlineList.put("timestamp", LocalDateTime.now());

            // 发送给特定用户
            String userDestination = String.format("/user/%s/queue/updates", userId);
            messagingTemplate.convertAndSend(userDestination, onlineList);

            log.debug("发送在线用户列表给用户 {}: {} 个在线用户", userId, onlineUsers.size());
        } catch (Exception e) {
            log.error("发送在线用户列表失败", e);
        }
    }

    /**
     * 获取在线用户数量（用于健康检查等）
     */
    public int getCurrentOnlineCount() {
        return onlineUserService.getOnlineCount();
    }
}