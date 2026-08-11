package com.soundscape.service;

import com.soundscape.entry.Download;
import com.soundscape.entry.Song;
import com.soundscape.repository.DownloadRepository;
import com.soundscape.repository.SongRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class DownloadService {

    @Autowired
    private DownloadRepository downloadRepository;

    @Autowired
    private SongRepository songRepository;

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    /**
     * 处理歌曲下载 - 记录下载次数和下载历史
     */
    @Transactional
    public ResponseEntity<Map<String, Object>> downloadSong(Long songId, Long userId,
                                                            HttpServletRequest request) {

        // 1. 验证歌曲是否存在
        Song song = songRepository.findById(songId)
                .orElseThrow(() -> new RuntimeException("歌曲不存在: " + songId));

        if (Boolean.FALSE.equals(song.getIsActive())) {
            throw new RuntimeException("歌曲已下架，无法下载");
        }

        String audioUrl = song.getAudioUrl();
        if (audioUrl == null || audioUrl.isEmpty()) {
            throw new RuntimeException("音频文件不存在");
        }

        // 2. 创建下载记录
        Download download = createDownloadRecord(userId, songId, request, song);

        try {
            // 3. 返回下载信息
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("songId", songId);
            result.put("songName", song.getSongName());
            result.put("artist", song.getArtist());
            result.put("downloadUrl", audioUrl);
            result.put("fileName", generateDownloadFileName(song));
            result.put("fileSize", song.getFileSize());
            result.put("format", song.getFormat());
            result.put("coverUrl", song.getCoverUrl());
            result.put("downloadId", download.getId());
            result.put("downloadTime", DATE_FORMAT.format(download.getDownloadTime()));
            result.put("message", "开始下载...");

            // 4. 更新歌曲下载次数
            Long currentCount = song.getDownloadCount() != null ? song.getDownloadCount() : 0L;
            song.setDownloadCount(currentCount + 1);
            songRepository.save(song);

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            // 下载失败，更新记录
            download.setSuccess(false);
            downloadRepository.save(download);
            throw e;
        }
    }

    /**
     * 获取用户下载历史（基础版）
     */
    public Page<Download> getUserDownloadHistory(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "downloadTime"));
        return downloadRepository.findByUserId(userId, pageable);
    }

    /**
     * 获取用户下载历史（增强版，包含歌曲详情）
     */
    public Page<Map<String, Object>> getUserDownloadHistoryWithDetails(Long userId, int page, int size) {
        Page<Download> downloadPage = getUserDownloadHistory(userId, page, size);

        // 批量查询歌曲（一次 findAllById 替代逐条 findById，修复 N+1）
        List<Long> songIds = downloadPage.getContent().stream()
                .map(Download::getSongId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, Song> songMap = songIds.isEmpty() ? new HashMap<>()
                : songRepository.findAllById(songIds).stream()
                        .collect(Collectors.toMap(Song::getId, s -> s));

        List<Map<String, Object>> result = downloadPage.getContent().stream().map(download -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", download.getId());
            map.put("userId", download.getUserId());
            map.put("songId", download.getSongId());
            map.put("downloadTime", download.getDownloadTime());
            map.put("downloadTimeFormatted", DATE_FORMAT.format(download.getDownloadTime()));
            map.put("fileName", download.getFileName());
            map.put("fileSize", download.getFileSize());
            map.put("success", download.getSuccess());

            // 获取歌曲详情
            Song song = songMap.get(download.getSongId());
            if (song != null) {
                map.put("songName", song.getSongName());
                map.put("artist", song.getArtist());
                map.put("album", song.getAlbum());
                map.put("coverUrl", song.getCoverUrl());
                map.put("duration", song.getDuration());
                map.put("format", song.getFormat());
                map.put("audioUrl", song.getAudioUrl());
                map.put("downloadCount", song.getDownloadCount() != null ? song.getDownloadCount() : 0);
            } else {
                // 如果歌曲已被删除
                map.put("songName", "歌曲已被删除");
                map.put("artist", "未知");
                map.put("album", "未知");
                map.put("coverUrl", null);
                map.put("duration", 0);
                map.put("format", "未知");
                map.put("downloadCount", 0);
            }

            return map;
        }).collect(Collectors.toList());

        return new PageImpl<>(result, downloadPage.getPageable(), downloadPage.getTotalElements());
    }

    /**
     * 获取用户下载统计
     */
    public Map<String, Object> getUserDownloadStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();

        // 总下载次数
        Long totalDownloads = getUserDownloadCount(userId);
        stats.put("totalDownloads", totalDownloads);

        // 成功下载次数
        Long successDownloads = downloadRepository.countByUserIdAndSuccessTrue(userId);
        stats.put("successDownloads", successDownloads);

        // 失败下载次数
        Long failedDownloads = downloadRepository.countByUserIdAndSuccessFalse(userId);
        stats.put("failedDownloads", failedDownloads);

        // 最近一次下载
        List<Download> latestDownloads = downloadRepository.findByUserIdOrderByDownloadTimeDesc(userId);
        if (!latestDownloads.isEmpty()) {
            Download lastDownload = latestDownloads.get(0);
            stats.put("lastDownloadTime", DATE_FORMAT.format(lastDownload.getDownloadTime()));

            Song lastSong = songRepository.findById(lastDownload.getSongId()).orElse(null);
            if (lastSong != null) {
                stats.put("lastSongName", lastSong.getSongName());
                stats.put("lastArtist", lastSong.getArtist());
            }
        }

        return stats;
    }

    /**
     * 检查用户是否已下载过某首歌
     */
    public boolean hasUserDownloadedSong(Long userId, Long songId) {
        return downloadRepository.existsByUserIdAndSongId(userId, songId);
    }

    /**
     * 获取用户下载次数统计
     */
    public Long getUserDownloadCount(Long userId) {
        return downloadRepository.countByUserId(userId);
    }

    /**
     * 获取歌曲下载次数
     */
    public Long getSongDownloadCount(Long songId) {
        return downloadRepository.countBySongId(songId);
    }

    /**
     * 删除下载记录
     */
    public boolean deleteDownloadRecord(Long recordId, Long userId) {
        try {
            Download download = downloadRepository.findById(recordId)
                    .orElseThrow(() -> new RuntimeException("下载记录不存在"));

            // 验证用户权限
            if (!download.getUserId().equals(userId)) {
                throw new RuntimeException("无权删除此记录");
            }

            downloadRepository.delete(download);
            return true;
        } catch (Exception e) {
            throw new RuntimeException("删除失败: " + e.getMessage());
        }
    }

    /**
     * 清空用户下载记录
     */
    public long clearUserDownloadHistory(Long userId) {
        try {
            long count = downloadRepository.countByUserId(userId);
            downloadRepository.deleteByUserId(userId);
            return count;
        } catch (Exception e) {
            throw new RuntimeException("清空下载记录失败: " + e.getMessage());
        }
    }

    // ========== 私有辅助方法 ==========

    /**
     * 创建下载记录
     */
    private Download createDownloadRecord(Long userId, Long songId,
                                          HttpServletRequest request, Song song) {
        Download download = new Download();
        download.setUserId(userId);
        download.setSongId(songId);
        download.setDownloadTime(new Date());
        download.setIpAddress(getClientIp(request));
        download.setUserAgent(request.getHeader("User-Agent"));
        download.setFileSize(song.getFileSize());
        download.setFileName(generateDownloadFileName(song));
        download.setSuccess(true);

        return downloadRepository.save(download);
    }

    /**
     * 生成下载文件名
     */
    private String generateDownloadFileName(Song song) {
        String fileName = song.getSongName() + " - " + song.getArtist();

        // 移除非法字符
        fileName = fileName.replaceAll("[\\\\/:*?\"<>|]", "");

        // 添加格式后缀
        if (song.getFormat() != null && !song.getFormat().isEmpty()) {
            fileName += "." + song.getFormat().toLowerCase();
        } else {
            fileName += ".mp3"; // 默认格式
        }

        return fileName;
    }

    /**
     * 获取客户端IP
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        // 对于多个代理的情况，取第一个IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }

        return ip;
    }
}