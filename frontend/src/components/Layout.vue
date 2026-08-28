<template>
  <div class="app-container">
    <!-- 左侧导航栏 -->
    <div class="sidebar" @mouseenter="expandSidebar" @mouseleave="collapseSidebar" :class="{ 'sidebar-expanded': isExpanded }">
      <div class="sidebar-header">
        <div class="logo">
          <span class="logo-full">SoundScape</span>
          <img src="@/image/logo.png" alt="SoundScape" class="logo-short">
        </div>
      </div>
      <div class="nav-items">
        <div class="nav-item">
          <router-link to="/" class="nav-link" :title="isExpanded ? '' : '首页'">
            <i class="el-icon-headset"></i>
            <span class="nav-text">首页</span>
          </router-link>
        </div>
        
        <div class="nav-item">
          <router-link to="/playlists/more" class="nav-link" :title="isExpanded ? '' : '更多歌单'">
            <i class="el-icon-folder-opened"></i>
            <span class="nav-text">更多歌单</span>
          </router-link>
        </div>
        
        <!-- 社区下拉菜单 -->
        <div class="nav-item community-nav" :class="{ 'menu-open': isCommunityOpen }">
          <div class="nav-link dropdown-trigger" @click="toggleCommunityMenu" :title="isExpanded ? '' : '社区'">
            <i class="el-icon-chat-dot-round"></i>
            <span class="nav-text">社区</span>
            <i class="el-icon-arrow-down dropdown-arrow" v-show="isExpanded" :class="{ 'rotated': isCommunityOpen }"></i>
          </div>
          <transition name="slide-down">
            <ul class="submenu" v-show="isCommunityOpen && isExpanded">
              <li @click="handleCommunityCommand('community')">
                <i class="el-icon-house"></i>
                <span>社区首页</span>
              </li>
              <li @click="handleCommunityCommand('following')">
                <i class="el-icon-user"></i>
                <span>关注</span>
              </li>
              <li @click="handleCommunityCommand('topics')">
                <i class="el-icon-chat-line-round"></i>
                <span>热门话题</span>
              </li>
            </ul>
          </transition>
        </div>

        <div class="nav-item">
          <router-link to="/shop" class="nav-link" :title="isExpanded ? '' : '商城'">
            <i class="el-icon-shopping-cart-2"></i>
            <span class="nav-text">商城</span>
            <span v-if="cartItemCount > 0" class="sidebar-cart-badge">{{ cartItemCount }}</span>
          </router-link>
        </div>
        <div class="nav-item">
          <router-link to="/recommend" class="nav-link" :title="isExpanded ? '' : '今日推荐'">
            <i class="el-icon-present"></i>
            <span class="nav-text">今日推荐</span>
          </router-link>
        </div>
        <div class="nav-item">
          <router-link to="/notifications" class="nav-link" :title="isExpanded ? '' : '通知'">
            <i class="el-icon-bell"></i>
            <span class="nav-text">通知</span>
            <span v-if="unreadCount > 0" class="sidebar-notification-badge">{{ unreadCount }}</span>
          </router-link>
        </div>
        
        <!-- 用户菜单 - 保留原有后端接口集成 -->
        <div class="nav-item user-nav" :class="{ 'menu-open': isUserMenuOpen }">
          <div class="nav-link dropdown-trigger user-nav-link" @click="toggleUserMenu" :title="isExpanded ? '' : (username ? username : '用户')">
            <div class="user-info-compact">
              <div class="user-avatar-container">
                <el-avatar :size="32" :src="userAvatar" class="user-avatar-small" @error="handleAvatarError">{{ userAvatarText }}</el-avatar>
              </div>
              <div class="user-details" v-show="isExpanded">
                <span class="user-name">{{ username || '用户' }}</span>
                <span class="user-role-badge">{{ userRoleDisplay }}</span>
              </div>
            </div>
            <i class="el-icon-arrow-down dropdown-arrow" v-show="isExpanded" :class="{ 'rotated': isUserMenuOpen }"></i>
          </div>
          <transition name="slide-down">
            <div class="user-menu-dropdown" v-show="isUserMenuOpen && isExpanded">
              <!-- 滚动区域 -->
              <div class="menu-scroll-area">
                <!-- 个人中心 -->
                <div class="menu-section">
                  <div class="section-title">个人中心</div>
                  <ul class="menu-list">
                    <li @click="handleCommand('profile')">
                      <i class="el-icon-user-solid"></i>
                      <span>个人主页</span>
                    </li>
                    <li @click="handleCommand('notifications')" class="notification-menu-item">
                      <div class="notification-item-content">
                        <i class="el-icon-bell"></i>
                        <span>消息通知</span>
                      </div>
                      <span v-if="unreadCount > 0" class="layout-notification-badge">{{ unreadCount }}</span>
                    </li>
                    <li @click="handleCommand('mylike')">
                      <i class="el-icon-star-on"></i>
                      <span>我的喜欢</span>
                    </li>
                    <li @click="handleCommand('recent')">
                      <i class="el-icon-time"></i>
                      <span>最近播放</span>
                    </li>
                    <li @click="handleCommand('following')">
                      <i class="el-icon-view"></i>
                      <span>我的关注</span>
                    </li>
                    <li @click="handleCommand('orders')">
                      <i class="el-icon-document"></i>
                      <span>我的订单</span>
                    </li>
                    <li @click="handleCommand('cart')" class="cart-menu-item">
                      <div class="cart-item-content">
                        <i class="el-icon-shopping-cart-2"></i>
                        <span>购物车</span>
                      </div>
                      <span v-if="cartItemCount > 0" class="layout-cart-badge">{{ cartItemCount }}</span>
                    </li>
                    <li v-if="userRole !== 'merchant' && userRole !== 'official_merchant'" @click="handleCommand('creator')">
                      <i class="el-icon-magic-stick"></i>
                      <span>创作者中心</span>
                    </li>
                  </ul>
                </div>
                

                

                
                <!-- 系统设置 -->
                <div class="menu-section">
                  <div class="section-title">系统设置</div>
                  <ul class="menu-list">
                    <li @click="handleCommand('settings')">
                      <i class="el-icon-setting"></i>
                      <span>设置</span>
                    </li>
                    <li class="menu-divider"></li>
                    <li @click="handleCommand('switch')">
                      <i class="el-icon-switch-button"></i>
                      <span>切换用户</span>
                    </li>
                    <li @click="handleCommand('logout')">
                      <i class="el-icon-close"></i>
                      <span>退出登录</span>
                    </li>
                  </ul>
                </div>
              </div>
            </div>
          </transition>
        </div>
      </div>
    </div>

    <!-- 主要内容区 -->
    <div class="main-content" :class="{ 'content-expanded': isExpanded, 'no-bottom-padding': isPlayerPage }">
      <router-view />
    </div>
    
    <!-- 迷你播放器 -->
    <MiniPlayer v-if="!isPlayerPage" />
    

  </div>
