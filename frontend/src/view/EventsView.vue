<template>
  <div class="events-container">
    <!-- 顶部导航 -->
    <div class="events-navbar">
      <div class="nav-left">
        <h1 class="page-title">音乐活动社区</h1>
        <span class="page-subtitle">发现音乐演出、交流互动</span>
      </div>
      <div class="nav-right">
        <el-button 
          type="primary" 
          icon="el-icon-tickets"
          @click="$router.push('/tickets')"
          class="tickets-btn"
        >
          演唱会票务
        </el-button>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading.events" class="loading-spinner">
      <i class="el-icon-loading"></i> 加载中...
    </div>

    <div v-else class="events-content">
      <!-- 筛选区域 -->
      <div class="events-filter">
        <div class="filter-main">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索活动、艺人或地点..."
            prefix-icon="el-icon-search"
            clearable
            class="search-input"
            @input="handleSearchInput"
          ></el-input>
          
          <div class="filter-options">
            <el-select v-model="filterType" placeholder="活动类型" clearable @change="handleFilterChange">
              <el-option label="演唱会" value="concert"></el-option>
              <el-option label="音乐节" value="festival"></el-option>
              <el-option label="Livehouse" value="livehouse"></el-option>
              <el-option label="音乐沙龙" value="salon"></el-option>
              <el-option label="音乐比赛" value="competition"></el-option>
              <el-option label="音乐分享会" value="sharing"></el-option>
              <el-option label="免费演出" value="free"></el-option>
            </el-select>

            <el-select v-model="filterCity" placeholder="城市" clearable @change="handleFilterChange">
              <el-option label="北京" value="beijing"></el-option>
              <el-option label="上海" value="shanghai"></el-option>
              <el-option label="广州" value="guangzhou"></el-option>
              <el-option label="深圳" value="shenzhen"></el-option>
              <el-option label="成都" value="chengdu"></el-option>
              <el-option label="杭州" value="hangzhou"></el-option>
            </el-select>

            <el-date-picker
              v-model="filterDate"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="yyyy-MM-dd"
              @change="handleFilterChange"
            >
            </el-date-picker>

            <el-select v-model="sortBy" placeholder="排序方式" @change="handleSortChange">
              <el-option label="最新发布" value="latest"></el-option>
              <el-option label="最近开始" value="soonest"></el-option>
              <el-option label="热度最高" value="popular"></el-option>
            </el-select>
          </div>
        </div>
      </div>

      <!-- 主要内容 -->
      <div class="events-main">
        <!-- 左侧活动列表 -->
        <div class="events-list">
          <div class="events-grid">
            <div 
              v-for="event in filteredEvents" 
              :key="event.id"
              class="event-card"
              @click="viewEventDetail(event)"
            >
              <div class="event-image">
                <img :src="event.coverImage || 'https://picsum.photos/400/300?random=' + event.id" :alt="event.title" class="event-img">
                <div class="event-badge" :class="event.type">
                  {{ getEventTypeText(event.type) }}
                </div>
                <div class="event-status" :class="getStatusClass(event.status)">
                  {{ getStatusText(event.status) }}
                </div>
              </div>
              
              <div class="event-content">
                <h3 class="event-title">{{ event.title }}</h3>
                <p class="event-artist">
                  <i class="el-icon-user"></i>
                  {{ event.artist }}
                </p>
                <div class="event-info">
                  <div class="info-item">
                    <i class="el-icon-time"></i>
                    <span>{{ formatDate(event.date) }}</span>
                  </div>
                  <div class="info-item">
                    <i class="el-icon-location"></i>
                    <span>{{ event.venue }}</span>
                  </div>
                  <div class="info-item">
                    <i class="el-icon-location-outline"></i>
                    <span>{{ event.city }}</span>
                  </div>
                </div>
                
                <div class="event-stats">
                  <div class="stat-item">
                    <i class="el-icon-star-off"></i>
                    <span>{{ event.interestedCount }} 人感兴趣</span>
                  </div>
                  <div class="stat-item">
                    <i class="el-icon-chat-dot-round"></i>
                    <span>{{ event.commentCount }} 条讨论</span>
                  </div>
                </div>

                <div class="event-price">
                  <span v-if="event.isFree" class="free-tag">免费活动</span>
                  <template v-else>
                    <span class="price-from">¥{{ event.minPrice }}</span>
                    <span class="price-unit">起</span>
                  </template>
                </div>
              </div>

              <div class="event-actions">
                <el-button 
                  size="small" 
                  :type="event.isInterested ? 'primary' : 'default'"
                  @click.stop="toggleInterest(event)"
                  class="interest-btn"
                  :loading="event.loading"
                  :class="{ 'follow-animate': event.animate }"
                >
                  <i class="el-icon-star-off"></i>
                  {{ event.isInterested ? '已关注' : '关注' }}
                </el-button>
                <el-button 
                  size="small" 
                  type="text" 
                  @click.stop="viewEventDetail(event)"
                  class="detail-btn"
                >
                  查看详情
                </el-button>
              </div>
            </div>
          </div>

          <!-- 空状态 -->
        <div v-if="filteredEvents.length === 0" class="empty-events">
          <div class="empty-content">
            <i class="el-icon-date empty-icon"></i>
            <h3>暂无相关活动</h3>
            <p>调整筛选条件查看其他活动</p>
          </div>
        </div>
        
        <!-- 分页 -->
        <div class="pagination-container">
          <el-pagination
            background
            layout="total, sizes, prev, pager, next, jumper"
            :total="totalEvents"
            :current-page="currentPage"
            :page-sizes="[4, 8, 12, 16]"
            :page-size="pageSize"
            @size-change="handleSizeChange"
            @current-change="handlePageChange"
            class="pagination"
          />
        </div>
        </div>

        <!-- 右侧边栏 -->
        <div class="events-sidebar">
          <!-- 加载状态 -->
          <div v-if="loading.hotEvents || loading.upcomingEvents" class="sidebar-loading">
            <i class="el-icon-loading"></i> 加载中...
          </div>
          
          <!-- 热门活动 -->
          <div class="hot-events" v-if="!loading.hotEvents">
            <div class="section-header">
              <h3 class="section-title">热门活动</h3>
              <el-button 
                type="text" 
                size="mini" 
                icon="el-icon-refresh" 
                @click="refreshHotEvents"
                :loading="refreshingHotEvents"
                class="refresh-hot-btn"
              >
                刷新
              </el-button>
            </div>
            <div v-if="hotEvents.length > 0" class="hot-list">
              <div 
                v-for="event in hotEvents" 
                :key="event.id"
                class="hot-item"
                @click="viewEventDetail(event)"
              >
                <img :src="event.coverImage || 'https://picsum.photos/400/300?random=' + event.id" :alt="event.title" class="hot-img">
                <div class="hot-info">
                  <h4>{{ event.title }}</h4>
                  <p>{{ event.artist }}</p>
                  <div class="hot-meta">
                    <span>{{ formatDate(event.date) }}</span>
                    <span>{{ event.city }}</span>
                  </div>
                </div>
              </div>
            </div>
            <div v-else class="empty-hot-events">
              <p>暂无热门活动</p>
            </div>
          </div>

          <!-- 即将开始 -->
          <div class="upcoming-events" v-if="!loading.upcomingEvents && upcomingEvents.length > 0">
            <div class="section-header">
              <h3 class="section-title">即将开始</h3>
              <el-button type="text" size="mini" @click="viewAllUpcoming">查看全部</el-button>
            </div>
            <div class="upcoming-list">
              <div 
                v-for="event in upcomingEvents" 
                :key="event.id"
                class="upcoming-item"
                @click="viewEventDetail(event)"
              >
                <div class="upcoming-date">
                  <div class="date-day">{{ getDay(event.date) }}</div>
                  <div class="date-month">{{ getMonth(event.date) }}</div>
                </div>
                <div class="upcoming-info">
                  <h4>{{ event.title }}</h4>
                  <p>{{ event.venue }}</p>
                </div>
              </div>
            </div>
          </div>

          <!-- 活动类型统计 -->
          <div class="event-stats-sidebar">
            <div class="section-header">
              <h3 class="section-title">活动类型</h3>
            </div>
            <div class="stats-list">
              <div 
                v-for="stat in eventStats" 
                :key="stat.type"
                class="stat-item"
                @click="filterByType(stat.type)"
              >
                <span class="stat-label">{{ stat.label }}</span>
                <span class="stat-count">{{ stat.count }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 活动详情对话框 -->
    <el-dialog
      :title="selectedEvent?.title"
      :visible.sync="showEventDialog"
      width="900px"
      class="event-dialog"
    >
      <div v-if="selectedEvent" class="event-detail">
        <div class="detail-header">
          <div class="detail-image">
            <img :src="selectedEvent.coverImage || 'https://picsum.photos/400/300?random=' + selectedEvent.id" :alt="selectedEvent.title" class="detail-img">
          </div>
          <div class="detail-info">
            <h2 class="detail-title">{{ selectedEvent.title }}</h2>
            <p class="detail-artist">
              <i class="el-icon-user"></i>
              {{ selectedEvent.artist }}
            </p>
            
            <div class="detail-meta">
              <div class="meta-item">
                <i class="el-icon-time"></i>
                <div>
                  <div class="meta-label">时间</div>
                  <div class="meta-value">{{ formatFullDate(selectedEvent.date) }}</div>
                </div>
              </div>
              <div class="meta-item">
                <i class="el-icon-location"></i>
                <div>
                  <div class="meta-label">地点</div>
                  <div class="meta-value">{{ selectedEvent.venue }}</div>
                  <div class="meta-subvalue">{{ selectedEvent.address }}</div>
                </div>
              </div>
              <div class="meta-item">
                <i class="el-icon-price-tag"></i>
                <div>
                  <div class="meta-label">费用</div>
                  <div class="meta-value" v-if="selectedEvent.isFree">免费入场</div>
                  <div class="meta-value" v-else>¥{{ selectedEvent.minPrice }} - ¥{{ selectedEvent.maxPrice }}</div>
                </div>
              </div>
            </div>

            <div class="detail-actions">
              <el-button 
                :type="selectedEvent.isInterested ? 'primary' : 'default'"
                @click="toggleInterest(selectedEvent)"
                class="interest-btn"
                :loading="selectedEvent.loading"
              >
                <i class="el-icon-star-off"></i>
                {{ selectedEvent.isInterested ? '已关注' : '关注活动' }}
              </el-button>
              <el-button icon="el-icon-share" @click="shareEvent(selectedEvent)">分享</el-button>
              <el-button 
                type="primary" 
                icon="el-icon-tickets"
                @click="goToTickets"
                v-if="selectedEvent.type === 'concert'"
              >
                购买演唱会门票
              </el-button>
            </div>
          </div>
        </div>

        <div class="detail-content">
          <div class="tab-content">
            <h3>活动介绍</h3>
            <p class="event-description">{{ selectedEvent.description }}</p>
            
            <h3>注意事项</h3>
            <ul class="notice-list">
              <li v-for="(notice, index) in selectedEvent.notices" :key="index">{{ notice }}</li>
            </ul>
          </div>
        </div>
      </div>
    </el-dialog>


  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'EventsView',
  data() {
    return {
      searchKeyword: '',
      filterType: '',
      filterCity: '',
      filterDate: '',
      sortBy: 'latest',  // 修改：从 'newest' 改为 'latest'
      
      showEventDialog: false,
      activeTab: 'details',
      
      selectedEvent: null,
      
      // 分页相关
      currentPage: 1,
      pageSize: 4,
      totalEvents: 0,
      
      // 数据
      events: [],
      hotEvents: [],
      upcomingEvents: [],
      
      // 当前用户ID（从localStorage获取）
      currentUserId: parseInt(localStorage.getItem('userId')) || 1,
      
      // 加载状态
      loading: {
        events: false,
        hotEvents: false,
        upcomingEvents: false
      },
    
    // 根据ID加载活动详情
    async loadEventById(eventId) {
      try {
        // 加载活动详情
        const response = await axios.get('/api/event/detail', {
          params: {
            eventId: eventId
          }
        });
        
        if (response.data.success) {
          this.selectedEvent = {
            ...response.data.event,
            isInterested: false,
            loading: false,
            comments: response.data.event.comments || []
          };
          
          // 检查关注状态
          const checkResponse = await axios.get('/api/follow/event/check', {
            params: {
              userId: this.currentUserId,
              eventId: eventId
            }
          });
          
          if (checkResponse.data.success) {
            this.selectedEvent.isInterested = checkResponse.data.isFollowing;
          }
          
          this.showEventDialog = true;
        } else {
          this.$message.error('加载活动详情失败');
        }
      } catch (error) {
        console.error('加载活动详情失败:', error);
        this.$message.error('加载活动详情失败');
      }
    },
      refreshingHotEvents: false,
      
      // 搜索防抖定时器
      searchTimer: null,
      

    };
  },
  computed: {
    filteredEvents() {
      let events = [...this.events];
      
      // 排序
      switch (this.sortBy) {
        case 'latest':  // 修改：从 'newest' 改为 'latest'
          events.sort((a, b) => new Date(b.date) - new Date(a.date));
          break;
        case 'soonest':
          events.sort((a, b) => new Date(a.date) - new Date(b.date));
          break;
        case 'popular':
          events.sort((a, b) => b.interestedCount - a.interestedCount);
          break;
      }
      
      return events;
    },
    
    eventStats() {
      const stats = {};
      this.events.forEach(event => {
        stats[event.type] = (stats[event.type] || 0) + 1;
      });
      
      return [
        { type: 'concert', label: '演唱会', count: stats.concert || 0 },
        { type: 'festival', label: '音乐节', count: stats.festival || 0 },
        { type: 'livehouse', label: 'Livehouse', count: stats.livehouse || 0 },
        { type: 'salon', label: '音乐沙龙', count: stats.salon || 0 },
        { type: 'competition', label: '音乐比赛', count: stats.competition || 0 },
        { type: 'sharing', label: '分享会', count: stats.sharing || 0 },
        { type: 'free', label: '免费演出', count: stats.free || 0 }
      ];
    }
  },
  created() {
    // 加载数据
    this.loadAllEvents();
    this.loadHotEvents();
    this.loadUpcomingEvents();
    
    // 检查URL参数，如果有eventId则加载活动详情
    const eventId = this.$route.query.eventId;
    if (eventId) {
      this.loadEventById(eventId);
    }
  },
  methods: {
    // 防抖搜索
    handleSearchInput() {
      if (this.searchTimer) {
        clearTimeout(this.searchTimer);
      }
      
      this.searchTimer = setTimeout(() => {
        this.searchEvents();
      }, 500);
    },
    
    // 加载所有活动（支持分页和筛选）
    async loadAllEvents() {
      this.loading.events = true;
      try {
        const response = await axios.get('/api/event/list', {
          params: {
            page: this.currentPage,
            pageSize: this.pageSize,
            type: this.filterType,
            city: this.filterCity,
            startDate: this.filterDate && this.filterDate.length === 2 ? this.filterDate[0] : '',
            endDate: this.filterDate && this.filterDate.length === 2 ? this.filterDate[1] : '',
            sortBy: this.sortBy,
            keyword: this.searchKeyword // 添加搜索关键词
          }
        });
        
        if (response.data.success) {
          this.events = response.data.events.map(event => ({
            ...event,
            isInterested: false,
            loading: false,
            interestedCount: event.interestedCount || 0,
            commentCount: event.commentCount || 0,
            comments: event.comments || [],
            notices: event.notices || [],
            isFree: event.isFree || false,
            minPrice: event.minPrice || 0,
            maxPrice: event.maxPrice || 0
          }));
          this.totalEvents = response.data.total || 0;
          
          // 检查关注状态
          await this.checkEventsFollowStatus();
        } else {
          this.$message.error('加载活动失败: ' + response.data.message);
        }
      } catch (error) {
        console.error('加载活动失败:', error);
        this.$message.error('加载活动失败');
      } finally {
        this.loading.events = false;
      }
    },
    
    // 搜索活动
    async searchEvents() {
      this.currentPage = 1;
      await this.loadAllEvents();
    },
    
    // 检查活动关注状态
    async checkEventsFollowStatus() {
      for (const event of this.events) {
        try {
          const response = await axios.get('/api/follow/event/check', {
            params: {
              userId: this.currentUserId,
              eventId: event.id
            }
          });
          if (response.data.success) {
            event.isInterested = response.data.isFollowing;
          }
        } catch (error) {
          console.error('检查活动关注状态失败:', error);
        }
      }
    },
    
    // 加载热门活动
    async loadHotEvents() {
      this.loading.hotEvents = true;
      try {
        const response = await axios.get('/api/event/hot');
        if (response.data.success) {
          this.hotEvents = response.data.events.slice(0, 3);
        }
      } catch (error) {
        console.error('加载热门活动失败:', error);
      } finally {
        this.loading.hotEvents = false;
      }
    },
    
    // 随机刷新热门活动
    async refreshHotEvents() {
      this.refreshingHotEvents = true;
      try {
        const response = await axios.get('/api/event/random', {
          params: {
            count: 3, // 只获取3个活动
            type: 'music' // 音乐类型活动
          }
        });
        if (response.data.success) {
          this.hotEvents = response.data.events.map(event => ({
            ...event,
            id: event.id || Math.random().toString(36).substr(2, 9),
            isInterested: false,
            loading: false,
            interestedCount: event.interestedCount || 0,
            commentCount: event.commentCount || 0,
            comments: event.comments || [],
            notices: event.notices || [],
            isFree: event.isFree || false,
            minPrice: event.minPrice || 0,
            maxPrice: event.maxPrice || 0,
            title: event.title || event.name || '未命名活动',
            venue: event.venue || event.location || '未知地点',
            artist: event.artist || '未知艺人',
            date: event.date || new Date().toISOString()
          }));
        }
      } catch (error) {
        console.error('随机刷新热门活动失败:', error);
      } finally {
        this.refreshingHotEvents = false;
      }
    },
    
    // 加载即将开始的活动
    async loadUpcomingEvents() {
      this.loading.upcomingEvents = true;
      try {
        const response = await axios.get('/api/event/upcoming');
        if (response.data.success) {
          this.upcomingEvents = response.data.events.slice(0, 5);
        }
      } catch (error) {
        console.error('加载即将开始活动失败:', error);
      } finally {
        this.loading.upcomingEvents = false;
      }
    },
    
    // 查看活动详情
    async viewEventDetail(event) {
      this.selectedEvent = null;
      this.activeTab = 'details';
      
      try {
        // 加载活动详情
        const response = await axios.get('/api/event/detail', {
          params: {
            eventId: event.id
          }
        });
        
        if (response.data.success) {
          this.selectedEvent = {
            ...response.data.event,
            isInterested: false,
            loading: false,
            comments: response.data.event.comments || []
          };
          
          // 检查关注状态
          const checkResponse = await axios.get('/api/follow/event/check', {
            params: {
              userId: this.currentUserId,
              eventId: event.id
            }
          });
          
          if (checkResponse.data.success) {
            this.selectedEvent.isInterested = checkResponse.data.isFollowing;
          }
          
          this.showEventDialog = true;
        } else {
          this.$message.error('加载活动详情失败');
        }
      } catch (error) {
        console.error('加载活动详情失败:', error);
        this.$message.error('加载活动详情失败');
      }
    },
    
    // 关注/取消关注活动
    async toggleInterest(event) {
      if (event.loading) return; // 防重复点击
      
      event.loading = true;
      try {
        if (event.isInterested) {
          // 取消关注
          const response = await axios.post('/api/follow/event/unfollow', null, {
            params: {
              userId: this.currentUserId,
              eventId: event.id
            }
          });
          
          if (response.data.success) {
            event.isInterested = false;
            event.interestedCount = Math.max(0, event.interestedCount - 1);
            // 添加动画效果
            event.animate = true;
            setTimeout(() => {
              event.animate = false;
            }, 500);
            this.$message.success('已取消关注');
            
            // 更新热度和即将开始列表
            this.loadHotEvents();
            this.loadUpcomingEvents();
          } else {
            this.$message.error(response.data.message || '取消关注失败');
          }
        } else {
          // 关注
          const response = await axios.post('/api/follow/event/follow', null, {
            params: {
              userId: this.currentUserId,
              eventId: event.id
            }
          });
          
          if (response.data.success) {
            event.isInterested = true;
            event.interestedCount = (event.interestedCount || 0) + 1;
            // 添加动画效果
            event.animate = true;
            setTimeout(() => {
              event.animate = false;
            }, 500);
            this.$message.success('已关注活动');
            
            // 更新热度和即将开始列表
            this.loadHotEvents();
            this.loadUpcomingEvents();
          } else {
            this.$message.error(response.data.message || '关注失败');
          }
        }
      } catch (error) {
        console.error('操作失败:', error);
        this.$message.error('网络错误，请稍后重试');
      } finally {
        event.loading = false;
      }
    },
    
    // 批量关注活动
    async batchFollowEvents() {
      const selectedEvents = this.events.filter(event => event.selected && !event.isInterested);
      if (selectedEvents.length === 0) {
        this.$message.warning('请选择要关注的活动');
        return;
      }
      
      this.batchLoading = true;
      try {
        let successCount = 0;
        for (const event of selectedEvents) {
          event.loading = true;
          try {
            const response = await axios.post('/api/follow/event/follow', null, {
              params: {
                userId: this.currentUserId,
                eventId: event.id
              }
            });
            
            if (response.data.success) {
              event.isInterested = true;
              event.interestedCount = (event.interestedCount || 0) + 1;
              event.animate = true;
              setTimeout(() => {
                event.animate = false;
              }, 500);
              successCount++;
            }
          } catch (error) {
            console.error(`关注活动 ${event.title} 失败:`, error);
          } finally {
            event.loading = false;
          }
        }
        
        if (successCount > 0) {
          this.$message.success(`成功关注 ${successCount} 个活动`);
          // 更新热度和即将开始列表
          this.loadHotEvents();
          this.loadUpcomingEvents();
        } else {
          this.$message.error('批量关注失败');
        }
      } catch (error) {
        console.error('批量关注失败:', error);
        this.$message.error('批量关注失败');
      } finally {
        this.batchLoading = false;
        // 取消所有选择
        this.events.forEach(event => {
          event.selected = false;
        });
      }
    },
    

    
    // 过滤器变化处理
    handleFilterChange() {
      this.currentPage = 1;
      this.loadAllEvents();
    },
    
    // 排序变化处理
    handleSortChange() {
      this.currentPage = 1;
      this.loadAllEvents();
    },
    
    // 分页变化
    handlePageChange(val) {
      this.currentPage = val;
      this.loadAllEvents();
    },
    
    // 每页大小变化
    handleSizeChange(val) {
      this.pageSize = val;
      this.currentPage = 1;
      this.loadAllEvents();
    },
    
    // 其他方法
    goToTickets() {
      this.$router.push('/tickets');
    },
    
    // 检查登录状态
    checkLogin(action = '') {
      if (!this.currentUserId) {
        this.$confirm(`请先登录${action ? '才能' + action : ''}`, '提示', {
          confirmButtonText: '去登录',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          this.$router.push('/login');
        }).catch(() => {
          // 取消
        });
        return false;
      }
      return true;
    },
    
    async shareEvent(event) {
      if (!this.checkLogin('分享活动')) {
        return;
      }
      
      try {
        // 使用新的统一分享API
        const response = await axios.post('/api/share', {
          resourceId: event.id,
          resourceType: 'event',
          shareTitle: event.title,
          shareContent: event.artist,
          shareImage: event.coverImage
        }, {
          headers: {
            'userid': this.currentUserId.toString(),
            'Content-Type': 'application/json'
          }
        });
        
        if (response.data.success) {
          const shareUrl = `${window.location.origin}/event/${event.id}`;
          const shareText = `我在SoundScape上发现了一个有趣的活动: ${event.title}，快来看看吧！${shareUrl}`;
          
          // 尝试使用Clipboard API复制分享内容
          if (navigator.clipboard && window.isSecureContext) {
            await navigator.clipboard.writeText(shareText);
            this.$message.success('分享成功！链接已复制到剪贴板');
          } else {
            // 备用复制方法
            this.fallbackCopyTextToClipboard(shareText);
            this.$message.success('分享成功！链接已复制到剪贴板');
          }
          
          // 跳转到聊天页面，方便用户分享给好友
          this.$router.push({
            path: '/chat',
            query: {
              shareType: 'event',
              shareId: event.id,
              shareTitle: event.title,
              shareContent: event.artist,
              shareImage: event.coverImage
            }
          });
        } else {
          this.$message.error('分享失败: ' + (response.data.message || '未知错误'));
        }
      } catch (error) {
        console.error('分享失败:', error);
        this.$message.error('分享失败: ' + (error.message || '网络错误'));
      }
    },
    
    // 备用复制方法
    fallbackCopyTextToClipboard(text) {
      const textArea = document.createElement('textarea');
      textArea.value = text;
      
      // 设置文本区域的样式以隐藏它
      textArea.style.position = 'fixed';
      textArea.style.opacity = '0';
      textArea.style.left = '-999999px';
      textArea.style.top = '-999999px';
      
      document.body.appendChild(textArea);
      textArea.focus();
      textArea.select();
      
      try {
        const successful = document.execCommand('copy');
        if (successful) {
          this.$message.success('分享链接已复制到剪贴板');
        } else {
          this.$message.warning('复制失败，请手动复制以下内容: ' + text);
        }
      } catch (err) {
        console.error('复制失败:', err);
        this.$message.warning('复制失败，请手动复制以下内容: ' + text);
      } finally {
        document.body.removeChild(textArea);
      }
    },
    

    

    
    filterByType(type) {
      this.filterType = type;
      this.currentPage = 1;
      this.loadAllEvents();
    },
    
    viewAllUpcoming() {
      this.filterDate = '';
      this.sortBy = 'soonest';
      this.currentPage = 1;
      this.loadAllEvents();
    },
    
    getEventTypeText(type) {
      const typeMap = {
        concert: '演唱会',
        festival: '音乐节',
        livehouse: 'Livehouse',
        salon: '音乐沙龙',
        competition: '音乐比赛',
        sharing: '分享会',
        free: '免费'
      };
      return typeMap[type] || '活动';
    },
    
    getStatusClass(status) {
      const statusMap = {
        selling: 'available',
        soldout: 'sold-out',
        cancelled: 'cancelled'
      };
      return statusMap[status] || 'available';
    },
    
    getStatusText(status) {
      const statusMap = {
        selling: '可参加',
        soldout: '已满员',
        cancelled: '已取消'
      };
      return statusMap[status] || '可参加';
    },
    
    formatDate(dateStr) {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      return `${date.getMonth() + 1}月${date.getDate()}日`;
    },
    
    formatFullDate(dateStr) {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      const options = { 
        year: 'numeric', 
        month: 'long', 
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
      };
      return date.toLocaleDateString('zh-CN', options);
    },
    
    formatTime(timestamp) {
      if (!timestamp) return '';
      const now = new Date().getTime();
      const diff = now - timestamp;
      
      if (diff < 60 * 1000) return '刚刚';
      if (diff < 60 * 60 * 1000) return `${Math.floor(diff / (60 * 1000))}分钟前`;
      if (diff < 24 * 60 * 60 * 1000) return `${Math.floor(diff / (60 * 60 * 1000))}小时前`;
      return `${Math.floor(diff / (24 * 60 * 60 * 1000))}天前`;
    },
    
    getDay(dateStr) {
      if (!dateStr) return '';
      return new Date(dateStr).getDate();
    },
    
    getMonth(dateStr) {
      if (!dateStr) return '';
      const months = ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月'];
      return months[new Date(dateStr).getMonth()];
    }
  }
};
</script>

