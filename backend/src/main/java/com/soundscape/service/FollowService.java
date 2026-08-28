// file name: FollowService.java
package com.soundscape.service;

import com.soundscape.entry.Follow;
import com.soundscape.entry.User;
import com.soundscape.entry.Topic;
import com.soundscape.entry.Event;
import com.soundscape.repository.FollowRepository;
import com.soundscape.repository.UserRepository;
import com.soundscape.repository.TopicRepository;
import com.soundscape.repository.EventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class FollowService {
    private static final Logger logger = LoggerFactory.getLogger(FollowService.class);

    @Autowired
    private FollowRepository followRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private NotificationService notificationService;

    // 新增：商家关注方法
    @Transactional
    public Map<String, Object> followBusiness(Long followerId, Long businessId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 验证用户是否存在
            Optional<User> followerOptional = userRepository.findById(followerId);
            if (followerOptional.isEmpty()) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 2. 检查是否已经关注（使用 targetType="business"）
            if (followRepository.existsByFollowerIdAndTargetIdAndTargetType(followerId, businessId, "business")) {
                result.put("success", false);
                result.put("message", "您已经关注了该商家");
                return result;
            }

            // 3. 创建关注记录
            Follow follow = new Follow();
            follow.setFollowerId(followerId);
            follow.setTargetId(businessId);
            follow.setTargetType("business");
            followRepository.save(follow);

            logger.info("用户 {} 成功关注商家 {}", followerId, businessId);

            result.put("success", true);
            result.put("message", "关注商家成功");
            result.put("followId", follow.getId());
            result.put("followTime", follow.getCreated());

            return result;

        } catch (Exception e) {
            logger.error("关注商家失败，用户ID：{}，商家ID：{}，错误：{}",
                    followerId, businessId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "关注商家失败：" + e.getMessage());
            return result;
        }
    }

    // 新增：取消关注商家
    @Transactional
    public Map<String, Object> unfollowBusiness(Long followerId, Long businessId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 检查关注关系是否存在
            if (!followRepository.existsByFollowerIdAndTargetIdAndTargetType(followerId, businessId, "business")) {
                result.put("success", false);
                result.put("message", "您未关注该商家");
                return result;
            }

            // 2. 删除关注记录
            followRepository.deleteByFollowerIdAndTargetIdAndTargetType(followerId, businessId, "business");

            logger.info("用户 {} 成功取消关注商家 {}", followerId, businessId);

            result.put("success", true);
            result.put("message", "取消关注商家成功");

            return result;

        } catch (Exception e) {
            logger.error("取消关注商家失败，用户ID：{}，商家ID：{}，错误：{}",
                    followerId, businessId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "取消关注商家失败：" + e.getMessage());
            return result;
        }
    }

    // 新增：检查是否关注商家
    public Map<String, Object> checkFollowingBusiness(Long followerId, Long businessId) {
        Map<String, Object> result = new HashMap<>();

        try {
            boolean isFollowing = followRepository.existsByFollowerIdAndTargetIdAndTargetType(
                    followerId, businessId, "business");

            result.put("success", true);
            result.put("isFollowing", isFollowing);
            result.put("followerId", followerId);
            result.put("businessId", businessId);

            return result;

        } catch (Exception e) {
            logger.error("检查关注商家状态失败，用户ID：{}，商家ID：{}，错误：{}",
                    followerId, businessId, e.getMessage());
            result.put("success", false);
            result.put("message", "检查关注商家状态失败");
            return result;
        }
    }

    /**
     * 关注用户
     */
    @Transactional
    public Map<String, Object> followUser(Long followerId, Long followingId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 验证用户是否存在
            Optional<User> followerOptional = userRepository.findById(followerId);
            Optional<User> followingOptional = userRepository.findById(followingId);

            if (followerOptional.isEmpty() || followingOptional.isEmpty()) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 2. 不能关注自己
            if (followerId.equals(followingId)) {
                result.put("success", false);
                result.put("message", "不能关注自己");
                return result;
            }

            // 3. 检查是否已经关注（使用 targetType="user"）
            if (followRepository.existsByFollowerIdAndTargetIdAndTargetType(followerId, followingId, "user")) {
                result.put("success", false);
                result.put("message", "您已经关注了该用户");
                return result;
            }

            // 4. 创建关注记录（使用 targetType="user"）
            Follow follow = new Follow();
            follow.setFollowerId(followerId);
            follow.setTargetId(followingId);
            follow.setTargetType("user");
            followRepository.save(follow);

            // 5. 检查是否互相关注
            boolean isMutual = followRepository.existsByFollowerIdAndTargetIdAndTargetType(followingId, followerId, "user");

            logger.info("用户 {} 成功关注用户 {}", followerId, followingId);

            // ---------- 互动通知 ----------
            if (!followerId.equals(followingId)) { // 排除自己关注自己
                try {
                    notificationService.createNotification(
                            followingId,
                            "新粉丝",
                            "用户 " + getUserName(followerId) + " 关注了你",
                            "interaction",
                            "/profile/" + followerId
                    );
                } catch (Exception e) {
                    logger.error("发送关注通知失败", e);
                }
            }
            // ---------- 通知结束 ----------

            result.put("success", true);
            result.put("message", "关注成功");
            result.put("followId", follow.getId());
            result.put("isMutual", isMutual);
            result.put("followTime", follow.getCreated());

            return result;

        } catch (Exception e) {
            logger.error("关注用户失败，关注者ID：{}，被关注者ID：{}，错误：{}",
                    followerId, followingId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "关注失败：" + e.getMessage());
            return result;
        }
    }

    /**
     * 取消关注用户
     */
    @Transactional
    public Map<String, Object> unfollowUser(Long followerId, Long followingId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 检查关注关系是否存在（使用 targetType="user"）
            if (!followRepository.existsByFollowerIdAndTargetIdAndTargetType(followerId, followingId, "user")) {
                result.put("success", false);
                result.put("message", "您未关注该用户");
                return result;
            }

            // 2. 删除关注记录（使用 targetType="user"）
            followRepository.deleteByFollowerIdAndTargetIdAndTargetType(followerId, followingId, "user");

            logger.info("用户 {} 成功取消关注用户 {}", followerId, followingId);

            result.put("success", true);
            result.put("message", "取消关注成功");

            return result;

        } catch (Exception e) {
            logger.error("取消关注失败，关注者ID：{}，被关注者ID：{}，错误：{}",
                    followerId, followingId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "取消关注失败：" + e.getMessage());
            return result;
        }
    }

    /**
     * 检查是否已关注用户（并检查是否互关）
     */
    public Map<String, Object> checkFollowing(Long followerId, Long followingId) {
        Map<String, Object> result = new HashMap<>();

        try {
            boolean isFollowing = followRepository.existsByFollowerIdAndTargetIdAndTargetType(followerId, followingId, "user");
            boolean isMutual = false;

            if (isFollowing) {
                // 如果已关注，检查是否互相关注
                isMutual = followRepository.existsByFollowerIdAndTargetIdAndTargetType(followingId, followerId, "user");
            }

            result.put("success", true);
            result.put("isFollowing", isFollowing);
            result.put("isMutual", isMutual);
            result.put("followerId", followerId);
            result.put("followingId", followingId);

            return result;

        } catch (Exception e) {
            logger.error("检查关注状态失败，关注者ID：{}，被关注者ID：{}，错误：{}",
                    followerId, followingId, e.getMessage());
            result.put("success", false);
            result.put("message", "检查关注状态失败");
            return result;
        }
    }

    // 修改：getFollowingList 方法（只获取关注用户的列表）
    public Map<String, Object> getFollowingList(Long userId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 验证用户是否存在
            if (!userRepository.existsById(userId)) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 获取关注记录（只获取targetType="user"的记录）
            List<Follow> follows = followRepository.findByFollowerIdAndTargetType(userId, "user");

            // 批量加载被关注用户 + 批量互关检查（修复 N+1）
            List<Long> targetIds = follows.stream().map(Follow::getTargetId).distinct().collect(Collectors.toList());
            Map<Long, User> userMap = targetIds.isEmpty() ? new HashMap<>()
                    : userRepository.findAllById(targetIds).stream()
                            .collect(Collectors.toMap(User::getId, u -> u));
            Set<Long> mutualIds = new HashSet<>(targetIds.isEmpty() ? List.of()
                    : followRepository.findFollowerIdsFollowingUser(userId, targetIds));

            // 构建返回数据
            List<Map<String, Object>> followingList = new ArrayList<>();

            for (Follow follow : follows) {
                Map<String, Object> userInfo = new HashMap<>();

                // 获取被关注者信息
                User user = userMap.get(follow.getTargetId());
                if (user != null) {
                    userInfo.put("id", user.getId());
                    userInfo.put("username", user.getUsername());
                    userInfo.put("avatarUrl", userService.ensureUserHasAvatar(user).getAvatarUrl());
                    userInfo.put("userType", user.getUserType());
                    userInfo.put("email", user.getEmail());

                    userInfo.put("isMutual", mutualIds.contains(user.getId()));
                }

                userInfo.put("followTime", follow.getCreated());
                followingList.add(userInfo);
            }

            long followingCount = followRepository.countByFollowerIdAndTargetType(userId, "user");

            result.put("success", true);
            result.put("followingList", followingList);
            result.put("followingCount", followingCount);

            return result;

        } catch (Exception e) {
            logger.error("获取关注列表失败，用户ID：{}，错误：{}", userId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "获取关注列表失败：" + e.getMessage());
            return result;
        }
    }

    // 修改：getFollowerList 方法（只获取用户的粉丝列表）
    public Map<String, Object> getFollowerList(Long userId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 验证用户是否存在
            if (!userRepository.existsById(userId)) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 获取粉丝记录（只获取targetType="user"的记录）
            List<Follow> followers = followRepository.findByTargetIdAndTargetType(userId, "user");

            // 批量加载粉丝用户 + 批量互关检查（修复 N+1）
            List<Long> followerIds = followers.stream().map(Follow::getFollowerId).distinct().collect(Collectors.toList());
            Map<Long, User> userMap = followerIds.isEmpty() ? new HashMap<>()
                    : userRepository.findAllById(followerIds).stream()
                            .collect(Collectors.toMap(User::getId, u -> u));
            Set<Long> followedByMe = new HashSet<>(followerIds.isEmpty() ? List.of()
                    : followRepository.findTargetIdsFollowedByUser(userId, followerIds));

            // 构建返回数据
            List<Map<String, Object>> followerList = new ArrayList<>();

            for (Follow follow : followers) {
                Map<String, Object> userInfo = new HashMap<>();

                // 获取粉丝信息
                User user = userMap.get(follow.getFollowerId());
                if (user != null) {
                    userInfo.put("id", user.getId());
                    userInfo.put("username", user.getUsername());
                    userInfo.put("avatarUrl", userService.ensureUserHasAvatar(user).getAvatarUrl());
                    userInfo.put("userType", user.getUserType());
                    userInfo.put("email", user.getEmail());

                    userInfo.put("isMutual", followedByMe.contains(user.getId()));
                }

                userInfo.put("followTime", follow.getCreated());
                followerList.add(userInfo);
            }

            long followerCount = followRepository.countByTargetIdAndTargetType(userId, "user");

            result.put("success", true);
            result.put("followerList", followerList);
            result.put("followerCount", followerCount);

            return result;

        } catch (Exception e) {
            logger.error("获取粉丝列表失败，用户ID：{}，错误：{}", userId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "获取粉丝列表失败：" + e.getMessage());
            return result;
        }
    }

    // 新增：获取用户关注的商家列表
    public Map<String, Object> getFollowingBusinessList(Long userId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 验证用户是否存在
            if (!userRepository.existsById(userId)) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 获取关注商家的记录
            List<Follow> follows = followRepository.findByFollowerIdAndTargetType(userId, "business");

            // 构建返回数据
            List<Map<String, Object>> businessList = new ArrayList<>();

            for (Follow follow : follows) {
                Map<String, Object> businessInfo = new HashMap<>();
                businessInfo.put("businessId", follow.getTargetId());
                businessInfo.put("followTime", follow.getCreated());
                businessList.add(businessInfo);
            }

            long followingCount = followRepository.countByFollowerIdAndTargetType(userId, "business");

            result.put("success", true);
            result.put("businessList", businessList);
            result.put("followingCount", followingCount);

            return result;

        } catch (Exception e) {
            logger.error("获取关注商家列表失败，用户ID：{}，错误：{}", userId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "获取关注商家列表失败：" + e.getMessage());
            return result;
        }
    }

    // 新增：关注话题
    @Transactional
    public Map<String, Object> followTopic(Long userId, Long topicId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 验证用户是否存在
            Optional<User> userOptional = userRepository.findById(userId);
            if (userOptional.isEmpty()) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 2. 验证话题是否存在
            Optional<Topic> topicOptional = topicRepository.findById(topicId);
            if (topicOptional.isEmpty()) {
                result.put("success", false);
                result.put("message", "话题不存在");
                return result;
            }

            // 3. 检查是否已经关注
            if (followRepository.existsByFollowerIdAndTargetIdAndTargetType(userId, topicId, "topic")) {
                result.put("success", false);
                result.put("message", "您已经关注了该话题");
                return result;
            }

            // 4. 创建关注记录
            Follow follow = new Follow();
            follow.setFollowerId(userId);
            follow.setTargetId(topicId);
            follow.setTargetType("topic");
            followRepository.save(follow);

            logger.info("用户 {} 成功关注话题 {}", userId, topicId);

            result.put("success", true);
            result.put("message", "关注话题成功");
            result.put("followId", follow.getId());
            result.put("followTime", follow.getCreated());

            return result;

        } catch (Exception e) {
            logger.error("关注话题失败，用户ID：{}，话题ID：{}，错误：{}",
                    userId, topicId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "关注话题失败：" + e.getMessage());
            return result;
        }
    }

    // 新增：取消关注话题
    @Transactional
    public Map<String, Object> unfollowTopic(Long userId, Long topicId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 检查关注关系是否存在
            if (!followRepository.existsByFollowerIdAndTargetIdAndTargetType(userId, topicId, "topic")) {
                result.put("success", false);
                result.put("message", "您未关注该话题");
                return result;
            }

            // 2. 删除关注记录
            followRepository.deleteByFollowerIdAndTargetIdAndTargetType(userId, topicId, "topic");

            logger.info("用户 {} 成功取消关注话题 {}", userId, topicId);

            result.put("success", true);
            result.put("message", "取消关注话题成功");

            return result;

        } catch (Exception e) {
            logger.error("取消关注话题失败，用户ID：{}，话题ID：{}，错误：{}",
                    userId, topicId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "取消关注话题失败：" + e.getMessage());
            return result;
        }
    }

    // 新增：检查是否已关注话题
    public Map<String, Object> checkTopicFollowing(Long userId, Long topicId) {
        Map<String, Object> result = new HashMap<>();

        try {
            boolean isFollowing = followRepository.existsByFollowerIdAndTargetIdAndTargetType(
                    userId, topicId, "topic");

            result.put("success", true);
            result.put("isFollowing", isFollowing);
            result.put("userId", userId);
            result.put("topicId", topicId);

            return result;

        } catch (Exception e) {
            logger.error("检查话题关注状态失败，用户ID：{}，话题ID：{}，错误：{}",
                    userId, topicId, e.getMessage());
            result.put("success", false);
            result.put("message", "检查话题关注状态失败");
            return result;
        }
    }

    // 新增：获取用户关注的话题列表
    public Map<String, Object> getFollowingTopics(Long userId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 验证用户是否存在
            if (!userRepository.existsById(userId)) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 获取话题关注记录
            List<Follow> follows = followRepository.findByFollowerIdAndTargetType(userId, "topic");

            // 批量加载话题（修复 N+1）
            List<Long> topicIds = follows.stream().map(Follow::getTargetId).distinct().collect(Collectors.toList());
            Map<Long, Topic> topicMap = topicIds.isEmpty() ? new HashMap<>()
                    : topicRepository.findAllById(topicIds).stream()
                            .collect(Collectors.toMap(Topic::getId, t -> t));

            // 构建返回数据
            List<Map<String, Object>> topicList = new ArrayList<>();

            for (Follow follow : follows) {
                Map<String, Object> topicInfo = new HashMap<>();
                topicInfo.put("topicId", follow.getTargetId());
                topicInfo.put("followTime", follow.getCreated());

                // 获取话题详情
                Topic topic = topicMap.get(follow.getTargetId());
                if (topic != null) {
                    topicInfo.put("title", topic.getTitle());
                    topicInfo.put("description", topic.getDescription());
                    topicInfo.put("coverImage", topic.getCoverImage());
                    topicInfo.put("viewCount", topic.getViewCount());
                    topicInfo.put("discussionCount", topic.getDiscussionCount());
                    topicInfo.put("participantCount", topic.getParticipantCount());
                    topicInfo.put("tags", topic.getTags());
                    topicInfo.put("isHot", topic.getIsHot());
                    topicInfo.put("isNew", topic.getIsNew());
                }

                topicList.add(topicInfo);
            }

            long followingCount = followRepository.countByFollowerIdAndTargetType(userId, "topic");

            result.put("success", true);
            result.put("topicList", topicList);
            result.put("followingCount", followingCount);

            return result;

        } catch (Exception e) {
            logger.error("获取关注话题列表失败，用户ID：{}，错误：{}", userId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "获取关注话题列表失败：" + e.getMessage());
            return result;
        }
    }

    // 新增：关注活动
    @Transactional
    public Map<String, Object> followEvent(Long userId, Long eventId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 验证用户是否存在
            Optional<User> userOptional = userRepository.findById(userId);
            if (userOptional.isEmpty()) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 2. 验证活动是否存在
            Optional<Event> eventOptional = eventRepository.findById(eventId);
            if (eventOptional.isEmpty()) {
                result.put("success", false);
                result.put("message", "活动不存在");
                return result;
            }

            // 3. 检查是否已经关注
            if (followRepository.existsByFollowerIdAndTargetIdAndTargetType(userId, eventId, "event")) {
                result.put("success", false);
                result.put("message", "您已经关注了该活动");
                return result;
            }

            // 4. 创建关注记录
            Follow follow = new Follow();
            follow.setFollowerId(userId);
            follow.setTargetId(eventId);
            follow.setTargetType("event");
            followRepository.save(follow);

            logger.info("用户 {} 成功关注活动 {}", userId, eventId);

            result.put("success", true);
            result.put("message", "关注活动成功");
            result.put("followId", follow.getId());
            result.put("followTime", follow.getCreated());

            return result;

        } catch (Exception e) {
            logger.error("关注活动失败，用户ID：{}，活动ID：{}，错误：{}",
                    userId, eventId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "关注活动失败：" + e.getMessage());
            return result;
        }
    }

    // 新增：取消关注活动
    @Transactional
    public Map<String, Object> unfollowEvent(Long userId, Long eventId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 检查关注关系是否存在
            if (!followRepository.existsByFollowerIdAndTargetIdAndTargetType(userId, eventId, "event")) {
                result.put("success", false);
                result.put("message", "您未关注该活动");
                return result;
            }

            // 2. 删除关注记录
            followRepository.deleteByFollowerIdAndTargetIdAndTargetType(userId, eventId, "event");

            logger.info("用户 {} 成功取消关注活动 {}", userId, eventId);

            result.put("success", true);
            result.put("message", "取消关注活动成功");

            return result;

        } catch (Exception e) {
            logger.error("取消关注活动失败，用户ID：{}，活动ID：{}，错误：{}",
                    userId, eventId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "取消关注活动失败：" + e.getMessage());
            return result;
        }
    }

    // 新增：检查是否已关注活动
    public Map<String, Object> checkEventFollowing(Long userId, Long eventId) {
        Map<String, Object> result = new HashMap<>();

        try {
            boolean isFollowing = followRepository.existsByFollowerIdAndTargetIdAndTargetType(
                    userId, eventId, "event");

            result.put("success", true);
            result.put("isFollowing", isFollowing);
            result.put("userId", userId);
            result.put("eventId", eventId);

            return result;

        } catch (Exception e) {
            logger.error("检查活动关注状态失败，用户ID：{}，活动ID：{}，错误：{}",
                    userId, eventId, e.getMessage());
            result.put("success", false);
            result.put("message", "检查活动关注状态失败");
            return result;
        }
    }

    // 新增：获取用户关注的活动列表
    public Map<String, Object> getFollowingEvents(Long userId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 验证用户是否存在
            if (!userRepository.existsById(userId)) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 获取活动关注记录
            List<Follow> follows = followRepository.findByFollowerIdAndTargetType(userId, "event");

            // 批量加载活动（修复 N+1）
            List<Long> eventIds = follows.stream().map(Follow::getTargetId).distinct().collect(Collectors.toList());
            Map<Long, Event> eventMap = eventIds.isEmpty() ? new HashMap<>()
                    : eventRepository.findAllById(eventIds).stream()
                            .collect(Collectors.toMap(Event::getId, e -> e));

            // 构建返回数据
            List<Map<String, Object>> eventList = new ArrayList<>();

            for (Follow follow : follows) {
                Map<String, Object> eventInfo = new HashMap<>();
                eventInfo.put("eventId", follow.getTargetId());
                eventInfo.put("followTime", follow.getCreated());

                // 获取活动详情
                Event event = eventMap.get(follow.getTargetId());
                if (event != null) {
                    eventInfo.put("title", event.getTitle());
                    eventInfo.put("artist", event.getArtist());
                    eventInfo.put("type", event.getType());
                    eventInfo.put("description", event.getDescription());
                    eventInfo.put("coverImage", event.getCoverImage());
                    eventInfo.put("date", event.getDate());
                    eventInfo.put("venue", event.getVenue());
                    eventInfo.put("address", event.getAddress());
                    eventInfo.put("city", event.getCity());
                    eventInfo.put("minPrice", event.getMinPrice());
                    eventInfo.put("maxPrice", event.getMaxPrice());
                    eventInfo.put("isFree", event.getIsFree());
                    eventInfo.put("status", event.getStatus());
                    eventInfo.put("interestedCount", event.getInterestedCount());
                    eventInfo.put("commentCount", event.getCommentCount());
                }

                eventList.add(eventInfo);
            }

            long followingCount = followRepository.countByFollowerIdAndTargetType(userId, "event");

            result.put("success", true);
            result.put("eventList", eventList);
            result.put("followingCount", followingCount);

            return result;

        } catch (Exception e) {
            logger.error("获取关注活动列表失败，用户ID：{}，错误：{}", userId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "获取关注活动列表失败：" + e.getMessage());
            return result;
        }
    }

    /**
     * 获取关注统计信息（包括所有类型）
     */
    public Map<String, Object> getFollowStats(Long userId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 验证用户是否存在
            Optional<User> userOptional = userRepository.findById(userId);
            if (userOptional.isEmpty()) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }

            // 获取各种类型的关注数量
            long followingUserCount = followRepository.countByFollowerIdAndTargetType(userId, "user");
            long followingMusicianCount = followRepository.countByFollowerIdAndTargetType(userId, "musician");
            long followingBusinessCount = followRepository.countByFollowerIdAndTargetType(userId, "business");
            long followingTopicCount = followRepository.countByFollowerIdAndTargetType(userId, "topic");
            long followingEventCount = followRepository.countByFollowerIdAndTargetType(userId, "event");

            // 获取各种类型的粉丝数量
            long followerUserCount = followRepository.countByTargetIdAndTargetType(userId, "user");

            result.put("success", true);
            result.put("userId", userId);
            result.put("username", userOptional.get().getUsername());

            // 关注统计
            result.put("followingUserCount", followingUserCount);
            result.put("followingMusicianCount", followingMusicianCount);
            result.put("followingBusinessCount", followingBusinessCount);
            result.put("followingTopicCount", followingTopicCount);
            result.put("followingEventCount", followingEventCount);

            long followingTotal = followingUserCount + followingMusicianCount +
                    followingBusinessCount + followingTopicCount +
                    followingEventCount;
            result.put("followingTotalCount", followingTotal);

            // 粉丝统计
            result.put("followerUserCount", followerUserCount);
            result.put("followerTotalCount", followerUserCount);

            return result;

        } catch (Exception e) {
            logger.error("获取关注统计失败，用户ID：{}，错误：{}", userId, e.getMessage());
            result.put("success", false);
            result.put("message", "获取统计信息失败");
            return result;
        }
    }

    /**
     * 获取用户名（辅助方法）
     */
    private String getUserName(Long userId) {
        return userRepository.findById(userId)
                .map(User::getUsername)
                .orElse("未知用户");
    }
}