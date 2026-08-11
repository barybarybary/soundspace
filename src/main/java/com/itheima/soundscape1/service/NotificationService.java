package com.itheima.soundscape1.service;

import com.itheima.soundscape1.entry.Notification;
import com.itheima.soundscape1.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 创建通知并实时推送
     */
    @Transactional
    public Notification createNotification(Long userId, String title, String content, String type, String relatedPath) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setType(type);
        notification.setRelatedPath(relatedPath);
        notification.setIsRead(false);

        Notification saved = notificationRepository.save(notification);
        pushNotificationToUser(saved);
        log.info("创建通知: userId={}, type={}, title={}", userId, type, title);
        return saved;
    }

    /**
     * 通过 WebSocket 推送通知给对应用户
     */
    private void pushNotificationToUser(Notification notification) {
        try {
            Map<String, Object> payload = Map.of(
                    "id", notification.getId(),
                    "title", notification.getTitle(),
                    "content", notification.getContent(),
                    "type", notification.getType(),
                    "relatedPath", notification.getRelatedPath(),
                    "timestamp", notification.getCreatedAt(),
                    "isRead", notification.getIsRead()
            );
            messagingTemplate.convertAndSendToUser(
                    notification.getUserId().toString(),
                    "/queue/notifications",
                    payload
            );
        } catch (Exception e) {
            log.error("推送通知失败: {}", e.getMessage());
        }
    }

    /**
     * 分页获取用户通知（支持按类型筛选）
     */
    public Page<Notification> getUserNotifications(Long userId, String type, Pageable pageable) {
        if (type == null || type.isEmpty() || "all".equals(type)) {
            return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        } else {
            return notificationRepository.findByUserIdAndTypeOrderByCreatedAtDesc(userId, type, pageable);
        }
    }

    /**
     * 标记单个通知为已读（需校验用户）
     */
    @Transactional
    public boolean markAsRead(Long notificationId, Long userId) {
        return notificationRepository.markAsRead(notificationId, userId) > 0;
    }

    /**
     * 标记用户所有通知为已读
     */
    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllAsRead(userId);
    }

    /**
     * 删除单个通知（需校验用户）
     */
    @Transactional
    public boolean deleteNotification(Long notificationId, Long userId) {
        Optional<Notification> opt = notificationRepository.findById(notificationId);
        if (opt.isPresent() && opt.get().getUserId().equals(userId)) {
            notificationRepository.delete(opt.get());
            return true;
        }
        return false;
    }

    /**
     * 清空用户所有通知
     */
    @Transactional
    public void deleteAllByUserId(Long userId) {
        notificationRepository.deleteAllByUserId(userId);
    }

    /**
     * 批量删除通知（需校验用户）
     */
    @Transactional
    public int deleteByIds(List<Long> ids, Long userId) {
        return notificationRepository.deleteByIdsAndUserId(ids, userId);
    }

    /**
     * 获取用户未读通知数量（可指定类型）
     */
    public long getUnreadCount(Long userId, String type) {
        if (type == null || type.isEmpty() || "all".equals(type)) {
            return notificationRepository.countByUserIdAndIsReadFalse(userId);
        } else {
            return notificationRepository.countByUserIdAndTypeAndIsReadFalse(userId, type);
        }
    }

    /**
     * 获取各类型未读数量（用于前端标签显示）
     */
    public Map<String, Long> getUnreadCounts(Long userId) {
        long all = notificationRepository.countByUserIdAndIsReadFalse(userId);
        long interaction = notificationRepository.countByUserIdAndTypeAndIsReadFalse(userId, "interaction");
        long transaction = notificationRepository.countByUserIdAndTypeAndIsReadFalse(userId, "transaction");
        long system = notificationRepository.countByUserIdAndTypeAndIsReadFalse(userId, "system");
        return Map.of(
                "all", all,
                "interaction", interaction,
                "transaction", transaction,
                "system", system
        );
    }
}