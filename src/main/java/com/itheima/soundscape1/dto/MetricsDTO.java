package com.itheima.soundscape1.dto;

import java.math.BigDecimal;

public class MetricsDTO {
    private long totalUsers;
    private long totalSongs;
    private long totalOrders;
    private BigDecimal totalRevenue;

    public MetricsDTO() {
    }

    public MetricsDTO(long totalUsers, long totalSongs, long totalOrders, BigDecimal totalRevenue) {
        this.totalUsers = totalUsers;
        this.totalSongs = totalSongs;
        this.totalOrders = totalOrders;
        this.totalRevenue = totalRevenue;
    }

    // getters and setters
    public long getTotalUsers() { return totalUsers; }
    public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }
    public long getTotalSongs() { return totalSongs; }
    public void setTotalSongs(long totalSongs) { this.totalSongs = totalSongs; }
    public long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
}