package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.entry.Notification;
import com.itheima.soundscape1.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * 获取当前用户的通知列表（分页）
     * 注意：实际应从认证上下文中获取 userId，此处为简化使用请求参数
     */
    @GetMapping
    public ResponseEntity<Page<Notification>> getUserNotifications(
            @RequestParam Long userId,
            @RequestParam(required = false, defaultValue = "all") String type,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<Notification> page = notificationService.getUserNotifications(userId, type, pageable);
        return ResponseEntity.ok(page);
    }

    /**
     * 获取未读通知数量（可指定类型）
     */
    @GetMapping("/unread/count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
            @RequestParam Long userId,
            @RequestParam(required = false, defaultValue = "all") String type) {
        long count = notificationService.getUnreadCount(userId, type);
        return ResponseEntity.ok(Map.of("count", count));
    }

    /**
     * 获取各类型未读数量
     */
    @GetMapping("/unread/counts")
    public ResponseEntity<Map<String, Long>> getUnreadCounts(@RequestParam Long userId) {
        Map<String, Long> counts = notificationService.getUnreadCounts(userId);
        return ResponseEntity.ok(counts);
    }

    /**
     * 标记单个通知为已读
     */
    @PutMapping("/{id}/read")
    public ResponseEntity<Map<String, Boolean>> markAsRead(
            @PathVariable Long id,
            @RequestParam Long userId) {
        boolean success = notificationService.markAsRead(id, userId);
        return ResponseEntity.ok(Map.of("success", success));
    }

    /**
     * 标记所有通知为已读
     */
    @PutMapping("/read-all")
    public ResponseEntity<Map<String, Integer>> markAllAsRead(@RequestParam Long userId) {
        int count = notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(Map.of("markedCount", count));
    }

    /**
     * 删除单个通知
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Boolean>> deleteNotification(
            @PathVariable Long id,
            @RequestParam Long userId) {
        boolean success = notificationService.deleteNotification(id, userId);
        return ResponseEntity.ok(Map.of("success", success));
    }

    /**
     * 清空所有通知
     */
    @DeleteMapping("/clear-all")
    public ResponseEntity<Map<String, Boolean>> clearAll(@RequestParam Long userId) {
        notificationService.deleteAllByUserId(userId);
        return ResponseEntity.ok(Map.of("success", true));
    }

    /**
     * 批量删除通知
     */
    @DeleteMapping("/batch")
    public ResponseEntity<Map<String, Integer>> deleteBatch(
            @RequestParam Long userId,
            @RequestBody List<Long> ids) {
        int deleted = notificationService.deleteByIds(ids, userId);
        return ResponseEntity.ok(Map.of("deletedCount", deleted));
    }

    /**
     * 创建测试通知（仅开发环境使用）
     */
    @PostMapping("/test")
    public ResponseEntity<Notification> createTestNotification(
            @RequestParam Long userId,
            @RequestParam String type) {
        String title, content, relatedPath;
        switch (type) {
            case "interaction":
                title = "新的互动消息";
                content = "有人评论了你的作品";
                relatedPath = "/profile/comments";
                break;
            case "transaction":
                title = "交易成功";
                content = "你的订单已完成支付";
                relatedPath = "/orders";
                break;
            case "system":
                title = "系统维护通知";
                content = "系统将于今晚12点进行维护";
                relatedPath = "/announcements";
                break;
            default:
                title = "测试通知";
                content = "这是一条测试通知";
                relatedPath = null;
        }
        Notification notification = notificationService.createNotification(userId, title, content, type, relatedPath);
        return ResponseEntity.ok(notification);
    }
}