package com.itheima.soundscape1.dto;

import lombok.Data;
import java.util.Map;

@Data
public class ChatShareRequest {
    private String resourceType;
    private Long resourceId;
    private String resourceTitle;

    private String shareType = "chat";
    private String targetUserId;
    private String groupId;
    private String message;
    private String shareChannel = "app";

    private String previewImage;
    private String previewTitle;
    private String previewDesc;

    // ========== 新增：音频URL（歌曲分享） ==========
    private String audioUrl;
    // ===========================================

    private Boolean canShare = true;
    private Boolean canView = true;

    private Map<String, Object> extras;

    @Override
    public String toString() {
        return "ChatShareRequest{" +
                "resourceType='" + resourceType + '\'' +
                ", resourceId=" + resourceId +
                ", shareType='" + shareType + '\'' +
                ", targetUserId='" + targetUserId + '\'' +
                ", groupId='" + groupId + '\'' +
                '}';
    }
}