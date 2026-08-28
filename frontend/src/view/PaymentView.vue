<template>
  <div class="payment-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <h1 class="page-title">确认订单信息</h1>
      <p class="page-desc">请确认并完成您的支付信息</p>
    </div>

    <!-- 支付加载遮罩 -->
    <div v-if="isPaying" class="payment-loading-overlay">
      <div class="payment-loading">
        <i class="el-icon-loading"></i>
        <p>{{ paymentTips }}</p>
      </div>
    </div>

    <!-- 主内容区 -->
    <main class="payment-content">
      <!-- 订单信息卡片 -->
      <section class="payment-card order-summary">
        <div class="card-header">
          <h2 class="card-title">订单摘要</h2>
          <span class="order-count">共{{ totalItems }}件商品</span>
        </div>
        <div class="card-body">
          <!-- 订单号（创建订单后显示） -->
          <div class="order-shop-info" v-if="orderItems.length > 0">
            <p class="order-number" v-if="createdOrder?.orderNumber">订单号: {{ createdOrder.orderNumber }}</p>
          </div>

          <div v-if="orderItems.length === 0" class="empty-cart">
            <i class="el-icon-shopping-cart-2 empty-icon"></i>
            <p class="empty-text">购物车为空</p>
            <button class="go-shop-btn" @click="goToShop">去购物</button>
          </div>
          <ul v-else class="order-items">
            <li class="order-item" v-for="(item, index) in orderItems" :key="index">
              <img :src="item.cover || 'https://picsum.photos/seed/default/80/80'" alt="商品封面" class="item-img" @error="onImageError($event)">
              <div class="item-info">
                <h3 class="item-name">{{ item.name || item.productName }}</h3>
                <!-- 新增品牌信息 -->
                <div v-if="item.brandName" class="item-brand">
                  <span>品牌：</span>
                  <router-link :to="`/brand/${item.brandId}`">{{ item.brandName }}</router-link>
                </div>
                <p class="item-price">单价: ¥{{ formatPrice(item.price) }}</p>
                <div class="item-attributes" v-if="item.selectedColor || item.selectedSize || item.selectedStyle || item.style || item.color || item.seat">
                  <span v-if="item.selectedStyle" class="item-attribute">{{ item.selectedStyle }}</span>
                  <span v-else-if="item.style" class="item-attribute">{{ item.style }}</span>
                  <span v-else-if="item.selectedColor" class="item-attribute">{{ getColorName(item.selectedColor) }}</span>
                  <span v-else-if="item.color" class="item-attribute">{{ getColorName(item.color) }}</span>
                  <span v-if="item.selectedSize" class="item-attribute">{{ item.selectedSize }}</span>
                  <span v-if="item.seat" class="item-attribute">{{ item.seat.area }}区 {{ item.seat.row }}排{{ item.seat.number }}座</span>
                </div>
              </div>
              <div class="item-quantity-price">
                <span class="item-quantity">×{{ item.quantity }}</span>
                <span class="item-subtotal">¥{{ formatPrice(item.price * item.quantity) }}</span>
              </div>
            </li>
          </ul>
        </div>
      </section>

      <!-- 地址信息卡片 -->
      <section class="payment-card address-card">
        <div class="card-header">
          <h2 class="card-title">收货地址</h2>
          <button class="manage-address" @click="showAddressSelector = true">管理地址</button>
        </div>
        <div class="card-body">
          <div v-if="selectedAddress" class="address-details">
            <div class="recipient-info">
              <span class="recipient-name">{{ selectedAddress.name }}</span>
              <span class="recipient-phone">{{ selectedAddress.phone }}</span>
              <span class="default-tag" v-if="selectedAddress.isDefault">默认</span>
            </div>
            <p class="address-text">{{ selectedAddress.province }} {{ selectedAddress.city }} {{ selectedAddress.detail }}</p>
            <button class="edit-address" @click="editAddress(selectedAddress)">修改</button>
          </div>
          <div v-else class="no-address">
            <i class="el-icon-location-outline address-icon"></i>
            <p class="no-address-text">暂无收货地址</p>
            <button class="add-address-btn" @click="addNewAddress">添加地址</button>
          </div>
        </div>
      </section>

      <!-- 支付信息区域 -->
      <div class="payment-sidebar">
        <!-- 支付方式选择 -->
        <section class="payment-card payment-methods">
          <div class="card-header">
            <h2 class="card-title">选择支付方式</h2>
          </div>
          <div class="card-body">
            <div class="payment-option"
                 :class="{ active: selectedPaymentMethod === 'ALIPAY' }"
                 @click="selectedPaymentMethod = 'ALIPAY'">
              <div class="method-icon alipay-icon">
                <i class="el-icon-eleme"></i>
              </div>
              <div class="method-info">
                <h3 class="method-name">支付宝</h3>
                <p class="method-desc">安全快捷的支付方式</p>
              </div>
              <div class="method-check">
                <i class="el-icon-check" v-if="selectedPaymentMethod === 'ALIPAY'"></i>
              </div>
            </div>

            <!-- 待支付选项 -->
            <div class="payment-option"
                 :class="{ active: selectedPaymentMethod === 'PENDING' }"
                 @click="selectedPaymentMethod = 'PENDING'">
              <div class="method-icon pending-icon">
                <i class="el-icon-time"></i>
              </div>
              <div class="method-info">
                <h3 class="method-name">稍后支付</h3>
                <p class="method-desc">先生成订单，稍后支付</p>
              </div>
              <div class="method-check">
                <i class="el-icon-check" v-if="selectedPaymentMethod === 'PENDING'"></i>
              </div>
            </div>
            
            <!-- 到付选项 -->
            <div class="payment-option"
                 :class="{ active: selectedPaymentMethod === 'COD' }"
                 @click="selectedPaymentMethod = 'COD'">
              <div class="method-icon cod-icon">
                <i class="el-icon-receiving"></i>
              </div>
              <div class="method-info">
                <h3 class="method-name">货到付款</h3>
                <p class="method-desc">先收货后付款，安全放心</p>
              </div>
              <div class="method-check">
                <i class="el-icon-check" v-if="selectedPaymentMethod === 'COD'"></i>
              </div>
            </div>
          </div>
        </section>

        <!-- 价格详情 -->
        <section class="payment-card price-summary">
          <div class="card-header">
            <h2 class="card-title">价格总计</h2>
          </div>
          <div class="card-body">
            <div class="price-item">
              <span class="price-label">商品总价:</span>
              <span class="price-value">¥{{ formatPrice(subtotal) }}</span>
            </div>
            <div class="price-item">
              <span class="price-label">优惠金额:</span>
              <span class="price-value discount">-¥{{ formatPrice(discount) }}</span>
            </div>
            <div class="price-item">
              <span class="price-label">运费:</span>
              <span class="price-value">¥{{ formatPrice(shippingFee) }}</span>
            </div>
            <div class="price-item total-price">
              <span class="price-label">实付款:</span>
              <span class="price-value total-amount">¥{{ formatPrice(totalPrice) }}</span>
            </div>
          </div>
        </section>

        <!-- 待支付提示 -->
        <section class="payment-card pending-payment-tip" v-if="selectedPaymentMethod === 'PENDING'">
          <div class="card-body">
            <div class="tip-content">
              <i class="el-icon-info tip-icon"></i>
              <div class="tip-text">
                <h3>待支付说明</h3>
                <p>选择"稍后支付"将只创建订单，不进行实际支付。</p>
                <p>订单创建后，请在24小时内完成支付，否则订单会自动取消。</p>
                <p>您可以在"我的订单"页面找到待支付订单并完成支付。</p>
              </div>
            </div>
          </div>
        </section>

        <!-- 操作按钮 -->
        <div class="action-buttons">
          <button class="cancel-btn" @click="goBack">返回购物车</button>
          <button class="pay-btn"
                  :class="{
                    disabled: !selectedAddress || orderItems.length === 0,
                    'pending-btn': selectedPaymentMethod === 'PENDING'
                  }"
                  :disabled="!selectedAddress || orderItems.length === 0 || isPaying"
                  @click="makePayment">
            <span v-if="isPaying">处理中...</span>
            <span v-else>
              {{ selectedPaymentMethod === 'PENDING' ? '确认订单' : '立即支付' }}
            </span>
          </button>
        </div>

        <!-- 支付提示 -->
        <div v-if="paymentTips && !isPaying" class="payment-tips">
          <i class="el-icon-info"></i>
          <span>{{ paymentTips }}</span>
        </div>
      </div>
    </main>

    <!-- 地址选择器对话框 -->
    <el-dialog
      :title="addressDialogTitle"
      :visible.sync="showAddressSelector"
      width="600px"
      :before-close="handleAddressDialogClose"
    >
      <div class="dialog-content">
        <div class="address-list">
          <div
            v-for="address in addressList"
            :key="address.id"
            class="address-option"
            :class="{ 'selected': selectedAddress && selectedAddress.id === address.id }"
          >
            <div class="address-info" @click="selectAddress(address)">
              <div class="recipient">
                <span class="name">{{ address.name }}</span>
                <span class="phone">{{ address.phone }}</span>
                <span v-if="address.isDefault" class="default-tag">默认</span>
              </div>
              <div class="address-detail">{{ address.province }} {{ address.city }} {{ address.detail }}</div>
            </div>
            <div class="address-actions">
              <button class="edit-btn" @click="editAddress(address)">编辑</button>
              <button class="default-btn" @click="setDefaultAddress(address)" v-if="!address.isDefault">设为默认</button>
              <button class="delete-btn" @click="deleteAddress(address)">删除</button>
            </div>
          </div>
        </div>

        <button class="add-new-address" @click="addNewAddress">
          <i class="el-icon-plus"></i> 添加新地址
        </button>
      </div>

      <span slot="footer" class="dialog-footer">
        <el-button @click="showAddressSelector = false">取消</el-button>
        <el-button type="primary" @click="confirmAddressSelection">确定</el-button>
      </span>
    </el-dialog>

    <!-- 地址编辑对话框 -->
    <el-dialog
      :title="isEditingAddress ? '编辑地址' : '添加新地址'"
      :visible.sync="showAddressEditor"
      width="500px"
    >
      <el-form :model="addressForm" :rules="addressRules" ref="addressForm" label-width="80px">
        <el-form-item label="收货人" prop="name">
          <el-input v-model="addressForm.name" placeholder="请输入收货人姓名"></el-input>
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="addressForm.phone" placeholder="请输入手机号码"></el-input>
        </el-form-item>

        <!-- 省市选择（可根据实际情况替换为级联选择器） -->
        <el-form-item label="省/市" required>
          <el-row :gutter="10">
            <el-col :span="10">
              <el-select v-model="addressForm.province" placeholder="省" style="width:100%">
                <!-- 实际项目中应加载真实数据，这里仅示例 -->
                <el-option label="北京市" value="北京市"></el-option>
                <el-option label="上海市" value="上海市"></el-option>
                <el-option label="广东省" value="广东省"></el-option>
                <el-option label="江苏省" value="江苏省"></el-option>
                <el-option label="浙江省" value="浙江省"></el-option>
              </el-select>
            </el-col>
            <el-col :span="10">
              <el-select v-model="addressForm.city" placeholder="市" style="width:100%">
                <el-option label="北京市" value="北京市"></el-option>
                <el-option label="上海市" value="上海市"></el-option>
                <el-option label="广州市" value="广州市"></el-option>
                <el-option label="深圳市" value="深圳市"></el-option>
                <el-option label="南京市" value="南京市"></el-option>
              </el-select>
            </el-col>
            <el-col :span="4">
              <el-button type="text" @click="autoFillLocation" :loading="locating">定位</el-button>
            </el-col>
          </el-row>
        </el-form-item>

        <el-form-item label="详细地址" prop="detail">
          <el-input
            type="textarea"
            v-model="addressForm.detail"
            placeholder="请输入详细地址（如街道、门牌号）"
            :rows="2"
          ></el-input>
        </el-form-item>

        <el-form-item>
          <el-checkbox v-model="addressForm.isDefault">设为默认地址</el-checkbox>
        </el-form-item>
      </el-form>

      <span slot="footer" class="dialog-footer">
        <el-button @click="showAddressEditor = false">取消</el-button>
        <el-button type="primary" @click="saveAddress">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import axios from 'axios';

