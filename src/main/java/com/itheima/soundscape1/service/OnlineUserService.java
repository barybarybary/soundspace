package com.itheima.soundscape1.service;

import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@Slf4j
public class OnlineUserService {

    // 存储在线用户信息：key=userId, value=连接时间
    private final Map<Long, LocalDateTime> onlineUsers = new ConcurrentHashMap<>();

    // 存储用户会话信息：key=userId, value=WebSocket session IDs
    private final Map<Long, Set<String>> userSessions = new ConcurrentHashMap<>();

    // 状态变化监听器
    private final List<OnlineStatusChangeListener> listeners = new CopyOnWriteArrayList<>();

    /**
     * 用户连接上线
     */
    public void userConnected(Long userId, String sessionId) {
        try {
            boolean wasOnline = isUserOnline(userId);

            onlineUsers.put(userId, LocalDateTime.now());

            // 添加会话ID
            userSessions.computeIfAbsent(userId, k -> new HashSet<>()).add(sessionId);

            log.info("用户上线: userId={}, sessionId={}, 在线用户数={}, 之前状态={}",
                    userId, sessionId, onlineUsers.size(), wasOnline ? "在线" : "离线");

            // 如果之前不在线，通知状态变化
            if (!wasOnline) {
                notifyStatusChange(userId, true);
            }
        } catch (Exception e) {
            log.error("用户连接处理失败", e);
        }
    }

    /**
     * 用户断线离线（通过sessionId）
     */
    public void userDisconnected(String sessionId) {
        try {
            Long userId = null;

            // 查找该sessionId对应的用户
            for (Map.Entry<Long, Set<String>> entry : userSessions.entrySet()) {
                if (entry.getValue().contains(sessionId)) {
                    userId = entry.getKey();
                    break;
                }
            }

            if (userId != null) {
                userDisconnected(userId, sessionId);
            } else {
                log.warn("未找到sessionId对应的用户: sessionId={}", sessionId);
            }
        } catch (Exception e) {
            log.error("通过sessionId断开用户失败", e);
        }
    }

    /**
     * 用户断线离线（通过userId和sessionId）
     */
    public void userDisconnected(Long userId, String sessionId) {
        try {
            // 移除会话ID
            Set<String> sessions = userSessions.get(userId);
            if (sessions != null) {
                sessions.remove(sessionId);

                // 如果用户没有其他会话，则从在线列表移除
                if (sessions.isEmpty()) {
                    boolean wasRemoved = onlineUsers.remove(userId) != null;
                    userSessions.remove(userId);

                    if (wasRemoved) {
                        log.info("用户离线: userId={}, 在线用户数={}", userId, onlineUsers.size());
                        // 通知状态变化
                        notifyStatusChange(userId, false);
                    }
                } else {
                    log.info("用户部分会话断开: userId={}, 剩余会话数={}",
                            userId, sessions.size());
                }
            }
        } catch (Exception e) {
            log.error("用户断开连接处理失败", e);
        }
    }

    /**
     * 检查用户是否在线
     */
    public boolean isUserOnline(Long userId) {
        return onlineUsers.containsKey(userId);
    }

    /**
     * 获取用户最后在线时间
     */
    public LocalDateTime getLastOnlineTime(Long userId) {
        return onlineUsers.get(userId);
    }

    /**
     * 获取所有在线用户ID
     */
    public Set<Long> getAllOnlineUsers() {
        return new HashSet<>(onlineUsers.keySet());
    }

    /**
     * 获取在线用户数量
     */
    public int getOnlineCount() {
        return onlineUsers.size();
    }

    /**
     * 清理过期用户（长时间无活动的用户）
     */
    public void cleanupInactiveUsers(int timeoutMinutes) {
        try {
            LocalDateTime timeoutThreshold = LocalDateTime.now().minusMinutes(timeoutMinutes);
            int beforeSize = onlineUsers.size();

            Set<Long> usersToRemove = new HashSet<>();

            for (Map.Entry<Long, LocalDateTime> entry : onlineUsers.entrySet()) {
                if (entry.getValue().isBefore(timeoutThreshold)) {
                    usersToRemove.add(entry.getKey());
                }
            }

            for (Long userId : usersToRemove) {
                onlineUsers.remove(userId);
                userSessions.remove(userId);
                notifyStatusChange(userId, false);
            }

            int removedCount = usersToRemove.size();
            if (removedCount > 0) {
                log.info("清理了 {} 个不活跃用户", removedCount);
            }
        } catch (Exception e) {
            log.error("清理不活跃用户失败", e);
        }
    }

    /**
     * 通知状态变化
     */
    private void notifyStatusChange(Long userId, boolean isOnline) {
        for (OnlineStatusChangeListener listener : listeners) {
            try {
                listener.onStatusChange(userId, isOnline);
            } catch (Exception e) {
                log.error("状态变化通知失败", e);
            }
        }
    }

    /**
     * 添加状态变化监听器
     */
    public void addStatusChangeListener(OnlineStatusChangeListener listener) {
        listeners.add(listener);
    }

    /**
     * 移除状态变化监听器
     */
    public void removeStatusChangeListener(OnlineStatusChangeListener listener) {
        listeners.remove(listener);
    }

    /**
     * 状态变化监听器接口
     */
    public interface OnlineStatusChangeListener {
        void onStatusChange(Long userId, boolean isOnline);
    }
}