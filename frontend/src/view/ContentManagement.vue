<template>
  <div class="content-management">
    <div class="page-header">
      <h2>社交内容管理</h2>
    </div>

    <!-- 筛选部分 -->
    <div class="filter-section">
      <div class="filter-row">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索内容、用户或话题"
          style="width: 300px;"
          prefix-icon="el-icon-search"
          clearable
          @keyup.enter="handleSearch"
        ></el-input>

        <el-select v-model="typeFilter" placeholder="内容类型" style="width: 150px; margin-left: 10px;">
          <el-option label="全部" value=""></el-option>
          <el-option label="文本帖子" value="text"></el-option>
          <el-option label="图片帖子" value="image"></el-option>
          <el-option label="音乐帖子" value="music"></el-option>
        </el-select>

        <div class="filter-actions">
          <el-button type="primary" @click="handleSearch" :loading="loading">
            搜索
          </el-button>
          <el-button @click="resetFilter" :disabled="loading">
            重置
          </el-button>
        </div>
      </div>
    </div>

    <!-- 批量操作提示 -->
    <div v-if="selectedIds.length > 0" class="batch-selection">
      <div class="batch-info">
        已选择 <span class="selected-count">{{ selectedIds.length }}</span> 项内容
      </div>
      <div class="batch-actions">
        <el-button size="small" type="success" @click="batchRecommend(true)">
          批量推荐
        </el-button>
        <el-button size="small" type="warning" @click="batchRecommend(false)">
          批量取消推荐
        </el-button>
        <el-button size="small" type="danger" @click="batchDelete">
          批量删除
        </el-button>
        <el-button size="small" type="text" @click="clearSelection">
          清空选择
        </el-button>
      </div>
    </div>

    <!-- 内容表格 -->
    <el-table 
      :data="contentList" 
      style="width: 100%" 
      border 
      v-loading="loading" 
      height="600"
      max-height="600"
      @selection-change="handleSelectionChange"
      ref="table"
    >
      <el-table-column type="selection" width="55" align="center"></el-table-column>
      <el-table-column type="index" label="序号" width="60" align="center"></el-table-column>
      <el-table-column label="内容类型" width="100" align="center">
        <template slot-scope="scope">
          <el-tag 
            :type="getContentTypeTag(scope.row)" 
            effect="plain"
          >
            {{ getContentTypeName(scope.row) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="推荐状态" width="100" align="center">
        <template slot-scope="scope">
          <el-tag 
            v-if="scope.row.isRecommended" 
            type="success" 
            effect="dark"
            size="small"
          >
            已推荐
          </el-tag>
          <el-tag v-else type="info" size="small">未推荐</el-tag>
        </template>
      </el-table-column>

      <el-table-column label="内容" min-width="300">
        <template slot-scope="scope">
          <div class="content-preview">
            <div class="content-text" @click="handleView(scope.row)" style="cursor: pointer;">
              {{ scope.row.content }}
            </div>
            <div v-if="scope.row.topics && scope.row.topics.length > 0" class="content-topics">
              <el-tag 
                v-for="(topic, index) in scope.row.topics.slice(0, 2)" 
                :key="index" 
                size="mini" 
                type="info"
                style="margin-right: 5px; margin-top: 5px;"
              >
                #{{ topic }}
              </el-tag>
              <span v-if="scope.row.topics.length > 2" class="more-topics">
                +{{ scope.row.topics.length - 2 }}
              </span>
            </div>
            <div v-if="scope.row.images && scope.row.images.length > 0" class="content-images">
              <img 
                v-for="(img, index) in scope.row.images.slice(0, 3)" 
                :key="index" 
                :src="img" 
                alt="图片"
                class="content-image"
                @click="previewImage(scope.row.images, index)"
              >
              <span v-if="scope.row.images.length > 3" class="image-count">
                +{{ scope.row.images.length - 3 }}
              </span>
            </div>
            
            <!-- 歌曲内容 -->
            <div v-if="scope.row.songId || scope.row.audio || scope.row.sharedMusic" class="content-song">
              <div class="song-preview">
                <img :src="scope.row.songCover || scope.row.sharedMusic?.cover || 'https://picsum.photos/60/60'" class="song-cover">
                <div class="song-info">
                  <div class="song-name">{{ scope.row.songName || scope.row.audioTitle || scope.row.sharedMusic?.title || '音频内容' }}</div>
                  <div class="song-artist">{{ scope.row.songArtist || scope.row.sharedMusic?.artist || '' }}</div>
                </div>
              </div>
            </div>
            
            <!-- 商品内容 -->
            <div v-if="scope.row.sharedProductId" class="content-product">
              <div class="product-preview">
                <img :src="scope.row.sharedProductCover || 'https://picsum.photos/60/60'" class="product-cover">
                <div class="product-info">
                  <div class="product-name">{{ scope.row.sharedProductName }}</div>
                  <div class="product-price">¥{{ scope.row.sharedProductPrice }}</div>
                </div>
              </div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="userName" label="发布用户" width="120">
        <template slot-scope="scope">
          <div class="user-cell">
            <img :src="scope.row.userAvatar" alt="头像" class="user-avatar-small">
            <span>{{ scope.row.userName }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="发布时间" width="180" align="center" sortable>
        <template slot-scope="scope">
          {{ formatDate(scope.row.createdAt) }}
        </template>
      </el-table-column>

      <el-table-column label="操作" width="160" align="center" fixed="right">
        <template slot-scope="scope">
          <el-button 
            size="mini" 
            type="primary"
            @click="handleView(scope.row)"
          >
            查看
          </el-button>
          
          <el-dropdown trigger="click">
            <el-button size="mini">
              更多操作 <i class="el-icon-arrow-down el-icon--right"></i>
            </el-button>
            <el-dropdown-menu slot="dropdown">
              <el-dropdown-item 
                @click="toggleRecommend(scope.row, !scope.row.isRecommended)"
                :disabled="scope.row.recommendLoading"
              >
                {{ scope.row.isRecommended ? '取消推荐' : '推荐' }}
              </el-dropdown-item>

              <el-dropdown-item 
                divided
                @click="handleDelete(scope.row)"
                :disabled="scope.row.deleteLoading"
              >
                <span style="color: #f56c6c;">删除</span>
              </el-dropdown-item>
            </el-dropdown-menu>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-container">
      <el-pagination
        :current-page="currentPage"
        :page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        :disabled="loading"
      ></el-pagination>
    </div>

    <!-- 内容详情对话框 -->
    <el-dialog
      title="内容详情"
      :visible.sync="detailDialogVisible"
      width="800px"
      @close="currentContent = null"
    >
      <div v-if="currentContent" class="content-detail">
        <div class="user-info">
          <img :src="currentContent.userAvatar" alt="头像" class="user-avatar">
          <div class="user-detail">
            <div class="user-name">{{ currentContent.userName }}
              <el-tag v-if="currentContent.userType === 'admin'" size="mini" type="danger">管理员</el-tag>
            </div>
            <div class="post-info">
              <span class="post-time">{{ formatDate(currentContent.createdAt) }}</span>
              <span v-if="currentContent.location" class="post-location">
                <i class="el-icon-location"></i>{{ currentContent.location }}
              </span>
            </div>
          </div>
          <div class="user-actions">
              <el-tag v-if="currentContent.isRecommended" type="success" effect="dark">已推荐</el-tag>
            </div>
        </div>
        
        <div class="content-body">
          <p class="content-text">{{ currentContent.content }}</p>
          
          <div v-if="currentContent.topics && currentContent.topics.length > 0" class="content-topics-detail">
            <span class="topic-label">话题：</span>
            <el-tag 
              v-for="(topic, index) in currentContent.topics" 
              :key="index" 
              size="small" 
              type="info"
              style="margin-right: 5px;"
            >
              #{{ topic }}
            </el-tag>
          </div>
          
          <div v-if="currentContent.images && currentContent.images.length > 0" class="detail-images">
            <el-row :gutter="10">
              <el-col 
                v-for="(img, index) in currentContent.images" 
                :key="index" 
                :span="8"
                style="margin-bottom: 10px;"
              >
                <img 
                  :src="img" 
                  alt="图片" 
                  class="detail-image"
                  @click="previewImage(currentContent.images, index)"
                >
              </el-col>
            </el-row>
          </div>
          
          <!-- 歌曲内容 -->
          <div v-if="currentContent.songId || currentContent.audio || currentContent.sharedMusic" class="detail-song">
            <div class="song-preview-card">
              <img :src="currentContent.songCover || currentContent.sharedMusic?.cover || 'https://picsum.photos/100/100'" class="song-cover-large">
              <div class="song-info-detail">
                <div class="song-name-large">{{ currentContent.songName || currentContent.audioTitle || currentContent.sharedMusic?.title || '音频内容' }}</div>
                <div class="song-artist-large">{{ currentContent.songArtist || currentContent.sharedMusic?.artist || '' }}</div>
              </div>
            </div>
          </div>
        </div>
        

        
        <div v-if="currentContent.recommendReason" class="recommend-section">
          <h4><i class="el-icon-star-on"></i> 推荐理由</h4>
          <div class="recommend-reason">{{ currentContent.recommendReason }}</div>
        </div>
      </div>
      
      <span slot="footer" class="dialog-footer">
        <el-button @click="detailDialogVisible = false">关闭</el-button>
        <el-button 
          v-if="currentContent && !currentContent.isRecommended"
          type="success" 
          @click="toggleRecommend(currentContent, true)"
        >
          推荐
        </el-button>
        <el-button 
          v-if="currentContent && currentContent.isRecommended"
          type="warning" 
          @click="toggleRecommend(currentContent, false)"
        >
          取消推荐
        </el-button>

      </span>
    </el-dialog>



    <!-- 批量操作确认对话框 -->
    <el-dialog
      title="批量操作确认"
      :visible.sync="batchDialogVisible"
      width="400px"
    >
      <div class="batch-dialog-content">
        <el-alert
          :title="batchTitle"
          :type="batchType"
          :description="batchDescription"
          show-icon
          :closable="false"
        ></el-alert>
        <div class="selected-count-info">
          共选择 {{ selectedIds.length }} 个内容
        </div>
      </div>
      
      <span slot="footer" class="dialog-footer">
        <el-button @click="batchDialogVisible = false">取消</el-button>
        <el-button :type="batchConfirmType" @click="confirmBatchAction" :loading="batchLoading">
          {{ batchConfirmText }}
        </el-button>
      </span>
    </el-dialog>

    <!-- 图片预览对话框 -->
    <el-dialog
      :visible.sync="imagePreviewVisible"
      width="80%"
      top="5vh"
      @close="previewImageUrl = ''"
    >
      <img :src="previewImageUrl" alt="预览" style="width: 100%; max-height: 70vh; object-fit: contain;">
    </el-dialog>
  </div>
</template>

<script>
import { format } from 'date-fns'

export default {
  name: 'ContentManagement',
  data() {
    return {
      // 内容管理相关数据
      searchKeyword: '',
      typeFilter: '',

      timeRange: '',
      sortBy: 'createdAt',
      sortOrder: 'desc',
      currentPage: 1,
      pageSize: 20,
      total: 0,
      loading: false,
      detailDialogVisible: false,

      batchDialogVisible: false,
      imagePreviewVisible: false,
      currentContent: null,
      previewImageUrl: '',
      contentList: [],
      selectedIds: [],

      batchAction: '',
      batchTitle: '',
      batchDescription: '',
      batchType: 'info',
      batchConfirmType: 'primary',
      batchConfirmText: '确定',
      batchLoading: false,
      hasPermission: true
    };
  },
  computed: {
    userId() {
      const userId = localStorage.getItem('userId');
      return userId || '1';
    }
  },
  mounted() {
    this.loadContents();

  },
  methods: {
    // ================ 内容管理相关方法 ================
    async loadContents() {
      this.loading = true;
      try {
        const params = {
          page: this.currentPage - 1,
          size: this.pageSize,
          keyword: this.searchKeyword || undefined,
          type: this.typeFilter || undefined,

          timeRange: this.timeRange || undefined,
          sortBy: this.sortBy,
          sortOrder: this.sortOrder
        };
        
        const response = await this.$axios.get('/api/admin/posts/all', {
          params,
          headers: {
            userid: this.userId
          }
        });
        
        if (response.data.success) {
          const pageData = response.data.data;
          this.contentList = pageData.content.map(post => ({
            ...post,
            recommendLoading: false,
            deleteLoading: false,
            topics: post.topics || [],
            images: post.images || [],
            // 支持 song 相关字段
            songId: post.songId || post.song_id || null,
            songName: post.songName || post.song_name || '',
            songArtist: post.songArtist || post.song_artist || '',
            songCover: post.songCover || post.song_cover || '',
            songAudioUrl: post.songAudioUrl || post.song_audio_url || null,
            // 支持 audio 相关字段
            audio: post.audio || post.audio_url || null,
            audioTitle: post.audioTitle || post.audio_title || '',
            audioDuration: post.audioDuration || post.audio_duration || '',
            sharedMusic: post.sharedMusic || post.shared_music || null
          }));
          this.total = pageData.totalElements;
          this.hasPermission = true;
        } else {
          this.$message.error(response.data.message || '获取数据失败');
        }
      } catch (error) {
        console.error('获取帖子列表失败:', error);
        
        if (error.response?.status === 403) {
          this.hasPermission = false;
          this.$message.error('您没有权限访问此页面');
          setTimeout(() => {
            if (this.$route.path !== '/403') {
              this.$router.push('/403');
            }
          }, 1500);
        } else {
          this.$message.error('获取数据失败，请检查网络连接');
        }
      } finally {
        this.loading = false;
      }
    },
    
    // 获取内容类型标签
    getContentTypeTag(row) {
      if (row.songId || row.audio || row.sharedMusic) return 'success';
      if (row.sharedProductId) return 'danger';
      if (row.images && row.images.length > 0) return 'warning';
      return 'primary';
    },
    
    // 获取内容类型名称
    getContentTypeName(row) {
      if (row.songId || row.audio || row.sharedMusic) return '音乐帖子';
      if (row.sharedProductId) return '商品帖子';
      if (row.images && row.images.length > 0) return '图片帖子';
      return '文本帖子';
    },
    

    
    async toggleRecommend(post, recommend) {
      this.$set(post, 'recommendLoading', true);
      try {
        const response = await this.$axios.post(
          `/api/admin/posts/${post.id}/recommend`,
          {
            recommended: recommend,
            reason: '管理员操作'
          },
          {
            headers: {
              userid: this.userId
            }
          }
        );
        
        if (response.data.success) {
          this.$message.success(recommend ? '推荐成功' : '取消推荐成功');
          post.isRecommended = recommend;
          
          if (this.currentContent && this.currentContent.id === post.id) {
            this.currentContent.isRecommended = recommend;
          }
        } else {
          this.$message.error(response.data.message || '操作失败');
        }
      } catch (error) {
        console.error('推荐操作失败:', error);
        
        if (error.response?.status === 403) {
          this.$message.error('权限不足，无法进行推荐操作');
        } else {
          this.$message.error('操作失败，请检查网络连接');
        }
      } finally {
        this.$set(post, 'recommendLoading', false);
      }
    },
    
    async deletePost(post) {
      this.$set(post, 'deleteLoading', true);
      try {
        const response = await this.$axios.delete(`/api/posts/${post.id}`, {
          headers: {
            userid: this.userId
          }
        });
        
        if (response.data.success) {
          this.$message.success('删除成功');
          const index = this.contentList.findIndex(item => item.id === post.id);
          if (index !== -1) {
            this.contentList.splice(index, 1);
          }
          this.total--;

        } else {
          this.$message.error(response.data.message || '删除失败');
        }
      } catch (error) {
        console.error('删除帖子失败:', error);
        
        if (error.response?.status === 403) {
          this.$message.error('权限不足，无法删除帖子');
        } else {
          this.$message.error('删除失败，请检查网络连接');
        }
      } finally {
        this.$set(post, 'deleteLoading', false);
      }
    },
    
    batchRecommend(recommend) {
      this.batchAction = recommend ? 'recommend' : 'unrecommend';
      this.batchTitle = recommend ? '批量推荐' : '批量取消推荐';
      this.batchDescription = recommend 
        ? '确认要将选中的帖子设置为推荐状态吗？推荐后帖子将获得额外热度加成。'
        : '确认要取消选中帖子的推荐状态吗？';
      this.batchType = recommend ? 'success' : 'warning';
      this.batchConfirmType = recommend ? 'success' : 'warning';
      this.batchConfirmText = recommend ? '确认推荐' : '确认取消';
      this.batchDialogVisible = true;
    },
    
    batchDelete() {
      this.batchAction = 'delete';
      this.batchTitle = '批量删除';
      this.batchDescription = '确认要删除选中的帖子吗？此操作不可恢复，请谨慎操作。';
      this.batchType = 'error';
      this.batchConfirmType = 'error';
      this.batchConfirmText = '确认删除';
      this.batchDialogVisible = true;
    },
    
    async confirmBatchAction() {
      this.batchLoading = true;
      try {
        if (this.batchAction === 'delete') {
          for (const postId of this.selectedIds) {
            const post = this.contentList.find(item => item.id === postId);
            if (post) {
              await this.deletePost(post);
            }
          }
        } else if (this.batchAction === 'recommend' || this.batchAction === 'unrecommend') {
          const recommend = this.batchAction === 'recommend';
          for (const postId of this.selectedIds) {
            const post = this.contentList.find(item => item.id === postId);
            if (post && post.isRecommended !== recommend) {
              await this.toggleRecommend(post, recommend);
            }
          }
        }
        
        this.$message.success('批量操作完成');
        this.clearSelection();
      } catch (error) {
        console.error('批量操作失败:', error);
        this.$message.error('批量操作失败');
      } finally {
        this.batchLoading = false;
        this.batchDialogVisible = false;
      }
    },
    
    handleSelectionChange(selection) {
      this.selectedIds = selection.map(item => item.id);
    },
    
    clearSelection() {
      this.selectedIds = [];
      this.$refs.table?.clearSelection();
    },
    
    formatDate(date) {
      if (!date) return '';
      try {
        return format(new Date(date), 'yyyy-MM-dd HH:mm:ss');
      } catch (error) {
        return date;
      }
    },
    

    
    handleSearch() {
      this.currentPage = 1;
      this.loadContents();
    },
    
    resetFilter() {
      this.searchKeyword = '';
      this.typeFilter = '';

      this.timeRange = '';
      this.sortBy = 'createdAt';
      this.sortOrder = 'desc';
      this.currentPage = 1;
      this.loadContents();
    },
    
    handleView(content) {
      this.currentContent = content;
      this.detailDialogVisible = true;
    },
    

    
    handleDelete(post) {
      this.$confirm(`确定删除这条内容吗？`, '删除确认', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'error'
      }).then(() => {
        this.deletePost(post);
      }).catch(() => {});
    },
    
    previewImage(images, index) {
      this.previewImageUrl = images[index];
      this.imagePreviewVisible = true;
    },
    
    handleSizeChange(newSize) {
      this.pageSize = newSize;
      this.currentPage = 1;
      this.loadContents();
    },
    
    handleCurrentChange(newPage) {
      this.currentPage = newPage;
      this.loadContents();
    }
  }
};
</script>

<style scoped>
.content-management {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 64px);
}

.page-header {
  margin-bottom: 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}

.page-header h2 {
  margin: 0;
  color: #303133;
  font-size: 24px;
  font-weight: 600;
}

.filter-section {
  margin-bottom: 20px;
  padding: 15px;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.filter-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.filter-actions {
  display: flex;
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

.content-preview {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.content-text {
  font-size: 14px;
  line-height: 1.5;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  line-clamp: 3;
  -webkit-box-orient: vertical;
}

.content-topics {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.content-images {
  display: flex;
  gap: 5px;
  position: relative;
}

.content-image {
  width: 60px;
  height: 60px;
  object-fit: cover;
  border-radius: 4px;
  cursor: pointer;
}

.image-count {
  position: absolute;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.6);
  color: white;
  font-size: 12px;
  padding: 2px 6px;
  border-radius: 0 0 4px 0;
}

.song-preview {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}

.song-cover {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  object-fit: cover;
}

.song-info {
  flex: 1;
  min-width: 0;
}

.song-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.song-artist {
  font-size: 12px;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-preview {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}

.product-cover {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  object-fit: cover;
}

.product-info {
  flex: 1;
  min-width: 0;
}

.product-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-price {
  font-size: 12px;
  color: #e6a23c;
  font-weight: 500;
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

.interaction-stats {
  display: flex;
  gap: 20px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 14px;
  color: #606266;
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

/* 详情对话框样式 */
.content-detail {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 15px;
  padding-bottom: 20px;
  border-bottom: 1px solid #ebeef5;
}

.user-avatar {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  object-fit: cover;
}

.user-detail {
  flex: 1;
}

.user-name {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}

.post-info {
  display: flex;
  gap: 15px;
  font-size: 14px;
  color: #909399;
}

.user-actions {
  display: flex;
  gap: 10px;
}

.content-body {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.content-text {
  font-size: 16px;
  line-height: 1.6;
  color: #303133;
}

.content-topics-detail {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.topic-label {
  font-size: 14px;
  color: #606266;
  font-weight: 500;
}

.detail-images {
  margin-top: 10px;
}

.detail-image {
  width: 100%;
  height: 200px;
  object-fit: cover;
  border-radius: 4px;
  cursor: pointer;
}

.detail-song {
  margin-top: 15px;
}

.song-preview-card {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 8px;
}

.song-cover-large {
  width: 80px;
  height: 80px;
  border-radius: 4px;
  object-fit: cover;
}

.song-info-detail {
  flex: 1;
}

.song-name-large {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}

.song-artist-large {
  font-size: 14px;
  color: #606266;
}

.content-stats {
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;
  margin-top: 15px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.stat-card {
  text-align: center;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 5px;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.recommend-section {
  margin-top: 15px;
  padding: 15px;
  background: #f0f9eb;
  border: 1px solid #e1f3d8;
  border-radius: 8px;
}

.recommend-section h4 {
  margin: 0 0 10px 0;
  font-size: 16px;
  font-weight: 600;
  color: #67c23a;
}

.recommend-reason {
  font-size: 14px;
  line-height: 1.5;
  color: #606266;
}

.hot-score-tips {
  margin-top: 10px;
  font-size: 12px;
}

.tip-high {
  color: #f56c6c;
  margin-bottom: 5px;
}

.tip-levels {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.tip-levels span {
  padding: 2px 8px;
  border-radius: 10px;
  background: #f5f7fa;
  color: #909399;
}

.tip-levels span.active {
  background: #ecf5ff;
  color: #409eff;
}

.batch-dialog-content {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.selected-count-info {
  text-align: center;
  font-size: 14px;
  color: #606266;
  margin-top: 10px;
}
</style>