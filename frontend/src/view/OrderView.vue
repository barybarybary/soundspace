<template>
  <div class="orders-container">
    <div class="content-container">
      <!-- 主内容区 -->
      <main class="main-content">
        <!-- 页面标题 -->
        <div class="page-header">
          <h1 class="page-title">我的订单</h1>
          <p class="page-subtitle">管理您的所有订单</p>
        </div>

        <!-- 订单状态筛选 -->
        <div class="filter-section">
          <div class="filter-content">
            <span class="filter-label">订单状态：</span>
            <div class="filter-tabs">
              <a href="#" class="filter-tab" :class="{ active: currentFilter === 'all' }" @click.prevent="setFilter('all')">全部</a>
              <a href="#" class="filter-tab" :class="{ active: currentFilter === 'PENDING' }" @click.prevent="setFilter('PENDING')">待支付</a>
              <a href="#" class="filter-tab" :class="{ active: currentFilter === 'WAITING_PAYMENT' }" @click.prevent="setFilter('WAITING_PAYMENT')">待付款</a>
              <a href="#" class="filter-tab" :class="{ active: currentFilter === 'PAID' }" @click.prevent="setFilter('PAID')">待发货</a>
              <a href="#" class="filter-tab" :class="{ active: currentFilter === 'SHIPPED' }" @click.prevent="setFilter('SHIPPED')">待收货</a>
              <a href="#" class="filter-tab" :class="{ active: currentFilter === 'COMPLETED' }" @click.prevent="setFilter('COMPLETED')">已完成</a>
              <a href="#" class="filter-tab" :class="{ active: currentFilter === 'CANCELLED' }" @click.prevent="setFilter('CANCELLED')">已取消</a>
            </div>
            <div class="filter-extra">
              <span class="filter-label">筛选：</span>
              <select class="time-filter" v-model="selectedTimeFilter" @change="fetchOrders">
                <option value="">全部时间</option>
                <option value="7">近7天</option>
                <option value="30">近30天</option>
                <option value="90">近3个月</option>
                <option value="180">近6个月</option>
                <option value="365">近1年</option>
              </select>
              <!-- 新增刷新按钮 -->
              <el-button
                type="primary"
                size="small"
                icon="el-icon-refresh"
                @click="fetchOrders"
                :loading="loading"
                style="margin-left: 12px;"
              >
                刷新订单
              </el-button>
            </div>
          </div>
        </div>

        <!-- 加载状态 -->
        <div v-if="loading" class="loading-container">
          <div class="loading-spinner"></div>
          <p>正在加载订单...</p>
        </div>

        <!-- 订单列表 -->
        <div v-else-if="filteredOrders.length > 0" class="orders-list">
          <!-- 订单卡片 -->
          <div class="order-card" v-for="order in filteredOrders" :key="order.id">
            <!-- 订单头部信息 -->
            <div class="order-header">
              <div class="order-info">
                <div class="order-field">
                  <span class="field-label">订单编号：</span>
                  <span class="field-value">{{ order.orderNumber }}</span>
                </div>
                <div class="order-field">
                  <span class="field-label">创建时间：</span>
                  <span class="field-value">{{ formatDate(order.createdAt) }}</span>
                </div>
              </div>
              <div class="order-status-info">
                <div class="order-field">
                  <span class="field-label">订单状态：</span>
                  <span class="status-tag" :class="getStatusTagClass(order.status)">{{ getStatusText(order) }}</span>
                </div>
                <div class="order-field" v-if="order.status === 'PENDING' && order.countdown > 0">
                  <span class="field-label">剩余支付时间：</span>
                  <span class="countdown" :class="{ 'countdown-warning': order.countdown < 300 }">{{ formatTime(order.countdown) }}</span>
                </div>
                <div class="order-field" v-if="order.expiredAt">
                  <span class="field-label">过期时间：</span>
                  <span class="field-value">{{ formatDateTime(order.expiredAt) }}</span>
                </div>
              </div>
            </div>

            <!-- 订单商品列表 -->
            <div class="order-items">
              <div class="order-item" v-for="(item, index) in order.items" :key="index">
                <div class="item-image">
                  <img :src="item.cover || 'https://picsum.photos/seed/default/64/64'" alt="商品封面" class="item-img">
                </div>
                <div class="item-details">
                  <h4 class="item-name">{{ item.productName || '商品' }}</h4>
                  <p class="item-price">¥{{ formatPrice(item.price) }}</p>
                  <div class="item-attributes" v-if="item.selectedColor || item.selectedSize">
                    <span v-if="item.selectedColor" class="item-attribute">{{ item.selectedColor }}</span>
                    <span v-if="item.selectedSize" class="item-attribute">{{ item.selectedSize }}</span>
                  </div>
                </div>
                <div class="item-quantity-price">
                  <div class="item-quantity">×{{ item.quantity }}</div>
                  <div class="item-subtotal">¥{{ formatPrice(item.subtotal) }}</div>
                </div>
              </div>
            </div>

            <!-- 订单底部信息 -->
            <div class="order-footer">
              <div class="shipping-info">
                <div class="order-field">
                  <span class="field-label">收货地址：</span>
                  <span class="field-value" v-if="order.shippingAddress">
                    {{ order.shippingAddress.name }} {{ order.shippingAddress.phone }}
                    {{ order.shippingAddress.province }}{{ order.shippingAddress.city }}{{ order.shippingAddress.district }}{{ order.shippingAddress.detail }}
                  </span>
                  <span class="field-value" v-else>地址信息加载中...</span>
                </div>
                <div class="order-field" v-if="order.paymentMethod">
                  <span class="field-label">支付方式：</span>
                  <span class="field-value">{{ getPaymentMethodText(order.paymentMethod) }}</span>
                </div>
              </div>
              <div class="order-actions">
                <div class="order-total">
                  <div class="total-label">实付款：</div>
                  <div class="total-amount">¥{{ formatPrice(order.finalAmount || order.totalAmount) }}</div>
                </div>
                <div class="action-buttons">
                  <!-- 取消订单（仅待支付状态，非COD订单） -->
                  <el-button
                    v-if="order.status === 'PENDING' && order.paymentMethod !== 'COD'"
                    class="cancel-btn"
                    @click="showCancelConfirm(order)"
                    :disabled="isCancelling"
                  >
                    取消订单
                  </el-button>
                  <!-- 支付按钮：非COD订单的待支付状态或COD订单的待付款状态 -->
                  <el-button
                    v-if="(order.status === 'PENDING' && order.paymentMethod !== 'COD') || order.status === 'WAITING_PAYMENT'"
                    type="primary"
                    class="pay-btn"
                    @click="showPaymentDialog(order)"
                    :loading="isPaying && currentPaymentOrder?.id === order.id"
                  >
                    立即支付
                  </el-button>
                  <!-- 确认收货按钮 -->
                  <el-button
                    v-if="order.status === 'SHIPPED'"
                    type="primary"
                    size="small"
                    @click="confirmReceipt(order)"
                    :loading="isConfirmingReceipt && currentReceiptOrder?.id === order.id"
                  >
                    确认收货
                  </el-button>
                  <!-- 退款相关按钮（保持不变） -->
                  <template v-if="order.status === 'SHIPPED' || order.status === 'COMPLETED'">
                    <el-button
                      v-if="order.refundStatus === 'none'"
                      type="text"
                      size="small"
                      @click="showRefundDialog(order)"
                    >
                      申请退款
                    </el-button>
                    <span v-else class="refund-status-tag" :class="getRefundStatusClass(order.refundStatus)">
                      {{ getRefundStatusText(order.refundStatus) }}
                    </span>
                  </template>
                </div>
              </div>
            </div>

            <!-- 退款信息展示 -->
            <div v-if="order.refundStatus && order.refundStatus !== 'none'" class="refund-info">
              <span class="refund-label">退款状态：</span>
              <span class="refund-value" :class="getRefundStatusClass(order.refundStatus)">
                {{ getRefundStatusText(order.refundStatus) }}
              </span>
              <span v-if="order.refundReason" class="refund-reason">（原因：{{ order.refundReason }}）</span>
              <span v-if="order.refundAmount" class="refund-amount">退款金额：¥{{ formatPrice(order.refundAmount) }}</span>
            </div>
          </div>
        </div>

        <!-- 空订单状态 -->
        <div v-else class="empty-orders">
          <div class="empty-image">
            <img src="https://p26-doubao-search-sign.byteimg.com/labis/3958400150006335354293066255443~tplv-be4g95zd3a-image.jpeg?rk3s=542c0f93&x-expires=1777875735&x-signature=9zV%2FkP%2ByW3dN2vX1p%2Bs9k8gZ7Nc%3D" alt="空订单" class="empty-img">
          </div>
          <h2 class="empty-title">暂无订单</h2>
          <p class="empty-description">您还没有相关的订单，去商城逛逛吧！</p>
          <el-button type="primary" class="shop-btn" @click="goToShop">
            <i class="el-icon-shopping-bag-1"></i>
            <span>去商城购物</span>
          </el-button>
        </div>

        <!-- 分页 -->
        <div v-if="totalPages > 1" class="pagination">
          <div class="pagination-content">
            <a href="#" class="page-link" @click.prevent="previousPage" :class="{ disabled: currentPage === 0 }">
              <i class="el-icon-arrow-left"></i>
            </a>
            <a
              href="#"
              class="page-link"
              v-for="page in visiblePages"
              :key="page"
              @click.prevent="goToPage(page)"
              :class="{ active: page === currentPage + 1 }"
            >
              {{ page }}
            </a>
            <a href="#" class="page-link" @click.prevent="nextPage" :class="{ disabled: currentPage === totalPages - 1 }">
              <i class="el-icon-arrow-right"></i>
            </a>
          </div>
          <div class="pagination-info">
            第 {{ currentPage + 1 }} 页 / 共 {{ totalPages }} 页，共 {{ totalElements }} 条记录
          </div>
        </div>
      </main>
    </div>

    <!-- 支付对话框 -->
    <el-dialog
      title="订单支付"
      :visible.sync="showPaymentDialogVisible"
      width="400px"
      :before-close="handlePaymentDialogClose"
      class="payment-dialog"
    >
      <div class="payment-dialog-content">
        <div class="payment-order-info">
          <h4>订单信息</h4>
          <p>订单号: {{ currentPaymentOrder?.orderNumber }}</p>
          <p>支付金额: <span class="payment-amount">¥{{ formatPrice(currentPaymentOrder?.finalAmount || currentPaymentOrder?.totalAmount) }}</span></p>
        </div>

        <div class="payment-methods">
          <h4>选择支付方式</h4>
          <div class="payment-options">
            <div
              class="payment-option"
              :class="{ active: selectedPaymentMethod === 'ALIPAY' }"
              @click="selectPaymentMethod('ALIPAY')"
            >
              <img src="../image/alipay.png" alt="支付宝" class="payment-logo">
              <span>支付宝</span>
              <i v-if="selectedPaymentMethod === 'ALIPAY'" class="el-icon-check selected-icon"></i>
            </div>
          </div>
        </div>

        <div v-if="selectedPaymentMethod === 'ALIPAY'" class="payment-alipay-tip">
          <i class="el-icon-info"></i>
          <span>点击确认后，将跳转到支付宝支付页面</span>
        </div>

        <div v-if="paymentStatus" class="payment-status">
          <div v-if="paymentStatus === 'success'" class="status-success">
            <i class="el-icon-success status-icon"></i>
            <p>支付成功！</p>
          </div>
          <div v-if="paymentStatus === 'failed'" class="status-failed">
            <i class="el-icon-error status-icon"></i>
            <p>支付失败，请重试</p>
          </div>
        </div>
      </div>

      <span slot="footer" class="dialog-footer">
        <el-button @click="closePaymentDialog" :disabled="isPaying">取消</el-button>
        <el-button
          v-if="!paymentStatus"
          type="primary"
          @click="processPayment"
          :loading="isPaying"
        >
          {{ isPaying ? '处理中...' : '确认支付' }}
        </el-button>
        <el-button
          v-else
          type="primary"
          @click="closePaymentDialog"
        >
          完成
        </el-button>
      </span>
    </el-dialog>

    <!-- 取消订单确认弹窗 -->
    <el-dialog
      title="取消订单确认"
      :visible.sync="showCancelConfirmDialog"
      width="400px"
      class="cancel-dialog"
    >
      <div class="cancel-dialog-content">
        <p>确定要取消订单吗？取消后订单将被关闭，商品将返回库存。</p>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="showCancelConfirmDialog = false">取消</el-button>
        <el-button type="danger" @click="confirmCancelOrder">确认取消</el-button>
      </span>
    </el-dialog>

    <!-- 订单取消成功弹窗 -->
    <el-dialog
      :visible.sync="showCancelSuccessDialog"
      width="400px"
      class="cancel-success-dialog"
    >
      <div class="cancel-success-content">
        <div class="success-icon">
          <i class="el-icon-circle-close"></i>
        </div>
        <h3 class="success-title">订单已取消</h3>
        <p class="success-description">您的订单已成功取消，商品已返回库存</p>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button type="primary" @click="showCancelSuccessDialog = false">确定</el-button>
      </span>
    </el-dialog>

    <!-- 申请退款对话框 -->
    <el-dialog
      title="申请退款"
      :visible.sync="showRefundDialogVisible"
      width="400px"
      @close="resetRefundForm"
      class="refund-dialog"
    >
      <el-form :model="refundForm" :rules="refundRules" ref="refundForm" label-width="80px">
        <el-form-item label="退款金额" prop="amount">
          <el-input-number
            v-model="refundForm.amount"
            :precision="2"
            :min="0.01"
            :max="refundOrder ? refundOrder.finalAmount : 0"
            controls-position="right"
          ></el-input-number>
          <span style="margin-left: 8px;">元</span>
          <div style="font-size: 12px; color: #999; margin-top: 4px;">
            可退金额：¥{{ formatPrice(refundOrder?.finalAmount) }}
          </div>
        </el-form-item>
        <el-form-item label="退款原因" prop="reason">
          <el-input
            type="textarea"
            v-model="refundForm.reason"
            :rows="3"
            placeholder="请简要说明退款原因"
          ></el-input>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="showRefundDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitRefund" :loading="isApplyingRefund">提交申请</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'OrderView',
  data() {
    return {
      currentFilter: 'all',
      selectedTimeFilter: '',
      orders: [],
      showPaymentDialogVisible: false,
      currentPaymentOrder: null,
      selectedPaymentMethod: '',
      isPaying: false,
      paymentStatus: '',
      showCancelConfirmDialog: false,
      orderToCancel: null,
      showCancelSuccessDialog: false,
      isCancelling: false,
      isConfirmingReceipt: false,
      currentReceiptOrder: null,
      loading: false,
      userId: '',
      currentPage: 0,
      pageSize: 10,
      totalPages: 0,
      totalElements: 0,
      orderCountdownTimers: {},

      // 退款相关
      showRefundDialogVisible: false,
      refundOrder: null,
      refundForm: {
        reason: '',
        amount: 0
      },
      refundRules: {
        reason: [
          { required: true, message: '请输入退款原因', trigger: 'blur' }
        ],
        amount: [
          { required: true, message: '请输入退款金额', trigger: 'blur' },
          { type: 'number', min: 0.01, message: '金额必须大于0', trigger: 'blur' }
        ]
      },
      isApplyingRefund: false
    };
  },
  computed: {
    filteredOrders() {
      if (this.currentFilter === 'all') {
        return this.orders;
      }
      // 按订单状态过滤，不再排除 COD 订单
      return this.orders.filter(order => order.status === this.currentFilter);
    },
    visiblePages() {
      const pages = [];
      const startPage = Math.max(0, Math.min(this.currentPage - 2, this.totalPages - 5));
      const endPage = Math.min(startPage + 5, this.totalPages);
      for (let i = startPage; i < endPage; i++) {
        pages.push(i + 1);
      }
      return pages;
    }
  },
  watch: {
    currentFilter() {
      this.currentPage = 0;
      this.fetchOrders();
    },
    selectedTimeFilter() {
      this.currentPage = 0;
      this.fetchOrders();
    },
    // 监听路由变化，当从支付成功页面跳转回来时刷新订单数据
    $route: {
      handler() {
        // 检查是否有支付成功的参数
        if (this.$route.query.paymentSuccess === 'true') {
          // 强制刷新订单数据
          this.fetchOrders();
          // 显示支付成功提示
          this.$message.success('支付成功！');
        } else {
          this.fetchOrders();
        }
      },
      immediate: false
    }
  },
  created() {
    this.initUserId();
    this.fetchOrders();
  },
  beforeDestroy() {
    this.stopOrderCountdowns();
  },
  methods: {
    // 初始化用户ID，增加多重获取机制
    initUserId() {
      // 1. 从localStorage的user对象中获取
      try {
        const userStr = localStorage.getItem('user');
        if (userStr) {
          const user = JSON.parse(userStr);
          if (user.id) {
            this.userId = user.id;
            return;
          } else if (user.userId) {
            this.userId = user.userId;
            return;
          } else if (user.user_id) {
            this.userId = user.user_id;
            return;
          }
        }
      } catch (error) {
        console.error('解析用户信息失败:', error);
      }
      
      // 2. 从localStorage的userId字段获取
      const storedUserId = localStorage.getItem('userId');
      if (storedUserId) {
        this.userId = storedUserId;
        return;
      }
      
      // 3. 从sessionStorage获取
      const sessionUserId = sessionStorage.getItem('userId');
      if (sessionUserId) {
        this.userId = sessionUserId;
        return;
      }
      
      // 4. 从localStorage的临时存储获取（优先，因为支付宝返回后sessionStorage可能丢失）
      const tempUserIdFromLocal = localStorage.getItem('tempUserId');
      if (tempUserIdFromLocal) {
        this.userId = tempUserIdFromLocal;
        // 同步到localStorage的userId字段
        localStorage.setItem('userId', tempUserIdFromLocal);
        localStorage.removeItem('tempUserId');
        console.log('从localStorage临时存储获取用户ID:', tempUserIdFromLocal);
        return;
      }
      
      // 5. 从sessionStorage的临时存储获取
      const tempUserIdFromSession = sessionStorage.getItem('tempUserId');
      if (tempUserIdFromSession) {
        this.userId = tempUserIdFromSession;
        // 同步到localStorage
        localStorage.setItem('userId', tempUserIdFromSession);
        sessionStorage.removeItem('tempUserId');
        console.log('从sessionStorage临时存储获取用户ID:', tempUserIdFromSession);
        return;
      }
      
      // 5. 从cookie获取
      const cookieUserId = this.getCookie('userId');
      if (cookieUserId) {
        this.userId = cookieUserId;
        // 同步到localStorage
        localStorage.setItem('userId', cookieUserId);
        console.log('从cookie获取用户ID:', cookieUserId);
        return;
      }
      
      // 6. 从Vuex store获取
      if (this.$store && this.$store.state.currentUser) {
        const user = this.$store.state.currentUser;
        if (user.id) {
          this.userId = user.id;
          return;
        } else if (user.userId) {
          this.userId = user.userId;
          return;
        }
      }
      
      // 7. 最后使用默认值
      this.userId = '1';
      console.log('初始化用户ID:', this.userId);

      // 增强：如果最终得到默认值且未登录，则跳转到登录页
      if (this.userId === '1') {
        this.$message.error('登录已过期，请重新登录');
        this.$router.push({
          name: 'Login',
          query: { redirect: this.$route.fullPath }
        });
      }
    },
    // 从cookie获取值
    getCookie(name) {
      const cookies = document.cookie.split(';');
      for (let cookie of cookies) {
        const [cookieName, cookieValue] = cookie.trim().split('=');
        if (cookieName === name) {
          return decodeURIComponent(cookieValue);
        }
      }
      return null;
    },

    // 获取订单列表
    async fetchOrders() {
      this.loading = true;
      try {
        let response;
        if (this.currentFilter === 'all') {
          response = await this.$axios.get(`/api/orders/user/${this.userId}`, {
            params: { page: this.currentPage, size: this.pageSize }
          });
        } else {
          response = await this.$axios.get(`/api/orders/user/${this.userId}/status/${this.currentFilter}`, {
            params: { page: this.currentPage, size: this.pageSize }
          });
        }

        const data = response.data;
        this.orders = data.content || [];
        this.totalPages = data.totalPages || 0;
        this.totalElements = data.totalElements || 0;

        // 为待支付订单初始化倒计时
        this.orders.forEach(order => {
          if (order.status === 'PENDING' && !order.countdown) {
            if (order.expiredAt) {
              const now = new Date();
              const expired = new Date(order.expiredAt);
              const seconds = Math.floor((expired - now) / 1000);
              order.countdown = seconds > 0 ? seconds : 0;
            } else {
              order.countdown = 1800;
            }
          }
        });

        this.startOrderCountdowns();
      } catch (error) {
        console.error('获取订单列表失败:', error);
        // 如果是未授权错误，跳转到登录页
        if (error.response && (error.response.status === 401 || error.response.status === 403)) {
          this.$message.error('登录已过期，请重新登录');
          this.$router.push({
            name: 'Login',
            query: { redirect: this.$route.fullPath }
          });
        } else {
          this.$message.error('获取订单列表失败: ' + (error.response?.data?.message || error.message));
        }
        // 开发环境下可加载模拟数据，生产环境建议直接设为空数组
        // this.orders = this.getMockOrders();
        // this.totalPages = 1;
        // this.totalElements = this.orders.length;
      } finally {
        this.loading = false;
      }
    },

    // 获取模拟订单数据（测试用）
    getMockOrders() {
      return [
        {
          id: 1,
          orderNumber: 'ORD202401010001',
          status: 'PAID',
          totalAmount: 1160.00,
          finalAmount: 1160.00,
          discountAmount: 0.00,
          shippingFee: 0.00,
          createdAt: '2024-01-01T10:00:00',
          expiredAt: '2024-01-02T10:00:00',
          paymentMethod: 'ALIPAY',
          paymentStatus: 'SUCCESS',
          shippingAddress: {
            name: '张三',
            phone: '13888888888',
            province: '北京市',
            city: '北京市',
            district: '朝阳区',
            detail: '建国路88号现代城A座1001室'
          },
          items: [
            {
              id: 1,
              productId: 1,
              productName: '周杰伦2024巡回演唱会-上海站',
              cover: 'https://images.unsplash.com/photo-1501281668745-f7f57925c3b4?ixlib=rb-1.2.1&auto=format&fit=crop&w=500&q=60',
              price: 580.00,
              quantity: 2,
              subtotal: 1160.00
            }
          ],
          refundStatus: 'none'
        },
        {
          id: 2,
          orderNumber: 'ORD202401020002',
          status: 'SHIPPED',
          totalAmount: 5299.00,
          finalAmount: 5299.00,
          discountAmount: 0.00,
          shippingFee: 0.00,
          createdAt: '2024-01-02T14:30:00',
          expiredAt: '2024-01-03T14:30:00',
          paymentMethod: 'WECHAT',
          paymentStatus: 'SUCCESS',
          shippingAddress: {
            name: '张三',
            phone: '13888888888',
            province: '北京市',
            city: '北京市',
            district: '朝阳区',
            detail: '建国路88号现代城A座1001室'
          },
          items: [
            {
              id: 2,
              productId: 4,
              productName: '电吉他套装',
              cover: 'https://images.unsplash.com/photo-1525202039836-bcec6fd36d7e?ixlib=rb-1.2.1&auto=format&fit=crop&w=500&q=60',
              price: 5299.00,
              quantity: 1,
              subtotal: 5299.00
            }
          ],
          refundStatus: 'none'
        },
        {
          id: 3,
          orderNumber: 'ORD202401030003',
          status: 'PENDING',
          totalAmount: 899.00,
          finalAmount: 899.00,
          discountAmount: 0.00,
          shippingFee: 0.00,
          createdAt: '2024-01-03T09:15:00',
          expiredAt: '2024-01-04T09:15:00',
          paymentMethod: 'ALIPAY',
          paymentStatus: null,
          countdown: 1800,
          shippingAddress: {
            name: '张三',
            phone: '13888888888',
            province: '北京市',
            city: '北京市',
            district: '朝阳区',
            detail: '建国路88号现代城A座1001室'
          },
          items: [
            {
              id: 3,
              productId: 6,
              productName: '无线蓝牙耳机',
              cover: 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?ixlib=rb-1.2.1&auto=format&fit=crop&w=500&q=60',
              price: 899.00,
              quantity: 1,
              subtotal: 899.00
            }
          ],
          refundStatus: 'none'
        }
      ];
    },

    setFilter(filter) {
      this.currentFilter = filter;
    },

    goBack() {
      this.$router.push({ name: 'Cart' });
    },

    goToShop() {
      this.$router.push({ name: 'Shop' });
    },

    formatPrice(price) {
      return Number(price || 0).toFixed(2);
    },

    formatDate(dateString) {
      if (!dateString) return '';
      const date = new Date(dateString);
      return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')}`;
    },

    formatDateTime(dateString) {
      if (!dateString) return '';
      const date = new Date(dateString);
      return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')} ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`;
    },

    formatTime(seconds) {
      if (seconds <= 0) return '00:00';
      const minutes = Math.floor(seconds / 60);
      const remainingSeconds = seconds % 60;
      return `${minutes.toString().padStart(2, '0')}:${remainingSeconds.toString().padStart(2, '0')}`;
    },

    getStatusTagClass(status) {
      const statusClasses = {
        'PENDING': 'status-pending',
        'PAID': 'status-paid',
        'SHIPPED': 'status-shipped',
        'COMPLETED': 'status-completed',
        'CANCELLED': 'status-cancelled',
        'WAITING_PAYMENT': 'status-warning'  // 橙色标签
      };
      return statusClasses[status] || '';
    },

    getStatusText(order) {
      // 特殊处理货到付款的状态
      if (order.paymentMethod === 'COD') {
        const codStatusTexts = {
          'PENDING': '待发货',
          'PAID': '待发货',
          'SHIPPED': '待收货',
          'WAITING_PAYMENT': '待付款（货到付款）',
          'COMPLETED': '已完成',
          'CANCELLED': '已取消'
        };
        return codStatusTexts[order.status] || order.status;
      }
      const statusTexts = {
        'PENDING': '待支付',
        'PAID': '待发货',
        'SHIPPED': '待收货',
        'COMPLETED': '已完成',
        'CANCELLED': '已取消',
        'WAITING_PAYMENT': '待付款'
      };
      return statusTexts[order.status] || order.status;
    },

    getPaymentMethodText(method) {
      const methodTexts = {
        'ALIPAY': '支付宝',
        'WECHAT': '微信支付'
      };
      return methodTexts[method] || method;
    },

    // ========== 支付相关 ==========
    showPaymentDialog(order) {
      if (!order || !order.orderNumber) {
        this.$message.error('订单数据异常，无法支付');
        return;
      }
      this.currentPaymentOrder = order;
      this.selectedPaymentMethod = 'ALIPAY'; // 默认选中支付宝
      this.showPaymentDialogVisible = true;
      this.paymentStatus = '';
      this.isPaying = false;

      // 如果是货到付款待支付状态，增加提示
      if (order.paymentMethod === 'COD' && order.status === 'WAITING_PAYMENT') {
        this.$message.info('请完成在线支付，支付成功后订单将变为已完成');
      }
    },

    selectPaymentMethod(method) {
      this.selectedPaymentMethod = method;
      this.paymentStatus = '';
    },

    closePaymentDialog() {
      this.showPaymentDialogVisible = false;
      this.currentPaymentOrder = null;
      this.paymentStatus = '';
      this.isPaying = false;
    },

    handlePaymentDialogClose(done) {
      if (this.isPaying) {
        this.$confirm('支付正在进行中，确定要取消吗？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          this.isPaying = false;
          done();
        }).catch(() => {});
      } else {
        done();
      }
    },

    async processPayment() {
      if (!this.currentPaymentOrder || !this.currentPaymentOrder.orderNumber) {
        this.$message.error('支付信息不完整');
        this.closePaymentDialog();
        return;
      }

      if (this.selectedPaymentMethod === 'ALIPAY') {
        // 支付宝支付：跳转到后端支付接口
        window.location.href = `/api/alipay/pay/${this.currentPaymentOrder.orderNumber}`;
        // 跳转后当前页面卸载，无需处理loading
        return;
      } else {
        // 其他支付方式暂不支持
        this.$message.warning('暂不支持该支付方式，请选择支付宝');
        this.isPaying = false;
      }
    },

    // ========== 取消订单 ==========
    showCancelConfirm(order) {
      this.orderToCancel = order;
      this.showCancelConfirmDialog = true;
    },

    async confirmCancelOrder() {
      if (this.orderToCancel) {
        this.isCancelling = true;
        try {
          await this.$axios.put(`/api/orders/${this.orderToCancel.id}/cancel`);
          const index = this.orders.findIndex(order => order.id === this.orderToCancel.id);
          if (index !== -1) {
            this.orders[index].status = 'CANCELLED';
          }
          this.showCancelConfirmDialog = false;
          this.showCancelSuccessDialog = true;
          this.$message.success('订单取消成功！');
        } catch (error) {
          this.$message.error('取消订单失败: ' + (error.response?.data?.message || error.message));
        } finally {
          this.isCancelling = false;
          this.orderToCancel = null;
        }
      }
    },

    // ========== 确认收货 ==========
    async confirmReceipt(order) {
      this.currentReceiptOrder = order;
      this.isConfirmingReceipt = true;
      try {
        const res = await this.$axios.put(`/api/orders/${order.id}/confirm`);
        // 更新本地订单数据
        const index = this.orders.findIndex(o => o.id === order.id);
        if (index !== -1) {
          this.orders[index] = res.data;  // 后端返回更新后的订单
        }
        this.$message.success('确认收货成功！');

        // 如果是货到付款订单且返回状态为 WAITING_PAYMENT，则自动弹出支付对话框
        if (order.paymentMethod === 'COD' && res.data.status === 'WAITING_PAYMENT') {
          this.$message.info('请完成支付以完成订单');
          this.showPaymentDialog(res.data);
        }
      } catch (error) {
        this.$message.error('确认收货失败: ' + (error.response?.data?.message || error.message));
      } finally {
        this.isConfirmingReceipt = false;
        this.currentReceiptOrder = null;
      }
    },

    // ========== 退款相关 ==========
    showRefundDialog(order) {
      this.refundOrder = order;
      this.refundForm = {
        reason: '',
        amount: order.finalAmount
      };
      this.showRefundDialogVisible = true;
      this.$nextTick(() => this.$refs.refundForm?.clearValidate());
    },

    async submitRefund() {
      if (!this.refundOrder) return;
      this.$refs.refundForm.validate(async (valid) => {
        if (!valid) return;
        this.isApplyingRefund = true;
        try {
          const response = await this.$axios.post(
            `/api/orders/${this.refundOrder.id}/refund-apply?userId=${this.userId}`,
            {
              reason: this.refundForm.reason,
              amount: this.refundForm.amount
            }
          );
          const index = this.orders.findIndex(o => o.id === this.refundOrder.id);
          if (index !== -1) {
            this.orders[index] = response.data;
          }
          this.showRefundDialogVisible = false;
          this.$message.success('退款申请已提交，请等待商家处理');
        } catch (error) {
          this.$message.error('申请失败：' + (error.response?.data?.message || error.message));
        } finally {
          this.isApplyingRefund = false;
        }
      });
    },

    resetRefundForm() {
      this.refundForm = { reason: '', amount: 0 };
      this.$refs.refundForm?.resetFields();
    },

    getRefundStatusClass(status) {
      const map = {
        'applying': 'status-warning',
        'refunded': 'status-success',
        'rejected': 'status-danger'
      };
      return map[status] || '';
    },

    getRefundStatusText(status) {
      const map = {
        'applying': '退款处理中',
        'refunded': '已退款',
        'rejected': '退款被拒'
      };
      return map[status] || status;
    },

    // ========== 其他 ==========




    startOrderCountdowns() {
      this.stopOrderCountdowns();
      this.orders.forEach(order => {
        if (order.status === 'PENDING' && order.countdown > 0) {
          this.orderCountdownTimers[order.id] = setInterval(() => {
            order.countdown--;
            if (order.countdown <= 0) {
              clearInterval(this.orderCountdownTimers[order.id]);
            }
          }, 1000);
        }
      });
    },

    stopOrderCountdowns() {
      Object.values(this.orderCountdownTimers).forEach(timer => clearInterval(timer));
      this.orderCountdownTimers = {};
    },

    previousPage() {
      if (this.currentPage > 0) {
        this.currentPage--;
        this.fetchOrders();
      }
    },

    nextPage() {
      if (this.currentPage < this.totalPages - 1) {
        this.currentPage++;
        this.fetchOrders();
      }
    },

    goToPage(page) {
      this.currentPage = page - 1;
      this.fetchOrders();
    }
  }
};
</script>

