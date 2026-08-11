package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.service.EventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/event")
public class EventController {
    private static final Logger logger = LoggerFactory.getLogger(EventController.class);

    @Autowired
    private EventService eventService;

    /**
     * 获取所有活动（支持分页和筛选，新增random排序）
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAllEvents(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String keyword) {

        logger.info("获取活动列表，页码：{}，每页大小：{}，类型：{}，城市：{}，排序：{}，关键词：{}",
                page, pageSize, type, city, sortBy, keyword);

        // 添加random作为可选的排序方式
        if (sortBy != null && !sortBy.isEmpty() &&
                !sortBy.equals("soonest") &&
                !sortBy.equals("popular") &&
                !sortBy.equals("latest") &&
                !sortBy.equals("random")) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "不支持的排序方式，可选值：soonest(最早开始), popular(最热门), latest(最新发布), random(随机排序)");
            return ResponseEntity.badRequest().body(result);
        }

        Map<String, Object> result = eventService.getAllEvents(
                page, pageSize, type, city, startDate, endDate, sortBy, keyword);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取热门活动
     */
    @GetMapping("/hot")
    public ResponseEntity<Map<String, Object>> getHotEvents() {
        logger.info("获取热门活动");
        Map<String, Object> result = eventService.getHotEvents();
        return ResponseEntity.ok(result);
    }

    /**
     * 获取即将开始的活动
     */
    @GetMapping("/upcoming")
    public ResponseEntity<Map<String, Object>> getUpcomingEvents() {
        logger.info("获取即将开始的活动");
        Map<String, Object> result = eventService.getUpcomingEvents();
        return ResponseEntity.ok(result);
    }

    /**
     * 获取活动详情
     */
    @GetMapping("/detail")
    public ResponseEntity<Map<String, Object>> getEventDetail(@RequestParam Long eventId) {
        logger.info("获取活动详情，活动ID：{}", eventId);
        Map<String, Object> result = eventService.getEventById(eventId);
        return ResponseEntity.ok(result);
    }

    /**
     * 搜索活动（支持分页）
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchEvents(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String sortBy) {

        logger.info("搜索活动，关键词：{}，页码：{}，每页大小：{}", keyword, page, pageSize);
        Map<String, Object> result = eventService.searchEvents(
                keyword, page, pageSize, type, city, startDate, endDate, sortBy);
        return ResponseEntity.ok(result);
    }

    /**
     * 根据类型获取活动（支持分页）
     */
    @GetMapping("/by-type")
    public ResponseEntity<Map<String, Object>> getEventsByType(
            @RequestParam String type,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {

        logger.info("根据类型获取活动，类型：{}，页码：{}，每页大小：{}", type, page, pageSize);
        Map<String, Object> result = eventService.getEventsByType(type, page, pageSize);
        return ResponseEntity.ok(result);
    }

    /**
     * 根据城市获取活动（支持分页）
     */
    @GetMapping("/by-city")
    public ResponseEntity<Map<String, Object>> getEventsByCity(
            @RequestParam String city,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {

        logger.info("根据城市获取活动，城市：{}，页码：{}，每页大小：{}", city, page, pageSize);
        Map<String, Object> result = eventService.getEventsByCity(city, page, pageSize);
        return ResponseEntity.ok(result);
    }

    /**
     * 创建新活动
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createEvent(@RequestBody Map<String, Object> eventData) {
        logger.info("创建新活动: {}", eventData);
        Map<String, Object> result = eventService.createEvent(eventData);
        return ResponseEntity.ok(result);
    }

    /**
     * 更新活动
     */
    @PostMapping("/update")
    public ResponseEntity<Map<String, Object>> updateEvent(@RequestBody Map<String, Object> eventData) {
        try {
            Long eventId = Long.parseLong(eventData.get("id").toString());
            logger.info("更新活动，活动ID：{}", eventId);
            Map<String, Object> result = eventService.updateEvent(eventId, eventData);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("更新活动失败，参数错误: {}", eventData, e);
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "参数错误: " + e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 删除活动
     */
    @PostMapping("/delete")
    public ResponseEntity<Map<String, Object>> deleteEvent(@RequestParam Long eventId) {
        logger.info("删除活动，活动ID：{}", eventId);
        Map<String, Object> result = eventService.deleteEvent(eventId);
        return ResponseEntity.ok(result);
    }

    /**
     * 批量操作活动
     */
    @PostMapping("/batch")
    public ResponseEntity<Map<String, Object>> batchOperateEvents(
            @RequestParam List<Long> eventIds,
            @RequestParam String operation,
            @RequestBody(required = false) Map<String, Object> params) {

        logger.info("批量操作活动，操作：{}，活动ID列表：{}", operation, eventIds);

        if (eventIds == null || eventIds.isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "请选择要操作的活动");
            return ResponseEntity.badRequest().body(result);
        }

        Map<String, Object> result = eventService.batchOperateEvents(eventIds, operation, params);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取活动统计信息
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getEventStats() {
        logger.info("获取活动统计信息");
        Map<String, Object> result = eventService.getEventStats();
        return ResponseEntity.ok(result);
    }

    /**
     * 更新感兴趣人数
     */
    @PostMapping("/update-interest")
    public ResponseEntity<Map<String, Object>> updateInterestedCount(
            @RequestParam Long eventId,
            @RequestParam(defaultValue = "1") int increment) {

        logger.info("更新活动感兴趣人数，活动ID：{}，增量：{}", eventId, increment);

        if (increment == 0) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "增量不能为0");
            return ResponseEntity.badRequest().body(result);
        }

        Map<String, Object> result = eventService.updateInterestedCount(eventId, increment);
        return ResponseEntity.ok(result);
    }

    /**
     * 更新评论数
     */
    @PostMapping("/update-comment")
    public ResponseEntity<Map<String, Object>> updateCommentCount(
            @RequestParam Long eventId,
            @RequestParam(defaultValue = "1") int increment) {

        logger.info("更新活动评论数，活动ID：{}，增量：{}", eventId, increment);

        if (increment == 0) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "增量不能为0");
            return ResponseEntity.badRequest().body(result);
        }

        Map<String, Object> result = eventService.updateCommentCount(eventId, increment);
        return ResponseEntity.ok(result);
    }

