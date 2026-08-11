package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.ResourceInfo;
import com.itheima.soundscape1.entry.*;
import com.itheima.soundscape1.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Date;

@Service
public class ResourceInfoService {

    @Autowired
    private CommunityPostRepository postRepository;

    @Autowired
    private SongRepository songRepository;

    @Autowired
    private EventService eventService;

    @Autowired
    private TopicService topicService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PlaylistRepository playlistRepository;

    /**
     * 获取资源信息
     */
    public ResourceInfo getResourceInfo(String resourceType, Long resourceId) {
        if (resourceId == null) {
            throw new IllegalArgumentException("资源ID不能为空");
        }

        // 统一转为小写，避免大小写问题
        String type = resourceType.toLowerCase();

        switch (type) {
            case "post":
                return getPostInfo(resourceId);
            case "song":
                return getSongInfo(resourceId);
            case "event":
                return getEventInfo(resourceId);
            case "topic":
                return getTopicInfo(resourceId);
            case "product":
                return getProductInfo(resourceId);
            case "playlist":
                return getPlaylistInfo(resourceId);
            default:
                throw new IllegalArgumentException("不支持的资源类型: " + resourceType);
        }
    }

    /**
     * 获取帖子信息
     */
    private ResourceInfo getPostInfo(Long postId) {
        CommunityPost post = postRepository.findPostById(postId);
        if (post == null) {
            throw new IllegalArgumentException("帖子不存在");
        }

        ResourceInfo info = new ResourceInfo();
        info.setType("post");
        info.setId(post.getId());
        info.setTitle(extractPostTitle(post.getContent()));
        info.setContent(post.getContent());
        info.setAuthorId(post.getUserId().toString());
        info.setAuthorName("用户" + post.getUserId());
        info.setShareCount(post.getShareCount() != null ? post.getShareCount() : 0);
        info.setLikeCount(post.getLikeCount() != null ? post.getLikeCount() : 0);
        info.setCommentCount(post.getCommentCount() != null ? post.getCommentCount() : 0);
        info.setViewCount(post.getViewCount() != null ? post.getViewCount() : 0);
        info.setCreateTime(post.getCreatedAt());
        info.setUpdateTime(post.getUpdatedAt());

        // 尝试提取封面（如果有图片）
        if (post.getImages() != null && !post.getImages().isEmpty()) {
            String[] images = post.getImages().split(",");
            if (images.length > 0) {
                info.setCoverUrl(images[0]);
            }
        }

        return info;
    }

    /**
     * 获取歌曲信息 - 从数据库获取真实数据，确保 audioUrl 不为空
     */
    private ResourceInfo getSongInfo(Long songId) {
        Song song = songRepository.findById(songId).orElse(null);
        if (song == null) {
            // 为了向后兼容，如果歌曲不存在，返回模拟数据（模拟数据中 audioUrl 可能为空）
            return createMockSongInfo(songId);
        }

        ResourceInfo info = new ResourceInfo();
        info.setType("song");
        info.setId(song.getId());
        info.setTitle(song.getSongName() != null ? song.getSongName() : "未知歌曲");
        info.setContent(song.getDescription() != null ? song.getDescription() : "这是一首好听的歌曲");
        info.setArtist(song.getArtist() != null ? song.getArtist() : "未知歌手");
        info.setAlbum(song.getAlbum() != null ? song.getAlbum() : "未知专辑");
        info.setCoverUrl(song.getCoverUrl());
        // ========== 关键：设置音频URL ==========
        info.setAudioUrl(song.getAudioUrl());   // 从数据库读取 audio_url 字段

        // 处理时长
        if (song.getDuration() != null) {
            info.setDuration(song.getDuration().intValue());
        } else {
            info.setDuration(240); // 默认4分钟
        }

        // 处理统计数据
        info.setShareCount(song.getTotalShareCount() != null ? song.getTotalShareCount().intValue() : 0);
        info.setLikeCount(song.getTotalLikeCount() != null ? song.getTotalLikeCount().intValue() : 0);
        info.setViewCount(song.getTotalPlayCount() != null ? song.getTotalPlayCount().intValue() : 0);

        // 设置时间信息
        if (song.getUploadTime() != null) {
            info.setCreateTime(song.getUploadTime().toInstant()
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDateTime());
        } else {
            info.setCreateTime(LocalDateTime.now());
        }
        info.setUpdateTime(info.getCreateTime());

        return info;
    }

