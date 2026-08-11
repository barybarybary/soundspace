package com.itheima.soundscape1.dto;

public class AdminResetPasswordRequestDTO {
    private Long userId;
    private String newPassword; // 可选，为空时使用默认密码

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}