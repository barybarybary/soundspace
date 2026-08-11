package com.itheima.soundscape1.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ReviewDTO {
    private Long id;
    private Long userId;
    private String userName;
    private String userAvatar;
    private Long brandId;
    private String brandName;
    private Long productId;
    private String productName;
    private BigDecimal rating;
    private String content;
    private List<String> imageUrls;
    private Boolean isVerifiedPurchase;
    private Integer likes;
    private Integer replyCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}