package com.itheima.soundscape1.dto;

import java.util.List;

public class RecentPageDTO {
    private List<RecentSongDTO> recentSongs;
    private Long totalPlayCount;
    private Integer totalSongs;
    private String favoriteArtist;
    private String mostPlayedSong;

    public RecentPageDTO() {}

    public List<RecentSongDTO> getRecentSongs() {
        return recentSongs;
    }

    public void setRecentSongs(List<RecentSongDTO> recentSongs) {
        this.recentSongs = recentSongs;
    }

    public Long getTotalPlayCount() {
        return totalPlayCount;
    }

    public void setTotalPlayCount(Long totalPlayCount) {
        this.totalPlayCount = totalPlayCount;
    }

    public Integer getTotalSongs() {
        return totalSongs;
    }

    public void setTotalSongs(Integer totalSongs) {
        this.totalSongs = totalSongs;
    }

    public String getFavoriteArtist() {
        return favoriteArtist;
    }

    public void setFavoriteArtist(String favoriteArtist) {
        this.favoriteArtist = favoriteArtist;
    }

    public String getMostPlayedSong() {
        return mostPlayedSong;
    }

    public void setMostPlayedSong(String mostPlayedSong) {
        this.mostPlayedSong = mostPlayedSong;
    }
}