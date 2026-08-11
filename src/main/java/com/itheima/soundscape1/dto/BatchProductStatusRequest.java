package com.itheima.soundscape1.dto;

import lombok.Data;
import java.util.List;

@Data
public class BatchProductStatusRequest {
    private Long merchantId;
    private List<Long> productIds;
    private String status; // "published" or "unpublished"
}