</template>

<script>
import MiniPlayer from './MiniPlayer.vue'

export default {
  name: 'AppLayout',
  components: {
    MiniPlayer
  },
  computed: {
        isPlayerPage() {
            return this.$route.path.startsWith('/player');
        },
        userRoleDisplay() {
            const roles = {
                user: '普通用户',
                musician: '音乐人',
                merchant: '商家',
                official_merchant: '官方商家'
            };
            return roles[this.userRole] || '普通用户';
        },
        unreadCount() {
            return this.$store.getters.unreadNotificationCount || 0;
        },
    userAvatar() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          // 优先使用 avatarUrl，如果没有则使用 avatar
          let avatarUrl = user.avatarUrl || user.avatar;
          
          return avatarUrl;
        }
      } catch (error) {
        console.error('获取头像失败:', error);
      }
      
      return '';
    },
    userAvatarText() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          const username = user.username || user.name || user.userName || user.nickname || '';
          return username.charAt(0).toUpperCase();
        }
      } catch (error) {
        console.error('获取用户名失败:', error);
      }
      return 'U';
    },
    isMobile() {
      return window.innerWidth <= 768;
    }
  },
  data() {
    return {
      searchKeyword: '',
      username: '',
      userRole: 'user', // 用户角色，从后端获取
      cartItemCount: 0,
      isExpanded: false,
      autoCollapseTimer: null,
      isCommunityOpen: false,
      isUserMenuOpen: false,
      showPublishButton: false

    };
  },
  methods: {
    // 加载用户信息
    loadUserInfo() {
      try {
        const userData = localStorage.getItem('user');
        console.log('从localStorage获取的用户数据:', userData);
        if (userData) {
          const parsedUser = JSON.parse(userData);
          console.log('解析后的用户对象:', parsedUser);
          
          // 尝试多种可能的用户名字段
          this.username = parsedUser.username || parsedUser.name || parsedUser.userName || parsedUser.nickname || '';
          this.userRole = parsedUser.role || parsedUser.userRole || parsedUser.userType || 'user';
          
          // 确保userRole是有效的值
          if (!['user', 'musician', 'merchant', 'official_merchant'].includes(this.userRole)) {
            this.userRole = 'user';
          }
          
          console.log('用户信息已加载:', { 
            username: this.username, 
            role: this.userRole,
            roleDisplay: this.userRoleDisplay,
            avatarUrl: parsedUser.avatarUrl || parsedUser.avatar 
          });
          

          
          // 触发头像更新，确保侧边栏头像刷新
          this.$forceUpdate();
        } else {
          this.username = '';
          this.userRole = 'user';
          console.log('未找到用户数据');
        }
      } catch (error) {
        console.error('解析用户信息失败:', error);
        localStorage.removeItem('user');
        this.username = '';
        this.userRole = 'user';
        this.showPublishButton = false;
      }
    },
    
    // 处理用户信息更新事件
    handleUserInfoUpdated(userData) {
      console.log('收到用户信息更新事件:', userData);
      this.loadUserInfo();
      // 强制更新UI以确保头像刷新
      this.$forceUpdate();
    },
    
    // 处理登录成功事件
    handleLoginSuccess(userData) {
      console.log('收到登录成功事件:', userData);
      this.loadUserInfo();
    },
    
    // 处理头像加载错误
    handleAvatarError(event) {
      console.log('侧边栏头像加载失败，清空src以显示文本');
      // 清空src以显示文本
      event.target.src = '';
    },
    
    handleCommand(command) {
      let targetPath = '';
      
      if (command === 'logout') {
        this.username = '';
        this.userRole = 'user';
        // 清除所有与用户相关的localStorage项
        localStorage.removeItem('user');
        localStorage.removeItem('userId');
        localStorage.removeItem('userInfo');
        localStorage.removeItem('testUserId');
        localStorage.removeItem('userState');
        // 清除store中的用户状态
        this.$store.commit('logoutUser');
        this.$router.push('/login');
      } else if (command === 'switch') {
        this.username = '';
        this.userRole = 'user';
        // 清除所有与用户相关的localStorage项
        localStorage.removeItem('user');
        localStorage.removeItem('userId');
        localStorage.removeItem('userInfo');
        localStorage.removeItem('testUserId');
        localStorage.removeItem('userState');
        // 清除store中的用户状态
        this.$store.commit('logoutUser');
        this.$router.push('/login');
      } else if (command === 'profile') {
        targetPath = '/personal';
      } else if (command === 'notifications') {
        targetPath = '/notifications';
      } else if (command === 'mylike') {
        targetPath = '/mylike';
      } else if (command === 'recent') {
        targetPath = '/recent';
      } else if (command === 'following') {
        targetPath = '/following';
      } else if (command === 'orders') {
        targetPath = '/orders';
      } else if (command === 'cart') {
        targetPath = '/cart';
      } else if (command === 'creator') {
        // 根据用户角色跳转到不同的上传页面
        if (this.userRole === 'musician') {
          targetPath = '/creator/upload';
        } else {
          targetPath = '/upload';
        }
      } else if (command === 'settings') {
        targetPath = '/settings';
      } else if (command === 'shop-management') {
        targetPath = '/shop/manage';
      } else if (command === 'product-management') {
        targetPath = '/shop/products';
      } else if (command === 'order-processing') {
        targetPath = '/shop/orders';
      } else if (command === 'sales-data') {
        targetPath = '/shop/analytics';
      }
      
      // 检查当前路径是否与目标路径相同，避免重复导航错误
      if (targetPath && this.$route.path !== targetPath) {
        this.$router.push(targetPath);
      }
      
      // 点击后关闭菜单
      this.isUserMenuOpen = false;
    },
    
    // 处理社区下拉菜单命令
    handleCommunityCommand(command) {
      let targetPath = '';
      if (command === 'community') {
        targetPath = '/community';
      } else if (command === 'following') {
        targetPath = '/following';
      } else if (command === 'topics') {
        targetPath = '/hot-topics';
      }
      
      // 检查当前路径是否与目标路径相同，避免重复导航错误
      if (targetPath && this.$route.path !== targetPath) {
        this.$router.push(targetPath);
      }
      
      // 点击后关闭菜单
      this.isCommunityOpen = false;
    },
    
    // 切换社区菜单
    toggleCommunityMenu() {
      // 如果侧边栏是收起的，先展开侧边栏
      if (!this.isExpanded) {
        this.isExpanded = true;
        // 等待侧边栏展开动画完成后打开社区菜单
        setTimeout(() => {
          this.isCommunityOpen = !this.isCommunityOpen;
        }, 300);
      } else {
        this.isCommunityOpen = !this.isCommunityOpen;
      }
      
      // 如果打开社区菜单，关闭用户菜单
      if (this.isCommunityOpen) {
        this.isUserMenuOpen = false;
      }
    },
    
    // 切换用户菜单
    toggleUserMenu() {
      // 如果侧边栏是收起的，先展开侧边栏
      if (!this.isExpanded) {
        this.isExpanded = true;
        // 等待侧边栏展开动画完成后打开用户菜单
        setTimeout(() => {
          this.isUserMenuOpen = !this.isUserMenuOpen;
        }, 300);
      } else {
        this.isUserMenuOpen = !this.isUserMenuOpen;
      }
      
      // 如果打开用户菜单，关闭社区菜单
      if (this.isUserMenuOpen) {
        this.isCommunityOpen = false;
      }
    },
    

    
    // 更新购物车商品数量
    // 获取当前用户的购物车存储键名
    getCartStorageKey() {
      try {
        // 尝试从localStorage获取用户信息
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          const userId = user.id || user.userId;
          if (userId) {
            return `cartItems_${userId}`;
          }
        }
        // 尝试从Vuex获取用户信息
        if (this.$store && this.$store.state.currentUser) {
          const user = this.$store.state.currentUser;
          const userId = user.id || user.userId;
          if (userId) {
            return `cartItems_${userId}`;
          }
        }
        // 如果没有用户信息，使用默认键名
        return 'cartItems';
      } catch (error) {
        console.error('获取用户信息失败:', error);
        return 'cartItems';
      }
    },
    
    updateCartItemCount() {
      try {
        const storageKey = this.getCartStorageKey();
        const cartItems = localStorage.getItem(storageKey);
        if (cartItems) {
          const items = JSON.parse(cartItems);
          this.cartItemCount = items.reduce((total, item) => total + (item.quantity || 1), 0);
        } else {
          this.cartItemCount = 0;
        }
      } catch (e) {
        console.error('解析购物车数据失败', e);
        this.cartItemCount = 0;
      }
    },
    
    expandSidebar() {
      clearTimeout(this.autoCollapseTimer);
      this.isExpanded = true;

    },
    
    collapseSidebar() {
      // 如果下拉菜单打开，则不收起侧边栏
      if (this.isCommunityOpen || this.isUserMenuOpen) {
        return;
      }
      // 添加一点延迟，避免鼠标不小心移出时立即关闭
      this.autoCollapseTimer = setTimeout(() => {
        this.isExpanded = false;

      }, 300);
    },

    handleResize() {
      // 处理窗口大小变化
      console.log('窗口大小变化');
    },

  },
  created() {
    this.loadUserInfo();
    // 初始化购物车商品数量
    this.updateCartItemCount();
  },
  mounted() {
    window.addEventListener('storage', this.updateCartItemCount);
    this.$EventBus && this.$EventBus.$on('cartUpdated', this.updateCartItemCount);
    
    // 同步侧边栏状态到store，供MiniPlayer使用
    this.$store.commit('setSidebarExpanded', this.isExpanded);

    // 添加窗口大小变化监听
    window.addEventListener('resize', this.handleResize);
    
    // 检查用户是否已登录
    this.loadUserInfo();
    
    // 监听用户信息更新事件 - 新增代码
    this.$EventBus && this.$EventBus.$on('userInfoUpdated', this.handleUserInfoUpdated);
    this.$EventBus && this.$EventBus.$on('loginSuccess', this.handleLoginSuccess);
    
    // 监听自定义的头像更新事件
    this.$EventBus && this.$EventBus.$on('avatarUpdated', (avatarUrl) => {
      console.log('收到头像更新事件:', avatarUrl);
      // 重新加载用户信息以获取新头像
      this.loadUserInfo();
      // 强制更新UI
      this.$forceUpdate();
    });
    
    // 当从登录页面跳转到首页时，重新加载用户信息以确保显示最新用户名
    this.$watch('$route', (to, from) => {
      console.log('路由变化:', { from: from.path, to: to.path });
      
      if (from.path === '/login' && (to.path === '/' || to.path === '/home')) {
        console.log('从登录页面跳转到首页，重新加载用户信息');
        setTimeout(() => {
          this.loadUserInfo();
        }, 100);
      }
      
      // 当路由变化到首页时，重新加载用户信息以确保显示最新用户名
      if (to.path === '/' || to.path === '/home') {
        console.log('跳转到首页，重新加载用户信息');
        setTimeout(() => {
          this.loadUserInfo();
        }, 100);
      }
    });
  },
  watch: {
    // 监听侧边栏展开状态变化，同步到store
    isExpanded(newValue) {
      this.$store.commit('setSidebarExpanded', newValue);
      // 如果侧边栏收起，关闭所有下拉菜单
      if (!newValue) {
        this.isCommunityOpen = false;
        this.isUserMenuOpen = false;
      }
    },
    // 监听路由变化，确保头像同步
    '$route'(to, from) {
      // 当路由变化时，重新加载用户信息确保头像同步
      console.log('Route changed from', from?.name, 'to', to?.name);
      setTimeout(() => {
        this.loadUserInfo();
      }, 100);
    }
  },
  beforeDestroy() {
    window.removeEventListener('storage', this.updateCartItemCount);
    this.$EventBus && this.$EventBus.$off('cartUpdated', this.updateCartItemCount);
    clearTimeout(this.autoCollapseTimer);
    window.removeEventListener('resize', this.handleResize);
    
    // 移除事件监听 - 新增代码
    this.$EventBus && this.$EventBus.$off('userInfoUpdated', this.handleUserInfoUpdated);
    this.$EventBus && this.$EventBus.$off('loginSuccess', this.handleLoginSuccess);
    
    // 移除头像更新事件监听
    this.$EventBus && this.$EventBus.$off('avatarUpdated');
  }
};
</script>