<style scoped>
/* 全局样式 */
:deep(.el-button--primary) {
  background-color: var(--color-primary);
  border-color: var(--color-primary);
  color: var(--color-white);
}

:deep(.el-button--primary:hover) {
  background-color: var(--color-primary-dark);
  border-color: var(--color-primary-dark);
}

:deep(.el-dialog) {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  box-shadow: var(--glass-shadow);
}

:deep(.el-dialog__header) {
  background: var(--color-bg-primary);
  border-bottom: 1px solid var(--color-border);
  padding: 15px 20px;
  border-radius: 12px 12px 0 0;
}

:deep(.el-dialog__title) {
  color: var(--color-text-primary);
  font-weight: 600;
}

:deep(.el-dialog__body) {
  padding: 20px;
  color: var(--color-text-primary);
}

:deep(.el-dialog__footer) {
  background: var(--color-bg-primary);
  border-top: 1px solid var(--color-border);
  padding: 15px 20px;
  border-radius: 0 0 12px 12px;
}

.orders-container {
  background-color: var(--color-bg-primary);
  min-height: 100vh;
  color: var(--color-text-primary);
}

.content-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

/* 主内容区样式 */
.main-content {
  padding-top: 40px;
  padding-bottom: 40px;
}

.page-header {
  margin-bottom: 30px;
}

