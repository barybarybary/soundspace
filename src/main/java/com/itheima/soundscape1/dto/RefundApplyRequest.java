package com.itheima.soundscape1.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class RefundApplyRequest {
    private String reason;
    private BigDecimal amount;
}