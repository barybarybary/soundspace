package com.itheima.soundscape1.entry;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "reports")
@Data
public class Report {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "target_type", nullable = false, length = 20)
    private String targetType; // post, comment, user

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @Column(name = "category", nullable = false, length = 50)
    private String category = "other"; // spam, violence, pornography, harassment, illegal, other

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason; // 当category为"other"时必填

    @Column(name = "status", length = 20)
    private String status = "pending"; // pending, resolved, ignored

    @Column(name = "handle_action", length = 50)
    private String handleAction; // delete_post, warn_user, ignore

    @Column(name = "admin_id")
    private Long adminId;

    @Column(name = "handle_remark", columnDefinition = "TEXT")
    private String handleRemark;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "handled_at")
    private LocalDateTime handledAt;
}