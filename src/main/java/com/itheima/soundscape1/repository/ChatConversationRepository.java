package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ChatConversationRepository extends JpaRepository<ChatConversation, Long> {

    // 查找两个用户之间的对话
    @Query("SELECT c FROM ChatConversation c WHERE " +
            "(c.user1Id = :user1Id AND c.user2Id = :user2Id) OR " +
            "(c.user1Id = :user2Id AND c.user2Id = :user1Id)")
    Optional<ChatConversation> findConversationBetweenUsers(
            @Param("user1Id") Long user1Id,
            @Param("user2Id") Long user2Id);

    // 查找用户参与的所有对话
    @Query("SELECT c FROM ChatConversation c WHERE " +
            "(c.user1Id = :userId OR c.user2Id = :userId) AND c.isActive = true " +
            "ORDER BY c.lastMessageTime DESC NULLS LAST")
    List<ChatConversation> findConversationsByUserId(@Param("userId") Long userId);

    // 查找用户未读对话数量
    @Query("SELECT COUNT(c) FROM ChatConversation c WHERE " +
            "((c.user1Id = :userId AND c.user1Unread > 0) OR " +
            "(c.user2Id = :userId AND c.user2Unread > 0)) AND c.isActive = true")
    Long countUnreadConversations(@Param("userId") Long userId);

    // 更新对话的最后消息
    @Query("UPDATE ChatConversation c SET " +
            "c.lastMessage = :lastMessage, " +
            "c.lastMessageType = :lastMessageType, " +
            "c.lastMessageTime = :lastMessageTime, " +
            "c.updatedAt = :updatedAt " +
            "WHERE c.id = :conversationId")
    void updateLastMessage(
            @Param("conversationId") Long conversationId,
            @Param("lastMessage") String lastMessage,
            @Param("lastMessageType") String lastMessageType,
            @Param("lastMessageTime") LocalDateTime lastMessageTime,
            @Param("updatedAt") LocalDateTime updatedAt);

    /**
     * 逻辑删除两个用户之间的会话（双方均不可见）
     * @param userId  当前用户ID（仅用于定位会话，实际删除双方都不可见）
     * @param friendId 对方用户ID
     * @param now      当前时间
     */
    @Modifying
    @Transactional
    @Query("UPDATE ChatConversation c SET c.isActive = false, c.updatedAt = :now " +
            "WHERE (c.user1Id = :userId AND c.user2Id = :friendId) OR " +
            "(c.user1Id = :friendId AND c.user2Id = :userId)")
    void deactivateConversation(@Param("userId") Long userId,
                                @Param("friendId") Long friendId,
                                @Param("now") LocalDateTime now);
}