<style scoped>
/* 原有样式保持不变 */
.app-container {
  display: flex;
  height: 100vh;
  background-color: var(--color-bg-primary);
}

.sidebar {
  width: 64px;
  background: var(--glass-bg-light);
  backdrop-filter: blur(var(--glass-blur));
  display: flex;
  flex-direction: column;
  height: 100vh;
  position: fixed;
  left: 0;
  top: 0;
  z-index: 1000;
  box-shadow: var(--glass-shadow);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  overflow: visible;
  border-right: 1px solid var(--glass-border);
}

.sidebar-expanded {
  width: 240px;
}

.sidebar-header {
  padding: 20px 15px;
  border-bottom: 1px solid var(--glass-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  position: relative;
  min-height: 60px;
}

.logo {
  font-weight: bold;
  color: var(--color-primary);
  white-space: nowrap;
  overflow: hidden;
  flex: 1;
}

.logo-full {
  display: inline-block;
  font-size: 20px;
  opacity: 0;
  transform: translateX(-10px);
  transition: all 0.3s ease;
}

.logo-short {
  display: inline-block;
  width: 32px;
  height: 32px;
  position: absolute;
  left: 16px;
  top: 50%;
  transform: translateY(-50%);
  transition: all 0.3s ease;
  object-fit: contain;
}

.sidebar-expanded .logo-full {
  opacity: 1;
  transform: translateX(0);
}

.sidebar-expanded .logo-short {
  opacity: 0;
  transform: translate(10px, -50%);
}

.expand-indicator {
  color: #666;
  transition: all 0.3s ease;
  transform: rotate(0deg);
  margin-left: 8px;
  flex-shrink: 0;
}

.expand-indicator .rotated {
  transform: rotate(-180deg);
}

.nav-items {
  flex: 1;
  padding: 20px 0;
  display: flex;
  flex-direction: column;
}

.nav-item {
  margin: 8px 12px;
}

/* 修复用户导航项在收起状态下的样式 */
.sidebar:not(.sidebar-expanded) .user-nav {
  margin: 12px 8px;
}

/* 修复用户头像在收起状态下的显示问题 - 关键修复 */
.sidebar:not(.sidebar-expanded) .user-nav-link {
  padding: 8px 4px !important;
  justify-content: center;
}

.sidebar:not(.sidebar-expanded) .user-avatar-small {
  width: 36px;
  height: 36px;
  margin: 0 auto;
  display: block;
}

/* 调整用户信息容器的间距 */
.sidebar:not(.sidebar-expanded) .user-info-compact {
  justify-content: center;
  gap: 0;
  padding: 0;
  width: 100%;
}

.user-info-compact {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
  overflow: hidden;
}

.user-avatar-small {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid var(--color-primary);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  flex-shrink: 0;
}

.user-avatar-text {
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  color: var(--color-text-primary);
  background-color: var(--color-bg-secondary);
}

.user-avatar-container {
  position: relative;
}

/* 侧边栏收起时调整用户头像大小和位置 - 修复遮挡问题 */
.sidebar:not(.sidebar-expanded) .user-avatar-small {
  width: 36px;
  height: 36px;
  margin: 0 auto;
  border-width: 2px;
}

.sidebar:not(.sidebar-expanded) .user-info-compact {
  justify-content: center;
  gap: 0;
  padding: 0;
  width: 100%;
}

.user-details {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  flex: 1;
  min-width: 0;
}

.user-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 100%;
}

