// file name: CommunityPostRepository.java - 完整代码（已添加支持多种内容类型的方法）
package com.soundscape.repository;

import com.soundscape.entry.CommunityPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

@Repository
public interface CommunityPostRepository extends JpaRepository<CommunityPost, Long> {

    // ========== 社区帖子相关查询 ==========
    /**
     * 查询社区帖子（只查询type='post'的记录）
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = false ORDER BY cp.isPinned DESC, cp.createdAt DESC")
    Page<CommunityPost> findPosts(Pageable pageable);

    /**
     * 统计帖子总数（只统计type='post'且未删除的记录）
     */
    @Query("SELECT COUNT(cp) FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = false")
    Long countPosts();

    /**
     * 查询用户发布的社区帖子
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.userId = :userId AND cp.isDeleted = false ORDER BY cp.createdAt DESC")
    Page<CommunityPost> findPostsByUserId(@Param("userId") Long userId, Pageable pageable);

    /**
     * 🔴 新增：按类型、用户ID和删除状态统计数量
     */
    @Query("SELECT COUNT(cp) FROM CommunityPost cp WHERE cp.type = :type AND cp.userId = :userId AND cp.isDeleted = false")
    Long countByTypeAndUserIdAndIsDeletedFalse(@Param("type") String type, @Param("userId") Long userId);

    /**
     * 🔴 新增：按类型和删除状态统计数量
     */
    @Query("SELECT COUNT(cp) FROM CommunityPost cp WHERE cp.type = :type AND cp.isDeleted = false")
    Long countByTypeAndIsDeletedFalse(@Param("type") String type);

    /**
     * 查询帖子详情（必须是type='post'）—— 已修改为支持所有非评论类型
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.id = :id AND cp.type != 'comment' AND cp.isDeleted = false")
    CommunityPost findPostById(@Param("id") Long id);

    // ========== 热度管理新增查询方法 ==========

    /**
     * 查询热门帖子（按热度值排序）
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = false " +
            "ORDER BY cp.isRecommended DESC, cp.hotScore DESC, cp.createdAt DESC")
    Page<CommunityPost> findHotPosts(Pageable pageable);

    /**
     * 统计热门帖子数量（新增方法，用于分页统计）
     */
    @Query("SELECT COUNT(cp) FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = false")
    Long countHotPosts();

    /**
     * 查询推荐帖子
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isRecommended = true AND cp.isDeleted = false " +
            "ORDER BY cp.hotScore DESC, cp.createdAt DESC")
    Page<CommunityPost> findRecommendedPosts(Pageable pageable);

    /**
     * 查询需要管理的帖子（管理员用）- 已修改为查询所有非评论类型
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type != 'comment' AND cp.isDeleted = false " +
            "ORDER BY cp.createdAt DESC")
    Page<CommunityPost> findPostsForManagement(Pageable pageable);

    /**
     * 按关键词搜索帖子（管理员用）- 已修改为查询所有非评论类型
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type != 'comment' AND cp.isDeleted = false " +
            "AND (cp.content LIKE %:keyword% OR cp.topics LIKE %:keyword%) " +
            "ORDER BY cp.createdAt DESC")
    Page<CommunityPost> searchPosts(@Param("keyword") String keyword, Pageable pageable);

    // ====== 新增方法：支持多种内容类型的管理 ======
    /**
     * 根据类型列表分页查询内容（管理员用）
     * @param types 允许的内容类型列表
     * @param pageable 分页参数
     * @return 分页结果
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type IN :types AND cp.isDeleted = false ORDER BY cp.createdAt DESC")
    Page<CommunityPost> findPostsByTypes(@Param("types") List<String> types, Pageable pageable);

    /**
     * 根据关键词和类型列表分页搜索内容（管理员用）
     * @param keyword 搜索关键词（已包含 %）
     * @param types 允许的内容类型列表
     * @param pageable 分页参数
     * @return 分页结果
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type IN :types AND cp.isDeleted = false " +
            "AND (cp.content LIKE :keyword OR cp.topics LIKE :keyword) " +
            "ORDER BY cp.createdAt DESC")
    Page<CommunityPost> searchPostsByTypes(@Param("keyword") String keyword, @Param("types") List<String> types, Pageable pageable);

    /**
     * 根据类型列表和创建时间查询内容（用于定时任务）
     * @param types 允许的内容类型列表
     * @param createdAt 创建时间下限
     * @return 内容列表
     */
    List<CommunityPost> findByTypeInAndCreatedAtGreaterThanEqual(List<String> types, LocalDateTime createdAt);

