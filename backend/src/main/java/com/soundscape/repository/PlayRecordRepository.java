package com.soundscape.repository;

import com.soundscape.entry.PlayRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface PlayRecordRepository extends JpaRepository<PlayRecord, Long> {

    // 方法1：按用户ID查询所有播放记录，按播放时间倒序
    List<PlayRecord> findByUserIdOrderByPlayTimeDesc(Long userId);

    // 方法2：修复的查询 - 获取每个歌曲的最新播放记录
    @Query(value = "SELECT pr.* FROM play_records pr " +
            "WHERE pr.id IN (" +
            "    SELECT MAX(p.id) FROM play_records p " +
            "    WHERE p.user_id = :userId " +
            "    GROUP BY p.song_id" +
            ") " +
            "AND pr.user_id = :userId " +
            "ORDER BY pr.play_time DESC",
            nativeQuery = true)
    List<PlayRecord> findRecentSongsByUserId(@Param("userId") Long userId);

    // 方法3：按用户ID和时间范围查询
    List<PlayRecord> findByUserIdAndPlayTimeBetween(Long userId, Date start, Date end);

    // 方法4：统计用户播放次数
    @Query("SELECT COUNT(pr) FROM PlayRecord pr WHERE pr.userId = :userId")
    Long countByUserId(@Param("userId") Long userId);

    // 方法5：统计歌曲播放次数
    Long countBySongId(Long songId);

    // 批量统计多首歌曲播放次数（避免逐歌曲 N+1 查询）
    @Query("SELECT pr.songId, COUNT(pr) FROM PlayRecord pr WHERE pr.songId IN :songIds GROUP BY pr.songId")
    List<Object[]> countBySongIdIn(@Param("songIds") List<Long> songIds);

    void deleteBySongId(Long songId);

    // 方法6：获取用户播放最多的歌曲（简化版）
    @Query("SELECT pr.songId FROM PlayRecord pr WHERE pr.userId = :userId GROUP BY pr.songId ORDER BY COUNT(pr.id) DESC")
    List<Long> findTopSongIdsByUserId(@Param("userId") Long userId, org.springframework.data.domain.Pageable pageable);

    // 方法7：获取用户播放最多的歌曲（带播放次数）
    @Query(value = "SELECT song_id, COUNT(*) as play_count FROM play_records " +
            "WHERE user_id = :userId " +
            "GROUP BY song_id " +
            "ORDER BY play_count DESC",
            nativeQuery = true)
    List<Object[]> findTopSongsWithCountByUserId(@Param("userId") Long userId);

    // 方法8：检查用户是否播放过某歌曲
    boolean existsByUserIdAndSongId(Long userId, Long songId);

    // 方法9：获取用户对特定歌曲的播放记录
    List<PlayRecord> findByUserIdAndSongIdOrderByPlayTimeDesc(Long userId, Long songId);

    // 方法10：删除用户的播放记录
    void deleteByUserId(Long userId);

    // 方法11：删除用户对特定歌曲的播放记录
    void deleteByUserIdAndSongId(Long userId, Long songId);

    // 方法12：获取用户今天播放的记录
    @Query(value = "SELECT * FROM play_records " +
            "WHERE user_id = :userId " +
            "AND DATE(play_time) = CURDATE() " +
            "ORDER BY play_time DESC",
            nativeQuery = true)
    List<PlayRecord> findTodayPlayRecordsByUserId(@Param("userId") Long userId);

    // 方法13：获取用户最近7天的播放记录
    @Query(value = "SELECT * FROM play_records " +
            "WHERE user_id = :userId " +
            "AND play_time >= DATE_SUB(NOW(), INTERVAL 7 DAY) " +
            "ORDER BY play_time DESC",
            nativeQuery = true)
    List<PlayRecord> findLast7DaysPlayRecordsByUserId(@Param("userId") Long userId);

    // 方法14：获取用户最近30天的播放记录
    @Query(value = "SELECT * FROM play_records " +
            "WHERE user_id = :userId " +
            "AND play_time >= DATE_SUB(NOW(), INTERVAL 30 DAY) " +
            "ORDER BY play_time DESC",
            nativeQuery = true)
    List<PlayRecord> findLast30DaysPlayRecordsByUserId(@Param("userId") Long userId);

    // 方法15：获取用户播放记录总数（按歌曲分组）
    @Query("SELECT COUNT(DISTINCT pr.songId) FROM PlayRecord pr WHERE pr.userId = :userId")
    Long countDistinctSongsByUserId(@Param("userId") Long userId);

    // 方法16：获取用户的播放历史（分页）
    @Query("SELECT pr FROM PlayRecord pr WHERE pr.userId = :userId ORDER BY pr.playTime DESC")
    List<PlayRecord> findUserPlayHistory(@Param("userId") Long userId, org.springframework.data.domain.Pageable pageable);

    // ========== 新增方法（用于数据分析） ==========

    // 方法17：统计本月播放量
    @Query("SELECT COUNT(pr) FROM PlayRecord pr WHERE pr.songId = :songId AND pr.playTime >= :startOfMonth")
    Long countBySongIdAndMonth(@Param("songId") Long songId, @Param("startOfMonth") Date startOfMonth);

    // 方法18：统计今日播放量
    @Query("SELECT COUNT(pr) FROM PlayRecord pr WHERE pr.songId = :songId AND pr.playTime >= :startOfDay")
    Long countBySongIdAndDay(@Param("songId") Long songId, @Param("startOfDay") Date startOfDay);

    // 方法19：按日期分组统计播放量（过去7天）
    @Query(value = "SELECT DATE(play_time) as date, COUNT(*) as count " +
            "FROM play_records " +
            "WHERE song_id = :songId AND play_time >= :startDate " +
            "GROUP BY DATE(play_time) " +
            "ORDER BY date DESC " +
            "LIMIT 7", nativeQuery = true)
    List<Object[]> findPlayTrendBySongId(@Param("songId") Long songId, @Param("startDate") Date startDate);

    // 方法20：按时间范围统计播放量
    Long countBySongIdAndPlayTimeBetween(Long songId, Date startTime, Date endTime);

    // 方法21：获取歌曲的播放时间段分布（按小时）
    @Query(value = "SELECT HOUR(play_time) as hour, COUNT(*) as count FROM play_records " +
            "WHERE song_id = :songId AND play_time >= :startDate " +
            "GROUP BY HOUR(play_time) " +
            "ORDER BY hour", nativeQuery = true)
    List<Object[]> findPlayDistributionByHour(@Param("songId") Long songId, @Param("startDate") Date startDate);

    // 方法22：获取歌曲的播放地理分布（如果有location字段）
    @Query(value = "SELECT location, COUNT(*) as count FROM play_records " +
            "WHERE song_id = :songId AND location IS NOT NULL AND play_time >= :startDate " +
            "GROUP BY location " +
            "ORDER BY count DESC " +
            "LIMIT 10", nativeQuery = true)
    List<Object[]> findPlayDistributionByLocation(@Param("songId") Long songId, @Param("startDate") Date startDate);

    // 方法23：获取歌曲的活跃听众（播放次数最多的用户）
    @Query(value = "SELECT user_id, COUNT(*) as play_count FROM play_records " +
            "WHERE song_id = :songId " +
            "GROUP BY user_id " +
            "ORDER BY play_count DESC " +
            "LIMIT 20", nativeQuery = true)
    List<Object[]> findTopListenersBySongId(@Param("songId") Long songId);

    // 方法24：获取用户对歌曲的平均播放时长（如果有duration字段）
    @Query(value = "SELECT AVG(duration) FROM play_records " +
            "WHERE song_id = :songId AND duration IS NOT NULL AND duration > 0",
            nativeQuery = true)
    Double findAveragePlayDurationBySongId(@Param("songId") Long songId);

    // 方法25：获取歌曲的播放完成率（播放时长超过歌曲时长80%的比例）
    @Query(value = "SELECT " +
            "(SELECT COUNT(*) FROM play_records WHERE song_id = :songId AND duration >= :minDuration) * 100.0 / " +
            "(SELECT COUNT(*) FROM play_records WHERE song_id = :songId) as completion_rate",
            nativeQuery = true)
    Double findPlayCompletionRate(@Param("songId") Long songId, @Param("minDuration") Integer minDuration);
}