<template>
  <div class="tickets-container">
    <!-- 优化的页面标题区域 -->
    <div class="page-header">
      <div class="header-content">
        <h1 class="page-title">演唱会票务</h1>
        <p class="page-subtitle">热门演唱会门票在线预订</p>
      </div>
    </div>

    <!-- 优化筛选栏布局 -->
    <div class="filter-section">
      <div class="filter-main">
        <!-- 左侧筛选按钮组 -->
        <div class="filter-group left-group">
          <el-radio-group v-model="currentFilter" size="small" class="filter-options" @change="handleFilterChange">
            <el-radio-button label="all">全部演出</el-radio-button>
            <el-radio-button label="upcoming">即将开始</el-radio-button>
            <el-radio-button label="hot">热门抢票</el-radio-button>
            <el-radio-button label="presale">预售专场</el-radio-button>
          </el-radio-group>
        </div>
        
        <!-- 右侧下拉筛选 -->
        <div class="filter-group right-group">
          <el-select v-model="cityFilter" placeholder="选择城市" size="small" class="filter-select" @change="handleFilterChange">
            <el-option label="全部城市" value=""></el-option>
            <el-option label="北京" value="北京"></el-option>
            <el-option label="上海" value="上海"></el-option>
            <el-option label="广州" value="广州"></el-option>
            <el-option label="深圳" value="深圳"></el-option>
          </el-select>

          <el-select v-model="sortBy" placeholder="默认排序" size="small" class="filter-select" @change="handleFilterChange">
            <el-option label="默认排序" value="default"></el-option>
            <el-option label="时间从近到远" value="eventDate,asc"></el-option>
            <el-option label="价格从低到高" value="price,asc"></el-option>
          </el-select>
        </div>
      </div>
      
      <!-- 筛选结果统计 -->
      <div class="filter-results">
        <div class="results-info">
          <span class="results-count" v-if="!loading">找到 <strong>{{ total }}</strong> 场演出</span>
          <span class="results-count" v-else>加载中...</span>
        </div>
        <div class="view-toggle">
          <el-button 
            size="mini" 
            :type="viewMode === 'grid' ? 'primary' : 'text'"
            @click="viewMode = 'grid'"
            icon="el-icon-s-grid"
            class="view-btn"
          >
            网格
          </el-button>
          <el-button 
            size="mini" 
            :type="viewMode === 'list' ? 'primary' : 'text'"
            @click="viewMode = 'list'"
            icon="el-icon-tickets"
            class="view-btn"
          >
            列表
          </el-button>
        </div>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-state">
      <i class="el-icon-loading"></i> 加载中...
    </div>

    <!-- 网格视图 -->
    <div class="events-grid" v-else-if="viewMode === 'grid' && events.length > 0">
      <div class="event-card" v-for="event in events" :key="event.id">
        <div class="card-image">
          <img :src="event.cover" alt="演唱会封面" class="cover-img">
          <div class="event-tags">
            <span v-if="event.isHot" class="tag hot-tag">热门</span>
            <span v-if="event.presale" class="tag presale-tag">预售</span>
            <span v-if="event.discount && event.discount !== 100" class="tag discount-tag">{{ event.discount }}折</span>
          </div>
          <div class="event-date">
            <div class="date-day">{{ event.dateDay }}</div>
            <div class="date-month">{{ event.dateMonth }}</div>
          </div>
        </div>
        
        <div class="card-content">
          <h3 class="event-title" @click="viewEventDetail(event)">{{ event.name }}</h3>
          <p class="event-artist">{{ event.artist }}</p>
          
          <div class="event-details">
            <div class="detail-item">
              <i class="el-icon-location detail-icon"></i>
              <span class="detail-text">{{ event.venue }}</span>
            </div>
            <div class="detail-item">
              <i class="el-icon-time detail-icon"></i>
              <span class="detail-text">{{ event.time }}</span>
            </div>
          </div>
          
          <div class="card-footer">
            <div class="event-price">
              <span class="price-from">¥{{ event.minPrice }}</span>
              <span class="price-unit">起</span>
            </div>
            
            <div class="action-buttons">
              <el-button 
                type="primary" 
                size="small" 
                class="cart-btn" 
                @click.stop="addToCart(event)"
                :disabled="event.soldOut"
              >
                {{ event.soldOut ? '已售罄' : '加入购物车' }}
              </el-button>
              <el-button 
                type="danger" 
                size="small" 
                class="buy-btn" 
                @click.stop="buyTicket(event)"
                :disabled="event.soldOut"
              >
                {{ event.soldOut ? '已售罄' : '立即购买' }}
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 列表视图 -->
    <div class="events-list" v-else-if="viewMode === 'list' && events.length > 0">
      <div class="list-event" v-for="event in events" :key="event.id">
        <div class="list-date">
          <div class="date-day">{{ event.dateDay }}</div>
          <div class="date-month">{{ event.dateMonth }}</div>
        </div>
        <div class="list-info">
          <h3 class="event-title" @click="viewEventDetail(event)">{{ event.name }}</h3>
          <p class="event-artist">{{ event.artist }} · {{ event.venue }}</p>
        </div>
        <div class="list-price">
          <span class="price-from">¥{{ event.minPrice }}</span>
          <span class="price-unit">起</span>
        </div>
        <div class="list-actions">
          <el-button 
            type="primary" 
            size="small" 
            @click.stop="addToCart(event)"
            :disabled="event.soldOut"
          >
            {{ event.soldOut ? '已售罄' : '加购物车' }}
          </el-button>
          <el-button 
            type="danger" 
            size="small" 
            @click.stop="buyTicket(event)"
            :disabled="event.soldOut"
          >
            {{ event.soldOut ? '已售罄' : '购票' }}
          </el-button>
        </div>
      </div>
    </div>
    
    <!-- 无结果状态 -->
    <div class="empty-state" v-else-if="!loading">
      <div class="empty-icon">
        <i class="el-icon-tickets"></i>
      </div>
      <h3 class="empty-title">暂无符合条件的演唱会</h3>
      <p class="empty-desc">尝试调整筛选条件或查看其他分类</p>
      <el-button type="primary" @click="resetFilters">重置筛选条件</el-button>
    </div>

    <!-- 分页控件 -->
    <div class="pagination-container" v-if="total > 0">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="pageSize"
        :current-page="currentPage"
        @current-change="handlePageChange"
      >
      </el-pagination>
    </div>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'TicketsView',
  data() {
    return {
      currentFilter: 'all',
      cityFilter: '',
      sortBy: 'default',
      currentPage: 1,
      pageSize: 8,
      viewMode: 'grid',
      events: [],
      total: 0,
      loading: false,
      hotEvents: [] // 缓存热门数据（用于hot模式下的前端过滤）
    };
  },
  watch: {
      currentFilter: 'resetAndFetch',
      cityFilter: 'resetAndFetch',
      sortBy: 'resetAndFetch'
    },
  created() {
    this.fetchEvents();
  },
  methods: {
    // 重置页码到第一页并获取数据
    resetAndFetch() {
      this.currentPage = 1;
      this.fetchEvents();
    },

    // 获取演出列表
    async fetchEvents() {
      this.loading = true;
      try {
        if (this.currentFilter === 'hot') {
          // 热门抢票：调用 /api/products/hot 获取所有热门商品
          const response = await axios.get('/api/products/hot');
          // 热门接口返回的是数组，不分页
          this.hotEvents = response.data
            .filter(item => item.category === 'ticket' || item.type === 'ticket' || item.type === 'TICKET')
            .map(this.transformEvent);
          // 应用城市和艺人过滤
          let filtered = this.filterLocal(this.hotEvents);
          // 排序
          filtered = this.sortLocal(filtered);
          // 手动分页
          this.total = filtered.length;
          const start = (this.currentPage - 1) * this.pageSize;
          const end = start + this.pageSize;
          this.events = filtered.slice(start, end);
        } else {
          // 其他情况：调用搜索接口
          let url = '/api/products/search';
          const params = {
            page: this.currentPage - 1,
            size: this.pageSize,
            sort: this.getSortParam(),
            // 修改点：将 type 参数值由小写 'ticket' 改为大写 'TICKET'，以匹配后端枚举 ProductType.TICKET
            type: 'TICKET' // 只搜索票务类型商品
          };

          if (this.cityFilter) {
            params.city = this.cityFilter;
          }

          const response = await axios.get(url, { params });
          const pageData = response.data; // PagedModel 结构，包含 content、totalElements 等
          let items = pageData.content
            .filter(item => item.category === 'ticket' || item.type === 'ticket' || item.type === 'TICKET')
            .map(this.transformEvent);

          // 前端额外过滤（针对 upcoming 和 presale）
          if (this.currentFilter === 'upcoming') {
            const now = new Date();
            items = items.filter(event => !event.soldOut && new Date(event.eventDate) > now);
          } else if (this.currentFilter === 'presale') {
            items = items.filter(event => event.presale);
          }

          // 排序
          items = this.sortLocal(items);

          // 分页
          this.total = items.length;
          const start = (this.currentPage - 1) * this.pageSize;
          const end = start + this.pageSize;
          this.events = items.slice(start, end);
        }
      } catch (error) {
        console.error('获取演出列表失败', error);
        this.$message.error('加载失败，请稍后重试');
        this.events = [];
        this.total = 0;
      } finally {
        this.loading = false;
      }
    },

    // 将后端返回的 ProductDTO 转换为前端需要的格式
    transformEvent(item) {
      // 确保只处理票务类型的商品
      if (!item || (item.category !== 'ticket' && item.type !== 'ticket' && item.type !== 'TICKET')) {
        return null;
      }
      
      const eventDate = item.eventDate ? new Date(item.eventDate) : null;
      return {
        id: item.id,
        name: item.name,
        artist: item.artist,
        cover: item.cover,
        venue: item.venue,
        time: eventDate ? this.formatTime(eventDate) : '',
        eventDate: item.eventDate,
        dateDay: eventDate ? eventDate.getDate().toString().padStart(2, '0') : '',
        dateMonth: eventDate ? (eventDate.getMonth() + 1) + '月' : '',
        city: item.city,
        minPrice: item.price,
        maxPrice: item.maxPrice,
        isHot: item.isHot,
        presale: item.presale,
        discount: item.discount,
        soldOut: item.stock <= 0,
        stock: item.stock,
        sales: item.sales
      };
    },

    // 格式化时间为 "YYYY-MM-DD HH:mm"
    formatTime(date) {
      const year = date.getFullYear();
      const month = (date.getMonth() + 1).toString().padStart(2, '0');
      const day = date.getDate().toString().padStart(2, '0');
      const hours = date.getHours().toString().padStart(2, '0');
      const minutes = date.getMinutes().toString().padStart(2, '0');
      return `${year}-${month}-${day} ${hours}:${minutes}`;
    },

    // 获取排序参数字符串
    getSortParam() {
      if (this.sortBy === 'default') {
        return 'sales,desc';
      }
      return this.sortBy; // 例如 "eventDate,asc" 或 "price,asc"
    },

    // 前端过滤（用于 hot 模式）
    filterLocal(events) {
      let filtered = events;
      if (this.cityFilter) {
        filtered = filtered.filter(e => e.city === this.cityFilter);
      }
      return filtered;
    },

    // 前端排序
    sortLocal(events) {
      const sorted = [...events];
      if (this.sortBy === 'default') {
        sorted.sort((a, b) => b.sales - a.sales);
      } else if (this.sortBy === 'eventDate,asc') {
        sorted.sort((a, b) => new Date(a.eventDate) - new Date(b.eventDate));
      } else if (this.sortBy === 'price,asc') {
        sorted.sort((a, b) => a.minPrice - b.minPrice);
      }
      return sorted;
    },

    handlePageChange(page) {
      this.currentPage = page;
      this.fetchEvents();
      window.scrollTo({ top: 0, behavior: 'smooth' });
    },

    handleFilterChange() {
      this.resetAndFetch();
    },

    viewEventDetail(event) {
      this.$router.push({ name: 'TicketDetail', params: { id: event.id } });
    },

    addToCart(event) {
      if (event.soldOut) {
        this.$message.warning(`${event.name} 已售罄，请关注其他场次`);
        return;
      }
      // 创建购物车项，包含默认座位信息
      const cartItem = {
        id: `ticket_${event.id}_${Date.now()}`,
        type: 'ticket',
        name: event.name,
        cover: event.cover,
        price: event.minPrice,
        quantity: 1,
        eventId: event.id,
        artist: event.artist,
        venue: event.venue,
        time: event.time,
        seat: {
          area: '待选择',
          row: '待选择',
          number: '待选择',
          price: event.minPrice
        }
      };
      let cartItems = JSON.parse(localStorage.getItem('cartItems') || '[]');
      cartItems.push(cartItem);
      localStorage.setItem('cartItems', JSON.stringify(cartItems));
      this.$message.success('已添加到购物车，请在购物车中选择具体座位');
    },

    buyTicket(event) {
      if (event.soldOut) {
        this.$message.warning(`${event.name} 已售罄，请关注其他场次`);
        return;
      }
      this.viewEventDetail(event);
    },

    resetFilters() {
      this.currentFilter = 'all';
      this.cityFilter = '';
      this.sortBy = 'default';
      this.currentPage = 1;
      this.fetchEvents();
    }
  }
};
</script>

