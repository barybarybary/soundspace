package com.soundscape.dto;

import lombok.Data;
import java.util.List;

@Data
public class BatchProductStatusRequest {
    private Long merchantId;
    private List<Long> productIds;
    private String status; // "published" or "unpublished"
}