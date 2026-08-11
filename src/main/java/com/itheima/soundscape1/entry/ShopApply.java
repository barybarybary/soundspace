package com.itheima.soundscape1.entry;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "shop_apply")
public class ShopApply {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "shop_name", nullable = false, length = 100)
    private String shopName;

    @Column(name = "apply_time")
    private LocalDateTime applyTime;

    @Column(name = "status", length = 20)
    private String status = "pending"; // pending, approved, rejected

    @Column(name = "admin_remark", length = 500)
    private String adminRemark;

    // 关联用户信息（用于查询时获取用户名）
    @Transient
    private String username;

    @Transient
    private String email;

    @Transient
    private String userType; // 新增：用户类型字段，方便管理员查看

    // 构造函数
    public ShopApply() {
        this.applyTime = LocalDateTime.now();
    }

    public ShopApply(Long userId, String shopName) {
        this.userId = userId;
        this.shopName = shopName;
        this.applyTime = LocalDateTime.now();
    }

    // Getter和Setter
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = shopName; }

    public LocalDateTime getApplyTime() { return applyTime; }
    public void setApplyTime(LocalDateTime applyTime) { this.applyTime = applyTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAdminRemark() { return adminRemark; }
    public void setAdminRemark(String adminRemark) { this.adminRemark = adminRemark; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getUserType() { return userType; }
    public void setUserType(String userType) { this.userType = userType; }

    @Override
    public String toString() {
        return "ShopApply{" +
                "id=" + id +
                ", userId=" + userId +
                ", shopName='" + shopName + '\'' +
                ", applyTime=" + applyTime +
                ", status='" + status + '\'' +
                ", adminRemark='" + adminRemark + '\'' +
                '}';
    }
}