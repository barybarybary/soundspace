package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.service.TopicService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/topic")
public class TopicController {
    private static final Logger logger = LoggerFactory.getLogger(TopicController.class);

    @Autowired
    private TopicService topicService;

    /**
     * 获取所有话题（支持分页、筛选和搜索）
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAllTopics(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String filter,
            @RequestParam(required = false) String keyword) {

        logger.info("获取话题列表，页码：{}，每页大小：{}，过滤：{}，关键词：{}",
                page, pageSize, filter, keyword);

        Map<String, Object> result = topicService.getAllTopics(page, pageSize, filter, keyword);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取热门话题
     */
    @GetMapping("/hot")
    public ResponseEntity<Map<String, Object>> getHotTopics() {
        logger.info("获取热门话题");
        Map<String, Object> result = topicService.getHotTopics();
        return ResponseEntity.ok(result);
    }

    /**
     * 获取话题详情
     */
    @GetMapping("/detail")
    public ResponseEntity<Map<String, Object>> getTopicDetail(@RequestParam Long topicId) {
        logger.info("获取话题详情，话题ID：{}", topicId);
        Map<String, Object> result = topicService.getTopicById(topicId);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取话题相关帖子
     */
    @GetMapping("/posts")
    public ResponseEntity<Map<String, Object>> getTopicPosts(
            @RequestParam Long topicId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {

        logger.info("获取话题相关帖子，话题ID：{}，页码：{}，每页大小：{}", topicId, page, pageSize);

        // 验证参数
        if (topicId == null || topicId <= 0) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "话题ID不能为空");
            return ResponseEntity.badRequest().body(result);
        }

        if (page < 1) {
            page = 1;
        }
        if (pageSize < 1 || pageSize > 100) {
            pageSize = 10;
        }

        Map<String, Object> result = topicService.getTopicPosts(topicId, page, pageSize);

        // 根据成功状态返回不同的HTTP状态码
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
        }
    }

    /**
     * 在话题下发布动态（讨论）
     */
    @PostMapping("/posts/create")
    public ResponseEntity<Map<String, Object>> createTopicPost(
            @RequestBody Map<String, Object> postData,
            @RequestHeader(value = "userid", required = false) Long userId) {

        logger.info("在话题下发布动态，用户ID：{}，数据：{}", userId, postData);

        try {
            // 验证登录
            if (userId == null || userId <= 0) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 401);
                errorResponse.put("message", "用户未登录");
                return ResponseEntity.status(401).body(errorResponse);
            }

            // 验证参数
            if (postData.get("topicId") == null) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 400);
                errorResponse.put("message", "话题ID不能为空");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            Long topicId;
            try {
                topicId = Long.parseLong(postData.get("topicId").toString());
            } catch (NumberFormatException e) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("code", 400);
                errorResponse.put("message", "话题ID格式错误");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // 调用服务层
            Map<String, Object> result = topicService.createTopicPost(topicId, postData, userId);

            if (Boolean.TRUE.equals(result.get("success"))) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }

        } catch (Exception e) {
            logger.error("发布动态失败：", e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("code", 500);
            errorResponse.put("message", "系统错误: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 搜索话题（支持分页）
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchTopics(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {

        logger.info("搜索话题，关键词：{}，页码：{}，每页大小：{}", keyword, page, pageSize);
        Map<String, Object> result = topicService.searchTopics(keyword, page, pageSize);
        return ResponseEntity.ok(result);
    }

    /**
     * 创建新话题
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createTopic(@RequestBody Map<String, Object> topicData) {
        logger.info("创建新话题: {}", topicData);
        Map<String, Object> result = topicService.createTopic(topicData);
        return ResponseEntity.ok(result);
    }

    /**
     * 更新话题
     */
    @PostMapping("/update")
    public ResponseEntity<Map<String, Object>> updateTopic(@RequestBody Map<String, Object> topicData) {
        try {
            Long topicId = Long.parseLong(topicData.get("id").toString());
            logger.info("更新话题，话题ID：{}", topicId);
            Map<String, Object> result = topicService.updateTopic(topicId, topicData);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("更新话题失败，参数错误: {}", topicData, e);
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "参数错误: " + e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 删除话题
     */
    @PostMapping("/delete")
    public ResponseEntity<Map<String, Object>> deleteTopic(@RequestParam Long topicId) {
        logger.info("删除话题，话题ID：{}", topicId);
        Map<String, Object> result = topicService.deleteTopic(topicId);
        return ResponseEntity.ok(result);
    }

    /**
     * 批量操作话题
     */
    @PostMapping("/batch")
    public ResponseEntity<Map<String, Object>> batchOperateTopics(
            @RequestParam List<Long> topicIds,
            @RequestParam String operation,
            @RequestBody(required = false) Map<String, Object> params) {

        logger.info("批量操作话题，操作：{}，话题ID列表：{}", operation, topicIds);

        if (topicIds == null || topicIds.isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "请选择要操作的话题");
            return ResponseEntity.badRequest().body(result);
        }

        Map<String, Object> result = topicService.batchOperateTopics(topicIds, operation, params);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取话题统计信息
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getTopicStats() {
        logger.info("获取话题统计信息");
        Map<String, Object> result = topicService.getTopicStats();
        return ResponseEntity.ok(result);
    }

    /**
     * 根据ID获取多个话题详情
     */
    @GetMapping("/batch-detail")
    public ResponseEntity<Map<String, Object>> getBatchTopicDetail(@RequestParam List<Long> topicIds) {
        logger.info("批量获取话题详情，话题ID列表：{}", topicIds);

        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> topics = new java.util.ArrayList<>();

            for (Long topicId : topicIds) {
                Map<String, Object> topicResult = topicService.getTopicById(topicId);
                if (Boolean.TRUE.equals(topicResult.get("success"))) {
                    topics.add(topicResult);
                }
            }

            result.put("success", true);
            result.put("topics", topics);
            result.put("total", topics.size());

        } catch (Exception e) {
            logger.error("批量获取话题详情失败", e);
            result.put("success", false);
            result.put("message", "批量获取话题详情失败: " + e.getMessage());
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 根据状态获取话题（支持分页）
     */
    @GetMapping("/by-status")
    public ResponseEntity<Map<String, Object>> getTopicsByStatus(
            @RequestParam Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {

        logger.info("根据状态获取话题，状态：{}，页码：{}，每页大小：{}", status, page, pageSize);
        Map<String, Object> result = topicService.getTopicsByStatus(status, page, pageSize);
        return ResponseEntity.ok(result);
    }

    /**
     * 根据标签获取话题（支持分页）
     */
    @GetMapping("/by-tag")
    public ResponseEntity<Map<String, Object>> getTopicsByTag(
            @RequestParam String tag,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {

        logger.info("根据标签获取话题，标签：{}，页码：{}，每页大小：{}", tag, page, pageSize);
        Map<String, Object> result = topicService.getTopicsByTag(tag, page, pageSize);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取随机话题 - 用于话题页面随机刷新
     */
    @GetMapping("/random")
    public ResponseEntity<Map<String, Object>> getRandomTopics(
            @RequestParam(defaultValue = "10") int count) {

        logger.info("获取随机话题，数量：{}", count);

        try {
            // 限制最大数量
            if (count < 1) count = 1;
            if (count > 50) count = 50;

            Map<String, Object> result = topicService.getRandomTopics(count);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            logger.error("获取随机话题失败：", e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "获取随机话题失败: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    /**
     * 获取相关推荐话题 - 基于当前话题推荐相似话题
     */
    @GetMapping("/recommend")
    public ResponseEntity<Map<String, Object>> getRecommendedTopics(
            @RequestParam(required = false) Long topicId,
            @RequestParam(defaultValue = "5") int count) {

        logger.info("获取推荐话题，当前话题ID：{}，数量：{}", topicId, count);

        try {
            if (count < 1) count = 1;
            if (count > 20) count = 20;

            Map<String, Object> result = topicService.getRecommendedTopics(topicId, count);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            logger.error("获取推荐话题失败：", e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "获取推荐话题失败: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
}