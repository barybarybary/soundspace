<template>
  <el-container :class="containerClass">
    <!-- 侧边栏导航 -->
    <el-aside width="220px" :class="sidebarClass">
      <div class="sidebar-logo">
        <i :class="logoIcon"></i>
        <span>{{ title }}</span>
      </div>
      <el-menu
        :default-active="defaultActive"
        :class="menuClass"
        :background-color="menuBgColor"
        text-color="#fff"
        active-text-color="#409EFF"
        router
      >
        <slot name="menu-items"></slot>
      </el-menu>
    </el-aside>

    <el-container>
      <!-- 顶部导航栏 -->
      <el-header :class="headerClass">
        <div class="header-right">
          <el-dropdown>
            <span :class="userClass">
              <div class="user-avatar">
                {{ userAvatar }}
              </div>
              {{ userName }}
            </span>
            <el-dropdown-menu slot="dropdown">
              <el-dropdown-item @click.native="handleLogout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 主内容区 -->
      <el-main :class="mainClass">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script>
export default {
  name: 'BaseAdminLayout',
  props: {
    title: {
      type: String,
      default: '管理后台'
    },
    logoIcon: {
      type: String,
      default: 'el-icon-setting'
    },
    defaultActive: {
      type: String,
      default: ''
    },
    userKey: {
      type: String,
      required: true
    },
    loginPath: {
      type: String,
      required: true
    },
    theme: {
      type: Object,
      default: () => ({
        containerClass: 'admin-container',
        sidebarClass: 'admin-sidebar',
        menuClass: 'admin-menu',
        headerClass: 'admin-header',
        mainClass: 'admin-main',
        userClass: 'admin-user',
        menuBgColor: '#2c3e50'
      })
    }
  },
  computed: {
    containerClass() {
      return this.theme.containerClass || 'admin-container';
    },
    sidebarClass() {
      return this.theme.sidebarClass || 'admin-sidebar';
    },
    menuClass() {
      return this.theme.menuClass || 'admin-menu';
    },
    headerClass() {
      return this.theme.headerClass || 'admin-header';
    },
    mainClass() {
      return this.theme.mainClass || 'admin-main';
    },
    userClass() {
      return this.theme.userClass || 'admin-user';
    },
    menuBgColor() {
      return this.theme.menuBgColor || '#2c3e50';
    },
    userName() {
      try {
        // 首先尝试从指定的userKey获取用户信息
        const userInfo = localStorage.getItem(this.userKey);
        if (userInfo) {
          const user = JSON.parse(userInfo);
          return user.username || user.shopName || '用户';
        }
        
        // 如果指定的userKey不存在，尝试从'user'键获取（适用于商家后台）
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          return user.username || user.shopName || '用户';
        }
      } catch (e) {
        console.error('Error parsing user info:', e);
      }
      return '用户';
    },
    userAvatar() {
      // 获取用户名称的首字母作为头像
      const name = this.userName;
      if (name) {
        return name.charAt(0).toUpperCase();
      }
      return '用';
    }
  },
  created() {
    // 验证登录状态
    try {
      // 对于商家后台，检查用户是否是商家且审核通过
      if (this.userKey === 'merchant') {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          // 检查用户类型：普通商家需要审核通过，官方商家直接通过
          if ((user.userType === 'merchant' && user.typeApplyStatus === 'approved') || user.userType === 'official_merchant') {
            // 商家用户且审核通过，或官方商家，允许访问
            return;
          }
        }
        // 不是商家或审核未通过，跳转到个人中心
        this.$router.push('/personal');
      } else {
        // 对于其他后台（如管理员），保持原有逻辑
        const userInfo = localStorage.getItem(this.userKey);
        if (!userInfo) {
          this.$router.push(this.loginPath);
        }
      }
    } catch (error) {
      console.error('验证登录状态失败:', error);
      // 出错时跳转到个人中心
      this.$router.push('/personal');
    }
  },
  methods: {
    handleLogout() {
      console.log('开始退出登录流程，userKey:', this.userKey);
      console.log('退出前localStorage内容:', Object.keys(localStorage));
      
      try {
        // 清除所有可能的用户相关信息
        localStorage.removeItem(this.userKey);
        localStorage.removeItem('admin');
        localStorage.removeItem('userInfo');
        localStorage.removeItem('token');
        localStorage.removeItem('merchant');
        
        // 清除所有sessionStorage中的相关数据
        sessionStorage.clear();
        
        console.log('清除后localStorage内容:', Object.keys(localStorage));
        
        // 显示成功消息
        if (this.$message) {
          this.$message.success('退出登录成功');
        }
        
        // 使用Vue Router进行跳转，确保路由状态正确
        setTimeout(() => {
          // 对于商家后台，退出后跳转到个人中心
          if (this.userKey === 'merchant') {
            console.log('即将跳转到个人中心');
            this.$router.replace('/personal').catch(() => {
              window.location.href = '/personal';
            });
          } else {
            // 对于其他后台，跳转到对应的登录页
            console.log('即将跳转到登录页:', this.loginPath);
            this.$router.replace(this.loginPath).catch(() => {
              window.location.href = this.loginPath;
            });
          }
        }, 100);
      } catch (error) {
        console.error('退出登录过程中发生错误:', error);
        if (this.$message) {
          this.$message.error('退出登录失败，请重试');
        }
        // 即使出错，也立即跳转
        setTimeout(() => {
          if (this.userKey === 'merchant') {
            this.$router.replace('/personal').catch(() => {
              window.location.href = '/personal';
            });
          } else {
            this.$router.replace(this.loginPath).catch(() => {
              window.location.href = this.loginPath;
            });
          }
        }, 50);
      }
    }
  }
};
</script>

<style scoped>
.admin-container,
.merchant-container {
  height: 100vh;
  overflow: hidden;
}

.admin-sidebar,
.merchant-sidebar {
  color: #fff;
  padding-top: 20px;
}

.admin-sidebar {
  background-color: #2c3e50;
}

.merchant-sidebar {
  background-color: #34495e;
}

.sidebar-logo {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 20px 20px;
  margin-bottom: 20px;
}

.admin-sidebar .sidebar-logo {
  border-bottom: 1px solid #384c63;
}

.merchant-sidebar .sidebar-logo {
  border-bottom: 1px solid #425669;
}

.sidebar-logo i {
  font-size: 24px;
  margin-right: 10px;
  color: #409EFF;
}

.admin-menu,
.merchant-menu {
  border-right: none;
}

.admin-header,
.merchant-header {
  background-color: #fff;
  border-bottom: 1px solid #e0e0e0;
  display: flex;
  justify-content: flex-end;
  align-items: center;
  padding: 0 20px;
}

.admin-user,
.merchant-user {
  cursor: pointer;
  font-size: 14px;
  display: flex;
  align-items: center;
}

.admin-user i,
.merchant-user i {
  margin-right: 5px;
  font-size: 18px;
}

.user-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background-color: #409EFF;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: bold;
  margin-right: 10px;
}

.admin-main,
.merchant-main {
  padding: 20px;
  background-color: #f5f7fa;
  overflow-y: auto;
}
</style>