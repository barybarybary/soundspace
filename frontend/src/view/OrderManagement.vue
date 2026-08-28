<template>
  <div class="order-management">
    <div class="page-header" data-aos="fade-up">
      <h2>{{ isMerchant ? '我的订单' : '订单管理' }}</h2>
    </div>

    <!-- 筛选栏 -->
    <div class="filter-bar" data-aos="fade-up" data-aos-delay="100">
      <!-- 管理后台：商家选择下拉框（动态加载） -->
      <div class="filter-item" v-if="!isMerchant">
        <el-select v-model="shopFilter" placeholder="选择商家" style="width: 100%;">
          <el-option label="全部商家" value=""></el-option>
          <el-option
            v-for="shop in shopList"
            :key="shop.id"
            :label="shop.shopName"
            :value="shop.id"
          ></el-option>
        </el-select>
      </div>

      <!-- 订单状态筛选（值使用后端枚举大写） -->
      <div class="filter-item">
        <el-select v-model="statusFilter" placeholder="订单状态" style="width: 100%;">
          <el-option label="全部" value=""></el-option>
          <el-option label="待支付" value="PENDING"></el-option>
          <el-option label="待发货" value="PAID"></el-option>
          <el-option label="已发货" value="SHIPPED"></el-option>
          <el-option label="已完成" value="COMPLETED"></el-option>
          <el-option label="已取消" value="CANCELLED"></el-option>
          <el-option label="退款中" value="REFUNDING"></el-option>
          <el-option label="已退款" value="REFUNDED"></el-option>
        </el-select>
      </div>

      <!-- 商品类型（前端模拟，可移除） -->
      <div class="filter-item">
        <el-select v-model="productTypeFilter" placeholder="商品类型" style="width: 100%;">
          <el-option label="全部" value=""></el-option>
          <el-option label="数字音乐" value="digital"></el-option>
          <el-option label="音乐设备" value="equipment"></el-option>
          <el-option label="乐器" value="instrument"></el-option>
          <el-option label="音频配件" value="accessory"></el-option>
          <el-option label="演出票务" value="ticket"></el-option>
        </el-select>
      </div>

      <div class="filter-item date-filter">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 100%;"
        ></el-date-picker>
      </div>

      <div class="filter-item search-filter">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索订单号/用户名"
          style="width: 100%;"
          clearable
        ></el-input>
      </div>

      <div class="filter-item button-group">
        <el-button type="primary" @click="handleFilter" class="filter-button">筛选</el-button>
        <el-button @click="resetFilter" class="reset-button">重置</el-button>
      </div>
    </div>

    <!-- 订单列表 -->
    <div class="table-container" data-aos="fade-up" data-aos-delay="200">
      <el-table
        :data="orderList"
        style="width: 100%"
        border
        v-loading="loading"
        element-loading-text="加载中..."
      >
        <el-table-column type="index" label="序号" width="60" align="center"></el-table-column>
        <el-table-column prop="orderNumber" label="订单号" width="160"></el-table-column>
        <el-table-column prop="shopName" label="商家" width="150" v-if="!isMerchant"></el-table-column>
        <el-table-column prop="userName" label="用户" width="100">
          <template slot-scope="scope">{{ scope.row.userName || '--' }}</template>
        </el-table-column>
        <!-- 商品信息：取第一个商品展示，多商品时显示“等N件” -->
        <el-table-column label="商品信息" width="220">
          <template slot-scope="scope">
            <div v-if="scope.row.items && scope.row.items.length" class="product-info">
              <div class="product-type-tag" :class="getProductTypeClass(scope.row.items[0])">
                {{ getProductTypeText(scope.row.items[0]) }}
              </div>
              <div class="product-name">{{ scope.row.items[0].productName }}</div>
              <div v-if="scope.row.items[0].selectedSize || scope.row.items[0].selectedColor" class="product-spec">
                规格: {{ scope.row.items[0].selectedSize || '' }} {{ scope.row.items[0].selectedColor || '' }}
              </div>
              <div v-if="scope.row.items.length > 1" class="more-goods">
                等{{ scope.row.items.length }}件商品
              </div>
            </div>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column prop="finalAmount" label="金额" width="90" align="center">
          <template slot-scope="scope">¥{{ scope.row.finalAmount }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="下单时间" width="160">
          <template slot-scope="scope">{{ formatDate(scope.row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="status" label="订单状态" width="90">
          <template slot-scope="scope">
            <el-tag :type="getStatusType(scope.row.status)" effect="dark">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>

        <!-- 支付方式列 -->
        <el-table-column prop="paymentMethod" label="支付方式" width="100" align="center">
          <template slot-scope="scope">
            {{ scope.row.paymentMethod || '--' }}
          </template>
        </el-table-column>

        <!-- 退款状态列 -->
        <el-table-column label="退款状态" width="100" align="center">
          <template slot-scope="scope">
            <el-tag
              v-if="scope.row.refundStatus && scope.row.refundStatus !== 'none'"
              :type="getRefundStatusType(scope.row.refundStatus)"
              size="small"
            >
              {{ getRefundStatusText(scope.row.refundStatus) }}
            </el-tag>
            <span v-else>--</span>
          </template>
        </el-table-column>

        <!-- 操作列：优化为水平排列 -->
        <el-table-column label="操作" width="160" align="center">
          <template slot-scope="scope">
            <div class="action-buttons">
              <el-button size="mini" type="primary" plain @click="handleViewDetail(scope.row)" class="action-btn">详情</el-button>

              <!-- 商家后台：待发货订单发货 -->
              <el-button
                size="mini"
                type="success"
                @click="handleShip(scope.row)"
                v-if="isMerchant && (scope.row.status === 'PAID' || (scope.row.status === 'PENDING' && scope.row.paymentMethod === 'COD'))"
                class="action-btn"
                style="color: #ffffff;"
              >发货</el-button>

              <!-- 商家后台：待处理退款申请 -->
              <el-button
                size="mini"
                type="warning"
                @click="handleRefund(scope.row)"
                v-if="isMerchant && scope.row.refundStatus === 'applying'"
                class="action-btn"
              >退款审核</el-button>

              <!-- 用户后台：确认收货（非商家） -->
              <el-button
                size="mini"
                type="primary"
                @click="handleComplete(scope.row)"
                v-if="!isMerchant && scope.row.status === 'SHIPPED'"
                class="action-btn"
              >确认收货</el-button>

              <!-- 用户后台：取消订单（待支付） -->
              <el-button
                size="mini"
                type="danger"
                @click="handleCancel(scope.row)"
                v-if="!isMerchant && scope.row.status === 'PENDING'"
                class="action-btn"
              >取消</el-button>
              
              <!-- 用户后台：支付订单（待支付） -->
              <el-button
                size="mini"
                type="primary"
                @click="showPaymentDialog(scope.row)"
                v-if="!isMerchant && scope.row.status === 'PENDING'"
                class="action-btn"
              >支付</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 分页 -->
    <div class="pagination" data-aos="fade-up" data-aos-delay="300">
      <el-pagination
        :current-page="currentPage"
        :page-size="pageSize"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        :page-sizes="[10, 20, 50, 100]"
      ></el-pagination>
    </div>

    <!-- 订单详情对话框 -->
    <el-dialog
      title="订单详情"
      :visible.sync="detailDialogVisible"
      width="800px"
      :close-on-click-modal="false"
    >
      <div v-if="currentOrder" class="order-detail">
        <div class="detail-section">
          <h3>订单信息</h3>
          <el-row :gutter="20">
            <el-col :span="12">
              <p><strong>订单号:</strong> {{ currentOrder.orderNumber }}</p>
              <p><strong>用户:</strong> {{ currentOrder.userName || '--' }}</p>
              <p><strong>下单时间:</strong> {{ formatDate(currentOrder.createdAt) }}</p>
            </el-col>
            <el-col :span="12">
              <p><strong>订单状态:</strong>
                <el-tag :type="getStatusType(currentOrder.status)" effect="dark">
                  {{ getStatusText(currentOrder.status) }}
                </el-tag>
              </p>
              <p><strong>支付金额:</strong> ¥{{ currentOrder.finalAmount }}</p>
              <p v-if="currentOrder.paymentMethod"><strong>支付方式:</strong> {{ currentOrder.paymentMethod }}</p>
              <p v-if="currentOrder.refundStatus && currentOrder.refundStatus !== 'none'">
                <strong>退款状态:</strong>
                <el-tag :type="getRefundStatusType(currentOrder.refundStatus)" size="small">
                  {{ getRefundStatusText(currentOrder.refundStatus) }}
                </el-tag>
              </p>
            </el-col>
          </el-row>
        </div>

        <div class="detail-section">
          <h3>商品信息</h3>
          <el-table :data="currentOrder.items" style="width: 100%" size="small">
            <el-table-column prop="productName" label="商品名称" min-width="200"></el-table-column>
            <el-table-column prop="price" label="单价" width="100">
              <template slot-scope="scope">¥{{ scope.row.price }}</template>
            </el-table-column>
            <el-table-column prop="quantity" label="数量" width="80"></el-table-column>
            <el-table-column prop="subtotal" label="小计" width="100">
              <template slot-scope="scope">¥{{ scope.row.subtotal }}</template>
            </el-table-column>
          </el-table>
        </div>

        <div class="detail-section" v-if="currentOrder.shippingAddress">
          <h3>配送信息</h3>
          <p><strong>收货人:</strong> {{ currentOrder.shippingAddress.name }}</p>
          <p><strong>联系电话:</strong> {{ currentOrder.shippingAddress.phone }}</p>
          <p><strong>收货地址:</strong>
            {{ currentOrder.shippingAddress.province }}
            {{ currentOrder.shippingAddress.city }}
            {{ currentOrder.shippingAddress.district }}
            {{ currentOrder.shippingAddress.detail }}
          </p>
          <p v-if="currentOrder.trackingNumber"><strong>物流单号:</strong> {{ currentOrder.trackingNumber }}</p>
          <p v-if="currentOrder.shippingCompany"><strong>物流公司:</strong> {{ currentOrder.shippingCompany }}</p>
        </div>

        <!-- 退款信息区块（展示原因和金额） -->
        <div class="detail-section" v-if="currentOrder.refundReason">
          <h3>退款信息</h3>
          <p><strong>退款原因:</strong> {{ currentOrder.refundReason }}</p>
          <p v-if="currentOrder.refundAmount"><strong>退款金额:</strong> ¥{{ currentOrder.refundAmount }}</p>
          <p v-if="currentOrder.refundTime"><strong>处理时间:</strong> {{ formatDate(currentOrder.refundTime) }}</p>
        </div>
      </div>

      <span slot="footer" class="dialog-footer">
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </span>
    </el-dialog>

    <!-- 发货对话框 -->
    <el-dialog
      title="订单发货"
      :visible.sync="shipDialogVisible"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form :model="shipForm" label-width="80px">
        <el-form-item label="物流公司">
          <el-select v-model="shipForm.shippingCompany" placeholder="请选择物流公司" style="width: 100%;">
            <el-option label="顺丰速运" value="顺丰速运"></el-option>
            <el-option label="中通快递" value="中通快递"></el-option>
            <el-option label="圆通速递" value="圆通速递"></el-option>
            <el-option label="申通快递" value="申通快递"></el-option>
            <el-option label="韵达快递" value="韵达快递"></el-option>
            <el-option label="京东物流" value="京东物流"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="物流单号">
          <el-input v-model="shipForm.trackingNumber" placeholder="请输入物流单号"></el-input>
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="shipDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmShip" :loading="shipLoading">确认发货</el-button>
      </span>
    </el-dialog>

    <!-- 支付对话框 -->
    <el-dialog
      title="订单支付"
      :visible.sync="paymentDialogVisible"
      width="400px"
      :before-close="handlePaymentDialogClose"
      class="payment-dialog"
    >
      <div class="payment-dialog-content">
        <div class="payment-order-info">
          <h4>订单信息</h4>
          <p>订单号: {{ currentPaymentOrder?.orderNumber }}</p>
          <p>支付金额: <span class="payment-amount">¥{{ currentPaymentOrder?.finalAmount }}</span></p>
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
            <div
              class="payment-option"
              :class="{ active: selectedPaymentMethod === 'WECHAT' }"
              @click="selectPaymentMethod('WECHAT')"
            >
              <img src="../image/wechat.png" alt="微信支付" class="payment-logo">
              <span>微信支付</span>
              <i v-if="selectedPaymentMethod === 'WECHAT'" class="el-icon-check selected-icon"></i>
            </div>
          </div>
        </div>

        <div v-if="selectedPaymentMethod === 'ALIPAY'" class="payment-alipay-tip">
          <i class="el-icon-info"></i>
          <span>点击确认后，将跳转到支付宝支付页面</span>
        </div>

        <div v-if="selectedPaymentMethod === 'WECHAT'" class="payment-wechat-tip">
          <i class="el-icon-info"></i>
          <span>点击确认后，将跳转到微信支付页面</span>
        </div>

        <div v-if="paymentStatus" class="payment-status">
          <div v-if="paymentStatus === 'success'" class="status-success">
            <i class="el-icon-success status-icon"></i>
            <p>支付成功！</p>
          </div>
          <div v-else-if="paymentStatus === 'failed'" class="status-failed">
            <i class="el-icon-error status-icon"></i>
            <p>支付失败，请重试</p>
          </div>
        </div>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="paymentDialogVisible = false" :disabled="isPaying">取消</el-button>
        <el-button type="primary" @click="confirmPayment" :loading="isPaying">确认支付</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { format } from 'date-fns';

export default {
  name: 'OrderManagement',
  data() {
    return {
      // 筛选条件
      shopFilter: '',
      statusFilter: '',
      productTypeFilter: '',
      dateRange: [],
      searchKeyword: '',
      currentPage: 1,
      pageSize: 10,
      // 订单列表数据
      orderList: [],
      total: 0,
      loading: false,
      // 商家后台所需
      merchantId: null,
      shopId: null,
      // 管理后台：店铺列表
      shopList: [],
      // 弹窗控制
      detailDialogVisible: false,
      shipDialogVisible: false,
      paymentDialogVisible: false,
      shipLoading: false,
      isPaying: false,
      currentOrder: null,
      currentPaymentOrder: null,
      selectedPaymentMethod: 'ALIPAY',
      paymentStatus: null,
      shipForm: {
        shippingCompany: '',
        trackingNumber: ''
      }
    };
  },
  computed: {
    // 是否为商家后台（由路由 meta 控制）
    isMerchant() {
      return this.$route.meta && this.$route.meta.isMerchant === true;
    },

  },
  created() {
    this.initMerchantId();

    if (this.isMerchant) {
      this.fetchShopInfo();
    } else {
      this.fetchAllShops();
      // 管理后台订单接口需后端提供，此处调用用户订单示例，实际应开发管理员接口
      this.fetchOrders();
    }
  },
  methods: {
    // ------------------- 登录态处理 -------------------
    initMerchantId() {
      this.merchantId = this.$store?.state?.currentUser?.id || null;
      if (!this.merchantId) {
        try {
          const userStr = localStorage.getItem('user');
          if (userStr) {
            const user = JSON.parse(userStr);
            if (user && user.id) {
              this.merchantId = user.id;
              console.log('从 localStorage 恢复商家ID:', this.merchantId);
            }
          }
        } catch (e) {
          console.error('解析 localStorage user 失败', e);
        }
      }
    },

    // ------------------- 数据获取 -------------------
    async fetchShopInfo() {
      if (!this.merchantId) {
        this.$message.warning('未获取到商家信息');
        return;
      }
      try {
        const res = await this.$axios.get('/api/shop/info', { params: { userId: this.merchantId } });
        if (res.data.success && res.data.hasShop) {
          this.shopId = res.data.shopInfo.id;
          this.fetchOrders();
        } else {
          this.$message.warning('您尚未开通店铺');
        }
      } catch (error) {
        console.error('获取店铺信息失败', error);
        this.$message.error('获取店铺信息失败');
      }
    },

    async fetchAllShops() {
      try {
        const res = await this.$axios.get('/api/shop/admin/all-shops');
        if (res.data.success) {
          this.shopList = res.data.shopList || [];
        }
      } catch (error) {
        console.error('获取店铺列表失败', error);
      }
    },

    async fetchOrders() {
      this.loading = true;
      try {
        let url = '';
        const params = {
          page: this.currentPage - 1,
          size: this.pageSize
        };

        if (this.isMerchant) {
          url = '/api/orders/merchant';
          params.merchantId = this.merchantId;
          if (this.statusFilter) params.status = this.statusFilter;
        } else {
          // 管理后台：使用示例数据
          this.$message.info('管理后台订单查询接口待开发，当前展示示例数据');
          this.loading = false;
          
          // 提供示例订单数据
          this.orderList = [
            {
              id: 1,
              orderNumber: 'ORD20260225001',
              shopName: '音乐天堂',
              userName: '张三',
              items: [
                {
                  productName: '蓝牙耳机',
                  productType: 'equipment',
                  price: 299,
                  quantity: 1,
                  subtotal: 299
                }
              ],
              finalAmount: 299,
              createdAt: new Date().toISOString(),
              status: 'COMPLETED',
              refundStatus: 'none'
            },
            {
              id: 2,
              orderNumber: 'ORD20260225002',
              shopName: '乐器之家',
              userName: '李四',
              items: [
                {
                  productName: '吉他',
                  productType: 'instrument',
                  price: 1299,
                  quantity: 1,
                  subtotal: 1299
                }
              ],
              finalAmount: 1299,
              createdAt: new Date().toISOString(),
              status: 'PAID',
              refundStatus: 'none'
            },
            {
              id: 3,
              orderNumber: 'ORD20260225003',
              shopName: '数字音乐库',
              userName: '王五',
              items: [
                {
                  productName: '数字专辑',
                  productType: 'digital',
                  price: 99,
                  quantity: 2,
                  subtotal: 198
                }
              ],
              finalAmount: 198,
              createdAt: new Date().toISOString(),
              status: 'SHIPPED',
              refundStatus: 'none'
            }
          ];
          this.total = this.orderList.length;
          return;
        }

        const res = await this.$axios.get(url, { params });

        // 统一数据解析逻辑
        if (res.data) {
          let orders = [];
          if (res.data.content && Array.isArray(res.data.content)) {
            orders = res.data.content;
            this.total = res.data.totalElements || 0;
          } else if (res.data.data && Array.isArray(res.data.data)) {
            orders = res.data.data;
            this.total = res.data.total || 0;
          } else if (Array.isArray(res.data)) {
            orders = res.data;
            this.total = res.data.length;
          } else {
            this.orderList = [];
            this.total = 0;
            console.warn('未知API返回结构', res.data);
          }
          
          // 处理订单数据，确保每个订单都有userName字段
          this.orderList = orders.map(order => ({
            ...order,
            userName: order.userName || order.userName || order.username || order.name || '未知用户'
          }));
        } else {
          this.orderList = [];
          this.total = 0;
        }
      } catch (error) {
        console.error('获取订单列表失败', error);
        this.$message.error('订单加载失败：' + (error.response?.data?.message || error.message));
      } finally {
        this.loading = false;
      }
    },

    // ------------------- 操作事件 -------------------
    handleFilter() {
      this.currentPage = 1;
      this.fetchOrders();
    },

    resetFilter() {
      this.shopFilter = '';
      this.statusFilter = '';
      this.productTypeFilter = '';
      this.dateRange = [];
      this.searchKeyword = '';
      this.currentPage = 1;
      this.fetchOrders();
    },

    handleSizeChange(val) {
      this.pageSize = val;
      this.currentPage = 1;
      this.fetchOrders();
    },

    handleCurrentChange(val) {
      this.currentPage = val;
      this.fetchOrders();
    },

    handleViewDetail(order) {
      this.currentOrder = order;
      this.detailDialogVisible = true;
    },

    handleShip(order) {
      this.currentOrder = order;
      this.shipForm = { shippingCompany: '', trackingNumber: '' };
      this.shipDialogVisible = true;
    },

    async confirmShip() {
      if (!this.shipForm.shippingCompany) {
        this.$message.error('请选择物流公司');
        return;
      }
      if (!this.shipForm.trackingNumber) {
        this.$message.error('请输入物流单号');
        return;
      }
      this.shipLoading = true;
      try {
        const res = await this.$axios.post(`/api/orders/${this.currentOrder.id}/ship`, this.shipForm, {
          params: { merchantId: this.merchantId }
        });
        if (res.data) {
          this.$message.success('发货成功');
          // 添加订单发货通知
          this.$store.commit('addNotification', {
            type: 'transaction',
            title: '订单已发货',
            content: `您的订单 #${this.currentOrder.orderNumber} 已发货，物流公司：${this.shipForm.shippingCompany}，物流单号：${this.shipForm.trackingNumber}`,
            relatedId: this.currentOrder.id,
            relatedPath: `/orders/${this.currentOrder.id}`
          });
          this.shipDialogVisible = false;
          this.fetchOrders();
        }
      } catch (error) {
        console.error('发货失败', error);
        this.$message.error('发货失败：' + (error.response?.data?.message || error.message));
      } finally {
        this.shipLoading = false;
      }
    },

    // 退款审核处理
    handleRefund(order) {
      this.$confirm('请处理退款申请', '退款审核', {
        distinguishCancelAndClose: true,
        confirmButtonText: '同意退款',
        cancelButtonText: '拒绝',
        type: 'warning'
      }).then(() => {
        // 同意退款
        this.processRefund(order.id, true);
      }).catch((action) => {
        if (action === 'cancel') {
          // 拒绝退款：弹出输入框填写拒绝原因
          this.$prompt('请输入拒绝原因', '拒绝退款', {
            confirmButtonText: '确定',
            cancelButtonText: '取消'
          }).then(({ value }) => {
            this.processRefund(order.id, false, value);
          }).catch(() => {});
        }
      });
    },

    async processRefund(orderId, approve, rejectReason = '') {
      try {
        const res = await this.$axios.post(`/api/orders/${orderId}/refund-process`, {
          approve,
          rejectReason
        }, {
          params: { merchantId: this.merchantId }
        });
        if (res.data) {
          this.$message.success(approve ? '退款成功' : '已拒绝退款');
          this.fetchOrders();
        }
      } catch (error) {
        this.$message.error('操作失败：' + (error.response?.data?.message || error.message));
      }
    },

    handleComplete(order) {
      this.$confirm('确认订单已完成？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          const res = await this.$axios.put(`/api/orders/${order.id}/confirm`);
          if (res.data) {
            order.status = 'COMPLETED';
            this.$message.success('订单状态已更新为已完成');
          }
        } catch (error) {
          this.$message.error('操作失败');
        }
      }).catch(() => {});
    },

    handleCancel(order) {
      this.$confirm('确认取消该订单？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          const res = await this.$axios.put(`/api/orders/${order.id}/cancel`);
          if (res.data) {
            order.status = 'CANCELLED';
            this.$message.success('订单已取消');
          }
        } catch (error) {
          this.$message.error('取消失败');
        }
      }).catch(() => {});
    },

    // 支付相关方法
    showPaymentDialog(order) {
      this.currentPaymentOrder = order;
      this.selectedPaymentMethod = 'ALIPAY';
      this.paymentStatus = null;
      this.paymentDialogVisible = true;
    },

    handlePaymentDialogClose() {
      if (!this.isPaying) {
        this.paymentDialogVisible = false;
      }
    },

    selectPaymentMethod(method) {
      this.selectedPaymentMethod = method;
    },

    async confirmPayment() {
      if (!this.currentPaymentOrder) return;
      
      this.isPaying = true;
      try {
        // 调用支付接口
        const res = await this.$axios.post(`/api/orders/${this.currentPaymentOrder.id}/pay`, {
          paymentMethod: this.selectedPaymentMethod
        });
        
        if (res.data.success) {
          this.paymentStatus = 'success';
          this.$message.success('支付成功！');
          
          // 延迟关闭对话框并刷新订单列表
          setTimeout(() => {
            this.paymentDialogVisible = false;
            this.fetchOrders();
          }, 1500);
        } else {
          this.paymentStatus = 'failed';
          this.$message.error('支付失败，请重试');
        }
      } catch (error) {
        this.paymentStatus = 'failed';
        this.$message.error('支付失败：' + (error.response?.data?.message || error.message));
      } finally {
        this.isPaying = false;
      }
    },

    // ------------------- 格式化与映射 -------------------
    formatDate(date) {
      return date ? format(new Date(date), 'yyyy-MM-dd HH:mm:ss') : '';
    },

    getStatusType(status) {
      const map = {
        PENDING: 'warning',
        PAID: 'primary',
        SHIPPED: 'info',
        COMPLETED: 'success',
        CANCELLED: 'danger',
        REFUNDING: 'warning',
        REFUNDED: 'info'
      };
      return map[status] || 'info';
    },

    getStatusText(status) {
      const map = {
        PENDING: '待支付',
        PAID: '待发货',
        SHIPPED: '已发货',
        COMPLETED: '已完成',
        CANCELLED: '已取消',
        REFUNDING: '退款中',
        REFUNDED: '已退款'
      };
      return map[status] || status;
    },

    // 退款状态标签类型
    getRefundStatusType(refundStatus) {
      const map = {
        applying: 'warning',
        refunded: 'success',
        rejected: 'danger'
      };
      return map[refundStatus] || 'info';
    },

    // 退款状态显示文本
    getRefundStatusText(refundStatus) {
      const map = {
        applying: '退款申请中',
        refunded: '已退款',
        rejected: '退款被拒'
      };
      return map[refundStatus] || refundStatus;
    },

    // 商品类型映射（前端模拟）
    getProductTypeClass(item) {
      return item?.productType || 'digital';
    },

    getProductTypeText(item) {
      const map = {
        digital: '数字音乐',
        equipment: '音乐设备',
        instrument: '乐器',
        accessory: '音频配件',
        ticket: '演出票务'
      };
      return map[item?.productType] || '其他';
    }
  }
};
</script>

