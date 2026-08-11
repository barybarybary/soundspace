package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.SongAnalyticsDTO;
import com.itheima.soundscape1.service.AnalyticsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    /**
     * 获取歌曲分析数据
     */
    @GetMapping("/song/{songId}")
    public ResponseEntity<?> getSongAnalytics(@PathVariable Long songId, HttpServletRequest request) {
        System.out.println("收到歌曲分析请求，songId=" + songId);

        try {
            Long userId = getUserIdFromRequest(request);
            System.out.println("请求用户ID: " + userId);

            // 检查当前用户是否有权限查看数据分析（简单检查是否是音乐人）
            boolean isMusician = analyticsService.isCurrentUserMusician(userId);
            System.out.println("用户是否是音乐人: " + isMusician);

            if (!isMusician) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("message", "只有音乐人可以查看作品数据分析");
                System.out.println("权限检查失败，用户不是音乐人");
                return ResponseEntity.ok(response);
            }

            // 获取分析数据
            SongAnalyticsDTO analytics = analyticsService.getSongAnalytics(songId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", analytics);

            System.out.println("歌曲分析数据返回成功");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("获取歌曲分析数据异常: " + e.getMessage());
            e.printStackTrace();

            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取数据分析失败: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }

    /**
     * 从请求中获取用户ID
     */
    private Long getUserIdFromRequest(HttpServletRequest request) {
        try {
            // 1. 尝试从header中获取
            String userIdStr = request.getHeader("userid");
            if (userIdStr != null && !userIdStr.trim().isEmpty()) {
                System.out.println("从header获取用户ID: " + userIdStr);
                return Long.parseLong(userIdStr);
            }

            // 2. 尝试从参数中获取
            userIdStr = request.getParameter("userId");
            if (userIdStr != null && !userIdStr.trim().isEmpty()) {
                System.out.println("从参数获取用户ID: " + userIdStr);
                return Long.parseLong(userIdStr);
            }

            // 3. 尝试从session中获取（根据实际认证系统调整）
            Object sessionUserId = request.getSession().getAttribute("userId");
            if (sessionUserId != null) {
                System.out.println("从session获取用户ID: " + sessionUserId);
                return Long.parseLong(sessionUserId.toString());
            }

            // 4. 默认返回1（用于测试）
            System.out.println("未找到用户ID，使用默认值: 1");
            return 1L;

        } catch (NumberFormatException e) {
            System.err.println("用户ID格式错误: " + e.getMessage());
            // 测试时返回默认值
            return 1L;
        } catch (Exception e) {
            System.err.println("获取用户ID失败: " + e.getMessage());
            // 测试时返回默认值
            return 1L;
        }
    }
}