const apiClient = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json'
  }
});

export default {
  name: 'PaymentView',
  data() {
    const validatePhone = (rule, value, callback) => {
      if (!value) {
        callback(new Error('请输入手机号码'));
      } else if (!/^1[3-9]\d{9}$/.test(value)) {
        callback(new Error('手机号码格式不正确'));
      } else {
        callback();
      }
    };

    // 从localStorage的user对象中获取用户ID
    const getUserIdFromLocalStorage = () => {
      try {
        const userStr = localStorage.getItem('user');
        if (userStr) {
          const user = JSON.parse(userStr);
          if (user.id) return user.id;
          if (user.userId) return user.userId;
          if (user.user_id) return user.user_id;
        }
        return '1'; // 默认值
      } catch (error) {
        console.error('解析用户信息失败:', error);
        return '1';
      }
    };

    return {
      selectedPaymentMethod: 'ALIPAY',
      totalPrice: 0,
      subtotal: 0,
      discount: 0.00,
      shippingFee: 0.00,
      isPaying: false,
      showAddressSelector: false,
      showAddressEditor: false,
      isEditingAddress: false,
      selectedAddress: null,
      editingAddressId: null,
      // 地址表单拆分为省市区详细字段
      addressForm: {
        name: '',
        phone: '',
        province: '',
        city: '',
        district: '',
        detail: '',
        isDefault: false
      },
      locating: false, // 定位加载状态
      addressRules: {
        name: [
          { required: true, message: '请输入收货人姓名', trigger: 'blur' },
          { min: 2, max: 10, message: '姓名长度在 2 到 10 个字符', trigger: 'blur' }
        ],
        phone: [
          { required: true, validator: validatePhone, trigger: 'blur' }
        ],
        detail: [
          { required: true, message: '请输入详细地址', trigger: 'blur' },
          { min: 5, max: 100, message: '地址长度在 5 到 100 个字符', trigger: 'blur' }
        ]
        // 省市区为非表单字段校验，可通过表单整体校验或单独处理，此处略
      },
      addressList: [],
      orderItems: [],
      cartItemIds: [],
      userId: getUserIdFromLocalStorage(),
      paymentTips: '',
      createdOrder: null,
      orderType: 'cart' // cart: 购物车结算, direct: 立即购买
    };
  },
  computed: {
    totalItems() {
      return this.orderItems.reduce((total, item) => total + (item.quantity || 1), 0);
    },
    addressDialogTitle() {
      return this.selectedAddress ? '选择收货地址' : '管理收货地址';
    },
    shopName() {
      if (this.orderItems && this.orderItems.length > 0) {
        // 尝试从多个可能的字段中获取店铺名称
        return this.orderItems[0].shopName || 
               this.orderItems[0].shop_name || 
               this.orderItems[0].storeName || 
               this.orderItems[0].store_name || 
               'SoundScape';
      }
      return 'SoundScape';
    },
  },
  created() {
    this.initData();
  },
  methods: {
    async initData() {
      // 从localStorage的user对象中获取用户ID
      try {
        const userStr = localStorage.getItem('user');
        if (userStr) {
          const user = JSON.parse(userStr);
          if (user.id) this.userId = user.id;
          else if (user.userId) this.userId = user.userId;
          else if (user.user_id) this.userId = user.user_id;
        }
      } catch (error) {
        console.error('解析用户信息失败:', error);
        this.userId = '1';
      }

      // 从sessionStorage加载结算数据
      const checkoutData = sessionStorage.getItem('checkoutData');
      const buyNowData = sessionStorage.getItem('buyNowData');

      const dataToParse = checkoutData || buyNowData;

      if (dataToParse) {
        await this.parseCheckoutData(dataToParse);
      } else if (this.$route.params.productId) {
        this.parseSingleProductData();
      } else {
        this.loadFromLocalStorage();
      }

      if (this.orderItems.length === 0) {
        console.warn('未找到订单商品数据');
      }

      await this.loadAddresses(); // 从后端加载真实地址
    },

    // 解析结算数据
    async parseCheckoutData(dataString) {
      try {
        const data = typeof dataString === 'string' ? JSON.parse(dataString) : dataString;

        if (data.source === 'buyNow' || data.type === 'single') {
          this.orderType = 'direct';
          this.orderItems = data.items || [];
          this.totalPrice = data.totalPrice || this.calculateTotalPrice();
          this.subtotal = this.totalPrice;
        } else if (data.type === 'cart') {
          this.orderType = 'cart';
          this.orderItems = data.items || [];
          this.cartItemIds = data.cartItemIds || [];
          this.totalPrice = parseFloat(data.totalPrice) || this.calculateTotalPrice();
          this.subtotal = this.totalPrice;
        } else if (data.type === 'direct') {
          this.orderType = 'direct';
          this.orderItems = data.items || [];
          this.totalPrice = data.totalPrice || this.calculateTotalPrice();
          this.subtotal = this.totalPrice;
        }
      } catch (error) {
        console.error('解析结算数据失败:', error);
        this.loadFromLocalStorage();
      }
    },

    parseSingleProductData() {
      const params = this.$route.params;
      const singleItem = {
        id: params.productId,
        productId: params.productId,
        name: params.productName,
        cover: params.productCover,
        price: parseFloat(params.price) || 0,
        quantity: parseInt(params.quantity) || 1,
        selectedColor: params.selectedColor,
        selectedSize: params.selectedSize,
        variantId: params.variantId
      };
      this.orderItems = [singleItem];
      this.orderType = 'direct';
      this.totalPrice = this.calculateTotalPrice();
      this.subtotal = this.totalPrice;
    },

    loadFromLocalStorage() {
      const cartItems = localStorage.getItem('cartItems');
      const cartItemIds = localStorage.getItem('cartItemIds');
      if (cartItems) {
        this.orderItems = JSON.parse(cartItems);
        this.orderType = 'cart';
        if (cartItemIds) {
          this.cartItemIds = JSON.parse(cartItemIds);
        } else {
          this.cartItemIds = this.orderItems
            .filter(item => item.cartItemId)
            .map(item => item.cartItemId);
        }
      }
      const totalPrice = localStorage.getItem('cartTotalPrice');
      if (totalPrice) {
        this.totalPrice = parseFloat(totalPrice);
        this.subtotal = this.totalPrice + this.discount - this.shippingFee;
      } else {
        this.totalPrice = this.calculateTotalPrice();
        this.subtotal = this.totalPrice;
      }
    },

    calculateTotalPrice() {
      return this.orderItems.reduce((total, item) => {
        return total + (item.price || 0) * (item.quantity || 1);
      }, 0);
    },

    // 验证订单项数据
    validateOrderItems() {
      if (!this.orderItems || this.orderItems.length === 0) {
        throw new Error('订单商品为空');
      }
      for (const item of this.orderItems) {
        const productId = item.productId || item.eventId || (item.id && !isNaN(item.id) ? item.id : null);
        if (!productId) {
          throw new Error(`商品 "${item.name || item.productName}" 的商品ID缺失`);
        }
        if (!item.quantity || item.quantity < 1) {
          item.quantity = 1;
        }
        if (!item.price) {
          item.price = 0;
        }
        if (!item.productName) {
          item.productName = item.name || `商品${productId}`;
        }
        if (!item.cover) {
          item.cover = 'https://picsum.photos/seed/default/300/300';
        }
      }
      return true;
    },

    // 从后端加载地址列表
    async loadAddresses() {
      try {
        const response = await apiClient.get('/addresses', { params: { userId: this.userId } });
        this.addressList = response.data; // 假设后端返回数组
        this.selectedAddress = this.addressList.find(addr => addr.isDefault) || this.addressList[0];
      } catch (error) {
        console.error('加载地址失败:', error);
        this.$message.error('加载地址失败，请稍后重试');
      }
    },

    selectAddress(address) {
      this.selectedAddress = address;
    },

    confirmAddressSelection() {
      this.showAddressSelector = false;
    },

    handleAddressDialogClose(done) {
      if (!this.selectedAddress && this.addressList.length > 0) {
        this.$confirm('您还没有选择地址，确定要关闭吗？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => done()).catch(() => {});
      } else {
        done();
      }
    },

    addNewAddress() {
      this.isEditingAddress = false;
      this.editingAddressId = null;
      this.addressForm = { name: '', phone: '', province: '', city: '', district: '', detail: '', isDefault: false };
      this.showAddressEditor = true;
      this.showAddressSelector = false;
      this.$nextTick(() => this.$refs.addressForm?.clearValidate());
      // 自动定位（可选）
      this.autoFillLocation();
    },

    editAddress(address) {
      this.isEditingAddress = true;
      this.editingAddressId = address.id;
      this.addressForm = {
        name: address.name,
        phone: address.phone,
        province: address.province,
        city: address.city,
        district: address.district,
        detail: address.detail,
        isDefault: address.isDefault
      };
      this.showAddressEditor = true;
      this.showAddressSelector = false;
    },

    // 保存地址（新增或修改）
    saveAddress() {
      this.$refs.addressForm.validate(async (valid) => {
        if (!valid) return;
        try {
          let response;
          if (this.isEditingAddress) {
            response = await apiClient.put(`/addresses/${this.editingAddressId}`, this.addressForm, { params: { userId: this.userId } });
          } else {
            response = await apiClient.post('/addresses', this.addressForm, { params: { userId: this.userId } });
          }
          if (response.status === 200 || response.status === 201) {
            this.$message.success(this.isEditingAddress ? '地址修改成功' : '地址添加成功');
            this.showAddressEditor = false;
            await this.loadAddresses(); // 重新加载列表
          }
        } catch (error) {
          console.error('保存地址失败:', error);
          this.$message.error('操作失败，请稍后重试');
        }
      });
    },

    // 删除地址
    deleteAddress(address) {
      this.$confirm('确定要删除这个地址吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          await apiClient.delete(`/addresses/${address.id}`, { params: { userId: this.userId } });
          this.$message.success('地址删除成功');
          await this.loadAddresses();
        } catch (error) {
          console.error('删除地址失败:', error);
          this.$message.error('删除失败，请稍后重试');
        }
      }).catch(() => {});
    },

    // 设为默认地址
    async setDefaultAddress(address) {
      try {
        await apiClient.put(`/addresses/${address.id}/default`, {}, { params: { userId: this.userId } });
        this.$message.success('已设为默认地址');
        await this.loadAddresses();
      } catch (error) {
        console.error('设置默认地址失败:', error);
        this.$message.error('操作失败，请稍后重试');
      }
    },

    // 自动定位
    async autoFillLocation() {
      this.locating = true;
      try {
        const response = await apiClient.get('/location/current');
        const res = response.data;
        if (res.success) {
          this.addressForm.province = res.province;
          this.addressForm.city = res.city;
          this.$message.success(`已定位到 ${res.province} ${res.city}`);
        } else {
          this.$message.warning('自动定位失败：' + (res.message || '未知错误'));
        }
      } catch (error) {
        console.error('定位失败:', error);
        this.$message.error('定位服务异常');
      } finally {
        this.locating = false;
      }
    },

    formatPrice(price) {
      return parseFloat(price || 0).toFixed(2);
    },

    // 将颜色代码转换为友好的颜色名称
    getColorName(colorCode) {
      if (!colorCode) return colorCode;
      
      const normalizedColor = colorCode.trim().toUpperCase();
      
      const colorMap = {
        '#C0C0C0': '银色',
        '#000000': '黑色',
        '#FFFFFF': '白色',
        '#FF0000': '红色',
        '#0000FF': '蓝色',
        '#008000': '绿色',
        '#FFFF00': '黄色',
        '#FFA500': '橙色',
        '#800080': '紫色',
        '#FFC0CB': '粉色',
        '#1E90FF': '道奇蓝',
        '#32CD32': '酸橙绿',
        '#FF6347': '番茄红',
        '#4682B4': '钢蓝色',
        '#FFD700': '金色',
        '#9370DB': '中紫色',
        '#20B2AA': '浅海绿',
        '#FF69B4': '热粉色',
        '#87CEFA': '浅天蓝色',
        '#3CB371': '中等海绿色'
      };
      return colorMap[normalizedColor] || normalizedColor;
    },

    // 处理属性对象，转换为友好的文本
    getAttributeText(attributes) {
      if (!attributes) return '';
      
      if (attributes.color) {
        return this.getColorName(attributes.color);
      }
      
      if (attributes.size) {
        return attributes.size;
      }
      
      if (attributes.style) {
        return attributes.style;
      }
      
      return JSON.stringify(attributes);
    },

    // 处理图片加载错误
    onImageError(event) {
      event.target.src = 'https://picsum.photos/seed/default/80/80';
    },



    goBack() {
      this.$router.go(-1);
    },

    goToShop() {
      this.$router.push({ name: 'Shop' });
    },

    // 主要支付方法
    

    async makePayment() {
      if (!this.selectedAddress) {
        this.$message.error('请选择收货地址');
        return;
      }
      if (this.orderItems.length === 0) {
        this.$message.error('购物车为空');
        return;
      }

      this.isPaying = true;
      this.paymentTips = '正在创建订单...';

      try {
        this.validateOrderItems();

        const orderRequest = {
          userId: this.userId,
          addressId: this.selectedAddress.id,
          paymentMethod: this.selectedPaymentMethod,
          items: this.orderItems.map(item => {
            const productId = item.productId || item.eventId || (item.id && !isNaN(item.id) ? Number(item.id) : null);
            if (!productId) {
              throw new Error(`商品 "${item.name || item.productName}" 缺少商品ID`);
            }
            return {
              productId: productId,
              productName: item.name || item.productName,
              cover: item.cover,
              price: item.price,
              quantity: item.quantity || 1,
              selectedColor: item.selectedColor || null,
              selectedSize: item.selectedSize || null,
              variantId: item.variantId || null,
              seat: item.seat || null
            };
          })
        };

        const response = await apiClient.post('/orders/create-from-frontend', orderRequest);
        const result = response.data;

        if (!result.success || !result.orders || result.orders.length === 0) {
          throw new Error(result.message || '订单创建失败');
        }

        const order = result.orders[0];
        if (result.orders.length > 1) {
          this.$message.info(`订单创建成功，共 ${result.orders.length} 个子订单，请前往订单列表分别支付。`);
        } else {
          this.$message.success('订单创建成功！');
        }

        // 订单创建成功后，清理购物车和结算数据
        if (this.orderType === 'cart') {
          localStorage.removeItem('cartItems');
          localStorage.removeItem('cartItemIds');
          localStorage.removeItem('cartTotalPrice');
        }
        sessionStorage.removeItem('checkoutData');
        sessionStorage.removeItem('buyNowData');

        // 根据支付方式决定下一步操作
        if (this.selectedPaymentMethod === 'ALIPAY') {
          setTimeout(() => {
            // 跳转到支付宝支付页面，并指定回调地址
            const returnUrl = encodeURIComponent('/orders?paymentSuccess=true&orderNumber=' + order.orderNumber);
            window.location.href = `/api/alipay/pay/${order.orderNumber}?returnUrl=${returnUrl}`;
          }, 1500);
        } else if (this.selectedPaymentMethod === 'COD') {
          setTimeout(() => {
            this.$router.push({
              name: 'Orders',
              query: { orderCreated: true, orderId: order.id, paymentMethod: 'COD' }
            });
          }, 1500);
        } else {
          setTimeout(() => {
            this.$router.push({
              name: 'Orders',
              query: { orderCreated: true, orderId: order.id }
            });
          }, 1500);
        }

      } catch (error) {
        console.error('支付流程失败:', error);
        this.paymentTips = '订单创建失败: ' + error.message;
        this.$message.error('订单创建失败: ' + error.message);
      } finally {
        this.isPaying = false;
      }
    }
  }
};
</script>

