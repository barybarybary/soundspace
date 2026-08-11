package com.itheima.soundscape1.entry;

import jakarta.persistence.*;
import java.util.Date;

@Entity
@Table(name = "songs")
public class Song {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "song_name", nullable = false)
    private String songName;

    @Column(name = "artist", nullable = false)
    private String artist;

    // 新增专辑字段
    @Column(name = "album")
    private String album;

    @Column(name = "audio_url", nullable = false, length = 500)
    private String audioUrl;

    @Column(name = "cover_url", length = 500)
    private String coverUrl;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "duration")
    private Integer duration;

    @Column(name = "format", length = 10)
    private String format;

    @Column(name = "oss_key", unique = true)
    private String ossKey;

    @Column(name = "upload_time", nullable = false)
    private Date uploadTime;

    @Column(name = "total_play_count")
    private Long totalPlayCount = 0L;

    @Column(name = "total_like_count")
    private Long totalLikeCount = 0L;

    @Column(name = "download_count")
    private Long downloadCount = 0L;  // 新增：下载次数

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at")
    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt;

    @Column(name = "updated_at")
    @Temporal(TemporalType.TIMESTAMP)
    private Date updatedAt;

    // 新增描述字段
    @Column(name = "description", length = 1000)
    private String description;

    // 新增总分享次数字段
    @Column(name = "total_share_count")
    private Long totalShareCount = 0L;

    @PrePersist
    protected void onCreate() {
        createdAt = new Date();
        updatedAt = new Date();
        if (uploadTime == null) {
            uploadTime = new Date();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = new Date();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSongName() {
        return songName;
    }

    public void setSongName(String songName) {
        this.songName = songName;
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    // 新增getAlbum和setAlbum方法
    public String getAlbum() {
        return album;
    }

    public void setAlbum(String album) {
        this.album = album;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public Integer getDuration() {
        return duration;
    }

    public void setDuration(Integer duration) {
        this.duration = duration;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getOssKey() {
        return ossKey;
    }

    public void setOssKey(String ossKey) {
        this.ossKey = ossKey;
    }

    public Date getUploadTime() {
        return uploadTime;
    }

    public void setUploadTime(Date uploadTime) {
        this.uploadTime = uploadTime;
    }

    public Long getTotalPlayCount() {
        return totalPlayCount;
    }

    public void setTotalPlayCount(Long totalPlayCount) {
        this.totalPlayCount = totalPlayCount;
    }

    public Long getTotalLikeCount() {
        return totalLikeCount;
    }

    public void setTotalLikeCount(Long totalLikeCount) {
        this.totalLikeCount = totalLikeCount;
    }

    // 新增：下载次数的getter和setter
    public Long getDownloadCount() {
        return downloadCount != null ? downloadCount : 0L;
    }

    public void setDownloadCount(Long downloadCount) {
        this.downloadCount = downloadCount;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    // 新增：描述字段的getter和setter
    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    // 新增：总分享次数的getter和setter
    public Long getTotalShareCount() {
        return totalShareCount != null ? totalShareCount : 0L;
    }

    public void setTotalShareCount(Long totalShareCount) {
        this.totalShareCount = totalShareCount;
    }

    @Override
    public String toString() {
        return "Song{" +
                "id=" + id +
                ", songName='" + songName + '\'' +
                ", artist='" + artist + '\'' +
                ", album='" + album + '\'' +
                ", audioUrl='" + audioUrl + '\'' +
                ", coverUrl='" + coverUrl + '\'' +
                ", fileSize=" + fileSize +
                ", duration=" + duration +
                ", format='" + format + '\'' +
                ", ossKey='" + ossKey + '\'' +
                ", uploadTime=" + uploadTime +
                ", totalPlayCount=" + totalPlayCount +
                ", totalLikeCount=" + totalLikeCount +
                ", downloadCount=" + downloadCount +
                ", description='" + description + '\'' +
                ", totalShareCount=" + totalShareCount +
                ", isActive=" + isActive +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}