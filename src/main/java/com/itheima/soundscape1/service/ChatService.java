package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.ChatMessageDTO;
import com.itheima.soundscape1.entry.ChatConversation;
import com.itheima.soundscape1.entry.ChatMessage;
import com.itheima.soundscape1.repository.ChatConversationRepository;
import com.itheima.soundscape1.repository.ChatMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final FollowService followService;   // 注入关注服务

    /**
     * 创建或获取对话
     */
    @Transactional
    public ChatConversation getOrCreateConversation(Long user1Id, Long user2Id) {
        // 确保user1Id是较小的那个，以保持一致性
        Long minId = Math.min(user1Id, user2Id);
        Long maxId = Math.max(user1Id, user2Id);

        Optional<ChatConversation> conversationOpt =
                conversationRepository.findConversationBetweenUsers(minId, maxId);

        if (conversationOpt.isPresent()) {
            ChatConversation conversation = conversationOpt.get();
            // 如果对话被标记为非活跃，重新激活
            if (!conversation.getIsActive()) {
                conversation.setIsActive(true);
                conversationRepository.save(conversation);
            }
            return conversation;
        } else {
            ChatConversation conversation = new ChatConversation();
            conversation.setUser1Id(minId);
            conversation.setUser2Id(maxId);
            conversation.setUser1Unread(0);
            conversation.setUser2Unread(0);
            conversation.setIsActive(true);
            conversation.setUnreadCount(0);
            return conversationRepository.save(conversation);
        }
    }

    /**
     * 检查是否互相关注
     */
    private boolean isMutualFollow(Long userId, Long targetId) {
        Map<String, Object> check = followService.checkFollowing(userId, targetId);
        return (boolean) check.get("isMutual");
    }

    /**
     * 获取已发送消息数量（senderId 发给 receiverId 且未被发送方删除）
     */
    public long getSentMessageCount(Long senderId, Long receiverId) {
        return messageRepository.countMessagesSentFromTo(senderId, receiverId);
    }

    /**
     * 保存消息（增加单向关注限制，并完整保存分享信息，包括音频URL）
     */
    @Transactional
    public ChatMessage saveMessage(ChatMessageDTO messageDTO) {
        Long senderId = messageDTO.getSenderId();
        Long receiverId = messageDTO.getReceiverId();

        // 检查单向关注消息限制
        if (!isMutualFollow(senderId, receiverId)) {
            long sentCount = getSentMessageCount(senderId, receiverId);
            if (sentCount >= 5) {
                throw new RuntimeException("单向关注最多发送5条消息");
            }
        }

        // 获取或创建对话
        ChatConversation conversation = getOrCreateConversation(senderId, receiverId);

        // 创建消息实体
        ChatMessage message = new ChatMessage();
        message.setConversationId(conversation.getId());
        message.setSenderId(senderId);
        message.setReceiverId(receiverId);
        // 确保 content 不为 null（设为空字符串）
        message.setContent(messageDTO.getContent() != null ? messageDTO.getContent() : "");
        message.setMessageType(messageDTO.getMessageType() != null ? messageDTO.getMessageType() : "TEXT");
        message.setShareType(messageDTO.getShareType());
        message.setShareId(messageDTO.getShareId());
        message.setShareTitle(messageDTO.getShareTitle());
        message.setShareContent(messageDTO.getShareContent());
        message.setShareImage(messageDTO.getShareImage());
        message.setShareUrl(messageDTO.getShareUrl());
        // ========== 修复：保存音频URL ==========
        message.setShareAudioUrl(messageDTO.getShareAudioUrl());
        // ====================================
        message.setIsRead(false);
        message.setIsDelivered(false);
        message.setDeletedBySender(false);
        message.setDeletedByReceiver(false);
        // 设置客户端ID
        message.setClientMessageId(messageDTO.getClientMessageId());

        ChatMessage savedMessage = messageRepository.save(message);

        // 更新对话的最后消息信息
        updateConversationAfterMessage(conversation, savedMessage);

        log.info("消息保存成功，消息ID: {}, 对话ID: {}", savedMessage.getId(), conversation.getId());
        return savedMessage;
    }

    /**
     * 发送消息后更新对话
     */
    private void updateConversationAfterMessage(ChatConversation conversation, ChatMessage message) {
        // 更新最后消息信息
        conversation.setLastMessage(message.getContent());
        conversation.setLastMessageType(message.getMessageType());
        conversation.setLastMessageTime(message.getCreatedAt());
        conversation.setUpdatedAt(LocalDateTime.now());

        // 更新未读计数
        if (message.getSenderId().equals(conversation.getUser1Id())) {
            // 发送者是user1，增加user2的未读计数
            conversation.setUser2Unread(conversation.getUser2Unread() + 1);
        } else {
            // 发送者是user2，增加user1的未读计数
            conversation.setUser1Unread(conversation.getUser1Unread() + 1);
        }

        // 更新总未读计数
        conversation.setUnreadCount(conversation.getUser1Unread() + conversation.getUser2Unread());

        conversationRepository.save(conversation);
    }

    /**
     * 获取对话历史
     */
    @Transactional(readOnly = true)
    public List<ChatMessageDTO> getConversationHistory(Long user1Id, Long user2Id, Long currentUserId) {
        List<ChatMessage> messages = messageRepository.findMessagesBetweenUsers(
                user1Id, user2Id, currentUserId);

        return messages.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * 获取用户的对话列表
     */
    @Transactional(readOnly = true)
    public List<ChatConversation> getUserConversations(Long userId) {
        return conversationRepository.findConversationsByUserId(userId);
    }

    /**
     * 标记消息为已读
     */
    @Transactional
    public void markMessagesAsRead(Long receiverId, Long senderId) {
        LocalDateTime readTime = LocalDateTime.now();
        messageRepository.markMessagesAsRead(receiverId, senderId, readTime);

        // 更新对话的未读计数
        Optional<ChatConversation> conversationOpt =
                conversationRepository.findConversationBetweenUsers(receiverId, senderId);

        conversationOpt.ifPresent(conversation -> {
            if (conversation.getUser1Id().equals(receiverId)) {
                conversation.setUser1Unread(0);
            } else {
                conversation.setUser2Unread(0);
            }
            // 更新总未读计数
            conversation.setUnreadCount(conversation.getUser1Unread() + conversation.getUser2Unread());
            conversation.setUpdatedAt(LocalDateTime.now());
            conversationRepository.save(conversation);
        });
    }

    /**
     * 标记消息为已送达
     */
    @Transactional
    public void markMessagesAsDelivered(Long receiverId, Long senderId) {
        LocalDateTime deliveredTime = LocalDateTime.now();
        messageRepository.markMessagesAsDelivered(receiverId, senderId, deliveredTime);
    }

    /**
     * 获取用户的未读消息总数
     */
    @Transactional(readOnly = true)
    public Long getUnreadMessageCount(Long userId) {
        return messageRepository.countUnreadMessages(userId);
    }

    /**
     * 获取与特定用户的未读消息数量
     */
    @Transactional(readOnly = true)
    public Long getUnreadMessageCountFromUser(Long receiverId, Long senderId) {
        return messageRepository.countUnreadMessagesFromSender(receiverId, senderId);
    }

    /**
     * 删除消息（软删除）
     */
    @Transactional
    public void deleteMessage(Long messageId, Long userId) {
        messageRepository.softDeleteMessage(messageId, userId);
    }

    /**
     * 清除对话历史
     */
    @Transactional
    public void clearConversation(Long user1Id, Long user2Id, Long currentUserId) {
        List<ChatMessage> messages = messageRepository.findMessagesBetweenUsers(
                user1Id, user2Id, currentUserId);

        messages.forEach(message -> {
            if (message.getSenderId().equals(currentUserId)) {
                message.setDeletedBySender(true);
            } else if (message.getReceiverId().equals(currentUserId)) {
                message.setDeletedByReceiver(true);
            }
            message.setIsDeleted(message.getDeletedBySender() && message.getDeletedByReceiver());
            messageRepository.save(message);
        });

        // 更新对话
        Optional<ChatConversation> conversationOpt =
                conversationRepository.findConversationBetweenUsers(user1Id, user2Id);

        conversationOpt.ifPresent(conversation -> {
            if (conversation.getUser1Id().equals(currentUserId)) {
                conversation.setUser1Unread(0);
            } else {
                conversation.setUser2Unread(0);
            }
            // 更新总未读计数
            conversation.setUnreadCount(0);
            conversation.setUpdatedAt(LocalDateTime.now());
            conversationRepository.save(conversation);
        });
    }

    /**
     * 获取最新消息
     */
    @Transactional(readOnly = true)
    public List<ChatMessageDTO> getRecentMessages(Long userId, LocalDateTime afterTime) {
        List<ChatMessage> messages = messageRepository.findMessagesAfterTime(afterTime, userId);

        return messages.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * 删除与指定好友的会话（逻辑删除，双方均不可见）
     * @param userId   当前用户ID
     * @param friendId 对方用户ID
     */
    @Transactional
    public void deleteConversation(Long userId, Long friendId) {
        // 1. 检查会话是否存在
        Optional<ChatConversation> convOpt = conversationRepository
                .findConversationBetweenUsers(userId, friendId);
        if (convOpt.isEmpty()) {
            throw new IllegalArgumentException("会话不存在");
        }

        // 2. 逻辑删除会话（双方均不可见）
        conversationRepository.deactivateConversation(userId, friendId, LocalDateTime.now());

        // 3. 可选：同时清除当前用户在该会话中的未读计数（虽然会话已隐藏，但保持数据干净）
        log.info("用户 {} 删除了与用户 {} 的会话", userId, friendId);
    }

    /**
     * 转换ChatMessage为ChatMessageDTO
     */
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
        // ========== 修复：从实体中取出音频URL并设置到DTO ==========
        dto.setShareAudioUrl(message.getShareAudioUrl());
        // ====================================================
        dto.setSendTime(message.getCreatedAt());
        dto.setIsRead(message.getIsRead());
        dto.setIsDeleted(message.getIsDeleted());
        dto.setClientMessageId(message.getClientMessageId());

        // 设置消息状态
        if (message.getIsRead()) {
            dto.setStatus("READ");
        } else if (message.getIsDelivered()) {
            dto.setStatus("DELIVERED");
        } else {
            dto.setStatus("SENT");
        }

        return dto;
    }
}