<style scoped>
.events-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
  background-color: var(--color-bg-primary);
  min-height: 100vh;
}

/* 顶部导航 */
.events-navbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  background: var(--glass-bg-white);
  padding: 20px 24px;
  border-radius: 16px;
  box-shadow: var(--glass-shadow);
}

.nav-left h1 {
  margin: 0 0 4px 0;
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.page-subtitle {
  color: var(--color-text-secondary);
  font-size: 14px;
}

.tickets-btn {
  border-radius: 8px;
  padding: 10px 20px;
  margin-right: 12px;
}

.create-event-btn {
  border-radius: 8px;
  padding: 10px 20px;
}

/* 加载状态 */
.loading-spinner {
  text-align: center;
  padding: 60px;
  color: var(--color-text-secondary);
  font-size: 16px;
}

.loading-spinner i {
  margin-right: 8px;
}

/* 筛选区域 */
.events-filter {
  background: var(--glass-bg-white);
  border-radius: 16px;
  padding: 20px;
  margin-bottom: 20px;
  box-shadow: var(--glass-shadow);
}

.filter-main {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.search-input {
  width: 100%;
}

.filter-options {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.filter-options .el-select,
.filter-options .el-date-picker {
  flex: 1;
  min-width: 150px;
}

/* 主要内容布局 */
.events-main {
  display: flex;
  gap: 24px;
}

.events-list {
  flex: 1;
  min-width: 0;
}

.events-sidebar {
  flex: 0 0 320px;
}

/* 侧边栏加载状态 */
.sidebar-loading {
  text-align: center;
  padding: 20px;
  color: var(--color-text-secondary);
  font-size: 14px;
}

.sidebar-loading i {
  margin-right: 8px;
}

/* 活动网格 */
.events-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

.event-card {
  background: var(--glass-bg-white);
  border-radius: 16px;
  overflow: hidden;
  box-shadow: var(--glass-shadow);
  transition: all 0.3s;
  cursor: pointer;
}

.event-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.1);
}

.event-image {
  position: relative;
  height: 180px;
  overflow: hidden;
}

.event-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.event-badge {
  position: absolute;
  top: 12px;
  left: 12px;
  padding: 4px 8px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  color: white;
}

.event-badge.concert { background: var(--color-warning); }
.event-badge.festival { background: var(--color-error); }
.event-badge.livehouse { background: var(--color-primary); }
.event-badge.salon { background: var(--color-success); }
.event-badge.competition { background: var(--color-text-disabled); }
.event-badge.sharing { background: var(--color-warning); }
.event-badge.free { background: var(--color-success); }

.event-status {
  position: absolute;
  top: 12px;
  right: 12px;
  padding: 4px 8px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  color: white;
}

.event-status.available { background: var(--color-success); }
.event-status.sold-out { background: var(--color-text-disabled); }
.event-status.cancelled { background: var(--color-error); }

.event-content {
  padding: 16px;
}

.event-title {
  margin: 0 0 8px 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
  line-height: 1.4;
}

.event-artist {
  margin: 0 0 12px 0;
  color: var(--color-text-secondary);
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.event-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 12px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.event-stats {
  display: flex;
  gap: 16px;
  margin-bottom: 12px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #a0aec0;
}

.event-price {
  display: flex;
  align-items: baseline;
  gap: 4px;
}

.price-from {
  font-size: 20px;
  font-weight: 700;
  color: #f56c6c;
}

.price-unit {
  color: #718096;
  font-size: 12px;
}

.free-tag {
  background: #67c23a;
  color: white;
  padding: 6px 12px;
  border-radius: 16px;
  font-size: 14px;
  font-weight: 600;
}

.event-actions {
  padding: 0 16px 16px;
  display: flex;
  gap: 8px;
}

.interest-btn {
  flex: 1;
}

/* 关注动画效果 */
.follow-animate {
  animation: followPulse 0.5s ease-in-out;
}

@keyframes followPulse {
  0% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.1);
  }
  100% {
    transform: scale(1);
  }
}

