package com.itheima.soundscape1.dto;

public class UserTypeApplyRequestDTO {
    private Long userId;
    private String targetUserType;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getTargetUserType() {
        return targetUserType;
    }

    public void setTargetUserType(String targetUserType) {
        this.targetUserType = targetUserType;
    }
}