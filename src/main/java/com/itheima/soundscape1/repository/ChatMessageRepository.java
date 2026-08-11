package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    // 根据对话ID查找消息（分页）
    @Query("SELECT m FROM ChatMessage m WHERE m.conversationId = :conversationId " +
            "AND ((m.senderId = :userId AND m.deletedBySender = false) OR " +
            "(m.receiverId = :userId AND m.deletedByReceiver = false)) " +
            "ORDER BY m.createdAt DESC")
    List<ChatMessage> findMessagesByConversationId(
            @Param("conversationId") Long conversationId,
            @Param("userId") Long userId);

    // 查找两个用户之间的消息（分页）
    @Query("SELECT m FROM ChatMessage m WHERE " +
            "((m.senderId = :user1Id AND m.receiverId = :user2Id) OR " +
            "(m.senderId = :user2Id AND m.receiverId = :user1Id)) " +
            "AND ((m.senderId = :userId AND m.deletedBySender = false) OR " +
            "(m.receiverId = :userId AND m.deletedByReceiver = false)) " +
            "ORDER BY m.createdAt DESC")
    List<ChatMessage> findMessagesBetweenUsers(
            @Param("user1Id") Long user1Id,
            @Param("user2Id") Long user2Id,
            @Param("userId") Long userId);

    // 查找用户的未读消息
    @Query("SELECT m FROM ChatMessage m WHERE m.receiverId = :userId AND m.isRead = false " +
            "AND m.deletedByReceiver = false " +
            "ORDER BY m.createdAt DESC")
    List<ChatMessage> findUnreadMessages(@Param("userId") Long userId);

    // 查找与特定用户的未读消息
    @Query("SELECT m FROM ChatMessage m WHERE " +
            "m.receiverId = :receiverId AND m.senderId = :senderId " +
            "AND m.isRead = false AND m.deletedByReceiver = false")
    List<ChatMessage> findUnreadMessagesFromSender(
            @Param("receiverId") Long receiverId,
            @Param("senderId") Long senderId);

    // 统计用户的未读消息总数
    @Query("SELECT COUNT(m) FROM ChatMessage m WHERE " +
            "m.receiverId = :userId AND m.isRead = false AND m.deletedByReceiver = false")
    Long countUnreadMessages(@Param("userId") Long userId);

    // 统计与特定用户的未读消息数量
    @Query("SELECT COUNT(m) FROM ChatMessage m WHERE " +
            "m.receiverId = :receiverId AND m.senderId = :senderId " +
            "AND m.isRead = false AND m.deletedByReceiver = false")
    Long countUnreadMessagesFromSender(
            @Param("receiverId") Long receiverId,
            @Param("senderId") Long senderId);

    @Query("SELECT COUNT(m) FROM ChatMessage m WHERE m.senderId = :senderId AND m.receiverId = :receiverId AND m.deletedBySender = false")
    long countMessagesSentFromTo(@Param("senderId") Long senderId, @Param("receiverId") Long receiverId);

    // 标记消息为已读
    @Modifying
    @Transactional
    @Query("UPDATE ChatMessage m SET m.isRead = true, m.readTime = :readTime " +
            "WHERE m.receiverId = :receiverId AND m.senderId = :senderId " +
            "AND m.isRead = false")
    void markMessagesAsRead(
            @Param("receiverId") Long receiverId,
            @Param("senderId") Long senderId,
            @Param("readTime") LocalDateTime readTime);

    // 标记消息为已送达
    @Modifying
    @Transactional
    @Query("UPDATE ChatMessage m SET m.isDelivered = true, m.deliveredTime = :deliveredTime " +
            "WHERE m.receiverId = :receiverId AND m.senderId = :senderId " +
            "AND m.isDelivered = false")
    void markMessagesAsDelivered(
            @Param("receiverId") Long receiverId,
            @Param("senderId") Long senderId,
            @Param("deliveredTime") LocalDateTime deliveredTime);

    // 删除消息（软删除）
    @Modifying
    @Transactional
    @Query("UPDATE ChatMessage m SET " +
            "m.deletedBySender = CASE WHEN m.senderId = :userId THEN true ELSE m.deletedBySender END, " +
            "m.deletedByReceiver = CASE WHEN m.receiverId = :userId THEN true ELSE m.deletedByReceiver END, " +
            "m.isDeleted = (CASE WHEN (m.senderId = :userId AND m.deletedBySender = true) OR (m.receiverId = :userId AND m.deletedByReceiver = true) THEN true ELSE false END) " +
            "WHERE m.id = :messageId")
    void softDeleteMessage(
            @Param("messageId") Long messageId,
            @Param("userId") Long userId);

    // 查找特定时间之后的消息
    @Query("SELECT m FROM ChatMessage m WHERE m.createdAt > :time " +
            "AND ((m.senderId = :userId AND m.deletedBySender = false) OR " +
            "(m.receiverId = :userId AND m.deletedByReceiver = false)) " +
            "ORDER BY m.createdAt ASC")
    List<ChatMessage> findMessagesAfterTime(
            @Param("time") LocalDateTime time,
            @Param("userId") Long userId);
}