<style scoped>
/* 支付对话框样式 */
.payment-dialog-content {
  padding: 10px 0;
}

.payment-order-info {
  margin-bottom: 20px;
  padding: 15px;
  background: var(--color-bg-primary, #f5f7fa);
  border: 1px solid var(--color-border, #eaeaea);
  border-radius: 8px;
}

.payment-order-info h4 {
  margin: 0 0 10px 0;
  color: var(--color-text-primary, #333);
}

.payment-amount {
  font-size: 18px;
  font-weight: bold;
  color: var(--color-primary, #409EFF);
}

.payment-methods {
  margin-bottom: 20px;
}

.payment-methods h4 {
  margin: 0 0 15px 0;
  color: var(--color-text-primary, #333);
}

.payment-options {
  display: flex;
  gap: 15px;
}

.payment-option {
  flex: 1;
  border: 2px solid var(--color-border, #eaeaea);
  border-radius: 8px;
  padding: 15px;
  display: flex;
  align-items: center;
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
}

.payment-option:hover {
  border-color: var(--color-primary, #409EFF);
}

.payment-option.active {
  border-color: var(--color-primary, #409EFF);
  background: rgba(64, 158, 255, 0.1);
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
  color: var(--color-text-primary, #333);
}

.selected-icon {
  position: absolute;
  top: 10px;
  right: 10px;
  color: var(--color-primary, #409EFF);
  font-size: 16px;
}

.payment-alipay-tip,
.payment-wechat-tip {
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
  color: var(--color-success, #67C23A);
}

.status-failed .status-icon {
  color: var(--color-danger, #F56C6C);
}

.payment-status p {
  font-size: 16px;
  margin: 0;
  font-weight: 500;
  color: var(--color-text-primary, #333);
}
</style>

<style scoped>
/* 订单管理页面样式 - 优化版 */
.order-management {
  min-height: 100vh;
  padding: 20px;
  background-color: #f5f7fa;
  color: #333;
  transition: all 0.3s ease;
}

.page-header {
  margin-bottom: 30px;
  text-align: center;
}

.page-header h2 {
  font-size: 24px;
  font-weight: 600;
  color: #2c3e50;
  margin: 0;
}

.filter-bar {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 12px;
  margin-bottom: 20px;
  padding: 16px;
  background-color: #ffffff;
  border-radius: 10px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.filter-item {
  display: flex;
  align-items: center;
}

.date-filter {
  grid-column: span 2;
}

.search-filter {
  grid-column: span 2;
}

.button-group {
  display: flex;
  gap: 8px;
}

.filter-button {
  flex: 1;
}

.reset-button {
  flex: 1;
}

.table-container {
  margin-bottom: 20px;
  background-color: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

/* 商品信息样式优化 */
.product-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  max-height: 60px;
  overflow-y: auto;
  padding: 4px 0;
}

.product-type-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: 500;
  margin-bottom: 4px;
}

.product-type-tag.digital {
  background-color: #e3f2fd;
  color: #1976d2;
}

.product-type-tag.equipment {
  background-color: #e8f5e8;
  color: #388e3c;
}

.product-type-tag.instrument {
  background-color: #fff3e0;
  color: #f57c00;
}

.product-type-tag.accessory {
  background-color: #f3e5f5;
  color: #7b1fa2;
}

.product-type-tag.ticket {
  background-color: #fff3e0;
  color: #e65100;
}

.product-type-tag.other {
  background-color: #f5f5f5;
  color: #666666;
}

.product-name {
  font-weight: 500;
  line-height: 1.4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 180px;
}

.product-spec {
  font-size: 12px;
  color: #666;
}

.more-goods {
  font-size: 12px;
  color: #999;
  margin-top: 2px;
}

/* 操作按钮水平排列 */
.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  justify-content: center;
  align-items: center;
}

.action-btn {
  transition: all 0.3s ease;
  padding: 5px 8px; /* 使按钮更紧凑 */
  font-size: 12px;
  color: #ffffff !important;
}

.action-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.pagination {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  margin-top: 20px;
}

.order-detail {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.detail-section {
  border-bottom: 1px solid #eaeaea;
  padding-bottom: 15px;
}

.detail-section h3 {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 10px 0;
  color: #2c3e50;
}

.detail-section p {
  margin: 6px 0;
  line-height: 1.5;
}

@media (max-width: 1200px) {
  .filter-bar {
    grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  }
  .date-filter,
  .search-filter {
    grid-column: span 1;
  }
}

@media (max-width: 768px) {
  .order-management {
    padding: 10px;
  }
  .filter-bar {
    padding: 15px;
  }
  .button-group {
    flex-direction: column;
  }
  .pagination {
    justify-content: center;
  }
  .action-buttons {
    flex-direction: column; /* 移动端恢复垂直排列，避免按钮过挤 */
    align-items: center;
  }
  .action-btn {
    width: 80px;
    font-size: 11px;
  }
}

:deep(.el-loading-spinner) {
  margin-top: -40px;
}

:deep(.el-table) {
  border-radius: 8px;
  overflow: hidden;
}

:deep(.el-table__header-wrapper) {
  border-radius: 8px 8px 0 0;
}

:deep(.el-dialog__header) {
  background-color: #f8f9fa;
  border-bottom: 1px solid #eaeaea;
}

:deep(.el-dialog__body) {
  padding: 20px;
}

:deep(.el-dialog__footer) {
  padding: 15px 20px;
  border-top: 1px solid #eaeaea;
}

:deep(.el-tag) {
  margin-right: 4px;
}

:deep(.el-button--mini) {
  padding: 4px 8px;
  font-size: 12px;
  border-radius: 4px;
}

:deep(.el-button--primary) {
  border-color: #409EFF;
  background-color: #409EFF;
}

:deep(.el-button--success) {
  border-color: #67C23A;
  background-color: #67C23A;
}

:deep(.el-button--warning) {
  border-color: #E6A23C;
  background-color: #E6A23C;
}

:deep(.el-button--danger) {
  border-color: #F56C6C;
  background-color: #F56C6C;
}
</style>