// Upload.java - 上传记录实体类（添加关联字段）
package com.itheima.soundscape1.entry;

import jakarta.persistence.*;
import java.util.Date;

@Entity
@Table(name = "upload")
public class Upload {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "songname")
    private String songname;

    @Column(name = "artist")
    private String artist;

    @Column(name = "audiopath")
    private String audiopath;

    @Column(name = "coverpath")
    private String coverpath;

    @Column(name = "userid")
    private Integer userid;

    @Column(name = "usertype")
    private String usertype;

    @Column(name = "status")
    private String status;

    @Column(name = "reason")
    private String reason;

    @Column(name = "uploadtime")
    @Temporal(TemporalType.TIMESTAMP)
    private Date uploadtime;

    @Column(name = "reviewtime")
    @Temporal(TemporalType.TIMESTAMP)
    private Date reviewtime;

    @Column(name = "reviewerid")
    private Integer reviewerid;

    @Column(name = "song_id")
    private Long songId; // 新增：审核通过后对应的song表ID

    // 构造函数
    public Upload() {}

    // getters and setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getSongname() {
        return songname;
    }

    public void setSongname(String songname) {
        this.songname = songname;
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getAudiopath() {
        return audiopath;
    }

    public void setAudiopath(String audiopath) {
        this.audiopath = audiopath;
    }

    public String getCoverpath() {
        return coverpath;
    }

    public void setCoverpath(String coverpath) {
        this.coverpath = coverpath;
    }

    public Integer getUserid() {
        return userid;
    }

    public void setUserid(Integer userid) {
        this.userid = userid;
    }

    public String getUsertype() {
        return usertype;
    }

    public void setUsertype(String usertype) {
        this.usertype = usertype;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Date getUploadtime() {
        return uploadtime;
    }

    public void setUploadtime(Date uploadtime) {
        this.uploadtime = uploadtime;
    }

    public Date getReviewtime() {
        return reviewtime;
    }

    public void setReviewtime(Date reviewtime) {
        this.reviewtime = reviewtime;
    }

    public Integer getReviewerid() {
        return reviewerid;
    }

    public void setReviewerid(Integer reviewerid) {
        this.reviewerid = reviewerid;
    }

    public Long getSongId() {
        return songId;
    }

    public void setSongId(Long songId) {
        this.songId = songId;
    }
}