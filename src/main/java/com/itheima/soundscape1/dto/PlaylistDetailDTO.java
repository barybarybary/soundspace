package com.itheima.soundscape1.dto;

import java.util.List;

public class PlaylistDetailDTO extends PlaylistDTO {
    private Long userId;
    private String creatorName;
    private Boolean isPublic;
    private Integer likeCount;
    private String createdAt;
    private List<PlaylistSongDTO> songs;

    public PlaylistDetailDTO() {
        super();
    }

    // getter/setter
    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getCreatorName() {
        return creatorName;
    }

    public void setCreatorName(String creatorName) {
        this.creatorName = creatorName;
    }

    public Boolean getIsPublic() {
        return isPublic;
    }

    public void setIsPublic(Boolean isPublic) {
        this.isPublic = isPublic;
    }

    public Integer getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Integer likeCount) {
        this.likeCount = likeCount;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public List<PlaylistSongDTO> getSongs() {
        return songs;
    }

    public void setSongs(List<PlaylistSongDTO> songs) {
        this.songs = songs;
    }
}