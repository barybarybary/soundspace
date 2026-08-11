// CommunityPost.java - 添加热度相关字段
package com.itheima.soundscape1.entry;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "community_posts")
@Data
public class CommunityPost {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "type", length = 20)
    private String type = "text"; // text, audio, video, comment, post

    @Column(name = "song_id")
    private Long songId;

    @Column(name = "post_id")
    private Long postId;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "like_count")
    private Integer likeCount = 0;

    @Column(name = "comment_count")
    private Integer commentCount = 0;

    @Column(name = "share_count")
    private Integer shareCount = 0;

    // ===== 热度相关字段 =====
    @Column(name = "view_count")
    private Integer viewCount = 0;

    @Column(name = "hot_score")
    private Integer hotScore = 0;

    @Column(name = "is_recommended")
    private Boolean isRecommended = false;

    @Column(name = "recommend_reason")
    private String recommendReason;

    @Column(name = "hot_updated_at")
    private LocalDateTime hotUpdatedAt;
    // =====================

    @Column(name = "is_pinned")
    private Boolean isPinned = false;

    @Column(name = "is_deleted")
    private Boolean isDeleted = false;

    // ===== 其他业务字段 =====
    @Column(name = "topics", columnDefinition = "TEXT")
    private String topics; // 用逗号分隔的话题，如 "音乐分享,今日推荐"

    @Column(name = "location", length = 100)
    private String location;

    @Column(name = "shared_product_id")
    private Long sharedProductId;

    @Column(name = "images", columnDefinition = "TEXT")
    private String images; // 用逗号分隔的图片URL
    // =====================

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "created_time")
    private LocalDateTime createdTime;
}