// AdminPostController.java - 管理员帖子管理接口（已移除权限验证）
package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.ApiResponse;
import com.itheima.soundscape1.dto.PostDTO;
import com.itheima.soundscape1.service.HotScoreService;
import com.itheima.soundscape1.service.PostService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/posts")
public class AdminPostController {

    private static final Logger logger = LoggerFactory.getLogger(AdminPostController.class);

    @Autowired
    private HotScoreService hotScoreService;

    @Autowired
    private PostService postService;

    /**
     * 设置帖子热度值
     */
    @PostMapping("/{postId}/hot-score")
    public ResponseEntity<ApiResponse<?>> setHotScore(
            @PathVariable Long postId,
            @RequestBody SetHotScoreRequest request,
            @RequestHeader("userid") Long userId) {

        logger.info("设置热度值请求 - 帖子ID: {}, 操作者ID: {}", postId, userId);

        try {
            boolean success = hotScoreService.setPostHotScore(
                    postId, request.getHotScore(), request.getReason(), userId);

            if (success) {
                return ResponseEntity.ok(ApiResponse.success("热度值设置成功"));
            } else {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("设置失败，请检查帖子是否存在"));
            }
        } catch (Exception e) {
            logger.error("设置热度值失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("设置失败: " + e.getMessage()));
        }
    }

    /**
     * 批量设置热度值
     */
    @PostMapping("/batch/hot-score")
    public ResponseEntity<ApiResponse<?>> batchSetHotScore(
            @RequestBody BatchSetHotScoreRequest request,
            @RequestHeader("userid") Long userId) {

        logger.info("批量设置热度值请求 - 操作者ID: {}", userId);

        try {
            List<HotScoreService.BatchResult> results =
                    hotScoreService.batchSetHotScores(request.getUpdates(), userId);

            return ResponseEntity.ok(ApiResponse.success("批量设置完成", results));
        } catch (Exception e) {
            logger.error("批量设置热度值失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("批量设置失败: " + e.getMessage()));
        }
    }

    /**
     * 推荐/取消推荐帖子
     */
    @PostMapping("/{postId}/recommend")
    public ResponseEntity<ApiResponse<?>> recommendPost(
            @PathVariable Long postId,
            @RequestBody RecommendRequest request,
            @RequestHeader("userid") Long userId) {

        logger.info("推荐/取消推荐帖子请求 - 帖子ID: {}, 操作者ID: {}, 操作: {}",
                postId, userId, request.getRecommended() ? "推荐" : "取消推荐");

        try {
            boolean success = hotScoreService.toggleRecommendPost(
                    postId, request.getRecommended(), request.getReason(), userId);

            if (success) {
                String message = request.getRecommended() ? "已推荐该帖子" : "已取消推荐该帖子";
                return ResponseEntity.ok(ApiResponse.success(message));
            } else {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("操作失败，请检查帖子是否存在"));
            }
        } catch (Exception e) {
            logger.error("推荐/取消推荐帖子失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("操作失败: " + e.getMessage()));
        }
    }

    /**
     * 获取所有帖子（管理员视图）
     */
    @GetMapping("/all")
    public ResponseEntity<ApiResponse<?>> getAllPosts(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "50") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sortBy,
            @RequestHeader("userid") Long userId) {

        logger.info("获取所有帖子请求 - 操作者ID: {}, 页码: {}, 大小: {}", userId, page, size);

        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<PostDTO> postPage = hotScoreService.getAllPostsForAdmin(keyword, sortBy, pageable);

            return ResponseEntity.ok(ApiResponse.success("获取成功", postPage));
        } catch (Exception e) {
            logger.error("获取所有帖子失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("获取失败: " + e.getMessage()));
        }
    }

    /**
     * 获取热度统计信息
     */
    @GetMapping("/hot-stats")
    public ResponseEntity<ApiResponse<?>> getHotStats(@RequestHeader("userid") Long userId) {

        logger.info("获取热度统计请求 - 操作者ID: {}", userId);

        try {
            Map<String, Object> stats = hotScoreService.getHotStats();
            return ResponseEntity.ok(ApiResponse.success("统计获取成功", stats));
        } catch (Exception e) {
            logger.error("获取热度统计失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("获取统计失败: " + e.getMessage()));
        }
    }

    /**
     * 获取热门帖子列表（按热度排序）
     */
    @GetMapping("/hot")
    public ResponseEntity<ApiResponse<?>> getHotPosts(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestHeader("userid") Long userId) {

        logger.info("获取热门帖子请求 - 操作者ID: {}, 页码: {}, 大小: {}", userId, page, size);

        try {
            Page<PostDTO> postPage = hotScoreService.getHotPosts(page, size, userId);
            return ResponseEntity.ok(ApiResponse.success("获取成功", postPage));
        } catch (Exception e) {
            logger.error("获取热门帖子失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("获取失败: " + e.getMessage()));
        }
    }

    /**
     * 增加帖子浏览量（测试用）
     */
    @PostMapping("/{postId}/view")
    public ResponseEntity<ApiResponse<?>> incrementView(
            @PathVariable Long postId,
            @RequestHeader("userid") Long userId) {

        logger.info("增加浏览量请求 - 帖子ID: {}, 操作者ID: {}", postId, userId);

        try {
            hotScoreService.incrementViewCount(postId);
            return ResponseEntity.ok(ApiResponse.success("浏览量增加成功"));
        } catch (Exception e) {
            logger.error("增加浏览量失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("操作失败: " + e.getMessage()));
        }
    }

    // DTO类
    public static class SetHotScoreRequest {
        private Integer hotScore;
        private String reason;

        // getter和setter
        public Integer getHotScore() { return hotScore; }
        public void setHotScore(Integer hotScore) { this.hotScore = hotScore; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class BatchSetHotScoreRequest {
        private List<HotScoreService.HotScoreUpdate> updates;

        // getter和setter
        public List<HotScoreService.HotScoreUpdate> getUpdates() { return updates; }
        public void setUpdates(List<HotScoreService.HotScoreUpdate> updates) { this.updates = updates; }
    }

    public static class RecommendRequest {
        private Boolean recommended;
        private String reason;

        // getter和setter
        public Boolean getRecommended() { return recommended; }
        public void setRecommended(Boolean recommended) { this.recommended = recommended; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}