package com.itheima.soundscape1.dto;

import lombok.Data;

@Data
public class MerchantProductQueryDTO {
    private Long merchantId;
    private String keyword;
    private String category;
    private String status;
    private Integer page = 0;  // 默认从第0页开始
    private Integer size = 10; // 默认每页10条
    private String sort = "createdAt,desc";

    // 添加验证方法
    public boolean validate() {
        if (page == null || page < 0) {
            page = 0;
            System.out.println("页码参数无效，已自动调整为0");
        }
        if (size == null || size <= 0) {
            size = 10;
            System.out.println("每页大小参数无效，已设置为默认值10");
        } else if (size > 100) {
            size = 100;
            System.out.println("每页大小超过限制，已自动调整为100");
        }
        return true;
    }
}