.user-role-badge {
  padding: 2px 6px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 600;
  margin-top: 2px;
  background-color: #E9D8FD;
  color: #6B21A8;
}

.user-nav {
  position: relative;
}

.user-menu-dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  background: var(--glass-bg-white);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  box-shadow: var(--glass-shadow);
  z-index: 1100;
  margin-top: 8px;
  overflow: hidden;
  max-height: 500px;
  display: flex;
  flex-direction: column;
}

.user-info-card {
  display: flex;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid var(--glass-border);
  background: var(--glass-bg-light);
}

.user-avatar-medium {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid var(--color-primary);
  margin-right: 12px;
}

.user-info {
  flex: 1;
}

.user-info .user-name {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 4px;
}

.menu-scroll-area {
  flex: 1;
  overflow-y: auto;
  max-height: 400px;
  padding: 8px 0;
}

.menu-section {
  margin-bottom: 16px;
}

.section-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-secondary);
  padding: 8px 16px 4px;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.menu-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.menu-list li {
  display: flex;
  align-items: center;
  padding: 8px 16px;
  cursor: pointer;
  transition: all 0.2s ease;
  color: var(--color-text-primary);
}

.menu-list li:hover {
  background-color: rgba(108, 92, 231, 0.08);
  color: var(--color-primary);
}

