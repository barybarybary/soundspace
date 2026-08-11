package com.itheima.soundscape1.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;
import java.math.BigDecimal;
import java.util.HashMap;

@Data
public class ResourceInfo {
    // 基本信息
    private String type;              // 资源类型: post/song/event/topic/product/playlist
    private Long id;                  // 资源ID
    private String title;             // 标题
    private String content;           // 内容/描述
    private String coverUrl;          // 封面图片
    private String authorId;          // 作者ID
    private String authorName;        // 作者名称

    // 统计信息
    private Integer viewCount = 0;    // 浏览数
    private Integer likeCount = 0;    // 点赞数
    private Integer shareCount = 0;   // 分享数
    private Integer commentCount = 0; // 评论数

    // 时间信息
    private LocalDateTime createTime; // 创建时间
    private LocalDateTime updateTime; // 更新时间

    // 扩展信息（根据类型不同）
    private Map<String, Object> extraInfo = new HashMap<>();

    // 类型特定的字段
    // 歌曲相关
    private String artist;            // 歌手
    private String album;             // 专辑
    private Integer duration;         // 时长（秒）
    private String audioUrl;          // 音频地址

    // 活动相关
    private String location;          // 地点
    private LocalDateTime startTime;  // 开始时间
    private LocalDateTime endTime;    // 结束时间
    private Integer participantCount = 0; // 参与人数

    // 话题相关
    private Integer postCount = 0;    // 帖子数
    private Integer followerCount = 0;// 关注人数
    private String tag;               // 话题标签

    // 商品相关
    private BigDecimal price;         // 商品价格

    // ========== 静态工厂方法 ==========
    public static ResourceInfo fromPost(com.itheima.soundscape1.entry.CommunityPost post) {
        ResourceInfo info = new ResourceInfo();
        info.setType("post");
        info.setId(post.getId());
        info.setTitle("帖子");
        info.setContent(post.getContent());
        info.setAuthorId(post.getUserId().toString());
        info.setShareCount(post.getShareCount() != null ? post.getShareCount() : 0);
        info.setLikeCount(post.getLikeCount() != null ? post.getLikeCount() : 0);
        info.setCreateTime(post.getCreatedAt());
        return info;
    }

    /**
     * 创建歌曲资源信息（完整版，包含音频URL）
     * @param songId   歌曲ID
     * @param title    歌曲名
     * @param artist   歌手
     * @param audioUrl 音频文件URL
     * @return ResourceInfo
     */
    public static ResourceInfo createSong(Long songId, String title, String artist, String audioUrl) {
        ResourceInfo info = new ResourceInfo();
        info.setType("song");
        info.setId(songId);
        info.setTitle(title);
        info.setArtist(artist);
        info.setAudioUrl(audioUrl);   // 关键：设置音频URL
        return info;
    }

    // 保留原有兼容方法（不带audioUrl，但会置空）
    public static ResourceInfo createSong(Long songId, String title, String artist) {
        return createSong(songId, title, artist, null);
    }

    public static ResourceInfo createEvent(Long eventId, String title, String location,
                                           LocalDateTime startTime) {
        ResourceInfo info = new ResourceInfo();
        info.setType("event");
        info.setId(eventId);
        info.setTitle(title);
        info.setLocation(location);
        info.setStartTime(startTime);
        return info;
    }

    public static ResourceInfo createTopic(Long topicId, String title, String tag) {
        ResourceInfo info = new ResourceInfo();
        info.setType("topic");
        info.setId(topicId);
        info.setTitle(title);
        info.setTag(tag);
        return info;
    }
}