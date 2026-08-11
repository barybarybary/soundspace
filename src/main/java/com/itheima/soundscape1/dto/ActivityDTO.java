package com.itheima.soundscape1.dto;


public class ActivityDTO {
    private String time;
    private String user;
    private String action;
    private String details;
    private String status;

    public ActivityDTO() {
    }

    public ActivityDTO(String time, String user, String action, String details, String status) {
        this.time = time;
        this.user = user;
        this.action = action;
        this.details = details;
        this.status = status;
    }

    // getters and setters
    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }
    public String getUser() { return user; }
    public void setUser(String user) { this.user = user; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}