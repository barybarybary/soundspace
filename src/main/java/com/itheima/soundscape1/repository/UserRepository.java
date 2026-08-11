package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // 基础查询
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByPhoneNumber(String phoneNumber);
    Optional<User> findByEmailAndPassword(String email, String password);
    Optional<User> findByPhoneNumberAndPassword(String phoneNumber, String password);

    // 新增忽略大小写的邮箱查询
    Optional<User> findByEmailIgnoreCase(String email);

    // 管理员相关
    List<User> findAllByUserType(String userType);
    Page<User> findAllByUserType(String userType, Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.userType != 'admin'")
    List<User> findAllNonAdminUsers();

    Page<User> findAllByUserTypeNot(String userType, Pageable pageable);

    // 搜索非管理员（分页）
    @Query("SELECT u FROM User u WHERE u.userType != 'admin' AND " +
            "(LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<User> searchNonAdminUsers(@Param("keyword") String keyword, Pageable pageable);

    // 搜索管理员（分页）
    @Query("SELECT u FROM User u WHERE u.userType = 'admin' AND " +
            "(LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<User> searchAdmins(@Param("keyword") String keyword, Pageable pageable);

    // 用户类型查询（供AnalyticsService）
    @Query("SELECT u.userType FROM User u WHERE u.id = :userId")
    Optional<String> findUserTypeById(@Param("userId") Long userId);

    @Override
    @Query("SELECT u FROM User u WHERE u.id = :userId")
    Optional<User> findById(@Param("userId") Long userId);

    // ========== 发现用户相关方法 ==========
    @Query("SELECT u FROM User u WHERE u.userType != 'admin' AND u.id != :currentUserId AND " +
            "(LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<User> searchNonAdminUsersExcludingId(@Param("keyword") String keyword,
                                              @Param("currentUserId") Long currentUserId,
                                              Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.userType != 'admin' AND u.id != :currentUserId")
    Page<User> findAllNonAdminUsersExcludingId(@Param("currentUserId") Long currentUserId,
                                               Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.userType = :userType AND u.id != :currentUserId AND " +
            "(LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<User> findByUserTypeAndIdNotAndSearch(@Param("userType") String userType,
                                               @Param("currentUserId") Long currentUserId,
                                               @Param("keyword") String keyword,
                                               Pageable pageable);


    @Query("SELECT u FROM User u WHERE u.typeApplyStatus IS NOT NULL AND u.typeApplyStatus != 'not_needed' " +
            "AND (:keyword IS NULL OR LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "AND (:status IS NULL OR u.typeApplyStatus = :status)")
    Page<User> findAllApplications(@Param("keyword") String keyword,
                                   @Param("status") String status,
                                   Pageable pageable);

    Optional<User> findByIdAndTypeApplyStatusNot(Long userId, String notStatus);


    // ========== Dashboard统计方法 ==========
    @Query("SELECT COUNT(u) FROM User u WHERE u.userType != 'admin'")
    long countNonAdminUsers();

    // ========== 新增：用户增长趋势（每日新增非管理员用户数） ==========
    @Query("SELECT DATE(u.createdAt) as date, COUNT(u) as count " +
            "FROM User u WHERE u.userType != 'admin' AND u.createdAt BETWEEN :start AND :end " +
            "GROUP BY DATE(u.createdAt) ORDER BY DATE(u.createdAt)")
    List<Object[]> countNewUsersByDate(@Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);
}