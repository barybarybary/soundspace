package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.ShopInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ShopInfoRepository extends JpaRepository<ShopInfo, Long> {

    // 根据用户ID查找店铺信息
    Optional<ShopInfo> findByUserId(Long userId);

    // 根据店铺名称模糊搜索
    List<ShopInfo> findByShopNameContaining(String shopName);

    // 根据状态查找店铺
    List<ShopInfo> findByStatusOrderByCreateTimeDesc(String status);

    // 检查店铺名称是否已存在
    boolean existsByShopName(String shopName);

    // 检查用户是否有店铺
    boolean existsByUserId(Long userId);

    // 获取活跃店铺列表
    @Query("SELECT s FROM ShopInfo s WHERE s.status = 'active' ORDER BY s.createTime DESC")
    List<ShopInfo> findAllActiveShops();

    // 获取所有店铺数量
    @Query("SELECT COUNT(s) FROM ShopInfo s")
    Long countAllShops();

    // 获取活跃店铺数量
    @Query("SELECT COUNT(s) FROM ShopInfo s WHERE s.status = 'active'")
    Long countActiveShops();

    // 统计总订单数
    @Query("SELECT COALESCE(SUM(s.totalOrders), 0) FROM ShopInfo s")
    Long sumTotalOrders();

    // 统计总收入
    @Query("SELECT COALESCE(SUM(s.totalRevenue), 0) FROM ShopInfo s")
    BigDecimal sumTotalRevenue();
}