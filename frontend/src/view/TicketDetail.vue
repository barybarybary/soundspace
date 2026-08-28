<template>
  <div class="ticket-detail">
    <!-- 顶部导航 -->
    <div class="detail-nav">
      <el-button icon="el-icon-arrow-left" @click="$router.back()">返回</el-button>
    </div>

    <div class="detail-content" v-if="event">
      <!-- 演出信息头部 -->
      <div class="event-header">
        <div class="event-cover">
          <img :src="event.cover" alt="演出封面">
        </div>
        <div class="event-info">
          <h1 class="event-title">{{ event.name }}</h1>
          <p class="event-artist">{{ event.artist }}</p>
          <div class="event-meta">
            <div class="meta-item">
              <i class="el-icon-location"></i>
              <span>{{ event.venue }}</span>
            </div>
            <div class="meta-item">
              <i class="el-icon-time"></i>
              <span>{{ event.time }}</span>
            </div>
          </div>
          <div class="price-range">
            <span class="price-from">¥{{ event.minPrice }}</span>
            <span class="price-to" v-if="event.maxPrice !== event.minPrice"> - ¥{{ event.maxPrice }}</span>
            <span class="price-unit">起</span>
          </div>
        </div>
      </div>

      <!-- 座位选择区域 -->
      <div class="seat-selection">
        <h2 class="section-title">选择座位</h2>
        
        <!-- 场馆示意图 -->
        <div class="venue-map">
          <div class="stage">舞台</div>
          <div class="seats-layout">
            <!-- 内场区域 -->
            <div class="seat-area inner-field">
              <h3>内场</h3>
              <div class="seat-rows">
                <div class="seat-row" v-for="row in innerFieldRows" :key="'inner-' + row">
                  <div 
                    class="seat" 
                    v-for="seat in 10" 
                    :key="'inner-' + row + '-' + seat"
                    :class="getSeatClass('inner', row, seat)"
                    @click="selectSeat('inner', row, seat)"
                  >
                    {{ row }}{{ seat }}
                  </div>
                </div>
              </div>
            </div>
            
            <!-- 看台区域 -->
            <div class="seat-area stands">
              <h3>看台</h3>
              <div class="stand-sections">
                <div class="stand-section" v-for="section in ['A', 'B', 'C', 'D']" :key="section">
                  <h4>{{ section }}区</h4>
                  <div class="seat-rows">
                    <div class="seat-row" v-for="row in standRows" :key="'stand-' + section + '-' + row">
                      <div 
                        class="seat" 
                        v-for="seat in 8" 
                        :key="'stand-' + section + '-' + row + '-' + seat"
                        :class="getSeatClass('stand', section + row, seat)"
                        @click="selectSeat('stand', section + row, seat)"
                      >
                        {{ section }}{{ row }}{{ seat }}
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 座位信息 -->
        <div class="seat-info" v-if="selectedSeat">
          <h3>已选座位</h3>
          <div class="selected-seat">
            <span class="seat-location">{{ selectedSeat.area }}区 {{ selectedSeat.row }}排{{ selectedSeat.number }}座</span>
            <span class="seat-price">¥{{ selectedSeat.price }}</span>
          </div>
          <div class="action-buttons">
            <el-button type="primary" size="large" @click="addToCart" class="cart-btn">
              加入购物车
            </el-button>
            <el-button type="danger" size="large" @click="confirmOrder" class="buy-btn">
              立即购买
            </el-button>
          </div>
        </div>
      </div>

      <!-- 演出详情 -->
      <div class="event-details">
        <h2 class="section-title">演出详情</h2>
        <div class="detail-content">
          <p>{{ event.description || '欢迎来到精彩演出！这将是一个难忘的音乐之夜。' }}</p>
          <h3>注意事项：</h3>
          <ul>
            <li>请提前30分钟入场</li>
            <li>禁止携带专业摄像设备</li>
            <li>演出期间请将手机调至静音</li>
          </ul>
        </div>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-else class="loading-state">
      <i class="el-icon-loading"></i> 加载中...
    </div>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'TicketDetail',
  data() {
    return {
      event: null,
      selectedSeat: null,
      innerFieldRows: ['A', 'B', 'C', 'D'],
      standRows: [1, 2, 3, 4],
      soldSeats: new Set(['inner-A-1', 'stand-A1-1', 'stand-B2-3']), // 模拟已售座位
      fromCart: false,
      cartIndex: null
    };
  },
  computed: {
    eventId() {
      return this.$route.params.id;
    }
  },
  created() {
    this.fetchEventDetail();
    // 检查是否从购物车跳转过来选择座位
    if (this.$route.query.fromCart) {
      this.fromCart = true;
      this.cartIndex = parseInt(this.$route.query.cartIndex);
      this.$message.info('请选择座位，选择后将更新购物车中的座位信息');
    }
  },
  methods: {
    async fetchEventDetail() {
      try {
        const response = await axios.get(`/api/products/${this.eventId}`);
        const data = response.data; // ProductDTO
        this.event = this.transformEvent(data);
      } catch (error) {
        console.error('获取演出详情失败', error);
        this.$message.error('加载失败，请稍后重试');
      }
    },

    // 转换后端数据
    transformEvent(item) {
      const eventDate = item.eventDate ? new Date(item.eventDate) : null;
      return {
        id: item.id,
        name: item.name,
        artist: item.artist,
        cover: item.cover,
        venue: item.venue,
        time: eventDate ? this.formatTime(eventDate) : '',
        minPrice: item.price,
        maxPrice: item.maxPrice,
        description: item.description,
        stock: item.stock,
        soldOut: item.stock <= 0
      };
    },

    formatTime(date) {
      const year = date.getFullYear();
      const month = (date.getMonth() + 1).toString().padStart(2, '0');
      const day = date.getDate().toString().padStart(2, '0');
      const hours = date.getHours().toString().padStart(2, '0');
      const minutes = date.getMinutes().toString().padStart(2, '0');
      return `${year}-${month}-${day} ${hours}:${minutes}`;
    },

    getSeatClass(area, row, number) {
      const seatId = `${area}-${row}-${number}`;
      if (this.soldSeats.has(seatId)) {
        return 'seat-sold';
      }
      if (this.selectedSeat && this.selectedSeat.id === seatId) {
        return 'seat-selected';
      }
      return '';
    },

    selectSeat(area, row, number) {
      const seatId = `${area}-${row}-${number}`;
      
      if (this.soldSeats.has(seatId)) {
        this.$message.warning('该座位已售出');
        return;
      }

      // 计算座位价格
      let price = this.calculateSeatPrice(area, row);
      
      this.selectedSeat = {
        id: seatId,
        area: area === 'inner' ? '内场' : '看台',
        row: row,
        number: number,
        price: price
      };

      // 如果是从购物车跳转过来的，更新购物车中的座位信息
      if (this.fromCart) {
        this.updateCartSeat();
      }
    },

    // 更新购物车座位信息
    updateCartSeat() {
      if (this.cartIndex !== null) {
        let cartItems = JSON.parse(localStorage.getItem('cartItems') || '[]');
        if (cartItems[this.cartIndex]) {
          cartItems[this.cartIndex].seat = this.selectedSeat;
          cartItems[this.cartIndex].price = this.selectedSeat.price;
          localStorage.setItem('cartItems', JSON.stringify(cartItems));
          this.$message.success('座位选择已更新到购物车');
        }
      }
    },

    calculateSeatPrice(area, row) {
      if (!this.event) return 0;
      
      // 内场价格使用最高票价
      if (area === 'inner') {
        const basePrice = this.event.maxPrice || this.event.minPrice * 2;
        const rowIndex = this.innerFieldRows.indexOf(row);
        return basePrice - (rowIndex * 200);
      } else {
        // 看台区域价格：A > B > C > D，覆盖整个价格区间
        const section = row.charAt(0);
        const priceRange = (this.event.maxPrice || this.event.minPrice * 2) - this.event.minPrice;
        const priceSteps = {
          'A': this.event.minPrice + priceRange * 0.75,
          'B': this.event.minPrice + priceRange * 0.5,
          'C': this.event.minPrice + priceRange * 0.25,
          'D': this.event.minPrice
        };
        return priceSteps[section] || this.event.minPrice;
      }
    },

    addToCart() {
      if (!this.selectedSeat) {
        this.$message.warning('请先选择座位');
        return;
      }

      // 修改点：增加 productId 字段
      const cartItem = {
        id: `ticket_${this.event.id}_${this.selectedSeat.id}`,
        productId: this.event.id,          // ✅ 新增：商品数字ID
        type: 'ticket',
        name: this.event.name,
        cover: this.event.cover,
        price: this.selectedSeat.price,
        quantity: 1,
        eventId: this.event.id,
        artist: this.event.artist,
        venue: this.event.venue,
        time: this.event.time,
        seat: this.selectedSeat
      };

      let cartItems = JSON.parse(localStorage.getItem('cartItems') || '[]');
      cartItems.push(cartItem);
      localStorage.setItem('cartItems', JSON.stringify(cartItems));

      this.$message.success('已添加到购物车');
      
      // 如果是从购物车跳转过来的，返回购物车页面
      if (this.fromCart) {
        this.$router.push({ name: 'Cart' });
      }
    },

    confirmOrder() {
      if (!this.selectedSeat) {
        this.$message.warning('请先选择座位');
        return;
      }

      // 修改点：增加 productId 字段
      const orderData = {
        source: 'buyNow',
        type: 'single',
        items: [{
          id: `ticket_${this.event.id}_${this.selectedSeat.id}`,
          productId: this.event.id,          // ✅ 新增：商品数字ID
          name: this.event.name,
          cover: this.event.cover,
          price: this.selectedSeat.price,
          quantity: 1,
          eventId: this.event.id,
          artist: this.event.artist,
          venue: this.event.venue,
          time: this.event.time,
          seat: this.selectedSeat
        }],
        totalPrice: this.selectedSeat.price
      };

      // 保存订单数据到sessionStorage
      sessionStorage.setItem('buyNowData', JSON.stringify(orderData));
      
      // 跳转到支付页面
      this.$router.push({ name: 'Payment' });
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

.ticket-detail {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
  min-height: 100vh;
  background: var(--bg-color);
}

.detail-nav {
  margin-bottom: 24px;
  background: #fff;
  padding: 16px 24px;
  border-radius: var(--border-radius);
  box-shadow: var(--card-shadow);
}

.detail-nav .el-button {
  border-radius: 8px;
  transition: var(--transition);
}

.detail-nav .el-button:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.3);
}

