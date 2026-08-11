package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardService {

    @Autowired
    private UserService userService;
    @Autowired
    private SongSyncService songService;
    @Autowired
    private OrderService orderService;

    public DashboardDTO getDashboardStats(LocalDateTime start, LocalDateTime end) {
        DashboardDTO dto = new DashboardDTO();

        // 1. 指标
        long totalUsers = userService.getNonAdminUsersCount();
        // ===== MODIFIED: 使用总歌曲数而非活跃歌曲数 =====
        long totalSongs = songService.getTotalSongCount();   // 改为所有歌曲总数
        OrderStatsDTO orderStats = orderService.getOrderStats(start, end);
        MetricsDTO metrics = new MetricsDTO(totalUsers, totalSongs, orderStats.getTotalOrders(), orderStats.getTotalRevenue());
        dto.setMetrics(metrics);

        // 2. 用户增长趋势
        List<ChartDataDTO> userTrend = userService.getUserGrowthTrend(start, end);
        dto.setUserTrend(userTrend);

        // 3. 收入分布
        List<ChartDataDTO> revenueDist = orderService.getRevenueDistribution(start, end);
        dto.setRevenueDistribution(revenueDist);

        // 4. 最近活动（合并订单和歌曲上传，取前10条）
        List<ActivityDTO> activities = new ArrayList<>();
        activities.addAll(orderService.getRecentOrderActivities(5));
        activities.addAll(songService.getRecentUploadActivities(5));
        activities.sort((a, b) -> b.getTime().compareTo(a.getTime()));
        dto.setRecentActivities(activities.stream().limit(10).toList());

        return dto;
    }
}