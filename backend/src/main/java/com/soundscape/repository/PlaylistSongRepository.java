// PlaylistSongRepository.java
package com.soundscape.repository;

import com.soundscape.entry.PlaylistSong;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PlaylistSongRepository extends JpaRepository<PlaylistSong, Long> {

    // 根据歌单ID查找歌曲
    List<PlaylistSong> findByPlaylistIdOrderByOrderNumAsc(Long playlistId);

    // 批量根据歌单ID查找歌曲（避免歌单列表 N+1 查询）
    List<PlaylistSong> findByPlaylistIdInOrderByOrderNumAsc(List<Long> playlistIds);

    // 根据歌单ID和歌曲ID查找（单个）
    Optional<PlaylistSong> findByPlaylistIdAndSongId(Long playlistId, Long songId);

    // 检查歌曲是否在歌单中
    boolean existsByPlaylistIdAndSongId(Long playlistId, Long songId);

    // 从歌单中删除歌曲
    void deleteByPlaylistIdAndSongId(Long playlistId, Long songId);

    // 统计歌单中的歌曲数量
    long countByPlaylistId(Long playlistId);

    // 批量删除歌曲
    @Modifying
    @Query("DELETE FROM PlaylistSong ps WHERE ps.playlistId = :playlistId AND ps.songId IN :songIds")
    void deleteByPlaylistIdAndSongIds(@Param("playlistId") Long playlistId,
                                      @Param("songIds") List<Long> songIds);

    // 更新歌曲顺序 - 添加缺失的方法
    @Modifying
    @Query("UPDATE PlaylistSong ps SET ps.orderNum = :orderNum WHERE ps.playlistId = :playlistId AND ps.songId = :songId")
    void updateOrderNum(@Param("playlistId") Long playlistId,
                        @Param("songId") Long songId,
                        @Param("orderNum") Integer orderNum);

    // 获取歌单中最大的排序号
    @Query("SELECT COALESCE(MAX(ps.orderNum), -1) FROM PlaylistSong ps WHERE ps.playlistId = :playlistId")
    Integer findMaxOrderNumByPlaylistId(@Param("playlistId") Long playlistId);
}