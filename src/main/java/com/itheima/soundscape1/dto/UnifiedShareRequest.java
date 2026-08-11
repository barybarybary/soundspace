package com.itheima.soundscape1.dto;

import lombok.Data;
import java.util.Map;

/**
 * 统一的分享请求DTO
 */
@Data
public class UnifiedShareRequest {
    private String resourceType;      // 资源类型：post/song/event/topic/product/playlist
    private Long resourceId;          // 资源ID
    private String shareMode;         // 分享模式：chat/feed/private/group
    private String targetUserId;      // 目标用户ID（私聊）
    private String groupId;           // 群组ID（群聊）
    private String customMessage;     // 用户自定义消息
    private Map<String, Object> options; // 扩展选项

    // 针对特定资源的扩展字段
    private Long postId;              // 帖子ID（当resourceType=post时，与resourceId重复）
    private String shareType;         // 分享类型：forward/quote/repost

    // ========== 新增字段：分享内容预览信息 ==========
    private String shareTitle;        // 分享标题（歌曲名、商品名、帖子标题等）
    private String shareContent;      // 分享内容描述（歌手名、商品价格、帖子摘要等）
    private String shareImage;        // 分享图片URL（封面图）
    private String audioUrl;          // 音频文件URL（仅歌曲分享时使用）
    // ============================================

    public Long getEffectiveResourceId() {
        return resourceId != null ? resourceId : postId;
    }

    public String getEffectiveResourceType() {
        if ("post".equals(resourceType) && postId != null) {
            return "post";
        }
        return resourceType;
    }
}