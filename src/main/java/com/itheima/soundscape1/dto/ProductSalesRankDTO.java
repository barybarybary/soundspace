package com.itheima.soundscape1.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class ProductSalesRankDTO {
    private Long productId;
    private String productName;
    private String cover;
    private Long salesCount;            // 销量
    private BigDecimal salesAmount;     // 销售额
}