/* 演出头部 */
.event-header {
  display: flex;
  gap: 32px;
  margin-bottom: 40px;
  background: #fff;
  padding: 32px;
  border-radius: var(--border-radius);
  box-shadow: var(--card-shadow);
  transition: var(--transition);
}

.event-header:hover {
  box-shadow: var(--card-shadow-hover);
  transform: translateY(-4px);
}

.event-cover {
  flex-shrink: 0;
  width: 320px;
  height: 220px;
  border-radius: var(--border-radius);
  overflow: hidden;
  position: relative;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
}

.event-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.event-cover:hover img {
  transform: scale(1.08);
}

.event-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.event-title {
  font-size: 32px;
  font-weight: 700;
  color: var(--text-color);
  margin-bottom: 12px;
  line-height: 1.3;
  letter-spacing: -0.5px;
  background: linear-gradient(135deg, var(--primary-color), #667eea);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.event-artist {
  font-size: 20px;
  color: var(--text-color-secondary);
  margin-bottom: 24px;
  font-weight: 500;
}

.event-meta {
  margin-bottom: 32px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.meta-item {
  display: flex;
  align-items: center;
  font-size: 16px;
  color: var(--text-color-secondary);
  transition: var(--transition);
}

.meta-item:hover {
  color: var(--text-color);
  transform: translateX(4px);
}

.meta-item i {
  margin-right: 12px;
  color: var(--primary-color);
  font-size: 18px;
}

.price-range {
  margin-top: 24px;
  padding-top: 24px;
  border-top: 1px solid var(--border-color);
}

.price-from {
  font-size: 32px;
  font-weight: 700;
  color: var(--danger-color);
  transition: var(--transition);
}

.price-from:hover {
  transform: scale(1.05);
}

.price-to {
  font-size: 24px;
  color: var(--danger-color);
  margin-left: 8px;
}

.price-unit {
  font-size: 16px;
  color: var(--text-color-light);
  margin-left: 6px;
}

/* 座位选择 */
.seat-selection {
  background: #fff;
  padding: 32px;
  border-radius: var(--border-radius);
  margin-bottom: 40px;
  box-shadow: var(--card-shadow);
  transition: var(--transition);
}

.seat-selection:hover {
  box-shadow: var(--card-shadow-hover);
}

.section-title {
  font-size: 24px;
  font-weight: 600;
  color: var(--text-color);
  margin-bottom: 32px;
  padding-bottom: 20px;
  border-bottom: 2px solid var(--border-color);
  position: relative;
}

.section-title::after {
  content: '';
  position: absolute;
  bottom: -2px;
  left: 0;
  width: 80px;
  height: 2px;
  background: linear-gradient(135deg, var(--primary-color), #667eea);
  border-radius: 2px;
}

/* 场馆地图 */
.venue-map {
  margin-bottom: 40px;
}

.stage {
  text-align: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 24px;
  border-radius: var(--border-radius);
  margin-bottom: 40px;
  font-weight: bold;
  font-size: 20px;
  box-shadow: 0 8px 24px rgba(102, 126, 234, 0.3);
  transition: var(--transition);
}

.stage:hover {
  transform: scale(1.02);
  box-shadow: 0 12px 32px rgba(102, 126, 234, 0.4);
}

.seats-layout {
  display: flex;
  flex-direction: column;
  gap: 48px;
}

.seat-area h3 {
  color: var(--text-color);
  margin-bottom: 20px;
  font-size: 18px;
  font-weight: 600;
  text-align: center;
}

.seat-rows {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.seat-row {
  display: flex;
  justify-content: center;
  gap: 8px;
}

.seat {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #e8f4fd;
  border: 2px solid #bae7ff;
  border-radius: 8px;
  cursor: pointer;
  font-size: 12px;
  font-weight: 600;
  transition: var(--transition);
  position: relative;
  overflow: hidden;
}

.seat::before {
  content: '';
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.4), transparent);
  transition: left 0.5s ease;
}

.seat:hover::before {
  left: 100%;
}

.seat:hover {
  background: #bae7ff;
  transform: scale(1.1);
  box-shadow: 0 4px 12px rgba(186, 231, 255, 0.6);
}

.seat-sold {
  background: #f5f5f5;
  border-color: #d9d9d9;
  color: #999;
  cursor: not-allowed;
}

.seat-sold:hover {
  background: #f5f5f5;
  transform: none;
  box-shadow: none;
}

.seat-sold::before {
  display: none;
}

.seat-selected {
  background: linear-gradient(135deg, var(--success-color), #52c41a);
  border-color: #389e0d;
  color: white;
  box-shadow: 0 4px 12px rgba(82, 196, 26, 0.4);
}

.seat-selected:hover {
  background: linear-gradient(135deg, #52c41a, #389e0d);
  box-shadow: 0 6px 16px rgba(82, 196, 26, 0.5);
}

/* 看台区域 */
.stand-sections {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 40px;
}

.stand-section {
  background: #f8f9fa;
  padding: 24px;
  border-radius: var(--border-radius);
  transition: var(--transition);
}

.stand-section:hover {
  transform: translateY(-4px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.stand-section h4 {
  color: var(--text-color-secondary);
  margin-bottom: 16px;
  text-align: center;
  font-size: 16px;
  font-weight: 600;
}

/* 座位信息 */
.seat-info {
  background: #f8f9fa;
  padding: 32px;
  border-radius: var(--border-radius);
  border-left: 4px solid var(--primary-color);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  transition: var(--transition);
}

.seat-info:hover {
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  transform: translateY(-4px);
}

.seat-info h3 {
  color: var(--text-color);
  margin-bottom: 24px;
  font-size: 18px;
  font-weight: 600;
}

.selected-seat {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding: 20px;
  background: white;
  border-radius: var(--border-radius);
  border: 1px solid var(--border-color);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  transition: var(--transition);
}

.selected-seat:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
}

.seat-location {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-color);
}

.seat-price {
  font-size: 24px;
  font-weight: 700;
  color: var(--danger-color);
  transition: var(--transition);
}

.seat-price:hover {
  transform: scale(1.05);
}

.action-buttons {
  display: flex;
  gap: 16px;
}

.cart-btn, .buy-btn {
  flex: 1;
  height: 56px;
  font-size: 18px;
  font-weight: 600;
  border-radius: 8px;
  transition: var(--transition);
  position: relative;
  overflow: hidden;
}

.cart-btn::before, .buy-btn::before {
  content: '';
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.3), transparent);
  transition: left 0.5s ease;
}

.cart-btn:hover::before, .buy-btn:hover::before {
  left: 100%;
}

.cart-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(64, 158, 255, 0.4);
}

.buy-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(245, 108, 108, 0.4);
}

