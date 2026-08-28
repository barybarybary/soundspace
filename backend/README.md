# 🎵 SoundScape 音乐社交电商平台（后端）

基于 Spring Boot 3 的音乐社交电商后端：**听歌、歌单、实时聊天、社区发帖、商城购物、数据可视化**一体化。

> 前端项目见 [`../frontend`](../frontend)（Vue 2 + Element UI + ECharts）

## ✨ 核心功能

| 模块 | 功能 |
|------|------|
| 🎶 **音乐** | 歌曲播放/上传/下载、歌单创建与收藏、搜索、榜单、每日推荐、音乐人主页、音乐活动 |
| 💬 **社区** | 发帖/评论/话题/点赞/关注/举报、热榜排序（热度衰减算法）、内容审核 |
| 💬 **实时聊天** | WebSocket 一对一/群聊、在线状态、消息分享、历史记录（Redis）、@ 提醒 |
| 🛒 **商城** | 商品/品牌/店铺/分类、购物车、订单流转（待支付→已支付→发货→完成→退款）、支付宝支付、商家后台统计 |
| 📊 **后台分析** | 播放趋势、销售/订单统计、用户交互统计、管理端看板（ECharts 可视化） |
| 🔐 **用户体系** | 注册/登录/验证码/邮箱找回密码/手机绑定、用户/音乐人/商家/管理员多角色 |
| ☁️ **基础设施** | 阿里云 OSS 文件存储、Redis 缓存、邮件通知 |

## 🛠️ 技术栈

**后端**：Java 17 · Spring Boot 3.4.4 · Spring Data JPA · MySQL · Redis · WebSocket(STOMP) · 阿里云 OSS · 支付宝 SDK · Kaptcha 验证码 · springdoc-openapi

## 📈 项目规模

- 32 个 RESTful 控制器 · 370 个接口
- 37 张数据表（实体）
- 后端 34,000+ 行 Java 代码（241 个类）

> **支付说明**：`alipay.enabled` 默认为 `false`，走**模拟支付**（直接标记订单已支付），本地可完整演示订单流转；配置支付宝沙箱/商户密钥并置 `true` 走真实支付宝。

## 🏗️ 架构概览

```
前端 Vue (8080)
  │  /api 反向代理
  ▼
Spring Boot 后端 (8081)
  ├── Controller 层 —— 参数校验 / 统一异常处理
  ├── Service 层   —— 业务逻辑 / Redis 缓存 / 热度计分
  ├── Repository 层 —— Spring Data JPA
  ├── WebSocket   —— 实时聊天（STOMP）
  └── 外部服务     —— MySQL · Redis · 阿里云 OSS
```

详细架构与数据模型见 [docs/architecture.md](docs/architecture.md)

## 🚀 本地启动

### 环境要求
- JDK 17+
- MySQL 8.0（库名 `soundscape`）
- Redis 6+

### 后端
```bash
# 1. 复制本地密钥配置（仅本机，不入库）
#    将 application-local.yml 放在 src/main/resources/
# 2. 启动
mvn spring-boot:run
```

> 配置采用双文件拆分：`application.yml`（基础配置，可提交）+ `application-local.yml`（真实密钥，gitignore）。默认激活 `local` profile。

### 前端
```bash
cd ../frontend
npm install
npm run serve   # 默认 http://localhost:8080
```

### 接口文档
启动后访问：http://localhost:8081/swagger-ui.html

## 📁 目录结构

```
src/main/java/com/soundscape/
├── controller/   # 32 个 REST 控制器
├── service/      # 34 个业务服务
├── repository/   # 33 个 Spring Data JPA 仓库
├── entry/        # 37 个实体（JPA @Entity）
├── dto/          # 86 个请求/响应 DTO
├── config/       # OSS / 支付宝 / WebSocket / 验证码 / CORS 等配置
└── interceptor/  # 用户状态拦截器
```

## 📄 License

毕业设计作品，仅供学习交流。