.page-title {
  font-size: 36px;
  font-weight: 700;
  margin-bottom: 8px;
  color: var(--color-text-primary);
}

.page-subtitle {
  color: var(--color-text-secondary);
  font-size: 16px;
}

/* 筛选区域样式 */
.filter-section {
  background: var(--glass-bg-white);
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 30px;
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow);
}

.filter-content {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 15px;
}

.filter-label {
  font-size: 14px;
  color: var(--color-text-secondary);
}

.filter-tabs {
  display: flex;
  gap: 4px;
}

.filter-tab {
  padding: 8px 16px;
  border-radius: 8px;
  font-size: 14px;
  color: var(--color-text-secondary);
  transition: all 0.3s;
  cursor: pointer;
  text-decoration: none;
}

.filter-tab:hover, .filter-tab.active {
  background: var(--color-primary);
  color: var(--color-white);
}

.filter-extra {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 8px;
}

.time-filter {
  background: var(--color-white);
  border: 1px solid var(--color-border);
  border-radius: 6px;
  padding: 6px 12px;
  color: var(--color-text-primary);
  font-size: 14px;
  outline: none;
  cursor: pointer;
}

/* 加载状态 */
.loading-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
}

.loading-spinner {
  width: 40px;
  height: 40px;
  border: 3px solid rgba(108, 92, 231, 0.1);
  border-top-color: var(--color-primary);
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin-bottom: 16px;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.loading-container p {
  color: var(--color-text-secondary);
}

/* 订单卡片样式 */
.orders-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.order-card {
  background: var(--gradient-card);
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  padding: 24px;
  transition: all 0.3s;
  box-shadow: var(--glass-shadow);
}

.order-card:hover {
  border-color: var(--color-primary);
  box-shadow: 0 4px 20px rgba(108, 92, 231, 0.1);
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 20px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--color-border);
  flex-wrap: wrap;
  gap: 15px;
}

