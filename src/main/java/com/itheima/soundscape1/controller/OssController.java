package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.AudioInfoDTO;
import com.itheima.soundscape1.entry.OssFileInfo;
import com.itheima.soundscape1.service.OssService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/oss")
public class OssController {

    @Autowired
    private OssService ossService;

    /**
     * 文件上传接口
     */
    @PostMapping("/upload")
    public ResponseEntity<?> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "audios/official/") String folder) {
        try {
            if (file == null || file.isEmpty()) {
                return createErrorResponse("请选择要上传的文件");
            }

            long maxSize = 100 * 1024 * 1024;
            if (file.getSize() > maxSize) {
                return createErrorResponse("文件大小不能超过100MB");
            }

            String fileUrl = ossService.uploadFile(file, folder);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "文件上传成功");
            response.put("data", fileUrl);
            response.put("fileSize", file.getSize());
            response.put("fileName", file.getOriginalFilename());

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 获取音频文件列表（包含封面）- 重构为从数据库获取
     */
    @GetMapping("/audio/with-cover")
    public ResponseEntity<?> getAudioWithCover() {
        try {
            List<AudioInfoDTO> audioList = ossService.getAudioWithCoverList();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取音频文件列表成功");
            response.put("data", audioList);
            response.put("total", audioList.size());
            response.put("source", "database");
            response.put("timestamp", System.currentTimeMillis());

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "获取音频文件列表失败: " + e.getMessage());
            response.put("error", e.getClass().getSimpleName());
            response.put("timestamp", System.currentTimeMillis());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 获取最新音频文件（包含封面，用于首页展示）- 重构为从数据库获取
     */
    @GetMapping("/audio/latest-with-cover")
    public ResponseEntity<?> getLatestAudioWithCover(
            @RequestParam(defaultValue = "5") int limit,
            @RequestParam(required = false) Boolean random,
            @RequestParam(required = false) Long timestamp) {  // 新增时间戳参数
        try {
            if (limit > 50) {
                limit = 50; // 限制最大50条
            }

            // 记录请求信息
            System.out.println("收到最新歌曲请求: limit=" + limit +
                    ", random=" + random +
                    ", timestamp=" + timestamp +
                    ", 当前时间: " + System.currentTimeMillis());

            List<AudioInfoDTO> latestAudioFiles = ossService.getLatestAudioWithCover(limit);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取最新音频文件成功");
            response.put("data", latestAudioFiles);
            response.put("total", latestAudioFiles.size());
            response.put("limit", limit);
            response.put("random", random != null ? random : true);
            response.put("timestamp", System.currentTimeMillis());
            response.put("source", "database");

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "获取最新音频文件失败: " + e.getMessage());
            response.put("error", e.getClass().getSimpleName());
            response.put("limit", limit);
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 获取音频文件列表（分页）- 新增接口
     */
    @GetMapping("/audio/list")
    public ResponseEntity<?> getAudioList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String order) {
        try {
            if (page < 0) page = 0;
            if (size <= 0 || size > 100) size = 20;

            // 获取所有音频
            List<AudioInfoDTO> allAudios = ossService.getAudioWithCoverList();

            // 计算分页
            int total = allAudios.size();
            int start = page * size;
            int end = Math.min(start + size, total);

            if (start >= total) {
                start = 0;
                end = Math.min(size, total);
                page = 0;
            }

            List<AudioInfoDTO> pageAudios;
            if (start < end) {
                pageAudios = allAudios.subList(start, end);
            } else {
                pageAudios = allAudios;
            }

            // 排序（如果需要）
            if (sortBy != null && !sortBy.isEmpty()) {
                sortAudios(pageAudios, sortBy, order);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取音频列表成功");
            response.put("data", pageAudios);
            response.put("page", page);
            response.put("size", size);
            response.put("total", total);
            response.put("totalPages", (int) Math.ceil((double) total / size));
            response.put("hasNext", end < total);
            response.put("hasPrevious", page > 0);

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取音频列表失败: " + e.getMessage());
        }
    }

    /**
     * 文件删除接口
     */
    @DeleteMapping("/delete")
    public ResponseEntity<?> delete(@RequestParam String fileUrl) {
        try {
            if (fileUrl == null || fileUrl.isEmpty()) {
                return createErrorResponse("文件URL不能为空");
            }

            ossService.deleteFile(fileUrl);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "文件删除成功");
            response.put("fileUrl", fileUrl);
            response.put("timestamp", System.currentTimeMillis());

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("文件删除失败: " + e.getMessage());
        }
    }

    /**
     * 批量删除文件接口
     */
    @DeleteMapping("/batch-delete")
    public ResponseEntity<?> batchDelete(@RequestBody List<String> fileUrls) {
        try {
            if (fileUrls == null || fileUrls.isEmpty()) {
                return createErrorResponse("文件URL列表不能为空");
            }

            int successCount = 0;
            int failCount = 0;
            List<String> failedUrls = new java.util.ArrayList<>();

            for (String fileUrl : fileUrls) {
                try {
                    ossService.deleteFile(fileUrl);
                    successCount++;
                } catch (Exception e) {
                    failCount++;
                    failedUrls.add(fileUrl + ": " + e.getMessage());
                }
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", String.format("批量删除完成，成功%d个，失败%d个", successCount, failCount));
            response.put("successCount", successCount);
            response.put("failCount", failCount);
            if (failCount > 0) {
                response.put("failedUrls", failedUrls);
            }

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("批量删除失败: " + e.getMessage());
        }
    }

    /**
     * 获取文件信息
     */
    @GetMapping("/info")
    public ResponseEntity<?> getFileInfo(@RequestParam String fileUrl) {
        try {
            if (fileUrl == null || fileUrl.isEmpty()) {
                return createErrorResponse("文件URL不能为空");
            }

            OssFileInfo fileInfo = ossService.getFileInfo(fileUrl);

            if (fileInfo == null) {
                return createErrorResponse("文件不存在");
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取文件信息成功");
            response.put("data", fileInfo);
            response.put("fileUrl", fileUrl);

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取文件信息失败: " + e.getMessage());
        }
    }

    /**
     * 检查文件是否存在
     */
    @GetMapping("/exists")
    public ResponseEntity<?> fileExists(@RequestParam String fileUrl) {
        try {
            if (fileUrl == null || fileUrl.isEmpty()) {
                return createErrorResponse("文件URL不能为空");
            }

            boolean exists = ossService.fileExists(fileUrl);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "检查文件存在性成功");
            response.put("data", exists);
            response.put("fileUrl", fileUrl);
            response.put("timestamp", System.currentTimeMillis());

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("检查文件存在性失败: " + e.getMessage());
        }
    }

    /**
     * 批量检查文件是否存在
     */
    @PostMapping("/batch-exists")
    public ResponseEntity<?> batchFileExists(@RequestBody List<String> fileUrls) {
        try {
            if (fileUrls == null || fileUrls.isEmpty()) {
                return createErrorResponse("文件URL列表不能为空");
            }

            Map<String, Boolean> results = new HashMap<>();
            for (String fileUrl : fileUrls) {
                if (fileUrl != null && !fileUrl.isEmpty()) {
                    boolean exists = ossService.fileExists(fileUrl);
                    results.put(fileUrl, exists);
                }
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "批量检查文件存在性成功");
            response.put("data", results);
            response.put("total", fileUrls.size());
            response.put("checked", results.size());

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("批量检查文件存在性失败: " + e.getMessage());
        }
    }

    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public ResponseEntity<?> healthCheck() {
        try {
            List<AudioInfoDTO> audioList = ossService.getAudioWithCoverList();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "OSS服务运行正常");
            response.put("timestamp", System.currentTimeMillis());
            response.put("audioCount", audioList.size());
            response.put("service", "soundscape-oss-service");
            response.put("status", "healthy");
            response.put("dataSource", "database");

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "OSS服务异常: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            response.put("service", "soundscape-oss-service");
            response.put("status", "unhealthy");
            response.put("error", e.getClass().getSimpleName());
            return new ResponseEntity<>(response, HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    /**
     * 服务状态接口
     */
    @GetMapping("/status")
    public ResponseEntity<?> getServiceStatus() {
        try {
            // 检查数据库连接
            List<AudioInfoDTO> audioList = ossService.getAudioWithCoverList();

            // 检查OSS连接（通过一个简单的操作）
            boolean ossConnected = true;
            try {
                ossService.fileExists("audios/official/health-check.txt");
            } catch (Exception e) {
                ossConnected = false;
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "服务状态检查完成");
            response.put("timestamp", System.currentTimeMillis());

            Map<String, Object> services = new HashMap<>();
            services.put("database", Map.of(
                    "status", "healthy",
                    "songsCount", audioList.size(),
                    "connected", true
            ));
            services.put("oss", Map.of(
                    "status", ossConnected ? "healthy" : "degraded",
                    "connected", ossConnected
            ));

            response.put("services", services);
            response.put("overallStatus", ossConnected ? "healthy" : "degraded");

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "服务状态检查失败: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            response.put("overallStatus", "unhealthy");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 获取音频统计信息
     */
    @GetMapping("/stats")
    public ResponseEntity<?> getAudioStats() {
        try {
            List<AudioInfoDTO> audioList = ossService.getAudioWithCoverList();

            // 计算统计信息
            long totalSize = 0;
            long totalDuration = 0;
            Map<String, Integer> formatStats = new HashMap<>();
            Map<String, Integer> artistStats = new HashMap<>();

            for (AudioInfoDTO audio : audioList) {
                // 文件大小统计
                if (audio.getAudioSize() != null) {
                    totalSize += audio.getAudioSize();
                }

                // 时长统计
                if (audio.getDuration() != null) {
                    totalDuration += audio.getDuration();
                }

                // 格式统计
                String format = audio.getAudioFormat();
                if (format != null) {
                    formatStats.put(format, formatStats.getOrDefault(format, 0) + 1);
                }

                // 歌手统计
                String artist = audio.getArtist();
                if (artist != null) {
                    artistStats.put(artist, artistStats.getOrDefault(artist, 0) + 1);
                }
            }

            // 格式化统计结果
            String totalSizeFormatted = formatFileSize(totalSize);

            long avgDuration = audioList.isEmpty() ? 0 : totalDuration / audioList.size();
            String avgDurationFormatted = formatDuration((int) avgDuration);

            // 找到最多的歌手
            String topArtist = "未知";
            int topArtistCount = 0;
            for (Map.Entry<String, Integer> entry : artistStats.entrySet()) {
                if (entry.getValue() > topArtistCount) {
                    topArtist = entry.getKey();
                    topArtistCount = entry.getValue();
                }
            }

            // 找到最多的格式
            String topFormat = "未知";
            int topFormatCount = 0;
            for (Map.Entry<String, Integer> entry : formatStats.entrySet()) {
                if (entry.getValue() > topFormatCount) {
                    topFormat = entry.getKey();
                    topFormatCount = entry.getValue();
                }
            }

            Map<String, Object> stats = new HashMap<>();
            stats.put("totalSongs", audioList.size());
            stats.put("totalSize", totalSize);
            stats.put("totalSizeFormatted", totalSizeFormatted);
            stats.put("totalDuration", totalDuration);
            stats.put("totalDurationFormatted", formatDuration((int) totalDuration));
            stats.put("averageDuration", avgDuration);
            stats.put("averageDurationFormatted", avgDurationFormatted);
            stats.put("formats", formatStats);
            stats.put("artists", artistStats.size());
            stats.put("topArtist", topArtist);
            stats.put("topArtistCount", topArtistCount);
            stats.put("topFormat", topFormat);
            stats.put("topFormatCount", topFormatCount);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取音频统计信息成功");
            response.put("data", stats);
            response.put("timestamp", System.currentTimeMillis());

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取音频统计信息失败: " + e.getMessage());
        }
    }

    /**
     * 搜索音频文件
     */
    @GetMapping("/search")
    public ResponseEntity<?> searchAudio(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String searchBy) {
        try {
            if (keyword == null || keyword.trim().isEmpty()) {
                return createErrorResponse("搜索关键词不能为空");
            }

            List<AudioInfoDTO> allAudios = ossService.getAudioWithCoverList();
            List<AudioInfoDTO> results = new java.util.ArrayList<>();

            String lowerKeyword = keyword.toLowerCase().trim();

            for (AudioInfoDTO audio : allAudios) {
                boolean match = false;

                if (searchBy == null || searchBy.equals("all")) {
                    // 搜索所有字段
                    match = (audio.getName() != null && audio.getName().toLowerCase().contains(lowerKeyword)) ||
                            (audio.getArtist() != null && audio.getArtist().toLowerCase().contains(lowerKeyword)) ||
                            (audio.getOriginalFileName() != null && audio.getOriginalFileName().toLowerCase().contains(lowerKeyword));
                } else if (searchBy.equals("name")) {
                    // 只搜索歌曲名
                    match = audio.getName() != null && audio.getName().toLowerCase().contains(lowerKeyword);
                } else if (searchBy.equals("artist")) {
                    // 只搜索歌手
                    match = audio.getArtist() != null && audio.getArtist().toLowerCase().contains(lowerKeyword);
                } else if (searchBy.equals("filename")) {
                    // 只搜索文件名
                    match = audio.getOriginalFileName() != null &&
                            audio.getOriginalFileName().toLowerCase().contains(lowerKeyword);
                }

                if (match) {
                    results.add(audio);
                    if (results.size() >= limit) {
                        break;
                    }
                }
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "搜索完成");
            response.put("data", results);
            response.put("keyword", keyword);
            response.put("searchBy", searchBy != null ? searchBy : "all");
            response.put("totalResults", results.size());
            response.put("limit", limit);

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("搜索音频失败: " + e.getMessage());
        }
    }

    /**
     * 获取艺术家列表
     */
    @GetMapping("/artists")
    public ResponseEntity<?> getArtists(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        try {
            List<AudioInfoDTO> allAudios = ossService.getAudioWithCoverList();

            // 收集所有艺术家
            Map<String, Integer> artistMap = new HashMap<>();
            for (AudioInfoDTO audio : allAudios) {
                String artist = audio.getArtist();
                if (artist != null && !artist.trim().isEmpty()) {
                    artistMap.put(artist, artistMap.getOrDefault(artist, 0) + 1);
                }
            }

            // 转换为列表
            List<Map<String, Object>> artists = new java.util.ArrayList<>();
            for (Map.Entry<String, Integer> entry : artistMap.entrySet()) {
                Map<String, Object> artistInfo = new HashMap<>();
                artistInfo.put("name", entry.getKey());
                artistInfo.put("songCount", entry.getValue());
                artists.add(artistInfo);
            }

            // 按歌曲数量排序
            artists.sort((a, b) -> {
                int countA = (int) a.get("songCount");
                int countB = (int) b.get("songCount");
                return Integer.compare(countB, countA); // 降序
            });

            // 分页
            int total = artists.size();
            int start = page * size;
            int end = Math.min(start + size, total);

            if (start >= total) {
                start = 0;
                end = Math.min(size, total);
                page = 0;
            }

            List<Map<String, Object>> pageArtists;
            if (start < end) {
                pageArtists = artists.subList(start, end);
            } else {
                pageArtists = artists;
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取艺术家列表成功");
            response.put("data", pageArtists);
            response.put("page", page);
            response.put("size", size);
            response.put("total", total);
            response.put("totalPages", (int) Math.ceil((double) total / size));

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取艺术家列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取指定艺术家的歌曲
     */
    @GetMapping("/artist/{artistName}/songs")
    public ResponseEntity<?> getArtistSongs(
            @PathVariable String artistName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        try {
            if (artistName == null || artistName.trim().isEmpty()) {
                return createErrorResponse("艺术家名称不能为空");
            }

            List<AudioInfoDTO> allAudios = ossService.getAudioWithCoverList();
            List<AudioInfoDTO> artistSongs = new java.util.ArrayList<>();

            for (AudioInfoDTO audio : allAudios) {
                if (audio.getArtist() != null &&
                        audio.getArtist().toLowerCase().contains(artistName.toLowerCase())) {
                    artistSongs.add(audio);
                }
            }

            // 分页
            int total = artistSongs.size();
            int start = page * size;
            int end = Math.min(start + size, total);

            if (start >= total) {
                start = 0;
                end = Math.min(size, total);
                page = 0;
            }

            List<AudioInfoDTO> pageSongs;
            if (start < end) {
                pageSongs = artistSongs.subList(start, end);
            } else {
                pageSongs = artistSongs;
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "获取艺术家歌曲成功");
            response.put("data", pageSongs);
            response.put("artist", artistName);
            response.put("page", page);
            response.put("size", size);
            response.put("total", total);
            response.put("totalPages", (int) Math.ceil((double) total / size));

            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (Exception e) {
            return createErrorResponse("获取艺术家歌曲失败: " + e.getMessage());
        }
    }

    // ========== 辅助方法 ==========

    /**
     * 对音频列表进行排序
     */
    private void sortAudios(List<AudioInfoDTO> audios, String sortBy, String order) {
        if (audios == null || audios.isEmpty() || sortBy == null) {
            return;
        }

        boolean ascending = order == null || "asc".equalsIgnoreCase(order);

        switch (sortBy.toLowerCase()) {
            case "name":
                audios.sort((a, b) -> {
                    int result = a.getName().compareTo(b.getName());
                    return ascending ? result : -result;
                });
                break;
            case "artist":
                audios.sort((a, b) -> {
                    int result = a.getArtist().compareTo(b.getArtist());
                    return ascending ? result : -result;
                });
                break;
            case "uploadtime":
                audios.sort((a, b) -> {
                    int result = a.getUploadTime().compareTo(b.getUploadTime());
                    return ascending ? result : -result;
                });
                break;
            case "size":
                audios.sort((a, b) -> {
                    long sizeA = a.getAudioSize() != null ? a.getAudioSize() : 0;
                    long sizeB = b.getAudioSize() != null ? b.getAudioSize() : 0;
                    int result = Long.compare(sizeA, sizeB);
                    return ascending ? result : -result;
                });
                break;
            case "duration":
                audios.sort((a, b) -> {
                    int durationA = a.getDuration() != null ? a.getDuration() : 0;
                    int durationB = b.getDuration() != null ? b.getDuration() : 0;
                    int result = Integer.compare(durationA, durationB);
                    return ascending ? result : -result;
                });
                break;
        }
    }

    /**
     * 格式化文件大小
     */
    private String formatFileSize(long size) {
        if (size < 1024) {
            return size + "B";
        } else if (size < 1024 * 1024) {
            return String.format("%.1fKB", size / 1024.0);
        } else if (size < 1024 * 1024 * 1024) {
            return String.format("%.1fMB", size / (1024.0 * 1024.0));
        } else {
            return String.format("%.1fGB", size / (1024.0 * 1024.0 * 1024.0));
        }
    }

    /**
     * 格式化时长
     */
    private String formatDuration(int seconds) {
        if (seconds <= 0) {
            return "0:00";
        }

        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        int secs = seconds % 60;

        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, secs);
        } else {
            return String.format("%d:%02d", minutes, secs);
        }
    }

    /**
     * 创建成功响应
     */
    private ResponseEntity<?> createSuccessResponse(String message, Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        if (data != null) {
            response.put("data", data);
        }
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * 创建错误响应
     */
    private ResponseEntity<?> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}