package com.soundscape.repository;

import com.soundscape.entry.Song;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface SongRepository extends JpaRepository<Song, Long> {

    // 现有方法保持不变
    Song findByOssKey(String ossKey);

    Page<Song> findByIsActiveTrueOrderByTotalPlayCountDesc(Pageable pageable);

    Page<Song> findByIsActiveTrueOrderByUploadTimeDesc(Pageable pageable);

    @Query("SELECT s FROM Song s WHERE s.isActive = true ORDER BY s.uploadTime DESC")
    List<Song> findByIsActiveTrueOrderByUploadTimeDesc();

    List<Song> findByArtistContainingAndIsActiveTrue(String artist, Pageable pageable);

    List<Song> findByUploadTimeAfterAndIsActiveTrue(Date date);

    @Query("SELECT s FROM Song s WHERE s.isActive = true " +
            "ORDER BY (s.totalPlayCount * 0.7 + s.totalLikeCount * 0.3) DESC")
    List<Song> findHotSongs(Pageable pageable);

    @Query("SELECT s FROM Song s WHERE s.isActive = true " +
            "AND (s.songName LIKE %:keyword% OR s.artist LIKE %:keyword% OR s.album LIKE %:keyword%)")
    List<Song> searchSongs(@Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT s FROM Song s WHERE s.isActive = true AND s.songName LIKE %:keyword%")
    List<Song> findBySongNameContaining(@Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT s FROM Song s WHERE s.isActive = true AND s.artist LIKE %:keyword%")
    List<Song> findByArtistContaining(@Param("keyword") String keyword, Pageable pageable);

    long countByIsActiveTrue();

    // 随机取歌：用"随机 id 偏移"替代 ORDER BY RAND()，避免大表全表排序
    @Query(value = "SELECT * FROM songs WHERE is_active = true AND id >= " +
            "(SELECT FLOOR(RAND() * (SELECT MAX(id) FROM songs))) " +
            "ORDER BY id LIMIT :limit", nativeQuery = true)
    List<Song> findRandomSongs(@Param("limit") int limit);

    @Query("SELECT s FROM Song s WHERE s.isActive = true")
    Page<Song> findAllActiveSongs(Pageable pageable);

    @Query("SELECT s FROM Song s WHERE s.isActive = true ORDER BY s.uploadTime DESC")
    List<Song> findAllActiveSongs();

    // ========== 新增音乐人模块所需方法 ==========

    // 根据艺术家获取所有歌曲（不分页）
    List<Song> findByArtist(String artist);

    // 根据艺术家获取所有活跃歌曲
    List<Song> findByArtistAndIsActiveTrue(String artist);

    // 根据艺术家按播放次数排序
    @Query("SELECT s FROM Song s WHERE s.artist = :artist AND s.isActive = true ORDER BY s.totalPlayCount DESC")
    List<Song> findByArtistOrderByPlayCount(@Param("artist") String artist);

    // 获取所有不重复的艺术家
    @Query("SELECT DISTINCT s.artist FROM Song s WHERE s.artist IS NOT NULL AND s.isActive = true")
    List<String> findAllArtists();

    // 统计艺术家的活跃歌曲数量
    long countByArtistAndIsActiveTrue(String artist);

    // 统计艺术家的总播放量
    @Query("SELECT COALESCE(SUM(s.totalPlayCount), 0) FROM Song s WHERE s.artist = :artist AND s.isActive = true")
    Long sumPlayCountByArtist(@Param("artist") String artist);

    /**
     * 分页搜索歌曲（按歌名、艺术家、专辑），返回 Page 对象
     */
    @Query("SELECT s FROM Song s WHERE s.isActive = true AND " +
            "(s.songName LIKE %:keyword% OR s.artist LIKE %:keyword% OR s.album LIKE %:keyword%)")
    Page<Song> searchSongsPaged(@Param("keyword") String keyword, Pageable pageable);

    // SongRepository.java
    @Query("SELECT s FROM Song s WHERE " +
            "(:keyword IS NULL OR s.songName LIKE %:keyword% OR s.artist LIKE %:keyword% OR s.album LIKE %:keyword%) " +
            "AND (:isActive IS NULL OR s.isActive = :isActive)")
    Page<Song> searchAdmin(@Param("keyword") String keyword,
                           @Param("isActive") Boolean isActive,
                           Pageable pageable);
}