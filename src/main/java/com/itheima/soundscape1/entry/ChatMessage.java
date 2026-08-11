package com.itheima.soundscape1.entry;

import lombok.Data;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "chat_message")
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversation_id")
    private Long conversationId;

    @Column(name = "sender_id")
    private Long senderId;

    @Column(name = "receiver_id")
    private Long receiverId;

    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    @Column(name = "message_type")
    private String messageType = "TEXT";

    @Column(name = "share_type")
    private String shareType;

    @Column(name = "share_id")
    private Long shareId;

    @Column(name = "share_title")
    private String shareTitle;

    @Column(name = "share_content", columnDefinition = "TEXT")
    private String shareContent;

    @Column(name = "share_image")
    private String shareImage;

    @Column(name = "share_url")
    private String shareUrl;

    // ========== 新增字段：分享的音频URL（用于歌曲） ==========
    @Column(name = "share_audio_url")
    private String shareAudioUrl;
    // =====================================================

    @Column(name = "is_read")
    private Boolean isRead = false;

    @Column(name = "is_delivered")
    private Boolean isDelivered = false;

    @Column(name = "is_deleted")
    private Boolean isDeleted = false;

    @Column(name = "deleted_by_sender")
    private Boolean deletedBySender = false;

    @Column(name = "deleted_by_receiver")
    private Boolean deletedByReceiver = false;

    @Column(name = "sent_time")
    private LocalDateTime sentTime;

    @Column(name = "delivered_time")
    private LocalDateTime deliveredTime;

    @Column(name = "read_time")
    private LocalDateTime readTime;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "client_message_id")
    private String clientMessageId;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        sentTime = LocalDateTime.now();
    }
}