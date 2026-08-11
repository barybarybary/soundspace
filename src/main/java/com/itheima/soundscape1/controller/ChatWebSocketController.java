package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.ChatMessageDTO;
import com.itheima.soundscape1.entry.ChatMessage;
import com.itheima.soundscape1.service.ChatService;
import com.itheima.soundscape1.service.OnlineUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ChatWebSocketController {

    private final SimpMessagingTemplate messagingTemplate;
    private final ChatService chatService;
    private final OnlineUserService onlineUserService;

    @MessageMapping("/chat.sendMessage")
    public void sendPrivateMessage(@Payload ChatMessageDTO chatMessage) {
        log.info("收到私聊消息：发送者={}, 接收者={}, 内容={}",
                chatMessage.getSenderId(), chatMessage.getReceiverId(), chatMessage.getContent());

        try {
            ChatMessage savedMessage = chatService.saveMessage(chatMessage);
            ChatMessageDTO responseMessage = convertToDTO(savedMessage);
            responseMessage.setStatus("SENT");

            String receiverDestination = String.format("/user/%s/queue/messages",
                    chatMessage.getReceiverId());
            messagingTemplate.convertAndSend(receiverDestination, responseMessage);

            String senderDestination = String.format("/user/%s/queue/messages",
                    chatMessage.getSenderId());
            messagingTemplate.convertAndSend(senderDestination, responseMessage);

            sendConversationUpdate(chatMessage.getSenderId(), chatMessage.getReceiverId());

            if (onlineUserService.isUserOnline(chatMessage.getReceiverId())) {
                Map<String, Object> deliveredNotification = new HashMap<>();
                deliveredNotification.put("type", "MESSAGES_DELIVERED");
                deliveredNotification.put("receiverId", chatMessage.getReceiverId());
                deliveredNotification.put("senderId", chatMessage.getSenderId());
                deliveredNotification.put("timestamp", LocalDateTime.now());
                messagingTemplate.convertAndSend(senderDestination, deliveredNotification);
            }

            log.info("消息发送成功，消息ID: {}", savedMessage.getId());

        } catch (Exception e) {
            log.error("消息发送失败", e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("type", "MESSAGE_ERROR");
            errorResponse.put("message", "消息发送失败");
            errorResponse.put("originalMessage", chatMessage);
            errorResponse.put("timestamp", LocalDateTime.now());

            String errorDestination = String.format("/user/%s/queue/errors",
                    chatMessage.getSenderId());
            messagingTemplate.convertAndSend(errorDestination, errorResponse);
        }
    }

    @MessageMapping("/chat.markAsRead")
    public void markMessageAsRead(@Payload Map<String, Object> data) {
        try {
            Long receiverId = Long.valueOf(data.get("receiverId").toString());
            Long senderId = Long.valueOf(data.get("senderId").toString());

            log.info("标记消息为已读：接收者={}, 发送者={}", receiverId, senderId);
            chatService.markMessagesAsRead(receiverId, senderId);

            Map<String, Object> notification = new HashMap<>();
            notification.put("type", "MESSAGES_READ");
            notification.put("receiverId", receiverId);
            notification.put("senderId", senderId);
            notification.put("timestamp", LocalDateTime.now());

            String senderDestination = String.format("/user/%s/queue/notifications", senderId);
            messagingTemplate.convertAndSend(senderDestination, notification);
            sendConversationUpdate(receiverId, senderId);

        } catch (Exception e) {
            log.error("标记消息为已读失败", e);
        }
    }

    @MessageMapping("/chat.markAsDelivered")
    public void markMessageAsDelivered(@Payload Map<String, Object> data) {
        try {
            Long receiverId = Long.valueOf(data.get("receiverId").toString());
            Long senderId = Long.valueOf(data.get("senderId").toString());

            log.info("标记消息为已送达：接收者={}, 发送者={}", receiverId, senderId);
            chatService.markMessagesAsDelivered(receiverId, senderId);

            Map<String, Object> notification = new HashMap<>();
            notification.put("type", "MESSAGES_DELIVERED");
            notification.put("receiverId", receiverId);
            notification.put("senderId", senderId);
            notification.put("timestamp", LocalDateTime.now());

            String senderDestination = String.format("/user/%s/queue/notifications", senderId);
            messagingTemplate.convertAndSend(senderDestination, notification);

        } catch (Exception e) {
            log.error("标记消息为已送达失败", e);
        }
    }

    @MessageMapping("/chat.userOnline")
    public void handleUserOnline(@Payload Map<String, Object> data) {
        try {
            Long userId = Long.valueOf(data.get("userId").toString());
            String username = data.get("username") != null ?
                    data.get("username").toString() : "用户" + userId;

            log.info("用户通过消息上线：{} ({})", username, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("type", "USER_ONLINE");
            response.put("userId", userId);
            response.put("username", username);
            response.put("timestamp", LocalDateTime.now());
            messagingTemplate.convertAndSend("/topic/online.users", response);
            sendOnlineUsersToUser(userId);

        } catch (Exception e) {
            log.error("处理用户上线消息失败", e);
        }
    }

    @MessageMapping("/chat.userOffline")
    public void handleUserOffline(@Payload Map<String, Object> data) {
        try {
            Long userId = Long.valueOf(data.get("userId").toString());
            String username = data.get("username") != null ?
                    data.get("username").toString() : "用户" + userId;

            log.info("用户通过消息下线：{} ({})", username, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("type", "USER_OFFLINE");
            response.put("userId", userId);
            response.put("username", username);
            response.put("timestamp", LocalDateTime.now());
            messagingTemplate.convertAndSend("/topic/online.users", response);

        } catch (Exception e) {
            log.error("处理用户下线消息失败", e);
        }
    }

    @MessageMapping("/chat.typing")
    public void handleTyping(@Payload Map<String, Object> data) {
        try {
            Long senderId = Long.valueOf(data.get("senderId").toString());
            Long receiverId = Long.valueOf(data.get("receiverId").toString());
            Boolean isTyping = Boolean.valueOf(data.get("isTyping").toString());

            Map<String, Object> response = new HashMap<>();
            response.put("type", "TYPING");
            response.put("senderId", senderId);
            response.put("receiverId", receiverId);
            response.put("isTyping", isTyping);
            response.put("timestamp", LocalDateTime.now());

            String receiverDestination = String.format("/user/%s/queue/notifications", receiverId);
            messagingTemplate.convertAndSend(receiverDestination, response);

        } catch (Exception e) {
            log.error("处理输入状态失败", e);
        }
    }

    @MessageMapping("/chat.heartbeat")
    public void handleHeartbeat(@Payload Map<String, Object> data) {
        try {
            Long userId = Long.valueOf(data.get("userId").toString());
            String sessionId = data.get("sessionId") != null ?
                    data.get("sessionId").toString() : "unknown";
            log.debug("收到用户心跳：userId={}, sessionId={}", userId, sessionId);
        } catch (Exception e) {
            log.error("处理心跳消息失败", e);
        }
    }

    @MessageMapping("/chat.getOnlineUsers")
    public void getOnlineUsers(@Payload Map<String, Object> data) {
        try {
            Long userId = Long.valueOf(data.get("userId").toString());
            Map<Long, Boolean> onlineUsers = new HashMap<>();
            onlineUserService.getAllOnlineUsers().forEach(onlineUserId -> {
                onlineUsers.put(onlineUserId, true);
            });

            Map<String, Object> response = new HashMap<>();
            response.put("type", "ONLINE_USERS_RESPONSE");
            response.put("onlineUsers", onlineUsers);
            response.put("count", onlineUsers.size());
            response.put("timestamp", LocalDateTime.now());

            String destination = String.format("/user/%s/queue/updates", userId);
            messagingTemplate.convertAndSend(destination, response);
            log.debug("发送在线用户列表给用户 {}: {} 个用户", userId, onlineUsers.size());

        } catch (Exception e) {
            log.error("处理获取在线用户列表请求失败", e);
        }
    }

    @MessageMapping("/chat.checkOnline")
    public void checkUserOnline(@Payload Map<String, Object> data) {
        try {
            Long requesterId = Long.valueOf(data.get("requesterId").toString());
            Long targetUserId = Long.valueOf(data.get("targetUserId").toString());

            boolean isOnline = onlineUserService.isUserOnline(targetUserId);

            Map<String, Object> response = new HashMap<>();
            response.put("type", "USER_ONLINE_STATUS");
            response.put("targetUserId", targetUserId);
            response.put("isOnline", isOnline);
            response.put("lastOnlineTime", onlineUserService.getLastOnlineTime(targetUserId));
            response.put("timestamp", LocalDateTime.now());

            String destination = String.format("/user/%s/queue/notifications", requesterId);
            messagingTemplate.convertAndSend(destination, response);
            log.debug("检查用户在线状态：targetUserId={}, isOnline={}", targetUserId, isOnline);

        } catch (Exception e) {
            log.error("处理检查用户在线状态请求失败", e);
        }
    }

    private void sendConversationUpdate(Long userId1, Long userId2) {
        Map<String, Object> update = new HashMap<>();
        update.put("type", "CONVERSATION_UPDATE");
        update.put("userId1", userId1);
        update.put("userId2", userId2);
        update.put("timestamp", LocalDateTime.now());

        String destination1 = String.format("/user/%s/queue/updates", userId1);
        String destination2 = String.format("/user/%s/queue/updates", userId2);
        messagingTemplate.convertAndSend(destination1, update);
        messagingTemplate.convertAndSend(destination2, update);
    }

    private void sendOnlineUsersToUser(Long userId) {
        try {
            Map<Long, Boolean> onlineUsers = new HashMap<>();
            onlineUserService.getAllOnlineUsers().forEach(onlineUserId -> {
                onlineUsers.put(onlineUserId, true);
            });

            Map<String, Object> onlineList = new HashMap<>();
            onlineList.put("type", "ONLINE_USERS_LIST");
            onlineList.put("onlineUsers", onlineUsers);
            onlineList.put("count", onlineUsers.size());
            onlineList.put("timestamp", LocalDateTime.now());

            String userDestination = String.format("/user/%s/queue/updates", userId);
            messagingTemplate.convertAndSend(userDestination, onlineList);
            log.debug("发送在线用户列表给用户 {}: {} 个在线用户", userId, onlineUsers.size());

        } catch (Exception e) {
            log.error("发送在线用户列表失败", e);
        }
    }

    private ChatMessageDTO convertToDTO(ChatMessage message) {
        ChatMessageDTO dto = new ChatMessageDTO();
        dto.setId(message.getId());
        dto.setSenderId(message.getSenderId());
        dto.setReceiverId(message.getReceiverId());
        dto.setContent(message.getContent());
        dto.setMessageType(message.getMessageType());
        dto.setShareType(message.getShareType());
        dto.setShareId(message.getShareId());
        dto.setShareTitle(message.getShareTitle());
        dto.setShareContent(message.getShareContent());
        dto.setShareImage(message.getShareImage());
        dto.setShareUrl(message.getShareUrl());
        dto.setShareAudioUrl(message.getShareAudioUrl());
        dto.setSendTime(message.getCreatedAt());
        dto.setIsRead(message.getIsRead());
        dto.setIsDeleted(message.getIsDeleted());
        dto.setClientMessageId(message.getClientMessageId());
        return dto;
    }
}