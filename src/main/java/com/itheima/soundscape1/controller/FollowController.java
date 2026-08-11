// file name: FollowController.java
package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.service.FollowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/follow")
public class FollowController {
    private static final Logger logger = LoggerFactory.getLogger(FollowController.class);

    @Autowired
    private FollowService followService;

    /**
     * 关注用户
     */
    @PostMapping("/follow")
    public ResponseEntity<Map<String, Object>> followUser(
            @RequestParam Long followerId,
            @RequestParam Long followingId) {

        logger.info("收到关注请求，关注者ID：{}，被关注者ID：{}", followerId, followingId);

        Map<String, Object> result = followService.followUser(followerId, followingId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 取消关注用户
     */
    @PostMapping("/unfollow")
    public ResponseEntity<Map<String, Object>> unfollowUser(
            @RequestParam Long followerId,
            @RequestParam Long followingId) {

        logger.info("收到取消关注请求，关注者ID：{}，被关注者ID：{}", followerId, followingId);

        Map<String, Object> result = followService.unfollowUser(followerId, followingId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 检查是否已关注用户（包含是否互关）
     */
    @GetMapping("/check")
    public ResponseEntity<Map<String, Object>> checkFollowing(
            @RequestParam Long followerId,
            @RequestParam Long followingId) {

        logger.info("检查关注状态，关注者ID：{}，被关注者ID：{}", followerId, followingId);

        Map<String, Object> result = followService.checkFollowing(followerId, followingId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 关注商家
     */
    @PostMapping("/business/follow")
    public ResponseEntity<Map<String, Object>> followBusiness(
            @RequestParam Long followerId,
            @RequestParam Long businessId) {

        logger.info("收到关注商家请求，关注者ID：{}，商家ID：{}", followerId, businessId);

        Map<String, Object> result = followService.followBusiness(followerId, businessId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 取消关注商家
     */
    @PostMapping("/business/unfollow")
    public ResponseEntity<Map<String, Object>> unfollowBusiness(
            @RequestParam Long followerId,
            @RequestParam Long businessId) {

        logger.info("收到取消关注商家请求，关注者ID：{}，商家ID：{}", followerId, businessId);

        Map<String, Object> result = followService.unfollowBusiness(followerId, businessId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 检查是否已关注商家
     */
    @GetMapping("/business/check")
    public ResponseEntity<Map<String, Object>> checkFollowingBusiness(
            @RequestParam Long followerId,
            @RequestParam Long businessId) {

        logger.info("检查关注商家状态，关注者ID：{}，商家ID：{}", followerId, businessId);

        Map<String, Object> result = followService.checkFollowingBusiness(followerId, businessId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 获取用户的关注列表（我关注的人）
     */
    @GetMapping("/following")
    public ResponseEntity<Map<String, Object>> getFollowingList(
            @RequestParam Long userId) {

        logger.info("获取关注列表，用户ID：{}", userId);

        Map<String, Object> result = followService.getFollowingList(userId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 获取用户关注的商家列表
     */
    @GetMapping("/business/following")
    public ResponseEntity<Map<String, Object>> getFollowingBusinessList(
            @RequestParam Long userId) {

        logger.info("获取关注商家列表，用户ID：{}", userId);

        Map<String, Object> result = followService.getFollowingBusinessList(userId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 获取用户的粉丝列表（关注我的人）
     */
    @GetMapping("/followers")
    public ResponseEntity<Map<String, Object>> getFollowerList(
            @RequestParam Long userId) {

        logger.info("获取粉丝列表，用户ID：{}", userId);

        Map<String, Object> result = followService.getFollowerList(userId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 获取关注统计信息（所有类型）
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getFollowStats(
            @RequestParam Long userId) {

        logger.info("获取关注统计，用户ID：{}", userId);

        Map<String, Object> result = followService.getFollowStats(userId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 关注话题
     */
    @PostMapping("/topic/follow")
    public ResponseEntity<Map<String, Object>> followTopic(
            @RequestParam Long userId,
            @RequestParam Long topicId) {

        logger.info("收到关注话题请求，用户ID：{}，话题ID：{}", userId, topicId);

        Map<String, Object> result = followService.followTopic(userId, topicId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 取消关注话题
     */
    @PostMapping("/topic/unfollow")
    public ResponseEntity<Map<String, Object>> unfollowTopic(
            @RequestParam Long userId,
            @RequestParam Long topicId) {

        logger.info("收到取消关注话题请求，用户ID：{}，话题ID：{}", userId, topicId);

        Map<String, Object> result = followService.unfollowTopic(userId, topicId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 检查是否已关注话题
     */
    @GetMapping("/topic/check")
    public ResponseEntity<Map<String, Object>> checkTopicFollowing(
            @RequestParam Long userId,
            @RequestParam Long topicId) {

        logger.info("检查话题关注状态，用户ID：{}，话题ID：{}", userId, topicId);

        Map<String, Object> result = followService.checkTopicFollowing(userId, topicId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 获取用户关注的话题列表
     */
    @GetMapping("/topic/following")
    public ResponseEntity<Map<String, Object>> getFollowingTopics(
            @RequestParam Long userId) {

        logger.info("获取关注话题列表，用户ID：{}", userId);

        Map<String, Object> result = followService.getFollowingTopics(userId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 关注活动
     */
    @PostMapping("/event/follow")
    public ResponseEntity<Map<String, Object>> followEvent(
            @RequestParam Long userId,
            @RequestParam Long eventId) {

        logger.info("收到关注活动请求，用户ID：{}，活动ID：{}", userId, eventId);

        Map<String, Object> result = followService.followEvent(userId, eventId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 取消关注活动
     */
    @PostMapping("/event/unfollow")
    public ResponseEntity<Map<String, Object>> unfollowEvent(
            @RequestParam Long userId,
            @RequestParam Long eventId) {

        logger.info("收到取消关注活动请求，用户ID：{}，活动ID：{}", userId, eventId);

        Map<String, Object> result = followService.unfollowEvent(userId, eventId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 检查是否已关注活动
     */
    @GetMapping("/event/check")
    public ResponseEntity<Map<String, Object>> checkEventFollowing(
            @RequestParam Long userId,
            @RequestParam Long eventId) {

        logger.info("检查活动关注状态，用户ID：{}，活动ID：{}", userId, eventId);

        Map<String, Object> result = followService.checkEventFollowing(userId, eventId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 获取用户关注的活动列表
     */
    @GetMapping("/event/following")
    public ResponseEntity<Map<String, Object>> getFollowingEvents(
            @RequestParam Long userId) {

        logger.info("获取关注活动列表，用户ID：{}", userId);

        Map<String, Object> result = followService.getFollowingEvents(userId);

        if ((boolean) result.get("success")) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.badRequest().body(result);
        }
    }
}