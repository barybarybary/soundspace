package com.itheima.soundscape1.entry;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "shop_info")
public class ShopInfo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "shop_name", nullable = false, length = 100)
    private String shopName;

    @Column(name = "shop_desc", length = 500)
    private String shopDesc;

    @Column(name = "create_time")
    private LocalDateTime createTime;

    @Column(name = "status", length = 20)
    private String status = "active"; // active, inactive

    @Column(name = "total_orders")
    private Integer totalOrders = 0;

    @Column(name = "total_revenue", precision = 10, scale = 2)
    private BigDecimal totalRevenue = BigDecimal.ZERO;

    @Column(name = "active_products")
    private Integer activeProducts = 0;

    @Column(name = "customer_rating", precision = 3, scale = 2)
    private BigDecimal customerRating = new BigDecimal("5.00");

    @Column(name = "is_open")
    private Boolean isOpen = true;

    @Column(name = "close_reason", length = 500)
    private String closeReason;

    @Column(name = "expected_reopen_time")
    private LocalDateTime expectedReopenTime;

    // ============ 新增字段 ============
    @Column(name = "delivery_methods", columnDefinition = "TEXT")
    private String deliveryMethods; // JSON字符串，例如 ["快递","同城配送"]

    @Transient
    private List<String> deliveryMethodList; // 不持久化，仅用于数据传输

    // 关联用户信息（非持久化）
    @Transient
    private String username;

    // 构造函数
    public ShopInfo() {
        this.createTime = LocalDateTime.now();
        this.isOpen = true;
    }

    public ShopInfo(Long userId, String shopName) {
        this.userId = userId;
        this.shopName = shopName;
        this.createTime = LocalDateTime.now();
        this.isOpen = true;
    }

    // ============ Getter 和 Setter ============
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = shopName; }

    public String getShopDesc() { return shopDesc; }
    public void setShopDesc(String shopDesc) { this.shopDesc = shopDesc; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getTotalOrders() { return totalOrders; }
    public void setTotalOrders(Integer totalOrders) { this.totalOrders = totalOrders; }

    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }

    public Integer getActiveProducts() { return activeProducts; }
    public void setActiveProducts(Integer activeProducts) { this.activeProducts = activeProducts; }

    public BigDecimal getCustomerRating() { return customerRating; }
    public void setCustomerRating(BigDecimal customerRating) { this.customerRating = customerRating; }

    public Boolean getIsOpen() { return isOpen; }
    public void setIsOpen(Boolean isOpen) { this.isOpen = isOpen; }

    public String getCloseReason() { return closeReason; }
    public void setCloseReason(String closeReason) { this.closeReason = closeReason; }

    public LocalDateTime getExpectedReopenTime() { return expectedReopenTime; }
    public void setExpectedReopenTime(LocalDateTime expectedReopenTime) { this.expectedReopenTime = expectedReopenTime; }

    public String getDeliveryMethods() { return deliveryMethods; }
    public void setDeliveryMethods(String deliveryMethods) { this.deliveryMethods = deliveryMethods; }

    public List<String> getDeliveryMethodList() { return deliveryMethodList; }
    public void setDeliveryMethodList(List<String> deliveryMethodList) { this.deliveryMethodList = deliveryMethodList; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    @Override
    public String toString() {
        return "ShopInfo{" +
                "id=" + id +
                ", userId=" + userId +
                ", shopName='" + shopName + '\'' +
                ", shopDesc='" + shopDesc + '\'' +
                ", createTime=" + createTime +
                ", status='" + status + '\'' +
                ", totalOrders=" + totalOrders +
                ", totalRevenue=" + totalRevenue +
                ", activeProducts=" + activeProducts +
                ", customerRating=" + customerRating +
                ", isOpen=" + isOpen +
                ", closeReason='" + closeReason + '\'' +
                ", expectedReopenTime=" + expectedReopenTime +
                ", deliveryMethods='" + deliveryMethods + '\'' +
                '}';
    }
}