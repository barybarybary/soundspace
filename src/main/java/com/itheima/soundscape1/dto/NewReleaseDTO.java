package com.itheima.soundscape1.dto;

public class NewReleaseDTO {
    private Long id;
    private String name;
    private String category;
    private Double price;
    private String image;
    private String audioUrl;
    private String badge;
    private Integer duration;          // 歌曲时长（秒）
    private String durationFormatted;  // 格式化后的时长（如 "3:30"）

    public NewReleaseDTO() {}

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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Double getPrice() {
        return price;
    }

    public void setPrice(Double price) {
        this.price = price;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public String getBadge() {
        return badge;
    }

    public void setBadge(String badge) {
        this.badge = badge;
    }

    public Integer getDuration() {
        return duration;
    }

    public void setDuration(Integer duration) {
        this.duration = duration;
    }

    public String getDurationFormatted() {
        return durationFormatted;
    }

    public void setDurationFormatted(String durationFormatted) {
        this.durationFormatted = durationFormatted;
    }

    // 添加获取格式化时长的方法（如果durationFormatted为空时动态生成）
    public String getFormattedDuration() {
        if (durationFormatted != null && !durationFormatted.isEmpty()) {
            return durationFormatted;
        }
        if (duration == null) {
            return "0:00";
        }
        int minutes = duration / 60;
        int seconds = duration % 60;
        return String.format("%d:%02d", minutes, seconds);
    }

    @Override
    public String toString() {
        return "NewReleaseDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", category='" + category + '\'' +
                ", price=" + price +
                ", image='" + image + '\'' +
                ", audioUrl='" + audioUrl + '\'' +
                ", badge='" + badge + '\'' +
                ", duration=" + duration +
                ", durationFormatted='" + durationFormatted + '\'' +
                '}';
    }
}