package com.itheima.soundscape1.dto;

import lombok.Data;

@Data
public class BrandDTO {
    private Long id;
    private String name;
    private String logo;
    private String description;
    private String website;
    private Boolean isOfficial;
    private Boolean isRecommended;
    private Integer sortOrder;
    // 新增：是否上架
    private Boolean enabled;
}