<style scoped>
.payment-page {
  min-height: 100vh;
  background-color: #f5f7fa;
  color: #333;
  font-size: 14px;
}

.page-header {
  text-align: center;
  padding: 32px 24px 20px;
  background-color: #fff;
  max-width: 1200px;
  margin: 0 auto;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  border-radius: 12px;
  margin-bottom: 24px;
  position: relative;
  overflow: hidden;
}

.page-header::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg, #1677ff, #36cfc9);
}

.page-title {
  font-size: 22px;
  font-weight: 600;
  margin: 0 0 10px 0;
  color: #333;
}

.page-desc {
  font-size: 14px;
  color: #999;
  margin: 0;
}

/* 支付加载遮罩 */
.payment-loading-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(255, 255, 255, 0.8);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 9999;
}

.payment-loading {
  text-align: center;
  background: white;
  padding: 40px;
  border-radius: 10px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

.payment-loading i {
  font-size: 40px;
  color: #1677ff;
  margin-bottom: 20px;
}

.payment-loading p {
  font-size: 16px;
  color: #333;
  margin: 0;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .page-header {
    padding: 20px 16px 12px;
    margin: 0 20px 20px;
  }

  .page-title {
    font-size: 18px;
  }

  .page-desc {
    font-size: 12px;
  }
}

.payment-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
  display: grid;
  grid-template-columns: 1fr 380px;
  gap: 24px;
}

