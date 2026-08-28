import Vue from 'vue'
import App from './App.vue'
import router from './router'
import store from './store'
import './router/permissionGuard'
import ElementUI from 'element-ui'
import 'element-ui/lib/theme-chalk/index.css'
import './assets/theme.css'
import './assets/dark-theme.css'
import './assets/tailwind.css'
import axios from 'axios'


// axios配置
// 修改为完整后端地址，直接访问后端服务，避免代理路径问题
axios.defaults.baseURL = process.env.VUE_APP_BASE_API || 'http://localhost:8081'
axios.defaults.timeout = 10000
axios.defaults.withCredentials = true   // 关键：允许跨域携带 Cookie
axios.defaults.headers.common['Content-Type'] = 'application/json'
axios.defaults.headers.common['Accept'] = 'application/json'

// 请求拦截器
axios.interceptors.request.use(
  config => {
    // 打印Cookie信息
    console.log('=== 请求拦截器 ===');
    console.log('当前Cookie:', document.cookie);
    console.log('请求URL:', config.url);
    
    // 获取并添加用户ID到请求头
    let userId = null;
    
    // 打印所有可能的localStorage用户信息，方便调试
    console.group('=== 用户ID获取调试信息 ===');
    console.log('localStorage中的user对象:', localStorage.getItem('user'));
    console.log('localStorage中的userId字段:', localStorage.getItem('userId'));
    console.log('localStorage中的userInfo字段:', localStorage.getItem('userInfo'));
    console.log('localStorage中的testUserId字段:', localStorage.getItem('testUserId'));
    console.log('localStorage中的token字段:', localStorage.getItem('token'));
    
    // 1. 从localStorage的user对象中获取用户ID
    const userStr = localStorage.getItem('user');
    if (userStr) {
      console.log('1. 尝试从user对象获取ID...');
      try {
        const user = JSON.parse(userStr);
        console.log('解析后的user对象:', user);
        // 检查各种可能的ID字段
        if (user.id) {
          userId = user.id;
          console.log('从user.id获取到ID:', userId);
        } else if (user.userId) {
          userId = user.userId;
          console.log('从user.userId获取到ID:', userId);
        } else if (user.user_id) {
          userId = user.user_id;
          console.log('从user.user_id获取到ID:', userId);
        } else {
          console.log('user对象中没有找到有效的ID字段');
        }
      } catch (e) {
        console.error('解析用户信息失败:', e);
      }
    } else {
      console.log('1. localStorage中没有user对象');
    }
    
    // 2. 从localStorage的userId字段获取
    if (!userId) {
      console.log('2. 尝试从userId字段获取ID...');
      userId = localStorage.getItem('userId');
      if (userId) {
        console.log('从userId字段获取到ID:', userId);
      } else {
        console.log('localStorage中没有userId字段');
      }
    }
    
    // 3. 从localStorage的userInfo字段获取
    if (!userId) {
      console.log('3. 尝试从userInfo字段获取ID...');
      const userInfoStr = localStorage.getItem('userInfo');
      if (userInfoStr) {
        try {
          const userInfo = JSON.parse(userInfoStr);
          console.log('解析后的userInfo对象:', userInfo);
          userId = userInfo.userid || userInfo.id;
          if (userId) {
            console.log('从userInfo获取到ID:', userId);
          } else {
            console.log('userInfo对象中没有找到有效的ID字段');
          }
        } catch (e) {
          console.error('解析userInfo失败:', e);
        }
      } else {
        console.log('localStorage中没有userInfo字段');
      }
    }
    
    // 4. 检查是否有特定的测试用户（用于开发）
    if (!userId) {
      console.log('4. 尝试从testUserId字段获取ID...');
      userId = localStorage.getItem('testUserId');
      if (userId) {
        console.log('从testUserId字段获取到ID:', userId);
      } else {
        console.log('localStorage中没有testUserId字段');
      }
    }
    
    // 最终结果
    console.log('最终获取的用户ID:', userId);
    
    // 如果获取到用户ID，添加到请求头
    if (userId) {
      config.headers['userid'] = userId;
      console.log('已将用户ID添加到请求头:', userId);
    } else {
      console.warn('未获取到用户ID，请求头中不会包含userid字段');
    }
    
    console.groupEnd();
    
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

// 响应拦截器
axios.interceptors.response.use(
  response => {
    return response
  },
  error => {
    console.log('=== 响应错误拦截器触发 ===');
    console.log('错误状态码:', error.response?.status);
    console.log('错误响应:', error.response);
    console.log('当前路径:', router.currentRoute.path);
    
    // 处理权限错误（包括用户被封禁的情况）
    if (error.response && error.response.status === 403) {
      console.log('处理 403 错误');
      // 清除登录状态
      localStorage.removeItem('user')
      localStorage.removeItem('userId')
      localStorage.removeItem('userInfo')
      // 清除Vuex中的用户状态
      store.commit('logoutUser')
      // 根据当前路径跳转到相应的登录页面
      const currentPath = router.currentRoute.path
      if (currentPath.startsWith('/admin') && currentPath !== '/admin/login') {
        router.push('/admin/login')
      } else if (currentPath.startsWith('/merchant') && currentPath !== '/merchant/login') {
        router.push('/merchant/login')
      } else if (currentPath !== '/login') {
        router.push('/login')
      }
    }
    // 处理未授权错误
    if (error.response && error.response.status === 401) {
      console.log('处理 401 错误');
      // 清除登录状态
      localStorage.removeItem('user')
      localStorage.removeItem('userId')
      localStorage.removeItem('userInfo')
      // 清除Vuex中的用户状态
      store.commit('logoutUser')
      // 根据当前路径跳转到相应的登录页面
      const currentPath = router.currentRoute.path
      if (currentPath.startsWith('/admin') && currentPath !== '/admin/login') {
        router.push('/admin/login')
      } else if (currentPath.startsWith('/merchant') && currentPath !== '/merchant/login') {
        router.push('/merchant/login')
      } else if (currentPath !== '/login') {
        router.push('/login')
      }
    }
    // 注意：不再对API请求的404错误进行页面跳转，让组件自己处理
    return Promise.reject(error)
  }
)

// 将axios挂载到Vue原型上
Vue.prototype.$axios = axios

// 创建事件总线
Vue.prototype.$EventBus = new Vue()

// 使用ElementUI
Vue.use(ElementUI)



// 加载主题设置
function loadThemeSettings() {
  const savedDarkMode = localStorage.getItem('darkMode') === 'true';
  const savedTheme = localStorage.getItem('theme') || 'default';
  const savedGlassOpacity = parseFloat(localStorage.getItem('glassOpacity')) || 0.8;
  
  // 应用深色模式
  if (savedDarkMode) {
    document.documentElement.classList.add('dark-mode');
  }
  
  // 应用主题色
  const themeColors = [
    { name: 'default', primary: '#6C5CE7', primaryDark: '#5649C4', gradient: 'linear-gradient(135deg, #A8D8EA, #AA96DA)' },
    { name: 'blue', primary: '#0984E3', primaryDark: '#0652DD', gradient: 'linear-gradient(135deg, #74B9FF, #0984E3)' },
    { name: 'green', primary: '#00B894', primaryDark: '#00A085', gradient: 'linear-gradient(135deg, #55EFCB, #00B894)' },
    { name: 'pink', primary: '#E84393', primaryDark: '#D63031', gradient: 'linear-gradient(135deg, #FD79A8, #E84393)' },
    { name: 'orange', primary: '#FD9644', primaryDark: '#FD7935', gradient: 'linear-gradient(135deg, #FECA57, #FD9644)' },
    { name: 'purple', primary: '#6C5CE7', primaryDark: '#5F44D3', gradient: 'linear-gradient(135deg, #A29BFE, #6C5CE7)' }
  ];
  
  const theme = themeColors.find(t => t.name === savedTheme);
  if (theme) {
    const root = document.documentElement;
    root.style.setProperty('--color-primary', theme.primary);
    root.style.setProperty('--color-primary-dark', theme.primaryDark);
    root.style.setProperty('--gradient-primary', theme.gradient);
  }
  
  // 应用玻璃态透明度
  const root = document.documentElement;
  if (savedDarkMode) {
    const bgLightOpacity = savedGlassOpacity * 0.9;
    const bgWhiteOpacity = savedGlassOpacity * 0.8;
    const bgWhiteLightOpacity = savedGlassOpacity * 0.5;
    
    root.style.setProperty('--glass-bg-light', `rgba(52, 73, 94, ${bgLightOpacity})`);
    root.style.setProperty('--glass-bg-white', `rgba(52, 73, 94, ${bgWhiteOpacity})`);
    root.style.setProperty('--glass-bg-white-light', `rgba(52, 73, 94, ${bgWhiteLightOpacity})`);
  } else {
    const bgLightOpacity = savedGlassOpacity;
    const bgWhiteOpacity = savedGlassOpacity;
    const bgWhiteLightOpacity = savedGlassOpacity;
    
    root.style.setProperty('--glass-bg-light', `rgba(247, 249, 252, ${bgLightOpacity})`);
    root.style.setProperty('--glass-bg-white', `rgba(255, 255, 255, ${bgWhiteOpacity})`);
    root.style.setProperty('--glass-bg-white-light', `rgba(255, 255, 255, ${bgWhiteLightOpacity})`);
  }
}

// 应用主题设置
loadThemeSettings()

Vue.config.productionTip = false

new Vue({
  router,
  store,
  render: h => h(App)
}).$mount('#app')