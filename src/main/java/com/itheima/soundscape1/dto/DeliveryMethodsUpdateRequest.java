package com.itheima.soundscape1.dto;

import lombok.Data;
import java.util.List;

@Data
public class DeliveryMethodsUpdateRequest {
    private Long userId;               // 商家用户ID（后续应改为从 Token 获取）
    private List<String> deliveryMethods;
}