<style scoped>
/* 全局样式变量 */
:root {
  --primary-color: #409eff;
  --success-color: #67c23a;
  --warning-color: #e6a23c;
  --danger-color: #f56c6c;
  --info-color: #909399;
  --text-color: #303133;
  --text-color-secondary: #606266;
  --text-color-light: #909399;
  --border-color: #ebeef5;
  --bg-color: #f5f7fa;
  --card-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.08);
  --card-shadow-hover: 0 8px 24px 0 rgba(0, 0, 0, 0.12);
  --border-radius: 12px;
  --transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.tickets-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
  min-height: 80vh;
  background: var(--bg-color);
}

/* 页面标题区域 */
.page-header {
  margin-bottom: 32px;
  padding: 0;
}

.header-content {
  text-align: left;
  padding: 24px 0;
  border-bottom: 1px solid var(--border-color);
  margin-bottom: 24px;
}

.page-title {
  font-size: 28px;
  color: var(--text-color);
  margin-bottom: 8px;
  font-weight: 700;
  letter-spacing: -0.5px;
}

.page-subtitle {
  font-size: 16px;
  color: var(--text-color-secondary);
  line-height: 1.5;
  margin: 0;
}

/* 筛选区域 */
.filter-section {
  margin-bottom: 32px;
  background: #fff;
  border-radius: var(--border-radius);
  padding: 20px;
  box-shadow: var(--card-shadow);
  transition: var(--transition);
}

