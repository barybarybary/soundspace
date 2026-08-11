package com.itheima.soundscape1.dto;

import lombok.Data;
import java.util.List;

@Data
public class UserInteractionDTO {
    private List<String> dates;      // 日期列表
    private List<Long> likes;        // 每日点赞数
    private List<Long> comments;     // 每日评论数
    private List<Long> shares;       // 每日分享数（下载数）
}