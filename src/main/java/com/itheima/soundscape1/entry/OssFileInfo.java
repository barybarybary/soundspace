package com.itheima.soundscape1.entry;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@Data
public class OssFileInfo {
    /**
     * 文件名（不含路径）
     */
    private String fileName;

    /**
     * 完整的文件访问URL
     */
    private String fileUrl;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * 文件上传时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date uploadTime;

    /**
     * 文件类型：audio, image, other
     */
    private String fileType;

    /**
     * 文件扩展名
     */
    private String fileExtension;

    /**
     * 文件大小格式化字符串
     */
    private String fileSizeFormatted;

    public OssFileInfo() {
    }

    public OssFileInfo(String fileName, String fileUrl, Long fileSize, Date uploadTime, String fileType) {
        this.fileName = fileName;
        this.fileUrl = fileUrl;
        this.fileSize = fileSize;
        this.uploadTime = uploadTime;
        this.fileType = fileType;

        // 自动提取文件扩展名
        if (fileName != null && fileName.contains(".")) {
            this.fileExtension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        }

        // 格式化文件大小
        this.fileSizeFormatted = formatFileSize(fileSize);
    }

    private String formatFileSize(Long size) {
        if (size == null) return "0 B";

        if (size < 1024) {
            return size + " B";
        } else if (size < 1024 * 1024) {
            return String.format("%.2f KB", size / 1024.0);
        } else if (size < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", size / (1024.0 * 1024.0));
        } else {
            return String.format("%.2f GB", size / (1024.0 * 1024.0 * 1024.0));
        }
    }
}