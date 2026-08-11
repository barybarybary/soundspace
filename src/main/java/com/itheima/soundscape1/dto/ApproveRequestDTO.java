package com.itheima.soundscape1.dto;

public class ApproveRequestDTO {
    private Long userId;
    private String typeApplyStatus;
    private String comment;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getTypeApplyStatus() {
        return typeApplyStatus;
    }

    public void setTypeApplyStatus(String typeApplyStatus) {
        this.typeApplyStatus = typeApplyStatus;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}