.detail-btn {
  flex: 1;
}

/* 空状态 */
.empty-events {
  background: white;
  border-radius: 16px;
  padding: 60px 20px;
  text-align: center;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.empty-icon {
  font-size: 64px;
  margin-bottom: 16px;
  color: #cbd5e0;
}

.empty-content h3 {
  margin: 0 0 8px 0;
  font-size: 18px;
  color: #4a5568;
}

.empty-content p {
  margin: 0 0 20px 0;
  color: #718096;
}

/* 分页 */
.pagination-container {
  margin-top: 30px;
  display: flex;
  justify-content: center;
}

.pagination {
  background: var(--glass-bg-white);
  padding: 16px;
  border-radius: 12px;
  box-shadow: var(--glass-shadow);
}

/* 侧边栏样式 */
.hot-events, .upcoming-events, .event-stats-sidebar {
  background: white;
  border-radius: 16px;
  padding: 20px;
  margin-bottom: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.section-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #1a202c;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

/* 热门活动 */
.hot-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.hot-item {
  display: flex;
  gap: 12px;
  cursor: pointer;
  padding: 8px;
  border-radius: 8px;
  transition: background-color 0.2s;
}

.hot-item:hover {
  background: #f8fafc;
}

.hot-img {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
}

.hot-info {
  flex: 1;
  min-width: 0;
}

.hot-info h4 {
  margin: 0 0 4px 0;
  font-size: 14px;
  font-weight: 600;
  color: #2d3748;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.hot-info p {
  margin: 0 0 6px 0;
  font-size: 12px;
  color: #718096;
}

.hot-meta {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #a0aec0;
}

.refresh-hot-btn {
  font-size: 12px;
  padding: 2px 8px;
}

.empty-hot-events {
  padding: 24px 12px;
  text-align: center;
  color: var(--color-text-secondary);
  font-size: 14px;
  background: var(--glass-bg-white);
  border-radius: 12px;
}

/* 即将开始 */
.upcoming-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.upcoming-item {
  display: flex;
  gap: 12px;
  cursor: pointer;
  padding: 8px;
  border-radius: 8px;
  transition: background-color 0.2s;
}

.upcoming-item:hover {
  background: #f8fafc;
}

.upcoming-date {
  width: 50px;
  height: 50px;
  background: #f0f7ff;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.date-day {
  font-size: 18px;
  font-weight: 700;
  color: #409eff;
  line-height: 1;
}

.date-month {
  font-size: 12px;
  color: #718096;
  line-height: 1;
}

.upcoming-info {
  flex: 1;
  min-width: 0;
}

.upcoming-info h4 {
  margin: 0 0 4px 0;
  font-size: 14px;
  font-weight: 600;
  color: #2d3748;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.upcoming-info p {
  margin: 0;
  font-size: 12px;
  color: #718096;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 活动类型统计 */
.stats-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stat-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  border-radius: 6px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.stat-item:hover {
  background: #f8fafc;
}

.stat-label {
  font-size: 14px;
  color: #4a5568;
}

.stat-count {
  background: #e2e8f0;
  color: #718096;
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 12px;
}

/* 活动详情对话框 */
.event-dialog .event-detail {
  max-height: 70vh;
  overflow-y: auto;
}

.detail-header {
  display: flex;
  gap: 24px;
  margin-bottom: 24px;
}

.detail-image {
  flex: 0 0 300px;
}

.detail-img {
  width: 100%;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.detail-info {
  flex: 1;
}

.detail-title {
  margin: 0 0 8px 0;
  font-size: 24px;
  color: #1a202c;
}

.detail-artist {
  margin: 0 0 20px 0;
  font-size: 16px;
  color: #718096;
  display: flex;
  align-items: center;
  gap: 6px;
}

.detail-meta {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-bottom: 24px;
}

.meta-item {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.meta-item i {
  color: #409eff;
  font-size: 18px;
  margin-top: 2px;
}

.meta-label {
  font-size: 14px;
  color: #718096;
  margin-bottom: 2px;
}

.meta-value {
  font-size: 16px;
  font-weight: 600;
  color: #1a202c;
}

.meta-subvalue {
  font-size: 14px;
  color: #718096;
}

.detail-actions {
  display: flex;
  gap: 12px;
}

/* 标签页内容 */
.tab-content {
  padding: 16px 0;
}

.tab-content h3 {
  margin: 0 0 12px 0;
  font-size: 18px;
  color: #1a202c;
  padding-bottom: 8px;
  border-bottom: 1px solid #f1f5f9;
}

.event-description {
  line-height: 1.6;
  color: #4a5568;
  margin-bottom: 20px;
}

.notice-list {
  padding-left: 20px;
  color: #4a5568;
}

.notice-list li {
  margin-bottom: 8px;
  line-height: 1.5;
}

/* 讨论区 */
.discussion-list {
  margin-bottom: 20px;
}

.comment-item {
  display: flex;
  gap: 12px;
  padding: 16px 0;
  border-bottom: 1px solid #f1f5f9;
}

.comment-item:last-child {
  border-bottom: none;
}

.comment-content {
  flex: 1;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.user-name {
  font-weight: 600;
  color: #2d3748;
}

.comment-time {
  font-size: 12px;
  color: #a0aec0;
}

.comment-text {
  margin: 0;
  line-height: 1.5;
  color: #4a5568;
}

.comment-input {
  margin-bottom: 12px;
}

.comment-actions {
  text-align: right;
}

/* 发布活动对话框 */
.cover-upload {
  margin-bottom: 12px;
}

.cover-preview {
  margin-top: 12px;
}

.cover-preview img {
  max-width: 200px;
  max-height: 200px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .events-main {
    flex-direction: column;
  }
  
  .events-sidebar {
    flex: none;
    width: 100%;
  }
  
  .events-grid {
    grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  }
}

@media (max-width: 768px) {
  .events-container {
    padding: 16px;
  }
  
  .events-navbar {
    flex-direction: column;
    gap: 16px;
    align-items: flex-start;
  }
  
  .filter-options {
    flex-direction: column;
  }
  
  .events-grid {
    grid-template-columns: 1fr;
  }
  
  .detail-header {
    flex-direction: column;
  }
  
  .detail-image {
    flex: none;
  }
  
  .detail-actions {
    flex-direction: column;
  }
}
</style>