.menu-list li i {
  margin-right: 8px;
  font-size: 16px;
  width: 20px;
  text-align: center;
}

.cart-menu-item,
.notification-menu-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.cart-item-content,
.notification-item-content {
  display: flex;
  align-items: center;
}

.layout-notification-badge {
  background-color: var(--color-error);
  color: var(--color-white);
  border-radius: 10px;
  padding: 2px 6px;
  font-size: 12px;
  min-width: 18px;
  text-align: center;
}

.layout-cart-badge {
  background-color: var(--color-warning);
  color: var(--color-white);
  border-radius: 10px;
  padding: 2px 6px;
  font-size: 12px;
  min-width: 18px;
  text-align: center;
}

.sidebar-cart-badge {
  background-color: var(--color-warning);
  color: var(--color-white);
  border-radius: 10px;
  padding: 2px 6px;
  font-size: 12px;
  min-width: 18px;
  text-align: center;
  margin-left: auto;
  opacity: 0;
  transform: translateX(-10px);
  transition: all 0.3s ease 0.1s;
}

.sidebar-notification-badge {
  background-color: var(--color-error);
  color: var(--color-white);
  border-radius: 10px;
  padding: 2px 6px;
  font-size: 12px;
  min-width: 18px;
  text-align: center;
  margin-left: auto;
  opacity: 0;
  transform: translateX(-10px);
  transition: all 0.3s ease 0.1s;
}

