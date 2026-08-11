package com.itheima.soundscape1.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class OrderTrendDTO {
    private List<String> dates;          // 日期列表，格式 MM-dd
    private List<BigDecimal> incomeValues; // 收入金额
    private List<Long> orderValues;      // 订单数量
}