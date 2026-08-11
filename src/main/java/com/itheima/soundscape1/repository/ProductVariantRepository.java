package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    /**
     * 根据商品ID查找所有变体
     */
    List<ProductVariant> findByProductId(Long productId);

    /**
     * 根据SKU查找变体
     */
    Optional<ProductVariant> findBySku(String sku);

    /**
     * 根据商品ID和颜色查找变体
     */
    List<ProductVariant> findByProductIdAndColor(Long productId, String color);

    /**
     * 根据商品ID和尺寸查找变体
     */
    List<ProductVariant> findByProductIdAndSize(Long productId, String size);

    /**
     * 根据商品ID和颜色、尺寸查找变体
     */
    Optional<ProductVariant> findByProductIdAndColorAndSize(Long productId, String color, String size);

    /**
     * 根据商品ID删除所有变体
     */
    @Modifying
    @Query("DELETE FROM ProductVariant v WHERE v.product.id = :productId")
    void deleteByProductId(@Param("productId") Long productId);

    /**
     * 批量删除变体
     */
    @Modifying
    void deleteAllByIdIn(List<Long> ids);

    /**
     * 更新变体库存
     */
    @Modifying
    @Query("UPDATE ProductVariant v SET v.stock = v.stock - :quantity WHERE v.id = :variantId AND v.stock >= :quantity")
    int deductStock(@Param("variantId") Long variantId, @Param("quantity") Integer quantity);

    /**
     * 增加变体库存
     */
    @Modifying
    @Query("UPDATE ProductVariant v SET v.stock = v.stock + :quantity WHERE v.id = :variantId")
    int increaseStock(@Param("variantId") Long variantId, @Param("quantity") Integer quantity);

    /**
     * 批量更新变体库存
     */
    @Modifying
    @Query("UPDATE ProductVariant v SET v.stock = :stock WHERE v.id = :variantId")
    int updateStock(@Param("variantId") Long variantId, @Param("stock") Integer stock);

    /**
     * 根据商品ID统计变体总数
     */
    @Query("SELECT COUNT(v) FROM ProductVariant v WHERE v.product.id = :productId")
    Long countByProductId(@Param("productId") Long productId);

    /**
     * 根据商品ID统计总库存
     */
    @Query("SELECT SUM(v.stock) FROM ProductVariant v WHERE v.product.id = :productId")
    Integer sumStockByProductId(@Param("productId") Long productId);

    /**
     * 根据商品ID检查是否有库存
     */
    @Query("SELECT CASE WHEN SUM(v.stock) > 0 THEN true ELSE false END FROM ProductVariant v WHERE v.product.id = :productId")
    Boolean hasStockByProductId(@Param("productId") Long productId);

    /**
     * 根据变体ID和商家ID查找变体（用于权限验证）
     */
    @Query("SELECT v FROM ProductVariant v WHERE v.id = :variantId AND v.product.merchantId = :merchantId")
    Optional<ProductVariant> findByIdAndMerchantId(@Param("variantId") Long variantId, @Param("merchantId") Long merchantId);

    /**
     * 根据商品ID和商家ID查找变体
     */
    @Query("SELECT v FROM ProductVariant v WHERE v.product.id = :productId AND v.product.merchantId = :merchantId")
    List<ProductVariant> findByProductIdAndMerchantId(@Param("productId") Long productId, @Param("merchantId") Long merchantId);

    /**
     * 根据SKU和商家ID查找变体
     */
    @Query("SELECT v FROM ProductVariant v WHERE v.sku = :sku AND v.product.merchantId = :merchantId")
    Optional<ProductVariant> findBySkuAndMerchantId(@Param("sku") String sku, @Param("merchantId") Long merchantId);

    /**
     * 查找低库存的变体（库存小于指定阈值）
     */
    @Query("SELECT v FROM ProductVariant v WHERE v.stock < :threshold AND v.product.merchantId = :merchantId")
    List<ProductVariant> findLowStockVariants(@Param("merchantId") Long merchantId, @Param("threshold") Integer threshold);

    /**
     * 查找已售罄的变体
     */
    @Query("SELECT v FROM ProductVariant v WHERE v.stock = 0 AND v.product.merchantId = :merchantId")
    List<ProductVariant> findOutOfStockVariants(@Param("merchantId") Long merchantId);

    /**
     * 批量更新变体价格
     */
    @Modifying
    @Query("UPDATE ProductVariant v SET v.price = :price WHERE v.id = :variantId")
    int updatePrice(@Param("variantId") Long variantId, @Param("price") java.math.BigDecimal price);

    /**
     * 根据多个ID查找变体
     */
    List<ProductVariant> findByIdIn(List<Long> ids);
}