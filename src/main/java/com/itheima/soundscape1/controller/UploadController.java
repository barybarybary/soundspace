package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.entry.Upload;
import com.itheima.soundscape1.entry.Song;
import com.itheima.soundscape1.service.UploadService;
import com.itheima.soundscape1.service.OssService; // 新增导入
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@RestController
@RequestMapping("/api/upload")
public class UploadController {

    @Autowired
    private UploadService uploadService;

    @Autowired
    private OssService ossService; // 新增注入，用于图片上传

    @Value("${aliyun.oss.domain:}")
    private String ossDomain;

    // ========== 原有歌曲上传接口 ==========

    /**
     * 用户上传歌曲
     */
    @PostMapping("/submit")
    public ResponseEntity<?> submitUpload(
            @RequestParam("songName") String songName,
            @RequestParam("artist") String artist,
            @RequestParam("audio") MultipartFile audioFile,
            @RequestParam(value = "cover", required = false) MultipartFile coverFile,
            @RequestParam("userId") Integer userId,
            @RequestParam("userType") String userType) {

        try {
            // 验证文件格式
            if (!isValidAudioFile(audioFile)) {
                return createErrorResponse("不支持的音频格式，支持MP3、WAV、FLAC格式");
            }

            if (coverFile != null && !coverFile.isEmpty() && !isValidImageFile(coverFile)) {
                return createErrorResponse("不支持的图片格式，支持JPG、PNG格式");
            }

            // 验证文件大小
            if (audioFile.getSize() > 100 * 1024 * 1024) { // 100MB
                return createErrorResponse("音频文件大小不能超过100MB");
            }

            if (coverFile != null && coverFile.getSize() > 10 * 1024 * 1024) { // 10MB
                return createErrorResponse("封面图片大小不能超过10MB");
            }

            // 处理上传
            Upload upload = uploadService.processUpload(audioFile, coverFile, songName, artist, userId, userType);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "上传成功，等待管理员审核");
            response.put("data", upload);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            return createErrorResponse(e.getMessage());
        } catch (IOException e) {
            return createErrorResponse("文件上传失败: " + e.getMessage());
        } catch (Exception e) {
            return createErrorResponse("上传处理失败: " + e.getMessage());
        }
    }

    /**
     * 获取待审核列表（管理员用）
     */
    @GetMapping("/pending")
    public ResponseEntity<?> getPendingUploads(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        try {
            Page<Upload> pendingUploads = uploadService.getPendingUploads(page, size);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", pendingUploads.getContent());
            response.put("total", pendingUploads.getTotalElements());
            response.put("page", page);
            response.put("size", size);
            response.put("totalPages", pendingUploads.getTotalPages());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return createErrorResponse("获取待审核列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取所有上传记录（分页，支持按状态筛选）
     */
    @GetMapping("/list")
    public ResponseEntity<?> getAllUploads(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status) {

        try {
            Page<Upload> uploads = uploadService.getAllUploads(page, size, status);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", uploads.getContent());
            response.put("total", uploads.getTotalElements());
            response.put("page", page);
            response.put("size", size);
            response.put("totalPages", uploads.getTotalPages());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return createErrorResponse("获取上传列表失败: " + e.getMessage());
        }
    }

    /**
     * 通过审核
     */
    @PostMapping("/{id}/approve")
    public ResponseEntity<?> approveUpload(
            @PathVariable Integer id,
            @RequestParam(required = false, defaultValue = "0") Integer reviewerId) {

        try {
            Song song = uploadService.approveUpload(id, reviewerId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "审核通过，歌曲已发布");
            response.put("data", song);

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            return createErrorResponse(e.getMessage());
        } catch (Exception e) {
            return createErrorResponse("审核操作失败: " + e.getMessage());
        }
    }

    /**
     * 拒绝审核
     */
    @PostMapping("/{id}/reject")
    public ResponseEntity<?> rejectUpload(
            @PathVariable Integer id,
            @RequestParam(required = false, defaultValue = "0") Integer reviewerId,
            @RequestParam String reason) {

        try {
            if (reason == null || reason.trim().isEmpty()) {
                return createErrorResponse("拒绝原因不能为空");
            }

            uploadService.rejectUpload(id, reviewerId, reason);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "已拒绝该上传");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return createErrorResponse("拒绝操作失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户上传历史
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getUserUploads(@PathVariable Integer userId) {

        try {
            List<Upload> userUploads = uploadService.getUserUploads(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", userUploads);
            response.put("total", userUploads.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return createErrorResponse("获取用户上传记录失败: " + e.getMessage());
        }
    }

    /**
     * 获取审核统计（管理员用）
     */
    @GetMapping("/stats")
    public ResponseEntity<?> getReviewStats() {

        try {
            Map<String, Long> stats = uploadService.getReviewStats();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", stats);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return createErrorResponse("获取审核统计失败: " + e.getMessage());
        }
    }

    /**
     * 获取上传记录详情（添加正则约束，只匹配数字ID）
     */
    @GetMapping("/{id:\\d+}")
    public ResponseEntity<?> getUploadDetail(@PathVariable Integer id) {

        try {
            Upload uploadDetail = uploadService.getUploadDetail(id);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", uploadDetail);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return createErrorResponse("获取详情失败: " + e.getMessage());
        }
    }

    // ========== 新增：通用图片上传接口 ==========

    /**
     * 上传图片（用于社区动态、用户头像等）
     */
    @PostMapping("/image")
    public ResponseEntity<?> uploadImage(@RequestParam("file") MultipartFile file) {
        try {
            // 1. 校验文件是否为空
            if (file == null || file.isEmpty()) {
                return createErrorResponse("文件不能为空");
            }

            // 2. 校验图片格式
            String contentType = file.getContentType();
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null) {
                return createErrorResponse("文件名无效");
            }

            boolean isValidImage = false;
            if (contentType != null && contentType.startsWith("image/")) {
                isValidImage = true;
            } else {
                String lowerName = originalFilename.toLowerCase();
                isValidImage = lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
                        lowerName.endsWith(".png") || lowerName.endsWith(".gif") ||
                        lowerName.endsWith(".webp");
            }
            if (!isValidImage) {
                return createErrorResponse("不支持的图片格式，仅支持 JPG、PNG、GIF、WEBP 格式");
            }

            // 3. 校验文件大小（限制 10MB）
            if (file.getSize() > 10 * 1024 * 1024) {
                return createErrorResponse("图片大小不能超过10MB");
            }

            // 4. 生成唯一文件名
            String uuid = UUID.randomUUID().toString().replace("-", "");
            String extension = "";
            int dotIndex = originalFilename.lastIndexOf(".");
            if (dotIndex > 0) {
                extension = originalFilename.substring(dotIndex);
            } else {
                extension = ".jpg"; // 默认扩展名
            }
            String fileName = uuid + extension;

            // 5. 构造 OSS 存储路径（例如：images/dynamic/2025/03/13/xxx.jpg）
            String datePath = new java.text.SimpleDateFormat("yyyy/MM/dd").format(new Date());
            String ossPath = "images/dynamic/" + datePath + "/" + fileName;

            // 6. 上传到 OSS
            String imageUrl;
            try {
                imageUrl = ossService.uploadFileToPath(file, ossPath);
            } catch (Exception e) {
                return createErrorResponse("图片上传到 OSS 失败: " + e.getMessage());
            }

            // 7. 构建完整的可访问 URL（如果 ossDomain 已配置）
            String fullUrl = imageUrl;
            if (ossDomain != null && !ossDomain.isEmpty() && !imageUrl.startsWith("http")) {
                fullUrl = (ossDomain.endsWith("/") ? ossDomain : ossDomain + "/") + imageUrl;
            }

            // 8. 返回成功响应
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("url", fullUrl);
            response.put("message", "上传成功");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return createErrorResponse("图片上传失败: " + e.getMessage());
        }
    }

    // ========== 辅助方法 ==========

    private boolean isValidAudioFile(MultipartFile file) {
        if (file == null) return false;

        String contentType = file.getContentType();
        String filename = file.getOriginalFilename();

        if (contentType != null && contentType.startsWith("audio/")) {
            return true;
        }

        if (filename != null) {
            String lowerName = filename.toLowerCase();
            return lowerName.endsWith(".mp3") ||
                    lowerName.endsWith(".wav") ||
                    lowerName.endsWith(".flac") ||
                    lowerName.endsWith(".m4a") ||
                    lowerName.endsWith(".aac");
        }

        return false;
    }

    private boolean isValidImageFile(MultipartFile file) {
        if (file == null) return false;

        String contentType = file.getContentType();
        String filename = file.getOriginalFilename();

        if (contentType != null && contentType.startsWith("image/")) {
            return true;
        }

        if (filename != null) {
            String lowerName = filename.toLowerCase();
            return lowerName.endsWith(".jpg") ||
                    lowerName.endsWith(".jpeg") ||
                    lowerName.endsWith(".png") ||
                    lowerName.endsWith(".gif") ||
                    lowerName.endsWith(".webp");
        }

        return false;
    }

    private ResponseEntity<?> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }
}