    /**
     * 查询需要重算热度的"过期"帖子：从未算过（hotUpdatedAt IS NULL）或上次更新超过指定时长。
     * 相比按创建时间过滤，能覆盖老帖，避免老帖霸榜。
     *
     * @param types 允许的内容类型列表
     * @param staleBefore 热度计算过期阈值（早于该时间视为过期）
     * @return 过期内容列表
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type IN :types AND " +
            "(cp.hotUpdatedAt IS NULL OR cp.hotUpdatedAt < :staleBefore)")
    List<CommunityPost> findStalePostsByTypes(@Param("types") List<String> types,
                                              @Param("staleBefore") LocalDateTime staleBefore);

    /**
     * 更新热度值
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.hotScore = :hotScore, cp.hotUpdatedAt = :hotUpdatedAt WHERE cp.id = :id")
    int updateHotScore(@Param("id") Long id, @Param("hotScore") Integer hotScore, @Param("hotUpdatedAt") LocalDateTime hotUpdatedAt);

    /**
     * 更新推荐状态
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.isRecommended = :isRecommended, cp.recommendReason = :reason, " +
            "cp.hotScore = :hotScore, cp.hotUpdatedAt = :hotUpdatedAt WHERE cp.id = :id")
    int updateRecommendStatus(@Param("id") Long id, @Param("isRecommended") Boolean isRecommended,
                              @Param("reason") String reason, @Param("hotScore") Integer hotScore,
                              @Param("hotUpdatedAt") LocalDateTime hotUpdatedAt);

    // ========== 软删除相关方法 ==========

    /**
     * 软删除帖子（更新删除状态）
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.isDeleted = :isDeleted WHERE cp.id = :id")
    int updatePostStatus(@Param("id") Long id, @Param("isDeleted") Boolean isDeleted);

    /**
     * 批量软删除帖子（根据ID列表）
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.isDeleted = true WHERE cp.id IN :ids")
    int batchDeletePosts(@Param("ids") List<Long> ids);

    /**
     * 恢复已删除的帖子
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.isDeleted = false WHERE cp.id = :id")
    int restorePost(@Param("id") Long id);

    /**
     * 查询用户被删除的帖子
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.userId = :userId AND cp.isDeleted = true ORDER BY cp.updatedAt DESC")
    Page<CommunityPost> findDeletedPostsByUserId(@Param("userId") Long userId, Pageable pageable);

    /**
     * 增加浏览量
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.viewCount = cp.viewCount + 1 WHERE cp.id = :id")
    int incrementViewCount(@Param("id") Long id);

    /**
     * 增加分享数
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.shareCount = cp.shareCount + 1 WHERE cp.id = :id")
    int incrementShareCount(@Param("id") Long id);

    /**
     * 统计推荐帖子数量
     */
    @Query("SELECT COUNT(cp) FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isRecommended = true AND cp.isDeleted = false")
    Long countRecommendedPosts();

    /**
     * 统计高热度帖子数量
     */
    @Query("SELECT COUNT(cp) FROM CommunityPost cp WHERE cp.type = 'post' AND cp.hotScore >= :threshold AND cp.isDeleted = false")
    Long countHighHotPosts(@Param("threshold") Integer threshold);

    /**
     * 统计已删除的帖子数量
     */
    @Query("SELECT COUNT(cp) FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = true")
    Long countDeletedPosts();

    /**
     * 统计用户被删除的帖子数量
     */
    @Query("SELECT COUNT(cp) FROM CommunityPost cp WHERE cp.type = 'post' AND cp.userId = :userId AND cp.isDeleted = true")
    Long countDeletedPostsByUser(@Param("userId") Long userId);

    /**
     * 获取最近7天热度趋势
     */
    @Query("SELECT DATE(cp.createdAt) as date, AVG(cp.hotScore) as avgHotScore, COUNT(cp) as postCount " +
            "FROM CommunityPost cp " +
            "WHERE cp.type = 'post' AND cp.isDeleted = false AND cp.createdAt >= :since " +
            "GROUP BY DATE(cp.createdAt) " +
            "ORDER BY DATE(cp.createdAt) DESC")
    List<Object[]> getHotTrends(@Param("since") LocalDateTime since);

