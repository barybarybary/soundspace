package com.itheima.soundscape1.dto;

import lombok.Data;

@Data
public class SongInfoDTO {
    /**
     * 原始文件名
     */
    private String originalFileName;

    /**
     * 歌曲名（解析后）
     */
    private String songName;

    /**
     * 歌手名（解析后）
     */
    private String singerName;

    /**
     * 语言版本，如English
     */
    private String language;

    /**
     * 专辑名
     */
    private String album;

    /**
     * 解析是否成功
     */
    private Boolean parsed = false;
}