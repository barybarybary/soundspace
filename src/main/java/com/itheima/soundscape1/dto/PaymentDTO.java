package com.itheima.soundscape1.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PaymentDTO {
    private String orderNumber;
    private BigDecimal amount;
    private String paymentMethod;
    private String paymentStatus;
    private String qrCodeUrl;
    private Long expiredTime;
}