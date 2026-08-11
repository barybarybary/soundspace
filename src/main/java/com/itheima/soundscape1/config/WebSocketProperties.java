package com.itheima.soundscape1.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * WebSocket配置属性类
 * 注意：移除了所有与CORS相关的配置，避免与Spring Boot原生配置冲突
 */
@Data
@Component
@ConfigurationProperties(prefix = "websocket")
public class WebSocketProperties {

    /**
     * WebSocket端点路径
     * 默认值：/ws-chat
     */
    private String endpoint = "/ws-chat";

    /**
     * 心跳发送间隔（毫秒）
     * 默认值：10000（10秒）
     */
    private long heartbeatInterval = 10000;

    /**
     * 消息大小限制（字节）
     * 默认值：65536（64KB）
     */
    private int messageSizeLimit = 65536;

    /**
     * 发送缓冲区大小限制（字节）
     * 默认值：524288（512KB）
     */
    private int sendBufferSizeLimit = 524288;

    /**
     * 接收缓冲区大小限制（字节）
     * 默认值：524288（512KB）
     */
    private int receiveBufferSizeLimit = 524288;

    /**
     * 发送超时时间（毫秒）
     * 默认值：15000（15秒）
     */
    private long sendTimeLimit = 15000;

    /**
     * 连接超时时间（毫秒）
     * 默认值：30000（30秒）
     */
    private long connectionTimeout = 30000;

    /**
     * 是否启用SockJS
     * 默认值：true
     */
    private boolean enableSockJS = true;

    /**
     * STOMP心跳设置 - 发送间隔（毫秒）
     * 默认值：10000（10秒）
     */
    private long stompHeartbeatSendInterval = 10000;

    /**
     * STOMP心跳设置 - 接收间隔（毫秒）
     * 默认值：10000（10秒）
     */
    private long stompHeartbeatReceiveInterval = 10000;

    /**
     * 是否启用STOMP心跳
     * 默认值：true
     */
    private boolean enableStompHeartbeat = true;

    /**
     * 是否启用消息大小限制
     * 默认值：true
     */
    private boolean enableMessageSizeLimit = true;

    /**
     * 是否记录WebSocket连接/断开日志
     * 默认值：true
     */
    private boolean logConnectionEvents = true;

    /**
     * 是否压缩消息
     * 默认值：true
     */
    private boolean enableCompression = true;

    /**
     * 最大会话数限制
     * 默认值：1000
     */
    private int maxSessions = 1000;

    /**
     * 是否启用用户目的地前缀
     * 默认值：true
     */
    private boolean enableUserDestination = true;

    /**
     * 用户目的地前缀
     * 默认值：/user
     */
    private String userDestinationPrefix = "/user";

    /**
     * 应用程序目的地前缀
     * 默认值：/app
     */
    private String applicationDestinationPrefixes = "/app";

    /**
     * 是否启用简单代理
     * 默认值：true
     */
    private boolean enableSimpleBroker = true;

    /**
     * 简单代理目的地前缀，多个用逗号分隔
     * 默认值：/topic,/queue
     */
    private String simpleBrokerPrefixes = "/topic,/queue";

    /**
     * 是否启用中继代理（用于集群）
     * 默认值：false
     */
    private boolean enableRelayBroker = false;

    /**
     * 中继代理主机
     * 默认值：localhost
     */
    private String relayHost = "localhost";

    /**
     * 中继代理端口
     * 默认值：61613
     */
    private int relayPort = 61613;

    /**
     * 中继代理用户名
     * 默认值：guest
     */
    private String relayLogin = "guest";

    /**
     * 中继代理密码
     * 默认值：guest
     */
    private String relayPasscode = "guest";

    /**
     * 是否启用系统心跳
     * 默认值：false
     */
    private boolean enableSystemHeartbeat = false;

    /**
     * 系统心跳发送间隔（毫秒）
     * 默认值：10000（10秒）
     */
    private long systemHeartbeatSendInterval = 10000;

    /**
     * 系统心跳接收间隔（毫秒）
     * 默认值：10000（10秒）
     */
    private long systemHeartbeatReceiveInterval = 10000;

    /**
     * 是否在断开连接时广播用户离线消息
     * 默认值：true
     */
    private boolean broadcastDisconnect = true;

    /**
     * 是否自动创建用户目的地
     * 默认值：true
     */
    private boolean autoCreateUserDestination = true;

    /**
     * 是否启用共享订阅
     * 默认值：false
     */
    private boolean enableSharedSubscription = false;

    /**
     * 共享订阅前缀
     * 默认值：/shared
     */
    private String sharedSubscriptionPrefix = "/shared";

    /**
     * 是否启用统计信息
     * 默认值：false
     */
    private boolean enableStats = false;

    /**
     * 是否启用消息跟踪
     * 默认值：false
     */
    private boolean enableTrace = false;

    /**
     * 消息序列化方式
     * 可选值：json, protobuf, xml
     * 默认值：json
     */
    private String messageSerializer = "json";

    /**
     * 是否启用SSL/TLS
     * 默认值：false
     */
    private boolean enableSsl = false;

    /**
     * SSL密钥库路径
     */
    private String sslKeyStore;

    /**
     * SSL密钥库密码
     */
    private String sslKeyStorePassword;

    /**
     * SSL密钥密码
     */
    private String sslKeyPassword;

    /**
     * SSL密钥库类型
     * 默认值：PKCS12
     */
    private String sslKeyStoreType = "PKCS12";

    /**
     * 获取简单代理目的地前缀数组
     * @return 目的地前缀数组
     */
    public String[] getSimpleBrokerPrefixesArray() {
        if (simpleBrokerPrefixes == null || simpleBrokerPrefixes.trim().isEmpty()) {
            return new String[]{"/topic", "/queue"};
        }
        return simpleBrokerPrefixes.split("\\s*,\\s*");
    }

    /**
     * 获取应用程序目的地前缀数组
     * @return 目的地前缀数组
     */
    public String[] getApplicationDestinationPrefixesArray() {
        if (applicationDestinationPrefixes == null || applicationDestinationPrefixes.trim().isEmpty()) {
            return new String[]{"/app"};
        }
        return applicationDestinationPrefixes.split("\\s*,\\s*");
    }
}