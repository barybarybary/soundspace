package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.ShopApply;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShopApplyRepository extends JpaRepository<ShopApply, Long> {

    // 根据用户ID查找申请记录
    Optional<ShopApply> findByUserId(Long userId);

    // 根据状态查找申请记录（按时间倒序）
    List<ShopApply> findByStatusOrderByApplyTimeDesc(String status);

    // 查找用户最近一次的申请记录
    @Query("SELECT sa FROM ShopApply sa WHERE sa.userId = :userId ORDER BY sa.applyTime DESC")
    List<ShopApply> findLatestByUserId(@Param("userId") Long userId);

    // 统计不同状态的申请数量
    @Query("SELECT COUNT(sa) FROM ShopApply sa WHERE sa.status = :status")
    Long countByStatus(@Param("status") String status);

    // 检查用户是否有待处理的申请
    @Query("SELECT CASE WHEN COUNT(sa) > 0 THEN TRUE ELSE FALSE END FROM ShopApply sa WHERE sa.userId = :userId AND sa.status = 'pending'")
    boolean existsPendingApplyByUserId(@Param("userId") Long userId);

    // 根据用户ID和状态查找申请
    List<ShopApply> findByUserIdAndStatus(Long userId, String status);
}