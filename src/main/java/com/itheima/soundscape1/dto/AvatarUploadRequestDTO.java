// file name: AvatarUploadRequestDTO.java
package com.itheima.soundscape1.dto;

public class AvatarUploadRequestDTO {
    private Long userId;
    private String avatarData; // Base64 编码的图片数据
    private String fileName;

    // Getters and Setters
    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getAvatarData() {
        return avatarData;
    }

    public void setAvatarData(String avatarData) {
        this.avatarData = avatarData;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }
}