.sidebar-expanded .sidebar-cart-badge,
.sidebar-expanded .sidebar-notification-badge {
  opacity: 1;
  transform: translateX(0);
}

.menu-divider {
  height: 1px;
  background-color: var(--glass-border);
  margin: 8px 0;
  padding: 0 !important;
  cursor: default !important;
}

.role-switcher {
  padding: 8px 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.role-btn {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  border: 1px solid var(--glass-border);
  border-radius: 8px;
  background: transparent;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: all 0.2s ease;
  width: 100%;
}

.role-btn:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.role-btn.active {
  border-color: var(--color-primary);
  background: rgba(108, 92, 231, 0.08);
  color: var(--color-primary);
}

.role-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  border: 1px solid var(--color-text-disabled);
  margin-right: 8px;
  transition: all 0.2s ease;
}

.role-dot.active {
  background-color: var(--color-primary);
  border-color: var(--color-primary);
}

.nav-link {
  display: flex;
  align-items: center;
  padding: 12px 15px;
  color: var(--color-text-secondary);
  text-decoration: none;
  transition: all 0.3s ease;
  border-left: 3px solid transparent;
  border-radius: 6px;
  white-space: nowrap;
  overflow: hidden;
  cursor: pointer;
}

.nav-link:hover {
  background-color: rgba(108, 92, 231, 0.08);
  color: var(--color-primary);
  border-left-color: var(--color-primary);
  transform: translateX(2px);
}

