package com.itheima.soundscape1.dto;

import lombok.Data;

@Data
public class SongAnalyticsDTO {
    // 播放数据
    private Long totalPlays;         // 总播放量
    private Long monthlyPlays;       // 本月播放
    private Long dailyPlays;         // 今日播放

    // 互动数据
    private Long likes;              // 点赞数
    private Long comments;           // 评论数
    private Long shares;             // 分享数（用下载数代替）

    // 趋势数据（图表用）
    private Object playTrend;        // 播放趋势数据
    private Object interactionTrend; // 互动趋势数据
}