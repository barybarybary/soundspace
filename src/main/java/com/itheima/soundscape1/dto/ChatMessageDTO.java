package com.itheima.soundscape1.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChatMessageDTO {
    private Long id;
    private Long senderId;
    private Long receiverId;
    private String senderName;
    private String receiverName;
    private String content;
    private String messageType;
    private LocalDateTime sendTime;
    private Boolean isRead;
    private Boolean isDeleted;

    private String shareType;
    private Long shareId;
    private String shareTitle;
    private String shareContent;
    private String shareImage;
    private String shareUrl;
    // ========== 新增字段 ==========
    private String shareAudioUrl;   // 歌曲音频URL
    private String clientMessageId; // 客户端消息ID
    // ============================

    private String status;       // SENDING, SENT, DELIVERED, READ
    private String direction;    // SEND, RECEIVE

    public enum MessageType {
        TEXT, IMAGE, FILE, MUSIC_SHARE
    }

    public enum ShareType {
        POST, PRODUCT, MUSIC
    }

    public enum MessageStatus {
        SENDING, SENT, DELIVERED, READ
    }
}