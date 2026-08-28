<template>
  <div id="app">
    <!-- 全局错误处理组件 -->
    <global-error-handler />
    
    <!-- 路由视图 -->
    <router-view v-slot="{ Component }">
      <transition name="fade" mode="out-in">
        <keep-alive :include="keepAliveComponents">
          <component :is="Component" />
        </keep-alive>
      </transition>
    </router-view>
    
  </div>
</template>

<script>
import GlobalErrorHandler from './components/GlobalErrorHandler.vue'

export default {
  name: 'App',
  components: {
    GlobalErrorHandler
  },
  data() {
    return {
      keepAliveComponents: [
        'AdminDashboard',
        'MerchantDashboard',
        'MerchantProductManagement'
      ]
    }
  },
  created() {
    this.initializeApp()
  },
  methods: {
    initializeApp() {
      // 应用初始化逻辑
      console.log('应用初始化...')
      
      // 从localStorage恢复用户登录状态
      const userInfo = localStorage.getItem('userInfo')
      const token = localStorage.getItem('token')
      
      if (token && userInfo) {
        try {
          const parsedUserInfo = JSON.parse(userInfo)
          console.log('用户登录状态已恢复:', parsedUserInfo.role)
          // 这里可以将用户信息提交给Vuex store
          // this.$store.commit('user/SET_USER_INFO', parsedUserInfo)
          // this.$store.commit('user/SET_TOKEN', token)
        } catch (error) {
          console.error('解析用户信息失败:', error)
          // 清除无效的登录信息
          localStorage.removeItem('userInfo')
          localStorage.removeItem('token')
        }
      }
      
      // 注册离线事件监听
      window.addEventListener('online', this.handleNetworkChange)
      window.addEventListener('offline', this.handleNetworkChange)
    },
    handleNetworkChange() {
      const isOnline = navigator.onLine
      console.log('网络状态变化:', isOnline ? '在线' : '离线')
      
      // 可以在这里显示网络状态通知
      if (isOnline) {
        this.$message.success('网络连接已恢复')
      } else {
        this.$message.warning('网络连接已断开，请检查您的网络')
      }
    },
    beforeDestroy() {
      // 清理事件监听器
      window.removeEventListener('online', this.handleNetworkChange)
      window.removeEventListener('offline', this.handleNetworkChange)
    }
  }
}
</script>

<style>
/* 全局样式重置 */
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

html, body {
  height: 100%;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  font-size: 14px;
  line-height: 1.5;
  color: var(--color-text-primary, #303133);
  background-color: var(--color-bg-primary, #f5f7fa);
}

#app {
  height: 100%;
  min-height: 100vh;
}

/* 过渡动画 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

/* 滚动条样式 */
::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}

::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 4px;
}

::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 4px;
}

::-webkit-scrollbar-thumb:hover {
  background: #909399;
}

/* 通用工具类 */
.text-center {
  text-align: center;
}

.text-left {
  text-align: left;
}

.text-right {
  text-align: right;
}

.mt-10 {
  margin-top: 10px;
}

.mt-20 {
  margin-top: 20px;
}

.mb-10 {
  margin-bottom: 10px;
}

.mb-20 {
  margin-bottom: 20px;
}

/* 加载动画 */
.loading-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 200px;
}
</style>