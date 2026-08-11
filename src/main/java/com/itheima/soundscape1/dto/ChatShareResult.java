package com.itheima.soundscape1.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class ChatShareResult {
    // 资源信息
    private String resourceType;      // 资源类型
    private Long resourceId;          // 资源ID
    private String resourceTitle;     // 资源标题

    // 分享信息
    private Integer shareCount;       // 当前分享次数
    private String shareType;         // 分享类型
    private String shareId;           // 分享记录ID（UUID）
    private LocalDateTime shareTime;  // 分享时间

    // 聊天消息相关
    private String chatMessage;       // 生成的聊天消息
    private String previewUrl;        // 预览URL
    private Map<String, Object> previewData; // 预览数据（封面、描述等）

    // 目标信息
    private String targetUserId;      // 目标用户ID
    private String groupId;           // 群组ID

    // 状态信息
    private Boolean success;          // 是否成功
    private String shareUrl;          // 分享链接
    private String qrCodeUrl;         // 二维码链接（可选）

    public static ChatShareResult success(String resourceType, Long resourceId,
                                          Integer shareCount, String chatMessage) {
        return ChatShareResult.builder()
                .resourceType(resourceType)
                .resourceId(resourceId)
                .shareCount(shareCount)
                .chatMessage(chatMessage)
                .shareTime(LocalDateTime.now())
                .shareId(java.util.UUID.randomUUID().toString())
                .success(true)
                .build();
    }

    public static ChatShareResult failure(String resourceType, Long resourceId, String error) {
        return ChatShareResult.builder()
                .resourceType(resourceType)
                .resourceId(resourceId)
                .shareCount(0)
                .chatMessage("分享失败: " + error)
                .shareTime(LocalDateTime.now())
                .success(false)
                .build();
    }
}