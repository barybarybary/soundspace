<template>
  <div class="merchant-shop-settings">
    <!-- 页面标题 -->
    <div class="page-header">
      <h1><i class="el-icon-setting"></i> 店铺设置</h1>
      <p class="subtitle">管理您的店铺基本信息</p>
    </div>

    <!-- 设置卡片容器 -->
    <div class="settings-content">
      <!-- 侧边导航 -->
      <div class="settings-sidebar">
        <div class="sidebar-card">
          <div class="sidebar-header">
            <h3><i class="el-icon-menu"></i> 设置导航</h3>
          </div>
          <ul class="sidebar-menu">
            <li 
              v-for="tab in tabs" 
              :key="tab.name"
              :class="{ active: activeTab === tab.name }"
              @click="activeTab = tab.name"
            >
              <i :class="tab.icon"></i>
              <span>{{ tab.label }}</span>
              <i class="el-icon-arrow-right arrow"></i>
            </li>
          </ul>
        </div>
      </div>

      <!-- 主内容区 -->
      <div class="settings-main">
        <div class="main-card">
          <!-- 基本信息 -->
          <div v-if="activeTab === 'basic'" class="tab-content">
            <div class="tab-header">
              <h2><i class="el-icon-info"></i> 基本信息</h2>
              <p class="tab-description">设置店铺的基本信息和联系方式</p>
              
              <!-- 店铺状态提示 -->
              <div v-if="shopInfo.status === 'active'" class="shop-status-badge">
                <el-tag type="success" size="small">
                  <i class="el-icon-success"></i> 店铺已激活
                </el-tag>
              </div>
              <div v-else-if="shopInfo.status === 'not_found'" class="shop-status-badge">
                <el-tag type="warning" size="small">
                  <i class="el-icon-warning"></i> 未找到店铺信息
                </el-tag>
              </div>
              <div v-else-if="shopInfo.status === 'error'" class="shop-status-badge">
                <el-tag type="danger" size="small">
                  <i class="el-icon-error"></i> 获取店铺信息失败
                </el-tag>
              </div>
            </div>
            
            <!-- 当前店铺信息展示 -->
            <div v-if="shopInfo.status === 'active'" class="current-shop-info">
              <el-alert
                title="当前店铺信息"
                type="info"
                :closable="false"
                show-icon
                style="margin-bottom: 20px;"
              >
                <div class="shop-info-details">
                  <div class="shop-info-item">
                    <span class="shop-info-label">店铺ID：</span>
                    <span class="shop-info-value">{{ shopInfo.id }}</span>
                  </div>
                  <div class="shop-info-item">
                    <span class="shop-info-label">店铺名称：</span>
                    <span class="shop-info-value" style="color: #409EFF;">{{ shopInfo.shopName }}</span>
                  </div>
                  <div class="shop-info-item">
                    <span class="shop-info-label">联系邮箱：</span>
                    <span class="shop-info-value">{{ shopInfo.email }}</span>
                  </div>
                </div>
              </el-alert>
            </div>
            
            <div class="form-section">
              <div class="section-header">
                <h3><i class="el-icon-office-building"></i> 店铺信息</h3>
              </div>
              
              <el-form :model="basicForm" :rules="basicRules" ref="basicForm" label-width="100px" class="compact-form">
                <div class="form-row">
                  <el-form-item label="店铺名称" prop="shopName">
                    <el-input 
                      v-model="basicForm.shopName" 
                      placeholder="请输入店铺名称"
                      size="medium"
                      clearable
                    >
                      <i slot="prefix" class="el-icon-shop"></i>
                    </el-input>
                  </el-form-item>
                </div>
                
                <div class="form-row">
                  <el-form-item label="联系邮箱" prop="email">
                    <el-input 
                      v-model="basicForm.email" 
                      placeholder="请输入联系邮箱"
                      size="medium"
                      clearable
                    >
                      <i slot="prefix" class="el-icon-message"></i>
                    </el-input>
                  </el-form-item>
                </div>
              </el-form>
            </div>
            
            <div class="form-actions">
              <el-button 
                type="primary" 
                @click="saveBasicSettings" 
                size="medium"
                class="save-btn"
              >
                <i class="el-icon-check"></i> 保存设置
              </el-button>
              <el-button 
                @click="resetBasicForm" 
                size="medium"
                class="reset-btn"
              >
                <i class="el-icon-refresh"></i> 重置
              </el-button>
            </div>
          </div>

          <!-- 配送设置 -->
          <div v-if="activeTab === 'shipping'" class="tab-content">
            <div class="tab-header">
              <h2><i class="el-icon-truck"></i> 配送设置</h2>
              <p class="tab-description">配置配送方式</p>
            </div>
            
            <div class="form-section">
              <div class="section-header">
                <h3><i class="el-icon-set-up"></i> 配送方式</h3>
              </div>
              
              <div class="shipping-methods">
                <el-checkbox-group v-model="shippingForm.deliveryMethods">
                  <div class="delivery-method-card" v-for="method in deliveryOptions" :key="method.value">
                    <el-checkbox :label="method.value">
                      <div class="method-content">
                        <i :class="method.icon" class="method-icon"></i>
                        <div class="method-info">
                          <h4>{{ method.label }}</h4>
                          <p>{{ method.description }}</p>
                        </div>
                      </div>
                    </el-checkbox>
                  </div>
                </el-checkbox-group>
              </div>
            </div>
            
            <div class="form-actions">
              <el-button 
                type="primary" 
                @click="saveShippingSettings" 
                size="medium"
                class="save-btn"
              >
                <i class="el-icon-check"></i> 保存设置
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  data() {
    return {
      activeTab: 'basic',
      
      // 店铺信息
      shopInfo: {
        id: null,
        shopName: '',
        email: '',
        status: '' // active, not_found, error
      },
      
      // 导航标签
      tabs: [
        { name: 'basic', label: '基本信息', icon: 'el-icon-info' },
        { name: 'shipping', label: '配送设置', icon: 'el-icon-truck' }
      ],
      
      // 基本信息表单
      basicForm: {
        shopName: '',
        email: ''
      },
      
      // 基本信息验证规则
      basicRules: {
        shopName: [
          { required: true, message: '请输入店铺名称', trigger: 'blur' }
        ],
        email: [
          { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
        ]
      },
      
      // 配送设置
      shippingForm: {
        deliveryMethods: ['快递']
      },
      
      // 配送选项
      deliveryOptions: [
        { value: '快递', label: '快递配送', icon: 'el-icon-truck', description: '全国范围内的快递配送服务' },
        { value: '同城配送', label: '同城配送', icon: 'el-icon-position', description: '仅限同城范围内的配送服务' },
        { value: '到店自提', label: '到店自提', icon: 'el-icon-location-information', description: '客户到店自提商品' }
      ]
    };
  },
  
  methods: {
    // 保存基本信息（模拟，实际可调用更新店铺信息接口）
    saveBasicSettings() {
      this.$refs.basicForm.validate((valid) => {
        if (valid) {
          // 在实际项目中，这里应该调用API保存到后端
          this.$message.success('基本信息保存成功');
          
          // 更新店铺信息显示
          if (this.shopInfo.status === 'active') {
            this.shopInfo.shopName = this.basicForm.shopName;
            this.shopInfo.email = this.basicForm.email;
          }
        }
      });
    },
    
    // 重置基本信息表单
    resetBasicForm() {
      // 重置为当前店铺信息
      if (this.shopInfo.status === 'active') {
        this.basicForm.shopName = this.shopInfo.shopName;
        this.basicForm.email = this.shopInfo.email;
      } else {
        this.basicForm = {
          shopName: '',
          email: ''
        };
      }
      this.$message.success('表单已重置');
    },
    
    // 保存配送设置（调用后端接口并更新Vuex状态）
    async saveShippingSettings() {
      const userId = this.getCurrentUserId();
      if (!userId) {
        this.$message.error('无法获取用户信息');
        return;
      }

      try {
        // 使用Vuex action保存发货方式
        const success = await this.$store.dispatch('saveDeliveryMethods', {
          userId: userId,
          deliveryMethods: this.shippingForm.deliveryMethods
        });
        
        if (success) {
          this.$message.success('保存成功');
        } else {
          this.$message.error('保存失败，请稍后重试');
        }
      } catch (error) {
        console.error('保存配送方式失败', error);
        this.$message.error('保存失败，请稍后重试');
      }
    },
    
    // 加载店铺信息
    loadShopInfo() {
      // 获取当前用户ID
      const userId = this.getCurrentUserId();
      
      if (!userId) {
        console.error('未找到用户ID');
        this.shopInfo.status = 'error';
        this.$message.error('无法获取用户信息，请重新登录');
        return;
      }
      
      console.log('开始获取店铺信息，用户ID:', userId);
      
      // 调用 API 获取店铺信息
      this.$axios.get('/api/shop/info', {
        params: { userId: userId }
      }).then(response => {
        console.log('API响应:', response);
        const data = response.data;
        console.log('API响应数据:', data);
        
        if (data.success && data.hasShop) {
          // 更新店铺信息
          this.shopInfo = {
            id: data.shopInfo.id,
            shopName: data.shopInfo.shopName,
            email: data.shopInfo.email || this.getUserEmail(),
            status: 'active'
          };
          
          // 自动填充基本信息表单
          this.basicForm.shopName = this.shopInfo.shopName;
          this.basicForm.email = this.shopInfo.email;

          // 设置配送方式：优先使用后端返回的 deliveryMethods 列表
          if (data.deliveryMethods && data.deliveryMethods.length > 0) {
            this.shippingForm.deliveryMethods = data.deliveryMethods;
            // 更新Vuex状态
            this.$store.commit('setDeliveryMethods', data.deliveryMethods);
          } else {
            // 默认至少选中一个（例如“快递”）
            this.shippingForm.deliveryMethods = ['快递'];
            // 更新Vuex状态
            this.$store.commit('setDeliveryMethods', ['快递']);
          }
          
          console.log('店铺信息加载成功:', this.shopInfo);
          this.$message.success('店铺信息加载成功');
        } else {
          // 没有店铺或获取失败
          console.warn('未找到店铺信息:', data.message);
          this.shopInfo.status = 'not_found';
          
          // 显示提示信息
          this.$message.warning('未找到店铺信息，请确认店铺申请已通过审核');
        }
      }).catch(error => {
        console.error('获取店铺信息失败:', error);
        console.error('错误详情:', error.response);
        this.shopInfo.status = 'error';
        this.$message.error('获取店铺信息失败，请稍后重试');
      });
    },
    
    // 获取当前用户ID的方法
    getCurrentUserId() {
      try {
        console.group('=== 店铺设置页面用户ID获取调试信息 ===');
        
        let userId = null;
        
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
              userId = userInfo.userid || userInfo.id || userInfo.userId;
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
        
        // 5. 从Vuex获取
        if (!userId && this.$store && this.$store.state.user) {
          console.log('5. 尝试从Vuex获取ID...');
          const user = this.$store.state.user;
          console.log('Vuex中的user对象:', user);
          userId = user.id || user.userId || user.user_id;
          if (userId) {
            console.log('从Vuex获取到ID:', userId);
          } else {
            console.log('Vuex中没有找到有效的ID字段');
          }
        }
        
        // 最终结果
        console.log('最终获取的用户ID:', userId);
        console.groupEnd();
        
        return userId;
      } catch (error) {
        console.error('获取用户ID失败:', error);
        return null;
      }
    },
    
    // 获取用户邮箱的方法
    getUserEmail() {
      try {
        // 尝试从localStorage获取
        const userInfoStr = localStorage.getItem('userInfo');
        if (userInfoStr) {
          const userInfo = JSON.parse(userInfoStr);
          return userInfo.email || '';
        }
        
        // 尝试从user对象获取
        const userStr = localStorage.getItem('user');
        if (userStr) {
          const user = JSON.parse(userStr);
          return user.email || '';
        }
        
        // 尝试从Vuex获取
        if (this.$store && this.$store.state.user) {
          return this.$store.state.user.email || '';
        }
        
        return '';
      } catch (error) {
        console.error('获取用户邮箱失败:', error);
        return '';
      }
    }
  },
  
  mounted() {
    console.log('=== 店铺设置页面初始化 ===');
    // 加载店铺信息
    this.loadShopInfo();
    console.log('店铺设置页面初始化完成');
  }
};
</script>

