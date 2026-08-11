// UploadService.java - 修复路径生成问题，添加新方法
package com.itheima.soundscape1.service;

import com.itheima.soundscape1.entry.Upload;
import com.itheima.soundscape1.entry.Song;
import com.itheima.soundscape1.repository.UploadRepository;
import com.itheima.soundscape1.repository.SongRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class UploadService {

    @Autowired
    private UploadRepository uploadRepository;

    @Autowired
    private SongRepository songRepository;

    @Autowired
    private OssService ossService;

    @Value("${aliyun.oss.domain:}")
    private String ossDomain;

    /**
     * 处理用户上传
     */
    @Transactional
    public Upload processUpload(MultipartFile audioFile,
                                MultipartFile coverFile,
                                String songName,
                                String artist,
                                Integer userId,
                                String userType) throws IOException {

        // 1. 参数验证
        if (audioFile == null || audioFile.isEmpty()) {
            throw new IllegalArgumentException("音频文件不能为空");
        }

        if (songName == null || songName.trim().isEmpty()) {
            throw new IllegalArgumentException("歌曲名称不能为空");
        }

        if (artist == null || artist.trim().isEmpty()) {
            throw new IllegalArgumentException("艺术家名称不能为空");
        }

        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        if (userType == null || (!"creator".equals(userType) && !"user".equals(userType))) {
            throw new IllegalArgumentException("用户类型无效");
        }

        // 2. 验证音乐人必须上传封面
        if ("creator".equals(userType) && (coverFile == null || coverFile.isEmpty())) {
            throw new IllegalArgumentException("音乐人必须上传封面图片");
        }

        // 3. 生成唯一文件名
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String audioOriginalFilename = audioFile.getOriginalFilename();
        if (audioOriginalFilename == null) {
            throw new IllegalArgumentException("音频文件名不能为空");
        }

        String audioExt = getFileExtension(audioOriginalFilename);
        String audioFilename = uuid + "." + audioExt;

        // 4. 确定存储路径
        String audioTempPath;
        String coverTempPath = null;
        String timestamp = String.valueOf(System.currentTimeMillis());

        if ("creator".equals(userType)) {
            // 音乐人：临时音频路径
            audioTempPath = String.format("temp/audios/creator/%s/%s_%s.%s",
                    userId, sanitizeFilename(songName), timestamp, audioExt);

            // 音乐人：封面路径
            if (coverFile != null && !coverFile.isEmpty()) {
                String coverOriginalFilename = coverFile.getOriginalFilename();
                if (coverOriginalFilename == null) {
                    throw new IllegalArgumentException("封面文件名不能为空");
                }
                String coverExt = getFileExtension(coverOriginalFilename);
                coverTempPath = String.format("temp/covers/creator/%s/%s_%s.%s",
                        userId, sanitizeFilename(songName), timestamp, coverExt);
            }
        } else {
            // 普通用户：临时音频路径
            audioTempPath = String.format("temp/audios/user/%s/%s_%s.%s",
                    userId, sanitizeFilename(songName), timestamp, audioExt);

            // 普通用户：封面可选
            if (coverFile != null && !coverFile.isEmpty()) {
                String coverOriginalFilename = coverFile.getOriginalFilename();
                if (coverOriginalFilename == null) {
                    throw new IllegalArgumentException("封面文件名不能为空");
                }
                String coverExt = getFileExtension(coverOriginalFilename);
                coverTempPath = String.format("temp/covers/user/%s/%s_%s.%s",
                        userId, sanitizeFilename(songName), timestamp, coverExt);
            }
        }

        // 5. 上传文件到OSS
        String audioUrl;
        try {
            audioUrl = ossService.uploadFileToPath(audioFile, audioTempPath);
        } catch (Exception e) {
            throw new IOException("音频文件上传失败: " + e.getMessage(), e);
        }

        if (coverFile != null && !coverFile.isEmpty() && coverTempPath != null) {
            try {
                ossService.uploadFileToPath(coverFile, coverTempPath);
            } catch (Exception e) {
                // 如果封面上传失败，尝试删除已上传的音频文件
                try {
                    ossService.deleteFileByPath(audioTempPath);
                } catch (Exception ignore) {}
                throw new IOException("封面文件上传失败: " + e.getMessage(), e);
            }
        }

        // 6. 创建上传记录
        Upload upload = new Upload();
        upload.setSongname(songName);
        upload.setArtist(artist);
        upload.setAudiopath(audioTempPath);
        upload.setCoverpath(coverTempPath);
        upload.setUserid(userId);
        upload.setUsertype(userType);
        upload.setStatus("pending");
        upload.setUploadtime(new Date());

        return uploadRepository.save(upload);
    }

    /**
     * 获取待审核列表（分页）
     */
    public Page<Upload> getPendingUploads(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "uploadtime"));
        return uploadRepository.findByStatus("pending", pageable);
    }

    /**
     * 获取所有上传记录（分页，支持按状态筛选）- 新增方法
     */
    public Page<Upload> getAllUploads(int page, int size, String status) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "uploadtime"));

        if (status != null && !status.trim().isEmpty()) {
            return uploadRepository.findByStatus(status, pageable);
        } else {
            return uploadRepository.findAll(pageable);
        }
    }

    /**
     * 通过审核
     */
    @Transactional
    public Song approveUpload(Integer uploadId, Integer reviewerId) throws IOException {
        // 1. 获取上传记录
        Upload upload = uploadRepository.findById(uploadId)
                .orElseThrow(() -> new RuntimeException("上传记录不存在: " + uploadId));

        if (!"pending".equals(upload.getStatus())) {
            throw new RuntimeException("记录状态不是待审核，当前状态: " + upload.getStatus());
        }

        // 2. 生成正式存储路径
        String finalAudioPath;
        String finalCoverPath = null;
        boolean hasCover = false;

        if ("creator".equals(upload.getUsertype())) {
            // 音乐人：移动到官方目录
            finalAudioPath = generateOfficialAudioPath(
                    upload.getSongname(),
                    upload.getArtist(),
                    upload.getId(),
                    getFileExtension(upload.getAudiopath())
            );

            if (upload.getCoverpath() != null && !upload.getCoverpath().isEmpty()) {
                finalCoverPath = generateOfficialCoverPath(
                        upload.getSongname(),
                        upload.getArtist(),
                        upload.getId(),
                        getFileExtension(upload.getCoverpath())
                );

                // 复制封面文件
                ossService.copyFile(upload.getCoverpath(), finalCoverPath);
                // 删除临时封面文件
                ossService.deleteFileByPath(upload.getCoverpath());
                hasCover = true;
            }
        } else {
            // 普通用户：移动到用户上传目录
            finalAudioPath = generateUserAudioPath(
                    upload.getSongname(),
                    upload.getArtist(),
                    upload.getId(),
                    getFileExtension(upload.getAudiopath())
            );

            if (upload.getCoverpath() != null && !upload.getCoverpath().isEmpty()) {
                finalCoverPath = generateUserCoverPath(
                        upload.getSongname(),
                        upload.getArtist(),
                        upload.getId(),
                        getFileExtension(upload.getCoverpath())
                );

                // 复制封面文件
                ossService.copyFile(upload.getCoverpath(), finalCoverPath);
                // 删除临时封面文件
                ossService.deleteFileByPath(upload.getCoverpath());
                hasCover = true;
            }
        }

        // 3. 复制音频文件到正式目录
        ossService.copyFile(upload.getAudiopath(), finalAudioPath);

        // 4. 删除临时音频文件
        ossService.deleteFileByPath(upload.getAudiopath());

        // 5. 获取实际文件大小和时长
        Long fileSize = ossService.getFileSize(finalAudioPath);
        Integer duration = estimateDuration(fileSize, getFileExtension(finalAudioPath));

        // 6. 创建正式歌曲记录
        Song song = new Song();
        song.setSongName(upload.getSongname());
        song.setArtist(upload.getArtist());
        song.setAudioUrl(generateFileUrl(finalAudioPath));

        // 处理封面URL：如果有封面，生成OSS URL；否则生成随机封面URL
        if (hasCover && finalCoverPath != null) {
            song.setCoverUrl(generateFileUrl(finalCoverPath));
        } else {
            // 普通用户没有封面，生成随机封面URL
            song.setCoverUrl(generateRandomCoverUrl(upload.getSongname(), upload.getArtist()));
        }

        song.setFileSize(fileSize);
        song.setDuration(duration);
        song.setFormat(getFileExtension(finalAudioPath).toUpperCase());
        song.setOssKey(finalAudioPath);
        song.setUploadTime(new Date());
        song.setTotalPlayCount(0L);
        song.setTotalLikeCount(0L);
        song.setIsActive(true);

        // 保存到歌曲表
        Song savedSong = songRepository.save(song);

        // 7. 更新上传记录状态
        upload.setStatus("approved");
        upload.setReviewtime(new Date());
        upload.setReviewerid(reviewerId);
        upload.setSongId(savedSong.getId().longValue()); // 注意：songId是Long类型
        uploadRepository.save(upload);

        return savedSong;
    }

    /**
     * 拒绝审核
     */
    @Transactional
    public void rejectUpload(Integer uploadId, Integer reviewerId, String reason) throws IOException {
        Upload upload = uploadRepository.findById(uploadId)
                .orElseThrow(() -> new RuntimeException("上传记录不存在: " + uploadId));

        if (!"pending".equals(upload.getStatus())) {
            throw new RuntimeException("记录状态不是待审核，当前状态: " + upload.getStatus());
        }

        // 更新状态
        upload.setStatus("rejected");
        upload.setReason(reason);
        upload.setReviewtime(new Date());
        upload.setReviewerid(reviewerId);
        uploadRepository.save(upload);

        // 删除临时文件
        try {
            if (upload.getAudiopath() != null && !upload.getAudiopath().isEmpty()) {
                ossService.deleteFileByPath(upload.getAudiopath());
            }

            if (upload.getCoverpath() != null && !upload.getCoverpath().isEmpty()) {
                ossService.deleteFileByPath(upload.getCoverpath());
            }
        } catch (Exception e) {
            // 记录日志但不要抛出异常，以免影响业务
            System.err.println("删除临时文件失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户上传历史
     */
    public List<Upload> getUserUploads(Integer userId) {
        return uploadRepository.findByUseridOrderByUploadtimeDesc(userId);
    }

    /**
     * 获取审核统计 ✅ 已修复
     */
    public Map<String, Long> getReviewStats() {
        Map<String, Long> stats = new HashMap<>();

        try {
            // 查询各种状态的记录数 ✅ 使用新增的countByStatus(String status)方法
            long pendingCount = uploadRepository.countByStatus("pending");
            long approvedCount = uploadRepository.countByStatus("approved");
            long rejectedCount = uploadRepository.countByStatus("rejected");

            stats.put("pending", pendingCount);
            stats.put("approved", approvedCount);
            stats.put("rejected", rejectedCount);
            stats.put("total", pendingCount + approvedCount + rejectedCount);
        } catch (Exception e) {
            // 如果查询失败，返回默认值
            stats.put("pending", 0L);
            stats.put("approved", 0L);
            stats.put("rejected", 0L);
            stats.put("total", 0L);
        }

        return stats;
    }

    /**
     * 获取上传记录详情
     */
    public Upload getUploadDetail(Integer id) {
        return uploadRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("上传记录不存在: " + id));
    }

    // ========== 新增方法：生成随机封面URL（方案A）==========

    /**
     * 生成随机封面URL
     * 使用Picsum Photos API，基于歌曲信息生成唯一但随机的封面
     */
    private String generateRandomCoverUrl(String songName, String artist) {
        // 基于歌曲名和艺术家生成唯一种子
        String seedString = songName + artist;
        int seed = Math.abs(seedString.hashCode()) % 1000;

        // 使用Picsum Photos API
        return String.format("https://picsum.photos/400/400?random=%d&grayscale&blur=1", seed);
    }

    // ========== 辅助方法 ==========

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "mp3"; // 默认返回mp3
        }
        int lastDotIndex = filename.lastIndexOf(".");
        return filename.substring(lastDotIndex + 1).toLowerCase();
    }

    /**
     * 生成音乐人正式音频路径 - 根据您的截图，使用 audios/official/
     */
    private String generateOfficialAudioPath(String songName, String artist, Integer uploadId, String extension) {
        String safeSongName = sanitizeFilename(songName);
        String safeArtist = sanitizeFilename(artist);
        // 使用 audios/official/ 目录，根据您的截图
        return String.format("audios/official/%s-%s-%d.%s",
                safeSongName, safeArtist, uploadId, extension);
    }

    /**
     * 生成音乐人正式封面路径 - 根据您的截图，使用 images/covers/original/
     */
    private String generateOfficialCoverPath(String songName, String artist, Integer uploadId, String extension) {
        String safeSongName = sanitizeFilename(songName);
        String safeArtist = sanitizeFilename(artist);
        // 使用 images/covers/original/ 目录，根据您的截图
        return String.format("images/covers/original/%s-%s-%d.%s",
                safeSongName, safeArtist, uploadId, extension);
    }

    /**
     * 生成普通用户音频路径
     */
    private String generateUserAudioPath(String songName, String artist, Integer uploadId, String extension) {
        String safeSongName = sanitizeFilename(songName);
        String safeArtist = sanitizeFilename(artist);
        String timestamp = String.valueOf(System.currentTimeMillis()).substring(0, 10);
        return String.format("audios/user_uploads/%s/%s-%s-%d-%s.%s",
                safeArtist, safeSongName, safeArtist, uploadId, timestamp, extension);
    }

    /**
     * 生成普通用户封面路径
     */
    private String generateUserCoverPath(String songName, String artist, Integer uploadId, String extension) {
        String safeSongName = sanitizeFilename(songName);
        String safeArtist = sanitizeFilename(artist);
        String timestamp = String.valueOf(System.currentTimeMillis()).substring(0, 10);
        return String.format("images/covers/user/%s/%s-%s-%d-%s.%s",
                safeArtist, safeSongName, safeArtist, uploadId, timestamp, extension);
    }

    /**
     * 清理文件名，移除非法字符
     */
    private String sanitizeFilename(String filename) {
        if (filename == null) return "unknown";

        // 移除非法字符
        String sanitized = filename.replaceAll("[\\\\/:*?\"<>|]", "")
                .replaceAll("\\s+", " ")
                .trim();

        // 如果文件名为空，返回unknown
        if (sanitized.isEmpty()) {
            return "unknown";
        }

        return sanitized;
    }

    /**
     * 估算音频时长
     */
    private Integer estimateDuration(Long fileSize, String format) {
        if (fileSize == null) return 180; // 默认3分钟

        long bitrate;
        switch (format.toLowerCase()) {
            case "flac":
                bitrate = 900000; // 900kbps
                break;
            case "wav":
                bitrate = 1411000; // CD音质
                break;
            case "aac":
            case "m4a":
                bitrate = 192000; // 192kbps
                break;
            case "mp3":
            default:
                bitrate = 128000; // 128kbps
                break;
        }

        // 时长(秒) = 文件大小(字节) * 8 / 比特率(bps)
        double duration = (fileSize * 8.0) / bitrate;
        return Math.max(1, (int) Math.round(duration)); // 至少1秒
    }

    /**
     * 生成文件URL
     */
    private String generateFileUrl(String filePath) {
        if (ossDomain == null || ossDomain.isEmpty()) {
            return filePath; // 如果没有配置域名，返回路径
        }

        // 确保域名以/结尾
        String domain = ossDomain.endsWith("/") ? ossDomain : ossDomain + "/";
        return domain + filePath;
    }
}