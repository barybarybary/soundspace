package com.itheima.soundscape1.entry;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 100)
    private String password;

    @Column(nullable = true, unique = true, length = 100)
    private String email;

    @Column(name = "user_type", nullable = false, length = 20)
    private String userType = "user";

    @Column(name = "phone_number", length = 15, unique = true)
    private String phoneNumber;

    @Column(name = "type_apply_status", length = 20)
    private String typeApplyStatus;

    @Column(name = "type_apply_time")
    private LocalDateTime typeApplyTime;

    @Column(name = "type_approve_time")
    private LocalDateTime typeApproveTime;

    // 头像相关字段
    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(name = "avatar_key", length = 200)
    private String avatarKey;

    @Column(name = "avatar_updated_time")
    private LocalDateTime avatarUpdatedTime;

    // 封禁功能字段
    @Column(name = "is_banned")
    private Boolean isBanned = false;

    @Column(name = "ban_reason", length = 500)
    private String banReason;

    @Column(name = "banned_at")
    private LocalDateTime bannedAt;

    @Column(name = "banned_until")
    private LocalDateTime bannedUntil;

    @Column(name = "banned_by")
    private Long bannedBy;

    // ====== 新增：创建时间和更新时间 ======
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    // ====== 新增结束 ======

    @Transient
    private String verificationCode;

    // 构造器
    public User() {}

    public User(String username, String password, String email) {
        this.username = username;
        this.password = password;
        this.email = email;
        this.userType = "user";
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getUserType() { return userType; }
    public void setUserType(String userType) { this.userType = userType; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getTypeApplyStatus() { return typeApplyStatus; }
    public void setTypeApplyStatus(String typeApplyStatus) { this.typeApplyStatus = typeApplyStatus; }

    public LocalDateTime getTypeApplyTime() { return typeApplyTime; }
    public void setTypeApplyTime(LocalDateTime typeApplyTime) { this.typeApplyTime = typeApplyTime; }

    public LocalDateTime getTypeApproveTime() { return typeApproveTime; }
    public void setTypeApproveTime(LocalDateTime typeApproveTime) { this.typeApproveTime = typeApproveTime; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getAvatarKey() { return avatarKey; }
    public void setAvatarKey(String avatarKey) { this.avatarKey = avatarKey; }

    public LocalDateTime getAvatarUpdatedTime() { return avatarUpdatedTime; }
    public void setAvatarUpdatedTime(LocalDateTime avatarUpdatedTime) { this.avatarUpdatedTime = avatarUpdatedTime; }

    // 封禁字段
    public Boolean getIsBanned() { return isBanned; }
    public void setIsBanned(Boolean isBanned) { this.isBanned = isBanned; }

    public String getBanReason() { return banReason; }
    public void setBanReason(String banReason) { this.banReason = banReason; }

    public LocalDateTime getBannedAt() { return bannedAt; }
    public void setBannedAt(LocalDateTime bannedAt) { this.bannedAt = bannedAt; }

    public LocalDateTime getBannedUntil() { return bannedUntil; }
    public void setBannedUntil(LocalDateTime bannedUntil) { this.bannedUntil = bannedUntil; }

    public Long getBannedBy() { return bannedBy; }
    public void setBannedBy(Long bannedBy) { this.bannedBy = bannedBy; }

    // ====== 新增字段的getter/setter ======
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    // ====== 新增结束 ======

    public String getVerificationCode() { return verificationCode; }
    public void setVerificationCode(String verificationCode) { this.verificationCode = verificationCode; }
}