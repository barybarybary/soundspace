<template>
  <div class="shop-status-management">
    <div class="page-header">
      <h2>店铺状态管理</h2>
      <el-button type="primary" icon="el-icon-refresh" @click="loadShops">
        刷新
      </el-button>
    </div>
    
    <div class="filter-section">
      <el-input
        v-model="shopSearchKeyword"
        placeholder="搜索店铺名称"
        style="width: 300px;"
        prefix-icon="el-icon-search"
        clearable
      ></el-input>
      
      <el-select v-model="shopStatusFilter" placeholder="营业状态" style="width: 150px; margin-left: 15px;">
        <el-option label="全部" value="all"></el-option>
        <el-option label="营业中" value="open"></el-option>
        <el-option label="已关闭" value="closed"></el-option>
      </el-select>

      <el-button type="primary" style="margin-left: 15px;" @click="searchShops">搜索</el-button>
      <el-button style="margin-left: 10px;" @click="resetShopFilter">重置</el-button>
    </div>

    <el-table :data="filteredShops" style="width: 100%" border v-loading="shopsLoading">
      <el-table-column type="index" label="序号" width="60" align="center"></el-table-column>
      <el-table-column prop="id" label="店铺ID" width="100" align="center"></el-table-column>
      <el-table-column prop="shopName" label="店铺名称" width="200"></el-table-column>
      <el-table-column prop="username" label="店主" width="120"></el-table-column>
      <el-table-column label="营业状态" width="100" align="center">
        <template slot-scope="scope">
          <el-tag :type="scope.row.isOpen ? 'success' : 'danger'">
            {{ scope.row.isOpen ? '营业中' : '已关闭' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="closeReason" label="关店原因" width="150" show-overflow-tooltip></el-table-column>
      <el-table-column label="操作" width="200" align="center" fixed="right">
        <template slot-scope="scope">
          <el-button 
            size="mini" 
            :type="scope.row.isOpen ? 'danger' : 'primary'"
            @click="toggleShopStatus(scope.row)"
          >
            {{ scope.row.isOpen ? '关闭店铺' : '开启店铺' }}
          </el-button>
          <el-button 
            size="mini" 
            type="info"
            @click="viewShopDetail(scope.row)"
            style="margin-left: 5px;"
          >
            查看详情
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-container">
      <el-pagination
        :current-page="shopCurrentPage"
        :page-size="shopPageSize"
        :total="filteredShopsTotal"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleShopSizeChange"
        @current-change="handleShopCurrentChange"
      ></el-pagination>
    </div>
  </div>
</template>

<script>
export default {
  name: 'ShopStatusManagement',
  data() {
    return {
      // 店铺状态管理相关
      shopSearchKeyword: '',
      shopStatusFilter: 'all',
      shopCurrentPage: 1,
      shopPageSize: 10,
      shopsLoading: false,
      shops: [],
      allShops: []
    };
  },
  
  computed: {
    // 过滤后的店铺列表
    filteredShops() {
      let filtered = this.allShops;
      
      // 关键词搜索
      if (this.shopSearchKeyword) {
        const keyword = this.shopSearchKeyword.toLowerCase();
        filtered = filtered.filter(shop => 
          shop.shopName.toLowerCase().includes(keyword)
        );
      }
      
      // 状态过滤
      if (this.shopStatusFilter && this.shopStatusFilter !== 'all') {
        filtered = filtered.filter(shop => 
          (this.shopStatusFilter === 'open' && shop.isOpen) ||
          (this.shopStatusFilter === 'closed' && !shop.isOpen)
        );
      }
      
      // 分页
      const start = (this.shopCurrentPage - 1) * this.shopPageSize;
      const end = start + this.shopPageSize;
      return filtered.slice(start, end);
    },
    
    // 计算过滤后的店铺总数
    filteredShopsTotal() {
      let filtered = this.allShops;
      
      // 关键词搜索
      if (this.shopSearchKeyword) {
        const keyword = this.shopSearchKeyword.toLowerCase();
        filtered = filtered.filter(shop => 
          shop.shopName.toLowerCase().includes(keyword)
        );
      }
      
      // 状态过滤
      if (this.shopStatusFilter && this.shopStatusFilter !== 'all') {
        filtered = filtered.filter(shop => 
          (this.shopStatusFilter === 'open' && shop.isOpen) ||
          (this.shopStatusFilter === 'closed' && !shop.isOpen)
        );
      }
      
      return filtered.length;
    }
  },
  
  mounted() {
    this.loadShops();
  },
  
  methods: {
    // 加载店铺列表
    async loadShops() {
      this.shopsLoading = true;
      try {
        const token = this.getAdminToken();
        
        // 准备请求配置
        const config = {};
        if (token) {
          config.headers = {
            'Authorization': `Bearer ${token}`
          };
        }
        
        // 调用店铺列表接口
        const response = await this.$axios.get('/api/shop/admin/all-shops', config);
        
        if (response.data && response.data.success) {
          this.shops = response.data.shopList || [];
          this.allShops = [...this.shops];
          
          // 如果返回的数据为空，使用模拟数据
          if (this.shops.length === 0) {
            this.$message.info('暂无店铺数据，显示模拟数据');
            this.useMockShopData();
          } else {
            this.$message.success('店铺列表加载成功');
          }
        } else {
          this.$message.error(response.data.message || '加载店铺列表失败');
          // 降级方案：使用模拟数据
          this.useMockShopData();
        }
      } catch (error) {
        console.error('加载店铺列表失败:', error);
        this.$message.error('加载店铺列表失败，请检查网络连接');
        // 降级方案：使用模拟数据
        this.useMockShopData();
      } finally {
        this.shopsLoading = false;
      }
    },
    
    // 使用模拟店铺数据
    useMockShopData() {
      this.shops = [
        {
          id: 1,
          shopName: '音乐周边旗舰店',
          username: '张三',
          email: 'zhangsan@example.com',
          isOpen: true,
          closeReason: '',
          expectedReopenTime: null,
          createTime: '2023-06-01T10:30:00'
        },
        {
          id: 2,
          shopName: '数字音乐专卖店',
          username: '李四',
          email: 'lisi@example.com',
          isOpen: false,
          closeReason: '暂时休息',
          expectedReopenTime: '2023-06-20T09:00:00',
          createTime: '2023-06-05T14:15:00'
        },
        {
          id: 3,
          shopName: '乐器设备专营店',
          username: '王五',
          email: 'wangwu@example.com',
          isOpen: true,
          closeReason: '',
          expectedReopenTime: null,
          createTime: '2023-06-10T16:40:00'
        }
      ];
      this.allShops = [...this.shops];
    },
    
    // 获取管理员token
    getAdminToken() {
      try {
        // 1. 首先尝试从localStorage的admin对象中获取token
        const adminData = localStorage.getItem('admin');
        if (adminData) {
          const admin = JSON.parse(adminData);
          if (admin.token) {
            return admin.token;
          }
        }
        
        // 2. 如果admin对象中没有token，尝试直接从localStorage获取token
        const token = localStorage.getItem('token');
        if (token) {
          return token;
        }
        
        // 3. 如果都没有token，但有admin信息，说明用户已登录，只是没有token
        if (adminData) {
          return ''; // 允许继续请求，让后端处理认证
        }
      } catch (error) {
        console.error('获取管理员token失败:', error);
      }
      return null;
    },
    
    // 搜索店铺
    searchShops() {
      this.shopCurrentPage = 1;
      // 计算属性会自动更新，无需额外操作
    },
    
    // 重置店铺搜索条件
    resetShopFilter() {
      this.shopSearchKeyword = '';
      this.shopStatusFilter = 'all';
      this.shopCurrentPage = 1;
    },
    
    // 切换店铺状态
    async toggleShopStatus(shop) {
      if (shop.isOpen) {
        this.$prompt('请输入关闭原因（可选）', '关闭店铺', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          inputPlaceholder: '请输入关闭原因...',
          type: 'warning'
        }).then(async ({ value: closeReason }) => {
          try {
            const token = this.getAdminToken();
            const config = {
              headers: {
                'Content-Type': 'application/x-www-form-urlencoded'
              }
            };
            
            if (token) {
              config.headers['Authorization'] = `Bearer ${token}`;
            }
            
            const params = new URLSearchParams();
            params.append('shopId', shop.id);
            if (closeReason) {
              params.append('closeReason', closeReason);
            }
            
            const response = await this.$axios.post('/api/shop/admin/close-shop', params, config);
            
            if (response.data && response.data.success) {
              // 更新本地数据
              const index = this.shops.findIndex(s => s.id === shop.id);
              if (index !== -1) {
                this.shops[index].isOpen = false;
                this.shops[index].closeReason = closeReason || '管理员关闭';
                
                // 同步到allShops
                const allIndex = this.allShops.findIndex(s => s.id === shop.id);
                if (allIndex !== -1) {
                  this.allShops[allIndex].isOpen = false;
                  this.allShops[allIndex].closeReason = closeReason || '管理员关闭';
                }
              }
              this.$message.success('店铺已关闭');
            } else {
              this.$message.error(response.data.message || '关闭店铺失败');
            }
          } catch (error) {
            console.error('关闭店铺失败:', error);
            this.$message.error('关闭店铺失败，请检查网络连接');
          }
        }).catch(() => {
          // 用户取消操作
        });
      } else {
        this.$confirm('确定要开启店铺吗？开启后客户可以正常浏览和购买商品', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'info'
        }).then(async () => {
          try {
            const token = this.getAdminToken();
            const config = {
              headers: {
                'Content-Type': 'application/x-www-form-urlencoded'
              }
            };
            
            if (token) {
              config.headers['Authorization'] = `Bearer ${token}`;
            }
            
            const params = new URLSearchParams();
            params.append('shopId', shop.id);
            
            const response = await this.$axios.post('/api/shop/admin/open-shop', params, config);
            
            if (response.data && response.data.success) {
              // 更新本地数据
              const index = this.shops.findIndex(s => s.id === shop.id);
              if (index !== -1) {
                this.shops[index].isOpen = true;
                this.shops[index].closeReason = '';
                this.shops[index].expectedReopenTime = null;
                
                // 同步到allShops
                const allIndex = this.allShops.findIndex(s => s.id === shop.id);
                if (allIndex !== -1) {
                  this.allShops[allIndex].isOpen = true;
                  this.allShops[allIndex].closeReason = '';
                  this.allShops[allIndex].expectedReopenTime = null;
                }
              }
              this.$message.success('店铺已开启');
            } else {
              this.$message.error(response.data.message || '开启店铺失败');
            }
          } catch (error) {
            console.error('开启店铺失败:', error);
            this.$message.error('开启店铺失败，请检查网络连接');
          }
        });
      }
    },
    
    // 查看店铺详情
    viewShopDetail(shop) {
      this.$message.info(`查看店铺详情功能待实现，店铺ID: ${shop.id}, 店铺名称: ${shop.shopName}`);
      // TODO: 实现查看店铺详情功能
    },
    
    // 店铺分页相关方法
    handleShopSizeChange(size) {
      this.shopPageSize = size;
      this.shopCurrentPage = 1;
    },
    
    handleShopCurrentChange(page) {
      this.shopCurrentPage = page;
    }
  }
};
</script>

<style scoped>
.shop-status-management {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 64px);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-header h2 {
  margin: 0;
  color: #303133;
  font-size: 24px;
  font-weight: 600;
}

.filter-section {
  margin-bottom: 24px;
  padding: 20px;
  background: #f8f9fa;
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
  display: flex;
  align-items: center;
  gap: 15px;
}

/* 表格样式调整 */
.el-table {
  margin-bottom: 20px;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.el-table th {
  background-color: #f8f9fa !important;
  font-weight: 600 !important;
  color: #303133 !important;
}

.el-table td {
  color: #606266 !important;
}

/* 操作按钮样式调整 */
.el-table .el-button {
  margin-right: 8px;
}

.el-table .el-button:last-child {
  margin-right: 0;
}

.pagination-container {
  margin-top: 24px;
  text-align: center;
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}
</style>