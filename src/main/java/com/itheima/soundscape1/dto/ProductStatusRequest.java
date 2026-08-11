package com.itheima.soundscape1.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;

@Data
public class ProductStatusRequest {

    @NotNull(message = "商品ID不能为空")
    private Long productId;

    @NotNull(message = "商家ID不能为空")
    private Long merchantId;

    @NotNull(message = "状态不能为空")
    private String status; // published, unpublished

    // 可选字段：操作原因
    private String reason;

    // 可选字段：是否发送通知
    private Boolean sendNotification = false;
}