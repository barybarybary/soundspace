<template>
  <BaseAdminLayout
    title="SoundSpace 管理后台"
    logo-icon="el-icon-music"
    default-active="dashboard"
    user-key="admin"
    login-path="/admin/login"
  >
    <template v-slot:menu-items>
      <el-menu-item index="/admin/dashboard">
        <i class="el-icon-data-analysis"></i>
        <span slot="title">数据看板</span>
      </el-menu-item>
      <el-menu-item index="/admin/user">
        <i class="el-icon-user"></i>
        <span slot="title">用户管理</span>
      </el-menu-item>
      <el-menu-item index="/admin/admin-management">
        <i class="el-icon-user-solid"></i>
        <span slot="title">管理员管理</span>
      </el-menu-item>

      <el-submenu index="/admin/music">
        <template slot="title">
          <i class="el-icon-headset"></i>
          <span>音乐管理</span>
        </template>
        <el-menu-item index="/admin/music">1. 音乐审核</el-menu-item>
        <el-menu-item index="/admin/music/songs">2. 歌曲管理</el-menu-item>
        <el-menu-item index="/admin/copyright">3. 版权管理</el-menu-item>
      </el-submenu>
      <el-submenu index="/admin/social-management">
        <template slot="title">
          <i class="el-icon-chat-dot-round"></i>
          <span>社交管理</span>
        </template>
        <el-menu-item index="/admin/social/content">1. 内容管理</el-menu-item>
        <el-menu-item index="/admin/social/report">2. 举报管理</el-menu-item>
        <el-menu-item index="/admin/social/topic">3. 话题管理</el-menu-item>
        <el-menu-item index="/admin/social/event">4. 活动管理</el-menu-item>
      </el-submenu>
      <el-submenu index="/admin/shop">
        <template slot="title">
          <i class="el-icon-shopping-bag-1"></i>
          <span>商城管理</span>
        </template>
        <el-menu-item index="/admin/shop/application">1. 店铺申请管理</el-menu-item>
        <el-menu-item index="/admin/shop/status">2. 店铺状态管理</el-menu-item>
        <el-menu-item index="/admin/shop/brand">3. 品牌管理</el-menu-item>
      </el-submenu>

    </template>
  </BaseAdminLayout>
</template>

<script>
import BaseAdminLayout from './BaseAdminLayout.vue';

export default {
  name: 'AdminLayout',
  components: {
    BaseAdminLayout
  },
  created() {
    this.checkAdminAuth();
  },
  methods: {
    checkAdminAuth() {
      // 尝试从localStorage获取管理员信息
      let adminInfo = localStorage.getItem('admin');
      let userInfo = localStorage.getItem('user');
      
      // 检查是否有管理员信息
      if (!adminInfo && !userInfo) {
        this.$router.push('/admin/login');
        return;
      }
      
      try {
        // 优先使用admin信息
        if (adminInfo) {
          const admin = JSON.parse(adminInfo);
          // 检查用户类型是否为管理员
          if (admin.userType === 'admin') {
            return; // 验证通过
          }
        }
        
        // 尝试从user信息中检查
        if (userInfo) {
          const user = JSON.parse(userInfo);
          // 检查用户类型是否为管理员
          if (user.userType === 'admin') {
            return; // 验证通过
          }
        }
        
        // 验证失败
        this.$message.warning('您不是管理员');
        localStorage.removeItem('admin');
        this.$router.push('/admin/login');
      } catch (e) {
        console.error('检查管理员权限失败:', e);
        localStorage.removeItem('admin');
        this.$router.push('/admin/login');
      }
    }
  }
};
</script>

<style scoped>
/* 特定样式可以在这里添加 */
</style>