/* 增强布局稳定性 */
@media (min-width: 992px) and (max-width: 1200px) {
  .payment-content {
    grid-template-columns: 1fr 340px;
  }
}

.payment-card {
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  margin-bottom: 16px;
  transition: box-shadow 0.3s ease;
}

.payment-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
}

.order-shop-info {
  padding: 12px 0;
  border-bottom: 1px solid #f0f0f0;
  margin-bottom: 16px;
}

.shop-name {
  font-size: 14px;
  color: #333;
  margin-bottom: 8px;
  font-weight: 500;
}

.order-number {
  font-size: 14px;
  color: #666;
  margin-bottom: 0;
}

.card-header {
  padding: 16px 20px;
  border-bottom: 1px solid #f5f5f5;
  display: flex;
  justify-content: space-between;
  align-items: center;
  background-color: #fafafa;
  border-radius: 12px 12px 0 0;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0;
}

.order-count {
  font-size: 14px;
  color: #999;
}

.card-body {
  padding: 20px;
}

/* 订单摘要卡片特殊样式 */
.order-summary .card-body {
  padding: 24px 20px;
}

.empty-cart {
  text-align: center;
  padding: 40px 20px;
}

.empty-icon {
  font-size: 48px;
  color: #ccc;
  margin-bottom: 16px;
}

