package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.OrderItem;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    /**
     * 热门商品排行（按销量）
     */
    @Query("SELECT oi.product.id, p.name, p.cover, SUM(oi.quantity) as salesCount, SUM(oi.subtotal) as salesAmount " +
            "FROM OrderItem oi " +
            "JOIN oi.order o " +
            "JOIN oi.product p " +
            "WHERE o.shopId = :shopId " +
            "  AND o.createdAt >= :startDate " +
            "  AND o.status IN (" +
            "com.itheima.soundscape1.entry.OrderStatus.PAID, " +
            "com.itheima.soundscape1.entry.OrderStatus.COMPLETED, " +
            "com.itheima.soundscape1.entry.OrderStatus.REFUNDED) " +
            "GROUP BY oi.product.id, p.name, p.cover " +
            "ORDER BY salesCount DESC")
    List<Object[]> findTopProductsByShopIdAndDate(@Param("shopId") Long shopId,
                                                  @Param("startDate") LocalDateTime startDate,
                                                  Pageable pageable);

    /**
     * 商品类别分布 - 按商品数量统计
     */
    @Query("SELECT c.name, COUNT(p.id) " +
            "FROM Product p " +
            "JOIN p.category c " +
            "WHERE p.shopId = :shopId " +
            "GROUP BY c.id, c.name")
    List<Object[]> getCategoryCountStatsByShopId(@Param("shopId") Long shopId);

    /**
     * 商品类别分布 - 按销售额统计
     */
    @Query("SELECT c.name, COALESCE(SUM(oi.subtotal), 0) " +
            "FROM OrderItem oi " +
            "JOIN oi.product p " +
            "JOIN p.category c " +
            "JOIN oi.order o " +
            "WHERE o.shopId = :shopId " +
            "  AND o.status IN (" +
            "com.itheima.soundscape1.entry.OrderStatus.PAID, " +
            "com.itheima.soundscape1.entry.OrderStatus.COMPLETED, " +
            "com.itheima.soundscape1.entry.OrderStatus.REFUNDED) " +
            "GROUP BY c.id, c.name")
    List<Object[]> getCategorySalesStatsByShopId(@Param("shopId") Long shopId);
}