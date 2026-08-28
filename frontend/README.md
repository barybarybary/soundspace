# 🎵 SoundScape 前端（Vue 2）

音乐社交电商平台的 Vue 2 前端：音乐播放、社区、实时聊天、商城购物、后台管理、数据可视化。

## 技术栈

Vue 2.6 · Element UI · Vuex · Vue Router · Tailwind CSS · ECharts · STOMP WebSocket · axios

## 本地开发

```bash
npm install
npm run serve    # 默认 http://localhost:8080
```

后端默认在 `http://localhost:8081`（通过 `axios` 的 `VUE_APP_BASE_API` 或 `main.js` 中的默认 `baseURL` 配置）。

## 构建

```bash
npm run build    # 输出到 dist/
```

## 目录

```
src/
├── view/        # 61 个页面组件
├── components/  # 布局 / 播放器 / 通用组件
├── router/      # 路由 + 权限守卫
├── store/       # Vuex 状态
└── utils/       # 工具
```
