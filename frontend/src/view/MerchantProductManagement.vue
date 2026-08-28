<template>
  <div class="merchant-product-management">
    <!-- 调试区域 -->
    <div class="debug-toolbar" v-if="isDevelopment">
      <el-button type="primary" size="small" @click="testCreateProduct">测试添加商品</el-button>
      <el-button type="info" size="small" @click="testShopConnection">测试店铺连接</el-button>
      <el-button type="info" size="small" @click="showCurrentUserInfo">显示当前用户信息</el-button>
      <el-button type="info" size="small" @click="refreshProducts">刷新商品列表</el-button>
      <span style="margin-left: 20px; color: #666;">商家ID: {{ merchantId }}</span>
      <span style="margin-left: 20px; color: #666;">店铺状态: {{ shopStatus }}</span>
      <span style="margin-left: 20px; color: #666;">商品总数: {{ total }}</span>
    </div>
    
    <product-management-base
      :page-title="'商品管理'"
      :products="products"
      :loading="loading"
      :total="total"
      :current-page="currentPage"
      :page-size="pageSize"
      :search-keyword="searchKeyword"
      :category-filter="categoryFilter"
      :status-filter="statusFilter"
      :show-add-button="true"
      @add-product="showAddProductDialog"
      @search="handleSearch"
      @reset="handleReset"
      @toggle-status="handleToggleStatus"
      @edit="handleEdit"
      @delete="handleDelete"
      @size-change="handleSizeChange"
      @current-change="handleCurrentChange"
    />

    <el-dialog
      :title="editingProductId ? '编辑商品' : '添加商品'"
      :visible.sync="dialogVisible"
      width="700px"
      :close-on-click-modal="false"
      center
    >
      <el-form :model="form" :rules="formRules" ref="productForm" label-width="120px" class="product-form">
        <el-form-item label="商品名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入商品名称" :maxlength="100" show-word-limit></el-input>
        </el-form-item>
        <el-form-item label="商品分类" prop="category">
          <el-select v-model="form.category" placeholder="请选择商品分类">
            <el-option label="数字音乐" value="digital"></el-option>
            <el-option label="音乐设备" value="equipment"></el-option>
            <el-option label="乐器" value="instrument"></el-option>
            <el-option label="音频配件" value="accessory"></el-option>
            <!-- 演出票务选项仅官方商家可见 -->
            <el-option
              v-if="isPlatformMerchant"
              label="演出票务"
              value="ticket"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="合作品牌" prop="brandId">
          <el-select
            v-model="form.brandId"
            placeholder="请选择品牌（可选）"
            clearable
            filterable
            :loading="brandLoading"
          >
            <el-option
              v-for="brand in brands"
              :key="brand.id"
              :label="brand.name"
              :value="brand.id"
            ></el-option>
          </el-select>
          <div class="form-hint" style="font-size:12px; color:#999;">
            选择品牌后，商品将展示在品牌专区，提升曝光
          </div>
        </el-form-item>
        <el-form-item label="商品价格" prop="price">
          <el-input-number 
            v-model="form.price" 
            :min="0" 
            :precision="2" 
            :step="0.01" 
            style="width: 100%;"
            placeholder="请输入价格"
          ></el-input-number>
        </el-form-item>
        <el-form-item label="折扣设置">
          <div class="discount-section">
            <el-checkbox v-model="form.hasDiscount" class="discount-checkbox">启用折扣</el-checkbox>
            <el-input-number 
              v-model="form.discount" 
              :min="1" 
              :max="99" 
              :step="1" 
              style="width: 120px; margin-left: 20px;" 
              :disabled="!form.hasDiscount"
              placeholder="折扣"
            >
              <template slot="append">%</template>
            </el-input-number>
            <div style="color: #f56c6c; margin-left: 10px; font-size: 12px;">
              折扣范围: 1-99%
            </div>
          </div>
        </el-form-item>
        <el-form-item label="商品库存" prop="stock">
          <el-input-number v-model="form.stock" :min="0" style="width: 100%;" placeholder="请输入库存"></el-input-number>
        </el-form-item>
        <el-form-item label="商品描述" prop="description">
          <el-input v-model="form.description" type="textarea" placeholder="请输入商品描述" :rows="4"></el-input>
        </el-form-item>
        <el-form-item label="商品封面" prop="cover">
          <el-upload
            class="avatar-uploader"
            :action="uploadUrl"
            :show-file-list="false"
            :on-success="handleCoverUploadSuccess"
            :before-upload="beforeCoverUpload"
            :headers="uploadHeaders"
          >
            <img v-if="form.cover" :src="form.cover" class="avatar" alt="商品封面">
            <i v-else class="el-icon-plus avatar-uploader-icon"></i>
          </el-upload>
          <div class="upload-hint">支持 JPG、PNG 格式，最大 2MB（未上传时将自动生成随机封面）</div>
        </el-form-item>
        
        <!-- 演出票务专用字段（新增） -->
        <template v-if="form.category === 'ticket'">
          <el-form-item label="艺人" prop="artist">
            <el-input v-model="form.artist" placeholder="请输入艺人姓名" :maxlength="50" show-word-limit></el-input>
          </el-form-item>
          <el-form-item label="演出城市" prop="city">
            <el-input v-model="form.city" placeholder="请输入演出城市" :maxlength="50" show-word-limit></el-input>
          </el-form-item>
          <el-form-item label="场馆" prop="venue">
            <el-input v-model="form.venue" placeholder="请输入演出场馆" :maxlength="100" show-word-limit></el-input>
          </el-form-item>
          <el-form-item label="演出时间" prop="eventDate">
            <el-date-picker
              v-model="form.eventDate"
              type="datetime"
              placeholder="选择演出时间"
              style="width: 100%;"
              :picker-options="{
                disabledDate(time) {
                  return time.getTime() < Date.now() - 8.64e7; // 禁用过去的时间
                }
              }"
            ></el-date-picker>
          </el-form-item>
          <el-form-item label="最高票价" prop="maxPrice">
            <el-input-number 
              v-model="form.maxPrice" 
              :min="0" 
              :precision="2" 
              :step="0.01" 
              style="width: 100%;"
              placeholder="请输入最高票价（可选）"
            ></el-input-number>
          </el-form-item>
          <el-form-item label="预售" prop="presale">
            <el-switch 
              v-model="form.presale" 
              active-text="是" 
              inactive-text="否"
            ></el-switch>
          </el-form-item>
          <!-- 原截止时间字段保留（用于折扣截止或售票截止） -->
          <el-form-item label="截止时间" prop="endTime">
            <el-date-picker
              v-model="form.endTime"
              type="datetime"
              placeholder="选择截止时间"
              style="width: 100%;"
              :picker-options="{
                disabledDate(time) {
                  return time.getTime() < Date.now() - 8.64e7;
                }
              }"
            ></el-date-picker>
          </el-form-item>
        </template>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible = false" class="cancel-btn">取 消</el-button>
        <el-button type="primary" @click="submitForm" class="confirm-btn" :loading="submitting">确 定</el-button>
      </div>
    </el-dialog>

    <!-- 调试信息对话框 -->
    <el-dialog
      title="调试信息"
      :visible.sync="debugDialogVisible"
      width="800px"
    >
      <div class="debug-info">
        <h3>用户信息</h3>
        <pre>{{ debugInfo.userInfo }}</pre>
        
        <h3>店铺信息</h3>
        <pre>{{ debugInfo.shopInfo }}</pre>
        
        <h3>商品列表API响应</h3>
        <pre>{{ debugInfo.productResponse }}</pre>
        
        <h3>本地存储</h3>
        <pre>{{ debugInfo.localStorage }}</pre>
        
        <h3>最近提交的商品数据</h3>
        <pre>{{ debugInfo.lastSubmittedData }}</pre>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="debugDialogVisible = false">关闭</el-button>
        <el-button type="primary" @click="copyDebugInfo">复制信息</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import axios from 'axios';
