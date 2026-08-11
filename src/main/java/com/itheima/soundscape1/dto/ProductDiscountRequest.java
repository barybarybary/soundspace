package com.itheima.soundscape1.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ProductDiscountRequest {
    private Long productId;
    private Long merchantId;
    private Double discount; // 折扣百分比，如80表示8折
    private LocalDateTime discountEndTime;
}