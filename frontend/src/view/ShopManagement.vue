<template>
  <div class="shop-management">
    <div class="page-header">
      <h2>商城管理</h2>
      <el-button type="primary" icon="el-icon-refresh" @click="loadData">
        刷新
      </el-button>
    </div>
    
    <div class="tab-container">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="店铺申请管理" name="applications">
          <div class="filter-section">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索店铺名称/申请人"
              style="width: 300px;"
              prefix-icon="el-icon-search"
              clearable
            ></el-input>
            
            <el-select v-model="statusFilter" placeholder="申请状态" style="width: 150px; margin-left: 15px;">
              <el-option label="全部" value="all"></el-option>
              <el-option label="待审核" value="pending"></el-option>
              <el-option label="已通过" value="approved"></el-option>
              <el-option label="已拒绝" value="rejected"></el-option>
            </el-select>

            <el-button type="primary" style="margin-left: 15px;" @click="handleSearch">搜索</el-button>
            <el-button style="margin-left: 10px;" @click="resetFilter">重置</el-button>
            
            <div style="margin-left: 20px; display: inline-block;">
              <el-tag type="info">总计: {{ total }} 条</el-tag>
              <el-tag type="warning" style="margin-left: 10px;">待审核: {{ pendingCount }}</el-tag>
              <el-tag type="success" style="margin-left: 10px;">已通过: {{ approvedCount }}</el-tag>
              <el-tag type="danger" style="margin-left: 10px;">已拒绝: {{ rejectedCount }}</el-tag>
            </div>
          </div>

          <el-table :data="filteredApplications" style="width: 100%" border v-loading="loading">
            <el-table-column type="index" label="序号" width="60" align="center"></el-table-column>
            <el-table-column prop="id" label="申请ID" width="100" align="center"></el-table-column>
            <el-table-column prop="shopName" label="店铺名称" width="200"></el-table-column>
            <el-table-column prop="username" label="申请人" width="120"></el-table-column>
            <el-table-column prop="email" label="邮箱" width="180"></el-table-column>
            <el-table-column prop="userType" label="用户类型" width="100" align="center">
              <template slot-scope="scope">
                <el-tag size="mini" type="success" v-if="scope.row.userType === 'merchant'">商家</el-tag>
                <el-tag size="mini" type="info" v-else>{{ scope.row.userType || '普通用户' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100" align="center">
              <template slot-scope="scope">
                <el-tag :type="getStatusTagType(scope.row.status)">
                  {{ getStatusText(scope.row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="applyTime" label="申请时间" width="180">
              <template slot-scope="scope">
                {{ formatTime(scope.row.applyTime) }}
              </template>
            </el-table-column>
            <el-table-column prop="adminRemark" label="审核备注" width="200" show-overflow-tooltip></el-table-column>
            <el-table-column label="操作" width="240" align="center" fixed="right">
              <template slot-scope="scope">
                <el-button 
                  size="mini" 
                  type="primary"
                  @click="handleViewApply(scope.row)"
                >
                  查看详情
                </el-button>
                
                <template v-if="scope.row.status === 'pending'">
                  <el-button 
                    size="mini" 
                    type="success"
                    @click="handleApproveApply(scope.row)"
                    style="margin-left: 5px;"
                  >
                    通过
                  </el-button>
                  <el-button 
                    size="mini" 
                    type="danger"
                    @click="handleRejectApply(scope.row)"
                    style="margin-left: 5px;"
                  >
                    拒绝
                  </el-button>
                </template>
                
                <template v-else>
                  <el-button 
                    size="mini" 
                    type="info"
                    @click="handleViewShop(scope.row)"
                    style="margin-left: 5px;"
                  >
                    查看店铺
                  </el-button>
                </template>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-container">
            <el-pagination
              :current-page="currentPage"
              :page-size="pageSize"
              :total="filteredTotal"
              :page-sizes="[10, 20, 50, 100]"
              layout="total, sizes, prev, pager, next, jumper"
              @size-change="handleSizeChange"
              @current-change="handleCurrentChange"
            ></el-pagination>
          </div>
        </el-tab-pane>
        <el-tab-pane label="店铺状态管理" name="status">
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
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 申请详情对话框 -->
    <el-dialog
      title="申请详情"
      :visible.sync="detailDialogVisible"
      width="800px"
    >
      <div v-if="currentApply" class="apply-detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="申请ID" span="1">{{ currentApply.id }}</el-descriptions-item>
          <el-descriptions-item label="申请人ID" span="1">{{ currentApply.userId }}</el-descriptions-item>
          <el-descriptions-item label="申请人" span="1">{{ currentApply.username }}</el-descriptions-item>
          <el-descriptions-item label="邮箱" span="1">{{ currentApply.email }}</el-descriptions-item>
          <el-descriptions-item label="用户类型" span="1">
            <el-tag size="small" type="success" v-if="currentApply.userType === 'merchant'">商家</el-tag>
            <el-tag size="small" type="info" v-else>{{ currentApply.userType || '普通用户' }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="店铺名称" span="2">{{ currentApply.shopName }}</el-descriptions-item>
          <el-descriptions-item label="申请时间" span="1">{{ formatTime(currentApply.applyTime) }}</el-descriptions-item>
          <el-descriptions-item label="状态" span="1">
            <el-tag :type="getStatusTagType(currentApply.status)">
              {{ getStatusText(currentApply.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="审核备注" span="2" v-if="currentApply.adminRemark">
            <el-input
              type="textarea"
              :rows="3"
              :value="currentApply.adminRemark"
              readonly
            ></el-input>
          </el-descriptions-item>
        </el-descriptions>
        
        <div v-if="currentApply.status === 'approved'" style="margin-top: 20px; padding: 15px; background-color: #f0f9ff; border-radius: 4px;">
          <h4 style="margin: 0 0 10px 0; color: #409EFF;">店铺信息</h4>
          <p>店铺创建成功，申请人已成为商家店主。</p>
          <el-button type="text" @click="handleViewShop(currentApply)">查看店铺详情</el-button>
        </div>
      </div>
      
      <span slot="footer" class="dialog-footer">
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </span>
    </el-dialog>

    <!-- 审核备注对话框 -->
    <el-dialog
      title="审核备注"
      :visible.sync="remarkDialogVisible"
      width="400px"
      @close="resetRemarkDialog"
    >
      <div style="margin-bottom: 15px;">
        <p>操作：<strong>{{ pendingAction === 'approve' ? '通过申请' : '拒绝申请' }}</strong></p>
        <p>店铺名称：<strong>{{ pendingApply ? pendingApply.shopName : '' }}</strong></p>
        <p>申请人：<strong>{{ pendingApply ? pendingApply.username : '' }}</strong></p>
      </div>
      
      <el-input
        v-model="remarkText"
        type="textarea"
        :rows="4"
        :placeholder="pendingAction === 'approve' ? '请输入通过备注（可选）' : '请输入拒绝原因（可选）'"
      ></el-input>
      
      <span slot="footer" class="dialog-footer">
        <el-button @click="remarkDialogVisible = false">取消</el-button>
        <el-button 
          type="primary" 
          @click="confirmRemark" 
          :loading="remarkLoading"
          :disabled="remarkLoading"
        >
          确认{{ pendingAction === 'approve' ? '通过' : '拒绝' }}
        </el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'ShopManagement',
  data() {
    return {
      activeTab: 'applications',
      
      // 申请管理相关
      searchKeyword: '',
      statusFilter: 'all',
      currentPage: 1,
      pageSize: 10,
      total: 0,
      loading: false,
      detailDialogVisible: false,
      currentApply: null,
      
      // 统计信息
      pendingCount: 0,
      approvedCount: 0,
      rejectedCount: 0,
      
      // 申请数据
      applications: [],
      allApplications: [],
      
      // 审核相关
      remarkDialogVisible: false,
      remarkText: '',
      remarkLoading: false,
      pendingAction: null,
      pendingApply: null,
      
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
    filteredApplications() {
      let filtered = this.allApplications;
      
      // 关键词搜索
      if (this.searchKeyword) {
        const keyword = this.searchKeyword.toLowerCase();
        filtered = filtered.filter(apply => 
          (apply.shopName && apply.shopName.toLowerCase().includes(keyword)) ||
          (apply.username && apply.username.toLowerCase().includes(keyword)) ||
          (apply.email && apply.email.toLowerCase().includes(keyword))
        );
      }
      
      // 状态过滤
      if (this.statusFilter && this.statusFilter !== 'all') {
        filtered = filtered.filter(apply => apply.status === this.statusFilter);
      }
      
      // 分页
      const start = (this.currentPage - 1) * this.pageSize;
      const end = start + this.pageSize;
      return filtered.slice(start, end);
    },
    
    // 计算过滤后的总数
    filteredTotal() {
      let filtered = this.allApplications;
      
      // 关键词搜索
      if (this.searchKeyword) {
        const keyword = this.searchKeyword.toLowerCase();
        filtered = filtered.filter(apply => 
          (apply.shopName && apply.shopName.toLowerCase().includes(keyword)) ||
          (apply.username && apply.username.toLowerCase().includes(keyword)) ||
          (apply.email && apply.email.toLowerCase().includes(keyword))
        );
      }
      
      // 状态过滤
      if (this.statusFilter && this.statusFilter !== 'all') {
        filtered = filtered.filter(apply => apply.status === this.statusFilter);
      }
      
      return filtered.length;
    },
    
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
    this.loadData();
  },
  
  methods: {
    // 加载所有数据
    loadData() {
      this.loadApplications();
      this.loadShops();
    },
    
    // 加载申请列表
    async loadApplications() {
      this.loading = true;
      try {
        const token = this.getAdminToken();
        
        // 准备请求配置
        const config = {};
        if (token) {
          config.headers = {
            'Authorization': `Bearer ${token}`
          };
        }
        
        // 调用申请列表接口，默认获取全部
        const response = await this.$axios.get('/api/shop/admin/apply-list', config);
        
        if (response.data && response.data.success) {
          this.applications = response.data.applyList || [];
          this.allApplications = [...this.applications];
          this.total = this.allApplications.length;
          
          // 计算统计信息
          this.calculateStats();
          
          this.$message.success('申请列表加载成功');
        } else {
          this.$message.error(response.data.message || '加载申请列表失败');
          // 降级方案：使用模拟数据
          this.useMockData();
        }
      } catch (error) {
        console.error('加载申请列表失败:', error);
        this.$message.error('加载申请列表失败，请检查网络连接');
        // 降级方案：使用模拟数据
        this.useMockData();
      } finally {
        this.loading = false;
      }
    },
    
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
    
    // 计算统计信息
    calculateStats() {
      this.pendingCount = this.allApplications.filter(a => a.status === 'pending').length;
      this.approvedCount = this.allApplications.filter(a => a.status === 'approved').length;
      this.rejectedCount = this.allApplications.filter(a => a.status === 'rejected').length;
    },
    
    // 使用模拟数据
    useMockData() {
      this.applications = [
        {
          id: 1,
          userId: 101,
          shopName: '音乐周边旗舰店',
          applyTime: '2023-06-01T10:30:00',
          status: 'pending',
          adminRemark: '',
          username: '张三',
          email: 'zhangsan@example.com',
          userType: 'merchant'
        },
        {
          id: 2,
          userId: 102,
          shopName: '数字音乐专卖店',
          applyTime: '2023-06-05T14:15:00',
          status: 'approved',
          adminRemark: '资质审核通过，店铺创建成功',
          username: '李四',
          email: 'lisi@example.com',
          userType: 'merchant'
        },
        {
          id: 3,
          userId: 103,
          shopName: '乐器设备专营店',
          applyTime: '2023-06-10T16:40:00',
          status: 'rejected',
          adminRemark: '资质不足，缺少相关证明材料',
          username: '王五',
          email: 'wangwu@example.com',
          userType: 'merchant'
        },
        {
          id: 4,
          userId: 104,
          shopName: '新商家测试店',
          applyTime: '2023-06-15T09:00:00',
          status: 'pending',
          adminRemark: '',
          username: '赵六',
          email: 'zhaoliu@example.com',
          userType: 'merchant'
        }
      ];
      this.allApplications = [...this.applications];
      this.total = this.allApplications.length;
      this.calculateStats();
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
    
    // 状态标签类型
    getStatusTagType(status) {
      switch(status) {
        case 'pending': return 'warning';
        case 'approved': return 'success';
        case 'rejected': return 'danger';
        default: return '';
      }
    },
    
    // 状态文本
    getStatusText(status) {
      switch(status) {
        case 'pending': return '待审核';
        case 'approved': return '已通过';
        case 'rejected': return '已拒绝';
        default: return status || '未知';
      }
    },
    
    // 格式化时间
    formatTime(time) {
      if (!time) return '-';
      return new Date(time).toLocaleString('zh-CN');
    },
    
    handleSearch() {
      this.currentPage = 1;
      // 计算属性会自动更新，无需额外操作
    },
    
    resetFilter() {
      this.searchKeyword = '';
      this.statusFilter = 'all';
      this.currentPage = 1;
    },
    
    // 查看申请详情
    handleViewApply(apply) {
      this.currentApply = apply;
      this.detailDialogVisible = true;
    },
    
    // 查看店铺
    handleViewShop(apply) {
      this.$message.info(`查看店铺功能待实现，店铺ID: ${apply.id}, 用户ID: ${apply.userId}`);
      // TODO: 实现查看店铺详情功能
      // 可以通过调用 /api/shop/admin/all-shops 接口获取店铺列表
      // 然后根据 userId 找到对应的店铺信息
    },
    
    // 通过申请
    handleApproveApply(apply) {
      this.pendingApply = apply;
      this.pendingAction = 'approve';
      this.remarkDialogVisible = true;
    },
    
    // 拒绝申请
    handleRejectApply(apply) {
      this.pendingApply = apply;
      this.pendingAction = 'reject';
      this.remarkDialogVisible = true;
    },
    
    // 确认审核操作
    async confirmRemark() {
      if (!this.pendingApply || !this.pendingAction) {
        this.remarkDialogVisible = false;
        return;
      }
      
      this.remarkLoading = true;
      try {
        const token = this.getAdminToken();
        
        // 准备请求配置
        const config = {
          headers: {
            'Content-Type': 'application/x-www-form-urlencoded'
          }
        };
        
        // 如果有token，添加Authorization头
        if (token) {
          config.headers['Authorization'] = `Bearer ${token}`;
        }
        
        const applyId = this.pendingApply.id;
        
        // 构建请求参数
        const params = new URLSearchParams();
        params.append('applyId', applyId);
        
        if (this.remarkText) {
          params.append('adminRemark', this.remarkText);
        }
        
        // 根据操作选择 API
        let apiUrl = '';
        if (this.pendingAction === 'approve') {
          apiUrl = '/api/shop/admin/approve';
        } else {
          apiUrl = '/api/shop/admin/reject';
        }
        
        const response = await this.$axios.post(apiUrl, params, config);
        
        if (response.data && response.data.success) {
          const actionText = this.pendingAction === 'approve' ? '通过' : '拒绝';
          this.$message.success(`申请${actionText}成功`);
          
          // 更新本地数据
          const status = this.pendingAction === 'approve' ? 'approved' : 'rejected';
          const index = this.applications.findIndex(a => a.id === applyId);
          
          if (index !== -1) {
            // 更新申请状态
            this.applications[index].status = status;
            this.applications[index].adminRemark = this.remarkText || '';
            
            // 同步到allApplications
            const allIndex = this.allApplications.findIndex(a => a.id === applyId);
            if (allIndex !== -1) {
              this.allApplications[allIndex].status = status;
              this.allApplications[allIndex].adminRemark = this.remarkText || '';
            }
            
            // 重新计算统计
            this.calculateStats();
          }
          
          this.resetRemarkDialog();
        } else {
          this.$message.error(response.data.message || '操作失败');
        }
      } catch (error) {
        console.error('审核操作失败:', error);
        
        if (error.response && error.response.data) {
          this.$message.error(`操作失败: ${error.response.data.message || '未知错误'}`);
        } else {
          this.$message.error('操作失败，请检查网络连接');
        }
      } finally {
        this.remarkLoading = false;
      }
    },
    
    // 重置审核对话框
    resetRemarkDialog() {
      this.remarkDialogVisible = false;
      this.remarkText = '';
      this.pendingAction = null;
      this.pendingApply = null;
    },
    
    handleSizeChange(size) {
      this.pageSize = size;
      this.currentPage = 1;
    },
    
    handleCurrentChange(page) {
      this.currentPage = page;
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
.shop-management {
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

.tab-container {
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  overflow: hidden;
  padding: 20px;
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

.apply-detail {
  padding: 20px 0;
}

.apply-detail h4 {
  margin: 0 0 10px 0;
  color: #409EFF;
  font-size: 16px;
  font-weight: 600;
}

.apply-detail p {
  margin: 0 0 10px 0;
  color: #606266;
  line-height: 1.5;
}

.remark-dialog .el-textarea {
  margin-top: 10px;
}
</style>