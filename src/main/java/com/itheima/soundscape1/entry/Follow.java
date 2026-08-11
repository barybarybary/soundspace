// file name: Follow.java
package com.itheima.soundscape1.entry;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "follow")
public class Follow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "userid", nullable = false)
    private Long followerId;

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @Column(name = "target_type", nullable = false, length = 50)
    private String targetType;

    @Column(name = "created")
    private LocalDateTime created;

    @PrePersist
    protected void onCreate() {
        if (created == null) {
            created = LocalDateTime.now();
        }
    }

    // Constructors
    public Follow() {
    }

    public Follow(Long followerId, Long targetId, String targetType) {
        this.followerId = followerId;
        this.targetId = targetId;
        this.targetType = targetType;
        this.created = LocalDateTime.now();
    }

    // 保留旧构造方法（兼容用户关注用户）
    public Follow(Long followerId, Long targetId) {
        this.followerId = followerId;
        this.targetId = targetId;
        this.targetType = "user";
        this.created = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFollowerId() {
        return followerId;
    }

    public void setFollowerId(Long followerId) {
        this.followerId = followerId;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    // 兼容旧代码：getFollowingId 和 setFollowingId
    public Long getFollowingId() {
        return targetId;
    }

    public void setFollowingId(Long followingId) {
        this.targetId = followingId;
    }

    public LocalDateTime getCreated() {
        return created;
    }

    public void setCreated(LocalDateTime created) {
        this.created = created;
    }

    @Override
    public String toString() {
        return "Follow{" +
                "id=" + id +
                ", followerId=" + followerId +
                ", targetId=" + targetId +
                ", targetType='" + targetType + '\'' +
                ", created=" + created +
                '}';
    }
}