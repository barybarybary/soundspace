package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.*;
import com.itheima.soundscape1.entry.CommunityPost;
import com.itheima.soundscape1.entry.User;
import com.itheima.soundscape1.entry.Song;
import com.itheima.soundscape1.entry.Product;
import com.itheima.soundscape1.repository.CommunityPostRepository;
import com.itheima.soundscape1.repository.UserRepository;
import com.itheima.soundscape1.repository.SongRepository;
import com.itheima.soundscape1.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.temporal.WeekFields;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class ChatShareService {

    private static final Logger logger = LoggerFactory.getLogger(ChatShareService.class);

    @Autowired
    private CommunityPostRepository postRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SongRepository songRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ResourceInfoService resourceInfoService;

    @Autowired
    private PostService postService;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    private static final String SHARE_PREFIX = "share:";
    private static final String SHARE_LIMIT_PREFIX = "share_limit:";
    private static final String SHARE_HISTORY_PREFIX = "share_history:";
    private static final String SHARE_STATS_PREFIX = "share_stats:";

    private static final int MAX_DAILY_SHARES = 100;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ========== 核心分享方法 ==========

    @Transactional
    public ChatShareResult shareToChat(Long userId, ChatShareRequest request) {
        try {
            logger.info("用户分享资源到聊天，用户ID：{}，请求：{}", userId, request);

            User user = validateUser(userId);
            checkShareLimit(userId);
            ResourceInfo resourceInfo = resourceInfoService.getResourceInfo(
                    request.getResourceType(), request.getResourceId());

            updateResourceShareCount(request.getResourceType(), request.getResourceId());

            String chatMessage = generateChatMessage(user, resourceInfo, request);

            String shareId = recordShareAction(userId, request, resourceInfo, chatMessage);

            updateUserShareStats(userId, request.getResourceType());

            logger.info("聊天分享成功，分享ID：{}，用户：{}，资源：{}-{}",
                    shareId, userId, request.getResourceType(), request.getResourceId());

            return ChatShareResult.builder()
                    .shareId(shareId)
                    .resourceType(request.getResourceType())
                    .resourceId(request.getResourceId())
                    .resourceTitle(resourceInfo.getTitle())
                    .shareCount(resourceInfo.getShareCount() + 1)
                    .shareType(request.getShareType())
                    .chatMessage(chatMessage)
                    .previewUrl(generatePreviewUrl(resourceInfo))
                    .previewData(generatePreviewData(resourceInfo, request.getAudioUrl()))
                    .shareTime(LocalDateTime.now())
                    .targetUserId(request.getTargetUserId())
                    .groupId(request.getGroupId())
                    .success(true)
                    .build();

        } catch (IllegalArgumentException e) {
            logger.warn("聊天分享参数错误: {}", e.getMessage());
            return ChatShareResult.failure(request.getResourceType(), request.getResourceId(), e.getMessage());
        } catch (Exception e) {
            logger.error("聊天分享失败: ", e);
            return ChatShareResult.failure(request.getResourceType(), request.getResourceId(), "系统错误");
        }
    }

    // ========== 查询统计方法 ==========

    public Map<String, Object> getUserShareHistory(Long userId, int page, int size,
                                                   String resourceType, String shareMode,
                                                   String startDate, String endDate) {
        Map<String, Object> result = new HashMap<>();
        try {
            String pattern = SHARE_HISTORY_PREFIX + userId + ":*";
            Set<String> keys = redisTemplate.keys(pattern);
            List<Map<String, Object>> history = new ArrayList<>();

            if (keys != null && !keys.isEmpty()) {
                List<String> sortedKeys = new ArrayList<>(keys);
                sortedKeys.sort(Collections.reverseOrder());

                int total = 0;
                int startIdx = page * size;
                int endIdx = startIdx + size;

                for (String key : sortedKeys) {
                    Map<Object, Object> record = redisTemplate.opsForHash().entries(key);
                    if (!applyFilters(record, resourceType, shareMode, startDate, endDate)) {
                        continue;
                    }
                    total++;
                    if (total > startIdx && total <= endIdx) {
                        Map<String, Object> historyItem = convertRecordToHistoryItem(key, record);
                        history.add(historyItem);
                    }
                    if (total >= endIdx) break;
                }
                result.put("history", history);
                result.put("total", total);
                result.put("page", page);
                result.put("size", size);
                result.put("hasMore", total > endIdx);
            } else {
                result.put("history", history);
                result.put("total", 0);
                result.put("hasMore", false);
            }
            logger.debug("获取用户分享历史成功，用户ID：{}，总数：{}", userId, result.get("total"));
        } catch (Exception e) {
            logger.error("获取用户分享历史失败：", e);
            result.put("error", "获取分享历史失败");
        }
        return result;
    }

    public Map<String, Object> getUserShareStats(Long userId, String period, String resourceType) {
        Map<String, Object> stats = new HashMap<>();
        try {
            LocalDate today = LocalDate.now();
            LocalDate startDate = calculateStartDate(today, period);
            String pattern = SHARE_HISTORY_PREFIX + userId + ":*";
            Set<String> keys = redisTemplate.keys(pattern);

            Map<String, Integer> sharesByType = new HashMap<>();
            Map<String, Integer> sharesByDay = new HashMap<>();
            int totalShares = 0;
            int periodShares = 0;

            if (keys != null) {
                for (String key : keys) {
                    Map<Object, Object> record = redisTemplate.opsForHash().entries(key);
                    String type = record.get("resourceType").toString();
                    sharesByType.put(type, sharesByType.getOrDefault(type, 0) + 1);
                    totalShares++;

                    String timestamp = record.get("timestamp").toString();
                    LocalDate shareDate = new Date(Long.parseLong(timestamp)).toInstant()
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                    if (!shareDate.isBefore(startDate) && !shareDate.isAfter(today)) {
                        periodShares++;
                        String dayKey = shareDate.toString();
                        sharesByDay.put(dayKey, sharesByDay.getOrDefault(dayKey, 0) + 1);
                    }
                }
            }

            String todayKey = SHARE_LIMIT_PREFIX + userId + ":" + today;
            String todaySharesStr = redisTemplate.opsForValue().get(todayKey);
            int todayShares = todaySharesStr != null ? Integer.parseInt(todaySharesStr) : 0;

            List<Map<String, Object>> hotResources = getHotResourcesForUser(userId, 5);

            stats.put("userId", userId);
            stats.put("totalShares", totalShares);
            stats.put("periodShares", periodShares);
            stats.put("todayShares", todayShares);
            stats.put("sharesByType", sharesByType);
            stats.put("sharesByDay", sharesByDay);
            stats.put("remainingShares", Math.max(0, MAX_DAILY_SHARES - todayShares));
            stats.put("hotResources", hotResources);
            stats.put("period", period != null ? period : "all");

        } catch (Exception e) {
            logger.error("获取用户分享统计失败：", e);
            stats.put("error", "获取统计失败");
        }
        return stats;
    }

    public Map<String, Object> getResourceShareStats(String resourceType, Long resourceId, Long userId) {
        Map<String, Object> stats = new HashMap<>();
        try {
            ResourceInfo resource = resourceInfoService.getResourceInfo(resourceType, resourceId);
            if (resource == null) {
                stats.put("error", "资源不存在");
                return stats;
            }
            int totalShares = resource.getShareCount();
            LocalDate today = LocalDate.now();
            String todayKey = "resource_shares_today:" + resourceType + ":" + resourceId + ":" + today;
            String todayStr = redisTemplate.opsForValue().get(todayKey);
            int todayShares = todayStr != null ? Integer.parseInt(todayStr) : 0;

            int weekNumber = today.get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear());
            int year = today.getYear();
            String weekKey = "resource_shares_week:" + resourceType + ":" + resourceId + ":" + year + "-" + weekNumber;
            String weekStr = redisTemplate.opsForValue().get(weekKey);
            int weekShares = weekStr != null ? Integer.parseInt(weekStr) : 0;

            boolean hasShared = false;
            int userShareCount = 0;
            if (userId != null) {
                String userResourceKey = "user_resource_share:" + userId + ":" + resourceType + ":" + resourceId;
                String userShareStr = redisTemplate.opsForValue().get(userResourceKey);
                hasShared = userShareStr != null;
                userShareCount = hasShared ? Integer.parseInt(userShareStr) : 0;
            }

            stats.put("resourceType", resourceType);
            stats.put("resourceId", resourceId);
            stats.put("resourceTitle", resource.getTitle());
            stats.put("totalShares", totalShares);
            stats.put("todayShares", todayShares);
            stats.put("weekShares", weekShares);
            stats.put("hasShared", hasShared);
            stats.put("userShareCount", userShareCount);
            stats.put("shareUrl", generateShareUrl(resource));

        } catch (Exception e) {
            logger.error("获取资源分享统计失败：", e);
            stats.put("error", "获取统计失败");
        }
        return stats;
    }

    public List<Map<String, Object>> getRecentShareContacts(Long userId) {
        List<Map<String, Object>> contacts = new ArrayList<>();
        try {
            String pattern = SHARE_HISTORY_PREFIX + userId + ":*";
            Set<String> keys = redisTemplate.keys(pattern);
            if (keys != null) {
                Map<String, Long> contactShareCount = new HashMap<>();
                Map<String, Long> contactLastShareTime = new HashMap<>();

                for (String key : keys) {
                    Map<Object, Object> record = redisTemplate.opsForHash().entries(key);
                    String targetUserId = record.get("targetUserId").toString();
                    String groupId = record.get("groupId").toString();
                    String timestamp = record.get("timestamp").toString();

                    String contactId = targetUserId != null && !targetUserId.isEmpty() ?
                            "user:" + targetUserId : "group:" + groupId;
                    if (contactId != null && !contactId.endsWith(":null") && !contactId.endsWith(":")) {
                        contactShareCount.put(contactId, contactShareCount.getOrDefault(contactId, 0L) + 1);
                        long shareTime = Long.parseLong(timestamp);
                        Long lastTime = contactLastShareTime.get(contactId);
                        if (lastTime == null || shareTime > lastTime) {
                            contactLastShareTime.put(contactId, shareTime);
                        }
                    }
                }

                List<Map.Entry<String, Long>> sorted = new ArrayList<>(contactShareCount.entrySet());
                sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));

                for (Map.Entry<String, Long> entry : sorted) {
                    if (contacts.size() >= 10) break;
                    String[] parts = entry.getKey().split(":");
                    String type = parts[0];
                    String id = parts[1];
                    Map<String, Object> contact = new HashMap<>();
                    contact.put("type", type);
                    contact.put("id", id);
                    contact.put("shareCount", entry.getValue());
                    contact.put("lastShareTime", contactLastShareTime.get(entry.getKey()));
                    if ("user".equals(type)) {
                        Map<String, Object> userInfo = getUserInfo(Long.parseLong(id));
                        if (userInfo != null) {
                            contact.put("name", userInfo.get("username"));
                            contact.put("avatar", userInfo.get("avatar"));
                        }
                    } else if ("group".equals(type)) {
                        contact.put("name", "群组" + id);
                        contact.put("avatar", "https://picsum.photos/200/200?random=group" + id);
                    }
                    contacts.add(contact);
                }
            }
            logger.debug("获取最近分享联系人成功，用户ID：{}，联系人数量：{}", userId, contacts.size());
        } catch (Exception e) {
            logger.error("获取最近分享联系人失败：", e);
        }
        return contacts;
    }

    // ========== 私有辅助方法 ==========

    private User validateUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
    }

    private void checkShareLimit(Long userId) {
        String today = LocalDate.now().toString();
        String key = SHARE_LIMIT_PREFIX + userId + ":" + today;
        String countStr = redisTemplate.opsForValue().get(key);
        int count = countStr != null ? Integer.parseInt(countStr) : 0;
        if (count >= MAX_DAILY_SHARES) {
            throw new IllegalArgumentException("今日分享次数已达上限（" + MAX_DAILY_SHARES + "次）");
        }
    }

    private void updateResourceShareCount(String resourceType, Long resourceId) {
        String type = resourceType.toLowerCase();
        switch (type) {
            case "post":
                postService.incrementPostShareCount(resourceId);
                break;
            case "song":
                updateSongShareCount(resourceId);
                break;
            case "event":
                logger.warn("活动分享计数更新功能未实现");
                break;
            case "topic":
                logger.warn("话题分享计数更新功能未实现");
                break;
            case "product":
                logger.info("商品分享计数更新（暂未实现），商品ID：{}", resourceId);
                break;
            case "playlist":
                logger.info("歌单分享不统计分享次数，歌单ID：{}", resourceId);
                break;
            default:
                logger.warn("未知资源类型：{}，跳过分享计数更新", type);
        }

        LocalDate now = LocalDate.now();
        String todayKey = "resource_shares_today:" + type + ":" + resourceId + ":" + now;
        redisTemplate.opsForValue().increment(todayKey, 1);
        redisTemplate.expire(todayKey, 24, TimeUnit.HOURS);

        int weekNumber = now.get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear());
        int year = now.getYear();
        String weekKey = "resource_shares_week:" + type + ":" + resourceId + ":" + year + "-" + weekNumber;
        redisTemplate.opsForValue().increment(weekKey, 1);
        redisTemplate.expire(weekKey, 7, TimeUnit.DAYS);
    }

    private void updateSongShareCount(Long songId) {
        try {
            Song song = songRepository.findById(songId).orElse(null);
            if (song != null) {
                Long currentCount = song.getTotalShareCount() != null ? song.getTotalShareCount() : 0L;
                song.setTotalShareCount(currentCount + 1);
                songRepository.save(song);
                logger.info("更新歌曲分享计数成功，歌曲ID：{}，新分享数：{}", songId, song.getTotalShareCount());
            } else {
                logger.warn("歌曲不存在，无法更新分享计数，ID：{}", songId);
            }
        } catch (Exception e) {
            logger.error("更新歌曲分享计数失败，歌曲ID：{}，错误：{}", songId, e.getMessage());
        }
    }

    private String generateChatMessage(User user, ResourceInfo resource, ChatShareRequest request) {
        String userName = user.getUsername() != null ? user.getUsername() : "用户";
        String userMessage = request.getMessage() != null ? request.getMessage() : "";
        String type = resource.getType().toLowerCase();
        String baseMessage;
        switch (type) {
            case "post":
                baseMessage = String.format("%s 分享了一篇帖子：%s", userName, truncate(resource.getContent(), 50));
                break;
            case "song":
                baseMessage = String.format("%s 分享了一首歌曲：%s - %s", userName, resource.getTitle(), resource.getArtist());
                break;
            case "event":
                baseMessage = String.format("%s 分享了一个活动：%s", userName, resource.getTitle());
                break;
            case "topic":
                baseMessage = String.format("%s 分享了一个话题：%s", userName, resource.getTitle());
                break;
            case "product":
                baseMessage = String.format("%s 分享了一个商品：%s ￥%s", userName, resource.getTitle(), resource.getPrice());
                break;
            case "playlist":
                baseMessage = String.format("%s 分享了一个歌单：%s", userName, resource.getTitle());
                break;
            default:
                baseMessage = String.format("%s 分享了一个资源", userName);
        }
        if (!userMessage.isEmpty()) {
            return baseMessage + "\n\n" + userMessage;
        }
        return baseMessage;
    }

    private String recordShareAction(Long userId, ChatShareRequest request,
                                     ResourceInfo resourceInfo, String chatMessage) {
        String shareId = UUID.randomUUID().toString();
        String historyKey = SHARE_HISTORY_PREFIX + userId + ":" +
                request.getResourceType() + ":" +
                request.getResourceId() + ":" + shareId;

        Map<String, String> shareRecord = new HashMap<>();
        shareRecord.put("userId", String.valueOf(userId));
        shareRecord.put("resourceType", request.getResourceType());
        shareRecord.put("resourceId", String.valueOf(request.getResourceId()));
        shareRecord.put("resourceTitle", resourceInfo.getTitle());
        shareRecord.put("shareType", request.getShareType());
        shareRecord.put("targetUserId", request.getTargetUserId() != null ? request.getTargetUserId() : "");
        shareRecord.put("groupId", request.getGroupId() != null ? request.getGroupId() : "");
        shareRecord.put("chatMessage", chatMessage);
        shareRecord.put("timestamp", String.valueOf(System.currentTimeMillis()));
        shareRecord.put("previewUrl", generatePreviewUrl(resourceInfo));

        try {
            String previewDataJson = objectMapper.writeValueAsString(
                    generatePreviewData(resourceInfo, request.getAudioUrl()));
            shareRecord.put("previewData", previewDataJson);
        } catch (Exception e) {
            logger.error("预览数据 JSON 序列化失败", e);
            shareRecord.put("previewData", "{}");
        }

        redisTemplate.opsForHash().putAll(historyKey, shareRecord);
        redisTemplate.expire(historyKey, 30, TimeUnit.DAYS);

        String limitKey = SHARE_LIMIT_PREFIX + userId + ":" + LocalDate.now();
        redisTemplate.opsForValue().increment(limitKey, 1);
        redisTemplate.expire(limitKey, 24, TimeUnit.HOURS);

        String userResourceKey = "user_resource_share:" + userId + ":" +
                request.getResourceType() + ":" + request.getResourceId();
        redisTemplate.opsForValue().increment(userResourceKey, 1);
        redisTemplate.expire(userResourceKey, 30, TimeUnit.DAYS);

        return shareId;
    }

    private void updateUserShareStats(Long userId, String resourceType) {
        String today = LocalDate.now().toString();
        String statsKey = "share_user_stats:" + userId + ":" + today;
        redisTemplate.opsForHash().increment(statsKey, resourceType, 1);
        redisTemplate.expire(statsKey, 7, TimeUnit.DAYS);
    }

    private String generatePreviewUrl(ResourceInfo resourceInfo) {
        switch (resourceInfo.getType()) {
            case "post": return "/posts/" + resourceInfo.getId();
            case "song": return "/songs/" + resourceInfo.getId();
            case "event": return "/events/" + resourceInfo.getId();
            case "topic": return "/topics/" + resourceInfo.getId();
            case "product": return "/products/" + resourceInfo.getId();
            case "playlist": return "/playlist/" + resourceInfo.getId();
            default: return "/";
        }
    }

    private Map<String, Object> generatePreviewData(ResourceInfo resourceInfo, String audioUrl) {
        Map<String, Object> previewData = new HashMap<>();
        previewData.put("title", resourceInfo.getTitle());
        previewData.put("type", resourceInfo.getType());
        previewData.put("coverUrl", resourceInfo.getCoverUrl());
        previewData.put("description", truncate(resourceInfo.getContent(), 100));

        switch (resourceInfo.getType()) {
            case "song":
                previewData.put("artist", resourceInfo.getArtist());
                previewData.put("duration", resourceInfo.getDuration());
                previewData.put("audioUrl", audioUrl != null ? audioUrl : resourceInfo.getAudioUrl());
                break;
            case "event":
                previewData.put("location", resourceInfo.getLocation());
                previewData.put("startTime", resourceInfo.getStartTime());
                break;
            case "topic":
                previewData.put("tag", resourceInfo.getTag());
                previewData.put("postCount", resourceInfo.getPostCount());
                break;
            case "product":
                previewData.put("price", resourceInfo.getPrice());
                previewData.put("authorId", resourceInfo.getAuthorId());
                previewData.put("authorName", resourceInfo.getAuthorName());
                break;
            case "playlist":
                if (resourceInfo.getExtraInfo() != null && resourceInfo.getExtraInfo().containsKey("songCount")) {
                    previewData.put("songCount", resourceInfo.getExtraInfo().get("songCount"));
                } else {
                    previewData.put("songCount", 0);
                }
                break;
        }
        return previewData;
    }

    private String generateShareUrl(ResourceInfo resourceInfo) {
        return "https://yourdomain.com/share/" + resourceInfo.getType() + "/" + resourceInfo.getId();
    }

    private boolean applyFilters(Map<Object, Object> record,
                                 String resourceType, String shareMode,
                                 String startDate, String endDate) {
        if (resourceType != null && !resourceType.isEmpty()) {
            if (record.get("resourceType") == null) return false;
            String recordType = record.get("resourceType").toString();
            if (!resourceType.equals(recordType)) return false;
        }
        if (shareMode != null && !shareMode.isEmpty()) {
            if (record.get("shareType") == null) return false;
            String recordShareType = record.get("shareType").toString();
            if (!shareMode.equals(recordShareType)) return false;
        }
        if (startDate != null && endDate != null) {
            try {
                if (record.get("timestamp") == null) return false;
                String timestampStr = record.get("timestamp").toString();
                long timestamp = Long.parseLong(timestampStr);
                LocalDate shareDate = new Date(timestamp).toInstant()
                        .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                LocalDate start = LocalDate.parse(startDate);
                LocalDate end = LocalDate.parse(endDate);
                if (shareDate.isBefore(start) || shareDate.isAfter(end)) return false;
            } catch (Exception e) {
                return false;
            }
        }
        return true;
    }

    private Map<String, Object> convertRecordToHistoryItem(String key, Map<Object, Object> record) {
        Map<String, Object> item = new HashMap<>();
        String[] keyParts = key.split(":");
        if (keyParts.length >= 5) {
            item.put("shareId", keyParts[4]);
        } else {
            item.put("shareId", key);
        }
        item.put("resourceType", record.get("resourceType"));
        item.put("resourceId", record.get("resourceId"));
        item.put("resourceTitle", record.get("resourceTitle"));
        item.put("shareType", record.get("shareType"));
        item.put("targetUserId", record.get("targetUserId"));
        item.put("groupId", record.get("groupId"));
        item.put("chatMessage", record.get("chatMessage"));
        item.put("timestamp", record.get("timestamp"));
        item.put("previewUrl", record.get("previewUrl"));
        String previewDataJson = (String) record.get("previewData");
        if (previewDataJson != null) {
            try {
                Map<String, Object> previewData = objectMapper.readValue(previewDataJson, Map.class);
                item.put("previewData", previewData);
            } catch (Exception e) {
                logger.error("解析 previewData 失败", e);
            }
        }
        return item;
    }

    private LocalDate calculateStartDate(LocalDate today, String period) {
        if (period == null) return today.minusYears(100);
        switch (period) {
            case "today": return today;
            case "yesterday": return today.minusDays(1);
            case "week": return today.minusWeeks(1);
            case "month": return today.minusMonths(1);
            case "quarter": return today.minusMonths(3);
            case "year": return today.minusYears(1);
            default: return today.minusYears(100);
        }
    }

    private List<Map<String, Object>> getHotResourcesForUser(Long userId, int limit) {
        List<Map<String, Object>> hotResources = new ArrayList<>();
        return hotResources;
    }

    private Map<String, Object> getUserInfo(Long userId) {
        try {
            User user = userRepository.findById(userId).orElse(null);
            if (user != null) {
                Map<String, Object> info = new HashMap<>();
                info.put("userId", user.getId());
                info.put("username", user.getUsername());
                info.put("avatar", user.getAvatarUrl());
                return info;
            }
        } catch (Exception e) {
            // ignore
        }
        return null;
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength) + "...";
    }
}