.order-info, .order-status-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.order-field {
  display: flex;
  align-items: center;
  gap: 8px;
}

.field-label {
  font-size: 14px;
  color: var(--color-text-secondary);
  white-space: nowrap;
}

.field-value {
  font-size: 14px;
  color: var(--color-text-primary);
}

.status-tag {
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
}

.status-pending {
  background: rgba(108, 92, 231, 0.2);
  color: var(--color-primary);
}

.status-paid {
  background: rgba(108, 92, 231, 0.2);
  color: var(--color-primary);
}

.status-shipped {
  background: rgba(0, 184, 148, 0.2);
  color: var(--color-success);
}

.status-completed {
  background: rgba(76, 175, 80, 0.2);
  color: var(--color-success);
}

.status-cancelled {
  background: rgba(158, 158, 158, 0.2);
  color: var(--color-text-secondary);
}

.countdown {
  font-weight: 600;
  color: var(--color-primary);
  animation: pulse 1s ease-in-out infinite;
}

.countdown-warning {
  color: var(--color-warning);
}

@keyframes pulse {
  0% { transform: scale(1); }
  50% { transform: scale(1.05); }
  100% { transform: scale(1); }
}

/* 订单商品样式 */
.order-items {
  margin-bottom: 20px;
}

.order-item {
  display: flex;
  align-items: center;
  padding: 16px;
  background: var(--color-white);
  border-radius: 8px;
  margin-bottom: 12px;
  border: 1px solid var(--color-border);
}

