package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.AudioInfoDTO;
import com.itheima.soundscape1.dto.ActivityDTO;
import com.itheima.soundscape1.entry.Song;
import com.itheima.soundscape1.repository.SongRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class SongSyncService {

    @Autowired
    private OssService ossService;

    @Autowired
    private SongRepository songRepository;

    /**
     * 手动同步OSS数据到数据库
     * @return 同步结果信息
     */
    @Transactional
    public String syncSongsFromOss() {
        try {
            System.out.println("开始同步OSS数据到数据库...");

            // 1. 从OSS获取所有音频文件（包含封面信息）
            List<AudioInfoDTO> audioList = ossService.getAudioWithCoverList();
            System.out.println("从OSS获取到 " + audioList.size() + " 个音频文件");

            if (audioList.isEmpty()) {
                return "OSS中没有找到音频文件，请检查OSS配置和文件上传情况";
            }

            int newCount = 0;
            int updateCount = 0;
            int skipCount = 0;

            // 2. 同步到数据库
            for (AudioInfoDTO audio : audioList) {
                try {
                    // 提取OSS key（唯一标识）
                    String ossKey = extractOssKey(audio.getAudioUrl());

                    if (ossKey == null || ossKey.isEmpty()) {
                        System.err.println("无法提取OSS key，跳过文件: " + audio.getAudioUrl());
                        skipCount++;
                        continue;
                    }

                    // 检查是否已存在
                    Song existingSong = songRepository.findByOssKey(ossKey);

                    if (existingSong == null) {
                        // 新增歌曲
                        Song newSong = createSongFromAudioInfo(audio, ossKey);
                        songRepository.save(newSong);
                        newCount++;
                        System.out.println("新增歌曲: " + newSong.getSongName() + " - " + newSong.getArtist());
                    } else {
                        // 更新歌曲信息（封面、时长等可能更新）
                        boolean updated = updateSongInfo(existingSong, audio);
                        if (updated) {
                            songRepository.save(existingSong);
                            updateCount++;
                            System.out.println("更新歌曲: " + existingSong.getSongName() + " - " + existingSong.getArtist());
                        } else {
                            skipCount++;
                        }
                    }
                } catch (Exception e) {
                    System.err.println("处理音频失败: " + audio.getAudioUrl() + " - 错误: " + e.getMessage());
                    e.printStackTrace();
                    skipCount++;
                }
            }

            String result = String.format("同步完成！新增 %d 首歌曲，更新 %d 首歌曲，跳过 %d 首歌曲",
                    newCount, updateCount, skipCount);
            System.out.println(result);

            return result;

        } catch (Exception e) {
            System.err.println("同步失败: " + e.getMessage());
            e.printStackTrace();
            return "同步失败: " + e.getMessage();
        }
    }

    /**
     * 定时同步（每天凌晨2点执行）
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledSync() {
        System.out.println("[" + new Date() + "] 定时同步任务开始执行...");
        String result = syncSongsFromOss();
        System.out.println("[" + new Date() + "] 定时同步结果: " + result);
    }

    /**
     * 从URL提取OSS key
     * @param audioUrl 音频文件URL
     * @return OSS key
     */
    private String extractOssKey(String audioUrl) {
        try {
            if (audioUrl == null || audioUrl.isEmpty()) {
                return "";
            }

            // 示例: http://oss.example.com/audios/official/song.mp3
            // 提取: audios/official/song.mp3

            // 找到"://"后的第一个斜杠位置
            int protocolIndex = audioUrl.indexOf("://");
            if (protocolIndex == -1) {
                // 如果没有协议头，直接返回
                return audioUrl;
            }

            // 移除协议部分
            String withoutProtocol = audioUrl.substring(protocolIndex + 3);

            // 找到域名后的第一个斜杠
            int firstSlashIndex = withoutProtocol.indexOf('/');
            if (firstSlashIndex == -1) {
                return "";
            }

            // 获取路径部分
            String ossKey = withoutProtocol.substring(firstSlashIndex + 1);

            // URL解码
            return URLDecoder.decode(ossKey, StandardCharsets.UTF_8.name());

        } catch (Exception e) {
            System.err.println("提取OSS key失败: " + audioUrl + " - 错误: " + e.getMessage());
            // 尝试其他提取方式
            return extractOssKeyFallback(audioUrl);
        }
    }

    /**
     * 备用的OSS key提取方法
     */
    private String extractOssKeyFallback(String audioUrl) {
        try {
            // 尝试从常见OSS域名格式中提取
            String[] ossDomains = {
                    "aliyuncs.com",
                    "oss-cn-",
                    "oss.aliyuncs.com"
            };

            for (String domain : ossDomains) {
                int domainIndex = audioUrl.indexOf(domain);
                if (domainIndex != -1) {
                    // 找到域名后的路径
                    String afterDomain = audioUrl.substring(domainIndex + domain.length());
                    int slashIndex = afterDomain.indexOf('/');
                    if (slashIndex != -1) {
                        String key = afterDomain.substring(slashIndex + 1);
                        // 去掉查询参数
                        int queryIndex = key.indexOf('?');
                        if (queryIndex != -1) {
                            key = key.substring(0, queryIndex);
                        }
                        return key;
                    }
                }
            }

            // 如果还是提取失败，返回文件名部分
            int lastSlashIndex = audioUrl.lastIndexOf('/');
            if (lastSlashIndex != -1 && lastSlashIndex < audioUrl.length() - 1) {
                return audioUrl.substring(lastSlashIndex + 1);
            }

            return audioUrl;

        } catch (Exception e) {
            System.err.println("备用提取方法也失败: " + audioUrl);
            return audioUrl;
        }
    }

    /**
     * 从AudioInfoDTO创建Song实体
     */
    private Song createSongFromAudioInfo(AudioInfoDTO audio, String ossKey) {
        Song song = new Song();

        song.setSongName(audio.getName() != null ? audio.getName() : "未知歌曲");
        song.setArtist(audio.getArtist() != null ? audio.getArtist() : "未知歌手");
        song.setAudioUrl(audio.getAudioUrl());
        song.setCoverUrl(audio.getCoverUrl());
        song.setFileSize(audio.getAudioSize());
        song.setDuration(audio.getDuration());
        song.setFormat(audio.getAudioFormat());
        song.setOssKey(ossKey);
        song.setUploadTime(audio.getUploadTime() != null ? audio.getUploadTime() : new Date());
        song.setTotalPlayCount(0L);
        song.setTotalLikeCount(0L);
        song.setIsActive(true);

        return song;
    }

    /**
     * 更新歌曲信息
     * @return 是否进行了更新
     */
    private boolean updateSongInfo(Song song, AudioInfoDTO audio) {
        boolean updated = false;

        // 更新封面（如果新封面不为空且与旧的不同）
        if (audio.getCoverUrl() != null && !audio.getCoverUrl().isEmpty()) {
            if (song.getCoverUrl() == null || !song.getCoverUrl().equals(audio.getCoverUrl())) {
                song.setCoverUrl(audio.getCoverUrl());
                updated = true;
            }
        }

        // 更新时长
        if (audio.getDuration() != null) {
            if (song.getDuration() == null || !song.getDuration().equals(audio.getDuration())) {
                song.setDuration(audio.getDuration());
                updated = true;
            }
        }

        // 更新格式
        if (audio.getAudioFormat() != null && !audio.getAudioFormat().isEmpty()) {
            if (song.getFormat() == null || !song.getFormat().equalsIgnoreCase(audio.getAudioFormat())) {
                song.setFormat(audio.getAudioFormat());
                updated = true;
            }
        }

        // 更新文件大小
        if (audio.getAudioSize() != null) {
            if (song.getFileSize() == null || !song.getFileSize().equals(audio.getAudioSize())) {
                song.setFileSize(audio.getAudioSize());
                updated = true;
            }
        }

        // 更新歌曲名和艺术家（谨慎更新，因为这些信息可能已在数据库中被修改）
        // 这里只更新如果原信息是默认值或明显错误
        if (audio.getName() != null && !audio.getName().isEmpty()) {
            if (song.getSongName() == null ||
                    song.getSongName().equals("未知歌曲") ||
                    song.getSongName().startsWith("未知")) {
                song.setSongName(audio.getName());
                updated = true;
            }
        }

        if (audio.getArtist() != null && !audio.getArtist().isEmpty()) {
            if (song.getArtist() == null ||
                    song.getArtist().equals("未知歌手") ||
                    song.getArtist().startsWith("未知")) {
                song.setArtist(audio.getArtist());
                updated = true;
            }
        }

        if (updated) {
            song.setUpdatedAt(new Date());
        }

        return updated;
    }

    /**
     * 获取数据库中的歌曲总数
     */
    public long getSongCount() {
        return songRepository.count();
    }

    /**
     * 获取活跃歌曲数量
     */
    public long getActiveSongCount() {
        return songRepository.countByIsActiveTrue();
    }

    /**
     * 清除不活跃的歌曲（OSS中已删除）
     * 注意：这个方法应该谨慎使用，因为OSS中删除的文件可能在其他地方仍有引用
     */
    @Transactional
    public int cleanupInactiveSongs() {
        // 获取所有歌曲
        List<Song> allSongs = songRepository.findAll();
        int cleanupCount = 0;

        for (Song song : allSongs) {
            if (song.getIsActive() != null && song.getIsActive()) {
                // 检查OSS中是否还存在该文件
                boolean existsInOss = ossService.fileExists(song.getAudioUrl());
                if (!existsInOss) {
                    // OSS中已删除，标记为不活跃
                    song.setIsActive(false);
                    song.setUpdatedAt(new Date());
                    songRepository.save(song);
                    cleanupCount++;
                    System.out.println("标记为不活跃: " + song.getSongName() + " - OSS文件不存在: " + song.getAudioUrl());
                }
            }
        }

        System.out.println("清理完成，标记了 " + cleanupCount + " 首不活跃歌曲");
        return cleanupCount;
    }

    /**
     * 重置歌曲的播放和点赞统计（用于测试或重置）
     */
    @Transactional
    public int resetSongStats() {
        List<Song> allSongs = songRepository.findAll();
        int resetCount = 0;

        for (Song song : allSongs) {
            if (song.getTotalPlayCount() > 0 || song.getTotalLikeCount() > 0) {
                song.setTotalPlayCount(0L);
                song.setTotalLikeCount(0L);
                song.setUpdatedAt(new Date());
                songRepository.save(song);
                resetCount++;
            }
        }

        System.out.println("重置了 " + resetCount + " 首歌曲的统计信息");
        return resetCount;
    }

    /**
     * 修复歌曲信息（尝试从文件名解析歌曲名和艺术家）
     */
    @Transactional
    public int fixSongInfoFromFileName() {
        List<Song> allSongs = songRepository.findAll();
        int fixedCount = 0;

        for (Song song : allSongs) {
            // 检查是否需要修复（歌曲名或艺术家是默认值）
            boolean needsFix = (song.getSongName() == null ||
                    song.getSongName().equals("未知歌曲") ||
                    song.getArtist() == null ||
                    song.getArtist().equals("未知歌手"));

            if (needsFix && song.getOssKey() != null) {
                // 从OSS key（文件名）尝试解析
                String fileName = song.getOssKey();
                int lastSlashIndex = fileName.lastIndexOf('/');
                if (lastSlashIndex != -1) {
                    fileName = fileName.substring(lastSlashIndex + 1);
                }

                // 去掉扩展名
                int dotIndex = fileName.lastIndexOf('.');
                if (dotIndex != -1) {
                    fileName = fileName.substring(0, dotIndex);
                }

                // 尝试解析歌曲名和艺术家（常见格式：歌曲名 - 艺术家）
                if (fileName.contains("-")) {
                    String[] parts = fileName.split("-");
                    if (parts.length >= 2) {
                        String songName = parts[0].trim();
                        String artist = parts[1].trim();

                        // 清理歌曲名中的括号内容
                        if (songName.contains("(")) {
                            songName = songName.substring(0, songName.indexOf("(")).trim();
                        }

                        song.setSongName(songName);
                        song.setArtist(artist);
                        song.setUpdatedAt(new Date());
                        songRepository.save(song);
                        fixedCount++;

                        System.out.println("修复歌曲信息: " + fileName + " -> " + songName + " - " + artist);
                    }
                }
            }
        }

        System.out.println("修复了 " + fixedCount + " 首歌曲的信息");
        return fixedCount;
    }

    /**
     * 获取同步状态报告
     */
    public String getSyncStatusReport() {
        StringBuilder report = new StringBuilder();

        // 数据库统计
        long totalSongs = getSongCount();
        long activeSongs = getActiveSongCount();

        report.append("=== 同步状态报告 ===\n");
        report.append("数据库歌曲总数: ").append(totalSongs).append("\n");
        report.append("活跃歌曲数: ").append(activeSongs).append("\n");
        report.append("不活跃歌曲数: ").append(totalSongs - activeSongs).append("\n");

        // 尝试从OSS获取最新数据
        try {
            List<AudioInfoDTO> ossAudioList = ossService.getAudioWithCoverList();
            report.append("OSS中的音频文件数: ").append(ossAudioList.size()).append("\n");

            // 统计未同步的文件
            int unsyncedCount = 0;
            for (AudioInfoDTO audio : ossAudioList) {
                String ossKey = extractOssKey(audio.getAudioUrl());
                if (ossKey != null && !ossKey.isEmpty()) {
                    Song existing = songRepository.findByOssKey(ossKey);
                    if (existing == null) {
                        unsyncedCount++;
                    }
                }
            }
            report.append("未同步到数据库的音频文件: ").append(unsyncedCount).append("\n");

        } catch (Exception e) {
            report.append("获取OSS数据失败: ").append(e.getMessage()).append("\n");
        }

        report.append("报告生成时间: ").append(new Date()).append("\n");

        return report.toString();
    }

    // ========== Dashboard统计方法 ==========
    // ===== ADDED: 获取所有歌曲总数（包括不活跃）=====
    public long getTotalSongCount() {
        return songRepository.count();
    }

    // ===== KEPT: 原有的 getActiveSongCount 已在上方定义，此处不再重复 =====

    // ===== MODIFIED: getRecentUploadActivities 使用分页查询，注意确保 SongRepository 中存在相应方法 =====
    public List<ActivityDTO> getRecentUploadActivities(int limit) {
        Pageable pageable = PageRequest.of(0, limit, org.springframework.data.domain.Sort.by("uploadTime").descending());
        // 请确保 SongRepository 中存在方法：Page<Song> findByIsActiveTrueOrderByUploadTimeDesc(Pageable pageable)
        // 如果不存在，可以使用 List<Song> findByIsActiveTrueOrderByUploadTimeDesc() 然后手动截取，但分页更高效
        List<Song> songs = songRepository.findByIsActiveTrueOrderByUploadTimeDesc(pageable).getContent();
        List<ActivityDTO> activities = new ArrayList<>();
        for (Song song : songs) {
            ActivityDTO dto = new ActivityDTO();
            dto.setTime(song.getUploadTime() != null ? song.getUploadTime().toString() : "");
            dto.setUser(song.getArtist()); // 假设上传者是歌手
            dto.setAction("上传歌曲");
            dto.setDetails(song.getSongName());
            dto.setStatus("success");
            activities.add(dto);
        }
        return activities;
    }
}