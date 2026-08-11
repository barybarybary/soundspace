package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.*;
import com.itheima.soundscape1.service.ChatShareService;
import com.itheima.soundscape1.service.ResourceInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/share")
public class ChatShareController {

    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(ChatShareController.class);

    @Autowired
    private ChatShareService chatShareService;

    @Autowired
    private ResourceInfoService resourceInfoService;

    @PostMapping
    public ResponseEntity<?> unifiedShare(
            @RequestBody UnifiedShareRequest request,
            @RequestHeader(value = "userid", required = false) Long userId) {

        logger.info("收到统一分享请求，用户ID: {}, 资源类型: {}, 资源ID: {}",
                userId, request.getEffectiveResourceType(), request.getEffectiveResourceId());

        if (userId == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("请先登录"));
        }

        if (request.getEffectiveResourceId() == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("资源ID不能为空"));
        }

        if (request.getEffectiveResourceType() == null || request.getEffectiveResourceType().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(createErrorResponse("资源类型不能为空"));
        }

        try {
            ChatShareRequest chatRequest = convertToChatShareRequest(request);
            ChatShareResult result = chatShareService.shareToChat(userId, chatRequest);
            Map<String, Object> userInfo = getUserInfo(userId);
            ResourceInfo resourceInfo = resourceInfoService.getResourceInfo(
                    request.getEffectiveResourceType(), request.getEffectiveResourceId());

            UnifiedShareDTO unifiedResult = UnifiedShareDTO.success(result, resourceInfo, userInfo);
            Map<String, Object> response = createSuccessResponse("分享成功");
            response.put("data", unifiedResult);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("参数错误: {}", e.getMessage());
            return ResponseEntity.badRequest().body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            logger.error("统一分享失败: ", e);
            return ResponseEntity.internalServerError()
                    .body(createErrorResponse("分享失败: " + e.getMessage()));
        }
    }

    @PostMapping("/post/chat")
    public ResponseEntity<?> sharePostToChat(
            @RequestBody PostChatShareRequest request,
            @RequestHeader(value = "userid", required = false) Long userId) {

        logger.info("收到帖子聊天分享请求，用户ID: {}, 帖子ID: {}", userId, request.getPostId());

        if (userId == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("请先登录"));
        }

        if (request.getPostId() == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("帖子ID不能为空"));
        }

        try {
            UnifiedShareRequest unifiedRequest = new UnifiedShareRequest();
            unifiedRequest.setResourceType("post");
            unifiedRequest.setResourceId(request.getPostId());
            unifiedRequest.setPostId(request.getPostId());
            unifiedRequest.setShareMode("chat");
            unifiedRequest.setTargetUserId(request.getTargetUserId());
            unifiedRequest.setGroupId(request.getGroupId());
            unifiedRequest.setCustomMessage(request.getMessage());
            return unifiedShare(unifiedRequest, userId);

        } catch (Exception e) {
            logger.error("帖子聊天分享失败: ", e);
            return ResponseEntity.internalServerError()
                    .body(createErrorResponse("分享失败: " + e.getMessage()));
        }
    }

    // ========== 查询统计接口 ==========

    @GetMapping("/history")
    public ResponseEntity<?> getShareHistory(
            @RequestHeader(value = "userid", required = false) Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String shareMode) {

        if (userId == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("请先登录"));
        }

        try {
            Map<String, Object> history = chatShareService.getUserShareHistory(
                    userId, page, size, resourceType, shareMode, startDate, endDate);
            Map<String, Object> response = createSuccessResponse("获取成功");
            response.put("data", history);
            response.put("page", page);
            response.put("size", size);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取分享历史失败: ", e);
            return ResponseEntity.internalServerError()
                    .body(createErrorResponse("获取分享历史失败: " + e.getMessage()));
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getShareStats(
            @RequestHeader(value = "userid", required = false) Long userId,
            @RequestParam(required = false) String period,
            @RequestParam(required = false) String resourceType) {

        if (userId == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("请先登录"));
        }

        try {
            Map<String, Object> stats = chatShareService.getUserShareStats(userId, period, resourceType);
            Map<String, Object> response = createSuccessResponse("获取成功");
            response.put("data", stats);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取分享统计失败: ", e);
            return ResponseEntity.internalServerError()
                    .body(createErrorResponse("获取分享统计失败: " + e.getMessage()));
        }
    }

    @GetMapping("/resource-stats")
    public ResponseEntity<?> getResourceShareStats(
            @RequestParam String resourceType,
            @RequestParam Long resourceId,
            @RequestHeader(value = "userid", required = false) Long userId) {

        try {
            Map<String, Object> stats = chatShareService.getResourceShareStats(resourceType, resourceId, userId);
            Map<String, Object> response = createSuccessResponse("获取成功");
            response.put("data", stats);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取资源分享统计失败: ", e);
            return ResponseEntity.internalServerError()
                    .body(createErrorResponse("获取分享统计失败: " + e.getMessage()));
        }
    }

    @GetMapping("/recent-contacts")
    public ResponseEntity<?> getRecentShareContacts(
            @RequestHeader(value = "userid", required = false) Long userId) {

        if (userId == null) {
            return ResponseEntity.badRequest().body(createErrorResponse("请先登录"));
        }

        try {
            List<Map<String, Object>> recentContacts = chatShareService.getRecentShareContacts(userId);
            Map<String, Object> response = createSuccessResponse("获取成功");
            response.put("data", recentContacts);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("获取最近分享联系人失败: ", e);
            return ResponseEntity.internalServerError()
                    .body(createErrorResponse("获取最近分享联系人失败: " + e.getMessage()));
        }
    }

    // ========== 辅助方法 ==========

    private ChatShareRequest convertToChatShareRequest(UnifiedShareRequest request) {
        ChatShareRequest chatRequest = new ChatShareRequest();
        chatRequest.setResourceType(request.getEffectiveResourceType());
        chatRequest.setResourceId(request.getEffectiveResourceId());
        chatRequest.setAudioUrl(request.getAudioUrl());  // 关键：传递音频URL

        String shareMode = request.getShareMode();
        if (shareMode == null) shareMode = "chat";

        switch (shareMode) {
            case "private":
                chatRequest.setShareType("private");
                chatRequest.setTargetUserId(request.getTargetUserId());
                break;
            case "group":
                chatRequest.setShareType("group");
                chatRequest.setGroupId(request.getGroupId());
                break;
            case "feed":
                chatRequest.setShareType("feed");
                break;
            default:
                chatRequest.setShareType("chat");
                break;
        }
        chatRequest.setMessage(request.getCustomMessage());
        return chatRequest;
    }

    private Map<String, Object> getUserInfo(Long userId) {
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("userId", userId);
        userInfo.put("userName", "用户" + userId);
        userInfo.put("userAvatar", "https://picsum.photos/200/200?random=" + userId);
        return userInfo;
    }

    private Map<String, Object> createSuccessResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }

    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }
}