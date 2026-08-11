package com.itheima.soundscape1.dto;

import lombok.Data;
import java.util.List;

@Data
public class FrontendOrderRequest {
    private Long userId;
    private Long addressId;
    private String paymentMethod;
    private List<OrderItemRequest> items;
}