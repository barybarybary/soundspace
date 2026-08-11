package com.itheima.soundscape1.dto;

import java.math.BigDecimal;

public class ChartDataDTO {
    private String name;      // 日期或分类名称
    private Number value;     // 通用数值
    // 可选扩展字段，如需要新增用户和活跃用户两个系列
    private Long newUsers;
    private Long activeUsers;

    public ChartDataDTO() {
    }

    public ChartDataDTO(String name, Number value) {
        this.name = name;
        this.value = value;
    }

    public ChartDataDTO(String name, Long newUsers, Long activeUsers) {
        this.name = name;
        this.newUsers = newUsers;
        this.activeUsers = activeUsers;
    }

    // getters and setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Number getValue() { return value; }
    public void setValue(Number value) { this.value = value; }
    public Long getNewUsers() { return newUsers; }
    public void setNewUsers(Long newUsers) { this.newUsers = newUsers; }
    public Long getActiveUsers() { return activeUsers; }
    public void setActiveUsers(Long activeUsers) { this.activeUsers = activeUsers; }
}