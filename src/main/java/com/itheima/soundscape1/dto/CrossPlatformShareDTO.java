// file name: CrossPlatformShareDTO.java
package com.itheima.soundscape1.dto;

import lombok.Data;

import java.util.Map;

@Data
public class CrossPlatformShareDTO {
    private Long postId;                // 帖子ID
    private String title;               // 分享标题
    private String description;         // 分享描述
    private String imageUrl;            // 分享图片
    private String shareUrl;            // 分享链接

    // 平台特定配置
    private Map<String, String> platformConfig;

    // 分享到的平台列表
    private String platforms;           // 逗号分隔的平台：wechat, weibo, qq, douyin

    // 跟踪信息
    private String campaignId;          // 活动ID（用于跟踪）
    private String utmSource;           // 来源跟踪

    public CrossPlatformShareDTO() {}

    public CrossPlatformShareDTO(Long postId, String title, String description,
                                 String imageUrl, String shareUrl) {
        this.postId = postId;
        this.title = title != null ? title : "SoundScape音乐分享";
        this.description = description != null && description.length() > 100
                ? description.substring(0, 100) + "..."
                : description;
        this.imageUrl = imageUrl;
        this.shareUrl = shareUrl;
        this.platforms = "wechat,weibo";
    }
}