<template>
  <BaseAdminLayout
    title="商家管理中心"
    logo-icon="el-icon-shop"
    default-active="products"
    user-key="merchant"
    login-path="/merchant/login"
    :theme="merchantTheme"
  >
    <template v-slot:menu-items>
      <el-menu-item index="dashboard">
        <i class="el-icon-data-board"></i>
        <span slot="title">仪表盘</span>
      </el-menu-item>
      <el-menu-item index="products">
        <i class="el-icon-goods"></i>
        <span slot="title">商品管理</span>
      </el-menu-item>
      <el-menu-item index="orders">
        <i class="el-icon-shopping-cart"></i>
        <span slot="title">订单管理</span>
      </el-menu-item>
      <el-menu-item index="statistics">
        <i class="el-icon-data-analysis"></i>
        <span slot="title">数据统计</span>
      </el-menu-item>
      <el-menu-item index="settings">
        <i class="el-icon-setting"></i>
        <span slot="title">店铺设置</span>
      </el-menu-item>

    </template>
  </BaseAdminLayout>
</template>

<script>
import BaseAdminLayout from './BaseAdminLayout.vue';

export default {
  name: 'MerchantLayout',
  components: {
    BaseAdminLayout
  },
  computed: {
    merchantTheme() {
      return {
        containerClass: 'merchant-container',
        sidebarClass: 'merchant-sidebar',
        menuClass: 'merchant-menu',
        headerClass: 'merchant-header',
        mainClass: 'merchant-main',
        userClass: 'merchant-user',
        menuBgColor: '#34495e'
      };
    }
  }
};
</script>

<style scoped>
/* 特定样式可以在这里添加 */
</style>