.empty-text {
  color: #999;
  margin: 0 0 20px 0;
}

.go-shop-btn {
  background-color: #1677ff;
  color: #fff;
  border: none;
  padding: 8px 24px;
  border-radius: 4px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.go-shop-btn:hover {
  background-color: #0f62d9;
}

.order-items {
  list-style: none;
  margin: 0;
  padding: 0;
}

.order-item {
  display: flex;
  align-items: flex-start;
  padding: 16px 0;
  border-bottom: 1px solid #f8f8f8;
  transition: background-color 0.2s ease;
}

.order-item:hover {
  background-color: #fafafa;
  border-radius: 8px;
  margin: 0 -12px;
  padding-left: 12px;
  padding-right: 12px;
}

.order-item:last-child {
  border-bottom: none;
}

.item-img {
  width: 88px;
  height: 88px;
  object-fit: cover;
  border-radius: 8px;
  margin-right: 16px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.08);
  transition: transform 0.2s ease;
}

.order-item:hover .item-img {
  transform: scale(1.02);
}

.item-info {
  flex: 1;
}

.item-name {
  font-weight: 500;
  margin: 0 0 8px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-brand {
  font-size: 13px;
  color: #666;
  margin: 4px 0;
}

.item-brand a {
  color: #1677ff;
  text-decoration: none;
  transition: color 0.2s;
}

.item-brand a:hover {
  color: #0f62d9;
  text-decoration: underline;
}

.item-price {
  font-size: 14px;
  color: #666;
  margin: 0 0 8px 0;
}

.item-attributes {
  display: flex;
  gap: 8px;
}

.item-attribute {
  padding: 2px 8px;
  background: #f5f7fa;
  border-radius: 4px;
  font-size: 12px;
  color: #666;
}

.item-quantity-price {
  text-align: right;
  min-width: 90px;
  padding-top: 4px;
}

.item-quantity {
  display: block;
  font-size: 14px;
  color: #666;
  margin-bottom: 4px;
}

.item-subtotal {
  display: block;
  font-weight: 600;
  color: #f53f3f;
}

.manage-address {
  background: none;
  border: none;
  color: #1677ff;
  font-size: 14px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: background-color 0.2s;
}

.manage-address:hover {
  background-color: rgba(22, 119, 255, 0.1);
}

.address-details {
  position: relative;
  padding: 12px 0;
}

.recipient-info {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f8f8f8;
}

.recipient-name {
  font-weight: 500;
}

.recipient-phone {
  color: #666;
}

.default-tag {
  background-color: #fff1f0;
  color: #f53f3f;
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 12px;
}

.address-text {
  margin: 0 0 12px 0;
  color: #333;
  line-height: 1.6;
  font-size: 14px;
  padding-right: 80px;
}

.edit-address {
  position: absolute;
  right: 0;
  top: 12px;
  background: none;
  border: 1px solid #e5e6eb;
  color: #666;
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
}

.edit-address:hover {
  border-color: #1677ff;
  color: #1677ff;
}

.no-address {
  text-align: center;
  padding: 30px 0;
}

.address-icon {
  font-size: 48px;
  color: #ccc;
  margin-bottom: 16px;
}

.no-address-text {
  color: #999;
  margin: 0 0 20px 0;
}

.add-address-btn {
  background-color: #1677ff;
  color: #fff;
  border: none;
  padding: 8px 24px;
  border-radius: 4px;
  cursor: pointer;
  transition: background-color 0.2s;
}

.add-address-btn:hover {
  background-color: #0f62d9;
}

.payment-methods .card-body {
  padding: 10px 20px;
}

.payment-option {
  display: flex;
  align-items: center;
  padding: 16px 20px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
  margin-bottom: 12px;
  border: 1px solid #f0f0f0;
  background-color: #fff;
}

.payment-option:hover {
  border-color: #e0e0e0;
  background-color: #fafafa;
  transform: translateY(-1px);
}

.payment-option.active {
  background-color: rgba(22, 119, 255, 0.05);
  border-color: #1677ff;
  box-shadow: 0 2px 4px rgba(22, 119, 255, 0.1);
}

.payment-option:last-child {
  margin-bottom: 0;
}

.method-icon {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
  font-size: 20px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  transition: transform 0.2s ease;
}

.payment-option:hover .method-icon {
  transform: scale(1.05);
}

.alipay-icon {
  background-color: #1677ff;
  color: white;
}

.pending-icon {
  background-color: #ff9800;
  color: white;
}

.cod-icon {
  background-color: #4caf50;
  color: white;
}

.method-info {
  flex: 1;
}

.method-name {
  font-weight: 500;
  margin: 0 0 4px 0;
}

.method-desc {
  font-size: 12px;
  color: #999;
  margin: 0;
}

.method-check {
  color: #1677ff;
  font-size: 18px;
}

.price-summary .card-body {
  padding: 16px 20px;
}

.price-item {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
  align-items: center;
}

.price-label {
  color: #666;
}

.price-value {
  font-weight: 500;
}

.discount {
  color: #f53f3f;
}

.total-price {
  padding-top: 16px;
  margin-top: 16px;
  border-top: 1px dashed #e8e8e8;
}

.total-price .price-label {
  font-size: 15px;
}

.total-amount {
  font-size: 20px;
  font-weight: 700;
  color: #f53f3f;
}

.pending-payment-tip {
  background-color: rgba(255, 152, 0, 0.05);
  border: 1px solid rgba(255, 152, 0, 0.2);
}

.tip-content {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.tip-icon {
  font-size: 24px;
  color: #ff9800;
  flex-shrink: 0;
  margin-top: 2px;
}

.tip-text {
  flex: 1;
}

.tip-text h3 {
  margin: 0 0 8px 0;
  color: #333;
  font-size: 16px;
}

.tip-text p {
  margin: 0 0 6px 0;
  color: #666;
  font-size: 14px;
  line-height: 1.5;
}

.tip-text p:last-child {
  margin-bottom: 0;
}

.action-buttons {
  display: flex;
  gap: 16px;
  margin-bottom: 20px;
  padding: 20px;
  background-color: #fafafa;
  border-radius: 12px;
  margin-top: 16px;
}

.cancel-btn {
  flex: 1;
  background-color: #fff;
  border: 1px solid #e5e6eb;
  color: #666;
  padding: 14px 0;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 500;
  font-size: 15px;
  transition: all 0.3s ease;
}

.cancel-btn:hover {
  background-color: #f8f9fa;
  border-color: #d0d3d9;
  transform: translateY(-1px);
}

.pay-btn {
  flex: 2;
  background-color: #1677ff;
  color: #fff;
  border: none;
  padding: 14px 0;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 600;
  font-size: 16px;
  transition: all 0.3s ease;
  box-shadow: 0 2px 4px rgba(22, 119, 255, 0.2);
}

.pay-btn:hover:not(.disabled) {
  background-color: #0f62d9;
  box-shadow: 0 4px 8px rgba(22, 119, 255, 0.3);
  transform: translateY(-1px);
}

.pay-btn.disabled {
  background-color: #ccc;
  cursor: not-allowed;
}

.pay-btn.pending-btn {
  background-color: #ff9800;
}

.pay-btn.pending-btn:hover:not(.disabled) {
  background-color: #e68900;
}

.payment-tips {
  background-color: rgba(22, 119, 255, 0.1);
  border: 1px solid rgba(22, 119, 255, 0.2);
  border-radius: 6px;
  padding: 12px;
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-size: 14px;
  color: #1677ff;
}

.payment-tips i {
  font-size: 16px;
  margin-top: 1px;
}

.address-list {
  max-height: 360px;
  overflow-y: auto;
  margin-bottom: 20px;
}

.address-option {
  padding: 16px;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
  margin-bottom: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.address-option.selected {
  border-color: #1677ff;
  background-color: rgba(22, 119, 255, 0.05);
}

.address-option:hover:not(.selected) {
  border-color: #e5e6eb;
  background-color: #f5f7fa;
}

.address-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 8px;
}

.edit-btn, .default-btn, .delete-btn {
  background: none;
  border: none;
  font-size: 12px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 4px;
  transition: background-color 0.2s;
}

.edit-btn {
  color: #1677ff;
}

.edit-btn:hover {
  background-color: rgba(22, 119, 255, 0.1);
}

.default-btn {
  color: #07c160;
}

.default-btn:hover {
  background-color: rgba(7, 193, 96, 0.1);
}

.delete-btn {
  color: #f53f3f;
}

.delete-btn:hover {
  background-color: rgba(245, 63, 63, 0.1);
}

.add-new-address {
  width: 100%;
  padding: 12px;
  background-color: #f5f7fa;
  border: 1px dashed #e5e6eb;
  border-radius: 8px;
  color: #666;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: all 0.2s;
}

.add-new-address:hover {
  background-color: #ebf2ff;
  border-color: #1677ff;
  color: #1677ff;
}

@media (max-width: 768px) {
  .payment-content {
    grid-template-columns: 1fr;
    gap: 16px;
    padding: 0 16px;
  }

  .payment-sidebar {
    order: -1;
  }

  .payment-card {
    margin-bottom: 12px;
  }

  .card-header {
    padding: 14px 16px;
  }

  .card-body {
    padding: 16px;
  }

  .order-item {
    flex-wrap: wrap;
    padding: 12px 0;
  }

  .item-img {
    width: 72px;
    height: 72px;
    margin-right: 12px;
  }

  .item-quantity-price {
    width: 100%;
    margin-top: 12px;
    text-align: right;
  }

  .edit-address {
    position: static;
    margin-top: 12px;
  }

  .action-buttons {
    flex-direction: column;
    gap: 12px;
    padding: 16px;
  }

  .cancel-btn, .pay-btn {
    width: 100%;
    padding: 14px 0;
  }

  .tip-content {
    flex-direction: column;
    align-items: center;
    text-align: center;
  }

  .tip-icon {
    margin-bottom: 8px;
  }

  /* 支付加载遮罩响应式 */
  .payment-loading-overlay {
    padding: 20px;
  }

  .payment-loading {
    padding: 30px 20px;
    max-width: 90%;
  }

  .payment-loading i {
    font-size: 32px;
    margin-bottom: 16px;
  }

  .payment-loading p {
    font-size: 14px;
  }

  /* 增强移动端视觉效果 */
  .order-summary .card-body {
    padding: 16px;
  }

  .total-amount {
    font-size: 16px;
  }
}

/* 深色模式样式 */
.dark-mode .payment-page {
  background-color: var(--color-bg-primary);
  color: var(--color-text-primary);
}

/* 深色模式下的页面头部 */
.dark-mode .page-header {
  background-color: var(--glass-bg-white);
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
}

.dark-mode .page-title {
  color: var(--color-text-primary);
}

.dark-mode .page-desc {
  color: var(--color-text-secondary);
}

/* 深色模式下的加载遮罩 */
.dark-mode .payment-loading-overlay {
  background: rgba(44, 62, 80, 0.8);
}

.dark-mode .payment-loading {
  background: var(--glass-bg-white);
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
}

.dark-mode .payment-loading i {
  color: var(--color-primary);
}

.dark-mode .payment-loading p {
  color: var(--color-text-primary);
}

/* 深色模式下的卡片样式 */
.dark-mode .payment-card {
  background: var(--glass-bg-white);
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
}

.dark-mode .payment-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.2);
}

