package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.ChatMessageDTO;
import com.itheima.soundscape1.entry.ChatConversation;
import com.itheima.soundscape1.entry.User;
import com.itheima.soundscape1.service.ChatService;
import com.itheima.soundscape1.service.FollowService;
import com.itheima.soundscape1.service.OnlineUserService;
import com.itheima.soundscape1.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final OnlineUserService onlineUserService;
    private final UserService userService;
    private final FollowService followService;   // 新增注入

    /**
     * 获取用户的对话列表
     */
    @GetMapping("/conversations")
    public ResponseEntity<Map<String, Object>> getConversations(@RequestParam Long userId) {
        List<ChatConversation> conversations = chatService.getUserConversations(userId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("conversations", conversations);
        response.put("count", conversations.size());

        return ResponseEntity.ok(response);
    }

    /**
     * 获取对话历史
     */
    @GetMapping("/history")
    public ResponseEntity<Map<String, Object>> getChatHistory(
            @RequestParam Long user1Id,
            @RequestParam Long user2Id,
            @RequestParam Long currentUserId) {

        List<ChatMessageDTO> messages = chatService.getConversationHistory(
                user1Id, user2Id, currentUserId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("messages", messages);
        response.put("count", messages.size());

        return ResponseEntity.ok(response);
    }

    /**
     * 获取未读消息数量
     */
    @GetMapping("/unread/count")
    public ResponseEntity<Map<String, Object>> getUnreadCount(@RequestParam Long userId) {
        Long count = chatService.getUnreadMessageCount(userId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("unreadCount", count);

        return ResponseEntity.ok(response);
    }

    /**
     * 获取与特定用户的未读消息数量
     */
    @GetMapping("/unread/from")
    public ResponseEntity<Map<String, Object>> getUnreadFromUser(
            @RequestParam Long receiverId,
            @RequestParam Long senderId) {

        Long count = chatService.getUnreadMessageCountFromUser(receiverId, senderId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("unreadCount", count);

        return ResponseEntity.ok(response);
    }

    /**
     * 标记消息为已读（HTTP API）
     */
    @PostMapping("/mark-read")
    public ResponseEntity<Map<String, Object>> markMessagesAsRead(
            @RequestParam Long receiverId,
            @RequestParam Long senderId) {

        chatService.markMessagesAsRead(receiverId, senderId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "消息已标记为已读");
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(response);
    }

    /**
     * 清除对话历史
     */
    @DeleteMapping("/clear")
    public ResponseEntity<Map<String, Object>> clearConversation(
            @RequestParam Long user1Id,
            @RequestParam Long user2Id,
            @RequestParam Long currentUserId) {

        chatService.clearConversation(user1Id, user2Id, currentUserId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "对话历史已清除");
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(response);
    }

    /**
     * 发送消息（HTTP API，备用）
     */
    @PostMapping("/send")
    public ResponseEntity<Map<String, Object>> sendMessage(@RequestBody ChatMessageDTO chatMessage) {
        try {
            chatService.saveMessage(chatMessage);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "消息发送成功");
            response.put("timestamp", LocalDateTime.now());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "消息发送失败: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());

            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 删除消息
     */
    @DeleteMapping("/message/{messageId}")
    public ResponseEntity<Map<String, Object>> deleteMessage(
            @PathVariable Long messageId,
            @RequestParam Long userId) {

        chatService.deleteMessage(messageId, userId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "消息已删除");
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(response);
    }

    /**
     * 获取最近的消息（用于同步）
     */
    @GetMapping("/recent")
    public ResponseEntity<Map<String, Object>> getRecentMessages(
            @RequestParam Long userId,
            @RequestParam(required = false) String afterTime) {

        LocalDateTime after = afterTime != null ?
                LocalDateTime.parse(afterTime) : LocalDateTime.now().minusHours(24);

        List<ChatMessageDTO> messages = chatService.getRecentMessages(userId, after);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("messages", messages);
        response.put("count", messages.size());
        response.put("afterTime", after);

        return ResponseEntity.ok(response);
    }

    /**
     * 创建或获取对话
     */
    @PostMapping("/conversation")
    public ResponseEntity<Map<String, Object>> createOrGetConversation(
            @RequestParam Long user1Id,
            @RequestParam Long user2Id) {

        ChatConversation conversation = chatService.getOrCreateConversation(user1Id, user2Id);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("conversation", conversation);

        return ResponseEntity.ok(response);
    }

    /**
     * 获取当前在线用户列表
     */
    @GetMapping("/online-users")
    public ResponseEntity<Map<String, Object>> getOnlineUsers() {
        Set<Long> onlineUsers = onlineUserService.getAllOnlineUsers();

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("onlineUsers", onlineUsers);
        response.put("count", onlineUsers.size());
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(response);
    }

    /**
     * 检查指定用户是否在线
     */
    @GetMapping("/check-online/{userId}")
    public ResponseEntity<Map<String, Object>> checkUserOnline(@PathVariable Long userId) {
        boolean isOnline = onlineUserService.isUserOnline(userId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("userId", userId);
        response.put("isOnline", isOnline);
        response.put("lastOnlineTime", onlineUserService.getLastOnlineTime(userId));
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(response);
    }

    /**
     * 获取在线用户数量
     */
    @GetMapping("/online-count")
    public ResponseEntity<Map<String, Object>> getOnlineCount() {
        int onlineCount = onlineUserService.getOnlineCount();

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("onlineCount", onlineCount);
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(response);
    }

    /**
     * 批量检查用户在线状态
     */
    @PostMapping("/batch-check-online")
    public ResponseEntity<Map<String, Object>> batchCheckOnline(@RequestBody List<Long> userIds) {
        Map<Long, Boolean> onlineStatus = new HashMap<>();

        if (userIds != null && !userIds.isEmpty()) {
            for (Long userId : userIds) {
                onlineStatus.put(userId, onlineUserService.isUserOnline(userId));
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("onlineStatus", onlineStatus);
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(response);
    }

    /**
     * 获取消息统计
     */
    @GetMapping("/message-stats")
    public ResponseEntity<Map<String, Object>> getMessageStats(
            @RequestParam Long userId,
            @RequestParam Long friendId) {

        // 统计单向关注下已发送的消息数量
        Long sentCount = chatService.getUnreadMessageCountFromUser(friendId, userId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", Map.of(
                "sentCount", sentCount != null ? sentCount : 0,
                "canSendMore", sentCount == null || sentCount < 5
        ));

        return ResponseEntity.ok(response);
    }

    /**
     * 获取用户关系信息（关注状态）
     */
    @GetMapping("/relationship/info")
    public ResponseEntity<Map<String, Object>> getRelationshipInfo(
            @RequestParam Long userId,
            @RequestParam Long friendId) {

        try {
            // 1. 查询真实关注关系
            Map<String, Object> followCheck = followService.checkFollowing(userId, friendId);
            boolean isFollowing = (boolean) followCheck.get("isFollowing");
            boolean isMutual = (boolean) followCheck.get("isMutual");

            // 2. 查询已发送消息总数（userId 发给 friendId）
            long sentCount = chatService.getSentMessageCount(userId, friendId);

            // 3. 构造返回
            Map<String, Object> data = new HashMap<>();
            data.put("isMutual", isMutual);
            data.put("isFollowing", isFollowing);
            data.put("isFollower", followCheck.get("isFollower") != null ? followCheck.get("isFollower") : false);
            data.put("sentCount", sentCount);
            data.put("canSendMessage", isMutual || (isFollowing && sentCount < 5));

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", data);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "获取关系信息失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    // ========== 从数据库获取真实用户信息 ==========
    /**
     * 获取用户基本信息
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<Map<String, Object>> getUserInfo(@PathVariable Long userId) {
        try {
            Optional<User> userOpt = userService.findUserById(userId);
            if (userOpt.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            User user = userOpt.get();
            boolean isOnline = onlineUserService.isUserOnline(userId);

            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("id", user.getId());
            userInfo.put("username", user.getUsername());
            userInfo.put("name", user.getUsername());
            userInfo.put("avatar", user.getAvatarUrl() != null ? user.getAvatarUrl() : userService.getDefaultAvatarUrl(user.getUsername()));
            userInfo.put("isOnline", isOnline);
            userInfo.put("lastActive", onlineUserService.getLastOnlineTime(userId));
            userInfo.put("onlineStatus", isOnline ? "online" : "offline");

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", userInfo);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "获取用户信息失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 批量获取用户信息（包括在线状态）
     */
    @PostMapping("/users/batch")
    public ResponseEntity<Map<String, Object>> getBatchUserInfo(@RequestBody List<Long> userIds) {
        try {
            List<Map<String, Object>> users = userService.getUsersInfo(userIds);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", users);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "批量获取用户信息失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 获取用户在线状态（批量优化版）
     */
    @PostMapping("/users/online-status")
    public ResponseEntity<Map<String, Object>> getUsersOnlineStatus(@RequestBody List<Long> userIds) {
        try {
            Map<Long, Map<String, Object>> statusMap = new HashMap<>();

            for (Long userId : userIds) {
                boolean isOnline = onlineUserService.isUserOnline(userId);
                Map<String, Object> status = new HashMap<>();
                status.put("isOnline", isOnline);
                status.put("lastOnlineTime", onlineUserService.getLastOnlineTime(userId));
                status.put("timestamp", LocalDateTime.now());
                statusMap.put(userId, status);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", statusMap);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "获取在线状态失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "chat-service");
        response.put("onlineCount", onlineUserService.getOnlineCount());
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(response);
    }

    // ========== 新增：删除会话接口 ==========
    /**
     * 删除与指定好友的会话（逻辑删除，双方均不可见）
     * DELETE /api/chat/conversation/{friendId}?userId=xxx
     * @param friendId 对方用户ID
     * @param userId   当前用户ID
     * @return 操作结果
     */
    @DeleteMapping("/conversation/{friendId}")
    public ResponseEntity<Map<String, Object>> deleteConversation(
            @PathVariable Long friendId,
            @RequestParam Long userId) {
        try {
            chatService.deleteConversation(userId, friendId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "会话已删除");
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "删除会话失败: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}