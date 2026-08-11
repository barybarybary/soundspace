package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    /**
     * 检查用户是否点赞了帖子
     */
    boolean existsByPostIdAndUserId(Long postId, Long userId);

    /**
     * 根据帖子和用户删除点赞关系
     */
    void deleteByPostIdAndUserId(Long postId, Long userId);

    /**
     * 统计帖子的点赞数量
     */
    long countByPostId(Long postId);

    /**
     * 获取用户点赞的帖子ID列表
     */
    @Query("SELECT pl.postId FROM PostLike pl WHERE pl.userId = :userId")
    List<Long> findPostIdsByUserId(@Param("userId") Long userId);

    /**
     * 批量检查用户是否点赞了多个帖子
     */
    @Query("SELECT pl.postId FROM PostLike pl WHERE pl.postId IN :postIds AND pl.userId = :userId")
    List<Long> findLikedPostIdsByUser(@Param("postIds") List<Long> postIds, @Param("userId") Long userId);

    /**
     * 删除帖子的所有点赞（当帖子被删除时）
     */
    @Modifying
    @Query("DELETE FROM PostLike pl WHERE pl.postId = :postId")
    void deleteAllByPostId(@Param("postId") Long postId);

    /**
     * 删除用户的所有点赞（当用户被删除时）
     */
    @Modifying
    @Query("DELETE FROM PostLike pl WHERE pl.userId = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);

    /**
     * 根据点赞类型统计
     */
    long countByPostIdAndLikeType(Long postId, String likeType);

    /**
     * 获取帖子的点赞用户ID列表
     */
    @Query("SELECT pl.userId FROM PostLike pl WHERE pl.postId = :postId")
    List<Long> findUserIdsByPostId(@Param("postId") Long postId);
}