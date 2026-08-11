package com.itheima.soundscape1.entry;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "musician")
@Data
public class Musician {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "avatar", length = 500)
    private String avatar;

    @Column(name = "fans")
    private Long fans = 0L;

    @Column(name = "songs")
    private Integer songs = 0;

    @Column(name = "albums")
    private Integer albums = 0;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(name = "created")
    private LocalDateTime created;

    @Column(name = "updated")
    private LocalDateTime updated;

    @Column(name = "user_id", nullable = false)
    private Long userId;          // 关联的用户ID，0表示无关联用户（平台自动生成）

    @Transient
    private Boolean following = false;

    @PrePersist
    protected void onCreate() {
        created = LocalDateTime.now();
        updated = LocalDateTime.now();
        if (userId == null) {
            userId = 0L; // 默认0，表示无关联
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updated = LocalDateTime.now();
    }
}