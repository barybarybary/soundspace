package com.soundscape.repository;

import com.soundscape.entry.Follow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface FollowRepository extends JpaRepository<Follow, Long> {

    // ==================== 原有方法（用户关注用户）====================

    /**
     * 检查关注关系是否存在（不区分目标类型）
     */
    boolean existsByFollowerIdAndTargetId(Long followerId, Long targetId);

    /**
     * 删除关注关系（不区分目标类型）
     */
    void deleteByFollowerIdAndTargetId(Long followerId, Long targetId);

    /**
     * 获取用户的关注列表（所有类型）
     */
    List<Follow> findByFollowerId(Long followerId);

    /**
     * 获取用户的粉丝列表（所有类型）
     */
    List<Follow> findByTargetId(Long targetId);

    /**
     * 统计用户的关注数量（所有类型）
     */
    long countByFollowerId(Long followerId);

    /**
     * 统计用户的粉丝数量（所有类型）
     */
    long countByTargetId(Long targetId);

    // ==================== 新增方法（支持 targetType）====================

    /**
     * 检查指定类型的关注关系是否存在
     */
    boolean existsByFollowerIdAndTargetIdAndTargetType(
            Long followerId, Long targetId, String targetType);

    /**
     * 查找指定类型的关注关系
     */
    Follow findByFollowerIdAndTargetIdAndTargetType(
            Long followerId, Long targetId, String targetType);

    /**
     * 批量互关检查：这些 followerId 是否都关注了 userId（用于关注列表，避免 N+1）
     */
    @Query("SELECT f.followerId FROM Follow f WHERE f.targetId = :userId AND f.followerId IN :followerIds AND f.targetType = 'user'")
    List<Long> findFollowerIdsFollowingUser(@Param("userId") Long userId, @Param("followerIds") List<Long> followerIds);

    /**
     * 批量互关检查：userId 关注了哪些 targetId（用于粉丝列表，避免 N+1）
     */
    @Query("SELECT f.targetId FROM Follow f WHERE f.followerId = :userId AND f.targetId IN :targetIds AND f.targetType = 'user'")
    List<Long> findTargetIdsFollowedByUser(@Param("userId") Long userId, @Param("targetIds") List<Long> targetIds);

    /**
     * 删除指定类型的关注关系
     */
    void deleteByFollowerIdAndTargetIdAndTargetType(
            Long followerId, Long targetId, String targetType);

    /**
     * 统计指定目标的粉丝数量（按类型）
     */
    long countByTargetIdAndTargetType(Long targetId, String targetType);

    /**
     * 统计用户的关注数量（按类型）
     */
    long countByFollowerIdAndTargetType(Long followerId, String targetType);

    /**
     * 获取用户关注的指定类型目标列表
     */
    List<Follow> findByFollowerIdAndTargetType(Long followerId, String targetType);

    /**
     * 获取指定类型目标的粉丝列表
     */
    List<Follow> findByTargetIdAndTargetType(Long targetId, String targetType);

    // ==================== 自定义查询方法 ====================

    /**
     * 获取互相关注的用户ID列表
     */
    @Query("SELECT f1.followerId FROM Follow f1 " +
            "WHERE f1.targetType = 'user' AND f1.followerId = :userId " +
            "AND EXISTS (SELECT 1 FROM Follow f2 " +
            "WHERE f2.followerId = f1.targetId AND f2.targetId = :userId AND f2.targetType = 'user')")
    List<Long> findMutualFollowUserIds(@Param("userId") Long userId);

    /**
     * 检查是否互相关注（用户类型）
     */
    @Query("SELECT CASE WHEN COUNT(f) > 0 THEN true ELSE false END " +
            "FROM Follow f WHERE f.followerId = :userId1 AND f.targetId = :userId2 AND f.targetType = 'user' " +
            "AND EXISTS (SELECT 1 FROM Follow f2 WHERE f2.followerId = :userId2 AND f2.targetId = :userId1 AND f2.targetType = 'user')")
    boolean isMutualFollow(@Param("userId1") Long userId1, @Param("userId2") Long userId2);

    /**
     * 批量删除关注关系
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM Follow f WHERE f.followerId = :followerId AND f.targetType = :targetType AND f.targetId IN :targetIds")
    int deleteByFollowerIdAndTargetTypeAndTargetIdIn(
            @Param("followerId") Long followerId,
            @Param("targetType") String targetType,
            @Param("targetIds") List<Long> targetIds);

    /**
     * 获取用户关注的所有目标ID（指定类型）
     */
    @Query("SELECT f.targetId FROM Follow f WHERE f.followerId = :followerId AND f.targetType = :targetType")
    List<Long> findTargetIdsByFollowerIdAndTargetType(
            @Param("followerId") Long followerId,
            @Param("targetType") String targetType);

    /**
     * 获取关注用户的所有粉丝ID
     */
    @Query("SELECT f.followerId FROM Follow f WHERE f.targetId = :targetId AND f.targetType = :targetType")
    List<Long> findFollowerIdsByTargetIdAndTargetType(
            @Param("targetId") Long targetId,
            @Param("targetType") String targetType);

    /**
     * 统计用户的互相关注数量
     */
    @Query("SELECT COUNT(DISTINCT f1.followerId) FROM Follow f1 " +
            "WHERE f1.targetType = 'user' AND f1.targetId = :userId " +
            "AND EXISTS (SELECT 1 FROM Follow f2 " +
            "WHERE f2.followerId = :userId AND f2.targetId = f1.followerId AND f2.targetType = 'user')")
    long countMutualFollowers(@Param("userId") Long userId);

    /**
     * 分页查询关注列表
     */
    @Query("SELECT f FROM Follow f WHERE f.followerId = :followerId AND f.targetType = :targetType " +
            "ORDER BY f.created DESC")
    List<Follow> findByFollowerIdAndTargetTypeOrderByCreatedDesc(
            @Param("followerId") Long followerId,
            @Param("targetType") String targetType);

    /**
     * 分页查询粉丝列表
     */
    @Query("SELECT f FROM Follow f WHERE f.targetId = :targetId AND f.targetType = :targetType " +
            "ORDER BY f.created DESC")
    List<Follow> findByTargetIdAndTargetTypeOrderByCreatedDesc(
            @Param("targetId") Long targetId,
            @Param("targetType") String targetType);

    /**
     * 检查多个关注关系是否存在
     */
    @Query("SELECT f FROM Follow f WHERE f.followerId = :followerId AND f.targetType = :targetType " +
            "AND f.targetId IN :targetIds")
    List<Follow> findByFollowerIdAndTargetTypeAndTargetIdIn(
            @Param("followerId") Long followerId,
            @Param("targetType") String targetType,
            @Param("targetIds") List<Long> targetIds);

    /**
     * 获取用户的最近关注（按时间倒序）
     */
    @Query(value = "SELECT * FROM follow WHERE userid = :followerId AND target_type = :targetType " +
            "ORDER BY created DESC LIMIT :limit", nativeQuery = true)
    List<Follow> findRecentFollows(
            @Param("followerId") Long followerId,
            @Param("targetType") String targetType,
            @Param("limit") int limit);

    /**
     * 获取用户的最近粉丝（按时间倒序）
     */
    @Query(value = "SELECT * FROM follow WHERE target_id = :targetId AND target_type = :targetType " +
            "ORDER BY created DESC LIMIT :limit", nativeQuery = true)
    List<Follow> findRecentFollowers(
            @Param("targetId") Long targetId,
            @Param("targetType") String targetType,
            @Param("limit") int limit);
}