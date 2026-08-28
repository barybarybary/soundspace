<template>
  <div class="min-h-screen bg-gradient-to-b from-gray-50 to-gray-100 font-sans">
    <!-- 店铺头部信息 -->
    <div class="glass-nav py-6">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div class="flex flex-col md:flex-row justify-between items-start md:items-center gap-6">
          <div class="flex items-center gap-4">
            <div class="shop-logo w-16 h-16 rounded-full bg-gradient-to-r from-blue-400 to-purple-500 flex items-center justify-center text-white text-2xl font-bold shadow-lg">
              {{ currentShopName.charAt(0) }}
            </div>
            <div>
              <h2 class="text-3xl font-bold text-gray-900 mb-2">{{ currentShopName }}</h2>
              <p class="text-gray-500">专业音频设备供应商</p>

            </div>
          </div>
          <div class="flex flex-col sm:flex-row gap-4 w-full sm:w-auto">
            <button 
              @click="goBack"
              class="btn btn-primary flex items-center justify-center gap-2"
            >
              <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 19l-7-7 7-7" />
              </svg>
              <span>返回商城</span>
            </button>
          </div>
        </div>
      </div>
    </div>
    
    <!-- 店铺商品列表 -->
    <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
      <!-- 分类筛选 -->
      <div class="mb-10">
        <div class="flex flex-col md:flex-row justify-between items-start md:items-center gap-4 mb-8">
          <h3 class="text-2xl font-semibold text-gray-800">店铺商品</h3>
          <div class="flex items-center gap-4">
            <div class="text-gray-500">{{ pagination.totalElements }} 件商品</div>
            <div class="glass-card p-3">
              <el-select v-model="sortBy" placeholder="排序方式" size="small" @change="handleSortChange">
                <el-option label="默认" value="default"></el-option>
                <el-option label="价格从低到高" value="price_asc"></el-option>
                <el-option label="价格从高到低" value="price_desc"></el-option>
                <el-option label="最新上架" value="newest"></el-option>
              </el-select>
            </div>
          </div>
        </div>
        
        <div v-if="loading" class="glass-card p-16 text-center">
          <div class="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500 mx-auto mb-4"></div>
          <p class="text-gray-500">加载中...</p>
        </div>
        
        <div v-else-if="error" class="glass-card p-16 text-center">
          <svg xmlns="http://www.w3.org/2000/svg" class="h-16 w-16 text-red-500 mx-auto mb-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
          </svg>
          <p class="text-red-500">{{ error }}</p>
        </div>
        
        <div v-else-if="products.length === 0" class="glass-card p-16 text-center">
          <svg xmlns="http://www.w3.org/2000/svg" class="h-16 w-16 text-gray-300 mx-auto mb-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
          </svg>
          <p class="text-gray-500">该店铺暂无商品</p>
        </div>
        
        <div v-else class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-8">
          <div 
            v-for="product in products" 
            :key="product.id" 
            class="glass-card hover:shadow-lg transition-all duration-300 overflow-hidden group"
            @click="viewProductDetail(product.id)"
          >
            <div class="relative aspect-square overflow-hidden bg-gray-50">
              <img 
                :src="product.cover || product.imageUrl" 
                :alt="product.name" 
                class="w-full h-full object-cover transition-transform duration-700 group-hover:scale-110"
                @error="$event.target.src='https://picsum.photos/500/500?random=product'"
              />

            </div>
            <div class="p-6">
              <h4 class="text-gray-800 font-semibold mb-3 line-clamp-2 h-16 group-hover:text-blue-600 transition-colors duration-300">{{ product.name }}</h4>
              <!-- 品牌信息显示 -->
              <div v-if="product.brandName" class="mb-2 text-sm text-blue-600 font-medium">
                {{ product.brandName }}
              </div>
              <div class="mb-4">
                <p class="text-2xl font-bold text-red-500">
                  <template v-if="product.discountPrice">
                    <span class="text-gray-400 line-through text-sm mr-2 align-text-top">¥{{ product.originalPrice || product.price }}</span>
                    <span>¥{{ product.discountPrice }}</span>
                  </template>
                  <template v-else>
                    ¥{{ product.price }}
                  </template>
                </p>
              </div>
              <!-- 商家用户显示库存，普通用户显示加入购物车按钮 -->
              <div v-if="isMerchant" class="w-full bg-gray-100 text-gray-700 font-medium py-2.5 px-4 rounded-lg text-center">
                库存: {{ product.stock || 0 }}
              </div>
              <button 
                v-else
                @click.stop="addToCart(product)"
                class="w-full bg-gradient-to-r from-blue-500 to-purple-600 hover:opacity-90 text-white font-medium py-2.5 px-4 rounded-lg transition-all duration-300 transform hover:-translate-y-1 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:ring-offset-2"
              >
                加入购物车
              </button>
            </div>
          </div>
        </div>
      </div>
      
      <!-- 分页 -->
      <div v-if="!loading && products.length > 0" class="flex justify-center mt-16">
        <div class="glass-card p-4">
          <el-pagination
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
            :current-page="pagination.currentPage"
            :page-sizes="[10, 20, 30, 50]"
            :page-size="pagination.pageSize"
            layout="total, sizes, prev, pager, next, jumper"
            :total="pagination.totalElements"
            background
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'ShopDetailView',
  props: {
    shopName: {
      type: String,
      required: true
    }
  },
  computed: {
    // 从Vuex获取用户类型，判断是否为商家
    isMerchant() {
      return this.$store.state.currentUserType === 'merchant';
    }
  },
  data() {
    return {
      currentShopName: '',
      products: [],
      loading: false,
      error: '',
      sortBy: 'default',
      pagination: {
        currentPage: 1,
        pageSize: 10,
        totalElements: 0,
        totalPages: 0
      }
    };
  },
  watch: {
    shopName: {
      immediate: true,
      handler(newShopName) {
        this.currentShopName = decodeURIComponent(newShopName);
        this.fetchShopProducts();
      }
    }
  },
  methods: {
    // 获取店铺商品
    async fetchShopProducts() {
      this.loading = true;
      this.error = '';
      
      try {
        // 调用后端接口获取店铺商品
        const response = await axios.get('/api/shop/products', {
          params: {
            shopName: this.currentShopName,
            page: this.pagination.currentPage - 1, // 后端从0开始
            size: this.pagination.pageSize,
            sort: this.sortBy
          }
        });
        
        const result = response.data;
        
        if (result.success) {
          // 转换数据格式以匹配前端展示需求
          let products = result.products.map(product => ({
            id: product.id,
            name: product.name,
            description: product.description,
            price: product.price,
            originalPrice: product.originalPrice || product.price,
            discountPrice: product.discountPrice,
            cover: product.cover,
            imageUrl: product.cover, // 兼容旧字段
            stock: product.stock,
            isHot: product.isHot,
            discount: product.discount,
            type: product.type,
            status: product.status,
            shopName: this.currentShopName
          }));
          
          // 过滤掉下架的商品
          products = products.filter(product => product.status !== 'unpublished');
          this.products = products;
          
          // 更新分页信息
          this.pagination.totalElements = result.totalElements;
          this.pagination.totalPages = result.totalPages;
        } else {
          this.error = result.message || '获取商品列表失败';
          this.products = [];
        }
      } catch (error) {
        console.error('获取店铺商品失败:', error);
        this.error = '网络错误，请稍后重试';
        this.products = [];
        
        // 如果后端接口不可用，可以使用备用数据
        if (error.response && error.response.status === 404) {
          this.loadSampleData();
        }
      } finally {
        this.loading = false;
      }
    },
    
    // 备用：加载示例数据
    loadSampleData() {
      const allProducts = [
        {
          id: 1,
          name: '吉他背带套装',
          price: 99,
          imageUrl: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=guitar%20strap%20set%20with%20metal%20buckle%20and%20padding&image_size=square',
          shopName: 'lbr的小店',
          cover: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=guitar%20strap%20set%20with%20metal%20buckle%20and%20padding&image_size=square',
          isHot: true
        },
        {
          id: 2,
          name: '专业监听耳机',
          price: 299,
          imageUrl: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=professional%20studio%20monitoring%20headphones%20black&image_size=square',
          shopName: '专业音频设备店',
          cover: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=professional%20studio%20monitoring%20headphones%20black&image_size=square',
          isHot: true
        },
        {
          id: 3,
          name: '电子琴',
          price: 1299,
          imageUrl: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=electronic%20keyboard%20piano%20with%20multiple%20keys&image_size=square',
          shopName: '乐器专家',
          cover: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=electronic%20keyboard%20piano%20with%20multiple%20keys&image_size=square'
        },
        {
          id: 4,
          name: '黑胶唱片',
          price: 199,
          discountPrice: 149,
          imageUrl: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=vinyl%20record%20with%20vintage%20cover&image_size=square',
          shopName: '专业音频设备店',
          cover: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=vinyl%20record%20with%20vintage%20cover&image_size=square'
        },
        {
          id: 5,
          name: '麦克风',
          price: 599,
          imageUrl: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=professional%20condenser%20microphone%20with%20shock%20mount&image_size=square',
          shopName: '专业音频设备店',
          cover: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=professional%20condenser%20microphone%20with%20shock%20mount&image_size=square',
          isHot: true
        },
        {
          id: 6,
          name: '音频接口',
          price: 899,
          discountPrice: 799,
          imageUrl: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=audio%20interface%20with%20multiple%20inputs&image_size=square',
          shopName: '专业音频设备店',
          cover: 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=audio%20interface%20with%20multiple%20inputs&image_size=square'
        }
      ];
      
      let filteredProducts = allProducts.filter(product => 
        product.shopName === this.currentShopName
      );
      
      // 前端排序
      switch (this.sortBy) {
        case 'price_asc':
          filteredProducts.sort((a, b) => (a.discountPrice || a.price) - (b.discountPrice || b.price));
          break;
        case 'price_desc':
          filteredProducts.sort((a, b) => (b.discountPrice || b.price) - (a.discountPrice || a.price));
          break;
        case 'newest':
          filteredProducts.sort((a, b) => b.id - a.id);
          break;
        default:
          // 默认排序
          break;
      }
      
      this.products = filteredProducts;
      this.pagination.totalElements = filteredProducts.length;
    },
    
    // 查看商品详情
    viewProductDetail(productId) {
      this.$router.push({
        name: 'Product',
        params: { id: productId }
      });
    },
    
    // 加入购物车
    addToCart(product) {
      const cartProduct = {
        id: product.id,
        name: product.name,
        price: product.discountPrice || product.price,
        originalPrice: product.originalPrice || product.price,
        imageUrl: product.cover || product.imageUrl,
        quantity: 1,
        stock: product.stock || 999
      };
      
      // 直接添加到本地购物车并保存
      // 首先获取当前购物车数据
      const storageKey = this.getCartStorageKey();
      const storedCartItems = localStorage.getItem(storageKey);
      let cartItems = storedCartItems ? JSON.parse(storedCartItems) : [];
      
      // 查找是否已有该商品
      const existingItem = cartItems.find(item => item.id === product.id);
      
      if (existingItem) {
        if (existingItem.quantity < (existingItem.stock || 999)) {
          existingItem.quantity++;
        }
      } else {
        // 为新商品生成cartItemId
        cartProduct.cartItemId = Date.now() + Math.floor(Math.random() * 1000);
        cartItems.push(cartProduct);
      }
      
      // 保存回localStorage
      localStorage.setItem(storageKey, JSON.stringify(cartItems));
      
      this.$message.success('已加入购物车');
    },
    
    // 获取当前用户的购物车存储键名
    getCartStorageKey() {
      try {
        // 尝试从localStorage获取用户信息
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          const userId = user.id || user.userId;
          if (userId) {
            return `cartItems_${userId}`;
          }
        }
        // 尝试从Vuex获取用户信息
        if (this.$store && this.$store.state.currentUser) {
          const user = this.$store.state.currentUser;
          const userId = user.id || user.userId;
          if (userId) {
            return `cartItems_${userId}`;
          }
        }
        // 如果没有用户信息，使用默认键名
        return 'cartItems';
      } catch (error) {
        console.error('获取用户信息失败:', error);
        return 'cartItems';
      }
    },
    
    // 返回商城
    goBack() {
      this.$router.push({ name: 'Shop' });
    },
    
    // 分页处理
    handleSizeChange(val) {
      this.pagination.pageSize = val;
      this.pagination.currentPage = 1; // 重置到第一页
      this.fetchShopProducts();
    },
    
    handleCurrentChange(val) {
      this.pagination.currentPage = val;
      this.fetchShopProducts();
    },
    
    // 排序处理
    handleSortChange(val) {
      this.sortBy = val;
      this.pagination.currentPage = 1; // 重置到第一页
      this.fetchShopProducts();
    }
  }
};
</script>