import ProductManagementBase from '@/components/ProductManagementBase.vue';
import { mapGetters } from 'vuex';

export default {
  name: 'MerchantProductManagement',
  components: {
    ProductManagementBase
  },
  data() {
    return {
      products: [],
      searchKeyword: '',
      categoryFilter: '',
      statusFilter: '',
      currentPage: 1,
      pageSize: 10,
      total: 0,
      loading: false,
      dialogVisible: false,
      submitting: false,
      // 品牌列表数据
      brands: [],
      brandLoading: false,
      form: {
        name: '',
        category: '',
        price: null,
        hasDiscount: false,
        discount: 90,
        stock: 100,
        description: '',
        cover: '',
        brandId: null,
        // 票务字段（新增）
        artist: '',
        city: '',
        venue: '',
        eventDate: null,
        maxPrice: null,
        presale: false,
        endTime: null
      },
      editingProductId: null,
      formRules: {
        name: [
          { required: true, message: '请输入商品名称', trigger: 'blur' },
          { min: 1, max: 100, message: '长度在 1 到 100 个字符', trigger: 'blur' }
        ],
        category: [
          { required: true, message: '请选择商品分类', trigger: 'change' }
        ],
        price: [
          { required: true, message: '请输入商品价格', trigger: 'blur' },
          { type: 'number', min: 0, message: '价格不能小于0', trigger: 'blur' }
        ],
        stock: [
          { required: true, message: '请输入商品库存', trigger: 'blur' },
          { type: 'number', min: 0, message: '库存不能小于0', trigger: 'blur' }
        ],
        // 票务字段的条件必填验证（新增）
        artist: [
          { 
            required: function(rule, value, callback) {
              if (this.form.category === 'ticket' && !value) {
                callback(new Error('请输入艺人'));
              } else {
                callback();
              }
            }, trigger: 'blur' 
          }
        ],
        city: [
          { 
            required: function(rule, value, callback) {
              if (this.form.category === 'ticket' && !value) {
                callback(new Error('请输入演出城市'));
              } else {
                callback();
              }
            }, trigger: 'blur' 
          }
        ],
        venue: [
          { 
            required: function(rule, value, callback) {
              if (this.form.category === 'ticket' && !value) {
                callback(new Error('请输入场馆'));
              } else {
                callback();
              }
            }, trigger: 'blur' 
          }
        ],
        eventDate: [
          { 
            required: function(rule, value, callback) {
              if (this.form.category === 'ticket' && !value) {
                callback(new Error('请选择演出时间'));
              } else {
                callback();
              }
            }, trigger: 'change' 
          }
        ],
        // maxPrice 和 presale 可选，不加必填
        endTime: [
          { 
            required: function(rule, value, callback) {
              // 根据业务需要决定是否必填
              callback();
            }, trigger: 'change' 
          }
        ]
      },
      uploadUrl: '/api/upload',
      uploadHeaders: {
        'Authorization': 'Bearer ' + localStorage.getItem('token')
      },
      
      // 调试相关
      debugDialogVisible: false,
      debugInfo: {
        userInfo: '',
        shopInfo: '',
        productResponse: '',
        localStorage: '',
        lastSubmittedData: ''
      },
      shopStatus: '未知'
    };
  },
  computed: {

    merchantId() {
      console.log('=== 计算商家ID开始 ===');
      
      let merchantId = null;
      
      const token = localStorage.getItem('token');
      console.log('本地存储中的token:', token ? '存在' : '不存在');
      if (token) {
        try {
          const base64Url = token.split('.')[1];
          const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
          const payload = JSON.parse(atob(base64));
          console.log('Token payload:', payload);
          
          if (payload.userId) {
            console.log('从token获取到userId:', payload.userId);
            merchantId = payload.userId;
          } else if (payload.id) {
            console.log('从token获取到id:', payload.id);
            merchantId = payload.id;
          } else if (payload.sub) {
            console.log('从token获取到sub:', payload.sub);
            merchantId = payload.sub;
          }
        } catch (error) {
          console.log('Token解析失败:', error);
        }
      }
      
      if (!merchantId) {
        const userKeys = ['user', 'userInfo', 'currentUser', 'admin'];
        for (const key of userKeys) {
          const userData = localStorage.getItem(key);
          if (userData) {
            try {
              const user = JSON.parse(userData);
              console.log(`从localStorage.${key}获取用户信息:`, user);
              
              if (user.id) {
                console.log(`从${key}获取到id:`, user.id);
                merchantId = user.id;
                break;
              } else if (user.userId) {
                console.log(`从${key}获取到userId:`, user.userId);
                merchantId = user.userId;
                break;
              }
            } catch (error) {
              console.log(`解析${key}失败:`, error);
            }
          }
        }
      }
      
      if (!merchantId) {
        const sessionKeys = ['user', 'userInfo', 'currentUser'];
        for (const key of sessionKeys) {
          const userData = sessionStorage.getItem(key);
          if (userData) {
            try {
              const user = JSON.parse(userData);
              console.log(`从sessionStorage.${key}获取用户信息:`, user);
              
              if (user.id) {
                console.log(`从sessionStorage.${key}获取到id:`, user.id);
                merchantId = user.id;
                break;
              } else if (user.userId) {
                console.log(`从sessionStorage.${key}获取到userId:`, user.userId);
                merchantId = user.userId;
                break;
              }
            } catch (error) {
              console.log(`解析sessionStorage.${key}失败:`, error);
            }
          }
        }
      }
      
      if (!merchantId) {
        const cookies = document.cookie.split(';');
        console.log('当前Cookies:', cookies);
        for (const cookie of cookies) {
          const [name, value] = cookie.trim().split('=');
          if (name === 'userId' || name === 'id') {
            console.log(`从Cookie获取到${name}:`, value);
            merchantId = parseInt(value, 10);
            break;
          }
        }
      }
      
      if (!merchantId) {
        console.log('未找到商家ID，使用默认值6（根据数据库记录）');
        merchantId = 6;
      }
      
      console.log('=== 计算商家ID结束，最终结果:', merchantId);
      return merchantId;
    },
    isDevelopment() {
      return typeof process !== 'undefined' && process.env && process.env.NODE_ENV === 'development';
    },
    baseApiUrl() {
      return typeof process !== 'undefined' && process.env ? process.env.VUE_APP_BASE_API || '' : '';
    },
    ...mapGetters(['isPlatformMerchant'])
  },
  mounted() {
    this.fetchProducts();
    this.fetchBrands();
    
    if (this.isDevelopment) {
      this.$nextTick(() => {
        setTimeout(() => {
          this.testShopConnection();
        }, 1000);
      });
    }
  },
  methods: {
    createRequest() {
      const token = localStorage.getItem('token');
      const instance = axios.create({
        baseURL: this.baseApiUrl,
        timeout: 10000,
        headers: {
          'Authorization': token ? `Bearer ${token}` : '',
          'Content-Type': 'application/json'
        }
      });
      
      instance.interceptors.response.use(
        response => {
          if (response.data && response.data.success === false) {
            this.$message.error(response.data.message || '请求失败');
            return Promise.reject(new Error(response.data.message || '请求失败'));
          }
          return response.data;
        },
        error => {
          console.error('API请求错误:', error);
          if (error.response) {
            switch (error.response.status) {
              case 401:
                this.$message.error('未授权，请重新登录');
                localStorage.removeItem('token');
                localStorage.removeItem('userInfo');
                this.$router.push('/login');
                break;
              case 403:
                this.$message.error('拒绝访问');
                break;
              case 404:
                this.$message.error('请求的资源不存在');
                break;
              case 500:
                this.$message.error('服务器内部错误');
                break;
              default:
                this.$message.error(error.response.data?.message || '请求失败');
            }
          } else {
            this.$message.error('网络错误，请检查网络连接');
          }
          return Promise.reject(error);
        }
      );
      
      return instance;
    },

    async getMerchantProducts(params) {
      console.log('=== getMerchantProducts 调用开始 ===');
      console.log('传入的参数:', params);
      
      const request = this.createRequest();
      const response = await request.get('/api/products/merchant/list', { params });
      
      console.log('=== getMerchantProducts 调用结束 ===');
      console.log('响应结果:', response);
      
      return response;
    },

    async createProduct(data) {
      const request = this.createRequest();
      try {
        console.log('=== 创建商品前的用户信息检查 ===');
        if (this.$store && this.$store.state.currentUser) {
          console.log('从 Vuex store 获取用户信息:', this.$store.state.currentUser);
          data.userType = this.$store.state.currentUser.userType;
        } else {
          const userData = localStorage.getItem('user');
          if (userData) {
            const user = JSON.parse(userData);
            console.log('从 localStorage 获取用户信息:', user);
            data.userType = user.userType;
          }
        }
        data.isPlatformMerchant = this.isPlatformMerchant;
        console.log('当前 isPlatformMerchant:', this.isPlatformMerchant);
        console.log('传递给后端的数据:', data);
      } catch (error) {
        console.error('获取用户类型失败:', error);
      }
      return request.post('/api/products/merchant/create', data);
    },

    async updateProduct(data) {
      const request = this.createRequest();
      try {
        console.log('=== 更新商品前的用户信息检查 ===');
        if (this.$store && this.$store.state.currentUser) {
          console.log('从 Vuex store 获取用户信息:', this.$store.state.currentUser);
          data.userType = this.$store.state.currentUser.userType;
        } else {
          const userData = localStorage.getItem('user');
          if (userData) {
            const user = JSON.parse(userData);
            console.log('从 localStorage 获取用户信息:', user);
            data.userType = user.userType;
          }
        }
        data.isPlatformMerchant = this.isPlatformMerchant;
        console.log('当前 isPlatformMerchant:', this.isPlatformMerchant);
        console.log('传递给后端的数据:', data);
      } catch (error) {
        console.error('获取用户类型失败:', error);
      }
      return request.put('/api/products/merchant/update', data);
    },

    async toggleProductStatus(data) {
      const request = this.createRequest();
      return request.post('/api/products/merchant/toggle-status', data);
    },

    async deleteProduct(id, merchantId) {
      const request = this.createRequest();
      return request.delete(`/api/products/merchant/delete/${id}`, {
        params: { merchantId }
      });
    },

    async getMerchantProductStats(merchantId) {
      const request = this.createRequest();
      return request.get('/api/products/merchant/stats', {
        params: { merchantId }
      });
    },

    async fetchProducts() {
      this.loading = true;
      try {
        const merchantId = this.merchantId;
        console.log('=== 获取商品列表开始 ===');
        console.log('商家ID:', merchantId);
        console.log('商家ID类型:', typeof merchantId);
        console.log('当前页码:', this.currentPage);
        console.log('每页大小:', this.pageSize);
        console.log('搜索关键词:', this.searchKeyword);
        console.log('分类筛选:', this.categoryFilter);
        console.log('状态筛选:', this.statusFilter);
        
        if (this.currentPage < 1) {
          this.currentPage = 1;
          console.log('页码调整为:', this.currentPage);
        }
        
        const pageForBackend = this.currentPage - 1;
        console.log('转换后的后端页码:', pageForBackend);
        
        const params = {
          merchantId: merchantId,
          keyword: this.searchKeyword,
          category: this.categoryFilter,
          status: this.statusFilter,
          page: pageForBackend,
          size: this.pageSize,
          sort: 'createdAt,desc'
        };

        console.log('请求参数:', params);
        console.log('请求参数JSON:', JSON.stringify(params));
        console.log('params.merchantId存在:', 'merchantId' in params);
        console.log('params.merchantId值:', params.merchantId);
        
        const response = await this.getMerchantProducts(params);
        
        console.log('API响应结构:', {
          success: response.success,
          dataLength: response.data ? response.data.length : 0,
          data: response.data,
          total: response.total,
          page: response.page,
          totalPages: response.totalPages
        });
        
        if (response.success) {
          this.products = response.data || [];
          this.total = response.total || 0;
          
          console.log('商品列表数据:', this.products);
          
          if (this.products.length === 0) {
            console.log('商品列表为空，检查API响应:', response);
          }
          
          this.debugInfo.productResponse = JSON.stringify(response, null, 2);
        } else {
          console.error('API返回失败:', response.message);
          this.$message.error(response.message || '获取商品列表失败');
          
          if (this.isDevelopment) {
            console.log('使用模拟数据');
            this.useMockData();
          }
        }
      } catch (error) {
        console.error('获取商品列表失败:', error);
        if (this.isDevelopment) {
          console.log('使用模拟数据');
          this.useMockData();
        } else {
          this.$message.error('获取商品列表失败，请稍后重试');
        }
      } finally {
        this.loading = false;
      }
    },

    async fetchBrands() {
      try {
        this.brandLoading = true;
        const response = await axios.get('/api/brands');
        this.brands = response.data;
      } catch (error) {
        console.error('获取品牌列表失败:', error);
      } finally {
        this.brandLoading = false;
      }
    },

    useMockData() {
      setTimeout(() => {
        this.products = [
          {
            id: 1,
            name: '周杰伦新专辑周边T恤',
            category: 'merchandise',
            price: 199,
            hasDiscount: true,
            discount: 80,
            stock: 100,
            sales: 50,
            status: 'published',
            createTime: '2023-06-15 10:30:00',
            cover: 'https://picsum.photos/40/40?random=album'
          },
          {
            id: 2,
            name: '薛之谦新歌数字音乐',
            category: 'digital',
            price: 20,
            hasDiscount: false,
            discount: 0,
            stock: 9999,
            sales: 1250,
            status: 'published',
            createTime: '2023-06-14 14:20:00',
            cover: 'https://via.placeholder.com/40'
          },
          {
            id: 3,
            name: '虚拟花朵礼物',
            category: 'gift',
            price: 5,
            hasDiscount: true,
            discount: 50,
            stock: 9999,
            sales: 5000,
            status: 'published',
            createTime: '2023-06-13 09:15:00',
            cover: 'https://via.placeholder.com/40'
          },
          {
            id: 4,
            name: '月度会员服务',
            category: 'vip',
            price: 15,
            hasDiscount: false,
            discount: 0,
            stock: 9999,
            sales: 800,
            status: 'unpublished',
            createTime: '2023-06-12 16:40:00',
            cover: 'https://via.placeholder.com/40'
          }
        ];
        this.total = this.products.length;
      }, 500);
    },
    
    handleSearch(searchParams) {
      this.currentPage = searchParams.page;
      this.pageSize = searchParams.pageSize;
      this.fetchProducts();
    },
    
    handleReset() {
      this.searchKeyword = '';
      this.categoryFilter = '';
      this.statusFilter = '';
      this.currentPage = 1;
      this.fetchProducts();
    },
    
    showAddProductDialog() {
      this.form = {
        name: '',
        category: '',
        price: 0,
        hasDiscount: false,
        discount: 0,
        stock: 0,
        description: '',
        cover: '',
        brandId: null,
        // 票务字段重置（新增）
        artist: '',
        city: '',
        venue: '',
        eventDate: null,
        maxPrice: null,
        presale: false,
        endTime: null
      };
      this.editingProductId = null;
      this.dialogVisible = true;
      
      this.$nextTick(() => {
        if (this.$refs.productForm) {
          this.$refs.productForm.clearValidate();
        }
      });
    },
    
    async handleToggleStatus(row) {
      try {
        await this.$confirm(
          `确定要${row.status === 'published' ? '下架' : '上架'}该商品吗？`,
          '提示',
          {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning'
          }
        );

        const requestData = {
          productId: row.id,
          merchantId: this.merchantId,
          status: row.status === 'published' ? 'unpublished' : 'published'
        };

        console.log('上下架请求数据:', requestData);
        
        const response = await this.toggleProductStatus(requestData);
        
        console.log('上下架响应:', response);
        
        if (response.success) {
          this.$message.success('操作成功');
          row.status = row.status === 'published' ? 'unpublished' : 'published';
          this.fetchProducts();
        } else {
          this.$message.error(response.message || '操作失败');
        }
      } catch (error) {
        if (error !== 'cancel') {
          console.error('上下架商品失败:', error);
          this.$message.error('操作失败，请稍后重试');
        }
      }
    },
    
    handleEdit(row) {
      this.editingProductId = row.id;
      
      const reverseCategoryMapping = {
        'album': 'digital',
        'merchandise': 'equipment',
        'ticket': 'ticket'
      };
      
      // 对于非官方商家，不允许编辑票务商品
      if (row.category === 'ticket' && !this.isPlatformMerchant) {
        this.$message.error('普通商家无权编辑票务商品');
        return;
      }
      
      this.form = {
        name: row.name,
        category: reverseCategoryMapping[row.category] || row.frontCategory || '',
        price: row.price,
        hasDiscount: row.hasDiscount || false,
        discount: row.discount || 0,
        stock: row.stock,
        description: row.description || '',
        cover: row.cover,
        brandId: row.brandId || null,
        // 票务字段填充（新增）
        artist: row.artist || '',
        city: row.city || '',
        venue: row.venue || '',
        eventDate: row.eventDate || null,
        maxPrice: row.maxPrice || null,
        presale: row.presale || false,
        endTime: row.endTime || null
      };
      this.dialogVisible = true;
      
      this.$nextTick(() => {
        if (this.$refs.productForm) {
          this.$refs.productForm.clearValidate();
        }
      });
    },
    
    async handleDelete(row) {
      try {
        await this.$confirm('确定要删除该商品吗？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        });

        console.log('删除商品:', row.id, this.merchantId);
        
        const response = await this.deleteProduct(row.id, this.merchantId);
        
        console.log('删除响应:', response);
        
        if (response.success) {
          this.$message.success('删除成功');
          this.fetchProducts();
        } else {
          this.$message.error(response.message || '删除失败');
        }
      } catch (error) {
        if (error !== 'cancel') {
          console.error('删除商品失败:', error);
          this.$message.error('删除失败，请稍后重试');
        }
      }
    },
    
    submitForm() {
      this.$refs.productForm.validate(async (valid) => {
        if (!valid) {
          return;
        }

        this.submitting = true;
        try {
          if (!this.form.cover) {
            const categoryMap = {
              digital: 'music',
              equipment: 'electronics',
              instrument: 'guitar',
              accessory: 'headphones'
            };
            const categoryParam = categoryMap[this.form.category] || 'abstract';
            this.form.cover = `https://picsum.photos/seed/${Math.random().toString(36).substr(2, 9)}-${categoryParam}/300/300`;
          }

          const categoryMapping = {
            'digital': 'album',
            'equipment': 'merchandise',
            'instrument': 'merchandise',
            'accessory': 'merchandise',
            'ticket': 'ticket'
          };

          const discountEndTime = this.form.hasDiscount && this.form.discount > 0 
            ? new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toISOString() 
            : null;

          // 检查是否为票务商品且非官方商家
          if (categoryMapping[this.form.category] === 'ticket' && !this.isPlatformMerchant) {
            this.$message.error('普通商家无权创建或编辑票务商品');
            this.submitting = false;
            return;
          }
          
          // 构建基础商品数据
          const productData = {
            merchantId: this.merchantId,
            name: this.form.name,
            category: categoryMapping[this.form.category] || 'merchandise',
            price: this.form.price,
            stock: this.form.stock,
            description: this.form.description,
            cover: this.form.cover,
            brandId: this.form.brandId,
            hasDiscount: this.form.hasDiscount && this.form.discount > 0,
            discount: this.form.hasDiscount && this.form.discount > 0 ? this.form.discount : null,
            discountEndTime: discountEndTime
          };

          // 如果是票务商品，附加专用字段（新增）
          if (this.form.category === 'ticket') {
            productData.artist = this.form.artist;
            productData.city = this.form.city;
            productData.venue = this.form.venue;
            productData.eventDate = this.form.eventDate;
            productData.maxPrice = this.form.maxPrice;
            productData.presale = this.form.presale;
            productData.endTime = this.form.endTime;
          }

          this.debugInfo.lastSubmittedData = JSON.stringify(productData, null, 2);
          
          console.log('提交的商品数据:', productData);

          let response;
          
          if (this.editingProductId) {
            productData.productId = this.editingProductId;
            productData.merchantId = this.merchantId;
            response = await this.updateProduct(productData);
          } else {
            response = await this.createProduct(productData);
          }

          console.log('API响应:', response);

          if (response.success) {
            this.$message.success(this.editingProductId ? '商品更新成功' : '商品添加成功');
            this.dialogVisible = false;
            this.currentPage = 1;
            this.fetchProducts();
          } else {
            this.$message.error(response.message || '操作失败');
          }
        } catch (error) {
          console.error('保存商品失败:', error);
          this.$message.error('操作失败，请稍后重试');
        } finally {
          this.submitting = false;
        }
      });
    },
    
    handleCoverUploadSuccess(res, file) {
      if (res.success) {
        this.form.cover = res.data?.url || res.url || URL.createObjectURL(file.raw);
      } else {
        this.$message.error(res.message || '上传失败');
      }
    },
    
    beforeCoverUpload(file) {
      const isJPG = file.type === 'image/jpeg' || file.type === 'image/png';
      const isLt2M = file.size / 1024 / 1024 < 2;
      
      if (!isJPG) {
        this.$message.error('上传图片只能是 JPG/PNG 格式!');
        return false;
      }
      if (!isLt2M) {
        this.$message.error('上传图片大小不能超过 2MB!');
        return false;
      }
      return true;
    },
    
    handleSizeChange(size) {
      this.pageSize = size;
      this.currentPage = 1;
      this.fetchProducts();
    },
    
    handleCurrentChange(page) {
      this.currentPage = page;
      this.fetchProducts();
    },
    
    async testCreateProduct() {
      try {
        console.log('=== 测试添加商品开始 ===');
        
        const testData = {
          merchantId: this.merchantId,
          name: '测试商品_' + Date.now(),
          category: 'merchandise',
          price: 99.99,
          stock: 100,
          description: '这是一个测试商品，用于验证添加功能',
          cover: 'https://picsum.photos/seed/test-product/300/300',
          hasDiscount: true,
          discount: 80,
          discountEndTime: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toISOString()
        };

        console.log('测试数据:', testData);
        
        const response = await this.createProduct(testData);
        console.log('测试响应:', response);
        
        if (response.success) {
          this.$message.success('测试商品添加成功，productId: ' + response.productId);
          this.fetchProducts();
        } else {
          this.$message.error('测试失败: ' + response.message);
        }
      } catch (error) {
        console.error('测试失败:', error);
        this.$message.error('测试失败: ' + error.message);
      }
    },
    
    async testShopConnection() {
      try {
        console.log('=== 测试店铺连接开始 ===');
        console.log('当前商家ID:', this.merchantId);
        
        const userInfo = {
          merchantId: this.merchantId,
          localStorage: {},
          sessionStorage: {},
          cookies: document.cookie
        };
        
        for (let i = 0; i < localStorage.length; i++) {
          const key = localStorage.key(i);
          try {
            userInfo.localStorage[key] = JSON.parse(localStorage.getItem(key));
          } catch {
            userInfo.localStorage[key] = localStorage.getItem(key);
          }
        }
        
        for (let i = 0; i < sessionStorage.length; i++) {
          const key = sessionStorage.key(i);
          try {
            userInfo.sessionStorage[key] = JSON.parse(sessionStorage.getItem(key));
          } catch {
            userInfo.sessionStorage[key] = sessionStorage.getItem(key);
          }
        }
        
        this.debugInfo.userInfo = JSON.stringify(userInfo, null, 2);
        
        const token = localStorage.getItem('token');
        const headers = token ? { 'Authorization': `Bearer ${token}` } : {};
        
        let shopResponse = null;
        try {
          shopResponse = await axios.get(`/api/shop/info?userId=${this.merchantId}`, { headers });
          console.log('店铺信息响应:', shopResponse.data);
          this.debugInfo.shopInfo = JSON.stringify(shopResponse.data, null, 2);
          
          if (shopResponse.data.success && shopResponse.data.hasShop) {
            this.shopStatus = '已开通';
            this.$message.success(`店铺已开通: ${shopResponse.data.shopInfo.shopName}`);
          } else {
            this.shopStatus = '未开通';
            this.$message.warning(shopResponse.data.message || '店铺未开通');
          }
        } catch (error) {
          console.error('店铺信息API调用失败:', error);
          this.debugInfo.shopInfo = `API调用失败: ${error.message}`;
          this.shopStatus = 'API错误';
        }
        
        try {
          const statsResponse = await this.getMerchantProductStats(this.merchantId);
          console.log('商家统计响应:', statsResponse);
        } catch (error) {
          console.log('商家统计API调用失败:', error.message);
        }
        
        const localStorageInfo = {};
        for (let i = 0; i < localStorage.length; i++) {
          const key = localStorage.key(i);
          localStorageInfo[key] = localStorage.getItem(key);
        }
        this.debugInfo.localStorage = JSON.stringify(localStorageInfo, null, 2);
        
        this.debugDialogVisible = true;
        this.$message.success('店铺连接测试完成，请查看调试信息');
        
      } catch (error) {
        console.error('店铺连接测试失败:', error);
        this.$message.error('店铺连接测试失败');
      }
    },
    
    showCurrentUserInfo() {
      console.log('=== 当前用户信息 ===');
      console.log('商家ID:', this.merchantId);
      
      const token = localStorage.getItem('token');
      console.log('Token:', token);
      
      if (token) {
        try {
          const base64Url = token.split('.')[1];
          const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
          const payload = JSON.parse(atob(base64));
          console.log('Token payload:', payload);
        } catch (error) {
          console.log('Token解析失败:', error);
        }
      }
      
      const storageLocations = [
        { name: 'localStorage', storage: localStorage },
        { name: 'sessionStorage', storage: sessionStorage }
      ];
      
      storageLocations.forEach(({ name, storage }) => {
        console.log(`=== ${name} ===`);
        for (let i = 0; i < storage.length; i++) {
          const key = storage.key(i);
          console.log(`${key}:`, storage.getItem(key));
        }
      });
      
      this.$message.info('用户信息已输出到控制台，请按F12查看');
    },
    
    refreshProducts() {
      console.log('手动刷新商品列表');
      this.currentPage = 1;
      this.fetchProducts();
    },
    
    copyDebugInfo() {
      const textToCopy = JSON.stringify(this.debugInfo, null, 2);
      navigator.clipboard.writeText(textToCopy).then(() => {
        this.$message.success('调试信息已复制到剪贴板');
      }).catch(err => {
        console.error('复制失败:', err);
        this.$message.error('复制失败');
      });
    }
  }
};
</script>

<style scoped>
.merchant-product-management {
  min-height: calc(100vh - 64px);
  transition: background-color 0.3s ease, color 0.3s ease;
}

/* 调试工具栏 */
.debug-toolbar {
  padding: 10px 15px;
  margin-bottom: 20px;
  background-color: #f8f9fa;
  border-radius: 4px;
  border-left: 4px solid #409EFF;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

/* 调试信息对话框 */
.debug-info {
  max-height: 400px;
  overflow-y: auto;
  padding: 10px;
  background-color: #f5f5f5;
  border-radius: 4px;
}

.debug-info h3 {
  margin-top: 15px;
  margin-bottom: 8px;
  color: #409EFF;
}

.debug-info pre {
  white-space: pre-wrap;
  word-wrap: break-word;
  background-color: #fff;
  padding: 10px;
  border-radius: 4px;
  border: 1px solid #ddd;
  font-family: 'Courier New', monospace;
  font-size: 12px;
  max-height: 200px;
  overflow-y: auto;
}

/* 上传组件样式 */
.avatar-uploader {
  position: relative;
}

.avatar-uploader .el-upload {
  border: 2px dashed #dcdfe6;
  border-radius: 8px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  display: inline-block;
  transition: all 0.3s ease;
}

.avatar-uploader .el-upload:hover {
  border-color: #409EFF;
  transform: scale(1.02);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.avatar-uploader-icon {
  font-size: 32px;
  color: #8c939d;
  width: 180px;
  height: 180px;
  line-height: 180px;
  text-align: center;
  transition: all 0.3s ease;
}

.merchant-product-management.dark-mode .avatar-uploader-icon {
  color: #666;
}

.avatar {
  width: 180px;
  height: 180px;
  display: block;
  border-radius: 6px;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.avatar:hover {
  transform: scale(1.05);
}

.upload-hint {
  margin-top: 8px;
  font-size: 12px;
  color: #999;
  transition: color 0.3s ease;
}

.merchant-product-management.dark-mode .upload-hint {
  color: #888;
}

/* 表单样式 */
.product-form {
  padding: 10px 0;
}

.merchant-product-management.dark-mode .el-form-item__label {
  color: #e0e0e0;
}

.merchant-product-management.dark-mode .el-input__inner,
.merchant-product-management.dark-mode .el-textarea__inner {
  background-color: #3a3a3a;
  border-color: #4a4a4a;
  color: #e0e0e0;
}

.merchant-product-management.dark-mode .el-input__inner:focus,
.merchant-product-management.dark-mode .el-textarea__inner:focus {
  border-color: #409EFF;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2);
}

.merchant-product-management.dark-mode .el-select-dropdown {
  background-color: #3a3a3a;
  border-color: #4a4a4a;
}

.merchant-product-management.dark-mode .el-select-dropdown__item {
  color: #e0e0e0;
}

.merchant-product-management.dark-mode .el-select-dropdown__item:hover {
  background-color: #4a4a4a;
}

.merchant-product-management.dark-mode .el-input-number__decrease,
.merchant-product-management.dark-mode .el-input-number__increase {
  background-color: #3a3a3a;
  border-color: #4a4a4a;
  color: #e0e0e0;
}

.merchant-product-management.dark-mode .el-input-number__decrease:hover,
.merchant-product-management.dark-mode .el-input-number__increase:hover {
  background-color: #4a4a4a;
}

/* 对话框样式 */
.merchant-product-management.dark-mode .el-dialog {
  background-color: #2d2d2d;
  border-radius: 8px;
}

.merchant-product-management.dark-mode .el-dialog__header {
  border-bottom: 1px solid #4a4a4a;
}

.merchant-product-management.dark-mode .el-dialog__title {
  color: #ffffff;
}

.merchant-product-management.dark-mode .el-dialog__footer {
  border-top: 1px solid #4a4a4a;
}

/* 对话框按钮样式 */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.cancel-btn,
.confirm-btn {
  border-radius: 6px;
  transition: all 0.3s ease;
  padding: 8px 20px;
}

.confirm-btn {
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
}

.cancel-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.confirm-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.4);
}

/* 折扣设置样式 */
.discount-section {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
}

.discount-checkbox {
  margin-right: 10px;
}

.merchant-product-management.dark-mode .discount-checkbox .el-checkbox__label {
  color: #e0e0e0;
}

/* 深色模式对话框按钮 */
.merchant-product-management.dark-mode .confirm-btn {
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.4);
}

.merchant-product-management.dark-mode .confirm-btn:hover {
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.5);
}

