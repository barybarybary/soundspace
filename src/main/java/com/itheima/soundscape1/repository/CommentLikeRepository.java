package com.itheima.soundscape1.repository;

import com.itheima.soundscape1.entry.CommentLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommentLikeRepository extends JpaRepository<CommentLike, Long> {

    // 基础方法
    boolean existsByCommentIdAndUserId(Long commentId, Long userId);

    void deleteByCommentIdAndUserId(Long commentId, Long userId);

    long countByCommentId(Long commentId);

    // 查找用户点赞的评论ID列表
    @Query("SELECT cl.commentId FROM CommentLike cl WHERE cl.userId = :userId")
    List<Long> findCommentIdsByUserId(@Param("userId") Long userId);

    // 批量检查用户是否点赞了多个评论
    @Query("SELECT cl.commentId FROM CommentLike cl WHERE cl.commentId IN :commentIds AND cl.userId = :userId")
    List<Long> findLikedCommentIdsByUser(@Param("commentIds") List<Long> commentIds, @Param("userId") Long userId);

    // 查找评论的点赞用户ID列表
    @Query("SELECT cl.userId FROM CommentLike cl WHERE cl.commentId = :commentId")
    List<Long> findUserIdsByCommentId(@Param("commentId") Long commentId);

    // 查找特定评论和用户的点赞记录
    Optional<CommentLike> findByCommentIdAndUserId(Long commentId, Long userId);

    // 统计用户的评论点赞数量
    @Query("SELECT COUNT(cl) FROM CommentLike cl WHERE cl.userId = :userId")
    long countByUserId(@Param("userId") Long userId);

    // 删除评论的所有点赞记录
    @Modifying
    @Query("DELETE FROM CommentLike cl WHERE cl.commentId = :commentId")
    void deleteAllByCommentId(@Param("commentId") Long commentId);

    // 删除用户的所有评论点赞记录
    @Modifying
    @Query("DELETE FROM CommentLike cl WHERE cl.userId = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);

    // 根据评论ID列表删除点赞记录
    @Modifying
    @Query("DELETE FROM CommentLike cl WHERE cl.commentId IN :commentIds")
    void deleteAllByCommentIds(@Param("commentIds") List<Long> commentIds);

    // 批量查找用户对评论的点赞状态 - 修正方法名和参数
    @Query("SELECT cl.commentId FROM CommentLike cl WHERE cl.commentId IN :commentIds AND cl.userId = :userId")
    List<Long> findLikedCommentIdsInList(@Param("commentIds") List<Long> commentIds, @Param("userId") Long userId);

    // 查找用户最近点赞的评论 - 修正字段名和LIMIT语法
    @Query(value = "SELECT cl.commentId FROM CommentLike cl WHERE cl.userId = :userId ORDER BY cl.createdAt DESC LIMIT :limit", nativeQuery = true)
    List<Long> findRecentLikedCommentIds(@Param("userId") Long userId, @Param("limit") int limit);
}