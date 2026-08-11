package com.itheima.soundscape1.dto;

import lombok.Data;

@Data
public class RefundProcessRequest {
    private boolean approve;        // true-同意退款，false-拒绝
    private String rejectReason;   // 拒绝原因（拒绝时必填）
}