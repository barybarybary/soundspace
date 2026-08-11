package com.itheima.soundscape1.entry;

import lombok.Data;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Entity
@Table(name = "product")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;

    @Column(precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "original_price", precision = 10, scale = 2)
    private BigDecimal originalPrice;

    private String cover;

    @Column(name = "detail_images")
    private String detailImages;

    @Enumerated(EnumType.STRING)
    private ProductType type;

    private Integer stock;
    private Integer sales;

    private Double discount; // 折扣百分比，如80表示8折

    @Column(name = "is_hot")
    private Boolean isHot;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToOne
    @JoinColumn(name = "brand_id")
    private Brand brand;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL)
    private List<ProductVariant> variants;

    @Column(columnDefinition = "decimal(3,2) default 0.00")
    private Double rating;

    @Column(name = "rating_count")
    private Integer ratingCount;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ============ 已有字段（商家相关） ============

    @Column(name = "merchant_id")
    private Long merchantId; // 商家用户ID

    @Column(name = "shop_id")
    private Long shopId; // 店铺ID

    @Column(name = "status", length = 20)
    private String status = "published"; // 商品状态：published, unpublished

    @Column(name = "discount_end_time")
    private LocalDateTime discountEndTime; // 折扣结束时间

    // ============ 新增票务专用字段 ============

    @Column(name = "artist")
    private String artist; // 艺人

    @Column(name = "city")
    private String city; // 城市

    @Column(name = "venue")
    private String venue; // 场馆

    @Column(name = "event_date")
    private LocalDateTime eventDate; // 演出时间

    @Column(name = "max_price", precision = 10, scale = 2)
    private BigDecimal maxPrice; // 最高票价

    @Column(name = "presale")
    private Boolean presale; // 是否预售

    // 构造函数
    public Product() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.status = "published";
        this.stock = 0;
        this.sales = 0;
        this.rating = 0.0;
        this.ratingCount = 0;
        this.isHot = false;
        this.presale = false; // 默认非预售
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) {
            status = "published";
        }
        if (stock == null) {
            stock = 0;
        }
        if (sales == null) {
            sales = 0;
        }
        if (presale == null) {
            presale = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // 计算折扣价格的方法
    public BigDecimal getDiscountPrice() {
        if (discount != null && discount > 0 && discount <= 100) {
            BigDecimal discountRate = new BigDecimal(discount)
                    .divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
            BigDecimal original = originalPrice != null ? originalPrice : price;
            if (original == null) return BigDecimal.ZERO;
            return original.multiply(discountRate)
                    .setScale(2, RoundingMode.HALF_UP);
        }
        return price != null ? price : BigDecimal.ZERO;
    }

    // 检查折扣是否有效
    public boolean isDiscountValid() {
        if (discount == null || discount <= 0 || discount > 100) {
            return false;
        }
        if (discountEndTime != null) {
            return LocalDateTime.now().isBefore(discountEndTime);
        }
        return true;
    }
}