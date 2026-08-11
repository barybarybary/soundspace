package com.itheima.soundscape1.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class CartItemDTO {
    private Long id;
    private Long productId;
    private String productName;
    private String cover;
    private BigDecimal price;
    private Integer quantity;
    private Integer stock;
    private Boolean selected;
    private Long variantId;
    private String selectedColor;
    private String selectedSize;
    private String variantName;
    private BigDecimal subtotal;
    // 新增店铺名称字段
    private String shopName;
}