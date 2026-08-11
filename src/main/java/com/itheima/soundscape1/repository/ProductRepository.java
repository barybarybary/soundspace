package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.Product;
import com.itheima.soundscape1.entry.ProductType;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // ========== 普通用户接口（只返回上架商品）==========
    @Query("SELECT p FROM Product p WHERE p.status = 'published'")
    Page<Product> findAllPublished(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.id = :id AND p.status = 'published'")
    Optional<Product> findByIdPublished(@Param("id") Long id);

    @Query("SELECT p FROM Product p WHERE p.type = :type AND p.status = 'published'")
    Page<Product> findByTypePublished(@Param("type") ProductType type, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.category.id = :categoryId AND p.status = 'published'")
    Page<Product> findByCategoryIdPublished(@Param("categoryId") Long categoryId, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.isHot = true AND p.status = 'published'")
    List<Product> findHotPublished();

    @Query("SELECT p FROM Product p WHERE " +
            "(:keyword IS NULL OR p.name LIKE %:keyword% OR p.description LIKE %:keyword%) " +
            "AND (:type IS NULL OR p.type = :type) " +
            "AND (:minPrice IS NULL OR p.price >= :minPrice) " +
            "AND (:maxPrice IS NULL OR p.price <= :maxPrice) " +
            "AND (:city IS NULL OR p.city = :city) " +
            "AND (:artist IS NULL OR p.artist = :artist) " +
            "AND p.status = 'published'")
    Page<Product> searchPublished(@Param("keyword") String keyword,
                                  @Param("type") ProductType type,
                                  @Param("minPrice") Double minPrice,
                                  @Param("maxPrice") Double maxPrice,
                                  @Param("city") String city,
                                  @Param("artist") String artist,
                                  Pageable pageable);

    // ========== 品牌相关查询（只返回上架商品）==========
    @Query("SELECT p FROM Product p WHERE p.brand.id = :brandId AND p.status = 'published'")
    Page<Product> findByBrandIdPublished(@Param("brandId") Long brandId, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.brand.id = :brandId AND p.isHot = true AND p.status = 'published'")
    Page<Product> findByBrandIdAndIsHotPublished(@Param("brandId") Long brandId,
                                                 @Param("isHot") Boolean isHot,
                                                 Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.brand.id = :brandId AND p.stock > 0 AND p.status = 'published'")
    Page<Product> findByBrandIdAndStockGreaterThanPublished(@Param("brandId") Long brandId,
                                                            Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.brand.id = :brandId AND p.discount IS NOT NULL AND p.status = 'published'")
    Page<Product> findByBrandIdAndDiscountIsNotNullPublished(@Param("brandId") Long brandId,
                                                             Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.brand.id = :brandId AND p.type = :type AND p.status = 'published'")
    Page<Product> findByBrandIdAndTypePublished(@Param("brandId") Long brandId,
                                                @Param("type") ProductType type,
                                                Pageable pageable);

    @Query("SELECT COUNT(p) FROM Product p WHERE p.brand.id = :brandId AND p.status = 'published'")
    Long countByBrandIdPublished(@Param("brandId") Long brandId);

    @Query("SELECT COALESCE(SUM(p.sales), 0) FROM Product p WHERE p.brand.id = :brandId AND p.status = 'published'")
    Integer sumSalesByBrandIdPublished(@Param("brandId") Long brandId);

    @Query("SELECT COALESCE(SUM(p.stock), 0) FROM Product p WHERE p.brand.id = :brandId AND p.status = 'published'")
    Integer sumStockByBrandIdPublished(@Param("brandId") Long brandId);

    @Query("SELECT COUNT(p) FROM Product p WHERE p.brand.id = :brandId AND p.isHot = true AND p.status = 'published'")
    Long countByBrandIdAndIsHotPublished(@Param("brandId") Long brandId);

    @Query("SELECT p FROM Product p WHERE p.brand.id = :brandId " +
            "AND (:keyword IS NULL OR p.name LIKE %:keyword% OR p.description LIKE %:keyword%) " +
            "AND (:type IS NULL OR p.type = :type) " +
            "AND (:minPrice IS NULL OR p.price >= :minPrice) " +
            "AND (:maxPrice IS NULL OR p.price <= :maxPrice) " +
            "AND p.status = 'published'")
    Page<Product> searchBrandProductsPublished(@Param("brandId") Long brandId,
                                               @Param("keyword") String keyword,
                                               @Param("type") ProductType type,
                                               @Param("minPrice") Double minPrice,
                                               @Param("maxPrice") Double maxPrice,
                                               Pageable pageable);

    // ========== 商家管理接口（返回所有状态商品，不自动过滤）==========
    @Query("SELECT p FROM Product p WHERE p.merchantId = :merchantId")
    Page<Product> findByMerchantId(@Param("merchantId") Long merchantId, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.merchantId = :merchantId AND p.status = :status")
    Page<Product> findByMerchantIdAndStatus(@Param("merchantId") Long merchantId,
                                            @Param("status") String status,
                                            Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.merchantId = :merchantId AND p.shopId = :shopId")
    Page<Product> findByMerchantIdAndShopId(@Param("merchantId") Long merchantId,
                                            @Param("shopId") Long shopId,
                                            Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.id = :id AND p.merchantId = :merchantId")
    Optional<Product> findByIdAndMerchantId(@Param("id") Long id,
                                            @Param("merchantId") Long merchantId);

    @Query("SELECT COUNT(p) FROM Product p WHERE p.merchantId = :merchantId")
    Long countByMerchantId(@Param("merchantId") Long merchantId);

    @Query("SELECT COUNT(p) FROM Product p WHERE p.merchantId = :merchantId AND p.status = 'published'")
    Long countPublishedByMerchantId(@Param("merchantId") Long merchantId);

    @Query("SELECT p FROM Product p WHERE p.merchantId = :merchantId " +
            "AND (:keyword IS NULL OR p.name LIKE %:keyword% OR p.description LIKE %:keyword%) " +
            "AND (:status IS NULL OR p.status = :status) " +
            "AND (:categoryId IS NULL OR p.category.id = :categoryId)")
    Page<Product> searchMerchantProducts(@Param("merchantId") Long merchantId,
                                         @Param("keyword") String keyword,
                                         @Param("status") String status,
                                         @Param("categoryId") Long categoryId,
                                         Pageable pageable);

    @Modifying
    @Transactional
    @Query("UPDATE Product p SET p.status = :status, p.updatedAt = CURRENT_TIMESTAMP " +
            "WHERE p.id IN :ids AND p.merchantId = :merchantId")
    int updateStatusByIdsAndMerchantId(@Param("ids") List<Long> ids,
                                       @Param("merchantId") Long merchantId,
                                       @Param("status") String status);

    @Modifying
    @Transactional
    @Query("UPDATE Product p SET p.discount = NULL, p.discountEndTime = NULL, " +
            "p.originalPrice = NULL, p.updatedAt = CURRENT_TIMESTAMP " +
            "WHERE p.discountEndTime < :now AND p.discount IS NOT NULL")
    int clearExpiredDiscounts(@Param("now") LocalDateTime now);

    @Query("SELECT p FROM Product p WHERE p.merchantId = :merchantId " +
            "AND (:categoryId IS NULL OR p.category.id = :categoryId)")
    Page<Product> findByMerchantIdAndCategoryId(@Param("merchantId") Long merchantId,
                                                @Param("categoryId") Long categoryId,
                                                Pageable pageable);

    @Query("SELECT COALESCE(SUM(p.stock), 0) FROM Product p WHERE p.merchantId = :merchantId")
    Integer sumStockByMerchantId(@Param("merchantId") Long merchantId);

    @Query("SELECT COALESCE(SUM(p.sales), 0) FROM Product p WHERE p.merchantId = :merchantId")
    Integer sumSalesByMerchantId(@Param("merchantId") Long merchantId);

    @Query("SELECT COALESCE(SUM(p.price * p.sales), 0) FROM Product p WHERE p.merchantId = :merchantId")
    BigDecimal sumRevenueByMerchantId(@Param("merchantId") Long merchantId);

    @Query("SELECT p FROM Product p WHERE p.merchantId = :merchantId")
    List<Product> findAllByMerchantId(@Param("merchantId") Long merchantId);

    @Query("SELECT p FROM Product p WHERE p.shopId = :shopId")
    Page<Product> findByShopId(@Param("shopId") Long shopId, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.shopId = :shopId AND p.status = :status")
    Page<Product> findByShopIdAndStatus(@Param("shopId") Long shopId,
                                        @Param("status") String status,
                                        Pageable pageable);

    @Query("SELECT COUNT(p) FROM Product p WHERE p.shopId = :shopId")
    Long countByShopId(@Param("shopId") Long shopId);

    @Query("SELECT COUNT(p) FROM Product p WHERE p.shopId = :shopId AND p.status = 'published'")
    Long countPublishedByShopId(@Param("shopId") Long shopId);

    @Query("SELECT p FROM Product p WHERE p.shopId = :shopId")
    List<Product> findAllByShopId(@Param("shopId") Long shopId);
}