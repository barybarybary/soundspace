// PlaylistSearchResultDTO.java
package com.itheima.soundscape1.dto;

import java.util.List;

public class PlaylistSearchResultDTO {
    private List<PlaylistDTO> playlists;
    private Integer total;
    private Integer page;
    private Integer size;

    public PlaylistSearchResultDTO() {}

    // getter/setter
    public List<PlaylistDTO> getPlaylists() {
        return playlists;
    }

    public void setPlaylists(List<PlaylistDTO> playlists) {
        this.playlists = playlists;
    }

    public Integer getTotal() {
        return total;
    }

    public void setTotal(Integer total) {
        this.total = total;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getSize() {
        return size;
    }

    public void setSize(Integer size) {
        this.size = size;
    }
}