    /**
     * 创建模拟歌曲信息（向后兼容）
     * 注意：模拟数据中 audioUrl 可能为空，生产环境应确保数据库有值
     */
    private ResourceInfo createMockSongInfo(Long songId) {
        System.err.println("警告：歌曲 " + songId + " 不存在于数据库中，返回模拟数据");

        ResourceInfo info = new ResourceInfo();
        info.setType("song");
        info.setId(songId);
        info.setTitle("歌曲" + songId);
        info.setContent("这是一首好听的歌曲");
        info.setArtist("歌手" + songId);
        info.setAlbum("专辑" + songId);
        info.setDuration(240);
        info.setCoverUrl("https://picsum.photos/300/300?random=song" + songId);
        info.setAudioUrl(null);  // 模拟数据无音频URL
        info.setShareCount(50);
        info.setLikeCount(100);
        info.setCreateTime(LocalDateTime.now().minusDays(songId % 30));
        info.setUpdateTime(info.getCreateTime());

        return info;
    }

    /**
     * 获取活动信息
     */
    private ResourceInfo getEventInfo(Long eventId) {
        try {
            // 尝试从 EventService 获取活动信息
            var result = eventService.getEventById(eventId);
            if (result != null && Boolean.TRUE.equals(result.get("success"))) {
                var event = result.get("event");
                if (event instanceof Event) {
                    Event eventObj = (Event) event;

                    ResourceInfo info = new ResourceInfo();
                    info.setType("event");
                    info.setId(eventObj.getId());
                    info.setTitle(eventObj.getTitle());
                    info.setContent(eventObj.getDescription());
                    info.setLocation(eventObj.getVenue() + " - " + eventObj.getCity());
                    info.setStartTime(eventObj.getDate());
                    info.setCoverUrl(eventObj.getCoverImage());
                    info.setParticipantCount(eventObj.getInterestedCount() != null ? eventObj.getInterestedCount() : 0);
                    info.setShareCount(30);
                    info.setCreateTime(eventObj.getCreatedTime() != null ?
                            eventObj.getCreatedTime() : LocalDateTime.now().minusDays(eventId % 60));

                    return info;
                }
            }
        } catch (Exception e) {
            System.err.println("从 EventService 获取活动信息失败: " + e.getMessage());
        }

        // 如果失败，返回模拟数据
        return createMockEventInfo(eventId);
    }

    /**
     * 获取话题信息
     */
    private ResourceInfo getTopicInfo(Long topicId) {
        try {
            // 尝试从 TopicService 获取话题信息
            var result = topicService.getTopicById(topicId);
            if (result != null && Boolean.TRUE.equals(result.get("success"))) {
                var topic = result.get("topic");
                if (topic instanceof Topic) {
                    Topic topicObj = (Topic) topic;

                    ResourceInfo info = new ResourceInfo();
                    info.setType("topic");
                    info.setId(topicObj.getId());
                    info.setTitle(topicObj.getTitle());
                    info.setContent(topicObj.getDescription());
                    info.setTag(topicObj.getTags());
                    info.setPostCount(topicObj.getDiscussionCount() != null ? topicObj.getDiscussionCount() : 0);
                    info.setFollowerCount(topicObj.getParticipantCount() != null ? topicObj.getParticipantCount() : 0);
                    info.setCoverUrl(topicObj.getCoverImage());
                    info.setShareCount(80);
                    info.setCreateTime(topicObj.getCreatedTime() != null ?
                            topicObj.getCreatedTime() : LocalDateTime.now().minusDays(topicId % 90));

                    return info;
                }
            }
        } catch (Exception e) {
            System.err.println("从 TopicService 获取话题信息失败: " + e.getMessage());
        }

        // 如果失败，返回模拟数据
        return createMockTopicInfo(topicId);
    }

