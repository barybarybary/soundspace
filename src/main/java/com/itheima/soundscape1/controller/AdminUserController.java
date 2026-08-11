package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理员操作用户的控制器（封禁、解封等）
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    @Autowired
    private UserService userService;

    /**
     * 封禁用户
     * @param userId 被封禁的用户ID
     * @param request 包含封禁原因和封禁天数
     * @param adminId 当前管理员ID（从请求头获取）
     */
    @PostMapping("/{userId}/ban")
    public ResponseEntity<?> banUser(
            @PathVariable Long userId,
            @RequestBody Map<String, Object> request,
            @RequestHeader("userid") Long adminId) {

        System.out.println("📥 [管理员封禁] 收到封禁请求");
        System.out.println("   管理员ID: " + adminId);
        System.out.println("   被封禁用户ID: " + userId);

        try {
            String reason = (String) request.get("reason");
            Integer banDays = request.get("banDays") != null ? (Integer) request.get("banDays") : null;

            if (reason == null || reason.trim().isEmpty()) {
                return createErrorResponse(400, "封禁原因不能为空");
            }

            userService.banUser(userId, adminId, reason, banDays);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "用户封禁成功");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return createErrorResponse(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return createErrorResponse(500, "封禁失败：" + e.getMessage());
        }
    }

    /**
     * 解封用户
     * @param userId 被解封的用户ID
     * @param adminId 当前管理员ID（从请求头获取）
     */
    @PostMapping("/{userId}/unban")
    public ResponseEntity<?> unbanUser(
            @PathVariable Long userId,
            @RequestHeader("userid") Long adminId) {

        System.out.println("📥 [管理员解封] 收到解封请求");
        System.out.println("   管理员ID: " + adminId);
        System.out.println("   被解封用户ID: " + userId);

        try {
            userService.unbanUser(userId, adminId, "管理员手动解封");

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("code", 200);
            response.put("message", "用户解封成功");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return createErrorResponse(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return createErrorResponse(500, "解封失败：" + e.getMessage());
        }
    }

    private ResponseEntity<?> createErrorResponse(int code, String message) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("success", false);
        errorResponse.put("code", code);
        errorResponse.put("message", message);
        errorResponse.put("data", null);
        return ResponseEntity.status(code >= 500 ? 500 : code).body(errorResponse);
    }
}