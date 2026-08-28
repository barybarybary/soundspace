<template>
  <div class="merchant-dashboard">
    <div class="page-header" data-aos="fade-up">
      <h2>商家仪表盘</h2>
      <div class="header-actions">
        <el-button type="primary" @click="refreshData" :loading="refreshing" class="refresh-btn">
          <i class="el-icon-refresh" :class="{ 'is-rotating': refreshing }"></i>
          刷新数据
        </el-button>
        <el-button type="success" @click="quickAddProduct" class="add-btn">
          <i class="el-icon-plus"></i>
          快速添加商品
        </el-button>
      </div>
    </div>

    <!-- 数据概览卡片：与数据统计页面完全一致（3列） -->
    <div class="stats-cards">
      <el-row :gutter="20">
        <el-col :span="8" :xs="24" :sm="8">
          <div class="stat-card" data-aos="fade-up" data-aos-delay="100">
            <div class="card-icon income">
              <i class="el-icon-money"></i>
            </div>
            <div class="card-content">
              <div class="card-title">总收入</div>
              <div class="card-value">¥{{ formatNumber(summaryData.totalIncome) }}</div>
              <div class="card-change" :class="summaryData.incomeGrowth >= 0 ? 'positive' : 'negative'">
                <i :class="summaryData.incomeGrowth >= 0 ? 'el-icon-top' : 'el-icon-bottom'"></i>
                <span>较昨日 {{ summaryData.incomeGrowth >= 0 ? '+' : '' }}{{ summaryData.incomeGrowth.toFixed(1) }}%</span>
              </div>
            </div>
          </div>
        </el-col>

        <el-col :span="8" :xs="24" :sm="8">
          <div class="stat-card" data-aos="fade-up" data-aos-delay="150">
            <div class="card-icon orders">
              <i class="el-icon-shopping-cart-2"></i>
            </div>
            <div class="card-content">
              <div class="card-title">总订单数</div>
              <div class="card-value">{{ formatNumber(summaryData.totalOrders) }}</div>
              <div class="card-change" :class="summaryData.ordersGrowth >= 0 ? 'positive' : 'negative'">
                <i :class="summaryData.ordersGrowth >= 0 ? 'el-icon-top' : 'el-icon-bottom'"></i>
                <span>较昨日 {{ summaryData.ordersGrowth >= 0 ? '+' : '' }}{{ summaryData.ordersGrowth.toFixed(1) }}%</span>
              </div>
            </div>
          </div>
        </el-col>

        <el-col :span="8" :xs="24" :sm="8">
          <div class="stat-card" data-aos="fade-up" data-aos-delay="200">
            <div class="card-icon products">
              <i class="el-icon-goods"></i>
            </div>
            <div class="card-content">
              <div class="card-title">商品总数</div>
              <div class="card-value">{{ formatNumber(summaryData.totalProducts) }}</div>
              <div class="card-change">
                <span>在售 {{ summaryData.activeProducts }} 件</span>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 快捷操作 -->
    <div class="quick-actions" data-aos="fade-up" data-aos-delay="300">
      <el-card class="quick-card">
        <div slot="header" class="card-header">
          <span>快捷操作</span>
        </div>
        <div class="action-buttons">
          <el-button type="primary" @click="$router.push('/merchant/products')" class="action-btn">
            <i class="el-icon-goods"></i>
            <span>商品管理</span>
          </el-button>
          <el-button type="success" @click="$router.push('/merchant/orders')" class="action-btn">
            <i class="el-icon-shopping-cart"></i>
            <span>订单管理</span>
          </el-button>
          <el-button type="warning" @click="$router.push('/merchant/statistics')" class="action-btn">
            <i class="el-icon-data-analysis"></i>
            <span>数据统计</span>
          </el-button>
          <el-button type="info" @click="$router.push('/merchant/settings')" class="action-btn">
            <i class="el-icon-setting"></i>
            <span>店铺设置</span>
          </el-button>
        </div>
      </el-card>
    </div>

    <!-- 最近订单（真实数据） -->
    <div class="recent-orders" data-aos="fade-up" data-aos-delay="350">
      <el-card>
        <div slot="header" class="card-header">
          <span>最近订单</span>
          <el-button type="text" @click="$router.push('/merchant/orders')" class="view-all-btn">查看全部</el-button>
        </div>
        <el-table 
          :data="recentOrders" 
          style="width: 100%" 
          v-loading="ordersLoading"
          element-loading-text="加载中..."
          stripe
        >
          <el-table-column prop="orderNumber" label="订单号" width="180"></el-table-column>
          <el-table-column prop="userName" label="用户" width="100">
            <template slot-scope="scope">{{ scope.row.userName || '--' }}</template>
          </el-table-column>
          <el-table-column label="商品信息" min-width="150" show-overflow-tooltip>
            <template slot-scope="scope">
              <div v-if="scope.row.items && scope.row.items.length" class="product-info">
                <span class="product-name">{{ scope.row.items[0].productName }}</span>
                <span v-if="scope.row.items.length > 1" class="more-goods">
                  等{{ scope.row.items.length }}件商品
                </span>
              </div>
              <span v-else>--</span>
            </template>
          </el-table-column>
          <el-table-column prop="finalAmount" label="金额" width="100" align="center">
            <template slot-scope="scope">¥{{ scope.row.finalAmount }}</template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="100" align="center">
            <template slot-scope="scope">
              <el-tag :type="getStatusType(scope.row.status)" size="small" effect="dark">
                {{ getStatusText(scope.row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="时间" width="150" align="center">
            <template slot-scope="scope">{{ formatDate(scope.row.createdAt) }}</template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>
  </div>
</template>

<script>
import axios from 'axios'
import { format } from 'date-fns'

export default {
  name: 'MerchantDashboard',
  data() {
    return {
      // 商家ID（与统计页面复用相同逻辑）
      merchantId: null,

      // 概览数据（字段与统计接口 DTO 完全对应）
      summaryData: {
        totalIncome: 0,
        incomeGrowth: 0,
        totalOrders: 0,
        ordersGrowth: 0,
        totalProducts: 0,
        activeProducts: 0
      },

      // 最近订单（真实数据）
      recentOrders: [],
      ordersLoading: false,
      
      loading: false,
      refreshing: false
    };
  },
  
  computed: {
    // 深色模式
  },
  
  created() {
    this.initMerchantId();
  },

  mounted() {
    this.loadDashboardData();
  },
  
  activated() {
    // 当组件被激活时（例如从其他页面导航回来），重新加载数据
    this.loadDashboardData();
  },
  
  methods: {
    // ---------- 初始化商家ID（与数据统计页面完全一致） ----------
    initMerchantId() {
      // 优先从 Vuex 获取
      this.merchantId = this.$store?.state?.currentUser?.id || null
      
      // 如果 Vuex 中不存在，尝试从 localStorage 恢复
      if (!this.merchantId) {
        try {
          const userStr = localStorage.getItem('user')
          if (userStr) {
            const user = JSON.parse(userStr)
            if (user && user.id) {
              this.merchantId = user.id
              console.log('从 localStorage 恢复商家ID:', this.merchantId)
            }
          }
        } catch (e) {
          console.error('解析 localStorage user 失败', e)
        }
      }
      
      // 检查登录状态
      if (!this.merchantId) {
        this.$message.warning('未获取到商家信息，请先登录')
      }
    },

    // ---------- 加载仪表盘所有数据 ----------
    async loadDashboardData() {
      if (!this.merchantId) {
        this.$message.error('请先登录')
        this.$router.push('/login')
        return
      }

      this.loading = true
      try {
        // 并发加载概览数据和最近订单
        await Promise.all([
          this.loadSummaryData(),
          this.loadRecentOrders()
        ])
      } catch (error) {
        console.error('加载仪表盘数据失败:', error)
        this.$message.error('数据加载失败，请稍后重试')
      } finally {
        this.loading = false
      }
    },

    // ---------- 从统计接口加载概览数据 ----------
    async loadSummaryData() {
      try {
        const res = await axios.get('/api/merchant/statistics/summary', {
          params: { merchantId: this.merchantId }
        })
        this.summaryData = res.data
      } catch (error) {
        console.error('加载概览数据失败:', error)
        this.$message.error('加载概览数据失败，请稍后重试')
      }
    },

    // ---------- 加载最近订单（真实数据，复用订单管理接口） ----------
    async loadRecentOrders() {
      if (!this.merchantId) return
      this.ordersLoading = true
      try {
        const res = await axios.get('/api/orders/merchant', {
          params: {
            merchantId: this.merchantId,
            page: 0,
            size: 5
          }
        })

        // 统一数据解析逻辑（与 OrderManagement.vue 完全一致）
        if (res.data) {
          if (res.data.content && Array.isArray(res.data.content)) {
            this.recentOrders = res.data.content
            console.log('解析为 PageResult 格式，获取订单数:', this.recentOrders.length)
          } else if (res.data.data && Array.isArray(res.data.data)) {
            this.recentOrders = res.data.data
            console.log('解析为 {data, total} 格式，获取订单数:', this.recentOrders.length)
          } else if (Array.isArray(res.data)) {
            this.recentOrders = res.data
            console.log('解析为直接数组格式，获取订单数:', this.recentOrders.length)
          } else {
            this.recentOrders = []
            console.warn('未知API返回结构，请检查后端接口', res.data)
          }
        } else {
          this.recentOrders = []
          console.warn('API返回为空')
        }
      } catch (error) {
        console.error('加载最近订单失败:', error)
        this.$message.error('加载最近订单失败，请稍后重试')
        this.recentOrders = []
      } finally {
        this.ordersLoading = false
      }
    },
    
    // ---------- 刷新数据 ----------
    async refreshData() {
      this.refreshing = true;
      await this.loadDashboardData();
      this.refreshing = false;
      this.$message.success('数据已刷新');
    },
    
    // ---------- 快速添加商品 ----------
    quickAddProduct() {
      this.$router.push('/merchant/products?action=add');
    },
    
    // ---------- 数字格式化（万单位） ----------
    formatNumber(num) {
      if (num === null || num === undefined) return '0'
      if (num >= 10000) {
        return (num / 10000).toFixed(2) + '万'
      }
      return num.toLocaleString()
    },

    // ---------- 日期格式化（与 OrderManagement.vue 一致） ----------
    formatDate(date) {
      return date ? format(new Date(date), 'yyyy-MM-dd HH:mm:ss') : '';
    },

    // ---------- 订单状态映射（与 OrderManagement.vue 完全一致） ----------
    getStatusType(status) {
      const map = {
        PENDING: 'warning',
        PAID: 'primary',
        SHIPPED: 'info',
        COMPLETED: 'success',
        CANCELLED: 'danger',
        REFUNDING: 'warning',
        REFUNDED: 'info'
      };
      return map[status] || 'info';
    },
    getStatusText(status) {
      const map = {
        PENDING: '待支付',
        PAID: '待发货',
        SHIPPED: '已发货',
        COMPLETED: '已完成',
        CANCELLED: '已取消',
        REFUNDING: '退款中',
        REFUNDED: '已退款'
      };
      return map[status] || status;
    }
  }
};
</script>

<style scoped>
/* ========== 样式完全保留原 MerchantDashboard 所有样式 ========== */
.merchant-dashboard {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 64px);
  transition: background-color 0.3s ease, color 0.3s ease;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 16px;
}

.page-header h2 {
  margin: 0;
  color: #303133;
  font-size: 24px;
  font-weight: 600;
  transition: color 0.3s ease;
}

.header-actions {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}

.refresh-btn,
.add-btn {
  min-width: 120px;
  transition: all 0.3s ease;
}

.refresh-btn:hover,
.add-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
}

.is-rotating {
  animation: rotate 1s linear infinite;
}

@keyframes rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.stats-cards {
  margin-bottom: 24px;
}

.stat-card {
  background: #ffffff;
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;
}

.stat-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
}

