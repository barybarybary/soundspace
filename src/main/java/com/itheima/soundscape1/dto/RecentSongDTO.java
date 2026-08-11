package com.itheima.soundscape1.dto;

import java.util.Date;

public class RecentSongDTO {
    private Long id;
    private String name;
    private String artist;
    private String album;
    private String coverUrl;
    private String audioUrl;
    private Date playTime;
    private Long playCount;
    private Integer duration;  // 歌曲时长（秒）
    private Boolean liked;     // 是否喜欢
    private String formattedDuration; // 格式化后的时长（如 "3:30"）

    public RecentSongDTO() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getAlbum() {
        return album;
    }

    public void setAlbum(String album) {
        this.album = album;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public Date getPlayTime() {
        return playTime;
    }

    public void setPlayTime(Date playTime) {
        this.playTime = playTime;
    }

    public Long getPlayCount() {
        return playCount;
    }

    public void setPlayCount(Long playCount) {
        this.playCount = playCount;
    }

    public Integer getDuration() {
        return duration;
    }

    public void setDuration(Integer duration) {
        this.duration = duration;
    }

    public Boolean getLiked() {
        return liked;
    }

    public void setLiked(Boolean liked) {
        this.liked = liked;
    }

    public String getFormattedDuration() {
        return formattedDuration;
    }

    public void setFormattedDuration(String formattedDuration) {
        this.formattedDuration = formattedDuration;
    }

    @Override
    public String toString() {
        return "RecentSongDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", artist='" + artist + '\'' +
                ", album='" + album + '\'' +
                ", coverUrl='" + coverUrl + '\'' +
                ", audioUrl='" + audioUrl + '\'' +
                ", playTime=" + playTime +
                ", playCount=" + playCount +
                ", duration=" + duration +
                ", liked=" + liked +
                ", formattedDuration='" + formattedDuration + '\'' +
                '}';
    }
}