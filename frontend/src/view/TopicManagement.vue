<template>
  <div class="topic-management">
    <div class="page-header">
      <h2>话题管理</h2>
      <el-button 
        type="success" 
        icon="el-icon-plus" 
        @click="showCreateTopicDialog = true"
      >
        创建新话题
      </el-button>
    </div>

    <div class="topic-header">
      <div class="topic-filters">
        <el-input
          v-model="topicKeyword"
          placeholder="搜索话题标题"
          style="width: 300px; margin-right: 10px;"
          prefix-icon="el-icon-search"
          clearable
          @keyup.enter="loadTopics"
        ></el-input>
        
        <el-select 
          v-model="topicStatusFilter" 
          placeholder="话题状态"
          style="width: 150px; margin-right: 10px;"
          @change="loadTopics"
        >
          <el-option label="全部" value="all"></el-option>
          <el-option label="正常" value="1"></el-option>
          <el-option label="禁用" value="0"></el-option>
          <el-option label="热门" value="hot"></el-option>
          <el-option label="新话题" value="new"></el-option>
        </el-select>
        
        <el-button type="primary" @click="loadTopics">搜索</el-button>
        <el-button @click="resetTopicFilters">重置</el-button>
      </div>
    </div>

    <el-table 
      :data="topicList" 
      style="width: 100%" 
      border 
      v-loading="topicLoading"
      class="topic-table"
    >
      <el-table-column label="封面" width="100" align="center">
        <template slot-scope="scope">
          <div class="cover-img">
            <img 
              v-if="scope.row.coverImage" 
              :src="scope.row.coverImage" 
              alt="封面"
              @click="handleViewTopic(scope.row)"
            >
            <div v-else class="no-cover">无封面</div>
          </div>
        </template>
      </el-table-column>
      
      <el-table-column prop="title" label="话题标题" width="200">
        <template slot-scope="scope">
          <strong>#{{ scope.row.title }}</strong>
        </template>
      </el-table-column>
      
      <el-table-column label="话题描述" min-width="250">
        <template slot-scope="scope">
          <div class="topic-desc">{{ scope.row.description }}</div>
        </template>
      </el-table-column>
      
      <el-table-column label="标签" width="200">
        <template slot-scope="scope">
          <div class="topic-tags" v-if="scope.row.tags">
            <el-tag
              v-for="tag in scope.row.tags.split(',')"
              :key="tag"
              size="mini"
              type="info"
            >
              {{ tag }}
            </el-tag>
          </div>
        </template>
      </el-table-column>
      
      <el-table-column label="统计数据" width="180">
        <template slot-scope="scope">
          <div class="topic-stats">
            <el-tooltip content="浏览量" placement="top">
              <span class="stat-item"><i class="el-icon-view"></i> {{ scope.row.viewCount || 0 }}</span>
            </el-tooltip>
            <el-tooltip content="讨论数" placement="top">
              <span class="stat-item"><i class="el-icon-chat-dot-square"></i> {{ scope.row.discussionCount || 0 }}</span>
            </el-tooltip>
            <el-tooltip content="参与人数" placement="top">
              <span class="stat-item"><i class="el-icon-user"></i> {{ scope.row.participantCount || 0 }}</span>
            </el-tooltip>
          </div>
        </template>
      </el-table-column>
      
      <el-table-column label="状态" width="120" align="center">
        <template slot-scope="scope">
          <el-tag
            v-if="scope.row.status === 1"
            :type="scope.row.isHot ? 'danger' : 'success'"
            size="small"
          >
            {{ scope.row.isHot ? '热门' : '正常' }}
            <span v-if="scope.row.isNew" style="margin-left: 5px;">🔥</span>
          </el-tag>
          <el-tag v-else type="info" size="small">已禁用</el-tag>
        </template>
      </el-table-column>
      
      <el-table-column label="创建时间" width="180">
        <template slot-scope="scope">
          {{ formatDate(scope.row.createdTime) }}
        </template>
      </el-table-column>
      
      <el-table-column label="操作" width="240" align="center" fixed="right">
        <template slot-scope="scope">
          <div class="action-buttons">
            <el-button 
              size="mini" 
              type="primary"
              @click="handleViewTopic(scope.row)"
            >
              查看
            </el-button>
            <el-button 
              size="mini" 
              type="warning"
              @click="handleEditTopic(scope.row)"
            >
              编辑
            </el-button>
            <el-button 
              size="mini" 
              type="danger"
              @click="handleDeleteTopic(scope.row)"
            >
              删除
            </el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-if="topicTotal > 0"
        :current-page="topicPage"
        :page-size="topicPageSize"
        :total="topicTotal"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleTopicSizeChange"
        @current-change="handleTopicPageChange"
      ></el-pagination>
    </div>

    <!-- 创建/编辑话题对话框 -->
    <el-dialog
      :title="isEditTopic ? '编辑话题' : '创建话题'"
      :visible.sync="showCreateTopicDialog"
      width="600px"
      @closed="resetTopicForm"
    >
      <el-form 
        :model="newTopic" 
        :rules="topicRules" 
        ref="topicForm" 
        label-width="100px"
      >
        <el-form-item label="话题标题" prop="title">
          <el-input 
            v-model="newTopic.title" 
            placeholder="例如：#周杰伦音乐讨论"
            maxlength="50"
            show-word-limit
          ></el-input>
        </el-form-item>
        
        <el-form-item label="话题描述" prop="description">
          <el-input 
            v-model="newTopic.description" 
            type="textarea" 
            :rows="4"
            placeholder="请描述这个话题的主要内容，吸引用户参与讨论"
            maxlength="500"
            show-word-limit
          ></el-input>
        </el-form-item>
        
        <el-form-item label="话题标签">
          <el-tag
            v-for="(tag, index) in newTopic.tags"
            :key="index"
            closable
            @close="removeTopicTag(index)"
          >
            {{ tag }}
          </el-tag>
          <el-input
            v-if="tagInputVisible"
            ref="saveTagInput"
            v-model="tagInputValue"
            class="input-new-tag"
            size="small"
            @keyup.enter.native="addTopicTag"
            @blur="addTopicTag"
          ></el-input>
          <el-button 
            v-else 
            class="button-new-tag" 
            size="small" 
            @click="showTagInput"
          >
            + 添加标签
          </el-button>
        </el-form-item>
        
        <el-form-item label="封面图片">
          <div class="upload-area">
            <el-upload
              class="avatar-uploader"
              action="/api/upload/image"
              :show-file-list="false"
              :on-success="handleTopicCoverSuccess"
              :before-upload="beforeAvatarUpload"
            >
              <img v-if="newTopic.coverImage" :src="newTopic.coverImage" class="avatar">
              <i v-else class="el-icon-plus avatar-uploader-icon"></i>
            </el-upload>
            <div class="upload-tips">
              建议尺寸：800×400px，支持 JPG、PNG 格式
            </div>
            <el-input 
              v-model="newTopic.coverImage" 
              placeholder="或直接输入图片URL"
              style="margin-top: 10px;"
            ></el-input>
          </div>
        </el-form-item>
        
        <el-form-item label="话题状态">
          <el-switch
            v-model="newTopic.status"
            :active-value="1"
            :inactive-value="0"
            active-text="启用"
            inactive-text="禁用"
          ></el-switch>
          
          <el-switch
            v-model="newTopic.isHot"
            active-text="设为热门"
            style="margin-left: 20px;"
          ></el-switch>
          
          <el-switch
            v-model="newTopic.isNew"
            active-text="设为新话题"
            style="margin-left: 20px;"
          ></el-switch>
        </el-form-item>
      </el-form>
      
      <span slot="footer" class="dialog-footer">
        <el-button @click="showCreateTopicDialog = false">取消</el-button>
        <el-button 
          type="primary" 
          @click="submitTopic" 
          :loading="topicSubmitting"
        >
          {{ isEditTopic ? '保存修改' : '创建话题' }}
        </el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'TopicManagement',
  data() {
    return {
      // 话题管理数据
      topicKeyword: '',
      topicStatusFilter: 'all',
      topicList: [],
      topicLoading: false,
      topicPage: 1,
      topicPageSize: 10,
      topicTotal: 0,
      
      showCreateTopicDialog: false,
      topicSubmitting: false,
      isEditTopic: false,
      currentTopicId: null,
      
      newTopic: {
        title: '',
        description: '',
        tags: [],
        coverImage: '',
        status: 1,
        isHot: false,
        isNew: true,
        createdBy: 1
      },
      
      tagInputVisible: false,
      tagInputValue: '',
      
      topicRules: {
        title: [{ required: true, message: '请输入话题标题', trigger: 'blur' }],
        description: [{ required: true, message: '请输入话题描述', trigger: 'blur' }]
      }
    };
  },
  created() {
    this.loadTopics();
  },
  methods: {
    // 加载话题列表
    loadTopics() {
      this.topicLoading = true;
      let url = '/api/topic/list';
      const params = {
        page: this.topicPage,
        pageSize: this.topicPageSize
      };
      
      // 根据筛选条件构建参数
      if (this.topicKeyword) {
        url = '/api/topic/search';
        params.keyword = this.topicKeyword;
      } else if (this.topicStatusFilter === '1' || this.topicStatusFilter === '0') {
        url = '/api/topic/by-status';
        params.status = this.topicStatusFilter;
      } else if (this.topicStatusFilter === 'hot') {
        url = '/api/topic/hot';
      }
      
      axios.get(url, { params })
        .then(response => {
          if (response.data.success) {
            this.topicList = response.data.topics || [];
            this.topicTotal = response.data.total || this.topicList.length;
          } else {
            this.$message.error(response.data.message || '加载话题失败');
            this.topicList = [];
            this.topicTotal = 0;
          }
        })
        .catch(error => {
          console.error('加载话题失败:', error);
          this.$message.error('加载话题失败');
          this.topicList = [];
          this.topicTotal = 0;
        })
        .finally(() => {
          this.topicLoading = false;
        });
    },
    
    resetTopicFilters() {
      this.topicKeyword = '';
      this.topicStatusFilter = 'all';
      this.topicPage = 1;
      this.loadTopics();
    },
    
    submitTopic() {
      this.$refs.topicForm.validate((valid) => {
        if (valid) {
          this.topicSubmitting = true;
          
          const topicData = {
            ...this.newTopic,
            tags: this.newTopic.tags.join(',')
          };
          
          let url = '/api/topic/create';
          let method = 'post';
          
          if (this.isEditTopic && this.currentTopicId) {
            url = '/api/topic/update';
            method = 'post';
            topicData.id = this.currentTopicId;
          }
          
          axios({
            method: method,
            url: url,
            data: topicData
          })
            .then(response => {
              if (response.data.success) {
                this.$message.success(this.isEditTopic ? '话题更新成功' : '话题创建成功');
                this.showCreateTopicDialog = false;
                this.loadTopics();
              } else {
                this.$message.error(response.data.message || (this.isEditTopic ? '更新话题失败' : '创建话题失败'));
              }
            })
            .catch(error => {
              console.error('操作失败:', error);
              this.$message.error(this.isEditTopic ? '更新话题失败' : '创建话题失败');
            })
            .finally(() => {
              this.topicSubmitting = false;
            });
        }
      });
    },
    
    handleEditTopic(topic) {
      this.isEditTopic = true;
      this.currentTopicId = topic.id;
      this.newTopic = {
        title: topic.title,
        description: topic.description,
        tags: topic.tags ? topic.tags.split(',') : [],
        coverImage: topic.coverImage || '',
        status: topic.status || 1,
        isHot: topic.isHot || false,
        isNew: topic.isNew || true,
        createdBy: topic.createdBy || 1
      };
      this.showCreateTopicDialog = true;
    },
    
    handleDeleteTopic(topic) {
      this.$confirm(`确定要删除话题 "${topic.title}" 吗？`, '提示', {
        type: 'warning'
      }).then(() => {
        axios.post('/api/topic/delete', null, {
          params: { topicId: topic.id }
        }).then(response => {
          if (response.data.success) {
            this.$message.success('话题删除成功');
            this.loadTopics();
          } else {
            this.$message.error(response.data.message || '删除话题失败');
          }
        }).catch(error => {
          console.error('删除话题失败:', error);
          this.$message.error('删除话题失败');
        });
      }).catch(() => {});
    },
    
    handleViewTopic(topic) {
      // 跳转到话题详情页
      this.$message.info(`查看话题: ${topic.title}`);
      // 这里可以根据实际路由配置进行跳转
      // 暂时使用新窗口打开的方式
      window.open(`/topic-detail?id=${topic.id}`, '_blank');
    },
    
    // 话题标签管理
    removeTopicTag(index) {
      this.newTopic.tags.splice(index, 1);
    },
    
    showTagInput() {
      this.tagInputVisible = true;
      this.$nextTick(() => {
        this.$refs.saveTagInput.$refs.input.focus();
      });
    },
    
    addTopicTag() {
      const tagInputValue = this.tagInputValue.trim();
      if (tagInputValue && !this.newTopic.tags.includes(tagInputValue)) {
        this.newTopic.tags.push(tagInputValue);
      }
      this.tagInputVisible = false;
      this.tagInputValue = '';
    },
    
    handleTopicCoverSuccess(response) {
      if (response.success) {
        this.newTopic.coverImage = response.url;
      }
    },
    
    resetTopicForm() {
      this.isEditTopic = false;
      this.currentTopicId = null;
      this.newTopic = {
        title: '',
        description: '',
        tags: [],
        coverImage: '',
        status: 1,
        isHot: false,
        isNew: true,
        createdBy: 1
      };
      this.tagInputValue = '';
      this.tagInputVisible = false;
      if (this.$refs.topicForm) {
        this.$refs.topicForm.resetFields();
      }
    },
    
    beforeAvatarUpload(file) {
      const isJPG = file.type === 'image/jpeg' || file.type === 'image/png';
      const isLt2M = file.size / 1024 / 1024 < 2;

      if (!isJPG) {
        this.$message.error('上传头像图片只能是 JPG/PNG 格式!');
      }
      if (!isLt2M) {
        this.$message.error('上传头像图片大小不能超过 2MB!');
      }
      return isJPG && isLt2M;
    },
    
    formatDate(dateStr) {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')}`;
    },
    
    // 分页方法
    handleTopicSizeChange(val) {
      this.topicPageSize = val;
      this.topicPage = 1;
      this.loadTopics();
    },
    
    handleTopicPageChange(val) {
      this.topicPage = val;
      this.loadTopics();
    }
  }
};
</script>

