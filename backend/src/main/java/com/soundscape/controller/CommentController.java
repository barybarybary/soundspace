package com.soundscape.controller;
import jakarta.validation.Valid;

import com.soundscape.dto.CommentDTO;
import com.soundscape.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    @Autowired
    private CommentService commentService;

    /**
     * 创建评论
     */
    @PostMapping
    public ResponseEntity<?> createComment(
            @RequestBody @Valid CommentDTO.CreateRequest request,
            @RequestHeader(value = "userid", required = false) Long userId) {

        System.out.println("收到评论创建请求，用户ID: " + userId);
        System.out.println("请求数据: " + request);

        try {
            if (userId == null || userId <= 0) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 401);
                errorResponse.put("message", "用户未登录");
                errorResponse.put("data", null);
                return ResponseEntity.status(401).body(errorResponse);
            }

            CommentDTO comment = commentService.createComment(request, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "评论成功");
            response.put("data", comment);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            errorResponse.put("data", null);
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            System.err.println("创建评论失败: " + e.getMessage());
            e.printStackTrace();

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "系统错误: " + e.getMessage());
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 获取歌曲评论列表
     */
    @GetMapping("/song/{songId}")
    public ResponseEntity<?> getSongComments(
            @PathVariable Long songId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            CommentDTO.CommentListResponse response = commentService.getSongComments(songId, userId, page, size);

            Map<String, Object> apiResponse = new HashMap<>();
            apiResponse.put("success", true);
            apiResponse.put("code", 200);
            apiResponse.put("message", "获取评论成功");
            apiResponse.put("data", response.getData());
            apiResponse.put("total", response.getTotal());
            apiResponse.put("page", response.getPage());
            apiResponse.put("size", response.getSize());

            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            System.err.println("获取歌曲评论失败: " + e.getMessage());

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "获取评论失败: " + e.getMessage());
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 获取帖子评论列表
     */
    @GetMapping("/post/{postId}")
    public ResponseEntity<?> getPostComments(
            @PathVariable Long postId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestHeader(value = "userid", required = false) Long userId) {

        System.out.println("获取帖子" + postId + "的评论，用户ID: " + userId);

        try {
            CommentDTO.CommentListResponse response = commentService.getPostComments(postId, userId, page, size);

            Map<String, Object> apiResponse = new HashMap<>();
            apiResponse.put("success", true);
            apiResponse.put("code", 200);
            apiResponse.put("message", "获取评论成功");
            apiResponse.put("data", response.getData());
            apiResponse.put("total", response.getTotal());
            apiResponse.put("page", response.getPage());
            apiResponse.put("size", response.getSize());

            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            System.err.println("获取帖子评论失败: " + e.getMessage());
            e.printStackTrace();

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "获取评论失败: " + e.getMessage());
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 通用评论查询
     */
    @GetMapping("/target/{targetId}")
    public ResponseEntity<?> getCommentsByTarget(
            @PathVariable Long targetId,
            @RequestParam String targetType,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            CommentDTO.CommentListResponse response;
            if ("song".equals(targetType)) {
                response = commentService.getSongComments(targetId, userId, page, size);
            } else if ("post".equals(targetType)) {
                response = commentService.getPostComments(targetId, userId, page, size);
            } else {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 400);
                errorResponse.put("message", "不支持的目标类型: " + targetType);
                errorResponse.put("data", null);
                return ResponseEntity.badRequest().body(errorResponse);
            }

            Map<String, Object> apiResponse = new HashMap<>();
            apiResponse.put("success", true);
            apiResponse.put("code", 200);
            apiResponse.put("message", "获取评论成功");
            apiResponse.put("data", response.getData());
            apiResponse.put("total", response.getTotal());
            apiResponse.put("page", response.getPage());
            apiResponse.put("size", response.getSize());

            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            System.err.println("获取评论失败: " + e.getMessage());

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "获取评论失败");
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 获取评论统计
     */
    @GetMapping("/count")
    public ResponseEntity<?> getCommentCount(
            @RequestParam Long targetId,
            @RequestParam String targetType) {

        try {
            Long count;
            if ("song".equals(targetType)) {
                count = commentService.countSongComments(targetId);
            } else if ("post".equals(targetType)) {
                count = Long.valueOf(commentService.countPostComments(targetId));
            } else {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 400);
                errorResponse.put("message", "不支持的目标类型: " + targetType);
                errorResponse.put("data", null);
                return ResponseEntity.badRequest().body(errorResponse);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "获取统计成功");
            response.put("data", count);
            response.put("targetId", targetId);
            response.put("targetType", targetType);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("获取评论统计失败: " + e.getMessage());

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "获取评论统计失败");
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 点赞评论
     */
    @PostMapping("/{commentId}/like")
    public ResponseEntity<?> likeComment(
            @PathVariable Long commentId,
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            if (userId == null || userId <= 0) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 401);
                errorResponse.put("message", "用户未登录");
                errorResponse.put("data", null);
                return ResponseEntity.status(401).body(errorResponse);
            }

            boolean success = commentService.likeComment(commentId, userId);
            if (success) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("code", 200);
                response.put("message", "点赞成功");
                response.put("data", null);
                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 400);
                errorResponse.put("message", "已点赞过该评论");
                errorResponse.put("data", null);
                return ResponseEntity.badRequest().body(errorResponse);
            }
        } catch (IllegalArgumentException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            errorResponse.put("data", null);
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            System.err.println("点赞失败: " + e.getMessage());

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "点赞失败");
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 取消点赞
     */
    @PostMapping("/{commentId}/unlike")
    public ResponseEntity<?> unlikeComment(
            @PathVariable Long commentId,
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            if (userId == null || userId <= 0) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 401);
                errorResponse.put("message", "用户未登录");
                errorResponse.put("data", null);
                return ResponseEntity.status(401).body(errorResponse);
            }

            boolean success = commentService.unlikeComment(commentId, userId);
            if (success) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("code", 200);
                response.put("message", "取消点赞成功");
                response.put("data", null);
                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 400);
                errorResponse.put("message", "未点赞过该评论");
                errorResponse.put("data", null);
                return ResponseEntity.badRequest().body(errorResponse);
            }
        } catch (IllegalArgumentException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 400);
            errorResponse.put("message", e.getMessage());
            errorResponse.put("data", null);
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            System.err.println("取消点赞失败: " + e.getMessage());

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "取消点赞失败");
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/{commentId}")
    public ResponseEntity<?> deleteComment(
            @PathVariable Long commentId,
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            if (userId == null || userId <= 0) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 401);
                errorResponse.put("message", "用户未登录");
                errorResponse.put("data", null);
                return ResponseEntity.status(401).body(errorResponse);
            }

            boolean success = commentService.deleteComment(commentId, userId);
            if (success) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("code", 200);
                response.put("message", "删除成功");
                response.put("data", null);
                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 400);
                errorResponse.put("message", "删除失败，评论不存在或无权删除");
                errorResponse.put("data", null);
                return ResponseEntity.badRequest().body(errorResponse);
            }
        } catch (Exception e) {
            System.err.println("删除评论失败: " + e.getMessage());

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "删除失败");
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 获取评论详情
     */
    @GetMapping("/{commentId}")
    public ResponseEntity<?> getCommentDetail(
            @PathVariable Long commentId,
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            CommentDTO comment = commentService.getCommentDetail(commentId, userId);
            if (comment != null) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("code", 200);
                response.put("message", "获取成功");
                response.put("data", comment);
                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 404);
                errorResponse.put("message", "评论不存在");
                errorResponse.put("data", null);
                return ResponseEntity.status(404).body(errorResponse);
            }
        } catch (Exception e) {
            System.err.println("获取评论详情失败: " + e.getMessage());

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "获取评论详情失败");
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 批量获取评论详情
     */
    @PostMapping("/batch")
    public ResponseEntity<?> getCommentsBatch(
            @RequestBody @Valid List<Long> commentIds,
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            if (commentIds == null || commentIds.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 400);
                errorResponse.put("message", "评论ID列表不能为空");
                errorResponse.put("data", null);
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // 限制每次请求的最大评论数量，防止恶意请求
            if (commentIds.size() > 100) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 400);
                errorResponse.put("message", "每次最多请求100条评论");
                errorResponse.put("data", null);
                return ResponseEntity.badRequest().body(errorResponse);
            }

            List<CommentDTO> comments = commentService.getCommentDetails(commentIds, userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "获取成功");
            response.put("data", comments);
            response.put("count", comments.size());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("批量获取评论失败: " + e.getMessage());
            e.printStackTrace();

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "批量获取评论失败: " + e.getMessage());
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 获取用户的所有评论
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getUserComments(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String targetType,
            @RequestHeader(value = "userid", required = false) Long currentUserId) {

        try {
            Map<String, Object> response = new HashMap<>();

            // 如果指定了目标类型，返回对应类型的评论
            if (targetType != null && !targetType.isEmpty()) {
                if ("song".equals(targetType)) {
                    // 获取用户的歌曲评论
                    // 这里需要实现相应的方法
                    response.put("message", "获取用户的歌曲评论");
                } else if ("post".equals(targetType)) {
                    // 获取用户的帖子评论
                    // 这里需要实现相应的方法
                    response.put("message", "获取用户的帖子评论");
                } else {
                    response.put("success", false);
                    response.put("code", 400);
                    response.put("message", "不支持的目标类型: " + targetType);
                    response.put("data", null);
                    return ResponseEntity.badRequest().body(response);
                }
            } else {
                // 获取用户的所有评论
                response.put("message", "获取用户的所有评论");
            }

            response.put("success", true);
            response.put("code", 200);
            response.put("userId", userId);
            response.put("targetType", targetType);
            response.put("page", page);
            response.put("size", size);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("获取用户评论失败: " + e.getMessage());

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "获取用户评论失败");
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 检查评论是否存在
     */
    @GetMapping("/{commentId}/exists")
    public ResponseEntity<?> checkCommentExists(@PathVariable Long commentId) {
        try {
            CommentDTO comment = commentService.getCommentDetail(commentId, null);
            Map<String, Object> response = new HashMap<>();

            if (comment != null) {
                response.put("success", true);
                response.put("code", 200);
                response.put("message", "评论存在");
                response.put("exists", true);
                response.put("commentId", commentId);
            } else {
                response.put("success", true);
                response.put("code", 200);
                response.put("message", "评论不存在");
                response.put("exists", false);
                response.put("commentId", commentId);
            }

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("检查评论存在失败: " + e.getMessage());

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "检查评论存在失败");
            errorResponse.put("data", null);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
}