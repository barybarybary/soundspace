package com.itheima.soundscape1.dto;

import com.itheima.soundscape1.entry.OrderStatus;
import com.itheima.soundscape1.entry.PaymentMethod;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Data
public class OrderDTO {
    private Long id;
    private String orderNumber;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal shippingFee;
    private BigDecimal finalAmount;
    private OrderStatus status;
    private PaymentMethod paymentMethod;
    private String paymentStatus;
    private LocalDateTime paymentTime;
    private LocalDateTime createdAt;
    private LocalDateTime expiredAt;
    private Long countdown;
    private ShippingAddressDTO shippingAddress;
    private List<OrderItemDTO> items;

    // 店铺相关
    private Long shopId;
    private String shopName;

    // 物流信息
    private String trackingNumber;
    private String shippingCompany;
    private LocalDateTime shippedAt;

    // ========== 退款信息（新增字段）==========
    private String refundStatus;      // 退款状态：none, applying, refunded, rejected
    private String refundReason;      // 退款原因
    private BigDecimal refundAmount;  // 退款金额
    private LocalDateTime refundTime; // 退款处理时间

    // 购买人姓名
    private String userName;

    public Long getCountdown() {
        if (status == OrderStatus.PENDING && expiredAt != null) {
            long seconds = ChronoUnit.SECONDS.between(LocalDateTime.now(), expiredAt);
            return seconds > 0 ? seconds : 0;
        }
        return 0L;
    }
}