package com.soundscape.controller;
import jakarta.validation.Valid;

import com.soundscape.dto.PostDTO;
import com.soundscape.service.PostService;
import com.soundscape.repository.CommunityPostRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    @Autowired
    private PostService postService;

    @Autowired
    private CommunityPostRepository postRepository;

    // ========== 核心帖子API ==========

    @PostMapping
    public ResponseEntity<?> createPost(
            @RequestBody @Valid PostDTO.CreateRequest request,
            @RequestHeader(value = "userid", required = false) Long userId) {

        if (userId == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("请先登录"));
        }

        if (request.getContent() == null || request.getContent().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(createErrorResponse("帖子内容不能为空"));
        }

        try {
            PostDTO post = postService.createPost(request, userId);
            return ResponseEntity.ok(PostDTO.PostResponse.success(post, "帖子发布成功"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(createErrorResponse("帖子发布失败: " + e.getMessage()));
        }
    }

    // 添加正则限制：只匹配数字ID
    @GetMapping("/{postId:\\d+}")
    public ResponseEntity<?> getPostDetail(
            @PathVariable Long postId,
            @RequestHeader(value = "userid", required = false) Long userId) {

        if (postId == null || postId <= 0) {
            return ResponseEntity.badRequest().body(createErrorResponse("帖子ID不能为空"));
        }

        try {
            PostDTO post = postService.getPostDetail(postId, userId);
            if (post != null) {
                return ResponseEntity.ok(PostDTO.PostResponse.success(post));
            } else {
                return ResponseEntity.badRequest().body(createErrorResponse("帖子不存在"));
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(createErrorResponse("获取帖子详情失败: " + e.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<?> getPosts(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String type,
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            List<PostDTO> posts;
            Long total;

            if (type != null && !type.isEmpty()) {
                posts = postService.getPostsByType(type, page, size, userId);
                total = postRepository.countByTypeAndIsDeletedFalse(type);
            } else {
                posts = postService.getPosts(page, size, userId);
                total = postRepository.countByTypeAndIsDeletedFalse("post");
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取成功");
            response.put("data", posts);
            response.put("page", page);
            response.put("size", size);
            response.put("total", total);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(createErrorResponse("获取帖子列表失败: " + e.getMessage()));
        }
    }

    // ========== 新增：搜索接口 ==========
    @GetMapping("/search")
    public ResponseEntity<?> searchPosts(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestHeader(value = "userid", required = false) Long userId) {
        try {
            Page<PostDTO> result = postService.searchPosts(keyword, page, size, userId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "搜索成功");
            response.put("data", result.getContent());
            response.put("totalElements", result.getTotalElements());
            response.put("totalPages", result.getTotalPages());
            response.put("currentPage", page);
            response.put("size", size);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(createErrorResponse("搜索失败: " + e.getMessage()));
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getUserPosts(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestHeader(value = "userid", required = false) Long currentUserId) {

        if (userId == null || userId <= 0) {
            return ResponseEntity.badRequest().body(createErrorResponse("用户ID不能为空"));
        }

        try {
            List<PostDTO> userPosts = postService.getUserPosts(userId, page, size);
            Long total = postRepository.countByTypeAndUserIdAndIsDeletedFalse("post", userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取成功");
            response.put("data", userPosts);
            response.put("page", page);
            response.put("size", size);
            response.put("total", total);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(createErrorResponse("获取用户帖子失败: " + e.getMessage()));
        }
    }

    @GetMapping("/user/{userId}/count")
    public ResponseEntity<?> getUserPostCount(
            @PathVariable Long userId,
            @RequestHeader(value = "userid", required = false) Long currentUserId) {

        try {
            Long postCount = postRepository.countByTypeAndUserIdAndIsDeletedFalse("post", userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取成功");
            response.put("data", postCount);
            response.put("userId", userId);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(createErrorResponse("获取用户帖子数量失败: " + e.getMessage()));
        }
    }

    @GetMapping("/count")
    public ResponseEntity<?> getTotalPostCount(
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            Long totalCount = postRepository.countByTypeAndIsDeletedFalse("post");

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取成功");
            response.put("data", totalCount);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(createErrorResponse("获取帖子总数失败: " + e.getMessage()));
        }
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<?> likePost(
            @PathVariable Long postId,
            @RequestHeader(value = "userid", required = false) Long userId) {

        if (userId == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("请先登录"));
        }

        try {
            boolean success = postService.likePost(postId, userId);
            if (success) {
                return ResponseEntity.ok(createSuccessResponse("点赞成功"));
            } else {
                return ResponseEntity.badRequest().body(createErrorResponse("已点赞过该帖子"));
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(createErrorResponse("点赞失败: " + e.getMessage()));
        }
    }

    @PostMapping("/{postId}/unlike")
    public ResponseEntity<?> unlikePost(
            @PathVariable Long postId,
            @RequestHeader(value = "userid", required = false) Long userId) {

        if (userId == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("请先登录"));
        }

        try {
            boolean success = postService.unlikePost(postId, userId);
            if (success) {
                return ResponseEntity.ok(createSuccessResponse("取消点赞成功"));
            } else {
                return ResponseEntity.badRequest().body(createErrorResponse("未点赞过该帖子"));
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(createErrorResponse("取消点赞失败: " + e.getMessage()));
        }
    }

    @DeleteMapping("/{postId}")
    public ResponseEntity<?> deletePost(
            @PathVariable Long postId,
            @RequestHeader(value = "userid", required = false) Long userId) {

        if (userId == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("请先登录"));
        }

        try {
            boolean success = postService.deletePost(postId, userId);
            if (success) {
                return ResponseEntity.ok(createSuccessResponse("删除成功"));
            } else {
                return ResponseEntity.badRequest().body(createErrorResponse("删除失败，帖子不存在或无权删除"));
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(createErrorResponse("删除失败: " + e.getMessage()));
        }
    }

    @GetMapping("/hot")
    public ResponseEntity<?> getHotPosts(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            List<PostDTO> hotPosts = postService.getHotPosts(page, size, userId);
            Long total = postRepository.countHotPosts();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取热门帖子成功");
            response.put("data", hotPosts);
            response.put("page", page);
            response.put("size", size);
            response.put("total", total);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(createErrorResponse("获取热门帖子失败: " + e.getMessage()));
        }
    }

    @GetMapping("/{postId}/share-stats")
    public ResponseEntity<?> getPostShareStats(
            @PathVariable Long postId,
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            Map<String, Object> stats = new HashMap<>();
            stats.put("postId", postId);
            stats.put("resourceType", "post");
            stats.put("suggestion", "请调用统一分享接口: GET /api/share/resource-stats?resourceType=post&resourceId=" + postId);

            Map<String, Object> response = createSuccessResponse("获取成功");
            response.put("data", stats);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(createErrorResponse("获取分享统计失败"));
        }
    }

    // ========== 辅助方法 ==========

    private Map<String, Object> createSuccessResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        return response;
    }

    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }
}