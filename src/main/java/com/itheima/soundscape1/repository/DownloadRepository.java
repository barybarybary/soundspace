package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.Download;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface DownloadRepository extends JpaRepository<Download, Long> {

    // 根据用户ID查找下载记录（按时间倒序）
    List<Download> findByUserIdOrderByDownloadTimeDesc(Long userId);

    // 根据用户ID分页查询下载记录
    Page<Download> findByUserId(Long userId, Pageable pageable);

    // 根据用户ID查找下载记录（不分页）
    List<Download> findByUserId(Long userId);

    // 统计用户的下载次数
    Long countByUserId(Long userId);

    // 统计歌曲的下载次数
    Long countBySongId(Long songId);

    // 统计用户成功下载次数
    Long countByUserIdAndSuccessTrue(Long userId);

    // 统计用户失败下载次数
    Long countByUserIdAndSuccessFalse(Long userId);

    // 检查用户是否已下载过某首歌
    boolean existsByUserIdAndSongId(Long userId, Long songId);

    // 根据用户ID删除所有下载记录
    void deleteByUserId(Long userId);

    // 根据用户ID和记录ID删除特定记录
    void deleteByUserIdAndId(Long userId, Long id);

    // 获取用户最近一次下载记录
    @Query("SELECT d FROM Download d WHERE d.userId = :userId ORDER BY d.downloadTime DESC")
    List<Download> findLatestUserDownloads(@Param("userId") Long userId, Pageable pageable);

    // ========== 新增方法（用于数据分析） ==========

    // 统计本月下载数
    @Query("SELECT COUNT(d) FROM Download d WHERE d.songId = :songId AND d.downloadTime >= :startOfMonth")
    Long countBySongIdAndMonth(@Param("songId") Long songId, @Param("startOfMonth") Date startOfMonth);

    // 统计今日下载数
    @Query("SELECT COUNT(d) FROM Download d WHERE d.songId = :songId AND d.downloadTime >= :startOfDay")
    Long countBySongIdAndDay(@Param("songId") Long songId, @Param("startOfDay") Date startOfDay);

    // 按日期分组统计下载数（过去7天）
    @Query(value = "SELECT DATE(download_time) as date, COUNT(*) as count " +
            "FROM download " +
            "WHERE song_id = :songId AND download_time >= :startDate " +
            "GROUP BY DATE(download_time) " +
            "ORDER BY date DESC " +
            "LIMIT 7", nativeQuery = true)
    List<Object[]> findDownloadTrendBySongId(@Param("songId") Long songId, @Param("startDate") Date startDate);

    // 按时间范围统计下载数
    Long countBySongIdAndDownloadTimeBetween(Long songId, Date startTime, Date endTime);

    // 获取用户最近N天的下载记录
    @Query(value = "SELECT * FROM download " +
            "WHERE user_id = :userId AND download_time >= DATE_SUB(NOW(), INTERVAL :days DAY) " +
            "ORDER BY download_time DESC", nativeQuery = true)
    List<Download> findUserDownloadsInDays(@Param("userId") Long userId, @Param("days") Integer days);

    // 获取歌曲的热门下载用户（下载次数最多的用户）
    @Query(value = "SELECT user_id, COUNT(*) as download_count FROM download " +
            "WHERE song_id = :songId " +
            "GROUP BY user_id " +
            "ORDER BY download_count DESC " +
            "LIMIT 10", nativeQuery = true)
    List<Object[]> findTopDownloadUsersBySongId(@Param("songId") Long songId);
}