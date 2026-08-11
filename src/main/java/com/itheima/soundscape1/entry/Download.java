package com.itheima.soundscape1.entry;

import jakarta.persistence.*;
import java.util.Date;

@Entity
@Table(name = "download")
public class Download {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "song_id", nullable = false)
    private Long songId;

    @Column(name = "download_time", nullable = false)
    @Temporal(TemporalType.TIMESTAMP)
    private Date downloadTime;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", columnDefinition = "TEXT")
    private String userAgent;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "file_name", length = 500)
    private String fileName;

    @Column(name = "success", nullable = false)
    private Boolean success = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt;

    // 添加与Song表的关联（可选）
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "song_id", insertable = false, updatable = false)
    private Song song;

    @PrePersist
    protected void onCreate() {
        if (downloadTime == null) {
            downloadTime = new Date();
        }
        if (createdAt == null) {
            createdAt = new Date();
        }
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getSongId() {
        return songId;
    }

    public void setSongId(Long songId) {
        this.songId = songId;
    }

    public Date getDownloadTime() {
        return downloadTime;
    }

    public void setDownloadTime(Date downloadTime) {
        this.downloadTime = downloadTime;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Song getSong() {
        return song;
    }

    public void setSong(Song song) {
        this.song = song;
    }

    @Override
    public String toString() {
        return "Download{" +
                "id=" + id +
                ", userId=" + userId +
                ", songId=" + songId +
                ", downloadTime=" + downloadTime +
                ", ipAddress='" + ipAddress + '\'' +
                ", userAgent='" + (userAgent != null ? userAgent.substring(0, Math.min(50, userAgent.length())) : "") + "...'" +
                ", fileSize=" + fileSize +
                ", fileName='" + fileName + '\'' +
                ", success=" + success +
                ", createdAt=" + createdAt +
                '}';
    }
}