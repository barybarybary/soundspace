package com.itheima.soundscape1.dto;

import java.util.List;



public class DashboardDTO {
    private MetricsDTO metrics;
    private List<ChartDataDTO> userTrend;           // 用户增长趋势
    private List<ChartDataDTO> revenueDistribution; // 收入分布
    private List<ActivityDTO> recentActivities;     // 最近活动

    public DashboardDTO() {
    }

    // getters and setters
    public MetricsDTO getMetrics() { return metrics; }
    public void setMetrics(MetricsDTO metrics) { this.metrics = metrics; }
    public List<ChartDataDTO> getUserTrend() { return userTrend; }
    public void setUserTrend(List<ChartDataDTO> userTrend) { this.userTrend = userTrend; }
    public List<ChartDataDTO> getRevenueDistribution() { return revenueDistribution; }
    public void setRevenueDistribution(List<ChartDataDTO> revenueDistribution) { this.revenueDistribution = revenueDistribution; }
    public List<ActivityDTO> getRecentActivities() { return recentActivities; }
    public void setRecentActivities(List<ActivityDTO> recentActivities) { this.recentActivities = recentActivities; }
}