package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.Like;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface LikeRepository extends JpaRepository<Like, Long> {

    // 检查用户是否已经点赞某歌曲
    boolean existsByUserIdAndSongId(Long userId, Long songId);

    // 根据用户ID查找点赞记录
    List<Like> findByUserId(Long userId);

    // 根据歌曲ID查找点赞记录
    List<Like> findBySongId(Long songId);

    // 删除用户的某个歌曲点赞记录
    void deleteByUserIdAndSongId(Long userId, Long songId);

    // 统计用户的总点赞数
    Long countByUserId(Long userId);

    // 统计歌曲的总点赞数
    Long countBySongId(Long songId);

    void deleteBySongId(Long songId);

    // ========== 修复方法（用于数据分析） ==========

    // 统计本月点赞数（修正字段名：createdAt）
    @Query("SELECT COUNT(l) FROM Like l WHERE l.songId = :songId AND l.createdAt >= :startOfMonth")
    Long countBySongIdAndMonth(@Param("songId") Long songId, @Param("startOfMonth") Date startOfMonth);

    // 统计今日点赞数（修正字段名：createdAt）
    @Query("SELECT COUNT(l) FROM Like l WHERE l.songId = :songId AND l.createdAt >= :startOfDay")
    Long countBySongIdAndDay(@Param("songId") Long songId, @Param("startOfDay") Date startOfDay);

    // 按日期分组统计点赞数（过去7天）（修正字段名：created_at）
    @Query(value = "SELECT DATE(created_at) as date, COUNT(*) as count " +
            "FROM likes " +
            "WHERE song_id = :songId AND created_at >= :startDate " +
            "GROUP BY DATE(created_at) " +
            "ORDER BY date DESC " +
            "LIMIT 7", nativeQuery = true)
    List<Object[]> findLikeTrendBySongId(@Param("songId") Long songId, @Param("startDate") Date startDate);

    // 按时间范围统计点赞数（修正方法名：createdAt）
    Long countBySongIdAndCreatedAtBetween(Long songId, Date startTime, Date endTime);

    // 获取用户对歌曲的点赞记录（按时间排序）（修正字段名：createdAt）
    @Query("SELECT l FROM Like l WHERE l.userId = :userId AND l.songId = :songId ORDER BY l.createdAt DESC")
    List<Like> findByUserIdAndSongIdOrderByCreatedAtDesc(@Param("userId") Long userId, @Param("songId") Long songId);

    // 批量检查用户是否点赞了多个歌曲
    @Query("SELECT l.songId FROM Like l WHERE l.userId = :userId AND l.songId IN :songIds")
    List<Long> findLikedSongIdsByUserId(@Param("userId") Long userId, @Param("songIds") List<Long> songIds);
}