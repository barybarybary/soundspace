package com.itheima.soundscape1.entry;

/**
 * 订单状态枚举
 */
public enum OrderStatus {
    PENDING("待支付"),
    PAID("已支付/待发货"),
    SHIPPED("已发货"),
    WAITING_PAYMENT("待付款（货到付款）"),   // 新增：货到付款确认收货后等待付款
    COMPLETED("已完成"),
    CANCELLED("已取消"),
    REFUNDING("退款中"),
    REFUNDED("已退款");

    private final String description;

    OrderStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}