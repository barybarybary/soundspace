package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.Musician;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MusicianRepository extends JpaRepository<Musician, Long> {

    // 根据名字搜索
    @Query("SELECT m FROM Musician m WHERE m.name LIKE %:name%")
    Page<Musician> findByNameContaining(@Param("name") String name, Pageable pageable);

    // 按粉丝数降序排列（热门）
    @Query("SELECT m FROM Musician m ORDER BY m.fans DESC")
    Page<Musician> findAllOrderByFansDesc(Pageable pageable);

    // 按创建时间降序排列（最新）
    @Query("SELECT m FROM Musician m ORDER BY m.created DESC")
    Page<Musician> findAllOrderByCreatedDesc(Pageable pageable);

    // 按名字升序排列
    @Query("SELECT m FROM Musician m ORDER BY m.name ASC")
    Page<Musician> findAllOrderByNameAsc(Pageable pageable);

    // 根据名字精确查询
    Musician findByName(String name);

    // 根据用户ID查询关联的音乐人
    Optional<Musician> findByUserId(Long userId);

    // ========== 新增方法：根据名字和用户ID查询（用于查找平台自动生成的音乐人） ==========
    Optional<Musician> findByNameAndUserId(String name, Long userId);
}