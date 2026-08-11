package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.UserFavoritePlaylist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface UserFavoritePlaylistRepository extends JpaRepository<UserFavoritePlaylist, Long> {

    boolean existsByUserIdAndPlaylistId(Long userId, Long playlistId);

    void deleteByUserIdAndPlaylistId(Long userId, Long playlistId);

    List<UserFavoritePlaylist> findByUserId(Long userId);

    @Query("SELECT ufp.playlistId FROM UserFavoritePlaylist ufp WHERE ufp.userId = :userId")
    List<Long> findPlaylistIdsByUserId(@Param("userId") Long userId);
}