    // ========== Spring Data JPA命名规范方法 ==========

    /**
     * 按类型和创建时间之后查询
     */
    List<CommunityPost> findByTypeAndCreatedAtGreaterThanEqual(String type, LocalDateTime createdAt);

    /**
     * 按类型和是否删除查询
     */
    Page<CommunityPost> findByTypeAndIsDeletedFalse(String type, Pageable pageable);

    /**
     * 按类型和是否删除查询（管理员用，包含已删除的）
     */
    Page<CommunityPost> findByTypeAndIsDeleted(String type, Boolean isDeleted, Pageable pageable);

    /**
     * 按类型和用户ID查询
     */
    Page<CommunityPost> findByTypeAndUserIdAndIsDeletedFalse(String type, Long userId, Pageable pageable);

    // ========== 歌曲评论功能 ==========
    /**
     * 根据歌曲ID查询评论（仅父级评论）
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.songId = :songId AND cp.parentId IS NULL AND cp.isDeleted = false ORDER BY cp.isPinned DESC, cp.createdAt DESC")
    Page<CommunityPost> findBySongId(@Param("songId") Long songId, Pageable pageable);

    /**
     * 根据歌曲ID查询所有评论
     */
    Page<CommunityPost> findBySongIdAndIsDeletedFalse(Long songId, Pageable pageable);

    /**
     * 统计歌曲评论数量
     */
    Long countBySongId(Long songId);

    /**
     * 统计歌曲评论数量（未删除）
     */
    Long countBySongIdAndIsDeletedFalse(Long songId);

    /**
     * 软删除歌曲相关评论
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.isDeleted = true WHERE cp.songId = :songId AND cp.type = 'comment'")
    int deleteCommentsBySongId(@Param("songId") Long songId);

    // ========== 帖子评论功能 ==========
    /**
     * 根据帖子ID查询评论（仅父级评论）
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.postId = :postId AND cp.parentId IS NULL AND cp.isDeleted = false ORDER BY cp.isPinned DESC, cp.createdAt DESC")
    Page<CommunityPost> findByPostId(@Param("postId") Long postId, Pageable pageable);

    /**
     * 根据帖子ID查询所有评论
     */
    Page<CommunityPost> findByPostIdAndIsDeletedFalse(Long postId, Pageable pageable);

    /**
     * 统计帖子评论数量
     */
    Long countByPostId(Long postId);

    /**
     * 统计帖子评论数量（未删除）
     */
    Long countByPostIdAndIsDeletedFalse(Long postId);

    /**
     * 软删除帖子相关评论
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.isDeleted = true WHERE cp.postId = :postId")
    int deleteCommentsByPostId(@Param("postId") Long postId);

    /**
     * 批量软删除评论（根据父帖子ID）
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.isDeleted = true WHERE cp.postId IN :postIds")
    int batchDeleteCommentsByPostIds(@Param("postIds") List<Long> postIds);

    // ========== 通用评论查询 ==========
    /**
     * 根据父级评论ID查询回复
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.parentId = :parentId AND cp.isDeleted = false ORDER BY cp.createdAt ASC")
    List<CommunityPost> findRepliesByParentId(@Param("parentId") Long parentId);

    /**
     * 批量查询回复（避免评论列表 N+1 查询）
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.parentId IN :parentIds AND cp.isDeleted = false ORDER BY cp.createdAt ASC")
    List<CommunityPost> findRepliesByParentIdIn(@Param("parentIds") List<Long> parentIds);

    /**
     * 根据父级评论ID分页查询回复
     */
    Page<CommunityPost> findByParentIdAndIsDeletedFalse(Long parentId, Pageable pageable);

