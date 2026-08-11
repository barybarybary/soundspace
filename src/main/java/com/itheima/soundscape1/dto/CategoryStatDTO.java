package com.itheima.soundscape1.dto;

import lombok.Data;

@Data
public class CategoryStatDTO {
    private String categoryName;        // 分类名称
    private Long value;                // 商品数量 或 销售额
    private Double percentage;         // 占比（0-100）
}