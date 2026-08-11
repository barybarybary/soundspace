package com.itheima.soundscape1.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class MerchantOrderSummaryDTO {
    private BigDecimal totalIncome;      // 总收入
    private Double incomeGrowth;         // 较昨日增长（百分比）
    private Long totalOrders;           // 总订单数
    private Double ordersGrowth;        // 较昨日增长（百分比）
    private Long totalProducts;         // 商品总数（调用产品服务）
    private Long activeProducts;        // 在售商品数
}