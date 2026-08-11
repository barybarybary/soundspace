# SoundScape 系统架构

## 1. 总体架构

```
                        ┌─────────────────────────────┐
                        │       前端 Vue (8080)        │
                        │   Vue2 + ElementUI + ECharts │
                        └──────────────┬──────────────┘
                                       │ /api (proxy)   │ /ws-chat (STOMP)
                                       ▼                ▼
                        ┌──────────────────────────────────────┐
                        │        Spring Boot 后端 (8081)        │
                        │                                      │
                        │  ┌────────────────────────────────┐  │
                        │  │    Controller 层 (22 个)         │  │
                        │  │    · 参数校验 @Valid             │  │
                        │  │    · 统一异常处理 @RestControllerAdvice │
                        │  └──────────────┬─────────────────┘  │
                        │                 │                     │
                        │  ┌──────────────▼─────────────────┐  │
                        │  │    Service 层 (24 个)           │  │
                        │  │    · 业务逻辑 / 事务管理         │  │
                        │  │    · Redis 缓存 / 热度计分      │  │
                        │  └──────────────┬─────────────────┘  │
                        │                 │                     │
                        │  ┌──────────────▼─────────────────┐  │
                        │  │   Repository 层 (Spring Data JPA)│  │
                        │  └──────────────┬─────────────────┘  │
                        └─────────────────┼────────────────────┘
                                          │
              ┌───────────────┬───────────┴───────────┬──────────────┐
              ▼               ▼                       ▼              ▼
         ┌─────────┐    ┌─────────┐            ┌───────────┐   ┌────────────┐
         │  MySQL   │    │  Redis  │            │ 阿里云 OSS │   │ WebSocket  │
         │ 8.0 主库  │    │ 缓存/会话│            │ 文件存储   │   │ 聊天消息    │
         └─────────┘    └─────────┘            └───────────┘   └────────────┘
```

## 2. 模块划分

| 模块 | 关键类 | 职责 |
|------|--------|------|
| **音乐** | `MusicService` `PlaylistService` `SongSyncService` `UploadService` `DownloadService` | 歌曲播放/上传/下载、歌单、新歌同步、审核 |
| **社区** | `PostService` `CommentService` `TopicService` `LikeService` `FollowService` `HotScoreService` | 帖子/评论/话题/点赞/关注/热度排序 |
| **聊天** | `ChatService` `ChatShareService` `ChatWebSocketController` `OnlineUserService` | STOMP 实时聊天、消息分享、在线统计 |
| **用户** | `UserService` `UserController` `NotificationService` | 注册登录、验证码、密码找回、多角色 |
| **后台分析** | `AnalyticsService` `AdminUserController` `AdminPostController` | 播放趋势、用户交互统计、内容管理 |
| **基础** | `OssService` `OssController` `ResourceInfoService` | OSS 存储、跨资源分享解析 |

## 3. 核心数据模型（ER 概览）

```
User ──1:N──> CommunityPost ──1:N──> Comment
 │              │   │  │
 │              │   │  └──── N:1 ── Topic
 │              │   │
 │              │   └─────── M:N ── Like (点赞)
 │              │
 │              └────────── M:N ── Follow (关注, 双向)
 │
 ├──1:N──> Playlist ──M:N──> Song
 ├──1:N──> PlayRecord (播放记录)
 ├──1:N──> SearchHistory
 ├──1:N──> ChatMessage (聊天消息)
 └──1:N──> Notification

Song ──1:N──> Download / Upload
Event(音乐活动) ──1:N──> Follow
```

## 4. 关键技术点

### 4.1 热度排序（自研热度计分）
`HotScoreService` 维护帖子/话题热度值 `hotScore`：
- 点赞 +10、分享 +5、评论/浏览加权
- 结合时间衰减，防止"老帖常驻热榜"
- 支撑首页热门列表与社区排行榜

### 4.2 实时聊天（WebSocket STOMP）
- 端点 `/ws-chat`，心跳保活
- 聊天历史存 Redis（30 天过期），离线消息补推
- 在线用户统计 `OnlineUserService`
- 消息分享跨类型解析（歌曲/歌单/帖子/活动/话题）

### 4.3 缓存设计（Redis）
- 验证码、邮件验证码、会话状态存 Redis
- 每日分享/浏览计数、热门数据计数（限流与榜单）
- 聊天历史、在线状态、消息未读数

### 4.4 文件存储（阿里云 OSS）
- 歌曲音频、封面图、头像统一走 OSS
- 上传/下载 URL 带时效签名（`download.url.expire-time`）

### 4.5 安全
- Kaptcha 图形验证码、邮箱验证码双因子
- 手机绑定验证、角色权限（用户/音乐人/管理员）
- 用户状态拦截器（`UserStatusInterceptor`）统一校验

## 5. 部署拓扑（目标）

```
Nginx (HTTPS, 静态前端 + 反向代理 /api)
 ├── Vue dist 静态资源
 └── Spring Boot (8081)
      ├── MySQL 8.0
      └── Redis
```
