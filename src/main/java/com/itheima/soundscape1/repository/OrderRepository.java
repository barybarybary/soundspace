package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.Order;
import com.itheima.soundscape1.entry.OrderStatus;
import com.itheima.soundscape1.entry.PaymentMethod;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // ---------- 用户订单：主表分页（不抓取集合）----------
    Page<Order> findByUserId(Long userId, Pageable pageable);
    Page<Order> findByUserIdAndStatus(Long userId, OrderStatus status, Pageable pageable);

    // ---------- 商家订单：主表分页（不抓取集合）----------
    Page<Order> findByShopId(Long shopId, Pageable pageable);
    Page<Order> findByShopIdAndStatus(Long shopId, OrderStatus status, Pageable pageable);

    // ---------- 单笔订单查询（带集合抓取）----------
    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Order> findByOrderNumber(String orderNumber);

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Order> findById(Long id);

    // ---------- 批量查询完整订单（带集合抓取）----------
    @EntityGraph(attributePaths = {"items", "items.product"})
    List<Order> findByIdIn(List<Long> orderIds);


    // ========== 修复历史 COD 订单 ==========
    List<Order> findByPaymentMethodAndStatus(PaymentMethod paymentMethod, OrderStatus status);
    // ============ 超时订单 ============
    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.items " +
            "WHERE o.status = com.itheima.soundscape1.entry.OrderStatus.PENDING " +
            "AND o.expiredAt < :now")
    List<Order> findExpiredOrders(@Param("now") LocalDateTime now);

    // ---------- 按用户、状态、日期查询 ----------
    @Query("SELECT o FROM Order o WHERE o.userId = :userId " +
            "AND (:status IS NULL OR o.status = :status) " +
            "AND o.createdAt >= :startDate")
    Page<Order> findByUserAndStatusAndDate(@Param("userId") Long userId,
                                           @Param("status") OrderStatus status,
                                           @Param("startDate") LocalDateTime startDate,
                                           Pageable pageable);

    // ============ 商家收入统计相关查询 ============
    @Query("SELECT COUNT(o), COALESCE(SUM(o.finalAmount), 0) FROM Order o " +
            "WHERE o.shopId = :shopId AND o.status = com.itheima.soundscape1.entry.OrderStatus.COMPLETED")
    List<Object[]> getTotalStatsByShopId(@Param("shopId") Long shopId);

    @Query("SELECT COUNT(o), COALESCE(SUM(o.finalAmount), 0) FROM Order o " +
            "WHERE o.shopId = :shopId AND o.status = com.itheima.soundscape1.entry.OrderStatus.COMPLETED " +
            "AND o.createdAt BETWEEN :start AND :end")
    List<Object[]> getStatsByShopIdAndDateRange(@Param("shopId") Long shopId,
                                                @Param("start") LocalDateTime start,
                                                @Param("end") LocalDateTime end);

    @Query(value = "SELECT DATE(o.created_at) as day, " +
            "       COUNT(o.id) as order_count, " +
            "       COALESCE(SUM(o.final_amount), 0) as income " +
            "FROM orders o " +
            "WHERE o.shop_id = :shopId " +
            "  AND o.created_at >= :startDate " +
            "  AND o.status = 'COMPLETED' " +
            "GROUP BY DATE(o.created_at) " +
            "ORDER BY day", nativeQuery = true)
    List<Object[]> getDailyTrend(@Param("shopId") Long shopId,
                                 @Param("startDate") LocalDateTime startDate);

    // ---------- 查询所有订单号缺失的订单 ----------
    List<Order> findByOrderNumberIsNull();

    // ========== 按状态列表分页查询（用于 Dashboard 活动）==========
    Page<Order> findByStatusIn(List<OrderStatus> statuses, Pageable pageable);

    // ========== Dashboard 统计方法：订单数和总收入按时间范围 ==========
    @Query("SELECT COUNT(o), COALESCE(SUM(o.finalAmount), 0) FROM Order o " +
            "WHERE o.createdAt BETWEEN :start AND :end " +
            "AND o.status = com.itheima.soundscape1.entry.OrderStatus.PAID")
    List<Object[]> getOrderStatsByDateRange(@Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end);

    // ========== 新增：按支付方式统计收入分布 ==========
    @Query("SELECT o.paymentMethod, COALESCE(SUM(o.finalAmount), 0) FROM Order o " +
            "WHERE o.createdAt BETWEEN :start AND :end " +
            "AND o.status = com.itheima.soundscape1.entry.OrderStatus.PAID " +
            "GROUP BY o.paymentMethod")
    List<Object[]> getRevenueDistribution(@Param("start") LocalDateTime start,
                                          @Param("end") LocalDateTime end);
}