    /**
     * 根据歌曲ID和用户ID查询用户评论
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.songId = :songId AND cp.userId = :userId AND cp.parentId IS NULL AND cp.isDeleted = false")
    List<CommunityPost> findBySongIdAndUserId(@Param("songId") Long songId, @Param("userId") Long userId);

    /**
     * 查询用户的所有评论
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.userId = :userId AND cp.parentId IS NULL AND cp.isDeleted = false ORDER BY cp.createdAt DESC")
    Page<CommunityPost> findByUserId(@Param("userId") Long userId, Pageable pageable);

    /**
     * 查询用户对帖子的所有评论
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.userId = :userId AND cp.postId IS NOT NULL AND cp.isDeleted = false ORDER BY cp.createdAt DESC")
    Page<CommunityPost> findPostCommentsByUserId(@Param("userId") Long userId, Pageable pageable);

    /**
     * 查询用户对歌曲的所有评论
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.userId = :userId AND cp.songId IS NOT NULL AND cp.isDeleted = false ORDER BY cp.createdAt DESC")
    Page<CommunityPost> findSongCommentsByUserId(@Param("userId") Long userId, Pageable pageable);

    /**
     * 查询用户被删除的评论
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.userId = :userId AND cp.isDeleted = true ORDER BY cp.updatedAt DESC")
    Page<CommunityPost> findDeletedCommentsByUserId(@Param("userId") Long userId, Pageable pageable);

    /**
     * 更新点赞数
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.likeCount = cp.likeCount + :increment WHERE cp.id = :id")
    int updateLikeCount(@Param("id") Long id, @Param("increment") int increment);

    /**
     * 更新评论数
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.commentCount = cp.commentCount + :increment WHERE cp.id = :id")
    int updateCommentCount(@Param("id") Long id, @Param("increment") int increment);

    /**
     * 减少评论数
     */
    @Modifying
    @Transactional
    @Query("UPDATE CommunityPost cp SET cp.commentCount = cp.commentCount - :decrement WHERE cp.id = :id")
    int decrementCommentCount(@Param("id") Long id, @Param("decrement") int decrement);

    /**
     * 根据歌曲ID和起始日期获取评论趋势
     */
    @Query("SELECT DATE(c.createdAt) as date, COUNT(c) as count FROM CommunityPost c " +
            "WHERE c.songId = :songId AND c.parentId IS NULL AND c.isDeleted = false " +
            "AND c.createdAt >= :startDate " +
            "GROUP BY DATE(c.createdAt) " +
            "ORDER BY DATE(c.createdAt)")
    List<Object[]> findCommentTrendBySongId(@Param("songId") Long songId, @Param("startDate") Date startDate);

    /**
     * 根据帖子ID和起始日期获取评论趋势
     */
    @Query("SELECT DATE(c.createdAt) as date, COUNT(c) as count FROM CommunityPost c " +
            "WHERE c.postId = :postId AND c.parentId IS NULL AND c.isDeleted = false " +
            "AND c.createdAt >= :startDate " +
            "GROUP BY DATE(c.createdAt) " +
            "ORDER BY DATE(c.createdAt)")
    List<Object[]> findCommentTrendByPostId(@Param("postId") Long postId, @Param("startDate") Date startDate);

    // ========== 通用查询：根据目标类型查询 ==========
    @Query("SELECT cp FROM CommunityPost cp WHERE " +
            "(:targetType = 'song' AND cp.songId = :targetId) OR " +
            "(:targetType = 'post' AND cp.postId = :targetId) " +
            "AND cp.parentId IS NULL AND cp.isDeleted = false ORDER BY cp.isPinned DESC, cp.createdAt DESC")
    Page<CommunityPost> findByTargetIdAndType(@Param("targetId") Long targetId,
                                              @Param("targetType") String targetType,
                                              Pageable pageable);

    /**
     * 根据目标类型查询目标是否存在
     */
    @Query("SELECT COUNT(cp) > 0 FROM CommunityPost cp WHERE " +
            "(:targetType = 'post' AND cp.id = :targetId AND cp.type = 'post' AND cp.isDeleted = false) OR " +
            "(:targetType = 'comment' AND cp.id = :targetId AND cp.type = 'comment' AND cp.isDeleted = false)")
    boolean existsByTargetTypeAndId(@Param("targetType") String targetType, @Param("targetId") Long targetId);

    // ========== 调试查询 ==========
    /**
     * 查询所有未删除的帖子（用于调试）
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = false")
    List<CommunityPost> findAllPosts();

    /**
     * 查询所有已删除的帖子（管理员用）
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = true ORDER BY cp.updatedAt DESC")
    Page<CommunityPost> findAllDeletedPosts(Pageable pageable);

    /**
     * 查询非评论类型的帖子
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type != 'comment' AND cp.isDeleted = false ORDER BY cp.createdAt DESC")
    Page<CommunityPost> findNonCommentPosts(Pageable pageable);

    /**
     * 根据评论ID和目标类型查询
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.id = :commentId AND cp.type = 'comment' AND cp.isDeleted = false")
    CommunityPost findCommentById(@Param("commentId") Long commentId);

    /**
     * 按类型统计数量
     */
    @Query("SELECT cp.type, COUNT(cp) FROM CommunityPost cp WHERE cp.isDeleted = false GROUP BY cp.type")
    List<Object[]> countByType();

