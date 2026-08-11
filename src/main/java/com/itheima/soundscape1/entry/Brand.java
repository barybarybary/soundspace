package com.itheima.soundscape1.entry;

import lombok.Data;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "brand")
public class Brand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "logo", length = 500)
    private String logo;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "website", length = 200)
    private String website;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(name = "is_recommended")
    private Boolean isRecommended = false;

    @Column(name = "is_official")
    private Boolean isOfficial = false;

    // 新增：是否上架（true: 上架, false: 下架）
    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}