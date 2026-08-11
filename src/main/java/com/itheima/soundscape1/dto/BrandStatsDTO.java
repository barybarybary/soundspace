package com.itheima.soundscape1.dto;

import lombok.Data;

@Data
public class BrandStatsDTO {
    private Long brandId;
    private String brandName;
    private Integer totalProducts;
    private Double averageRating;
    private Integer totalSales;
    private Integer reviewCount;
    private Integer totalStock;
    private Integer hotProducts;
}