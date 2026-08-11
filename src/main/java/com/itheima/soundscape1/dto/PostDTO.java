package com.itheima.soundscape1.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class PostDTO {
    private Long id;
    private Long userId;
    private String userName;
    private String userAvatar;
    private String userType;
    private String content;
    private Integer likeCount;
    private Integer commentCount;
    private Integer shareCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean isPinned;
    private Boolean isLiked;

    // ===== 新增字段：帖子类型 =====
    private String type;          // post, audio, product, video等

    // ===== 原有字段 =====
    private List<String> topics;
    private String location;
    private Long sharedProductId;
    private List<String> images;

    // ===== 新增商品字段 =====
    private String sharedProductName;
    private BigDecimal sharedProductPrice;
    private String sharedProductCover;

    // ===== 热度管理字段 =====
    private Integer viewCount;
    private Integer hotScore;
    private Boolean isRecommended;
    private String recommendReason;

    // ===== 歌曲相关字段 =====
    private Long songId;
    private String songName;
    private String songArtist;
    private String songCover;
    private String songAudioUrl;

    // 创建请求
    @Data
    public static class CreateRequest {
        private String content;
        private List<String> topics;      // 话题
        private String location;          // 位置
        private Long sharedProductId;     // 商品ID
        private List<String> images;      // 图片
        private Long songId;              // 歌曲ID（新增）
    }

    // 响应包装类
    @Data
    public static class PostResponse {
        private Boolean success;
        private String message;
        private PostDTO data;

        public static PostResponse success(PostDTO post) {
            return success(post, "操作成功");
        }

        public static PostResponse success(PostDTO post, String message) {
            PostResponse response = new PostResponse();
            response.setSuccess(true);
            response.setMessage(message);
            response.setData(post);
            return response;
        }
    }

    // 帖子列表响应
    @Data
    public static class PostListResponse {
        private Boolean success;
        private String message;
        private List<PostDTO> data;
        private Long total;
        private Integer page;
        private Integer size;

        public static PostListResponse success(List<PostDTO> posts, Long total, Integer page, Integer size) {
            PostListResponse response = new PostListResponse();
            response.setSuccess(true);
            response.setMessage("获取成功");
            response.setData(posts);
            response.setTotal(total);
            response.setPage(page);
            response.setSize(size);
            return response;
        }
    }

    // 热度设置请求
    @Data
    public static class SetHotScoreRequest {
        private Integer hotScore;
        private String reason;
    }

    // 批量设置热度请求
    @Data
    public static class BatchSetHotScoreRequest {
        private List<HotScoreUpdate> updates;
        private String reason;

        @Data
        public static class HotScoreUpdate {
            private Long postId;
            private Integer hotScore;
        }
    }

    // 推荐设置请求
    @Data
    public static class RecommendRequest {
        private Boolean recommended;
        private String reason;
    }

    // 热度统计响应
    @Data
    public static class HotStatsResponse {
        private Long recommendedCount;
        private Long highHotCount;
        private Long totalPosts;
        private Double avgHotScore;
        private List<HotTrend> hotTrends;

        @Data
        public static class HotTrend {
            private String date;
            private Double avgHotScore;
            private Long postCount;
        }
    }

    // 批量操作结果
    @Data
    public static class BatchResult {
        private Long postId;
        private Boolean success;
        private String message;
    }
}