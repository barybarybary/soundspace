package com.itheima.soundscape1.entry;

import lombok.Data;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Data
@Entity
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_number", unique = true)
    private String orderNumber;

    @Column(name = "user_id")
    private Long userId;

    // ========== 新增字段：店铺关联 ==========
    @Column(name = "shop_id", nullable = false)
    private Long shopId;

    @Column(name = "shop_name")
    private String shopName;

    @Column(precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(precision = 10, scale = 2)
    private BigDecimal discountAmount;

    @Column(name = "shipping_fee", precision = 10, scale = 2)
    private BigDecimal shippingFee;

    @Column(name = "final_amount", precision = 10, scale = 2)
    private BigDecimal finalAmount;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    private PaymentMethod paymentMethod;

    @Column(name = "payment_status")
    private String paymentStatus;

    @Column(name = "payment_time")
    private LocalDateTime paymentTime;

    @Column(name = "address_id")
    private Long addressId;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<OrderItem> items = new ArrayList<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "expired_at")
    private LocalDateTime expiredAt;

    // ========== 新增字段：物流信息 ==========
    @Column(name = "tracking_number")
    private String trackingNumber;

    @Column(name = "shipping_company")
    private String shippingCompany;

    @Column(name = "shipped_at")
    private LocalDateTime shippedAt;

    // ========== 新增字段：售后/退款信息 ==========
    @Column(name = "refund_status")
    private String refundStatus = "none";

    @Column(name = "refund_reason")
    private String refundReason;

    @Column(name = "refund_amount", precision = 10, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "refund_time")
    private LocalDateTime refundTime;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    // 静态变量用于生成序列号
    private static final AtomicInteger SEQUENCE = new AtomicInteger(0);
    private static String CURRENT_DATE = "";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Object LOCK = new Object();

    /**
     * 修改点：仅在必要字段为空时设置默认值，不覆盖业务层已赋值的状态。
     */
    @PrePersist
    protected void onCreate() {
        if (this.orderNumber == null) {
            this.orderNumber = generateOrderNumber();
        }
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.expiredAt == null) {
            this.expiredAt = LocalDateTime.now().plusHours(24);
        }
        if (this.status == null) {
            this.status = OrderStatus.PENDING;
        }
    }

    private String generateOrderNumber() {
        LocalDateTime now = LocalDateTime.now();
        String today = now.format(DATE_FORMATTER);
        String timestamp = now.format(TIME_FORMATTER);

        synchronized (LOCK) {
            if (!today.equals(CURRENT_DATE)) {
                CURRENT_DATE = today;
                SEQUENCE.set(0);
            }
            int sequenceNum = SEQUENCE.incrementAndGet() % 10000;
            return "ORD" + timestamp + String.format("%04d", sequenceNum);
        }
    }
}