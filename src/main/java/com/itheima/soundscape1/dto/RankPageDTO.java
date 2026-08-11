package com.itheima.soundscape1.dto;

import java.util.List;

public class RankPageDTO {
    private String category;
    private List<RankSongDTO> songs;
    private Integer total;

    public RankPageDTO() {}

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public List<RankSongDTO> getSongs() {
        return songs;
    }

    public void setSongs(List<RankSongDTO> songs) {
        this.songs = songs;
    }

    public Integer getTotal() {
        return total;
    }

    public void setTotal(Integer total) {
        this.total = total;
    }
}