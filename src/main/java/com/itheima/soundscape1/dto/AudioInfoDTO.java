package com.itheima.soundscape1.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@Data
public class AudioInfoDTO {
    /**
     * 歌曲ID
     */
    private Integer id;

    /**
     * 歌曲名
     */
    private String name;

    /**
     * 歌手名
     */
    private String artist;

    /**
     * 音频文件URL
     */
    private String audioUrl;

    /**
     * 封面图片URL
     */
    private String coverUrl;

    /**
     * 音频文件大小（字节）
     */
    private Long audioSize;

    /**
     * 音频格式
     */
    private String audioFormat;

    /**
     * 封面格式
     */
    private String coverFormat;

    /**
     * 上传时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date uploadTime;

    /**
     * 文件大小格式化
     */
    private String fileSizeFormatted;

    /**
     * 音频时长（秒）
     */
    private Integer duration;

    /**
     * 音频时长格式化（MM:SS）
     */
    private String durationFormatted;

    /**
     * 是否已收藏
     */
    private Boolean liked = false;

    /**
     * 原始音频文件名
     */
    private String originalFileName;
}