.filter-section:hover {
  box-shadow: var(--card-shadow-hover);
}

.filter-main {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  gap: 20px;
  flex-wrap: wrap;
}

.filter-group {
  display: flex;
  gap: 12px;
  align-items: center;
}

.right-group {
  justify-content: flex-end;
  flex-wrap: wrap;
}

.filter-select {
  width: 140px;
  border-radius: 8px;
  transition: var(--transition);
  border-color: var(--border-color);
}

.filter-select:hover {
  border-color: var(--primary-color);
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.1);
}

.filter-results {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-top: 1px solid var(--border-color);
  flex-wrap: wrap;
  gap: 12px;
  background: #f8f9fa;
  border-radius: 8px;
  margin-top: 8px;
}

.results-info {
  display: flex;
  align-items: center;
}

.results-count {
  font-size: 14px;
  color: var(--text-color-secondary);
  font-weight: 500;
}

.results-count strong {
  color: var(--primary-color);
  font-weight: 700;
  margin: 0 4px;
}

.view-toggle {
  display: flex;
  gap: 4px;
  background: #fff;
  padding: 4px;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.view-btn {
  border-radius: 6px;
  transition: var(--transition);
  padding: 6px 12px;
  font-size: 13px;
}

.view-btn:hover {
  background: rgba(64, 158, 255, 0.1);
  transform: translateY(-1px);
}

.view-btn.is-primary {
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
}

/* 响应式调整 */
@media (max-width: 768px) {
  .filter-section {
    padding: 16px;
  }
  
  .filter-main {
    flex-direction: column;
    align-items: stretch;
    gap: 16px;
  }
  
  .filter-group {
    justify-content: flex-start;
    flex-wrap: wrap;
  }
  
  .filter-select {
    width: 130px;
  }
  
  .filter-results {
    flex-direction: column;
    align-items: stretch;
    text-align: center;
  }
  
  .view-toggle {
    justify-content: center;
  }
}

/* 网格视图 */
.events-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 24px;
  margin-bottom: 48px;
}