.merchant-product-management.dark-mode .cancel-btn:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .el-dialog {
    width: 90% !important;
    margin: 10% auto !important;
  }
  
  .el-form-item {
    margin-bottom: 16px;
  }
  
  .el-form-item__label {
    width: 100px !important;
  }
  
  .el-form-item__content {
    margin-left: 110px !important;
  }
  
  .avatar-uploader .el-upload {
    width: 100%;
  }
  
  .avatar-uploader-icon,
  .avatar {
    width: 100%;
    height: 150px;
  }
}

@media (max-width: 480px) {
  .el-form-item__label {
    width: 80px !important;
  }
  
  .el-form-item__content {
    margin-left: 90px !important;
  }
  
  .avatar-uploader-icon,
  .avatar {
    height: 120px;
  }
}

/* 动画效果 */
.el-dialog-enter-active,
.el-dialog-leave-active {
  transition: all 0.3s ease;
}

.el-dialog-enter-from {
  opacity: 0;
  transform: scale(0.9);
}

.el-dialog-leave-to {
  opacity: 0;
  transform: scale(1.1);
}

.el-dialog__headerbtn .el-dialog__close {
  transition: all 0.3s ease;
}

.el-dialog__headerbtn .el-dialog__close:hover {
  color: #409EFF;
  transform: scale(1.2);
}
</style>