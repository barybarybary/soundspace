// CreatePlaylistRequest.java
package com.soundscape.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreatePlaylistRequest {
    @NotBlank(message = "歌单标题不能为空")
    @Size(max = 50, message = "歌单标题不能超过50个字符")
    private String title;

    @Size(max = 200, message = "歌单描述不能超过200个字符")
    private String description;

    private String coverUrl;
    private String theme;
    private Boolean isPublic;

    public CreatePlaylistRequest() {}

    // getter/setter
    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public Boolean getIsPublic() {
        return isPublic;
    }

    public void setIsPublic(Boolean isPublic) {
        this.isPublic = isPublic;
    }
}