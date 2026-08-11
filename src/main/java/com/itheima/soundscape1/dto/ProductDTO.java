package com.itheima.soundscape1.dto;

import com.itheima.soundscape1.entry.ProductType;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ProductDTO {
    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private String cover;
    private List<String> detailImages;
    private ProductType type;
    private Integer stock;
    private Integer sales;
    private Double discount;
    private Boolean isHot;
    private Long categoryId;
    private String categoryName;
    private Double rating;
    private Integer ratingCount;
    private List<ProductVariantDTO> variants;
    private Long brandId;
    private String brandName;

    // 店铺名字字段
    private String shopName;

    // 店铺发货方式列表
    private List<String> deliveryMethods;

    // ============ 票务专用字段 ============
    private String artist;           // 艺人
    private String city;             // 城市
    private String venue;            // 场馆
    private LocalDateTime eventDate; // 演出时间
    private BigDecimal maxPrice;     // 最高票价
    private Boolean presale;         // 是否预售

    // ============ 新增状态字段 ============
    private String status;           // published, unpublished

    // 类型显示名称的便捷方法
    public String getTypeDisplayName() {
        return type != null ? type.toString() : "";
    }
}