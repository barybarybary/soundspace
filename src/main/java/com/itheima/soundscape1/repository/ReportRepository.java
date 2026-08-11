package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.Report;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long>, JpaSpecificationExecutor<Report> {

    // 根据状态查找
    List<Report> findByStatusOrderByCreatedAtDesc(String status);
    Page<Report> findByStatus(String status, Pageable pageable);

    // 根据用户ID查找
    List<Report> findByUserIdOrderByCreatedAtDesc(Long userId);

    // 今天用户举报次数
    @Query("SELECT COUNT(r) FROM Report r WHERE r.userId = :userId AND DATE(r.createdAt) = CURRENT_DATE")
    long countTodayReportsByUserId(@Param("userId") Long userId);

    // 今天总举报次数
    @Query("SELECT COUNT(r) FROM Report r WHERE DATE(r.createdAt) = CURRENT_DATE")
    long countTodayReports();

    // 最近24小时举报
    @Query("SELECT r FROM Report r WHERE r.createdAt >= :since ORDER BY r.createdAt DESC")
    List<Report> findByCreatedAtAfterOrderByCreatedAtDesc(@Param("since") LocalDateTime since);

    // 检查用户是否已举报过该目标（原方法，可保留但不再使用，或删除）
    @Query("SELECT COUNT(r) > 0 FROM Report r WHERE r.userId = :userId AND r.targetType = :targetType AND r.targetId = :targetId")
    boolean existsByUserAndTarget(@Param("userId") Long userId, @Param("targetType") String targetType, @Param("targetId") Long targetId);

    // 统计目标被举报次数
    @Query("SELECT COUNT(r) FROM Report r WHERE r.targetType = :targetType AND r.targetId = :targetId")
    long countByTarget(@Param("targetType") String targetType, @Param("targetId") Long targetId);

    // 更新处理状态
    @Modifying
    @Transactional
    @Query("UPDATE Report r SET r.status = :status, r.handleAction = :action, r.adminId = :adminId, " +
            "r.handleRemark = :remark, r.handledAt = :handledAt WHERE r.id = :id")
    int updateHandleStatus(@Param("id") Long id,
                           @Param("status") String status,
                           @Param("action") String action,
                           @Param("adminId") Long adminId,
                           @Param("remark") String remark,
                           @Param("handledAt") LocalDateTime handledAt);

    // 新增：按举报类别统计
    @Query("SELECT r.category, COUNT(r) FROM Report r GROUP BY r.category")
    List<Object[]> countByCategory();

    // 新增：按目标类型统计
    @Query("SELECT r.targetType, COUNT(r) FROM Report r GROUP BY r.targetType")
    List<Object[]> countByTargetType();

    // 新增：按状态和日期范围统计
    @Query("SELECT COUNT(r) FROM Report r WHERE r.status = :status AND r.createdAt BETWEEN :startDate AND :endDate")
    long countByStatusAndDateRange(@Param("status") String status,
                                   @Param("startDate") LocalDateTime startDate,
                                   @Param("endDate") LocalDateTime endDate);

    // 新增：按举报类别和日期范围统计
    @Query("SELECT r.category, COUNT(r) FROM Report r WHERE r.createdAt BETWEEN :startDate AND :endDate GROUP BY r.category")
    List<Object[]> countByCategoryAndDateRange(@Param("startDate") LocalDateTime startDate,
                                               @Param("endDate") LocalDateTime endDate);

    // 新增：按用户ID和举报类别统计
    @Query("SELECT COUNT(r) FROM Report r WHERE r.userId = :userId AND r.category = :category AND DATE(r.createdAt) = CURRENT_DATE")
    long countTodayReportsByUserAndCategory(@Param("userId") Long userId, @Param("category") String category);

    // ========== 新增：统计某个用户对某个目标的举报次数 ==========
    @Query("SELECT COUNT(r) FROM Report r WHERE r.userId = :userId AND r.targetType = :targetType AND r.targetId = :targetId")
    long countByUserAndTarget(@Param("userId") Long userId,
                              @Param("targetType") String targetType,
                              @Param("targetId") Long targetId);
}