.event-card {
  background: #fff;
  border-radius: var(--border-radius);
  overflow: hidden;
  box-shadow: var(--card-shadow);
  transition: var(--transition);
  cursor: default;
  position: relative;
  transform-origin: center;
}

.event-card:hover {
  transform: translateY(-8px) scale(1.02);
  box-shadow: var(--card-shadow-hover);
}

.card-image {
  position: relative;
  width: 100%;
  height: 180px;
  overflow: hidden;
  border-radius: var(--border-radius) var(--border-radius) 0 0;
}

.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.event-card:hover .cover-img {
  transform: scale(1.08);
}

.event-tags {
  position: absolute;
  top: 12px;
  left: 12px;
  display: flex;
  gap: 8px;
  z-index: 2;
}

.tag {
  padding: 4px 12px;
  border-radius: 16px;
  font-size: 12px;
  font-weight: 600;
  color: white;
  backdrop-filter: blur(4px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
  transition: var(--transition);
}

.hot-tag {
  background: linear-gradient(135deg, #ff6b6b, #ee5a6f);
}

.presale-tag {
  background: linear-gradient(135deg, #4ecdc4, #45b7d1);
}

.discount-tag {
  background: linear-gradient(135deg, #f9ca24, #f6e58d);
  color: #333;
}

.event-date {
  position: absolute;
  top: 12px;
  right: 12px;
  background: rgba(0, 0, 0, 0.8);
  color: white;
  padding: 8px 12px;
  border-radius: 8px;
  text-align: center;
  backdrop-filter: blur(4px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
  transition: var(--transition);
}

.event-date:hover {
  background: rgba(0, 0, 0, 0.9);
  transform: scale(1.05);
}

.date-day {
  font-size: 16px;
  font-weight: bold;
  line-height: 1;
}

.date-month {
  font-size: 12px;
  opacity: 0.9;
  margin-top: 2px;
}

.card-content {
  padding: 20px;
}

.event-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-color);
  margin-bottom: 8px;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  cursor: pointer;
  transition: var(--transition);
}

.event-title:hover {
  color: var(--primary-color);
  text-decoration: underline;
  text-decoration-thickness: 2px;
  text-decoration-color: rgba(64, 158, 255, 0.3);
}

.event-artist {
  color: var(--text-color-secondary);
  font-size: 14px;
  margin-bottom: 16px;
  font-weight: 500;
}

.event-details {
  margin-bottom: 20px;
}

.detail-item {
  display: flex;
  align-items: center;
  margin-bottom: 6px;
  font-size: 13px;
  color: var(--text-color-light);
  transition: var(--transition);
}

.detail-item:hover {
  color: var(--text-color-secondary);
}

.detail-icon {
  margin-right: 8px;
  color: var(--primary-color);
  font-size: 14px;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 16px;
  border-top: 1px solid var(--border-color);
}

.event-price {
  display: flex;
  align-items: baseline;
}

.price-from {
  font-size: 22px;
  font-weight: bold;
  color: var(--danger-color);
  transition: var(--transition);
}

.event-card:hover .price-from {
  transform: scale(1.05);
}

.price-unit {
  font-size: 14px;
  color: var(--text-color-light);
  margin-left: 4px;
}

.action-buttons {
  display: flex;
  gap: 10px;
}

.cart-btn, .buy-btn {
  font-weight: 600;
  border-radius: 8px;
  transition: var(--transition);
  padding: 8px 16px;
  font-size: 14px;
}

.cart-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.3);
}

.buy-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(245, 108, 108, 0.3);
}