/* 演出详情 */
.event-details {
  background: #fff;
  padding: 32px;
  border-radius: var(--border-radius);
  box-shadow: var(--card-shadow);
  transition: var(--transition);
}

.event-details:hover {
  box-shadow: var(--card-shadow-hover);
  transform: translateY(-4px);
}

.detail-content {
  line-height: 1.8;
  color: var(--text-color-secondary);
  font-size: 16px;
}

.detail-content h3 {
  color: var(--text-color);
  margin: 24px 0 16px 0;
  font-size: 18px;
  font-weight: 600;
}

.detail-content ul {
  padding-left: 24px;
  margin-bottom: 24px;
}

.detail-content li {
  margin-bottom: 12px;
  position: relative;
  padding-left: 8px;
}

.detail-content li::before {
  content: '•';
  position: absolute;
  left: -12px;
  color: var(--primary-color);
  font-weight: bold;
}

/* 加载状态 */
.loading-state {
  text-align: center;
  padding: 120px;
  color: var(--text-color-light);
  font-size: 18px;
  background: #fff;
  border-radius: var(--border-radius);
  box-shadow: var(--card-shadow);
  margin-bottom: 40px;
}

.loading-state i {
  margin-right: 16px;
  font-size: 32px;
  animation: spin 1.5s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

/* 响应式设计 */
@media (max-width: 768px) {
  .ticket-detail {
    padding: 16px;
  }
  
  .event-header {
    flex-direction: column;
    padding: 24px;
    gap: 24px;
  }
  
  .event-cover {
    width: 100%;
    height: 200px;
  }
  
  .event-title {
    font-size: 24px;
  }
  
  .event-artist {
    font-size: 16px;
  }
  
  .seat-selection {
    padding: 24px;
  }
  
  .stand-sections {
    grid-template-columns: 1fr;
    gap: 24px;
  }
  
  .action-buttons {
    flex-direction: column;
    gap: 12px;
  }
  
  .seat {
    width: 32px;
    height: 32px;
    font-size: 10px;
  }
  
  .event-details {
    padding: 24px;
  }
  
  .loading-state {
    padding: 80px 16px;
  }
}
</style>