.nav-link.router-link-active {
  background-color: rgba(108, 92, 231, 0.12);
  color: var(--color-primary);
  border-left-color: var(--color-primary);
}

.nav-link i {
  margin-right: 12px;
  font-size: 18px;
  width: 24px;
  text-align: center;
  flex-shrink: 0;
}

.nav-text {
  font-size: 14px;
  font-weight: 500;
  opacity: 0;
  transform: translateX(-10px);
  transition: all 0.3s ease 0.1s;
  white-space: nowrap;
}

.sidebar-expanded .nav-text {
  opacity: 1;
  transform: translateX(0);
}

.community-nav {
  position: relative;
}

.submenu {
  background: var(--glass-bg-white);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 8px;
  margin: 8px 12px;
  padding: 8px 0;
  box-shadow: var(--glass-shadow);
  list-style: none;
  overflow: hidden;
}

.submenu li {
  padding: 8px 16px;
  color: var(--color-text-primary);
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  font-size: 14px;
}

.submenu li:hover {
  background-color: rgba(108, 92, 231, 0.08);
  color: var(--color-primary);
}

.submenu li i {
  margin-right: 8px;
  font-size: 16px;
  width: 20px;
  text-align: center;
}

.dropdown-arrow {
  font-size: 12px;
  transition: transform 0.3s;
  margin-left: auto;
}

.menu-open .dropdown-arrow {
  transform: rotate(180deg);
}

.slide-down-enter-active {
  transition: all 0.3s ease-out;
}

.slide-down-leave-active {
  transition: all 0.2s ease-in;
}

.slide-down-enter-from {
  opacity: 0;
  transform: translateY(-10px);
}

.slide-down-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}

.main-content {
  flex: 1;
  margin-left: 64px;
  min-height: 100vh;
  background-color: var(--color-bg-primary);
  transition: margin-left 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  padding-bottom: 64px;
}

.main-content.no-bottom-padding {
  padding-bottom: 0;
}

.content-expanded {
  margin-left: 240px;
}

.menu-scroll-area::-webkit-scrollbar {
  width: 4px;
}

.menu-scroll-area::-webkit-scrollbar-track {
  background: transparent;
}

.menu-scroll-area::-webkit-scrollbar-thumb {
  background: var(--color-border);
  border-radius: 2px;
}

.menu-scroll-area::-webkit-scrollbar-thumb:hover {
  background: var(--color-text-disabled);
}



/* 原有响应式样式保持不变 */
@media (max-width: 768px) {
  .sidebar {
    width: 56px;
  }
  
  .sidebar-expanded {
    width: 220px;
  }
  
  .main-content {
    margin-left: 56px;
  }
  
  .content-expanded {
    margin-left: 220px;
  }
  
  .nav-link {
    padding: 10px 12px;
  }
  
  .nav-link i {
    font-size: 16px;
  }
  
  .user-menu-dropdown {
    max-height: 70vh;
  }
  
  .menu-scroll-area {
    max-height: calc(70vh - 80px);
  }
  
  /* 移动端修复用户头像显示 */
  .sidebar:not(.sidebar-expanded) .user-avatar-small {
    width: 32px;
    height: 32px;
  }
  
  .sidebar:not(.sidebar-expanded) .user-nav-link {
    padding: 6px 2px !important;
  }
}

@media (hover: none) and (pointer: coarse) {
  .sidebar {
    width: 240px;
  }
  
  .main-content {
    margin-left: 240px;
  }
  
  .nav-text,
  .user-name,
  .logo-full {
    opacity: 1;
    transform: translateX(0);
  }
  
  .logo-short {
    opacity: 0;
  }
}
</style>