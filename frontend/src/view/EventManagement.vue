<template>
  <div class="event-management">
    <div class="page-header">
      <h2>活动管理</h2>
    </div>

    <div class="event-header">
      <el-button 
        type="warning" 
        icon="el-icon-plus" 
        @click="showCreateEventDialog = true"
      >
        创建新活动
      </el-button>
      
      <div class="event-filters">
        <el-input
          v-model="eventKeyword"
          placeholder="搜索活动标题或艺人"
          style="width: 300px; margin-right: 10px;"
          prefix-icon="el-icon-search"
          clearable
          @keyup.enter="loadEvents"
        ></el-input>
        
        <el-select 
          v-model="eventTypeFilter" 
          placeholder="活动类型"
          style="width: 150px; margin-right: 10px;"
          @change="loadEvents"
        >
          <el-option label="全部" value=""></el-option>
          <el-option label="演唱会" value="concert"></el-option>
          <el-option label="音乐节" value="festival"></el-option>
          <el-option label="Livehouse" value="livehouse"></el-option>
          <el-option label="沙龙" value="salon"></el-option>
          <el-option label="比赛" value="competition"></el-option>
          <el-option label="分享会" value="sharing"></el-option>
          <el-option label="免费活动" value="free"></el-option>
        </el-select>
        
        <el-select 
          v-model="eventStatusFilter" 
          placeholder="活动状态"
          style="width: 150px; margin-right: 10px;"
          @change="loadEvents"
        >
          <el-option label="全部" value=""></el-option>
          <el-option label="售票中" value="selling"></el-option>
          <el-option label="已售罄" value="soldout"></el-option>
          <el-option label="已取消" value="cancelled"></el-option>
        </el-select>
        
        <el-select 
          v-model="eventCityFilter" 
          placeholder="所在城市"
          style="width: 150px; margin-right: 10px;"
          @change="loadEvents"
        >
          <el-option label="全部" value=""></el-option>
          <el-option label="北京" value="北京"></el-option>
          <el-option label="上海" value="上海"></el-option>
          <el-option label="广州" value="广州"></el-option>
          <el-option label="深圳" value="深圳"></el-option>
          <el-option label="杭州" value="杭州"></el-option>
          <el-option label="成都" value="成都"></el-option>
        </el-select>
        
        <el-button type="primary" @click="loadEvents">搜索</el-button>
        <el-button @click="resetEventFilters">重置</el-button>
      </div>
    </div>

    <el-table 
      :data="eventList" 
      style="width: 100%" 
      border 
      v-loading="eventLoading"
      class="event-table"
    >
      <el-table-column label="海报" width="120" align="center">
        <template slot-scope="scope">
          <div class="cover-img">
            <img 
              v-if="scope.row.coverImage" 
              :src="scope.row.coverImage" 
              alt="海报"
              @click="handleViewEvent(scope.row)"
            >
            <div v-else class="no-cover">无海报</div>
          </div>
        </template>
      </el-table-column>
      
      <el-table-column prop="title" label="活动标题" width="200">
        <template slot-scope="scope">
          <div class="event-title">
            <strong>{{ scope.row.title }}</strong>
            <div style="color: #666; font-size: 12px;">{{ scope.row.artist }}</div>
          </div>
        </template>
      </el-table-column>
      
      <el-table-column label="活动信息" width="250">
        <template slot-scope="scope">
          <div class="event-info">
            <div><i class="el-icon-date"></i> {{ formatDateTime(scope.row.date) }}</div>
            <div><i class="el-icon-location-outline"></i> {{ scope.row.venue }}</div>
            <div style="color: #666; font-size: 12px;">{{ scope.row.city }} {{ scope.row.address }}</div>
          </div>
        </template>
      </el-table-column>
      
      <el-table-column label="票价" width="150">
        <template slot-scope="scope">
          <div class="event-price">
            <span v-if="scope.row.isFree" class="free-badge">免费</span>
            <span v-else>
              ¥{{ scope.row.minPrice }} - ¥{{ scope.row.maxPrice }}
            </span>
          </div>
        </template>
      </el-table-column>
      
      <el-table-column label="参与数据" width="150">
        <template slot-scope="scope">
          <div class="event-stats">
            <el-tooltip content="感兴趣" placement="top">
              <span class="stat-item"><i class="el-icon-star-off"></i> {{ scope.row.interestedCount || 0 }}</span>
            </el-tooltip>
            <el-tooltip content="评论" placement="top">
              <span class="stat-item"><i class="el-icon-chat-dot-round"></i> {{ scope.row.commentCount || 0 }}</span>
            </el-tooltip>
          </div>
        </template>
      </el-table-column>
      
      <el-table-column label="状态" width="100" align="center">
        <template slot-scope="scope">
          <el-tag
            :type="getEventStatusType(scope.row.status)"
            size="small"
          >
            {{ getEventStatusText(scope.row.status) }}
          </el-tag>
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
              @click="handleViewEvent(scope.row)"
            >
              查看
            </el-button>
            <el-button 
              size="mini" 
              type="warning"
              @click="handleEditEvent(scope.row)"
            >
              编辑
            </el-button>
            <el-button 
              size="mini" 
              type="danger"
              @click="handleDeleteEvent(scope.row)"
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
        v-if="eventTotal > 0"
        :current-page="eventPage"
        :page-size="eventPageSize"
        :total="eventTotal"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleEventSizeChange"
        @current-change="handleEventPageChange"
      ></el-pagination>
    </div>

    <!-- 创建/编辑活动对话框 -->
    <el-dialog
      :title="isEditEvent ? '编辑活动' : '创建活动'"
      :visible.sync="showCreateEventDialog"
      width="800px"
      @closed="resetEventForm"
    >
      <el-form 
        :model="newEvent" 
        :rules="eventRules" 
        ref="eventForm" 
        label-width="100px"
      >
        <el-form-item label="活动标题" prop="title">
          <el-input 
            v-model="newEvent.title" 
            placeholder="例如：周杰伦2024世界巡回演唱会"
            maxlength="100"
            show-word-limit
          ></el-input>
        </el-form-item>
        
        <el-form-item label="艺人/乐队" prop="artist">
          <el-input 
            v-model="newEvent.artist" 
            placeholder="请输入艺人或乐队名称"
            maxlength="50"
          ></el-input>
        </el-form-item>
        
        <el-row>
          <el-col :span="12">
            <el-form-item label="活动类型" prop="type">
              <el-select 
                v-model="newEvent.type" 
                placeholder="请选择活动类型"
                style="width: 100%;"
              >
                <el-option label="演唱会" value="concert"></el-option>
                <el-option label="音乐节" value="festival"></el-option>
                <el-option label="Livehouse" value="livehouse"></el-option>
                <el-option label="沙龙" value="salon"></el-option>
                <el-option label="比赛" value="competition"></el-option>
                <el-option label="分享会" value="sharing"></el-option>
                <el-option label="免费活动" value="free"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          
          <el-col :span="12">
            <el-form-item label="活动状态" prop="status">
              <el-select 
                v-model="newEvent.status" 
                placeholder="请选择状态"
                style="width: 100%;"
              >
                <el-option label="售票中" value="selling"></el-option>
                <el-option label="已售罄" value="soldout"></el-option>
                <el-option label="已取消" value="cancelled"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-form-item label="活动时间" prop="date">
          <el-date-picker
            v-model="newEvent.date"
            type="datetime"
            placeholder="选择活动日期和时间"
            style="width: 100%;"
            :picker-options="datePickerOptions"
            format="yyyy-MM-dd HH:mm"
            value-format="yyyy-MM-dd HH:mm:ss"
          ></el-date-picker>
        </el-form-item>
        
        <el-row>
          <el-col :span="12">
            <el-form-item label="活动场地" prop="venue">
              <el-input 
                v-model="newEvent.venue" 
                placeholder="请输入活动场地名称"
              ></el-input>
            </el-form-item>
          </el-col>
          
          <el-col :span="12">
            <el-form-item label="所在城市" prop="city">
              <el-select 
                v-model="newEvent.city" 
                placeholder="请选择城市"
                style="width: 100%;"
              >
                <el-option label="北京" value="北京"></el-option>
                <el-option label="上海" value="上海"></el-option>
                <el-option label="广州" value="广州"></el-option>
                <el-option label="深圳" value="深圳"></el-option>
                <el-option label="杭州" value="杭州"></el-option>
                <el-option label="成都" value="成都"></el-option>
                <el-option label="其他" value="其他"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-form-item label="详细地址" prop="address">
          <el-input 
            v-model="newEvent.address" 
            placeholder="请输入详细地址"
          ></el-input>
        </el-form-item>
        
        <el-form-item label="活动描述" prop="description">
          <el-input
            v-model="newEvent.description"
            type="textarea"
            :rows="4"
            placeholder="请输入活动详细介绍，包括演出内容、注意事项等"
            maxlength="1000"
            show-word-limit
          ></el-input>
        </el-form-item>
        
        <el-form-item label="艺人介绍" prop="artistDescription">
          <el-input
            v-model="newEvent.artistDescription"
            type="textarea"
            :rows="3"
            placeholder="请输入艺人或乐队的详细介绍"
            maxlength="500"
            show-word-limit
          ></el-input>
        </el-form-item>
        
        <el-form-item label="活动海报">
          <div class="upload-area">
            <el-upload
              class="avatar-uploader"
              action="/api/upload/image"
              :show-file-list="false"
              :on-success="handleEventCoverSuccess"
              :before-upload="beforeAvatarUpload"
            >
              <img v-if="newEvent.coverImage" :src="newEvent.coverImage" class="avatar">
              <i v-else class="el-icon-plus avatar-uploader-icon"></i>
            </el-upload>
            <div class="upload-tips">
              建议尺寸：800×600px，支持 JPG、PNG 格式
            </div>
            <el-input 
              v-model="newEvent.coverImage" 
              placeholder="或直接输入图片URL"
              style="margin-top: 10px;"
            ></el-input>
          </div>
        </el-form-item>
        
        <el-form-item label="票价设置">
          <el-radio-group v-model="newEvent.isFree" @change="handleFreeChange">
            <el-radio :label="true">免费活动</el-radio>
            <el-radio :label="false">收费活动</el-radio>
          </el-radio-group>
          
          <div v-if="!newEvent.isFree" style="margin-top: 10px;">
            <el-input-number 
              v-model="newEvent.minPrice" 
              :precision="2"
              :step="10"
              :min="0"
              :max="10000"
              placeholder="最低票价"
              style="width: 150px; margin-right: 10px;"
            ></el-input-number>
            <el-input-number 
              v-model="newEvent.maxPrice" 
              :precision="2"
              :step="10"
              :min="newEvent.minPrice"
              :max="10000"
              placeholder="最高票价"
              style="width: 150px;"
            ></el-input-number>
          </div>
        </el-form-item>
        
        <el-form-item label="创建人ID">
          <el-input-number 
            v-model="newEvent.createdBy" 
            :min="1"
            placeholder="请输入创建人ID"
            style="width: 100%;"
          ></el-input-number>
        </el-form-item>
      </el-form>
      
      <span slot="footer" class="dialog-footer">
        <el-button @click="showCreateEventDialog = false">取消</el-button>
        <el-button 
          type="primary" 
          @click="submitEvent" 
          :loading="eventSubmitting"
        >
          {{ isEditEvent ? '保存修改' : '创建活动' }}
        </el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'EventManagement',
  data() {
    return {
      // 活动管理数据
      eventKeyword: '',
      eventTypeFilter: '',
      eventStatusFilter: '',
      eventCityFilter: '',
      eventList: [],
      eventLoading: false,
      eventPage: 1,
      eventPageSize: 10,
      eventTotal: 0,
      
      showCreateEventDialog: false,
      eventSubmitting: false,
      isEditEvent: false,
      currentEventId: null,
      
      newEvent: {
        title: '',
        artist: '',
        type: 'concert',
        description: '',
        artistDescription: '',
        coverImage: '',
        date: '',
        venue: '',
        address: '',
        city: '北京',
        minPrice: 0,
        maxPrice: 0,
        isFree: false,
        status: 'selling',
        createdBy: 1
      },
      
      datePickerOptions: {
        disabledDate(time) {
          return time.getTime() < Date.now() - 8.64e7;
        }
      },
      
      eventRules: {
        title: [{ required: true, message: '请输入活动标题', trigger: 'blur' }],
        artist: [{ required: true, message: '请输入艺人名称', trigger: 'blur' }],
        type: [{ required: true, message: '请选择活动类型', trigger: 'change' }],
        date: [{ required: true, message: '请选择活动时间', trigger: 'change' }],
        venue: [{ required: true, message: '请输入活动场地', trigger: 'blur' }],
        city: [{ required: true, message: '请选择城市', trigger: 'change' }],
        description: [{ required: true, message: '请输入活动描述', trigger: 'blur' }]
      }
    };
  },
  created() {
    this.loadEvents();
  },
  methods: {
    loadEvents() {
      this.eventLoading = true;
      let url = '/api/event/list';
      const params = {
        page: this.eventPage,
        pageSize: this.eventPageSize
      };
      
      // 根据筛选条件构建参数
      if (this.eventKeyword) {
        url = '/api/event/search';
        params.keyword = this.eventKeyword;
      } else if (this.eventTypeFilter) {
        url = '/api/event/by-type';
        params.type = this.eventTypeFilter;
      } else if (this.eventStatusFilter) {
        url = '/api/event/by-status';
        params.status = this.eventStatusFilter;
      } else if (this.eventCityFilter) {
        url = '/api/event/by-city';
        params.city = this.eventCityFilter;
      }
      
      axios.get(url, { params })
        .then(response => {
          if (response.data.success) {
            this.eventList = response.data.events || [];
            this.eventTotal = response.data.total || this.eventList.length;
          } else {
            this.$message.error(response.data.message || '加载活动失败');
            this.eventList = [];
            this.eventTotal = 0;
          }
        })
        .catch(error => {
          console.error('加载活动失败:', error);
          this.$message.error('加载活动失败');
          this.eventList = [];
          this.eventTotal = 0;
        })
        .finally(() => {
          this.eventLoading = false;
        });
    },
    
    resetEventFilters() {
      this.eventKeyword = '';
      this.eventTypeFilter = '';
      this.eventStatusFilter = '';
      this.eventCityFilter = '';
      this.eventPage = 1;
      this.loadEvents();
    },
    
    getEventStatusType(status) {
      const statusMap = {
        selling: 'success',
        soldout: 'warning',
        cancelled: 'danger'
      };
      return statusMap[status] || 'info';
    },
    
    getEventStatusText(status) {
      const textMap = {
        selling: '售票中',
        soldout: '已售罄',
        cancelled: '已取消'
      };
      return textMap[status] || status;
    },
    
    submitEvent() {
      this.$refs.eventForm.validate((valid) => {
        if (valid) {
          this.eventSubmitting = true;
          
          const eventData = { ...this.newEvent };
          
          // 确保票价数据正确
          if (eventData.isFree) {
            eventData.minPrice = 0;
            eventData.maxPrice = 0;
          }
          
          let url = '/api/event/create';
          let method = 'post';
          
          if (this.isEditEvent && this.currentEventId) {
            url = '/api/event/update';
            method = 'post';
            eventData.id = this.currentEventId;
          }
          
          axios({
            method: method,
            url: url,
            data: eventData
          })
            .then(response => {
              if (response.data.success) {
                this.$message.success(this.isEditEvent ? '活动更新成功' : '活动创建成功');
                this.showCreateEventDialog = false;
                this.loadEvents();
              } else {
                this.$message.error(response.data.message || (this.isEditEvent ? '更新活动失败' : '创建活动失败'));
              }
            })
            .catch(error => {
              console.error('操作失败:', error);
              this.$message.error(this.isEditEvent ? '更新活动失败' : '创建活动失败');
            })
            .finally(() => {
              this.eventSubmitting = false;
            });
        }
      });
    },
    
    handleEditEvent(event) {
      this.isEditEvent = true;
      this.currentEventId = event.id;
      this.newEvent = {
        title: event.title,
        artist: event.artist,
        type: event.type,
        description: event.description,
        artistDescription: event.artistDescription || '',
        coverImage: event.coverImage || '',
        date: event.date ? this.formatDateForPicker(event.date) : '',
        venue: event.venue,
        address: event.address || '',
        city: event.city || '北京',
        minPrice: event.minPrice || 0,
        maxPrice: event.maxPrice || 0,
        isFree: event.isFree || false,
        status: event.status || 'selling',
        createdBy: event.createdBy || 1
      };
      this.showCreateEventDialog = true;
    },
    
    handleDeleteEvent(event) {
      this.$confirm(`确定要删除活动 "${event.title}" 吗？`, '提示', {
        type: 'warning'
      }).then(() => {
        axios.post('/api/event/delete', null, {
          params: { eventId: event.id }
        }).then(response => {
          if (response.data.success) {
            this.$message.success('活动删除成功');
            this.loadEvents();
          } else {
            this.$message.error(response.data.message || '删除活动失败');
          }
        }).catch(error => {
          console.error('删除活动失败:', error);
          this.$message.error('删除活动失败');
        });
      }).catch(() => {});
    },
    
    handleViewEvent(event) {
      // 跳转到活动详情页
      this.$message.info(`查看活动: ${event.title}`);
      // 这里可以根据实际路由配置进行跳转
      // 暂时使用新窗口打开的方式
      window.open(`/event-detail?id=${event.id}`, '_blank');
    },
    
    handleFreeChange(isFree) {
      if (isFree) {
        this.newEvent.minPrice = 0;
        this.newEvent.maxPrice = 0;
      }
    },
    
    handleEventCoverSuccess(response) {
      if (response.success) {
        this.newEvent.coverImage = response.url;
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
    
    resetEventForm() {
      this.isEditEvent = false;
      this.currentEventId = null;
      this.newEvent = {
        title: '',
        artist: '',
        type: 'concert',
        description: '',
        artistDescription: '',
        coverImage: '',
        date: '',
        venue: '',
        address: '',
        city: '北京',
        minPrice: 0,
        maxPrice: 0,
        isFree: false,
        status: 'selling',
        createdBy: 1
      };
      if (this.$refs.eventForm) {
        this.$refs.eventForm.resetFields();
      }
    },
    
    formatDateForPicker(dateStr) {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      return date.toISOString().replace('T', ' ').substring(0, 19);
    },
    
    // ==================== 通用方法 ====================
    formatDate(dateStr) {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')}`;
    },
    
    formatDateTime(dateStr) {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')} ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`;
    },
    
    // 分页方法
    handleEventSizeChange(val) {
      this.eventPageSize = val;
      this.eventPage = 1;
      this.loadEvents();
    },
    
    handleEventPageChange(val) {
      this.eventPage = val;
      this.loadEvents();
    }
  }
};
</script>

<style scoped>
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
</style>

<style scoped>
.event-management {
  padding: 20px;
  background: #f5f7fa;
  min-height: calc(100vh - 64px);
}

.page-header {
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #ebeef5;
}

.page-header h2 {
  margin: 0 0 15px 0;
  color: #303133;
  font-size: 24px;
  font-weight: 600;
}

/* 活动头部样式 */
.event-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 15px;
  background: #fff;
  border-radius: 4px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.event-filters {
  display: flex;
  align-items: center;
}

/* 表格样式 */
.event-table {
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

.event-title {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.event-info {
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-size: 13px;
}

.event-info i {
  margin-right: 5px;
  color: #909399;
}

.event-price {
  font-weight: bold;
  color: #e6a23c;
}

.free-badge {
  background: #67c23a;
  color: white;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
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

/* 分页样式 */
.pagination-container {
  display: flex;
  justify-content: center;
  margin-top: 20px;
  padding: 10px;
  background: #fff;
  border-radius: 4px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .event-header {
    flex-direction: column;
    gap: 10px;
  }
  
  .event-filters {
    flex-wrap: wrap;
    justify-content: center;
    gap: 10px;
  }
  
  .event-filters .el-input,
  .event-filters .el-select {
    width: 100%;
    margin-right: 0;
  }
}
</style>