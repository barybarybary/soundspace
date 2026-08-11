package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    // 根据品牌ID查找评价
    Page<Review> findByBrandId(Long brandId, Pageable pageable);

    // 根据品牌ID和产品ID查找评价
    Page<Review> findByBrandIdAndProductId(Long brandId, Long productId, Pageable pageable);

    // 根据品牌ID和是否已验证购买查找评价
    Page<Review> findByBrandIdAndIsVerifiedPurchase(Long brandId, Boolean isVerifiedPurchase, Pageable pageable);

    // 获取品牌的评价数量
    Long countByBrandId(Long brandId);

    // 获取品牌的平均评分
    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.brand.id = :brandId")
    BigDecimal getAverageRatingByBrandId(@Param("brandId") Long brandId);

    // 获取品牌的评分分布
    @Query("SELECT r.rating, COUNT(r) FROM Review r WHERE r.brand.id = :brandId GROUP BY r.rating ORDER BY r.rating DESC")
    List<Object[]> getRatingDistributionByBrandId(@Param("brandId") Long brandId);

    // 搜索品牌评价（保持原有方法，为了兼容性）
    @Query("SELECT r FROM Review r WHERE r.brand.id = :brandId " +
            "AND (:keyword IS NULL OR r.content LIKE %:keyword%) " +
            "AND (:minRating IS NULL OR r.rating >= :minRating) " +
            "AND (:isVerified IS NULL OR r.isVerifiedPurchase = :isVerified)")
    Page<Review> searchBrandReviews(@Param("brandId") Long brandId,
                                    @Param("keyword") String keyword,
                                    @Param("minRating") BigDecimal minRating,
                                    @Param("isVerified") Boolean isVerified,
                                    Pageable pageable);
}