<style scoped>
/* 根容器样式 */
.merchant-shop-settings {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 64px);
}

/* 页面头部 */
.page-header {
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #e4e7ed;
}

.page-header h1 {
  margin: 0 0 8px 0;
  color: #303133;
  font-size: 24px;
  font-weight: 600;
  display: flex;
  align-items: center;
}

.page-header h1 i {
  margin-right: 10px;
  font-size: 20px;
}

.page-header .subtitle {
  margin: 0;
  color: #909399;
  font-size: 14px;
}

/* 设置内容容器 */
.settings-content {
  display: flex;
  gap: 20px;
}

/* 侧边栏 */
.settings-sidebar {
  flex: 0 0 240px;
}

.sidebar-card {
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.sidebar-header {
  padding: 16px 20px;
  border-bottom: 1px solid #e4e7ed;
  background: #fafafa;
}

.sidebar-header h3 {
  margin: 0;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  display: flex;
  align-items: center;
}

.sidebar-header h3 i {
  margin-right: 8px;
  font-size: 14px;
}

.sidebar-menu {
  list-style: none;
  padding: 0;
  margin: 0;
}

.sidebar-menu li {
  padding: 14px 20px;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-left: 3px solid transparent;
}

.sidebar-menu li:hover {
  background: #f5f7fa;
}

.sidebar-menu li.active {
  background: #ecf5ff;
  border-left-color: #409EFF;
  color: #409EFF;
}

.sidebar-menu li i {
  margin-right: 10px;
  font-size: 16px;
}

.sidebar-menu li .arrow {
  margin-right: 0;
  font-size: 12px;
  transition: transform 0.3s ease;
}

.sidebar-menu li.active .arrow {
  transform: rotate(90deg);
}

/* 主内容区 */
.settings-main {
  flex: 1;
}

.main-card {
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

/* 标签页内容 */
.tab-content {
  padding: 24px;
}

.tab-header {
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #e4e7ed;
}

.tab-header h2 {
  margin: 0 0 8px 0;
  color: #303133;
  font-size: 20px;
  font-weight: 600;
  display: flex;
  align-items: center;
}

.tab-header h2 i {
  margin-right: 8px;
  font-size: 18px;
}

.tab-description {
  margin: 0;
  color: #909399;
  font-size: 14px;
}

/* 新增：店铺状态徽章样式 */
.shop-status-badge {
  margin-top: 8px;
}

/* 新增：当前店铺信息样式 */
.current-shop-info {
  margin-bottom: 20px;
}

/* 新增：店铺信息详情样式 */
.shop-info-details {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  margin-top: 8px;
}

.shop-info-item {
  display: flex;
  align-items: center;
  min-width: 200px;
}

.shop-info-label {
  color: #909399;
  font-size: 14px;
  margin-right: 6px;
}

.shop-info-value {
  font-weight: 500;
  font-size: 14px;
  color: #303133;
}

/* 表单区域 */
.form-section {
  margin-bottom: 32px;
}

.section-header {
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.section-header h3 {
  margin: 0;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  display: flex;
  align-items: center;
}

.section-header h3 i {
  margin-right: 8px;
  font-size: 14px;
}

/* 紧凑表单样式 */
.compact-form {
  max-width: 600px;
}

.form-row {
  display: flex;
  gap: 20px;
  margin-bottom: 16px;
}

.form-row .el-form-item {
  flex: 1;
  margin-bottom: 0;
}

/* 表单操作按钮 */
.form-actions {
  margin-top: 32px;
  padding-top: 20px;
  border-top: 1px solid #e4e7ed;
  display: flex;
  gap: 12px;
}

/* 基础卡片样式 */
.base-card {
  padding: 16px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  transition: all 0.3s ease;
}

.base-card:hover {
  border-color: #409EFF;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.15);
}

/* 统一网格布局 */
.grid-layout {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 16px;
}

/* 配送方式 */
.shipping-methods {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 16px;
}

.delivery-method-card {
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  transition: all 0.3s ease;
  cursor: pointer;
  cursor: pointer;
}

.method-content {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

/* 统一图标样式 */
.icon-base {
  font-size: 20px;
  color: #409EFF;
  margin-top: 2px;
}

.method-icon {
  font-size: 24px;
  font-size: 24px;
}

.option-icon {
  font-size: 20px;
  color: #409EFF;
  margin-top: 2px;
}

.method-info h4 {
  margin: 0 0 4px 0;
  color: #303133;
  font-size: 14px;
  font-weight: 600;
}

.method-info p {
  margin: 0;
  color: #909399;
  font-size: 12px;
  line-height: 1.4;
}



/* 带单位的输入框 */
.input-with-unit {
  display: flex;
  align-items: center;
  gap: 8px;
}

.unit {
  color: #606266;
  font-size: 14px;
  white-space: nowrap;
}

/* 空状态 */
.empty-state {
  padding: 48px 20px;
  text-align: center;
  border: 1px dashed #e4e7ed;
  border-radius: 8px;
  background: #fafafa;
}

.empty-state i {
  font-size: 48px;
  color: #c0c4cc;
  margin-bottom: 16px;
  display: block;
}

.empty-state p {
  margin: 0 0 20px 0;
  color: #909399;
  font-size: 14px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .merchant-shop-settings {
    padding: 16px;
  }
  
  .settings-content {
    flex-direction: column;
  }
  
  .settings-sidebar {
    flex: 1;
  }
  
  .form-row {
    flex-direction: column;
    gap: 16px;
  }
  
  .shipping-methods,
  .templates-grid,
  .settlement-options {
    grid-template-columns: 1fr;
  }
  
  .notification-methods {
    flex-direction: column;
  }
  
  .stock-threshold {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }
  
  .form-actions {
    flex-direction: column;
  }
  
  .form-actions .el-button {
    width: 100%;
  }
  
  /* 响应式：店铺信息详情 */
  .shop-info-details {
    flex-direction: column;
    gap: 12px;
  }
  
  .shop-info-item {
    min-width: auto;
  }
}
</style>