package com.itheima.soundscape1.dto;

import lombok.Getter;
import lombok.Setter;

public class RankSongDTO {
    @Setter
    @Getter
    private Long id;
    @Setter
    @Getter
    private String name;
    @Setter
    @Getter
    private String artist;
    @Setter
    @Getter
    private String coverUrl;
    @Setter  // 使用 Lombok @Setter
    @Getter
    private String audioUrl;
    @Setter
    @Getter
    private Integer duration;      // 改为：歌曲时长（秒）
    private Integer durationSeconds; // 保留兼容
    @Setter
    @Getter
    private Integer hotValue;
    @Setter
    @Getter
    private Boolean liked;        // 是否喜欢
    @Getter
    @Setter
    private Integer rank;         // 排名
    @Getter
    @Setter
    private Long playCount;       // 播放次数
    @Getter
    @Setter
    private Long likeCount;       // 点赞数（修复命名：LikeCount -> likeCount）

    public RankSongDTO() {}

    // 删除自定义的 setAudioUrl 方法，使用 Lombok 生成的

    public Integer getDurationSeconds() {
        // 如果durationSeconds为空但duration不为空，则返回duration
        if (durationSeconds == null && duration != null) {
            return duration;
        }
        return durationSeconds;
    }

    public void setDurationSeconds(Integer durationSeconds) {
        this.durationSeconds = durationSeconds;
        // 同时设置duration字段保持一致性
        if (duration == null) {
            this.duration = durationSeconds;
        }
    }

    // 添加获取格式化时长的方法（供前端使用）
    public String getFormattedDuration() {
        if (duration == null) {
            return "0:00";
        }
        int minutes = duration / 60;
        int seconds = duration % 60;
        return String.format("%d:%02d", minutes, seconds);
    }

    @Override
    public String toString() {
        return "RankSongDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", artist='" + artist + '\'' +
                ", coverUrl='" + coverUrl + '\'' +
                ", audioUrl='" + audioUrl + '\'' +
                ", duration=" + duration +
                ", durationSeconds=" + durationSeconds +
                ", hotValue=" + hotValue +
                ", liked=" + liked +
                ", rank=" + rank +
                ", playCount=" + playCount +
                ", likeCount=" + likeCount +
                '}';
    }
}