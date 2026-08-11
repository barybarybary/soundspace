package com.itheima.soundscape1.dto;

import java.util.List;

public class RecommendPageDTO {
    private List<RecommendSongDTO> hotSongs;
    private List<NewReleaseDTO> newReleases;
    private List<PlaylistDTO> featuredPlaylists;
    private List<UserDTO> recommendedUsers;
    private List<CommunityPostDTO> communityPosts;

    public RecommendPageDTO() {}

    public List<RecommendSongDTO> getHotSongs() {
        return hotSongs;
    }

    public void setHotSongs(List<RecommendSongDTO> hotSongs) {
        this.hotSongs = hotSongs;
    }

    public List<NewReleaseDTO> getNewReleases() {
        return newReleases;
    }

    public void setNewReleases(List<NewReleaseDTO> newReleases) {
        this.newReleases = newReleases;
    }

    public List<PlaylistDTO> getFeaturedPlaylists() {
        return featuredPlaylists;
    }

    public void setFeaturedPlaylists(List<PlaylistDTO> featuredPlaylists) {
        this.featuredPlaylists = featuredPlaylists;
    }

    public List<UserDTO> getRecommendedUsers() {
        return recommendedUsers;
    }

    public void setRecommendedUsers(List<UserDTO> recommendedUsers) {
        this.recommendedUsers = recommendedUsers;
    }

    public List<CommunityPostDTO> getCommunityPosts() {
        return communityPosts;
    }

    public void setCommunityPosts(List<CommunityPostDTO> communityPosts) {
        this.communityPosts = communityPosts;
    }
}