/* 深色模式下的卡片头部 */
.dark-mode .card-header {
  background-color: var(--glass-bg-light);
  border-bottom: 1px solid var(--glass-border);
}

.dark-mode .card-title {
  color: var(--color-text-primary);
}

.dark-mode .order-count {
  color: var(--color-text-secondary);
}

/* 深色模式下的店铺信息 */
.dark-mode .shop-name {
  color: var(--color-text-primary);
}

.dark-mode .order-number {
  color: var(--color-text-secondary);
}

/* 深色模式下的空购物车 */
.dark-mode .empty-icon {
  color: var(--color-text-disabled);
}

.dark-mode .empty-text {
  color: var(--color-text-secondary);
}

.dark-mode .go-shop-btn {
  background-color: var(--color-primary);
}

.dark-mode .go-shop-btn:hover {
  background-color: var(--color-primary-dark);
}

/* 深色模式下的订单项 */
.dark-mode .order-item {
  border-bottom: 1px solid var(--glass-border);
}

.dark-mode .order-item:hover {
  background-color: var(--glass-bg-white-light);
}

.dark-mode .item-name {
  color: var(--color-text-primary);
}

.dark-mode .item-brand {
  color: var(--color-text-secondary);
}

.dark-mode .item-brand a {
  color: var(--color-primary);
}

