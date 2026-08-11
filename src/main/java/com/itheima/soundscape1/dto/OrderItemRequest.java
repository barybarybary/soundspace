package com.itheima.soundscape1.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class OrderItemRequest {
    private Long productId;
    private String productName;
    private String cover;
    private BigDecimal price;
    private Integer quantity;
    private String selectedColor;
    private String selectedSize;
    private Long variantId;
}