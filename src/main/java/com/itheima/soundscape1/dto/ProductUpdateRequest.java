package com.itheima.soundscape1.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ProductUpdateRequest {
    private Long productId;   // 商品ID
    private Long merchantId;  // 商家ID
    private Long brandId;     // 品牌ID（可选）
    private String name;
    private String category;  // 前端分类：merchandise, album, gift, vip, ticket
    private BigDecimal price;
    private boolean hasDiscount;
    private Double discount;  // 折扣百分比，如80表示8折
    private Integer stock;
    private String description;
    private String cover;
    private LocalDateTime discountEndTime; // 折扣结束时间

    // ============ 新增票务专用字段 ============
    private String artist;           // 艺人
    private String city;             // 城市
    private String venue;            // 场馆
    private LocalDateTime eventDate; // 演出时间
    private BigDecimal maxPrice;     // 最高票价
    private Boolean presale;         // 是否预售（默认 false）

    // 可选：简单验证方法（可根据需要添加）
    public boolean isValid() {
        return productId != null
                && merchantId != null
                && name != null && !name.trim().isEmpty()
                && category != null && !category.trim().isEmpty()
                && price != null && price.compareTo(BigDecimal.ZERO) > 0
                && stock != null && stock >= 0;
    }
}