.dark-mode .item-brand a:hover {
  color: var(--color-primary);
}

.dark-mode .item-price {
  color: var(--color-text-secondary);
}

.dark-mode .item-attribute {
  background: var(--glass-bg-white-light);
  color: var(--color-text-secondary);
}

.dark-mode .item-quantity {
  color: var(--color-text-secondary);
}

.dark-mode .item-subtotal {
  color: var(--color-error);
}

/* 深色模式下的地址信息 */
.dark-mode .recipient-info {
  border-bottom: 1px solid var(--glass-border);
}

.dark-mode .recipient-name {
  color: var(--color-text-primary);
}

.dark-mode .recipient-phone {
  color: var(--color-text-secondary);
}

.dark-mode .default-tag {
  background-color: rgba(255, 107, 107, 0.1);
  color: var(--color-error);
}

.dark-mode .address-text {
  color: var(--color-text-primary);
}

.dark-mode .edit-address {
  border: 1px solid var(--glass-border);
  color: var(--color-text-secondary);
}

.dark-mode .edit-address:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

/* 深色模式下的无地址状态 */
.dark-mode .address-icon {
  color: var(--color-text-disabled);
}

.dark-mode .no-address-text {
  color: var(--color-text-secondary);
}

.dark-mode .add-address-btn {
  background-color: var(--color-primary);
}

