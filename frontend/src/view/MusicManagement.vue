<template>
  <div class="music-management">
    <div class="page-header">
      <h2>音乐管理</h2>
      <p class="page-subtitle">审核用户上传的音乐作品</p>
    </div>

    <!-- 统计卡片 -->
    <div class="stats-cards">
      <el-card shadow="hover" class="stat-card">
        <div class="stat-content">
          <div class="stat-icon pending">
            <i class="el-icon-time"></i>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.pending || 0 }}</div>
            <div class="stat-label">待审核</div>
          </div>
        </div>
      </el-card>
      
      <el-card shadow="hover" class="stat-card">
        <div class="stat-content">
          <div class="stat-icon approved">
            <i class="el-icon-success"></i>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.approved || 0 }}</div>
            <div class="stat-label">已通过</div>
          </div>
        </div>
      </el-card>
      
      <el-card shadow="hover" class="stat-card">
        <div class="stat-content">
          <div class="stat-icon rejected">
            <i class="el-icon-warning"></i>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.rejected || 0 }}</div>
            <div class="stat-label">已拒绝</div>
          </div>
        </div>
      </el-card>
      
      <el-card shadow="hover" class="stat-card">
        <div class="stat-content">
          <div class="stat-icon total">
            <i class="el-icon-collection"></i>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.total || 0 }}</div>
            <div class="stat-label">总记录</div>
          </div>
        </div>
      </el-card>
    </div>

    <div class="filter-section">
      <div class="filter-row">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索歌曲名称、歌手"
          style="width: 300px;"
          prefix-icon="el-icon-search"
          clearable
          @keyup.enter="handleSearch"
        ></el-input>
        
        <el-select v-model="statusFilter" placeholder="状态筛选" style="width: 150px; margin-left: 15px;">
          <el-option label="全部" value=""></el-option>
          <el-option label="待审核" value="pending"></el-option>
          <el-option label="已通过" value="approved"></el-option>
          <el-option label="已拒绝" value="rejected"></el-option>
        </el-select>

        <el-button type="primary" style="margin-left: 15px;" @click="handleSearch">
          <i class="el-icon-search"></i> 搜索
        </el-button>
        <el-button style="margin-left: 10px;" @click="resetFilters">
          <i class="el-icon-refresh"></i> 重置
        </el-button>
      </div>
    </div>

    <!-- 上传记录表格 -->
    <el-card shadow="never" class="table-card">
      <el-table 
        :data="uploadList" 
        style="width: 100%" 
        stripe
        v-loading="loading"
      >
        <el-table-column type="index" label="序号" width="80" align="center"></el-table-column>
        
        <el-table-column label="歌曲信息" min-width="250">
          <template slot-scope="scope">
            <div class="song-info">
              <div class="song-cover" v-if="getCoverUrl(scope.row.coverpath)">
                <img :src="getCoverUrl(scope.row.coverpath)" alt="封面" @error="handleImageError(scope.$index)">
              </div>
              <div class="song-details">
                <div class="song-title">{{ scope.row.songname || '未命名' }}</div>
                <div class="song-artist">{{ scope.row.artist || '未知歌手' }}</div>
                <div class="song-time">
                  <i class="el-icon-time"></i>
                  {{ formatTime(scope.row.uploadtime) }}
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="用户信息" width="150">
          <template slot-scope="scope">
            <div class="user-info">
              <div class="user-type">
                <el-tag 
                  :type="scope.row.usertype === 'creator' ? 'success' : 'info'"
                  size="small"
                  effect="plain"
                >
                  {{ scope.row.usertype === 'creator' ? '音乐人' : '普通用户' }}
                </el-tag>
              </div>
              <div class="user-id">ID: {{ scope.row.userid }}</div>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column prop="status" label="审核状态" width="120" align="center">
          <template slot-scope="scope">
            <el-tag 
              :type="getStatusType(scope.row.status)"
              size="medium"
              effect="light"
              class="status-tag"
            >
              {{ getStatusText(scope.row.status) }}
            </el-tag>
            <div v-if="scope.row.reason" class="reject-reason">
              <el-tooltip :content="scope.row.reason" placement="top">
                <i class="el-icon-warning"></i> 有拒绝原因
              </el-tooltip>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="审核信息" width="180">
          <template slot-scope="scope">
            <div class="review-info">
              <div v-if="scope.row.reviewerid">
                <span>审核员: {{ scope.row.reviewerid }}</span>
              </div>
              <div v-if="scope.row.reviewtime">
                <span>审核时间: {{ formatTime(scope.row.reviewtime) }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="操作" width="320" align="center" fixed="right">
          <template slot-scope="scope">
            <div class="action-buttons-container">
              <!-- 播放预览 -->
              <el-button 
                v-if="scope.row.audiopath && scope.row.status === 'pending'"
                size="mini" 
                type="text"
                icon="el-icon-video-play"
                @click="playPreview(scope.row)"
              >预览</el-button>
              
              <!-- 审核操作 -->
              <div v-if="scope.row.status === 'pending'" class="review-actions">
                <el-button 
                  size="mini" 
                  type="success"
                  icon="el-icon-check"
                  @click="handleApprove(scope.row)"
                >通过</el-button>
                
                <el-button 
                  size="mini" 
                  type="warning"
                  icon="el-icon-close"
                  @click="handleReject(scope.row)"
                >拒绝</el-button>
              </div>
              
              <!-- 已审核操作 -->
              <div v-else class="reviewed-actions">
                <el-button 
                  v-if="scope.row.status === 'approved' && scope.row.songId"
                  size="mini" 
                  type="info"
                  icon="el-icon-view"
                  @click="viewSong(scope.row)"
                >查看歌曲</el-button>
                
                <el-button 
                  v-if="scope.row.status === 'rejected' && scope.row.reason"
                  size="mini" 
                  type="text"
                  icon="el-icon-chat-dot-round"
                  @click="showRejectReason(scope.row)"
                >原因</el-button>
              </div>
              
              <!-- 查看详情 -->
              <el-button 
                size="mini" 
                type="primary"
                icon="el-icon-document"
                @click="viewDetail(scope.row)"
              >详情</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container">
        <el-pagination
          :current-page="currentPage"
          :page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        ></el-pagination>
      </div>
    </el-card>

    <!-- 审核拒绝原因对话框 -->
    <el-dialog
      title="审核拒绝"
      :visible.sync="rejectDialogVisible"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form :model="rejectForm" label-width="80px">
        <el-form-item label="拒绝原因" required>
          <el-input
            type="textarea"
            v-model="rejectForm.reason"
            placeholder="请输入拒绝原因"
            :rows="4"
            maxlength="500"
            show-word-limit
          ></el-input>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmReject" :loading="rejectLoading">
          确认拒绝
        </el-button>
      </div>
    </el-dialog>

    <!-- 音频预览对话框 -->
    <el-dialog
      title="音频预览"
      :visible.sync="previewDialogVisible"
      width="500px"
      @close="stopAudioPreview"
    >
      <div v-if="currentPreview" class="audio-preview-container">
        <div class="preview-info">
          <h4>{{ currentPreview.songname }}</h4>
          <p>{{ currentPreview.artist }}</p>
        </div>
        
        <div class="audio-player">
          <audio 
            ref="audioPreview" 
            controls 
            class="full-width-audio"
          >
            您的浏览器不支持音频播放
          </audio>
        </div>
        
        <div class="audio-info" v-if="currentPreview.status === 'approved' && currentPreview.songId">
          <p><i class="el-icon-info"></i> 此歌曲已审核通过，歌曲ID: {{ currentPreview.songId }}</p>
        </div>
      </div>
    </el-dialog>

    <!-- 上传记录详情对话框 -->
    <el-dialog
      :title="'上传记录详情 - ' + (currentDetail?.songname || '')"
      :visible.sync="detailDialogVisible"
      width="800px"
      :close-on-click-modal="false"
    >
      <div v-if="currentDetail" class="detail-container">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="记录ID">{{ currentDetail.id }}</el-descriptions-item>
          <el-descriptions-item label="歌曲ID" v-if="currentDetail.songId">{{ currentDetail.songId }}</el-descriptions-item>
          <el-descriptions-item label="歌曲名称">{{ currentDetail.songname }}</el-descriptions-item>
          <el-descriptions-item label="歌手">{{ currentDetail.artist }}</el-descriptions-item>
          <el-descriptions-item label="用户ID">{{ currentDetail.userid }}</el-descriptions-item>
          <el-descriptions-item label="用户类型">
            <el-tag :type="currentDetail.usertype === 'creator' ? 'success' : 'info'" size="small">
              {{ currentDetail.usertype === 'creator' ? '音乐人' : '普通用户' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="审核状态">
            <el-tag :type="getStatusType(currentDetail.status)" size="small">
              {{ getStatusText(currentDetail.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="上传时间">{{ formatTime(currentDetail.uploadtime) }}</el-descriptions-item>
          <el-descriptions-item label="审核时间" v-if="currentDetail.reviewtime">{{ formatTime(currentDetail.reviewtime) }}</el-descriptions-item>
          <el-descriptions-item label="审核员ID" v-if="currentDetail.reviewerid">{{ currentDetail.reviewerid }}</el-descriptions-item>
          <el-descriptions-item label="拒绝原因" v-if="currentDetail.reason" :span="2">
            {{ currentDetail.reason }}
          </el-descriptions-item>
          <el-descriptions-item label="音频路径" :span="2">
            <div class="path-info">
              {{ currentDetail.audiopath }}
              <el-button 
                v-if="currentDetail.status === 'pending'"
                size="mini" 
                type="text"
                @click="playPreview(currentDetail)"
                style="margin-left: 10px;"
              >预览</el-button>
            </div>
          </el-descriptions-item>
          <el-descriptions-item label="封面路径" :span="2" v-if="currentDetail.coverpath">
            <div class="path-info">
              {{ currentDetail.coverpath }}
              <el-button 
                size="mini" 
                type="text"
                @click="viewCover(currentDetail)"
                style="margin-left: 10px;"
              >查看</el-button>
            </div>
          </el-descriptions-item>
        </el-descriptions>

        <div class="preview-section" v-if="currentDetail.coverpath">
          <h4>封面预览</h4>
          <img :src="getCoverUrl(currentDetail.coverpath)" alt="封面" class="cover-preview" @error="handleDetailImageError">
        </div>
      </div>
    </el-dialog>

    <!-- 封面查看对话框 -->
    <el-dialog
      title="封面查看"
      :visible.sync="coverDialogVisible"
      width="600px"
      @close="coverDialogVisible = false"
    >
      <div v-if="currentCover" class="cover-view-container">
        <img :src="getCoverUrl(currentCover.coverpath)" alt="封面" class="full-cover" @error="handleCoverImageError">
        <div class="cover-info">
          <p><strong>歌曲:</strong> {{ currentCover.songname }}</p>
          <p><strong>歌手:</strong> {{ currentCover.artist }}</p>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'MusicManagement',
  data() {
    return {
      // 搜索筛选
      searchKeyword: '',
      statusFilter: '',
      
      // 分页
      currentPage: 1,
      pageSize: 10,
      total: 0,
      
      // 加载状态
      loading: false,
      rejectLoading: false,
      
      // 统计数据
      stats: {
        pending: 0,
        approved: 0,
        rejected: 0,
        total: 0
      },
      
      // 数据列表
      uploadList: [],
      
      // 对话框状态
      rejectDialogVisible: false,
      previewDialogVisible: false,
      detailDialogVisible: false,
      coverDialogVisible: false,
      
      // 当前操作记录
      currentRejectRecord: null,
      currentPreview: null,
      currentDetail: null,
      currentCover: null,
      
      // 拒绝表单
      rejectForm: {
        uploadId: null,
        reason: ''
      },
      
      // 图片错误处理
      imageErrorIndexes: new Set(),
      detailImageError: false,
      coverImageError: false
    };
  },
  watch: {
    statusFilter() {
      this.currentPage = 1;
      this.loadData();
    }
  },
  methods: {
    // ========== 数据加载 ==========
    async loadData() {
      try {
        this.loading = true;
        
        // 同时加载统计和列表
        await Promise.all([
          this.loadStats(),
          this.loadList()
        ]);
        
      } catch (error) {
        console.error('加载数据失败:', error);
        this.$message.error('加载失败: ' + (error.response?.data?.message || error.message));
      } finally {
        this.loading = false;
      }
    },
    
    async loadStats() {
      try {
        // 获取审核统计
        const response = await this.$axios.get('/api/upload/stats');
        
        if (response.data.success) {
          this.stats = response.data.data;
        }
      } catch (error) {
        console.error('加载统计失败:', error);
        this.$message.error('加载统计失败: ' + (error.response?.data?.message || error.message));
      }
    },
    
    async loadList() {
      try {
        // 获取上传列表 - 使用新的 /api/upload/list 接口
        const params = {
          page: this.currentPage - 1, // 后端页码从0开始
          size: this.pageSize
        };
        
        // 如果有状态筛选，使用list接口的status参数
        if (this.statusFilter) {
          params.status = this.statusFilter;
        }
        
        // 如果有搜索关键词，需要后端支持搜索功能
        if (this.searchKeyword.trim()) {
          // 暂时注释，因为后端可能需要支持搜索
          // params.keyword = this.searchKeyword;
        }
        
        let response;
        
        // 如果状态筛选为pending，使用pending接口获取待审核列表
        if (this.statusFilter === 'pending') {
          response = await this.$axios.get('/api/upload/pending', { params });
        } else {
          // 否则使用list接口获取指定状态的记录
          // 当statusFilter为空时，不传递status参数，后端会返回所有状态的记录
          response = await this.$axios.get('/api/upload/list', { params });
        }
        
        if (response.data.success) {
          // 处理不同的响应格式
          if (Array.isArray(response.data.data)) {
            // 如果是数组格式
            this.uploadList = response.data.data;
            this.total = response.data.total || response.data.data.length;
          } else if (response.data.data && response.data.data.content) {
            // 如果是分页格式
            this.uploadList = response.data.data.content;
            this.total = response.data.data.totalElements;
          } else {
            // 其他格式
            this.uploadList = response.data.data || [];
            this.total = response.data.total || response.data.data?.length || 0;
          }
        }
      } catch (error) {
        console.error('加载列表失败:', error);
        // 如果list接口不存在，回退到pending接口
        if (error.response?.status === 404 && this.statusFilter && this.statusFilter !== 'pending') {
          console.log('list接口不存在，使用pending接口');
          this.statusFilter = 'pending';
          await this.loadList();
        } else {
          throw error;
        }
      }
    },
    
    // ========== 辅助方法 ==========
    getAdminId() {
      // 从本地存储或登录信息获取管理员ID
      return localStorage.getItem('userId') || localStorage.getItem('adminId') || 1;
    },
    
    getStatusType(status) {
      const typeMap = {
        pending: 'warning',
        approved: 'success',
        rejected: 'danger'
      };
      return typeMap[status] || 'info';
    },
    
    getStatusText(status) {
      const textMap = {
        pending: '待审核',
        approved: '已通过',
        rejected: '已拒绝'
      };
      return textMap[status] || '未知';
    },
    
    getCoverUrl(path) {
      if (!path) return null;
      // 完整的OSS URL
      return `https://soundspace1.oss-cn-shenzhen.aliyuncs.com/${path}`;
    },
    
    formatTime(time) {
      if (!time) return '-';
      const date = new Date(time);
      return date.toLocaleString('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit'
      });
    },
    
    handleImageError(index) {
      // 图片加载失败时标记
      this.imageErrorIndexes.add(index);
    },
    
    handleDetailImageError() {
      this.detailImageError = true;
    },
    
    handleCoverImageError() {
      this.coverImageError = true;
      this.$message.warning('封面图片加载失败');
    },
    
    // ========== 搜索和筛选 ==========
    handleSearch() {
      this.currentPage = 1;
      this.loadData();
    },
    
    resetFilters() {
      this.searchKeyword = '';
      this.statusFilter = '';
      this.currentPage = 1;
      this.loadData();
    },
    
    // ========== 审核操作 ==========
    async handleApprove(row) {
      try {
        await this.$confirm(`确定通过歌曲 "${row.songname}" 的审核吗？`, '审核通过', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success'
        });
        
        this.loading = true;
        
        const response = await this.$axios.post(`/api/upload/${row.id}/approve`, null, {
          params: {
            reviewerId: this.getAdminId()
          }
        });
        
        if (response.data.success) {
          this.$message.success('审核通过成功');
          this.loadData(); // 重新加载数据
        } else {
          this.$message.error(response.data.message || '操作失败');
        }
      } catch (error) {
        if (error !== 'cancel') {
          console.error('审核通过失败:', error);
          this.$message.error(error.response?.data?.message || '操作失败');
        }
      } finally {
        this.loading = false;
      }
    },
    
    handleReject(row) {
      this.currentRejectRecord = row;
      this.rejectForm = {
        uploadId: row.id,
        reason: ''
      };
      this.rejectDialogVisible = true;
    },
    
    async confirmReject() {
      if (!this.rejectForm.reason.trim()) {
        this.$message.warning('请输入拒绝原因');
        return;
      }
      
      try {
        this.rejectLoading = true;
        
        const response = await this.$axios.post(`/api/upload/${this.rejectForm.uploadId}/reject`, null, {
          params: {
            reviewerId: this.getAdminId(),
            reason: this.rejectForm.reason
          }
        });
        
        if (response.data.success) {
          this.$message.success('审核拒绝成功');
          this.rejectDialogVisible = false;
          this.loadData(); // 重新加载数据
        } else {
          this.$message.error(response.data.message || '操作失败');
        }
      } catch (error) {
        console.error('审核拒绝失败:', error);
        this.$message.error(error.response?.data?.message || '操作失败');
      } finally {
        this.rejectLoading = false;
      }
    },
    
    showRejectReason(row) {
      this.$alert(row.reason || '无拒绝原因', '拒绝原因', {
        confirmButtonText: '确定'
      });
    },
    
    // ========== 查看详情 ==========
    async viewDetail(row) {
      try {
        this.loading = true;
        const response = await this.$axios.get(`/api/upload/${row.id}`);
        
        if (response.data.success) {
          this.currentDetail = response.data.data;
          this.detailDialogVisible = true;
          this.detailImageError = false;
        } else {
          this.$message.error(response.data.message || '获取详情失败');
        }
      } catch (error) {
        console.error('获取详情失败:', error);
        // 如果接口不存在或出错，直接显示当前行数据
        this.currentDetail = row;
        this.detailDialogVisible = true;
        this.detailImageError = false;
      } finally {
        this.loading = false;
      }
    },
    
    viewCover(row) {
      this.currentCover = row;
      this.coverImageError = false;
      this.coverDialogVisible = true;
    },
    
    // ========== 音频预览 ==========
    playPreview(row) {
      this.currentPreview = row;
      this.previewDialogVisible = true;
      
      // 等待对话框打开后设置音频源
      this.$nextTick(() => {
        if (this.$refs.audioPreview) {
          const audioUrl = `https://soundspace1.oss-cn-shenzhen.aliyuncs.com/${row.audiopath}`;
          this.$refs.audioPreview.src = audioUrl;
        }
      });
    },
    
    stopAudioPreview() {
      if (this.$refs.audioPreview) {
        this.$refs.audioPreview.pause();
        this.$refs.audioPreview.src = '';
      }
      this.currentPreview = null;
    },
    
    // ========== 分页 ==========
    handleSizeChange(newSize) {
      this.pageSize = newSize;
      this.currentPage = 1;
      this.loadData();
    },
    
    handleCurrentChange(newPage) {
      this.currentPage = newPage;
      this.loadData();
    },
    
    // ========== 查看歌曲 ==========
    viewSong(row) {
      if (row.songId) {
        // 这里可以跳转到歌曲详情页，传递songId
        this.$message.info(`查看歌曲ID: ${row.songId}`);
        // 示例：this.$router.push(`/song/detail/${row.songId}`);
      } else {
        this.$message.warning('此记录没有关联的歌曲ID');
      }
    }
  },
  mounted() {
    this.loadData();
  }
};
</script>

<style scoped>
.music-management {
  padding: 20px;
  background: #f5f7fa;
  min-height: calc(100vh - 60px);
}

.page-header {
  margin-bottom: 24px;
  padding: 16px 20px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.page-header h2 {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: 600;
  color: #303133;
}

.page-subtitle {
  color: #909399;
  font-size: 14px;
  margin: 0;
}

/* 统计卡片 */
.stats-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

@media (max-width: 1200px) {
  .stats-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .stats-cards {
    grid-template-columns: 1fr;
  }
}

.stat-card {
  border-radius: 8px;
  border: none;
  transition: all 0.3s ease;
  cursor: pointer;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
}

.stat-icon {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: white;
  flex-shrink: 0;
}

.stat-icon.pending {
  background: linear-gradient(135deg, #e6a23c 0%, #f0c78a 100%);
}

.stat-icon.approved {
  background: linear-gradient(135deg, #67c23a 0%, #95d475 100%);
}

.stat-icon.rejected {
  background: linear-gradient(135deg, #f56c6c 0%, #f8a5a5 100%);
}

.stat-icon.total {
  background: linear-gradient(135deg, #409EFF 0%, #66b1ff 100%);
}

.stat-info {
  flex: 1;
  min-width: 0;
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: #303133;
  line-height: 1;
  margin-bottom: 6px;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  font-weight: 500;
}

/* 筛选区域 */
.filter-section {
  background: #ffffff;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  margin-bottom: 20px;
}

.filter-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

@media (max-width: 768px) {
  .filter-row {
    flex-direction: column;
    align-items: stretch;
  }
  
  .filter-row .el-input,
  .filter-row .el-select,
  .filter-row .el-button {
    width: 100% !important;
    margin-left: 0 !important;
  }
}

/* 表格区域 */
.table-card {
  border-radius: 8px;
  border: none;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  margin-bottom: 20px;
}

.song-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.song-cover {
  width: 48px;
  height: 48px;
  border-radius: 6px;
  overflow: hidden;
  background: #f0f2f5;
  flex-shrink: 0;
  border: 1px solid #ebeef5;
}

.song-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.song-details {
  flex: 1;
  min-width: 0;
}

.song-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.song-artist {
  font-size: 13px;
  color: #606266;
  margin-bottom: 6px;
}

.song-time {
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 4px;
}

/* 用户信息 */
.user-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.user-type {
  display: inline-block;
}

.user-id {
  font-size: 12px;
  color: #909399;
}

/* 审核状态 */
.status-tag {
  font-weight: 600;
  min-width: 60px;
}

.reject-reason {
  margin-top: 6px;
  font-size: 11px;
  color: #f56c6c;
  display: flex;
  align-items: center;
  gap: 4px;
  cursor: pointer;
}

.reject-reason:hover {
  text-decoration: underline;
}

/* 审核信息 */
.review-info {
  font-size: 12px;
  color: #606266;
  line-height: 1.5;
}

/* 操作按钮 */
.action-buttons-container {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
  align-items: center;
}

.review-actions {
  display: inline-flex;
  gap: 8px;
}

.reviewed-actions {
  display: inline-flex;
  gap: 8px;
}

/* 分页 */
.pagination-container {
  margin-top: 20px;
  text-align: center;
  padding: 16px 0;
}

/* 音频预览 */
.audio-preview-container {
  text-align: center;
  padding: 10px;
}

.preview-info {
  margin-bottom: 20px;
  text-align: left;
}

.preview-info h4 {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px 0;
}

.preview-info p {
  font-size: 14px;
  color: #606266;
  margin: 0;
}

.audio-player {
  margin-bottom: 20px;
}

.audio-info {
  margin-top: 15px;
  padding: 10px;
  background-color: #f0f9ff;
  border-radius: 4px;
  border-left: 4px solid #409EFF;
}

.audio-info p {
  color: #606266;
  font-size: 13px;
  margin: 0;
  display: flex;
  align-items: center;
  gap: 6px;
}

.full-width-audio {
  width: 100%;
  border-radius: 4px;
}

/* 详情对话框 */
.detail-container {
  padding: 10px 0;
}

.path-info {
  display: flex;
  align-items: center;
  justify-content: space-between;
  word-break: break-all;
  font-family: monospace;
  font-size: 12px;
  background: #f5f7fa;
  padding: 8px;
  border-radius: 4px;
  margin-top: 4px;
}

.preview-section {
  margin-top: 20px;
  padding: 15px;
  border-top: 1px solid #ebeef5;
}

.preview-section h4 {
  margin: 0 0 15px 0;
  color: #303133;
  font-size: 16px;
}

.cover-preview {
  max-width: 100%;
  max-height: 300px;
  border-radius: 6px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  display: block;
  margin: 0 auto;
}

/* 封面查看 */
.cover-view-container {
  text-align: center;
}

.full-cover {
  max-width: 100%;
  max-height: 400px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  margin-bottom: 15px;
}

.cover-info {
  text-align: left;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 6px;
}

.cover-info p {
  margin: 8px 0;
  color: #606266;
}

.cover-info strong {
  color: #303133;
  margin-right: 8px;
}

/* 对话框样式 */
.dialog-footer {
  text-align: right;
}

/* 表格样式优化 */
::v-deep .el-table {
  border-radius: 8px;
  overflow: hidden;
}

::v-deep .el-table th {
  background-color: #f8f9fa !important;
  color: #606266;
  font-weight: 600;
  border-bottom: 1px solid #ebeef5;
}

::v-deep .el-table td {
  border-bottom: 1px solid #f0f0f0;
}

::v-deep .el-table--striped .el-table__body tr.el-table__row--striped td {
  background: #fafafa;
}

::v-deep .el-table .cell {
  padding: 12px 10px;
  line-height: 1.4;
}

::v-deep .el-table--border {
  border: 1px solid #ebeef5;
}

::v-deep .el-table--border::after,
::v-deep .el-table--group::after,
::v-deep .el-table::before {
  background-color: #ebeef5;
}

::v-deep .el-button--mini {
  padding: 5px 10px;
  font-size: 12px;
}

::v-deep .el-tag {
  font-size: 12px;
  height: 24px;
  line-height: 22px;
}

::v-deep .el-dialog {
  border-radius: 8px;
}

::v-deep .el-dialog__header {
  padding: 20px 20px 10px;
  border-bottom: 1px solid #ebeef5;
}

::v-deep .el-dialog__body {
  padding: 20px;
}

::v-deep .el-textarea__inner {
  font-family: inherit;
  resize: vertical;
}

/* 滚动条样式 */
::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 3px;
}

::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 3px;
}

::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

/* 响应式调整 */
@media (max-width: 992px) {
  .action-buttons-container {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .review-actions,
  .reviewed-actions {
    width: 100%;
    justify-content: flex-start;
  }
}

@media (max-width: 768px) {
  .detail-container ::v-deep .el-descriptions {
    overflow-x: auto;
  }
  
  .detail-container ::v-deep .el-descriptions-item {
    min-width: 120px;
  }
}
</style>