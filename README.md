# 🎵 SoundScape 音乐社交电商平台

> 一个前后端分离的全栈项目：**音乐社区 · 实时聊天 · 商城购物 · 支付宝支付 · 数据可视化**（毕业设计，可用作求职作品）

![Java 17](https://img.shields.io/badge/Java-17-orange?logo=java) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-green?logo=spring) ![Vue](https://img.shields.io/badge/Vue-2.6-42b983?logo=vuedotjs) ![MySQL](https://img.shields.io/badge/MySQL-8.0-4479a1?logo=mysql) ![Redis](https://img.shields.io/badge/Redis-red?logo=redis) ![WebSocket](https://img.shields.io/badge/WebSocket-STOMP-lightgrey)

## ✨ 技术亮点

**① 自研社区热度排序算法（权重 × 时间衰减，参数可配置）**
公式：`hotScore = (点赞×10 + 评论×8 + 分享×5 + 浏览×1 + 推荐加成) × max(decayFloor, 1 − 发布小时数/decayHours)`，默认 168 小时衰减窗口、0.1 衰减下限。权重、衰减窗口、推荐阈值全部通过 `@ConfigurationProperties` 抽到 `application.yml`，运营调整热度策略无需改代码。**修复「老帖霸榜」线上缺陷**：原定时任务只重算近 7 天帖子，导致 96% 老帖的 `hot_score` 永不衰减；改为按「过期时间」批量重算后，热榜 TOP5 从 20~147 天老帖（score≈6000）变为当天新帖（13000~17000），平均热度从 ~6000 回落到 1129，新帖重新获得上榜机会（[数据复盘](backend/docs/hot-score-decay-fix.md)）。

**② 性能优化：N+1 查询治理（50 万行实测 2~6ms）**
重构 Comment / Download / Playlist / Music / Follow 5 个 Service：从「每行 2 次查询」改为「批量查询 + GROUP BY 聚合」，数据库查询次数从 2×N 降至常数次（3 次）；`ORDER BY RAND()` 全表随机排序改为随机 id 偏移取值；盘点全库索引、补齐 2 个缺失索引（帖子按类型分页、搜索历史）。造数 50 万条播放记录后实测：播放量、最近播放等高频聚合查询稳定在 **2~6ms**（[性能基线](backend/docs/performance-baseline.md)）。

**③ WebSocket 实时聊天（STOMP 协议）**
一对一 / 群聊双模式，心跳保活（10s）；在线状态基于 Redis 心跳超时检测；消息支持分享歌曲 / 歌单 / 帖子 / 活动 / 话题卡片（跨类型资源解析）；聊天历史 Redis 存储 30 天 + 离线消息补推 + 未读提醒；服务端限制消息长度（64KB）与发送缓冲（512KB）防内存溢出。

**④ 电商订单流转 + 支付宝支付（含模拟开关）**
购物车 → 订单（收货地址 / 支付方式）→ 支付 → 发货 → 确认收货 → 退款全链路。订单状态机：待支付 / 已支付·待发货 / 已发货 / 已完成，支持货到付款（COD）与退款流转（退款中 / 已退款）；`payOrder` 幂等校验，防止重复扣款与重复发货。支付宝 SDK 集成含 **RSA2 签名验证 + 异步通知回调 + 同步查询回跳**；`alipay.enabled=false`（默认）走模拟支付直接标记支付成功，本地可完整演示下单流程。

**⑤ Redis 多场景缓存设计**
验证码 / 会话状态（Kaptcha、邮箱、手机绑定）、WebSocket 在线状态与聊天历史、每日分享 / 浏览计数、热门数据与限流计数，按数据特性配合过期策略控制内存，降低数据库压力。

**⑥ 数据可视化与后台分析**
播放行为埋点 → 播放趋势 / 歌曲分析 / 用户交互统计；订单销售统计（订单数 / 营收 / 趋势 / 分类分布）；管理端 ECharts 可视化看板与商家经营统计。

**⑦ 工程化与安全**
统一异常处理（`@RestControllerAdvice` + `BusinessException` → 统一 `ApiResponse`）+ DTO 层 Bean Validation；配置双文件拆分（`application.yml` 可提交 + `application-local.yml` 密钥 gitignore，密钥规则深度无关防误提交）；Kaptcha 图形验证码 + 邮箱验证码 + 手机绑定，用户 / 音乐人 / 商家 / 管理员多角色 + 入驻审核流；阿里云 OSS 直传 + 签名临时 URL（1 小时过期）下载。

## 🏗️ 架构

```
Vue 2 前端 (8080) ── /api 反向代理 + /ws-chat (STOMP) ──▶ Spring Boot 3 后端 (8081)
                                                            ├── Controller —— 参数校验 / 统一异常处理
                                                            ├── Service    —— 业务 / Redis 缓存 / 热度计分 / 订单流转
                                                            ├── Repository —— Spring Data JPA
                                                            └── MySQL · Redis · 阿里云 OSS · 支付宝
```

## 🛠️ 技术栈

**后端**：Java 17 · Spring Boot 3.4.4 · Spring Data JPA · MySQL · Redis · WebSocket(STOMP) · 阿里云 OSS · 支付宝 SDK · Kaptcha 验证码 · springdoc-openapi

**前端**：Vue 2.6 · Element UI · Vuex · Vue Router · Tailwind CSS · ECharts · STOMP WebSocket · axios

**规模**：32 个 REST 控制器 · 370 个接口 · 37 张数据表 · 后端 34,000+ 行 Java；前端 61 个页面

## 🚀 快速开始

| 模块 | 环境要求 | 启动 |
|---|---|---|
| [`backend/`](backend/README.md) | JDK 17 · MySQL 8 · Redis | `mvn spring-boot:run` |
| [`frontend/`](frontend/README.md) | Node.js + npm | `npm install && npm run serve` |

> 详细启动步骤与环境配置见各模块 README。

## 📁 目录结构

```
soundspace/
├── backend/     # Spring Boot 3 后端（32 控制器 / 370 接口 / 37 表）
└── frontend/    # Vue 2 前端（61 页面）
```

## 📚 文档

- [后端架构与数据模型](backend/docs/architecture.md)
- [性能优化基线（50 万行实测）](backend/docs/performance-baseline.md)
- [热度算法 Bug 复盘：老帖霸榜](backend/docs/hot-score-decay-fix.md)

## 📄 License

毕业设计作品，仅供学习交流。
