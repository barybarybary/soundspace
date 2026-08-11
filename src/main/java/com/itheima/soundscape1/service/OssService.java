package com.itheima.soundscape1.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.*;
import com.itheima.soundscape1.dto.AudioInfoDTO;
import com.itheima.soundscape1.dto.SongInfoDTO;
import com.itheima.soundscape1.entry.OssFileInfo;
import com.itheima.soundscape1.entry.Song;
import com.itheima.soundscape1.repository.SongRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OssService {

    @Autowired
    private OSS ossClient;

    @Autowired
    private SongRepository songRepository;

    @Value("${aliyun.oss.bucket-name}")
    private String bucketName;

    @Value("${aliyun.oss.domain}")
    private String domain;

    // 定义文件夹常量 - 修改为支持多个目录
    private static final String AUDIO_OFFICIAL_FOLDER = "audios/official/";
    private static final String AUDIO_USER_FOLDER = "audios/user_uploads/";
    private static final String COVER_OFFICIAL_FOLDER = "images/covers/original/";
    private static final String COVER_USER_FOLDER = "images/covers/user/";

    // ========== 重构方法：从数据库获取音频信息 ==========

    /**
     * 获取音频文件和封面图片的完整信息 - 重构版（从数据库获取）
     */
    public List<AudioInfoDTO> getAudioWithCoverList() {
        List<AudioInfoDTO> result = new ArrayList<>();

        try {
            System.out.println("DEBUG: 开始从数据库获取音频列表...");

            // 1. 从数据库获取所有活跃歌曲
            List<Song> songs = songRepository.findByIsActiveTrueOrderByUploadTimeDesc();

            System.out.println("DEBUG: 成功获取数据库歌曲数量: " + songs.size());

            // 2. 转换为AudioInfoDTO
            for (int i = 0; i < songs.size(); i++) {
                Song song = songs.get(i);
                if (song == null) {
                    continue;
                }

                AudioInfoDTO audioInfo = convertSongToAudioInfoDTO(song, i + 1);
                result.add(audioInfo);
            }

            System.out.println("DEBUG: 最终返回给前端的歌曲数量: " + result.size());

        } catch (Exception e) {
            System.err.println("getAudioWithCoverList 异常: " + e.getMessage());
            e.printStackTrace();

            // 如果数据库查询失败，降级到原始的OSS方式
            return getAudioWithCoverListFromOss();
        }

        return result;
    }

    /**
     * 获取最新的音频文件（包含封面）- 重构版（从数据库获取）- 已修复随机化问题
     */
    public List<AudioInfoDTO> getLatestAudioWithCover(int limit) {
        List<AudioInfoDTO> result = new ArrayList<>();

        try {
            System.out.println("DEBUG: 开始从数据库获取最新音频列表，限制数量: " + limit);

            // 1. 从数据库获取最新的活跃歌曲
            List<Song> allSongs = songRepository.findByIsActiveTrueOrderByUploadTimeDesc();

            // 2. 如果数据库中没有歌曲，返回空列表
            if (allSongs.isEmpty()) {
                System.out.println("DEBUG: 数据库中没有活跃歌曲");
                return result;
            }

            // 3. 无论歌曲数量是否足够，都进行随机化处理
            List<Song> shuffledSongs = new ArrayList<>(allSongs);

            // 使用纳秒时间作为随机种子，确保每次调用都有不同的随机性
            long seed = System.nanoTime();
            System.out.println("DEBUG: 使用随机种子: " + seed);
            Collections.shuffle(shuffledSongs, new Random(seed));

            // 4. 限制返回数量
            int returnCount = Math.min(limit, shuffledSongs.size());
            System.out.println("DEBUG: 准备返回 " + returnCount + " 首歌曲");

            // 5. 转换为AudioInfoDTO
            for (int i = 0; i < returnCount; i++) {
                Song song = shuffledSongs.get(i);
                if (song != null) {
                    AudioInfoDTO audioInfo = convertSongToAudioInfoDTO(song, i + 1);
                    result.add(audioInfo);
                }
            }

            System.out.println("DEBUG: 成功返回 " + result.size() + " 首随机歌曲");

        } catch (Exception e) {
            System.err.println("getLatestAudioWithCover 异常: " + e.getMessage());
            e.printStackTrace();

            // 如果数据库查询失败，降级到原始的OSS方式
            return getLatestAudioWithCoverFromOss(limit);
        }

        return result;
    }

    /**
     * 将Song转换为AudioInfoDTO
     */
    private AudioInfoDTO convertSongToAudioInfoDTO(Song song, int index) {
        AudioInfoDTO audioInfo = new AudioInfoDTO();

        // 基本信息
        // 修复：Long转Integer，避免类型不匹配
        audioInfo.setId(song.getId() != null ? song.getId().intValue() : 0);
        audioInfo.setName(song.getSongName());
        audioInfo.setArtist(song.getArtist());

        // 文件信息
        if (song.getAudioUrl() != null && !song.getAudioUrl().isEmpty()) {
            String audioUrl = song.getAudioUrl();
            String fileName = audioUrl.substring(audioUrl.lastIndexOf("/") + 1);
            audioInfo.setOriginalFileName(fileName);
        } else {
            audioInfo.setOriginalFileName(song.getSongName() + ".flac");
        }

        audioInfo.setAudioUrl(song.getAudioUrl());
        audioInfo.setCoverUrl(song.getCoverUrl());
        audioInfo.setAudioSize(song.getFileSize());
        audioInfo.setAudioFormat(song.getFormat());

        // 时间信息
        if (song.getUploadTime() != null) {
            audioInfo.setUploadTime(song.getUploadTime());
        } else if (song.getCreatedAt() != null) {
            audioInfo.setUploadTime(song.getCreatedAt());
        } else {
            audioInfo.setUploadTime(new Date());
        }

        // 格式化文件大小
        if (song.getFileSize() != null) {
            audioInfo.setFileSizeFormatted(formatFileSize(song.getFileSize()));
        } else {
            audioInfo.setFileSizeFormatted("未知大小");
        }

        // 时长信息
        Integer duration = song.getDuration();
        if (duration != null) {
            // 验证时长合理性
            if (duration > 100000) { // 可能存的是毫秒
                duration = duration / 1000;
            }
            if (duration > 1800) { // 超过30分钟
                duration = 1800; // 限制为30分钟
            }
            if (duration <= 0) {
                duration = 180; // 默认3分钟
            }
        } else {
            duration = 180; // 默认3分钟
        }

        audioInfo.setDuration(duration);
        audioInfo.setDurationFormatted(formatDuration(duration));

        return audioInfo;
    }

    /**
     * 格式化文件大小
     */
    private String formatFileSize(Long size) {
        if (size == null) return "0B";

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
     * 格式化时长（秒 -> MM:SS）
     */
    private String formatDuration(Integer seconds) {
        if (seconds == null) return "3:00";

        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%d:%02d", minutes, secs);
    }

    // ========== 原始OSS方法（作为降级方案） ==========

    /**
     * 从OSS获取音频列表（原始实现，作为降级方案）
     */
    private List<AudioInfoDTO> getAudioWithCoverListFromOss() {
        System.out.println("WARN: 使用降级方案，从OSS直接获取音频列表");

        List<AudioInfoDTO> result = new ArrayList<>();

        try {
            // 1. 获取所有音频文件列表（官方 + 用户上传）
            List<OssFileInfo> officialAudioFiles = listFiles(AUDIO_OFFICIAL_FOLDER);
            List<OssFileInfo> userAudioFiles = listFiles(AUDIO_USER_FOLDER);

            List<OssFileInfo> allAudioFiles = new ArrayList<>();
            allAudioFiles.addAll(officialAudioFiles);
            allAudioFiles.addAll(userAudioFiles);

            // 2. 获取所有封面图片列表（官方 + 用户）
            List<OssFileInfo> officialCoverFiles = listFiles(COVER_OFFICIAL_FOLDER);
            List<OssFileInfo> userCoverFiles = listFiles(COVER_USER_FOLDER);

            List<OssFileInfo> allCoverFiles = new ArrayList<>();
            allCoverFiles.addAll(officialCoverFiles);
            allCoverFiles.addAll(userCoverFiles);

            // 3. 创建文件名到封面文件的映射
            Map<String, OssFileInfo> coverMap = new HashMap<>();
            for (OssFileInfo cover : allCoverFiles) {
                String key = cover.getFileName().replaceFirst("[.][^.]+$", "");
                coverMap.put(key, cover);
            }

            // 4. 匹配音频文件和封面图片
            for (int i = 0; i < allAudioFiles.size(); i++) {
                OssFileInfo audioFile = allAudioFiles.get(i);

                // 解析音频文件名，获取歌曲信息
                String audioNameWithoutExt = audioFile.getFileName().replaceFirst("[.][^.]+$", "");
                SongInfoDTO songInfo = parseSongInfo(audioFile.getFileName());

                // 查找对应的封面图片
                OssFileInfo coverFile = coverMap.get(audioNameWithoutExt);

                // 创建AudioInfoDTO
                AudioInfoDTO audioInfo = new AudioInfoDTO();
                audioInfo.setId(i + 1);
                audioInfo.setName(songInfo.getSongName());
                audioInfo.setArtist(songInfo.getSingerName());
                audioInfo.setOriginalFileName(audioFile.getFileName());
                audioInfo.setAudioUrl(audioFile.getFileUrl());
                audioInfo.setAudioSize(audioFile.getFileSize());
                audioInfo.setAudioFormat(audioFile.getFileExtension() != null ?
                        audioFile.getFileExtension().toUpperCase() : "未知");
                audioInfo.setUploadTime(audioFile.getUploadTime());
                audioInfo.setFileSizeFormatted(audioFile.getFileSizeFormatted());

                // 设置封面信息
                if (coverFile != null) {
                    audioInfo.setCoverUrl(coverFile.getFileUrl());
                    audioInfo.setCoverFormat(coverFile.getFileExtension() != null ?
                            coverFile.getFileExtension().toUpperCase() : "未知");
                } else {
                    // 如果没有对应封面，使用随机封面
                    audioInfo.setCoverUrl(generateRandomCoverUrl(songInfo.getSongName(), songInfo.getSingerName()));
                    audioInfo.setCoverFormat("随机");
                }

                // 估算音频时长
                Integer duration = estimateAudioDuration(audioFile.getFileSize(), audioFile.getFileExtension());
                audioInfo.setDuration(duration);
                audioInfo.setDurationFormatted(formatDuration(duration));

                result.add(audioInfo);
            }

            // 5. 按上传时间倒序排序
            result.sort((a, b) -> b.getUploadTime().compareTo(a.getUploadTime()));

        } catch (Exception e) {
            System.err.println("getAudioWithCoverListFromOss 异常: " + e.getMessage());
        }

        return result;
    }

    /**
     * 从OSS获取最新音频列表（原始实现，作为降级方案）- 已修复随机化问题
     */
    private List<AudioInfoDTO> getLatestAudioWithCoverFromOss(int limit) {
        System.out.println("WARN: 使用降级方案，从OSS直接获取最新音频列表");

        List<AudioInfoDTO> allAudios = getAudioWithCoverListFromOss();

        if (allAudios.isEmpty()) {
            return allAudios;
        }

        // 创建一个可修改的列表副本
        List<AudioInfoDTO> shuffledList = new ArrayList<>(allAudios);

        // 使用纳秒时间作为随机种子，确保每次调用都不同
        long seed = System.nanoTime();
        System.out.println("DEBUG(降级模式): 使用随机种子: " + seed);
        Collections.shuffle(shuffledList, new Random(seed));

        // 返回前limit个
        int returnCount = Math.min(limit, shuffledList.size());
        return shuffledList.subList(0, returnCount);
    }

    // ========== 以下是原有方法的实现，保持不变 ==========

    /**
     * 上传文件到OSS
     */
    public String uploadFile(MultipartFile file, String folder) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.trim().isEmpty()) {
            throw new IllegalArgumentException("文件名不能为空");
        }

        String fileExtension = "";
        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < originalFilename.length() - 1) {
            fileExtension = originalFilename.substring(dotIndex);
        }

        String uuid = UUID.randomUUID().toString().replace("-", "");
        String fileName = uuid + fileExtension;

        if (!folder.endsWith("/")) {
            folder = folder + "/";
        }

        String key = folder + fileName;

        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(file.getSize());
        metadata.setContentType(file.getContentType());

        try (InputStream inputStream = file.getInputStream()) {
            ossClient.putObject(bucketName, key, inputStream, metadata);
        }

        return domain + "/" + key;
    }

    /**
     * 上传文件到指定路径
     */
    public String uploadFileToPath(MultipartFile file, String filePath) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }

        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(file.getSize());
        metadata.setContentType(file.getContentType());

        try (InputStream inputStream = file.getInputStream()) {
            ossClient.putObject(bucketName, filePath, inputStream, metadata);
        }

        return domain + "/" + filePath;
    }

    /**
     * 复制文件
     */
    public void copyFile(String sourcePath, String destinationPath) {
        try {
            CopyObjectRequest copyObjectRequest = new CopyObjectRequest(
                    bucketName,
                    sourcePath,
                    bucketName,
                    destinationPath
            );
            ossClient.copyObject(copyObjectRequest);
        } catch (Exception e) {
            throw new RuntimeException("复制文件失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取文件大小
     */
    public Long getFileSize(String filePath) {
        try {
            ObjectMetadata metadata = ossClient.getObjectMetadata(bucketName, filePath);
            return metadata.getContentLength();
        } catch (Exception e) {
            throw new RuntimeException("获取文件大小失败: " + e.getMessage(), e);
        }
    }

    /**
     * 根据路径删除文件
     */
    public void deleteFileByPath(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            throw new IllegalArgumentException("文件路径不能为空");
        }

        try {
            ossClient.deleteObject(bucketName, filePath);
        } catch (Exception e) {
            throw new RuntimeException("删除文件失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取指定文件夹下的文件列表
     */
    public List<OssFileInfo> listFiles(String folder) {
        List<OssFileInfo> fileList = new ArrayList<>();

        try {
            if (!folder.endsWith("/")) {
                folder = folder + "/";
            }

            ListObjectsRequest request = new ListObjectsRequest(bucketName);
            request.setPrefix(folder);

            ObjectListing objectListing = ossClient.listObjects(request);
            List<OSSObjectSummary> objectSummaries = objectListing.getObjectSummaries();

            for (OSSObjectSummary objectSummary : objectSummaries) {
                String objectKey = objectSummary.getKey();

                // 跳过文件夹本身
                if (objectKey.equals(folder) || objectKey.endsWith("/")) {
                    continue;
                }

                String fileName = objectKey.substring(folder.length());
                if (fileName.contains("/")) {
                    fileName = fileName.substring(fileName.lastIndexOf("/") + 1);
                }

                String fileType = determineFileType(fileName);

                OssFileInfo fileInfo = new OssFileInfo(
                        fileName,
                        domain + "/" + objectKey,
                        objectSummary.getSize(),
                        objectSummary.getLastModified(),
                        fileType
                );

                // 只添加我们关心的文件类型
                if (!"other".equals(fileType)) {
                    fileList.add(fileInfo);
                }
            }

            // 处理分页
            String nextMarker = objectListing.getNextMarker();
            while (nextMarker != null && !nextMarker.isEmpty()) {
                request.setMarker(nextMarker);
                objectListing = ossClient.listObjects(request);
                objectSummaries = objectListing.getObjectSummaries();

                for (OSSObjectSummary objectSummary : objectSummaries) {
                    String objectKey = objectSummary.getKey();
                    if (objectKey.equals(folder) || objectKey.endsWith("/")) {
                        continue;
                    }

                    String fileName = objectKey.substring(folder.length());
                    if (fileName.contains("/")) {
                        fileName = fileName.substring(fileName.lastIndexOf("/") + 1);
                    }

                    String fileType = determineFileType(fileName);
                    if (!"other".equals(fileType)) {
                        OssFileInfo fileInfo = new OssFileInfo(
                                fileName,
                                domain + "/" + objectKey,
                                objectSummary.getSize(),
                                objectSummary.getLastModified(),
                                fileType
                        );
                        fileList.add(fileInfo);
                    }
                }
                nextMarker = objectListing.getNextMarker();
            }

        } catch (Exception e) {
            System.err.println("OSS listFiles 错误: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("获取OSS文件列表失败: " + e.getMessage(), e);
        }

        return fileList;
    }

    /**
     * 解析歌曲信息
     */
    private SongInfoDTO parseSongInfo(String fileName) {
        SongInfoDTO songInfo = new SongInfoDTO();
        songInfo.setOriginalFileName(fileName);

        try {
            // 去掉扩展名
            String nameWithoutExt = fileName.replaceFirst("[.][^.]+$", "");

            // 使用 "-" 分割歌曲名和歌手
            String[] parts = nameWithoutExt.split("-");

            if (parts.length >= 2) {
                String songPart = parts[0].trim();
                String artistPart = parts[1].trim();

                // 解析歌曲名中的括号内容（语言版本）
                if (songPart.contains("(") && songPart.contains(")")) {
                    int start = songPart.indexOf("(");
                    int end = songPart.indexOf(")");

                    if (start < end) {
                        songInfo.setSongName(songPart.substring(0, start).trim());
                        songInfo.setLanguage(songPart.substring(start + 1, end).trim());
                    } else {
                        songInfo.setSongName(songPart);
                    }
                } else {
                    songInfo.setSongName(songPart);
                }

                // 解析歌手信息
                songInfo.setSingerName(artistPart);
                songInfo.setParsed(true);

            } else {
                // 如果没有"-"，整个文件名作为歌曲名
                songInfo.setSongName(nameWithoutExt);
                songInfo.setSingerName("未知歌手");
                songInfo.setParsed(false);
            }

        } catch (Exception e) {
            // 解析失败，使用文件名作为歌曲名
            String nameWithoutExt = fileName.replaceFirst("[.][^.]+$", "");
            songInfo.setSongName(nameWithoutExt);
            songInfo.setSingerName("未知歌手");
            songInfo.setParsed(false);
        }

        return songInfo;
    }

    /**
     * 估算音频时长（秒）
     */
    private Integer estimateAudioDuration(Long fileSize, String extension) {
        if (fileSize == null) return 180;

        // 根据文件格式和大小估算时长
        long bitrate;

        if (extension == null) {
            bitrate = 128;
        } else {
            switch (extension.toLowerCase()) {
                case "mp3":
                    bitrate = 128;
                    break;
                case "flac":
                    bitrate = 900;
                    break;
                case "wav":
                    bitrate = 1411;
                    break;
                case "m4a":
                case "aac":
                    bitrate = 96;
                    break;
                default:
                    bitrate = 128;
            }
        }

        // 计算时长：文件大小(字节) * 8 / 比特率(bps)
        double duration = (fileSize * 8.0) / (bitrate * 1000.0);
        return (int) Math.round(duration);
    }

    /**
     * 生成随机封面URL
     */
    private String generateRandomCoverUrl(String songName, String artist) {
        String seedString = songName + artist;
        int seed = Math.abs(seedString.hashCode()) % 1000;
        return String.format("https://picsum.photos/400/400?random=%d&grayscale&blur=1", seed);
    }

    /**
     * 判断文件类型
     */
    private String determineFileType(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return "other";
        }

        String lowerFileName = fileName.toLowerCase();

        // 音频文件
        if (lowerFileName.endsWith(".mp3") ||
                lowerFileName.endsWith(".flac") ||
                lowerFileName.endsWith(".wav") ||
                lowerFileName.endsWith(".m4a") ||
                lowerFileName.endsWith(".aac") ||
                lowerFileName.endsWith(".ogg") ||
                lowerFileName.endsWith(".wma")) {
            return "audio";
        }

        // 图片文件
        if (lowerFileName.endsWith(".jpg") ||
                lowerFileName.endsWith(".jpeg") ||
                lowerFileName.endsWith(".png") ||
                lowerFileName.endsWith(".gif") ||
                lowerFileName.endsWith(".bmp") ||
                lowerFileName.endsWith(".webp")) {
            return "image";
        }

        return "other";
    }

    /**
     * 从OSS删除文件
     */
    public void deleteFile(String fileUrl) {
        if (fileUrl == null || fileUrl.isEmpty()) {
            throw new IllegalArgumentException("文件URL不能为空");
        }

        if (!fileUrl.startsWith(domain)) {
            throw new IllegalArgumentException("无效的文件URL格式");
        }

        String key = fileUrl.substring(domain.length() + 1);
        ossClient.deleteObject(bucketName, key);
    }

    /**
     * 检查文件是否存在
     */
    public boolean fileExists(String fileUrl) {
        try {
            if (fileUrl == null || fileUrl.isEmpty() || !fileUrl.startsWith(domain)) {
                return false;
            }

            String key = fileUrl.substring(domain.length() + 1);
            return ossClient.doesObjectExist(bucketName, key);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 获取文件信息
     */
    public OssFileInfo getFileInfo(String fileUrl) {
        try {
            if (fileUrl == null || fileUrl.isEmpty() || !fileUrl.startsWith(domain)) {
                return null;
            }

            String key = fileUrl.substring(domain.length() + 1);
            ObjectMetadata metadata = ossClient.getObjectMetadata(bucketName, key);

            String fileName = key.substring(key.lastIndexOf("/") + 1);
            String fileType = determineFileType(fileName);

            OssFileInfo fileInfo = new OssFileInfo(
                    fileName,
                    fileUrl,
                    metadata.getContentLength(),
                    metadata.getLastModified(),
                    fileType
            );

            return fileInfo;
        } catch (Exception e) {
            throw new RuntimeException("获取文件信息失败: " + e.getMessage(), e);
        }
    }
}