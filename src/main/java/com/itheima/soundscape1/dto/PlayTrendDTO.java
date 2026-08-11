package com.itheima.soundscape1.dto;

import lombok.Data;
import java.util.List;

@Data
public class PlayTrendDTO {
    private List<String> dates;      // 日期列表
    private List<Long> counts;       // 播放量列表
}