.order-item:last-child {
  margin-bottom: 0;
}

.item-image {
  width: 64px;
  height: 64px;
  border-radius: 8px;
  overflow: hidden;
  margin-right: 16px;
  flex-shrink: 0;
}

.item-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.item-details {
  flex: 1;
}

.item-name {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 4px;
  color: var(--color-text-primary);
}

.item-price {
  font-size: 14px;
  color: var(--color-primary);
  margin-bottom: 4px;
}

.item-attributes {
  display: flex;
  gap: 8px;
}

.item-attribute {
  padding: 2px 8px;
  background: var(--color-bg-primary);
  border-radius: 4px;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.item-quantity-price {
  text-align: right;
  flex-shrink: 0;
}

.item-quantity {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-bottom: 4px;
}

.item-subtotal {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-primary);
}

/* 订单底部样式 */
.order-footer {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  flex-wrap: wrap;
  gap: 20px;
}

.shipping-info {
  flex: 1;
  min-width: 300px;
}

.order-actions {
  display: flex;
  align-items: flex-end;
  gap: 20px;
}

.order-total {
  text-align: right;
}

.total-label {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-bottom: 4px;
}

.total-amount {
  font-size: 24px;
  font-weight: 700;
  color: var(--color-primary);
}

.action-buttons {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}