.card-icon {
  width: 64px;
  height: 64px;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 20px;
  font-size: 28px;
  color: #ffffff;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.2);
  transition: all 0.3s ease;
}

.card-icon:hover {
  transform: scale(1.1);
}

.card-icon.income { background: linear-gradient(135deg, #409eff, #64b5f6); }
.card-icon.orders { background: linear-gradient(135deg, #67c23a, #95d475); }
.card-icon.products { background: linear-gradient(135deg, #e6a23c, #f3d19e); }

.card-content {
  flex: 1;
}

.card-title {
  font-size: 14px;
  color: #909399;
  margin-bottom: 12px;
  transition: color 0.3s ease;
}

.card-value {
  font-size: 28px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
  transition: color 0.3s ease;
}

.card-change {
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.card-change.positive {
  color: #67c23a;
}

.card-change.negative {
  color: #f56c6c;
}

.quick-actions {
  margin-bottom: 24px;
}

.quick-card {
  border-radius: 12px;
  overflow: hidden;
  transition: all 0.3s ease;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  background: #fafafa;
  border-bottom: 1px solid #ebeef5;
  transition: all 0.3s ease;
}

.card-header span {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  transition: color 0.3s ease;
}

.view-all-btn {
  transition: all 0.3s ease;
}

.action-buttons {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  padding: 24px;
  background: #ffffff;
  transition: background-color 0.3s ease;
}

.action-btn {
  min-width: 140px;
  height: 52px;
  border-radius: 12px;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  flex: 1;
  min-height: 52px;
}

.action-btn:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.2);
}

.action-btn i {
  font-size: 18px;
}

.recent-orders {
  margin-bottom: 24px;
}

.recent-orders .el-card {
  border-radius: 12px;
  transition: all 0.3s ease;
}

/* 商品信息样式（简单版） */
.product-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.product-name {
  font-weight: 500;
  line-height: 1.4;
}

.more-goods {
  font-size: 12px;
  color: #999;
  margin-top: 2px;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .stat-card {
    padding: 20px;
  }
  
  .action-btn {
    min-width: 120px;
  }
}

@media (max-width: 768px) {
  .merchant-dashboard {
    padding: 16px;
  }
  
  .page-header {
    flex-direction: column;
    align-items: stretch;
  }
  
  .header-actions {
    justify-content: center;
  }
  
  .action-buttons {
    justify-content: center;
  }
  
  .action-btn {
    min-width: 110px;
    font-size: 13px;
    padding: 0 12px;
  }
  
  .stat-card {
    flex-direction: column;
    text-align: center;
    gap: 16px;
  }
  
  .card-icon {
    margin-right: 0;
  }
}

@media (max-width: 480px) {
  .action-buttons {
    flex-direction: column;
  }
  
  .action-btn {
    width: 100%;
  }
}

/* 动画效果 */
@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.stat-card,
.quick-actions,
.recent-orders {
  animation: fadeIn 0.6s ease-out;
}

/* 加载动画 */
.el-loading-spinner .path {
  stroke: #1890ff;
}
</style>