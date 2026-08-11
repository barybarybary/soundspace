// PlaylistRepository.java
package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.Playlist;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PlaylistRepository extends JpaRepository<Playlist, Long> {

    // 根据用户ID查找歌单
    List<Playlist> findByUserIdAndIsPublicOrderByCreatedAtDesc(Long userId, Boolean isPublic);

    // 根据用户ID查找歌单（不分权限）
    List<Playlist> findByUserId(Long userId);

    // 根据用户ID和是否公开查找歌单（不分排序）
    List<Playlist> findByUserIdAndIsPublic(Long userId, Boolean isPublic);

    // 查找热门歌单（按播放次数排序）
    Page<Playlist> findByIsPublicTrueOrderByPlayCountDesc(Pageable pageable);

    // 查找最新创建的歌单
    Page<Playlist> findByIsPublicTrueOrderByCreatedAtDesc(Pageable pageable);

    // 根据主题查找歌单
    Page<Playlist> findByThemeAndIsPublicTrue(String theme, Pageable pageable);

    // 搜索歌单
    @Query("SELECT p FROM Playlist p WHERE " +
            "(p.title LIKE %:keyword% OR p.description LIKE %:keyword%) " +
            "AND p.isPublic = true")
    Page<Playlist> searchPlaylists(@Param("keyword") String keyword, Pageable pageable);

    // 统计用户创建的歌单数量
    long countByUserId(Long userId);

    // 根据用户ID和是否公开查找歌单（按创建时间排序）- 添加缺失的方法
    Page<Playlist> findByUserIdAndIsPublicOrderByCreatedAtDesc(Long userId, Boolean isPublic, Pageable pageable);
}