// HotScoreService.java - 支持多种内容类型的管理（已添加 audio 类型支持）
package com.soundscape.service;

import com.soundscape.config.HotScoreProperties;
import com.soundscape.dto.PostDTO;
import com.soundscape.entry.CommunityPost;
import com.soundscape.entry.User;
import com.soundscape.repository.CommunityPostRepository;
import com.soundscape.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class HotScoreService {

    private static final Logger logger = LoggerFactory.getLogger(HotScoreService.class);

    /**
     * 定义允许管理的内容类型列表
     * 包括：普通帖子、文本帖子、图片帖子、音乐帖子、商品帖子、歌曲动态(audio)等
     * 根据实际业务可扩展
     */
    private static final List<String> ALLOWED_CONTENT_TYPES = Arrays.asList(
            "post",      // 普通帖子
            "text",      // 文本帖子
            "image",     // 图片帖子
            "music",     // 音乐帖子
            "product",   // 商品帖子
            "audio"      // 歌曲动态（社区发布歌曲时使用的类型）
            // 如有其他类型，继续添加
    );

    @Autowired
    private CommunityPostRepository postRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    @Lazy
    private PostService postService;

    @Autowired
    private HotScoreProperties hotScoreProperties;

    /**
     * 获取热门帖子列表（按热度值排序）- 社区页面使用
     * 此方法通常只返回 type='post' 的记录，但可根据社区需求调整
     */
    public Page<PostDTO> getHotPosts(Integer page, Integer size, Long userId) {
        logger.info("获取热门帖子列表，页码: {}, 每页大小: {}", page, size);

        // 创建排序规则：推荐优先 > 热度值降序 > 创建时间降序
        Sort sort = Sort.by(
                Sort.Order.desc("isRecommended"),
                Sort.Order.desc("hotScore"),
                Sort.Order.desc("createdAt")
        );

        Pageable pageable = PageRequest.of(page, size, sort);
        // 假设 postRepository.findHotPosts() 已实现只返回社区需要的帖子类型（例如 type='post'）
        Page<CommunityPost> postPage = postRepository.findHotPosts(pageable);

        return postPage.map(post -> postService.convertToDTO(post, userId));
    }

    /**
     * 手动设置帖子热度值（管理员操作）- 支持多种内容类型
     */
    @Transactional
    public boolean setPostHotScore(Long postId, Integer hotScore, String reason, Long adminId) {
        logger.info("设置内容热度值，ID: {}, 热度值: {}, 操作者ID: {}", postId, hotScore, adminId);

        // 查找帖子
        CommunityPost post = postRepository.findPostById(postId);
        if (post == null) {
            logger.warn("内容不存在，ID: {}", postId);
            return false;
        }
        // 检查类型是否允许管理
        if (!ALLOWED_CONTENT_TYPES.contains(post.getType())) {
            logger.warn("内容类型不可管理，ID: {}, type: {}", postId, post.getType());
            return false;
        }

        // 设置热度值
        int updated = postRepository.updateHotScore(postId, hotScore, LocalDateTime.now());

        // 如果热度值超过阈值，自动标记为推荐（仅当内容允许推荐时）
        if (hotScore >= 500 && !Boolean.TRUE.equals(post.getIsRecommended())) {
            postRepository.updateRecommendStatus(postId, true,
                    reason != null ? reason : "热度值超过500自动推荐",
                    hotScore, LocalDateTime.now());
        }

        logger.info("内容热度值设置成功，ID: {}, 新热度值: {}, 更新行数: {}", postId, hotScore, updated);
        return updated > 0;
    }

    /**
     * 批量设置内容热度 - 支持多种内容类型
     */
    @Transactional
    public List<BatchResult> batchSetHotScores(List<HotScoreUpdate> updates, Long adminId) {
        List<BatchResult> results = new ArrayList<>();

        for (HotScoreUpdate update : updates) {
            try {
                CommunityPost post = postRepository.findPostById(update.getPostId());
                if (post == null) {
                    results.add(new BatchResult(
                            update.getPostId(),
                            false,
                            "内容不存在"
                    ));
                    continue;
                }
                if (!ALLOWED_CONTENT_TYPES.contains(post.getType())) {
                    results.add(new BatchResult(
                            update.getPostId(),
                            false,
                            "内容类型不可管理，类型: " + post.getType()
                    ));
                    continue;
                }

                // 更新热度值
                int updated = postRepository.updateHotScore(
                        update.getPostId(),
                        update.getHotScore(),
                        LocalDateTime.now()
                );

                // 自动标记推荐
                if (update.getHotScore() >= 500 && !Boolean.TRUE.equals(post.getIsRecommended())) {
                    postRepository.updateRecommendStatus(
                            update.getPostId(),
                            true,
                            update.getReason() != null ? update.getReason() : "热度值超过500自动推荐",
                            update.getHotScore(),
                            LocalDateTime.now()
                    );
                }

                results.add(new BatchResult(
                        update.getPostId(),
                        updated > 0,
                        updated > 0 ? "设置成功" : "设置失败"
                ));
            } catch (Exception e) {
                logger.error("批量设置热度失败，ID: {}", update.getPostId(), e);
                results.add(new BatchResult(
                        update.getPostId(),
                        false,
                        "设置失败: " + e.getMessage()
                ));
            }
        }

        return results;
    }

    /**
     * 推荐/取消推荐内容 - 支持多种内容类型
     */
    @Transactional
    public boolean toggleRecommendPost(Long postId, Boolean recommended, String reason, Long adminId) {
        logger.info("{}内容，ID: {}, 操作者ID: {}",
                recommended ? "推荐" : "取消推荐", postId, adminId);

        CommunityPost post = postRepository.findPostById(postId);
        if (post == null) {
            logger.warn("内容不存在，ID: {}", postId);
            return false;
        }
        if (!ALLOWED_CONTENT_TYPES.contains(post.getType())) {
            logger.warn("内容类型不可管理，ID: {}, type: {}", postId, post.getType());
            return false;
        }

        // 计算新的热度值（推荐增加100热度，取消推荐恢复原值）
        int newHotScore = post.getHotScore() != null ? post.getHotScore() : 0;
        if (Boolean.TRUE.equals(recommended)) {
            newHotScore += 100;
        } else {
            if (Boolean.TRUE.equals(post.getIsRecommended())) {
                newHotScore = Math.max(0, newHotScore - 100);
            }
        }

        int updated = postRepository.updateRecommendStatus(
                postId, recommended, reason, newHotScore, LocalDateTime.now());

        logger.info("推荐状态更新成功，ID: {}, 推荐状态: {}, 更新行数: {}",
                postId, recommended, updated);

        return updated > 0;
    }

    /**
     * 自动计算和更新内容热度（定时任务）- 只处理允许管理的内容类型
     */
    @Scheduled(cron = "0 0 */2 * * ?")
    @Transactional
    public void autoCalculateHotScores() {
        logger.info("开始自动计算热度值");

        // 获取最近7天的允许管理的内容
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
        List<CommunityPost> recentPosts = postRepository.findByTypeInAndCreatedAtGreaterThanEqual(
                ALLOWED_CONTENT_TYPES, sevenDaysAgo);

        int updatedCount = 0;

        for (CommunityPost post : recentPosts) {
            try {
                int autoScore = calculateAutoHotScore(post);

                boolean shouldUpdate = false;

                if (post.getHotUpdatedAt() == null) {
                    shouldUpdate = true;
                } else {
                    long hoursSinceLastUpdate = Duration.between(post.getHotUpdatedAt(), LocalDateTime.now()).toHours();
                    if (hoursSinceLastUpdate > 24 || autoScore > post.getHotScore()) {
                        shouldUpdate = true;
                    }
                }

                if (shouldUpdate) {
                    postRepository.updateHotScore(post.getId(), autoScore, LocalDateTime.now());
                    updatedCount++;

                    if (autoScore >= hotScoreProperties.getRecommendThreshold()
                            && !Boolean.TRUE.equals(post.getIsRecommended())) {
                        postRepository.updateRecommendStatus(post.getId(), true,
                                "系统自动推荐：热度值超过" + hotScoreProperties.getRecommendThreshold(),
                                autoScore, LocalDateTime.now());
                    }
                }
            } catch (Exception e) {
                logger.error("计算热度失败，ID: {}", post.getId(), e);
            }
        }

        logger.info("自动计算热度值完成，处理内容数: {}, 更新数: {}", recentPosts.size(), updatedCount);
    }

    /**
     * 计算内容的自动热度值。
     *
     * 算法：加权互动量 × 时间衰减（权重/衰减参数均可配置，见 HotScoreProperties）
     * 加权互动 = 点赞*W1 + 评论*W2 + 分享*W3 + 浏览*W4 + 推荐加成
     * 时间衰减 = max(decayFloor, 1 - 发布小时数 / decayHours)
     */
    private int calculateAutoHotScore(CommunityPost post) {
        long hoursSinceCreated = Duration.between(post.getCreatedAt(), LocalDateTime.now()).toHours();
        double timeDecay = Math.max(hotScoreProperties.getDecayFloor(),
                1.0 - (hoursSinceCreated / hotScoreProperties.getDecayHours()));

        double baseScore =
                (post.getLikeCount() != null ? post.getLikeCount() : 0) * hotScoreProperties.getLikeWeight() +
                        (post.getCommentCount() != null ? post.getCommentCount() : 0) * hotScoreProperties.getCommentWeight() +
                        (post.getShareCount() != null ? post.getShareCount() : 0) * hotScoreProperties.getShareWeight() +
                        (post.getViewCount() != null ? post.getViewCount() : 0) * hotScoreProperties.getViewWeight();

        double recommendBonus = Boolean.TRUE.equals(post.getIsRecommended())
                ? hotScoreProperties.getRecommendBonus() : 0;

        double finalScore = (baseScore + recommendBonus) * timeDecay;

        logger.debug("内容ID {} 热度计算: 基础分={}, 推荐加成={}, 时间衰减={}, 最终分={}",
                post.getId(), baseScore, recommendBonus, timeDecay, (int) finalScore);

        return Math.max(0, (int) finalScore);
    }

    /**
     * 增加内容浏览量
     */
    @Transactional
    public void incrementViewCount(Long postId) {
        try {
            int updated = postRepository.incrementViewCount(postId);
            if (updated > 0) {
                logger.debug("浏览量增加成功，ID: {}", postId);
            }
        } catch (Exception e) {
            logger.error("增加浏览量失败，ID: {}", postId, e);
        }
    }

    /**
     * 获取热度统计信息 - 仅统计允许管理的内容类型
     * 注意：为避免修改大量仓库方法，这里采用全量查询后手动过滤的方式。
     * 如果数据量很大，建议优化为仓库层直接统计（如使用 @Query 限定类型）。
     */
    public Map<String, Object> getHotStats() {
        Map<String, Object> stats = new HashMap<>();

        try {
            // 获取所有记录（可能包含评论等不需要统计的类型）
            List<CommunityPost> allPosts = postRepository.findAll();
            // 过滤出允许管理的内容类型
            List<CommunityPost> managedPosts = allPosts.stream()
                    .filter(p -> ALLOWED_CONTENT_TYPES.contains(p.getType()))
                    .toList();

            long totalPosts = managedPosts.size();
            stats.put("totalPosts", totalPosts);
            logger.info("统计到可管理内容总数: {}", totalPosts);

            // 统计推荐数量
            long recommendedCount = managedPosts.stream()
                    .filter(p -> Boolean.TRUE.equals(p.getIsRecommended()))
                    .count();
            stats.put("recommendedCount", recommendedCount);
            logger.info("推荐内容数量: {}", recommendedCount);

            // 统计高热度（>500）数量
            long highHotCount = managedPosts.stream()
                    .filter(p -> p.getHotScore() != null && p.getHotScore() > 500)
                    .count();
            stats.put("highHotCount", highHotCount);
            logger.info("高热度内容数量(>500): {}", highHotCount);

            // 计算平均热度
            double avgHotScore = managedPosts.stream()
                    .filter(p -> p.getHotScore() != null)
                    .mapToInt(CommunityPost::getHotScore)
                    .average()
                    .orElse(0.0);
            stats.put("avgHotScore", Math.round(avgHotScore * 100.0) / 100.0);
            logger.info("平均热度: {}", stats.get("avgHotScore"));

            // 获取最近7天热度趋势（需要仓库方法支持类型过滤，此处保持原样，但需确保仓库方法已修改）
            // 建议：修改 postRepository.getHotTrends() 方法，增加类型条件。
            // 如果未修改，此处可能包含非管理内容的数据，需要根据实际业务决定。
            // 为简化，这里假设仓库方法已正确处理类型。
            LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
            List<Object[]> hotTrends = postRepository.getHotTrends(sevenDaysAgo);
            List<Map<String, Object>> trendData = new ArrayList<>();
            for (Object[] trend : hotTrends) {
                Map<String, Object> dayData = new HashMap<>();
                dayData.put("date", trend[0]);
                dayData.put("avgHotScore", trend[1]);
                dayData.put("postCount", trend[2]);
                trendData.add(dayData);
            }
            stats.put("hotTrends", trendData);

            // 可选的调试信息
            List<Map<String, Object>> debugPosts = new ArrayList<>();
            for (CommunityPost post : managedPosts) {
                Map<String, Object> postInfo = new HashMap<>();
                postInfo.put("id", post.getId());
                postInfo.put("type", post.getType());
                postInfo.put("content", post.getContent() != null ?
                        (post.getContent().length() > 50 ?
                                post.getContent().substring(0, 50) + "..." :
                                post.getContent()) : "");
                postInfo.put("hotScore", post.getHotScore());
                debugPosts.add(postInfo);
            }
            stats.put("debug_posts", debugPosts);

        } catch (Exception e) {
            logger.error("获取热度统计信息失败", e);
            stats.put("totalPosts", 0);
            stats.put("recommendedCount", 0);
            stats.put("highHotCount", 0);
            stats.put("avgHotScore", 0.0);
            stats.put("hotTrends", new ArrayList<>());
            stats.put("error", e.getMessage());
        }

        return stats;
    }

    /**
     * 获取所有可管理的内容（管理员视图）- 支持多种类型
     * 需要仓库提供根据类型列表查询的方法。
     */
    public Page<PostDTO> getAllPostsForAdmin(String keyword, String sortBy, Pageable pageable) {
        logger.info("获取所有可管理内容（管理员视图）- 关键词: '{}', 排序: '{}', 页码: {}, 大小: {}",
                keyword, sortBy, pageable.getPageNumber(), pageable.getPageSize());

        Page<CommunityPost> postPage;

        if (keyword != null && !keyword.trim().isEmpty()) {
            // 需要在仓库中定义支持类型列表的搜索方法，例如：
            // Page<CommunityPost> searchPostsByTypes(String keyword, List<String> types, Pageable pageable);
            // 此处假设已存在该方法
            postPage = postRepository.searchPostsByTypes("%" + keyword.trim() + "%", ALLOWED_CONTENT_TYPES, pageable);
        } else {
            // 需要在仓库中定义根据类型列表分页的方法，例如：
            // Page<CommunityPost> findPostsByTypes(List<String> types, Pageable pageable);
            postPage = postRepository.findPostsByTypes(ALLOWED_CONTENT_TYPES, pageable);
        }

        logger.info("查询结果: 总记录数={}, 当前页记录数={}",
                postPage.getTotalElements(), postPage.getContent().size());

        return postPage.map(post -> postService.convertToDTO(post, null));
    }

    // DTO类保持不变
    public static class HotScoreUpdate {
        private Long postId;
        private Integer hotScore;
        private String reason;

        public Long getPostId() { return postId; }
        public void setPostId(Long postId) { this.postId = postId; }
        public Integer getHotScore() { return hotScore; }
        public void setHotScore(Integer hotScore) { this.hotScore = hotScore; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class BatchResult {
        private Long postId;
        private boolean success;
        private String message;

        public BatchResult(Long postId, boolean success, String message) {
            this.postId = postId;
            this.success = success;
            this.message = message;
        }

        public Long getPostId() { return postId; }
        public void setPostId(Long postId) { this.postId = postId; }
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}