    /**
     * 根据状态获取活动（支持分页）
     */
    @GetMapping("/by-status")
    public ResponseEntity<Map<String, Object>> getEventsByStatus(
            @RequestParam String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {

        logger.info("根据状态获取活动，状态：{}，页码：{}，每页大小：{}", status, page, pageSize);
        Map<String, Object> result = eventService.getEventsByStatus(status, page, pageSize);
        return ResponseEntity.ok(result);
    }

    /**
     * 根据日期范围获取活动（支持分页）
     */
    @GetMapping("/by-date-range")
    public ResponseEntity<Map<String, Object>> getEventsByDateRange(
            @RequestParam String startDate,
            @RequestParam String endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {

        logger.info("根据日期范围获取活动，开始日期：{}，结束日期：{}，页码：{}，每页大小：{}",
                startDate, endDate, page, pageSize);
        Map<String, Object> result = eventService.getEventsByDateRange(startDate, endDate, page, pageSize);
        return ResponseEntity.ok(result);
    }

    /**
     * 根据ID获取多个活动详情
     */
    @GetMapping("/batch-detail")
    public ResponseEntity<Map<String, Object>> getBatchEventDetail(@RequestParam List<Long> eventIds) {
        logger.info("批量获取活动详情，活动ID列表：{}", eventIds);

        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> events = new ArrayList<>();

            for (Long eventId : eventIds) {
                Map<String, Object> eventResult = eventService.getEventById(eventId);
                if (Boolean.TRUE.equals(eventResult.get("success"))) {
                    events.add(eventResult);
                }
            }

            result.put("success", true);
            result.put("events", events);
            result.put("total", events.size());

        } catch (Exception e) {
            logger.error("批量获取活动详情失败", e);
            result.put("success", false);
            result.put("message", "批量获取活动详情失败: " + e.getMessage());
        }

        return ResponseEntity.ok(result);
    }

    /**
     * ============= 简化的刷新接口 =============
     */

    /**
     * 刷新活动推荐（简化版，只需刷新数量和类型）
     */
    @GetMapping("/refresh")
    public ResponseEntity<Map<String, Object>> refreshEvents(
            @RequestParam(defaultValue = "10") int count,
            @RequestParam(defaultValue = "normal") String refreshType) {

        logger.info("刷新活动推荐，数量：{}，刷新类型：{}", count, refreshType);

        // 简单验证刷新类型
        if (!refreshType.equals("normal") && !refreshType.equals("smart")) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "刷新类型只能是 normal 或 smart");
            return ResponseEntity.badRequest().body(result);
        }

        Map<String, Object> result = eventService.refreshEvents(count, refreshType);
        return ResponseEntity.ok(result);
    }
}