.dark-mode .add-address-btn:hover {
  background-color: var(--color-primary-dark);
}

/* 深色模式下的支付选项 */
.dark-mode .payment-option {
  border: 1px solid var(--glass-border);
  background-color: var(--glass-bg-white);
}

.dark-mode .payment-option:hover {
  border-color: var(--glass-border);
  background-color: var(--glass-bg-white-light);
}

.dark-mode .payment-option.active {
  background-color: rgba(108, 92, 231, 0.1);
  border-color: var(--color-primary);
  box-shadow: 0 2px 4px rgba(108, 92, 231, 0.2);
}

.dark-mode .method-name {
  color: var(--color-text-primary);
}

.dark-mode .method-desc {
  color: var(--color-text-secondary);
}

.dark-mode .method-check {
  color: var(--color-primary);
}

/* 深色模式下的价格信息 */
.dark-mode .price-label {
  color: var(--color-text-secondary);
}

.dark-mode .price-value {
  color: var(--color-text-primary);
}

.dark-mode .discount {
  color: var(--color-error);
}

.dark-mode .total-price {
  border-top: 1px dashed var(--glass-border);
}

.dark-mode .total-amount {
  color: var(--color-error);
}

/* 深色模式下的待支付提示 */
.dark-mode .pending-payment-tip {
  background-color: rgba(253, 121, 168, 0.1);
  border: 1px solid rgba(253, 121, 168, 0.2);
}

.dark-mode .tip-icon {
  color: var(--color-warning);
}

.dark-mode .tip-text h3 {
  color: var(--color-text-primary);
}

.dark-mode .tip-text p {
  color: var(--color-text-secondary);
}

/* 深色模式下的操作按钮 */
.dark-mode .action-buttons {
  background-color: var(--glass-bg-light);
  border: 1px solid var(--glass-border);
}

.dark-mode .cancel-btn {
  background-color: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
  color: var(--color-text-secondary);
}

.dark-mode .cancel-btn:hover {
  background-color: var(--glass-bg-white-light);
  border-color: var(--color-primary);
}

.dark-mode .pay-btn {
  background-color: var(--color-primary);
  box-shadow: 0 2px 4px rgba(108, 92, 231, 0.2);
}

.dark-mode .pay-btn:hover:not(.disabled) {
  background-color: var(--color-primary-dark);
  box-shadow: 0 4px 8px rgba(108, 92, 231, 0.3);
}

.dark-mode .pay-btn.pending-btn {
  background-color: var(--color-warning);
}

.dark-mode .pay-btn.pending-btn:hover:not(.disabled) {
  background-color: var(--color-warning);
}

/* 深色模式下的支付提示 */
.dark-mode .payment-tips {
  background-color: rgba(108, 92, 231, 0.1);
  border: 1px solid rgba(108, 92, 231, 0.2);
  color: var(--color-primary);
}

/* 深色模式下的地址列表 */
.dark-mode .address-option {
  border: 1px solid var(--glass-border);
  background-color: var(--glass-bg-white);
}

.dark-mode .address-option.selected {
  border-color: var(--color-primary);
  background-color: rgba(108, 92, 231, 0.1);
}

.dark-mode .address-option:hover:not(.selected) {
  border-color: var(--glass-border);
  background-color: var(--glass-bg-white-light);
}

.dark-mode .edit-btn {
  color: var(--color-primary);
}

.dark-mode .edit-btn:hover {
  background-color: rgba(108, 92, 231, 0.1);
}

.dark-mode .default-btn {
  color: var(--color-success);
}

.dark-mode .default-btn:hover {
  background-color: rgba(76, 175, 80, 0.1);
}

.dark-mode .delete-btn {
  color: var(--color-error);
}

.dark-mode .delete-btn:hover {
  background-color: rgba(245, 63, 63, 0.1);
}

.dark-mode .add-new-address {
  background-color: var(--glass-bg-white-light);
  border: 1px dashed var(--glass-border);
  color: var(--color-text-secondary);
}

.dark-mode .add-new-address:hover {
  background-color: rgba(108, 92, 231, 0.1);
  border-color: var(--color-primary);
  color: var(--color-primary);
}
</style>