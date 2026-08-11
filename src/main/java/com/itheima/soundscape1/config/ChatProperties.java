package com.itheima.soundscape1.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 聊天相关配置属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "chat")
public class ChatProperties {

    /**
     * 消息历史保留天数
     * 默认：30天
     */
    private int historyRetentionDays = 30;

    /**
     * 未读消息提醒阈值
     * 当未读消息达到此数量时提醒用户
     * 默认：20条
     */
    private int unreadReminderThreshold = 20;

    /**
     * 在线状态超时时间（秒）
     * 用户多久不活动标记为离线
     * 默认：300秒（5分钟）
     */
    private int onlineTimeoutSeconds = 300;

    /**
     * 消息最大长度（字符）
     * 默认：5000字符
     */
    private int messageMaxLength = 5000;

    /**
     * 分享链接有效时间（秒）
     * 默认：604800秒（7天）
     */
    private int shareUrlExpireSeconds = 604800;

    /**
     * 消息发送频率限制（秒）
     * 防止刷屏
     * 默认：1秒
     */
    private int sendRateLimitSeconds = 1;

    /**
     * 单次加载消息数量
     * 默认：50条
     */
    private int pageSize = 50;

    /**
     * 是否启用消息撤回
     * 默认：true
     */
    private boolean enableMessageRecall = true;

    /**
     * 消息撤回时间限制（秒）
     * 默认：120秒（2分钟）
     */
    private int recallTimeLimitSeconds = 120;

    /**
     * 是否启用消息已读回执
     * 默认：true
     */
    private boolean enableReadReceipt = true;

    /**
     * 是否启用消息已送达回执
     * 默认：true
     */
    private boolean enableDeliveryReceipt = true;

    /**
     * 是否启用输入状态显示
     * 默认：true
     */
    private boolean enableTypingIndicator = true;

    /**
     * 是否启用离线消息
     * 默认：true
     */
    private boolean enableOfflineMessages = true;

    /**
     * 离线消息保留天数
     * 默认：7天
     */
    private int offlineMessageRetentionDays = 7;

    /**
     * 消息加密开关
     * 默认：false
     */
    private boolean enableEncryption = false;

    /**
     * 是否保存聊天记录到数据库
     * 默认：true
     */
    private boolean saveToDatabase = true;

    /**
     * 是否启用消息审计日志
     * 默认：false
     */
    private boolean enableAuditLog = false;

    /**
     * 敏感词过滤开关
     * 默认：true
     */
    private boolean enableSensitiveWordFilter = true;

    /**
     * 文件上传大小限制（MB）
     * 默认：50MB
     */
    private int fileUploadSizeLimitMb = 50;

    /**
     * 支持的图片格式
     */
    private String[] allowedImageFormats = {"jpg", "jpeg", "png", "gif", "bmp", "webp"};

    /**
     * 是否压缩图片
     * 默认：true
     */
    private boolean compressImages = true;

    /**
     * 图片压缩质量（0-100）
     * 默认：80
     */
    private int imageCompressionQuality = 80;

    /**
     * 是否启用消息队列
     * 默认：false
     */
    private boolean enableMessageQueue = false;

    /**
     * 消息队列名称
     */
    private String messageQueueName = "chat-messages";

    /**
     * 是否启用消息持久化
     * 默认：true
     */
    private boolean enableMessagePersistence = true;

    /**
     * 消息清理任务执行时间（Cron表达式）
     * 默认：每天凌晨2点
     */
    private String cleanupCronExpression = "0 0 2 * * ?";

    /**
     * 是否自动删除过期消息
     * 默认：true
     */
    private boolean autoDeleteExpiredMessages = true;
}