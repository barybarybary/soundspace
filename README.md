# 🎵 SoundScape 音乐社交电商平台

一个基于 Spring Boot 3 + Vue 2 的全栈项目：**音乐社区、实时聊天、商城购物、后台分析**一体化平台（毕业设计）。

## 📁 仓库结构

```
soundspace/
├── backend/    # Spring Boot 3 后端（Java 17，约 3 万行）
└── frontend/   # Vue 2 前端（Element UI + ECharts，61 个页面）
```

## ✨ 核心功能

| 模块 | 功能 |
|------|------|
| 🎶 **音乐** | 歌曲播放/上传/下载、歌单、搜索、榜单、每日推荐、音乐人主页、音乐活动 |
| 💬 **社区** | 发帖/评论/话题/点赞/关注/举报、热榜排序（热度衰减算法）、内容审核 |
| 💬 **实时聊天** | WebSocket 一对一/群聊、在线状态、消息分享、历史记录（Redis）、@ 提醒 |
| 🛒 **商城** | 商品/品牌/店铺、购物车、订单流转（待支付→已支付→发货→完成→退款）、支付宝支付 |
| 📊 **后台分析** | 播放趋势、销售/订单统计、用户交互统计、管理端看板（ECharts 可视化） |
| 🔐 **用户体系** | 注册/登录/验证码/邮箱找回密码/手机绑定、用户/音乐人/商家/管理员多角色 |

## 🛠️ 技术栈

**后端**：Java 17 · Spring Boot 3.4.4 · Spring Data JPA · MySQL · Redis · WebSocket(STOMP) · 阿里云 OSS · 支付宝 SDK · Kaptcha 验证码 · springdoc-openapi

**前端**：Vue 2.6 · Element UI · Vuex · Vue Router · Tailwind CSS · ECharts · STOMP WebSocket

## 🚀 本地启动

后端和前端各自的环境要求与启动步骤见对应目录的 README：

- [`backend/README.md`](backend/README.md) —— JDK 17 + MySQL 8.0 + Redis
- [`frontend/README.md`](frontend/README.md) —— Node.js + npm

> **支付说明**：`alipay.enabled` 默认为 `false`，此时支付走**模拟支付**（直接标记订单已支付），便于本地完整演示下单→支付→订单流转；配置支付宝沙箱/商户密钥并置为 `true` 后走真实支付宝。

## 📄 License

毕业设计作品，仅供学习交流。
