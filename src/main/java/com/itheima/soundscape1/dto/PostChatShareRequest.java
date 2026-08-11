package com.itheima.soundscape1.dto;

import lombok.Data;

/**
 * 帖子聊天分享专用请求DTO
 */
@Data
public class PostChatShareRequest {
    private Long postId;           // 帖子ID
    private String targetUserId;   // 目标用户ID
    private String groupId;        // 群组ID
    private String message;        // 附加消息
    private String shareType = "chat"; // 分享类型
}