/* 列表视图 */
.events-list {
  margin-bottom: 48px;
}

.list-event {
  display: flex;
  align-items: center;
  padding: 24px;
  background: #fff;
  border-radius: var(--border-radius);
  margin-bottom: 16px;
  box-shadow: var(--card-shadow);
  transition: var(--transition);
  position: relative;
  overflow: hidden;
}

.list-event::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  height: 100%;
  width: 4px;
  background: linear-gradient(135deg, var(--primary-color), #667eea);
  opacity: 0;
  transition: var(--transition);
}

.list-event:hover {
  box-shadow: var(--card-shadow-hover);
  transform: translateX(8px);
}

.list-event:hover::before {
  opacity: 1;
}

.list-date {
  text-align: center;
  min-width: 72px;
  padding-right: 20px;
  border-right: 1px solid var(--border-color);
}

.list-date .date-day {
  font-size: 24px;
  font-weight: bold;
  color: var(--danger-color);
  line-height: 1;
}

.list-date .date-month {
  font-size: 14px;
  color: var(--text-color-secondary);
  margin-top: 4px;
}

.list-info {
  flex: 1;
  padding: 0 20px;
}

.list-info .event-title {
  font-size: 18px;
  margin-bottom: 8px;
  cursor: pointer;
  font-weight: 600;
}

