package com.itheima.soundscape1.dto;

import java.math.BigDecimal;

public class OrderStatsDTO {
    private long totalOrders;
    private BigDecimal totalRevenue;

    public OrderStatsDTO() {}

    public OrderStatsDTO(long totalOrders, BigDecimal totalRevenue) {
        this.totalOrders = totalOrders;
        this.totalRevenue = totalRevenue;
    }

    // getters and setters
    public long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
}