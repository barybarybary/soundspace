package com.itheima.soundscape1.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class ProductVariantDTO {
    private Long id;
    private String name;
    private String color;
    private String size;
    private BigDecimal price;
    private Integer stock;
    private String sku;
}