.list-info .event-title:hover {
  color: var(--primary-color);
  text-decoration: underline;
}

.list-info .event-artist {
  font-size: 14px;
  color: var(--text-color-secondary);
  margin-bottom: 0;
}

.list-price {
  padding: 0 20px;
  text-align: center;
  min-width: 120px;
}

.list-price .price-from {
  font-size: 24px;
}

.list-actions {
  display: flex;
  gap: 10px;
  min-width: 180px;
  justify-content: flex-end;
}

.list-actions .el-button {
  border-radius: 8px;
  transition: var(--transition);
}

.list-actions .el-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

/* 空状态 */
.empty-state {
  text-align: center;
  padding: 80px 24px;
  color: var(--text-color-light);
  background: #fff;
  border-radius: var(--border-radius);
  box-shadow: var(--card-shadow);
  margin-bottom: 48px;
}

.empty-icon {
  font-size: 100px;
  margin-bottom: 24px;
  color: rgba(144, 147, 153, 0.2);
  transition: var(--transition);
}

.empty-state:hover .empty-icon {
  transform: scale(1.05) rotate(5deg);
}

.empty-title {
  font-size: 20px;
  margin-bottom: 12px;
  color: var(--text-color-secondary);
  font-weight: 600;
}

.empty-desc {
  font-size: 16px;
  margin-bottom: 32px;
  line-height: 1.5;
}

.empty-state .el-button {
  border-radius: 8px;
  padding: 10px 24px;
  font-size: 16px;
  font-weight: 600;
  transition: var(--transition);
}

.empty-state .el-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.3);
}

/* 加载状态 */
.loading-state {
  text-align: center;
  padding: 80px;
  color: var(--text-color-light);
  font-size: 16px;
  background: #fff;
  border-radius: var(--border-radius);
  box-shadow: var(--card-shadow);
  margin-bottom: 48px;
}

.loading-state i {
  margin-right: 12px;
  font-size: 24px;
  animation: spin 1.5s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

/* 分页控件 */
.pagination-container {
  display: flex;
  justify-content: center;
  margin-top: 48px;
  margin-bottom: 24px;
}

.pagination-container .el-pagination {
  background: #fff;
  padding: 16px 24px;
  border-radius: var(--border-radius);
  box-shadow: var(--card-shadow);
}

.pagination-container .el-pagination__item {
  border-radius: 6px;
  transition: var(--transition);
}

.pagination-container .el-pagination__item:hover {
  transform: translateY(-2px);
}

.pagination-container .el-pagination__item.active {
  background: var(--primary-color);
  border-color: var(--primary-color);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.3);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .tickets-container {
    padding: 16px;
  }
  
  .page-title {
    font-size: 24px;
  }
  
  .filter-section {
    padding: 16px;
  }
  
  .filter-main {
    flex-direction: column;
    align-items: stretch;
    gap: 16px;
  }
  
  .filter-group {
    justify-content: flex-start;
    flex-wrap: wrap;
  }
  
  .filter-select {
    width: 140px;
  }
  
  .events-grid {
    grid-template-columns: 1fr;
    gap: 16px;
  }
  
  .event-card {
    margin-bottom: 16px;
  }
  
  .card-image {
    height: 160px;
  }
  
  .card-content {
    padding: 16px;
  }
  
  .list-event {
    flex-direction: column;
    align-items: flex-start;
    padding: 20px;
  }
  
  .list-date {
    border-right: none;
    border-bottom: 1px solid var(--border-color);
    padding-right: 0;
    padding-bottom: 16px;
    margin-bottom: 16px;
    width: 100%;
    text-align: left;
  }
  
  .list-info {
    padding: 0 0 16px 0;
  }
  
  .list-price {
    padding: 0 0 16px 0;
    text-align: left;
  }
  
  .list-actions {
    width: 100%;
    justify-content: flex-start;
  }
  
  .action-buttons {
    flex-direction: column;
    width: 100%;
  }
  
  .cart-btn, .buy-btn {
    width: 100%;
    margin-bottom: 8px;
  }
  
  .empty-state {
    padding: 60px 16px;
  }
  
  .loading-state {
    padding: 60px 16px;
  }
}
</style>