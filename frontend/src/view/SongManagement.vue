<template>
  <div class="song-management">
    <div class="page-header">
      <h2>歌曲管理</h2>
      <p class="page-subtitle">管理已审核通过的音乐作品</p>
    </div>

    <!-- 搜索和筛选 -->
    <div class="filter-section">
      <div class="filter-row">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索歌曲名称、歌手、专辑"
          prefix-icon="el-icon-search"
          clearable
          style="width: 300px"
          @keyup.enter="handleSearch"
        ></el-input>

        <el-select
          v-model="statusFilter"
          placeholder="状态"
          clearable
          style="width: 120px; margin-left: 10px"
        >
          <el-option label="全部" :value="null"></el-option>
          <el-option label="上架" :value="true"></el-option>
          <el-option label="下架" :value="false"></el-option>
        </el-select>

        <el-button type="primary" @click="handleSearch" style="margin-left: 10px">
          搜索
        </el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>
    </div>

    <!-- 歌曲列表 -->
    <el-card shadow="hover" class="content-card">
      <el-table
        :data="songs"
        style="width: 100%"
        border
        stripe
        :loading="loading"
      >
        <el-table-column prop="id" label="ID" width="80" align="center"></el-table-column>

        <el-table-column label="歌曲信息" min-width="300">
          <template slot-scope="scope">
            <div class="song-info">
              <div class="song-cover">
                <img :src="scope.row.coverUrl" alt="封面" @error="handleImageError(scope.$index)">
              </div>
              <div class="song-details">
                <div class="song-title">{{ scope.row.songName }}</div>
                <div class="song-artist">{{ scope.row.artist }}</div>
                <div class="song-time">
                  <i class="el-icon-time"></i>
                  {{ formatDuration(scope.row.duration) }}
                </div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="album" label="专辑" width="150" align="center"></el-table-column>

        <el-table-column label="状态" width="100" align="center">
          <template slot-scope="scope">
            <el-tag :type="scope.row.isActive ? 'success' : 'danger'">
              {{ scope.row.isActive ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="创建时间" width="180" align="center">
          <template slot-scope="scope">
            {{ formatTime(scope.row.createdAt) }}
          </template>
        </el-table-column>

        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template slot-scope="scope">
            <el-button
              size="mini"
              :type="scope.row.isActive ? 'info' : 'success'"
              @click="toggleStatus(scope.row)"
            >
              {{ scope.row.isActive ? '下架' : '上架' }}
            </el-button>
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
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'SongManagement',
  data() {
    return {
      // 搜索筛选
      searchKeyword: '',
      statusFilter: null,   // null:全部, true:上架, false:下架

      // 分页
      currentPage: 1,
      pageSize: 10,
      total: 0,

      // 加载状态
      loading: false,

      // 歌曲数据
      songs: [],

      // 图片错误处理
      imageErrorIndexes: new Set()
    };
  },
  methods: {
    // 格式化时长（秒 -> mm:ss）
    formatDuration(seconds) {
      if (!seconds) return '-';
      const minutes = Math.floor(seconds / 60);
      const secs = seconds % 60;
      return `${minutes}:${secs.toString().padStart(2, '0')}`;
    },

    // 格式化时间
    formatTime(time) {
      if (!time) return '-';
      const date = new Date(time);
      return date.toLocaleString('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
      });
    },

    // 图片加载错误处理
    handleImageError(index) {
      this.imageErrorIndexes.add(index);
    },

    // 搜索
    handleSearch() {
      this.currentPage = 1;
      this.loadData();
    },

    // 重置筛选条件
    resetFilters() {
      this.searchKeyword = '';
      this.statusFilter = null;
      this.currentPage = 1;
      this.loadData();
    },

    // 每页条数变化
    handleSizeChange(size) {
      this.pageSize = size;
      this.loadData();
    },

    // 页码变化
    handleCurrentChange(current) {
      this.currentPage = current;
      this.loadData();
    },

    // 加载数据（调用后端管理接口）
    async loadData() {
      this.loading = true;
      try {
        const response = await axios.get('/api/music/admin/songs', {
          params: {
            keyword: this.searchKeyword || undefined,
            isActive: this.statusFilter !== null ? this.statusFilter : undefined,
            page: this.currentPage - 1,   // 后端从0开始
            size: this.pageSize
          }
        });
        if (response.data.success) {
          this.songs = response.data.data;
          this.total = response.data.total;
        } else {
          this.$message.error(response.data.message || '加载失败');
        }
      } catch (error) {
        this.$message.error('请求失败：' + (error.message || '未知错误'));
      } finally {
        this.loading = false;
      }
    },

    // 切换上架/下架状态
    async toggleStatus(row) {
      const newStatus = !row.isActive;
      const action = newStatus ? '上架' : '下架';
      try {
        const response = await axios.put(`/api/music/admin/songs/${row.id}/status`, null, {
          params: { isActive: newStatus }
        });
        if (response.data.success) {
          this.$message.success(`${action}成功`);
          // 刷新当前页数据
          this.loadData();
        } else {
          this.$message.error(response.data.message || `${action}失败`);
        }
      } catch (error) {
        this.$message.error(`${action}失败：` + (error.message || '未知错误'));
      }
    }
  },
  mounted() {
    this.loadData();
  }
};
</script>

<style scoped>
.song-management {
  padding: 16px;
  background: #f5f7fa;
  min-height: calc(100vh - 60px);
}

.page-header {
  margin-bottom: 16px;
  padding: 12px 16px;
  background: white;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}

.page-header h2 {
  margin: 0 0 6px 0;
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}

.page-subtitle {
  color: #909399;
  font-size: 13px;
  margin: 0;
}

/* 搜索筛选区域 */
.filter-section {
  background: white;
  padding: 16px;
  border-radius: 6px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
  margin-bottom: 16px;
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 内容卡片 */
.content-card {
  border-radius: 6px;
  overflow: hidden;
}

/* 歌曲信息 */
.song-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.song-cover {
  width: 40px;
  height: 40px;
  border-radius: 4px;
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
  font-size: 13px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 3px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.song-artist {
  font-size: 12px;
  color: #606266;
  margin-bottom: 4px;
}

.song-time {
  font-size: 11px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 3px;
}

/* 分页 */
.pagination-container {
  margin-top: 16px;
  text-align: center;
  padding: 12px 0;
}

/* 响应式 */
@media (max-width: 768px) {
  .filter-row {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }

  .filter-row .el-input,
  .filter-row .el-select {
    width: 100% !important;
    margin-left: 0 !important;
  }

  .filter-row .el-button {
    margin-left: 0 !important;
  }
}
</style>