.cancel-btn {
  background: var(--color-white);
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
}

.cancel-btn:hover {
  background: var(--color-bg-primary);
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.pay-btn {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: var(--color-white);
}

.pay-btn:hover {
  background: var(--color-primary-dark);
  border-color: var(--color-primary-dark);
}

/* 退款状态标签 */
.refund-status-tag {
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
  background: rgba(108, 92, 231, 0.1);
  color: var(--color-primary);
}
.refund-status-tag.status-warning {
  background: rgba(230, 162, 60, 0.1);
  color: #e6a23c;
}
.refund-status-tag.status-success {
  background: rgba(103, 194, 58, 0.1);
  color: #67c23a;
}
.refund-status-tag.status-danger {
  background: rgba(245, 108, 108, 0.1);
  color: #f56c6c;
}

/* 退款信息展示 */
.refund-info {
  margin-top: 16px;
  padding: 12px 16px;
  background: #f8f8f8;
  border-radius: 8px;
  font-size: 13px;
  border-left: 3px solid var(--color-primary);
}
.refund-info .refund-label {
  color: #666;
  margin-right: 8px;
}
.refund-info .refund-value {
  font-weight: 500;
}
.refund-info .refund-value.status-warning { color: #e6a23c; }
.refund-info .refund-value.status-success { color: #67c23a; }
.refund-info .refund-value.status-danger { color: #f56c6c; }
.refund-info .refund-reason {
  color: #999;
  margin-left: 8px;
}
.refund-info .refund-amount {
  margin-left: 16px;
  color: var(--color-primary);
  font-weight: 500;
}

/* 空订单状态样式 */
.empty-orders {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  text-align: center;
}

.empty-image {
  width: 128px;
  height: 128px;
  margin-bottom: 24px;
  animation: float 3s ease-in-out infinite;
}

.empty-img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  opacity: 0.7;
}

@keyframes float {
  0% { transform: translateY(0px); }
  50% { transform: translateY(-10px); }
  100% { transform: translateY(0px); }
}

.empty-title {
  font-size: 24px;
  font-weight: 700;
  margin-bottom: 8px;
  color: var(--color-text-primary);
}

.empty-description {
  font-size: 16px;
  color: var(--color-text-secondary);
  margin-bottom: 24px;
  max-width: 400px;
}

.shop-btn {
  padding: 12px 24px;
  border-radius: 24px;
  font-weight: 600;
}

/* 分页样式 */
.pagination {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  margin-top: 40px;
}

.pagination-content {
  display: flex;
  gap: 8px;
}

.page-link {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  color: #888;
  transition: all 0.3s;
  cursor: pointer;
  text-decoration: none;
}

.page-link:hover:not(.disabled), .page-link.active {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: var(--color-white);
}

.page-link.disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.pagination-info {
  color: var(--color-text-secondary);
  font-size: 14px;
}

/* 支付对话框样式 */
.payment-dialog-content {
  padding: 10px 0;
}

.payment-order-info {
  margin-bottom: 20px;
  padding: 15px;
  background: var(--color-bg-primary);
  border: 1px solid var(--color-border);
  border-radius: 8px;
}

.payment-order-info h4 {
  margin: 0 0 10px 0;
  color: var(--color-text-primary);
}

.payment-amount {
  font-size: 18px;
  font-weight: bold;
  color: var(--color-primary);
}

.payment-methods {
  margin-bottom: 20px;
}

.payment-methods h4 {
  margin: 0 0 15px 0;
  color: var(--color-text-primary);
}

.payment-options {
  display: flex;
  gap: 15px;
}

.payment-option {
  flex: 1;
  border: 2px solid var(--color-border);
  border-radius: 8px;
  padding: 15px;
  display: flex;
  align-items: center;
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
}

.payment-option:hover {
  border-color: var(--color-primary);
}

.payment-option.active {
  border-color: var(--color-primary);
  background: rgba(108, 92, 231, 0.1);
}

.payment-logo {
  width: 30px;
  height: 30px;
  margin-right: 10px;
  border-radius: 4px;
}

.payment-option span {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.selected-icon {
  position: absolute;
  top: 10px;
  right: 10px;
  color: var(--color-primary);
  font-size: 16px;
}

.payment-alipay-tip {
  text-align: center;
  padding: 20px;
  background: #f0f9ff;
  border: 1px solid #b3e0ff;
  border-radius: 8px;
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #1677ff;
}

.payment-status {
  text-align: center;
  padding: 20px;
}

.status-icon {
  font-size: 48px;
  margin-bottom: 10px;
}

.status-success .status-icon {
  color: var(--color-success);
}

.status-failed .status-icon {
  color: var(--color-danger);
}

.payment-status p {
  font-size: 16px;
  margin: 0;
  font-weight: 500;
  color: var(--color-text-primary);
}

/* 取消订单对话框样式 */
.cancel-dialog-content p {
  color: var(--color-text-primary);
  margin: 0;
}

.cancel-success-content {
  text-align: center;
  padding: 10px 0;
}

.success-icon {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: rgba(244, 67, 54, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
}

.success-icon i {
  font-size: 32px;
  color: var(--color-danger);
}

.success-title {
  font-size: 20px;
  font-weight: 700;
  margin-bottom: 8px;
  color: var(--color-text-primary);
}

.success-description {
  color: var(--color-text-secondary);
  margin: 0;
}

/* 退款对话框样式 */
.refund-dialog .el-input-number {
  width: 150px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .order-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .order-footer {
    flex-direction: column;
    align-items: stretch;
  }

  .order-actions {
    flex-direction: column;
    align-items: stretch;
    gap: 15px;
  }

  .action-buttons {
    justify-content: flex-end;
  }

  .payment-options {
    flex-direction: column;
  }

  .filter-content {
    flex-direction: column;
    align-items: flex-start;
  }

  .filter-extra {
    margin-left: 0;
  }
}

@media (max-width: 480px) {
  .content-container {
    padding: 0 15px;
  }

  .order-card {
    padding: 16px;
  }

  .order-item {
    flex-direction: column;
    align-items: flex-start;
  }

  .item-image {
    margin-right: 0;
    margin-bottom: 12px;
  }

  .item-price {
    align-self: flex-end;
    margin-top: 8px;
  }
}
</style>