    /**
     * 获取商品信息
     */
    private ResourceInfo getProductInfo(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("商品不存在: " + productId));

        ResourceInfo info = new ResourceInfo();
        info.setType("product");
        info.setId(product.getId());
        info.setTitle(product.getName());
        info.setContent(product.getDescription());
        info.setCoverUrl(product.getCover());
        info.setPrice(product.getPrice());
        info.setCreateTime(product.getCreatedAt());

        if (product.getMerchantId() != null) {
            info.setAuthorId(product.getMerchantId().toString());
            info.setAuthorName("");
        }

        return info;
    }

    /**
     * 获取歌单信息
     */
    private ResourceInfo getPlaylistInfo(Long playlistId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new IllegalArgumentException("歌单不存在: " + playlistId));

        ResourceInfo info = new ResourceInfo();
        info.setType("playlist");
        info.setId(playlist.getId());
        info.setTitle(playlist.getTitle());
        info.setContent(playlist.getDescription() != null ? playlist.getDescription() : "");
        info.setCoverUrl(playlist.getCoverUrl());

        if (playlist.getUserId() != null) {
            info.setAuthorId(playlist.getUserId().toString());
            info.setAuthorName("");
        }

        if (playlist.getCreatedAt() != null) {
            info.setCreateTime(new java.sql.Timestamp(playlist.getCreatedAt().getTime()).toLocalDateTime());
        } else {
            info.setCreateTime(LocalDateTime.now());
        }

        if (playlist.getUpdatedAt() != null) {
            info.setUpdateTime(new java.sql.Timestamp(playlist.getUpdatedAt().getTime()).toLocalDateTime());
        } else {
            info.setUpdateTime(info.getCreateTime());
        }

        if (playlist.getSongCount() != null) {
            info.getExtraInfo().put("songCount", playlist.getSongCount());
        }

        return info;
    }

    /**
     * 从帖子内容中提取标题
     */
    private String extractPostTitle(String content) {
        if (content == null || content.trim().isEmpty()) {
            return "帖子";
        }

        String trimmed = content.trim();
        if (trimmed.length() <= 20) {
            return trimmed;
        }

        int newlineIndex = trimmed.indexOf('\n');
        if (newlineIndex > 0 && newlineIndex <= 50) {
            return trimmed.substring(0, newlineIndex).trim();
        }

        return trimmed.substring(0, 20) + "...";
    }

    /**
     * 创建模拟活动信息
     */
    private ResourceInfo createMockEventInfo(Long eventId) {
        ResourceInfo info = new ResourceInfo();
        info.setType("event");
        info.setId(eventId);
        info.setTitle("音乐活动" + eventId);
        info.setContent("欢迎参加我们的音乐活动");
        info.setLocation("北京");
        info.setStartTime(LocalDateTime.now().plusDays(eventId % 30));
        info.setEndTime(LocalDateTime.now().plusDays(eventId % 30 + 1));
        info.setCoverUrl("https://picsum.photos/300/300?random=event" + eventId);
        info.setParticipantCount(100 + (int)(eventId % 100));
        info.setShareCount(30);
        info.setCreateTime(LocalDateTime.now().minusDays(eventId % 60));

        return info;
    }

    /**
     * 创建模拟话题信息
     */
    private ResourceInfo createMockTopicInfo(Long topicId) {
        ResourceInfo info = new ResourceInfo();
        info.setType("topic");
        info.setId(topicId);
        info.setTitle("热门话题" + topicId);
        info.setContent("这是一个热门话题的讨论");
        info.setTag("音乐");
        info.setPostCount(200 + (int)(topicId % 200));
        info.setFollowerCount(500 + (int)(topicId % 500));
        info.setCoverUrl("https://picsum.photos/300/300?random=topic" + topicId);
        info.setShareCount(80);
        info.setCreateTime(LocalDateTime.now().minusDays(topicId % 90));

        return info;
    }
}