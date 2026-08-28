<template>
  <div class="report-management">
    <!-- 举报统计 -->
    <div class="report-stats">
      <el-row :gutter="20">
        <el-col :span="6">
          <el-card class="stat-card">
            <div class="stat-title">总举报数</div>
            <div class="stat-value">{{ reportStats.total || 0 }}</div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card class="stat-card">
            <div class="stat-title">待处理举报</div>
            <div class="stat-value">{{ reportStats.pending || 0 }}</div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card class="stat-card">
            <div class="stat-title">今日举报</div>
            <div class="stat-value">{{ reportStats.today || 0 }}</div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card class="stat-card">
            <div class="stat-title">24小时内举报</div>
            <div class="stat-value">{{ reportStats.last24h || 0 }}</div>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <!-- 举报筛选 -->
    <div class="report-filter">
      <el-form :inline="true" :model="reportFilter" class="filter-form">
        <el-form-item label="举报状态">
          <el-select v-model="reportFilter.status" placeholder="全部状态">
            <el-option label="全部" value=""></el-option>
            <el-option label="待处理" value="pending"></el-option>
            <el-option label="已处理" value="resolved"></el-option>
            <el-option label="已忽略" value="ignored"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="举报类型">
          <el-select v-model="reportFilter.targetType" placeholder="全部类型">
            <el-option label="全部" value=""></el-option>
            <el-option label="帖子" value="post"></el-option>
            <el-option label="评论" value="comment"></el-option>
            <el-option label="用户" value="user"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="举报原因">
          <el-select v-model="reportFilter.category" placeholder="全部原因">
            <el-option label="全部" value=""></el-option>
            <el-option label="垃圾广告" value="spam"></el-option>
            <el-option label="暴力内容" value="violence"></el-option>
            <el-option label="色情内容" value="pornography"></el-option>
            <el-option label="骚扰谩骂" value="harassment"></el-option>
            <el-option label="违法信息" value="illegal"></el-option>
            <el-option label="其他原因" value="other"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="reportFilter.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="yyyy-MM-dd"
          ></el-date-picker>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadReports" :loading="reportLoading">
            搜索
          </el-button>
          <el-button @click="resetReportFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 批量操作举报 -->
    <div v-if="selectedReportIds.length > 0" class="batch-selection">
      <div class="batch-info">
        已选择 <span class="selected-count">{{ selectedReportIds.length }}</span> 个举报
      </div>
      <div class="batch-actions">
        <el-button size="small" type="danger" @click="batchResolveReports('delete_post')">
          批量删除内容
        </el-button>
        <el-button size="small" type="warning" @click="batchResolveReports('warn_user')">
          批量警告用户
        </el-button>
        <el-button size="small" @click="batchResolveReports('ignore')">
          批量忽略
        </el-button>
        <el-button size="small" type="text" @click="clearReportSelection">
          清空选择
        </el-button>
      </div>
    </div>

    <!-- 举报列表 -->
    <el-table 
      :data="reportList" 
      style="width: 100%" 
      border 
      v-loading="reportLoading"
      max-height="600"
      @selection-change="handleReportSelectionChange"
    >
      <el-table-column type="selection" width="55" align="center"></el-table-column>
      <el-table-column type="index" label="序号" width="60" align="center"></el-table-column>
      <el-table-column label="举报人" width="120" align="center">
        <template slot-scope="scope">
          <div class="reporter-info">
            <img :src="scope.row.userAvatar" alt="头像" class="reporter-avatar">
            <span>{{ scope.row.userName }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="举报类型" width="100" align="center">
        <template slot-scope="scope">
          <el-tag :type="getReportTypeTag(scope.row.targetType)" size="small">
            {{ getReportTypeText(scope.row.targetType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="举报原因" width="120" align="center">
        <template slot-scope="scope">
          <el-tag :type="getCategoryTag(scope.row.category)" size="small">
            {{ getCategoryText(scope.row.category) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="举报目标" min-width="150">
        <template slot-scope="scope">
          <div class="target-info">
            <div v-if="scope.row.targetType === 'post'" class="target-content">
              <div class="content-preview">
                {{ scope.row.targetContent || '帖子内容' }}
              </div>
              <div class="target-meta">
                <span>ID: {{ scope.row.targetId }}</span>
              </div>
            </div>
            <div v-else-if="scope.row.targetType === 'comment'" class="target-content">
              <div class="content-preview">
                {{ scope.row.targetContent || '评论内容' }}
              </div>
              <div class="target-meta">
                <span>ID: {{ scope.row.targetId }}</span>
              </div>
            </div>
            <div v-else class="target-content">
              <div class="content-preview" v-if="scope.row.targetContent">
                {{ scope.row.targetContent }}
              </div>
              <div class="target-meta">
                <span>用户ID: {{ scope.row.targetId }}</span>
              </div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="举报理由" min-width="200">
        <template slot-scope="scope">
          <div class="report-reason">
            <div class="reason-text">{{ scope.row.reason }}</div>
            <div class="reason-meta">
              <el-tag 
                :type="getStatusTag(scope.row.status)"
                size="mini"
              >
                {{ getStatusText(scope.row.status) }}
              </el-tag>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="举报时间" width="180" align="center">
        <template slot-scope="scope">
          {{ formatDate(scope.row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" align="center" fixed="right">
        <template slot-scope="scope">
          <el-button 
            size="mini" 
            type="primary"
            @click="viewReportDetail(scope.row)"
          >
            查看详情
          </el-button>
          
          <el-button 
            v-if="scope.row.status === 'pending'"
            size="mini" 
            type="success"
            @click="openResolveDialog(scope.row)"
            :loading="scope.row.resolving"
          >
            处理
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-container">
      <el-pagination
        :current-page="reportPage"
        :page-size="reportPageSize"
        :total="reportTotal"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleReportSizeChange"
        @current-change="handleReportCurrentChange"
        :disabled="reportLoading"
      ></el-pagination>
    </div>

    <!-- 举报详情对话框 -->
    <el-dialog
      title="举报详情"
      :visible.sync="reportDetailDialogVisible"
      width="800px"
    >
      <div v-if="currentReport" class="report-detail">
        <div class="section">
          <h3 class="section-title">举报信息</h3>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="举报人">
              <div class="user-cell">
                <img :src="currentReport.userAvatar" alt="头像" class="user-avatar-small">
                <span>{{ currentReport.userName }}</span>
              </div>
            </el-descriptions-item>
            <el-descriptions-item label="举报类型">
              <el-tag :type="getReportTypeTag(currentReport.targetType)" size="small">
                {{ getReportTypeText(currentReport.targetType) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="举报原因">
              <el-tag :type="getCategoryTag(currentReport.category)" size="small">
                {{ getCategoryText(currentReport.category) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="目标ID">
              {{ currentReport.targetId }}
            </el-descriptions-item>
            <el-descriptions-item label="举报时间">
              {{ formatDate(currentReport.createdAt) }}
            </el-descriptions-item>
            <el-descriptions-item label="处理状态">
              <el-tag 
                :type="getStatusTag(currentReport.status)"
                size="small"
              >
                {{ getStatusText(currentReport.status) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="最后更新时间">
              {{ formatDate(currentReport.updatedAt) }}
            </el-descriptions-item>
            <el-descriptions-item v-if="currentReport.handleAction" label="处理动作">
              {{ getActionText(currentReport.handleAction) }}
            </el-descriptions-item>
            <el-descriptions-item v-if="currentReport.adminName" label="处理人">
              {{ currentReport.adminName }}
            </el-descriptions-item>
            <el-descriptions-item v-if="currentReport.handleRemark" label="处理备注" :span="2">
              {{ currentReport.handleRemark }}
            </el-descriptions-item>
            <el-descriptions-item v-if="currentReport.handledAt" label="处理时间">
              {{ formatDate(currentReport.handledAt) }}
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <div class="section">
          <h3 class="section-title">举报理由</h3>
          <div class="reason-content">
            {{ currentReport.reason }}
          </div>
        </div>

        <div v-if="currentReport.targetType === 'post'" class="section">
          <h3 class="section-title">被举报帖子</h3>
          <div class="reported-content">
            <div class="post-preview">
              <p>帖子ID: {{ currentReport.targetId }}</p>
              <el-button 
                type="text"
                @click="viewPostDetail(currentReport.targetId)"
              >
                查看帖子详情
              </el-button>
            </div>
          </div>
        </div>

        <div v-if="currentReport.targetType === 'comment'" class="section">
          <h3 class="section-title">被举报评论</h3>
          <div class="reported-content">
            <div class="comment-preview">
              <p>评论ID: {{ currentReport.targetId }}</p>
              <!-- 可以显示评论内容 -->
            </div>
          </div>
        </div>

        <div v-if="currentReport.targetType === 'user'" class="section">
          <h3 class="section-title">被举报用户</h3>
          <div class="reported-content">
            <div class="user-preview">
              <p v-if="currentReport.targetContent">
                {{ currentReport.targetContent }}
              </p>
              <p>用户ID: {{ currentReport.targetId }}</p>
              <el-button 
                type="text"
                @click="viewUserDetail(currentReport.targetId)"
              >
                查看用户详情
              </el-button>
            </div>
          </div>
        </div>
      </div>

      <span slot="footer" class="dialog-footer">
        <el-button @click="reportDetailDialogVisible = false">关闭</el-button>
        <el-button 
          v-if="currentReport && currentReport.status === 'pending'"
          type="success" 
          @click="openResolveDialog(currentReport)"
        >
          处理举报
        </el-button>
      </span>
    </el-dialog>

    <!-- 处理举报对话框 -->
    <el-dialog
      title="处理举报"
      :visible.sync="resolveDialogVisible"
      width="500px"
      :close-on-click-modal="false"
      @close="resetResolveForm"
    >
      <div v-if="currentReport" class="resolve-dialog-content">
        <el-form :model="resolveForm" :rules="resolveRules" ref="resolveForm" label-width="100px">
          <el-form-item label="举报ID">
            <el-input v-model="resolveForm.reportId" disabled></el-input>
          </el-form-item>
          <el-form-item label="举报类型">
            <el-input 
              :value="getReportTypeText(currentReport.targetType)" 
              disabled
            ></el-input>
          </el-form-item>
          <el-form-item label="举报原因">
            <el-input 
              :value="getCategoryText(currentReport.category)" 
              disabled
            ></el-input>
          </el-form-item>
          <el-form-item label="目标ID">
            <el-input v-model="currentReport.targetId" disabled></el-input>
          </el-form-item>
          <el-form-item label="处理动作" prop="action" required>
            <el-select 
              v-model="resolveForm.action" 
              placeholder="请选择处理动作"
              style="width: 100%;"
            >
              <el-option label="删除内容" value="delete_post"></el-option>
              <el-option label="警告用户" value="warn_user"></el-option>
              <el-option label="封禁用户" value="ban_user"></el-option>
              <el-option label="忽略举报" value="ignore"></el-option>
            </el-select>
            <div class="action-tips">
              <p v-if="resolveForm.action === 'delete_post'">
                <i class="el-icon-warning"></i> 将删除被举报的内容
              </p>
              <p v-if="resolveForm.action === 'warn_user'">
                <i class="el-icon-warning"></i> 将向用户发送警告通知
              </p>
              <p v-if="resolveForm.action === 'ban_user'">
                <i class="el-icon-warning"></i> 将封禁该用户，请填写下方封禁天数
              </p>
              <p v-if="resolveForm.action === 'ignore'">
                <i class="el-icon-warning"></i> 将忽略此举报，不做任何处理
              </p>
            </div>
          </el-form-item>

          <!-- 封禁天数输入框，仅当选择封禁用户时显示 -->
          <el-form-item label="封禁天数" prop="banDays" v-if="resolveForm.action === 'ban_user'">
            <el-input-number
              v-model="resolveForm.banDays"
              :min="0"
              :max="9999"
              :step="1"
              placeholder="留空或0表示永久封禁"
              style="width: 100%;"
            ></el-input-number>
            <span class="tip-text" style="color: #909399; font-size: 12px; margin-left: 8px;">
              不填或0表示永久封禁
            </span>
          </el-form-item>

          <el-form-item label="处理备注" prop="remark" required>
            <el-input
              v-model="resolveForm.remark"
              type="textarea"
              :rows="3"
              placeholder="请输入处理备注（至少5个字符）"
              maxlength="500"
              show-word-limit
            ></el-input>
          </el-form-item>
        </el-form>
      </div>
      
      <span slot="footer" class="dialog-footer">
        <el-button @click="resolveDialogVisible = false">取消</el-button>
        <el-button 
          type="primary" 
          @click="confirmResolveReport"
          :loading="resolving"
        >
          确认处理
        </el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { format } from 'date-fns'

export default {
  name: 'ReportManagement',
  data() {
    return {
      // 举报管理相关数据
      reportStats: {
        total: 0,
        pending: 0,
        resolved: 0,
        today: 0,
        last24h: 0
      },
      reportList: [],
      reportFilter: {
        status: '',
        targetType: '',
        category: '',
        dateRange: []
      },
      reportPage: 1,
      reportPageSize: 20,
      reportTotal: 0,
      reportLoading: false,
      reportDetailDialogVisible: false,
      resolveDialogVisible: false,
      currentReport: null,
      selectedReportIds: [],
      
      // 处理举报表单
      resolveForm: {
        reportId: '',
        action: 'delete_post',
        remark: '',
        banDays: null
      },
      resolving: false,
      
      // 表单验证规则
      resolveRules: {
        action: [
          { required: true, message: '请选择处理动作', trigger: 'change' }
        ],
        remark: [
          { required: true, message: '请输入处理备注', trigger: 'blur' },
          { min: 5, message: '备注至少5个字符', trigger: 'blur' }
        ]
      }
    };
  },
  computed: {
    userId() {
      const userId = localStorage.getItem('userId');
      return userId || '1';
    }
  },
  mounted() {
    this.loadReportStats();
    this.loadReports();
  },
  methods: {
    // 加载举报统计
    async loadReportStats() {
      try {
        const response = await this.$axios.get('/api/reports/stats', {
          headers: {
            userid: this.userId
          }
        });
        
        if (response.data.success) {
          this.reportStats = response.data.data;
        }
      } catch (error) {
        console.error('获取举报统计失败:', error);
        this.$message.error('获取举报统计失败');
      }
    },
    
    // 加载举报列表
    async loadReports() {
      this.reportLoading = true;
      try {
        const params = {
          page: this.reportPage - 1,
          size: this.reportPageSize
        };
        
        // 根据筛选条件添加参数
        if (this.reportFilter.status) {
          params.status = this.reportFilter.status;
        }
        
        if (this.reportFilter.targetType) {
          params.targetType = this.reportFilter.targetType;
        }
        
        if (this.reportFilter.category) {
          params.category = this.reportFilter.category;
        }
        
        if (this.reportFilter.dateRange && this.reportFilter.dateRange.length === 2) {
          params.startDate = this.reportFilter.dateRange[0];
          params.endDate = this.reportFilter.dateRange[1];
        }
        
        // 清理空参数
        Object.keys(params).forEach(key => {
          if (params[key] === undefined || params[key] === null || params[key] === '') {
            delete params[key];
          }
        });
        
        console.log('加载举报列表参数:', params);
        
        const response = await this.$axios.get('/api/reports/list', {
          params,
          headers: {
            userid: this.userId
          }
        });
        
        if (response.data.success) {
          this.reportList = response.data.data || [];
          this.reportTotal = response.data.total || 0;
          
          // 为每个举报项添加处理状态
          this.reportList.forEach(report => {
            this.$set(report, 'resolving', false);
          });
        } else {
          this.$message.error(response.data.message || '获取举报列表失败');
          this.reportList = [];
          this.reportTotal = 0;
        }
      } catch (error) {
        console.error('获取举报列表失败:', error);
        
        if (error.response) {
          switch (error.response.status) {
            case 401:
              this.$message.error('登录已过期，请重新登录');
              break;
            case 403:
              this.$message.error('权限不足，无法访问举报管理');
              break;
            default:
              this.$message.error(`获取举报列表失败: ${error.response.data?.message || '服务器错误'}`);
          }
        } else if (error.request) {
          this.$message.error('网络错误，请检查网络连接');
        } else {
          this.$message.error('请求失败，请重试');
        }
        
        this.reportList = [];
        this.reportTotal = 0;
      } finally {
        this.reportLoading = false;
      }
    },
    
    // 查看举报详情
    async viewReportDetail(report) {
      try {
        const response = await this.$axios.get(`/api/reports/${report.id}`, {
          headers: {
            userid: this.userId
          }
        });
        
        if (response.data.success) {
          this.currentReport = response.data.data;
          this.reportDetailDialogVisible = true;
        } else {
          this.$message.error('获取举报详情失败');
        }
      } catch (error) {
        console.error('获取举报详情失败:', error);
        this.$message.error('获取举报详情失败');
      }
    },
    
    // 打开处理举报对话框
    openResolveDialog(report) {
      this.currentReport = report;
      this.resolveForm = {
        reportId: report.id,
        action: 'delete_post',
        remark: '',
        banDays: null
      };
      this.resolveDialogVisible = true;
    },
    
    // 确认处理举报
    async confirmResolveReport() {
      this.$refs.resolveForm.validate(async (valid) => {
        if (!valid) {
          return;
        }
        
        this.resolving = true;
        try {
          // 构造请求体
          const requestData = {
            action: this.resolveForm.action,
            remark: this.resolveForm.remark
          };
          // 如果动作是封禁用户，添加banDays字段
          if (this.resolveForm.action === 'ban_user') {
            requestData.banDays = this.resolveForm.banDays;
          }

          // 首先标记当前举报正在处理
          if (this.currentReport) {
            this.currentReport.resolving = true;
          }
          
          const response = await this.$axios.post(
            `/api/reports/${this.resolveForm.reportId}/resolve`,
            requestData,
            {
              headers: {
                userid: this.userId
              }
            }
          );
          
          if (response.data.success) {
            this.$message.success('处理成功');
            this.resolveDialogVisible = false;
            
            // 刷新举报列表和统计
            await Promise.all([
              this.loadReports(),
              this.loadReportStats()
            ]);
            
            // 如果举报详情对话框打开着，也更新
            if (this.currentReport && this.reportDetailDialogVisible) {
              // 重新加载当前举报详情
              await this.viewReportDetail(this.currentReport);
            }
          } else {
            this.$message.error(response.data.message || '处理失败');
          }
        } catch (error) {
          console.error('处理举报失败:', error);
          
          if (error.response) {
            switch (error.response.status) {
              case 400:
                this.$message.error('请求参数错误: ' + (error.response.data?.message || ''));
                break;
              case 404:
                this.$message.error('举报不存在或已被处理');
                this.loadReports(); // 重新加载列表
                break;
              default:
                this.$message.error(`处理失败: ${error.response.data?.message || '服务器错误'}`);
            }
          } else {
            this.$message.error('处理失败，请检查网络连接');
          }
        } finally {
          this.resolving = false;
          if (this.currentReport) {
            this.currentReport.resolving = false;
          }
        }
      });
    },
    
    // 批量处理举报
    batchResolveReports(action) {
      if (this.selectedReportIds.length === 0) {
        this.$message.warning('请先选择要处理的举报');
        return;
      }
      
      const actionText = {
        'delete_post': '删除内容',
        'warn_user': '警告用户',
        'ignore': '忽略'
      }[action] || '处理';
      
      this.$confirm(`确认要批量${actionText}选中的${this.selectedReportIds.length}个举报吗？`, '批量操作确认', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          // 批量处理不支持封禁（因为需要每个举报单独指定天数），这里只保留原有动作
          const promises = this.selectedReportIds.map(reportId => 
            this.$axios.post(`/api/reports/${reportId}/resolve`, {
              action: action,
              remark: '批量处理'
            }, { headers: { userid: this.userId } })
          );
          
          await Promise.all(promises);
          this.$message.success('批量处理成功');
          this.loadReports();
          this.selectedReportIds = [];
        } catch (error) {
          console.error('批量处理失败:', error);
          this.$message.error('批量处理失败');
        }
      });
    },
    
    // 处理举报 - 兼容原来的方法
    async handleReport(report, action) {
      if (action === 'resolve') {
        this.openResolveDialog(report);
      } else if (action === 'delete') {
        this.$confirm('确认删除此举报记录？', '警告', {
          confirmButtonText: '删除',
          cancelButtonText: '取消',
          type: 'error'
        }).then(() => {
          // 这里调用删除举报的接口
          this.$message.success('删除成功');
          this.loadReports();
          this.reportDetailDialogVisible = false;
        });
      }
    },
    
    // 举报选择变化
    handleReportSelectionChange(selection) {
      this.selectedReportIds = selection.map(item => item.id);
    },
    
    // 清空举报选择
    clearReportSelection() {
      this.selectedReportIds = [];
    },
    
    // 重置处理表单
    resetResolveForm() {
      this.resolveForm = {
        reportId: '',
        action: 'delete_post',
        remark: '',
        banDays: null
      };
      if (this.$refs.resolveForm) {
        this.$refs.resolveForm.clearValidate();
      }
    },
    
    // 获取举报类型文本
    getReportTypeText(type) {
      const typeMap = {
        'post': '帖子',
        'comment': '评论',
        'user': '用户'
      };
      return typeMap[type] || type;
    },
    
    // 获取举报类型标签样式
    getReportTypeTag(type) {
      const tagMap = {
        'post': 'primary',
        'comment': 'info',
        'user': 'warning'
      };
      return tagMap[type] || 'default';
    },
    
    // 获取举报原因文本
    getCategoryText(category) {
      const categoryMap = {
        'spam': '垃圾广告',
        'violence': '暴力内容',
        'pornography': '色情内容',
        'harassment': '骚扰谩骂',
        'illegal': '违法信息',
        'other': '其他原因'
      };
      return categoryMap[category] || category;
    },
    
    // 获取举报原因标签样式
    getCategoryTag(category) {
      const tagMap = {
        'spam': 'info',
        'violence': 'danger',
        'pornography': 'danger',
        'harassment': 'warning',
        'illegal': 'danger',
        'other': ''
      };
      return tagMap[category] || 'default';
    },
    
    // 获取状态文本
    getStatusText(status) {
      const statusMap = {
        'pending': '待处理',
        'resolved': '已处理',
        'ignored': '已忽略'
      };
      return statusMap[status] || status;
    },
    
    // 获取状态标签样式
    getStatusTag(status) {
      const tagMap = {
        'pending': 'warning',
        'resolved': 'success',
        'ignored': 'info'
      };
      return tagMap[status] || 'default';
    },
    
    // 获取处理动作文本
    getActionText(action) {
      const actionMap = {
        'delete_post': '删除内容',
        'warn_user': '警告用户',
        'ban_user': '封禁用户',
        'ignore': '忽略举报'
      };
      return actionMap[action] || action;
    },
    
    // 查看帖子详情
    viewPostDetail(postId) {
      this.$message.info(`查看帖子 ${postId} 的详情`);
      // 可以在这里跳转到帖子详情页
    },
    
    // 查看用户详情
    viewUserDetail(userId) {
      // 跳转到用户管理页面并携带用户ID参数
      this.$router.push({ path: '/admin/user', query: { userId: userId } });
    },
    
    // 重置举报筛选
    resetReportFilter() {
      this.reportFilter = {
        status: '',
        targetType: '',
        category: '',
        dateRange: []
      };
      this.reportPage = 1;
      this.loadReports();
    },
    
    // 举报列表分页大小变化
    handleReportSizeChange(newSize) {
      this.reportPageSize = newSize;
      this.reportPage = 1;
      this.loadReports();
    },
    
    // 举报列表页码变化
    handleReportCurrentChange(newPage) {
      this.reportPage = newPage;
      this.loadReports();
    },
    
    formatDate(date) {
      if (!date) return '';
      try {
        return format(new Date(date), 'yyyy-MM-dd HH:mm:ss');
      } catch (error) {
        return date;
      }
    }
  }
};
</script>

<style scoped>
.report-management {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 64px);
}

.report-stats {
  margin-bottom: 24px;
}

.stat-card {
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.stat-title {
  font-size: 14px;
  color: #909399;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
}

.report-filter {
  margin-bottom: 20px;
  padding: 15px;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.filter-form {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.batch-selection {
  margin-bottom: 20px;
  padding: 15px;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.batch-info {
  font-size: 14px;
  color: #606266;
}

.selected-count {
  font-weight: bold;
  color: #409eff;
}

.batch-actions {
  display: flex;
  gap: 10px;
}

.reporter-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.reporter-avatar {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  object-fit: cover;
}

.target-info {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.target-content {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.content-preview {
  font-size: 14px;
  line-height: 1.5;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.target-meta {
  font-size: 12px;
  color: #909399;
}

.report-reason {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.reason-text {
  font-size: 14px;
  line-height: 1.5;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.reason-meta {
  display: flex;
  justify-content: flex-start;
}

.pagination-container {
  margin-top: 20px;
  padding: 15px;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  display: flex;
  justify-content: center;
}

/* 举报详情对话框样式 */
.report-detail {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.section {
  margin-bottom: 20px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 10px;
  padding-bottom: 5px;
  border-bottom: 1px solid #ebeef5;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-avatar-small {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  object-fit: cover;
}

.reason-content {
  font-size: 14px;
  line-height: 1.5;
  color: #303133;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}

.reported-content {
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}

.post-preview, .comment-preview, .user-preview {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

/* 处理举报对话框样式 */
.resolve-dialog-content {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.action-tips {
  margin-top: 10px;
  font-size: 12px;
  color: #909399;
}

.action-tips p {
  margin: 5px 0;
}
</style>