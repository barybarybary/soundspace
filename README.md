# 🎵 SoundScape 音乐社交电商平台

> 一个前后端分离的全栈项目：**音乐社区 · 实时聊天 · 商城购物 · 支付宝支付 · 数据可视化**（毕业设计，可用作求职作品）

![Java 17](https://img.shields.io/badge/Java-17-orange?logo=java) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-green?logo=spring) ![Vue](https://img.shields.io/badge/Vue-2.6-42b983?logo=vuedotjs) ![MySQL](https://img.shields.io/badge/MySQL-8.0-4479a1?logo=mysql) ![Redis](https://img.shields.io/badge/Redis-red?logo=redis) ![WebSocket](https://img.shields.io/badge/WebSocket-STOMP-lightgrey)

## 📸 界面预览

<div align="center">
  <img src="screenshots/shot-1.png" width="49%" alt="界面 1"/>
  <img src="screenshots/shot-2.png" width="49%" alt="界面 2"/>
  <img src="screenshots/shot-3.png" width="49%" alt="界面 3"/>
  <img src="screenshots/shot-4.png" width="49%" alt="界面 4"/>
  <img src="screenshots/shot-5.png" width="49%" alt="界面 5"/>
  <img src="screenshots/shot-6.png" width="49%" alt="界面 6"/>
  <img src="screenshots/shot-7.png" width="49%" alt="界面 7"/>
  <img src="screenshots/shot-8.png" width="49%" alt="界面 8"/>
</div>

## ✨ 技术亮点

**① 自研社区热度排序算法**
「点赞 10 / 评论 8 / 分享 5 / 浏览 1」加权评分 × 168 小时时间衰减 + 推荐加成；权重、衰减窗口、推荐阈值全部参数化到 `application.yml`，运营可调无需改代码。修复「衰减只对近 7 天帖子生效导致老帖霸榜」缺陷——定时重算改为按过期时间批量处理，热榜真实反映当前热度（[Bug 复盘](backend/docs/hot-score-decay-fix.md)）。

**② 性能优化（50 万行数据实测）**
重构 5 个 Service（评论 / 下载 / 歌单 / 音乐 / 关注）的 N+1 查询，数据库查询次数从 2×N 降至常数次（批量查询 + GROUP BY 聚合）；`ORDER BY RAND()` 全表随机排序改为随机 id 偏移取值；补齐缺失索引。造数 50 万条播放记录后，高频聚合查询稳定在 **2~6ms**（[性能基线](backend/docs/performance-baseline.md)）。

**③ WebSocket 实时聊天（STOMP）**
一对一 / 群聊双模式，在线状态基于 Redis 心跳超时检测；历史消息 Redis 存储 30 天 + 未读提醒；消息支持分享歌曲、歌单卡片；服务端限制消息长度与缓冲区大小，防内存溢出。

**④ 电商订单流转 + 支付宝支付**
购物车 → 订单（收货地址 / 支付方式）→ 支付 → 发货 → 确认收货 → 退款全链路，订单状态机（待支付 / 已支付 / 待发货 / 已完成 / 退款）。支付宝 SDK 集成含**签名校验与异步回调**；`alipay.enabled=false` 时走模拟支付，便于本地完整演示下单流程。

**⑤ 工程化实践**
统一异常处理（`@RestControllerAdvice` + 业务异常体系）+ DTO 层 Bean Validation；配置双文件拆分（`application.yml` 可提交 + `application-local.yml` 密钥不入库）；用户 / 音乐人 / 商家 / 管理员多角色权限 + 入驻审核流。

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
