package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.service.DownloadService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/download")
// 已移除 @CrossOrigin 注解，使用全局的 CorsConfig 配置
public class DownloadController {

    @Autowired
    private DownloadService downloadService;

    /**
     * 下载歌曲 - 记录下载次数和下载历史
     */
    @PostMapping("/song")
    public ResponseEntity<Map<String, Object>> downloadSong(
            @RequestBody Map<String, Object> requestBody,
            HttpServletRequest request) {

        try {
            Long songId = Long.valueOf(requestBody.get("songId").toString());
            Long userId = Long.valueOf(requestBody.get("userId").toString());

            return downloadService.downloadSong(songId, userId, request);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "参数错误: " + e.getMessage());
            errorResponse.put("code", 400);
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * 获取用户下载历史
     */
    @GetMapping("/history")
    public ResponseEntity<Map<String, Object>> getDownloadHistory(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        try {
            if (page < 0) page = 0;
            if (size <= 0) size = 20;
            if (size > 100) size = 100;

            Page<Map<String, Object>> history = downloadService.getUserDownloadHistoryWithDetails(userId, page, size);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", history.getContent());
            response.put("total", history.getTotalElements());
            response.put("page", page);
            response.put("size", size);
            response.put("totalPages", history.getTotalPages());
            response.put("code", 200);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "获取下载历史失败: " + e.getMessage());
            errorResponse.put("code", 500);
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 获取用户最近的下载记录
     */
    @GetMapping("/recent/{userId}")
    public ResponseEntity<Map<String, Object>> getRecentDownloads(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "5") int limit) {

        try {
            if (limit <= 0) limit = 5;
            if (limit > 20) limit = 20;

            Page<Map<String, Object>> recent = downloadService.getUserDownloadHistoryWithDetails(userId, 0, limit);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", recent.getContent());
            response.put("total", recent.getTotalElements());
            response.put("limit", limit);
            response.put("code", 200);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "获取最近下载记录失败: " + e.getMessage());
            errorResponse.put("code", 500);
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 检查是否已下载
     */
    @GetMapping("/check")
    public ResponseEntity<Map<String, Object>> checkDownloadStatus(
            @RequestParam Long userId,
            @RequestParam Long songId) {

        try {
            boolean hasDownloaded = downloadService.hasUserDownloadedSong(userId, songId);
            Long userDownloadCount = downloadService.getUserDownloadCount(userId);
            Long songDownloadCount = downloadService.getSongDownloadCount(songId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("hasDownloaded", hasDownloaded);
            response.put("userDownloadCount", userDownloadCount);
            response.put("songDownloadCount", songDownloadCount);
            response.put("userId", userId);
            response.put("songId", songId);
            response.put("code", 200);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "检查下载状态失败: " + e.getMessage());
            errorResponse.put("code", 500);
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 获取用户下载统计
     */
    @GetMapping("/user-stats/{userId}")
    public ResponseEntity<Map<String, Object>> getUserDownloadStats(@PathVariable Long userId) {
        try {
            Map<String, Object> stats = downloadService.getUserDownloadStats(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", stats);
            response.put("code", 200);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "获取用户下载统计失败: " + e.getMessage());
            errorResponse.put("code", 500);
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 删除下载记录
     */
    @DeleteMapping("/record/{recordId}")
    public ResponseEntity<Map<String, Object>> deleteDownloadRecord(
            @PathVariable Long recordId,
            @RequestParam Long userId) {

        try {
            boolean deleted = downloadService.deleteDownloadRecord(recordId, userId);

            Map<String, Object> response = new HashMap<>();
            if (deleted) {
                response.put("success", true);
                response.put("message", "下载记录删除成功");
                response.put("recordId", recordId);
                response.put("code", 200);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "下载记录删除失败");
                response.put("code", 400);
                return ResponseEntity.badRequest().body(response);
            }
        } catch (RuntimeException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            errorResponse.put("code", 403);
            return ResponseEntity.status(403).body(errorResponse);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "删除下载记录失败: " + e.getMessage());
            errorResponse.put("code", 500);
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 清空用户下载记录
     */
    @DeleteMapping("/clear/{userId}")
    public ResponseEntity<Map<String, Object>> clearUserDownloadHistory(@PathVariable Long userId) {
        try {
            long deletedCount = downloadService.clearUserDownloadHistory(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "已清空下载记录");
            response.put("deletedCount", deletedCount);
            response.put("userId", userId);
            response.put("code", 200);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "清空下载记录失败: " + e.getMessage());
            errorResponse.put("code", 500);
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
}