<style scoped>
.topic-management {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 64px);
}

.page-header {
  margin-bottom: 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.page-header h2 {
  margin: 0;
  color: #303133;
  font-size: 24px;
  font-weight: 600;
}

.topic-header {
  margin-bottom: 20px;
  padding: 15px;
  background: #fff;
  border-radius: 4px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.topic-filters {
  display: flex;
  align-items: center;
  gap: 10px;
}

.topic-table {
  margin-bottom: 20px;
  background: #fff;
  border-radius: 4px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.cover-img {
  width: 80px;
  height: 80px;
  margin: 0 auto;
  cursor: pointer;
  overflow: hidden;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s;
}

.cover-img img:hover {
  transform: scale(1.05);
}

.no-cover {
  width: 100%;
  height: 100%;
  background: #f5f7fa;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 12px;
}

.topic-desc {
  max-height: 60px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  line-height: 1.4;
}

.topic-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.topic-stats {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.stat-item {
  font-size: 12px;
  color: #606266;
  display: flex;
  align-items: center;
}

.stat-item i {
  margin-right: 5px;
  font-size: 14px;
}

.pagination-container {
  display: flex;
  justify-content: center;
  margin-top: 20px;
  padding: 10px;
  background: #fff;
  border-radius: 4px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.action-buttons {
  display: flex;
  justify-content: center;
  gap: 8px;
}

/* 确保按钮在小屏幕上也能正常显示 */
@media screen and (max-width: 1200px) {
  .action-buttons {
    flex-wrap: wrap;
  }
}

/* 对话框样式 */
.upload-area {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.avatar-uploader {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  width: 178px;
  height: 178px;
}

.avatar-uploader:hover {
  border-color: #409EFF;
}

.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 178px;
  height: 178px;
  line-height: 178px;
  text-align: center;
}

.avatar {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.upload-tips {
  font-size: 12px;
  color: #909399;
  margin-top: 10px;
}

.el-tag + .el-tag {
  margin-left: 10px;
}

.button-new-tag {
  margin-left: 10px;
  height: 32px;
  line-height: 30px;
  padding-top: 0;
  padding-bottom: 0;
}

.input-new-tag {
  width: 90px;
  margin-left: 10px;
  vertical-align: bottom;
}
</style>