    /**
     * 按删除状态统计数量
     */
    @Query("SELECT cp.isDeleted, COUNT(cp) FROM CommunityPost cp WHERE cp.type = 'post' GROUP BY cp.isDeleted")
    List<Object[]> countPostsByDeleteStatus();

    /**
     * 获取最近删除的帖子（用于管理）
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = true ORDER BY cp.updatedAt DESC")
    Page<CommunityPost> findRecentlyDeletedPosts(Pageable pageable);

    // ========== 新增：分享功能相关查询方法 ==========

    /**
     * 根据原帖子ID和用户ID统计分享次数
     */
    @Query("SELECT COUNT(cp) FROM CommunityPost cp WHERE cp.postId = :postId AND cp.userId = :userId AND cp.type = 'post'")
    Integer countByPostIdAndUserId(@Param("postId") Long postId, @Param("userId") Long userId);

    /**
     * 获取分享最多的帖子（按分享次数排序）
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = false AND cp.postId IS NULL ORDER BY cp.shareCount DESC")
    Page<CommunityPost> findTopSharedPosts(Pageable pageable);

    /**
     * 获取用户对某帖子的分享记录
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.postId = :postId AND cp.userId = :userId AND cp.type = 'post'")
    Page<CommunityPost> findUserSharesOfPost(@Param("postId") Long postId, @Param("userId") Long userId, Pageable pageable);

    /**
     * 获取帖子的所有分享记录
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.postId = :postId AND cp.type = 'post' ORDER BY cp.createdAt DESC")
    Page<CommunityPost> findAllSharesOfPost(@Param("postId") Long postId, Pageable pageable);

    /**
     * 获取用户的分享历史（用户分享过的帖子）
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.userId = :userId AND cp.postId IS NOT NULL AND cp.type = 'post' ORDER BY cp.createdAt DESC")
    Page<CommunityPost> findUserShareHistory(@Param("userId") Long userId, Pageable pageable);

    /**
     * 根据话题标题查询相关帖子
     * topics字段存储逗号分隔的话题，如 "音乐分享,今日推荐,流行音乐"
     * 支持话题标签格式 #话题 和普通话题文本
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = false " +
            "AND (cp.topics LIKE %:topicTitle% OR cp.topics LIKE %:topicHashtag% OR cp.content LIKE %:topicTitle%) " +
            "ORDER BY cp.isPinned DESC, cp.createdAt DESC")
    Page<CommunityPost> findPostsByTopicTitle(
            @Param("topicTitle") String topicTitle,
            @Param("topicHashtag") String topicHashtag,
            Pageable pageable);

    /**
     * 统计话题相关帖子数量
     */
    @Query("SELECT COUNT(cp) FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = false " +
            "AND (cp.topics LIKE %:topicTitle% OR cp.topics LIKE %:topicHashtag% OR cp.content LIKE %:topicTitle%)")
    Long countPostsByTopicTitle(@Param("topicTitle") String topicTitle, @Param("topicHashtag") String topicHashtag);

    // ========== 新增：分享排行榜相关方法 ==========

    /**
     * 获取今日分享最多的帖子
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = false AND cp.postId IS NULL AND DATE(cp.createdAt) = CURRENT_DATE ORDER BY cp.shareCount DESC")
    Page<CommunityPost> findTodayTopSharedPosts(Pageable pageable);

    /**
     * 获取本周分享最多的帖子
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = false AND cp.postId IS NULL AND YEARWEEK(cp.createdAt, 1) = YEARWEEK(CURRENT_DATE, 1) ORDER BY cp.shareCount DESC")
    Page<CommunityPost> findWeekTopSharedPosts(Pageable pageable);

    /**
     * 获取本月分享最多的帖子
     */
    @Query("SELECT cp FROM CommunityPost cp WHERE cp.type = 'post' AND cp.isDeleted = false AND cp.postId IS NULL AND YEAR(cp.createdAt) = YEAR(CURRENT_DATE) AND MONTH(cp.createdAt) = MONTH(CURRENT_DATE) ORDER BY cp.shareCount DESC")
    Page<CommunityPost> findMonthTopSharedPosts(Pageable pageable);
}