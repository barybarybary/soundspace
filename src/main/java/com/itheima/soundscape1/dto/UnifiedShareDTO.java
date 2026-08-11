package com.itheima.soundscape1.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 统一的分享数据对象
 */
@Data
public class UnifiedShareDTO {

    // ========== 分享基础信息 ==========
    private String shareId;           // 分享记录ID（UUID）
    private String shareMode;         // 分享模式：chat/feed/private/group
    private String shareChannel;      // 分享渠道：app/wechat/qq
    private LocalDateTime shareTime;  // 分享时间
    private Boolean success;          // 是否成功

    // ========== 资源信息 ==========
    private String resourceType;      // 资源类型：post/song/event/topic
    private Long resourceId;          // 资源ID
    private String resourceTitle;     // 资源标题
    private String resourceContent;   // 资源内容（摘要）
    private String resourceCoverUrl;  // 资源封面

    // ========== 用户信息 ==========
    private Long userId;              // 分享用户ID
    private String userName;          // 分享用户名
    private String userAvatar;        // 分享用户头像

    private String targetUserId;      // 目标用户ID（私聊）
    private String targetUserName;    // 目标用户名
    private String groupId;           // 群组ID（群聊）
    private String groupName;         // 群组名称

    // ========== 消息内容 ==========
    private String chatMessage;       // 生成的聊天消息
    private String customMessage;     // 用户自定义消息

    // ========== 预览信息 ==========
    private String previewUrl;        // 预览URL
    private Map<String, Object> previewData; // 预览数据

    // ========== 统计信息 ==========
    private Integer shareCount;       // 分享后总分享数
    private Integer userShareCount;   // 用户对该资源分享次数
    private Boolean hasShared;        // 用户是否已分享过

    // ========== 工厂方法 ==========

    public static UnifiedShareDTO success(ChatShareResult result,
                                          ResourceInfo resource,
                                          Map<String, Object> userInfo) {
        UnifiedShareDTO dto = new UnifiedShareDTO();
        dto.setShareId(result.getShareId());
        dto.setSuccess(true);
        dto.setResourceType(result.getResourceType());
        dto.setResourceId(result.getResourceId());
        dto.setResourceTitle(result.getResourceTitle());
        dto.setShareCount(result.getShareCount());
        dto.setChatMessage(result.getChatMessage());
        dto.setPreviewUrl(result.getPreviewUrl());
        dto.setPreviewData(result.getPreviewData());
        dto.setShareTime(result.getShareTime());
        dto.setTargetUserId(result.getTargetUserId());
        dto.setGroupId(result.getGroupId());

        // 设置资源信息
        if (resource != null) {
            dto.setResourceContent(truncate(resource.getContent(), 100));
            dto.setResourceCoverUrl(resource.getCoverUrl());
        }

        // 设置用户信息
        if (userInfo != null) {
            dto.setUserId((Long) userInfo.get("userId"));
            dto.setUserName((String) userInfo.get("userName"));
            dto.setUserAvatar((String) userInfo.get("userAvatar"));
        }

        return dto;
    }

    public static UnifiedShareDTO failure(String error,
                                          String resourceType,
                                          Long resourceId) {
        UnifiedShareDTO dto = new UnifiedShareDTO();
        dto.setSuccess(false);
        dto.setResourceType(resourceType);
        dto.setResourceId(resourceId);
        dto.setChatMessage("分享失败: " + error);
        dto.setShareTime(LocalDateTime.now());
        return dto;
    }

    private static String truncate(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength) + "...";
    }
}
