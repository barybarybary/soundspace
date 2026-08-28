<template>
  <div class="music-shop">
    <!-- 店铺页面头部 -->
    <div v-if="isShopPage && currentShopName" class="shop-header">
      <div class="shop-header-content">
        <div class="shop-info">
          <div class="shop-logo">
            <i class="el-icon-s-shop"></i>
          </div>
          <div class="shop-details">
            <h1 class="shop-name">{{ currentShopName }}</h1>
            <div class="shop-stats">
              <span class="stat-item">
                <i class="el-icon-goods"></i>
                <span>{{ pagination.totalElements }} 商品</span>
              </span>
              <span class="stat-item">
                <i class="el-icon-time"></i>
                <span>营业时间: 9:00-21:00</span>
              </span>
            </div>
          </div>
        </div>
        <div class="shop-actions">
          <el-button type="primary" size="large" class="follow-btn">
            <i class="el-icon-star-off"></i>
            关注店铺
          </el-button>
          <el-button type="default" size="large" class="contact-btn">
            <i class="el-icon-chat-line-round"></i>
            联系客服
          </el-button>
        </div>
      </div>
    </div>

    <!-- 轮播图区域 -->
    <div v-if="!isShopPage" class="carousel-section">
      <el-carousel :interval="5000" height="500px" arrow="always" indicator-position="outside">
        <el-carousel-item v-for="(slide, index) in carouselSlides" :key="index">
          <div class="carousel-slide" :style="{ backgroundImage: `url(${slide.image})` }" @click="handleSlideClick(slide)">
            <div class="slide-overlay"></div>
            <div class="slide-content">
              <div class="category-tag" v-if="slide.category">{{ slide.category }}</div>
              <h2 class="slide-title">{{ slide.title }}</h2>
              <p class="slide-subtitle" v-if="slide.subtitle">{{ slide.subtitle }}</p>
            </div>
          </div>
        </el-carousel-item>
        <!-- 合作品牌入口 -->
        <el-carousel-item>
          <div class="carousel-slide brand-entry" @click="goToBrandDetail(1)">
            <div class="slide-overlay"></div>
            <div class="slide-content">
              <div class="category-tag">合作品牌</div>
              <h2 class="slide-title">探索优质音乐品牌</h2>
              <p class="slide-subtitle">与全球顶尖音乐品牌深度合作，为您提供最优质的音乐产品与服务</p>
              <div class="brand-logos">
                <div class="brand-logo-item" v-for="brand in brands.slice(0, 4)" :key="brand.id">
                  <img :src="brand.logo || 'https://picsum.photos/300/300?random=brand'" :alt="brand.name" class="brand-logo-img" @error="handleImageError" />
                </div>
              </div>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </div>

    <!-- 搜索框区域 -->
    <div class="search-section">
      <div class="search-container">
        <el-input
          v-model="searchQuery"
          :placeholder="isShopPage ? `在${currentShopName}中搜索商品...` : '搜索音乐设备、乐器、配件、演出票务...'"
          class="search-input"
          size="large"
          @keyup.enter="handleSearch"
        >
          <template #append>
            <el-button type="primary" icon="el-icon-search" @click="handleSearch">搜索</el-button>
          </template>
        </el-input>
      </div>
    </div>

    <!-- 分类筛选 -->
    <div class="category-filter">
      <div class="filter-title">商品分类</div>
      <div class="filter-options">
        <div 
          v-for="category in categories" 
          :key="category.id"
          :class="['filter-option', { active: currentFilter === category.id }]"
          @click="changeCategory(category.id)"
        >
          <i :class="category.icon"></i>
          <span>{{ category.name }}</span>
        </div>
      </div>
    </div>

    <!-- 排序选项 -->
    <div class="sort-section">
      <div class="sort-title">推荐排序</div>
      <div class="sort-options">
        <div 
          v-for="sort in sortOptions" 
          :key="sort.id"
          :class="['sort-option', { active: currentSort === sort.id }]"
          @click="changeSort(sort.id)"
        >
          <span>{{ sort.name }}</span>
        </div>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <el-skeleton :rows="6" animated />
    </div>

    <!-- 商品列表 -->
    <div v-else class="product-list">
      <div 
        class="product-card" 
        v-for="product in products" 
        :key="product.id"
        @click="goToProductView(product)"
      >
        <div class="product-image">
          <img :src="product.cover || 'https://picsum.photos/500/500?random=product'" :alt="product.name" @error="handleImageError" />
          <div class="product-tags">
            <span v-if="product.stock < 10" class="tag low-stock">仅剩{{ product.stock }}件</span>
            <span v-if="product.type === 'TICKET'" class="tag ticket">票务</span>
          </div>
        </div>
        <div class="product-info">
          <h3 class="product-name">{{ product.name }}</h3>
          
          <!-- 新增：店铺名称显示 -->
          <div class="shop-info" v-if="product.shopName">
            <i class="el-icon-s-shop"></i>
            <span class="shop-name" @click.stop="goToShopPage(product.shopName)">{{ product.shopName }}</span>
          </div>
          
          <p class="product-description">{{ product.description }}</p>
          <div class="product-price-section">
            <div class="product-price">
              <span class="current-price">¥{{ product.price.toLocaleString() }}</span>
              <span v-if="product.originalPrice" class="original-price">¥{{ product.originalPrice.toLocaleString() }}</span>
            </div>
            <div class="product-actions">
              <el-button 
                v-if="product.type !== 'TICKET'"
                type="primary" 
                size="small" 
                @click.stop="addToCart(product)"
                :disabled="product.stock === 0"
                class="add-to-cart-btn"
              >
                {{ product.stock === 0 ? '缺货' : '加入购物车' }}
              </el-button>
              <el-button 
                v-else
                type="success" 
                size="small" 
                @click.stop="goToTicketDetail(product)"
                class="buy-ticket-btn"
              >
                选座购票
              </el-button>
            </div>
          </div>
          <!-- 商品变体信息 -->
          <div v-if="product.variants && product.variants.length > 0" class="product-variants">
            <el-tag 
              v-for="variant in product.variants.slice(0, 3)" 
              :key="variant.id"
              size="small"
              class="variant-tag"
            >
              {{ variant.name }}
            </el-tag>
            <span v-if="product.variants.length > 3" class="more-variants">
              +{{ product.variants.length - 3 }}种
            </span>
          </div>
        </div>
      </div>
    </div>

    <!-- 没有商品时的提示 -->
    <div v-if="!loading && products.length === 0" class="no-data">
      <i class="el-icon-shopping-cart-1 no-data-icon"></i>
      <p class="no-data-text">暂无相关商品</p>
      <el-button type="primary" @click="resetFilters">查看所有商品</el-button>
    </div>

    <!-- 分页 -->
    <div v-if="!loading && pagination.totalElements > 0" class="pagination-container">
      <el-pagination
        background
        layout="prev, pager, next, total, sizes"
        :total="pagination.totalElements"
        :page-size="pageSize"
        :page-sizes="[12, 24, 36, 48]"
        :current-page="currentPage"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
      />
    </div>

    <!-- 合作平台区域 - 水平滚动版 -->
    <div class="partnership-section">
      <div class="partnership-header">
        <h2 class="section-title">合作平台</h2>
        <p class="section-subtitle">与全球顶尖音乐品牌深度合作，为您提供最优质的音乐产品与服务</p>
      </div>
      
      <!-- 水平滚动容器 -->
      <div class="partnership-scroll-container">
        <div class="partnership-scroll-wrapper">
          <div class="partnership-card" v-for="brand in brands" :key="brand.id" @click="goToBrandDetail(brand.id)">
            <div class="partnership-logo">
              <img :src="brand.logo || 'https://picsum.photos/300/300?random=brand'" :alt="brand.name" @error="handleImageError" />
            </div>
            <div class="partnership-info">
              <h3 class="brand-name">{{ brand.name }}</h3>
              <p class="brand-description">{{ getBrandDescription(brand.name) }}</p>
              <div class="partnership-stats">
                <span class="stat">
                  <i class="el-icon-star-on"></i>
                  官方授权
                </span>
                <span class="stat">
                  <i class="el-icon-check"></i>
                  正品保障
                </span>
              </div>
            </div>
            <div class="partnership-actions">
              <el-button 
                type="primary" 
                size="small" 
                class="explore-btn"
                @click.stop="exploreBrandProducts(brand.name)"
              >
                探索产品
              </el-button>
            </div>
          </div>
        </div>
        
        <!-- 滚动提示 -->
        <div class="scroll-hint">
          <i class="el-icon-d-arrow-right"></i>
          <span>左右滑动查看更多品牌</span>
        </div>
      </div>
      
      <div class="partnership-features">
        <div class="feature-item">
          <i class="el-icon-medal"></i>
          <h4>品牌认证</h4>
          <p>所有合作品牌均经过严格筛选和认证</p>
        </div>
        <div class="feature-item">
          <i class="el-icon-shopping-bag-1"></i>
          <h4>正品保障</h4>
          <p>100%正品保证，假一赔十</p>
        </div>
        <div class="feature-item">
          <i class="el-icon-headset"></i>
          <h4>专业服务</h4>
          <p>专业音乐顾问提供一对一服务</p>
        </div>
        <div class="feature-item">
          <i class="el-icon-refresh"></i>
          <h4>无忧售后</h4>
          <p>7天无理由退换，1年质保</p>
        </div>
      </div>
    </div>

    <!-- 购物车侧边栏 -->
    <div class="cart-sidebar" :class="{ active: cartVisible }">
      <div class="cart-header">
        <h3>购物车 ({{ cartItemCount }})</h3>
        <i class="el-icon-close" @click="closeCart"></i>
      </div>
      <div class="cart-content">
        <div v-if="cartItems.length === 0" class="empty-cart">
          <i class="el-icon-shopping-cart-1"></i>
          <p>购物车为空</p>
          <el-button type="primary" @click="closeCart">继续购物</el-button>
        </div>
        <div v-else class="cart-items">
          <div 
            v-for="item in cartItems" 
            :key="item.cartItemId || item.id" 
            class="cart-item"
          >
            <div class="item-image">
              <img :src="item.cover || 'https://picsum.photos/500/500?random=product'" :alt="item.name" @error="handleImageError" />
            </div>
            <div class="item-details">
              <h4 class="item-name">{{ item.name }}</h4>
              <p class="item-price">¥{{ item.price }}</p>
              <div class="quantity-control">
                <el-button 
                  size="mini" 
                  @click="decreaseQuantity(item)"
                  :disabled="item.quantity <= 1"
                >
                  -
                </el-button>
                <span class="quantity">{{ item.quantity }}</span>
                <el-button 
                  size="mini" 
                  @click="increaseQuantity(item)"
                  :disabled="item.quantity >= item.stock"
                >
                  +
                </el-button>
              </div>
            </div>
            <div class="item-actions">
              <el-button 
                type="danger" 
                size="mini" 
                icon="el-icon-delete" 
                circle
                @click="removeFromCart(item)"
              ></el-button>
            </div>
          </div>
        </div>
      </div>
      <div v-if="cartItems.length > 0" class="cart-footer">
        <div class="cart-total">
          <span>总计: ¥{{ cartTotalPrice }}</span>
        </div>
        <div class="cart-actions">
          <el-button type="primary" @click="goToCheckout">去结算</el-button>
          <el-button @click="clearCart">清空购物车</el-button>
        </div>
      </div>
    </div>

    <!-- 购物车遮罩层 -->
    <div class="cart-overlay" v-if="cartVisible" @click="closeCart"></div>

    <!-- 购物车按钮 -->
    <div class="floating-cart" @click="toggleCart">
      <i class="el-icon-shopping-cart-1"></i>
      <span v-if="cartItemCount > 0" class="cart-badge">{{ cartItemCount }}</span>
    </div>

    <!-- 店铺商品弹窗已替换为页面跳转 -->
  </div>
</template>

<script>
export default {
  name: 'ShopView',
  data() {
    return {
      searchQuery: '',
      currentFilter: 'all',
      currentSort: 'all',
      currentPage: 1,
      pageSize: 12,
      cartVisible: false,
      loading: false,
      brandsLoading: false,
      // 店铺相关
      currentShopName: '',
      isShopPage: false,
      
      // 分页信息
      pagination: {
        totalElements: 0,
        totalPages: 0,
        number: 0,
        size: 12
      },
      
      // 商品列表（来自API）
      products: [],
      
      // 购物车
      cartItems: [],
      
      // 品牌列表（从API获取）
      brands: [],
      
      // 轮播图
      carouselSlides: [
        {
          title: '热门演唱会门票',
          subtitle: '周杰伦、五月天等热门演唱会门票热销中',
          image: 'https://picsum.photos/1350/500?random=ticket',
          category: '演出票务',
          link: '/tickets',
          type: 'route'
        },
        {
          title: '专业录音设备专场',
          subtitle: '专业级录音设备，为音乐创作保驾护航',
          image: 'https://picsum.photos/1350/500?random=audio',
          category: '音频设备'
          // 移除link和type，因为点击后直接触发分类筛选
        },
        {
          title: '热门乐器限时优惠',
          subtitle: '精选热门乐器，限时特惠中',
          image: 'https://picsum.photos/1350/500?random=instrument',
          category: '乐器'
          // 移除link和type，因为点击后直接触发分类筛选
        }
      ],
      
      // 分类
      categories: [
        { id: 'all', name: '全部商品', icon: 'el-icon-s-grid' },
        { id: 'TICKET', name: '演出票务', icon: 'el-icon-tickets' },
        { id: 'INSTRUMENT', name: '乐器', icon: 'el-icon-headset' },
        { id: 'AUDIO', name: '音频设备', icon: 'el-icon-microphone' },
        { id: 'ACCESSORY', name: '配件', icon: 'el-icon-box' },
        { id: 'DIGITAL', name: '数字音乐', icon: 'el-icon-video-play' }
      ],
      
      // 排序选项
      sortOptions: [
        { id: 'all', name: '全部' },
        { id: 'price,asc', name: '价格从低到高' },
        { id: 'price,desc', name: '价格从高到低' },
        { id: 'createdAt,desc', name: '最新上架' }
      ]
    };
  },
  computed: {
    cartItemCount() {
      return this.cartItems.reduce((total, item) => total + item.quantity, 0);
    },
    cartTotalPrice() {
      return this.cartItems.reduce((total, item) => total + (item.price * item.quantity), 0).toFixed(2);
    },
    // 获取购物车项ID列表
    cartItemIds() {
      return this.cartItems
        .filter(item => item.cartItemId) // 确保有cartItemId
        .map(item => item.cartItemId);
    }
  },
  watch: {
    currentFilter() {
      this.currentPage = 1;
      this.fetchProducts();
    },
    currentSort() {
      this.currentPage = 1;
      this.fetchProducts();
    },
    searchQuery() {
      this.debouncedSearch();
    }
  },
  created() {
    // 从localStorage加载购物车
    this.loadCartFromLocalStorage();
    
    // 检查是否有店铺名称参数
    if (this.$route.params.shopName) {
      this.currentShopName = decodeURIComponent(this.$route.params.shopName);
      this.isShopPage = true;
    }
    
    // 初始化获取商品数据
    this.fetchProducts();
    // 获取品牌列表
    this.fetchBrands();
    
    // 创建防抖搜索
    this.debouncedSearch = this.debounce(this.handleSearch, 500);
  },
  
  mounted() {
    // 页面挂载时重新加载商品数据，确保刷新时能看到新的商品
    this.fetchProducts();
    // 页面挂载时获取品牌列表
    this.fetchBrands();
  },
  
  activated() {
    // 页面激活时重新加载商品数据，确保从其他页面返回时能看到新的商品
    this.fetchProducts();
  },
  methods: {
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
    
    // 从localStorage加载购物车数据
    loadCartFromLocalStorage() {
      const storageKey = this.getCartStorageKey();
      const storedCartItems = localStorage.getItem(storageKey);
      if (storedCartItems) {
        let cartItems = JSON.parse(storedCartItems);
        
        // 确保每个购物车项都有cartItemId
        let needUpdate = false;
        cartItems = cartItems.map(item => {
          if (!item.cartItemId) {
            // 为旧的购物车项生成cartItemId
            item.cartItemId = Date.now() + Math.floor(Math.random() * 1000);
            needUpdate = true;
          }
          
          // 确保有productId字段
          if (!item.productId && item.id) {
            item.productId = item.id;
          }
          
          return item;
        });
        
        this.cartItems = cartItems;
        
        // 如果有更新，保存回localStorage
        if (needUpdate) {
          this.saveCartToLocalStorage();
        }
      }
    },
    
    // 保存购物车到localStorage
    saveCartToLocalStorage() {
      const storageKey = this.getCartStorageKey();
      localStorage.setItem(storageKey, JSON.stringify(this.cartItems));
    },
    

    
    // 获取商品列表
    async fetchProducts() {
      this.loading = true;
      try {
        // 构建请求参数
        const params = {
          page: this.currentPage - 1, // 后端页码从0开始
          size: 30, // 获取30个商品
          sort: this.currentSort === 'all' ? 'createdAt,desc' : this.currentSort
        };
        
        let url = '/api/products';
        
        // 如果是店铺页面，使用店铺商品接口
        if (this.isShopPage && this.currentShopName) {
          url = '/api/products/shop';
          params.shopName = this.currentShopName;
        }
        // 如果有搜索关键词，使用搜索接口
        else if (this.searchQuery && this.searchQuery.trim() !== '') {
          url = '/api/products/search';
          params.keyword = this.searchQuery;
          // 如果有分类筛选，也传递类型参数
          if (this.currentFilter !== 'all') {
            params.type = this.currentFilter;
          }
        } 
        // 如果有分类筛选，使用分类接口
        else if (this.currentFilter !== 'all') {
          url = `/api/products/type/${this.currentFilter}`;
        }
        
        // 调用API
        const response = await this.$axios.get(url, { params });
        
        if (response.data && response.data.content) {
          // 确保 products 是数组
          let products = response.data.content || [];
          console.log('ShopView 过滤前商品数:', products.length);
          
          // 确保商品有必要的字段
          products.forEach(product => {
            // 如果商品没有图片，使用默认图片
            if (!product.cover) {
              product.cover = 'https://picsum.photos/500/500?random=product';
            }
          });
          
          // 使用统一过滤函数
          products = products.filter(product => !this.isProductUnpublished(product));
          console.log('ShopView 过滤后商品数:', products.length);
          
          // 随机排序
          this.products = this.shuffleArray(products);
          this.pagination.totalElements = products.length;  // 关键：更新总数为过滤后的数量
          this.pagination.totalPages = Math.ceil(products.length / this.pagination.size);
          this.pagination.number = 0;
        } else {
          // 没有数据时显示空数组
          this.products = [];
          this.pagination.totalElements = 0;
        }
        
      } catch (error) {
        console.error('获取商品列表失败:', error);
        this.$message.error('获取商品列表失败');
        
        // 错误时显示空数组
        this.products = [];
        this.pagination.totalElements = 0;
      } finally {
        this.loading = false;
      }
    },
    
    // 防抖函数
    debounce(func, wait) {
      let timeout;
      return function executedFunction(...args) {
        const later = () => {
          clearTimeout(timeout);
          func(...args);
        };
        clearTimeout(timeout);
        timeout = setTimeout(later, wait);
      };
    },
    
    // 搜索
    handleSearch() {
      this.currentPage = 1;
      this.fetchProducts();
    },
    
    // 切换分类
    changeCategory(categoryId) {
      this.currentFilter = categoryId;
    },
    
    // 切换排序
    changeSort(sortId) {
      this.currentSort = sortId;
    },
    
    // 重置筛选条件
    resetFilters() {
      this.searchQuery = '';
      this.currentFilter = 'all';
      this.currentSort = 'sales';
      this.currentPage = 1;
      this.fetchProducts();
    },
    
    // 分页
    handlePageChange(page) {
      this.currentPage = page;
      this.fetchProducts();
      window.scrollTo({ top: 0, behavior: 'smooth' });
    },
    
    // 改变每页大小
    handleSizeChange(size) {
      this.pageSize = size;
      this.currentPage = 1;
      this.fetchProducts();
    },
    
    // 探索品牌
    exploreBrand(brand) {
      this.$message({
        message: `正在探索 ${brand.name} 的产品`,
        type: 'info'
      });
      // 这里可以跳转到品牌详情页或搜索该品牌的产品
      this.$router.push({
        name: 'ProductSearch',
        query: { brand: brand.name }
      });
    },
    
    // 购物车相关方法
    addToCart(product) {
      if (product.stock === 0) {
        this.$message.warning('该商品暂时缺货');
        return;
      }
      
      // 查找购物车中是否已有该商品
      const existingItem = this.cartItems.find(item => 
        item.id === product.id && 
        item.selectedColor === product.selectedColor && 
        item.selectedSize === product.selectedSize
      );
      
      if (existingItem) {
        if (existingItem.quantity >= product.stock) {
          this.$message.warning('库存不足，无法添加更多');
          return;
        }
        existingItem.quantity += 1;
      } else {
        // 生成唯一的购物车项ID
        const cartItemId = Date.now() + Math.floor(Math.random() * 1000);
        
        // 确保所有必要字段都有值
        const cartItem = { 
          ...product, 
          cartItemId: cartItemId, // 添加购物车项ID
          quantity: 1,
          selectedColor: product.selectedColor || null,
          selectedSize: product.selectedSize || null,
          variantId: product.variantId || null,
          // 新增品牌信息
          brandId: product.brandId,
          brandName: product.brandName
        };
        
        // 确保有 productId 字段
        if (!cartItem.productId && cartItem.id) {
          cartItem.productId = cartItem.id;
        }
        
        this.cartItems.push(cartItem);
      }
      
      this.saveCartToLocalStorage();
      this.$message.success(`已将 ${product.name} 添加到购物车`);
    },
    
    removeFromCart(item) {
      const index = this.cartItems.findIndex(cartItem => cartItem.cartItemId === item.cartItemId);
      if (index !== -1) {
        this.cartItems.splice(index, 1);
        this.saveCartToLocalStorage();
        this.$message.success('已从购物车中移除商品');
      }
    },
    
    increaseQuantity(item) {
      if (item.quantity < item.stock) {
        item.quantity += 1;
        this.saveCartToLocalStorage();
      } else {
        this.$message.warning('库存不足，无法添加更多');
      }
    },
    
    decreaseQuantity(item) {
      if (item.quantity > 1) {
        item.quantity -= 1;
        this.saveCartToLocalStorage();
      }
    },
    
    clearCart() {
      this.cartItems = [];
      this.saveCartToLocalStorage();
      this.$message.success('购物车已清空');
    },
    
    // 路由跳转
    goToProductView(product) {
      // 如果是票务商品，给用户选择
      if (product.type === 'TICKET') {
        this.showTicketNavigationDialog(product);
      } else {
        // 非票务商品，正常跳转
        this.$router.push({ 
          name: 'Product', 
          params: { id: product.id }
        });
      }
    },
    
    // 票务详情跳转（带提示）
    goToTicketDetail(product) {
      this.showTicketNavigationDialog(product);
    },
    
    // 显示票务导航对话框
    showTicketNavigationDialog(product) {
      const message = `
        <div style="text-align: left;">
          <p><strong>${product.name}</strong></p>
          <p>这是一张演出票务，您可以选择：</p>
          <ul style="margin-left: 20px; margin-top: 10px;">
            <li><strong>专业票务页面</strong>：查看更多演出、筛选城市/艺人</li>
            <li><strong>直接购买</strong>：直接选择座位并购买此票</li>
          </ul>
        </div>
      `;
      
      this.$confirm(message, '票务导航', {
        confirmButtonText: '去专业票务页面',
        cancelButtonText: '取消',
        type: 'info',
        dangerouslyUseHTMLString: true
      }).then(() => {
        // 跳转到专业票务页面
        this.$router.push({ name: 'Tickets' });
      }).catch(() => {
        // 点击取消，不跳转任何页面
        this.$message.info('已取消票务操作');
      });
    },
    
    // 跳转到专业票务页面
    goToTicketsPage() {
      this.$router.push({ name: 'TicketsView' });
    },
    
    // 跳转到品牌详情页面
    goToBrandDetail(brandId) {
      console.log('跳转到品牌详情，ID:', brandId);
      this.$router.push({ 
        name: 'BrandDetail', 
        params: { id: brandId }
      });
    },
    
    toggleCart() {
      this.cartVisible = !this.cartVisible;
    },
    
    closeCart() {
      this.cartVisible = false;
    },
    
    // 去结算
    goToCheckout() {
      if (this.cartItems.length === 0) {
        this.$message.warning('购物车为空，无法结算');
        return;
      }
      
      // 准备结算数据
      const checkoutData = {
        type: 'cart', // 标记为购物车结算
        items: this.cartItems.map(item => {
          const cartItem = {
            productId: item.id, // 确保有 productId
            productName: item.name,
            cover: item.cover,
            price: item.price,
            quantity: item.quantity || 1,
            selectedColor: item.selectedColor || null,
            selectedSize: item.selectedSize || null,
            variantId: item.variantId || null
          };
          
          // 如果有cartItemId也传递过去
          if (item.cartItemId) {
            cartItem.cartItemId = item.cartItemId;
          }
          
          return cartItem;
        }),
        cartItemIds: this.cartItemIds, // 保留原有的cartItemIds，用于备用
        totalPrice: this.cartTotalPrice
      };
      
      console.log('准备结算数据:', checkoutData);
      
      // 保存到sessionStorage，供支付页面使用
      sessionStorage.setItem('checkoutData', JSON.stringify(checkoutData));
      
      // 跳转到支付页面
      this.$router.push('/payment');
    },
    
    // 获取品牌描述（备用方法）
    getBrandDescription(brandName) {
      const descriptions = {
        'GRADO': '美国高端耳机品牌，以开放式耳机设计闻名',
        'HIFIMAN': '中国高端音频设备制造商，专注平板耳机技术',
        'XIARRY GUITAR': '专业吉他制造商，提供高品质乐器',
        'SENNHEISER': '德国音频巨头，专业录音和监听设备',
        'YAMAHA': '日本乐器制造商，涵盖各类音乐器材',
        'ROLAND': '电子乐器领导品牌，数码钢琴和合成器专家',
        'SHURE': '美国专业音频品牌，经典麦克风制造商',
        'FOCUSRITE': '英国音频接口品牌，专业录音解决方案'
      };
      return descriptions[brandName] || '知名音乐设备品牌，提供优质产品';
    },
    
    // 探索品牌产品
    exploreBrandProducts(brandName) {
      this.searchQuery = brandName;
      this.handleSearch();
    },
    
    // 跳转到店铺页面
    goToShopPage(shopName) {
      console.log('跳转到店铺页面:', shopName);
      const encodedShopName = encodeURIComponent(shopName);
      // 导航到店铺详情页面
      this.$router.push({
        name: 'ShopDetail',
        params: { shopName: encodedShopName }
      });
    },
    
    // 处理轮播图点击
    handleSlideClick(slide) {
      // 对于专业录音设备专场，触发音频设备分类筛选
      if (slide.title === '专业录音设备专场') {
        this.changeCategory('AUDIO');
      } 
      // 对于热门乐器限时优惠，触发乐器分类筛选
      else if (slide.title === '热门乐器限时优惠') {
        this.changeCategory('INSTRUMENT');
      } 
      else if (slide.link) {
        if (slide.type === 'route') {
          this.$router.push(slide.link);
        } else {
          window.open(slide.link, '_blank');
        }
      }
    },
    
    // 图片加载错误处理
    handleImageError(event) {
      // 使用备用图片链接
      event.target.src = 'https://picsum.photos/500/500?random=default';
    },
    
    // 随机排序数组
    shuffleArray(array) {
      const newArray = [...array];
      for (let i = newArray.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [newArray[i], newArray[j]] = [newArray[j], newArray[i]];
      }
      return newArray;
    },
    
    // 获取品牌列表
    async fetchBrands() {
      this.brandsLoading = true;
      try {
        const response = await this.$axios.get('/api/brands');
        const data = response.data;

        if (Array.isArray(data)) {
          // 后端直接返回数组（/api/brands 接口）
          this.brands = data;
        } else if (data && data.success && Array.isArray(data.data)) {
          // 兼容 { success, data } 格式
          this.brands = data.data;
        } else if (data && Array.isArray(data.content)) {
          // 兼容分页对象 { content: [...] } 格式
          this.brands = data.content;
        } else {
          // 未匹配到任何格式，使用默认数据（便于调试）
          console.warn('品牌数据格式异常，使用默认数据', data);
          this.brands = [];
        }
      } catch (error) {
        console.error('获取品牌列表失败:', error);
        // 降级：使用默认品牌数据（或保持空数组）
        this.brands = [];
      } finally {
        this.brandsLoading = false;
      }
    },

    // 判断商品是否下架
    isProductUnpublished(product) {
      const unpublishedValues = ['unpublished', 'inactive', 'disabled', '0', 0, false, 'offline', '下架'];
      const statusFields = ['status', 'productStatus', 'state', 'publishStatus', 'enabled'];
      let status = null;
      // 尝试所有可能的状态字段
      for (const field of statusFields) {
        if (product[field] !== undefined) {
          status = product[field];
          break;
        }
      }
      console.log('商品 ID:', product.id, '状态值:', status);
      // 如果没有找到状态字段，默认认为是上架状态
      if (status === null) {
        return false;
      }
      return unpublishedValues.includes(status);
    },
    
    // 获取店铺商品方法已移除，改为页面跳转
  }
};
</script>

<style scoped>
.music-shop {
    max-width: 1200px;
    margin: 0 auto;
    padding: 20px;
    min-height: 100vh;
    position: relative;
    background-color: var(--color-bg-primary);
    color: var(--color-text-primary);
}

/* 店铺头部样式 */
.shop-header {
  margin-bottom: 40px;
  padding: 30px;
  background: var(--glass-bg-white);
  border-radius: 16px;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
}

.shop-header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 30px;
  flex-wrap: wrap;
}

.shop-info {
  display: flex;
  align-items: center;
  gap: 20px;
  flex: 1;
  min-width: 300px;
}

.shop-logo {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  background: var(--gradient-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-white);
  font-size: 2rem;
  box-shadow: 0 4px 15px rgba(108, 92, 231, 0.3);
}

.shop-details {
  flex: 1;
}

.shop-details .shop-name {
  font-size: 2rem;
  font-weight: 700;
  margin-bottom: 10px;
  color: var(--color-text-primary);
  background: var(--gradient-primary);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.shop-stats {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
}

.shop-stats .stat-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 0.95rem;
  color: var(--color-text-secondary);
  padding: 8px 12px;
  background: var(--glass-bg-white-light);
  border-radius: 8px;
  border: 1px solid var(--glass-border);
}

.shop-stats .stat-item i {
  color: var(--color-primary);
  font-size: 1.1rem;
}

.shop-actions {
  display: flex;
  gap: 15px;
  flex-wrap: wrap;
}

.follow-btn {
  background: var(--gradient-primary) !important;
  border: none !important;
  color: var(--color-white) !important;
  padding: 12px 24px !important;
  font-weight: 600 !important;
  border-radius: 8px !important;
  transition: all 0.3s ease !important;
}

.follow-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 15px rgba(108, 92, 231, 0.4) !important;
}

.contact-btn {
  background: var(--glass-bg-white-light) !important;
  border: 1px solid var(--glass-border) !important;
  color: var(--color-text-primary) !important;
  padding: 12px 24px !important;
  font-weight: 600 !important;
  border-radius: 8px !important;
  transition: all 0.3s ease !important;
}

.contact-btn:hover {
  background: var(--glass-bg-white) !important;
  border-color: var(--color-primary) !important;
  color: var(--color-primary) !important;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(108, 92, 231, 0.2) !important;
}

/* 快速访问区域 */
.quick-access {
  margin-bottom: 30px;
}

.ticket-quick-access {
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-dark));
  color: var(--color-white);
  border: none;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 6px 20px rgba(108, 92, 231, 0.3);
  transition: all 0.3s ease;
}

.ticket-quick-access:hover {
  transform: translateY(-3px);
  box-shadow: 0 10px 25px rgba(108, 92, 231, 0.4);
}

.quick-access-content {
  padding: 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.quick-access-content h3 {
  font-size: 1.5rem;
  font-weight: 600;
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.quick-access-content h3 i {
  font-size: 1.8rem;
}

.quick-access-content p {
  font-size: 1rem;
  margin-bottom: 20px;
  opacity: 0.9;
  max-width: 500px;
}

.quick-access-btn {
  background: var(--color-white) !important;
  color: var(--color-primary) !important;
  border: none !important;
  padding: 10px 24px !important;
  font-weight: 600 !important;
  border-radius: 8px !important;
  transition: all 0.3s ease !important;
}

.quick-access-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(255, 255, 255, 0.2) !important;
}

/* 轮播图样式 */
.carousel-section {
  margin-bottom: 40px;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: var(--glass-shadow);
}

.carousel-slide {
  height: 100%;
  background-size: cover;
  background-position: center;
  display: flex;
  align-items: center;
  position: relative;
  cursor: pointer;
  transition: transform 0.3s ease;
}

.carousel-slide:hover {
  transform: scale(1.02);
}

.carousel-slide::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(to right, rgba(0,0,0,0.6), rgba(0,0,0,0.2));
}

.slide-content {
  position: relative;
  z-index: 1;
  color: white;
  padding: 0 60px;
  max-width: 50%;
}

.slide-content h2 {
  font-size: 2.5rem;
  margin-bottom: 15px;
  font-weight: 700;
}

.slide-content p {
  font-size: 1.1rem;
  margin-bottom: 25px;
  opacity: 0.9;
}

/* 品牌入口样式 */
.brand-entry {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.brand-logos {
  display: flex;
  gap: 20px;
  margin-bottom: 30px;
  flex-wrap: wrap;
}

.brand-logo-item {
  width: 80px;
  height: 60px;
  background: white;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
  overflow: hidden;
  padding: 10px;
  transition: transform 0.3s ease;
}

.brand-logo-item:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.3);
}

.brand-logo-img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

/* 搜索框样式 */
.search-section {
  margin-bottom: 40px;
  padding: 0 20px;
}

.search-container {
  max-width: 800px;
  margin: 0 auto;
}

.search-input {
  border-radius: 30px;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.search-input :deep(.el-input-group__append) {
  background-color: var(--color-primary);
  border: none;
  color: var(--color-white);
  padding: 0 25px;
}

.search-input :deep(.el-input__inner) {
  border: none;
  padding: 12px 20px;
  font-size: 1rem;
}

/* 分类筛选 */
.category-filter {
  margin-bottom: 30px;
}

.filter-title {
  font-size: 1.5rem;
  font-weight: 600;
  margin-bottom: 20px;
  color: var(--color-text-primary);
  text-align: center;
}

.filter-options {
  display: flex;
  justify-content: center;
  gap: 25px;
  flex-wrap: wrap;
}

.filter-option {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 15px 25px;
  background: var(--glass-bg-white);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
  min-width: 100px;
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
}

.filter-option:hover {
  background: var(--glass-bg-white-light);
  transform: translateY(-3px);
  box-shadow: var(--glass-shadow);
}

.filter-option.active {
    background: var(--color-primary);
    color: var(--color-white);
    border-color: var(--color-primary);
}

.filter-option i {
  font-size: 1.8rem;
  margin-bottom: 10px;
}

.filter-option span {
  font-size: 0.95rem;
  font-weight: 500;
}

/* 排序选项 */
.sort-section {
  margin-bottom: 30px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 10px;
}

.sort-title {
    font-size: 1.2rem;
    font-weight: 600;
    color: var(--color-text-primary);
  }

  .sort-options {
    display: flex;
    gap: 15px;
    flex-wrap: wrap;
  }

  .sort-option {
    padding: 8px 16px;
    background: var(--glass-bg-white-light);
    border-radius: 20px;
    cursor: pointer;
    transition: all 0.3s ease;
    font-size: 0.9rem;
    border: 1px solid transparent;
    color: var(--color-text-secondary);
  }

  .sort-option:hover {
    background: var(--glass-bg-white);
    border-color: rgba(108, 92, 231, 0.3);
  }

  .sort-option.active {
    background: var(--color-primary);
    color: var(--color-white);
    border-color: var(--color-primary);
  }

/* 加载状态 */
.loading-container {
  margin: 40px 0;
}

/* 商品列表 */
.product-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 25px;
  margin-bottom: 40px;
}

.product-card {
    background: var(--glass-bg-white);
    border-radius: 12px;
    overflow: hidden;
    box-shadow: var(--glass-shadow);
    transition: all 0.3s ease;
    cursor: pointer;
    display: flex;
    flex-direction: column;
    height: 100%;
}

.product-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 12px 40px rgba(108, 92, 231, 0.2);
}

.product-image {
  position: relative;
  width: 100%;
  height: 200px;
  overflow: hidden;
  flex-shrink: 0;
}

.product-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.product-card:hover .product-image img {
  transform: scale(1.05);
}

.product-tags {
  position: absolute;
  top: 10px;
  left: 10px;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.tag {
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 0.75rem;
  font-weight: 600;
  color: white;
}

.tag.hot {
    background: var(--gradient-primary);
}

.tag.discount {
    background: var(--color-success);
}

.tag.low-stock {
    background: var(--color-warning);
}

.tag.ticket {
    background: var(--gradient-primary);
}

.product-info {
  padding: 20px;
  display: flex;
  flex-direction: column;
  flex-grow: 1;
}

.product-name {
    font-size: 1.1rem;
    font-weight: 600;
    margin-bottom: 8px;
    color: var(--color-text-primary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

/* 新增：店铺信息样式 */
.shop-info {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
  color: var(--color-text-secondary);
  font-size: 0.85rem;
}

.shop-info i {
  color: var(--color-primary);
  font-size: 0.9rem;
}

.shop-name {
  color: var(--color-primary);
  font-weight: 500;
  transition: color 0.3s ease;
}

.shop-name:hover {
  color: var(--color-primary-dark);
  text-decoration: underline;
  cursor: pointer;
}

/* 新增：品牌信息样式 */
.brand-info {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
  color: var(--color-text-secondary);
  font-size: 0.85rem;
}

.brand-info i {
  color: var(--color-primary);
  font-size: 0.9rem;
}

.brand-name {
  color: var(--color-primary);
  font-weight: 500;
  transition: color 0.3s ease;
}

.brand-name:hover {
  color: var(--color-primary-dark);
  text-decoration: underline;
  cursor: pointer;
}

.product-description {
    font-size: 0.9rem;
    color: var(--color-text-secondary);
    margin-bottom: 15px;
    flex-grow: 1;
    overflow: hidden;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    line-clamp: 2;
    -webkit-box-orient: vertical;
}

.product-price-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.product-price {
  display: flex;
  flex-direction: column;
}

.current-price {
    font-size: 1.3rem;
    font-weight: 700;
    color: var(--color-primary);
}

.original-price {
    font-size: 0.9rem;
    color: var(--color-text-disabled);
    text-decoration: line-through;
}

.product-actions {
  display: flex;
}

.add-to-cart-btn {
    white-space: nowrap;
    background-color: var(--color-primary) !important;
    border-color: var(--color-primary) !important;
    color: var(--color-white) !important;
}

.add-to-cart-btn:hover {
    background-color: var(--color-primary-dark) !important;
    border-color: var(--color-primary-dark) !important;
    color: var(--color-white) !important;
}

.buy-ticket-btn {
    background: var(--color-primary) !important;
    border: none !important;
    color: var(--color-white) !important;
}

.buy-ticket-btn:hover {
    background: var(--color-primary-dark) !important;
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(0, 255, 0, 0.3);
}

/* 商品变体信息 */
.product-variants {
  margin-top: 10px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 5px;
}

.variant-tag {
  background: var(--color-primary-light) !important;
  border-color: var(--color-primary-light) !important;
  color: var(--color-white) !important;
}

.more-variants {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-left: 5px;
}

/* 没有数据时的提示 */
.no-data {
  text-align: center;
  padding: 60px 0;
  color: var(--color-text-secondary);
}

.no-data-icon {
  font-size: 64px;
  margin-bottom: 20px;
  color: var(--color-primary-light);
}

.no-data-text {
  font-size: 18px;
  margin-bottom: 20px;
}

/* 分页 */
.pagination-container {
  display: flex;
  justify-content: center;
  margin-top: 30px;
  margin-bottom: 50px;
}

/* 合作平台区域 */
.partnership-section {
  margin: 80px 0;
  padding: 60px 0;
  background: var(--gradient-secondary);
  backdrop-filter: blur(var(--glass-blur));
  border-radius: 20px;
  position: relative;
  overflow: hidden;
}

.partnership-section::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: var(--glass-bg-white-light);
  z-index: -1;
}

.partnership-header {
  text-align: center;
  margin-bottom: 50px;
  padding: 0 20px;
}

.partnership-header .section-title {
  font-size: 2.5rem;
  font-weight: 700;
  margin-bottom: 15px;
  color: var(--color-text-primary);
  background: var(--gradient-primary);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.section-subtitle {
  font-size: 1.1rem;
  color: var(--color-text-secondary);
  max-width: 600px;
  margin: 0 auto;
  line-height: 1.6;
}

/* 水平滚动容器 */
.partnership-scroll-container {
  position: relative;
  margin-bottom: 60px;
  padding: 0 20px;
}

.partnership-scroll-wrapper {
  display: flex;
  gap: 25px;
  overflow-x: auto;
  overflow-y: hidden;
  padding: 20px 0;
  scroll-behavior: smooth;
  -webkit-overflow-scrolling: touch;
  scrollbar-width: thin;
  scrollbar-color: var(--color-primary) var(--color-border);
}

/* 自定义滚动条样式 */
.partnership-scroll-wrapper::-webkit-scrollbar {
  height: 6px;
}

.partnership-scroll-wrapper::-webkit-scrollbar-track {
  background: var(--color-border);
  border-radius: 3px;
}

.partnership-scroll-wrapper::-webkit-scrollbar-thumb {
  background: var(--color-primary);
  border-radius: 3px;
}

.partnership-scroll-wrapper::-webkit-scrollbar-thumb:hover {
  background: var(--color-primary-dark);
}

.partnership-card {
  background: var(--glass-bg-white);
  backdrop-filter: blur(var(--glass-blur));
  border-radius: 16px;
  padding: 25px;
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow);
  transition: all 0.3s ease;
  display: flex;
  flex-direction: column;
  min-width: 320px;
  max-width: 320px;
  flex-shrink: 0;
  height: auto;
}

.partnership-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 15px 40px rgba(108, 92, 231, 0.2);
  border-color: var(--color-primary);
}

/* 滚动提示 */
.scroll-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 15px;
  color: var(--color-text-disabled);
  font-size: 0.9rem;
  animation: bounceHint 2s infinite;
}

.scroll-hint i {
  font-size: 1rem;
}

@keyframes bounceHint {
  0%, 20%, 50%, 80%, 100% {
    transform: translateX(0);
  }
  40% {
    transform: translateX(5px);
  }
  60% {
    transform: translateX(3px);
  }
}

.partnership-logo {
  width: 80px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-white);
  border-radius: 12px;
  margin-bottom: 20px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  padding: 10px;
}

.partnership-logo img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.partnership-info {
  flex: 1;
  margin-bottom: 20px;
}

.partnership-info .brand-name {
  font-size: 1.3rem;
  font-weight: 600;
  margin-bottom: 10px;
  color: var(--color-text-primary);
}

.brand-description {
  font-size: 0.9rem;
  color: var(--color-text-secondary);
  line-height: 1.5;
  margin-bottom: 15px;
}

.partnership-stats {
  display: flex;
  gap: 15px;
  flex-wrap: wrap;
}

.partnership-stats .stat {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 0.8rem;
  color: var(--color-success);
  background: rgba(0, 184, 148, 0.1);
  padding: 4px 8px;
  border-radius: 12px;
}

.partnership-stats .stat i {
  font-size: 0.7rem;
}

.partnership-actions {
  margin-top: auto;
}

.explore-btn {
  width: 100%;
  background: var(--gradient-primary) !important;
  border: none !important;
  color: var(--color-white) !important;
  border-radius: 8px !important;
  padding: 10px !important;
  font-weight: 500 !important;
}

.explore-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(108, 92, 231, 0.3) !important;
}

.partnership-features {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 30px;
  padding: 0 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.feature-item {
  text-align: center;
  padding: 25px;
  background: var(--glass-bg-white);
  backdrop-filter: blur(var(--glass-blur));
  border-radius: 12px;
  border: 1px solid var(--glass-border);
  transition: all 0.3s ease;
}

.feature-item:hover {
  transform: translateY(-5px);
  box-shadow: var(--glass-shadow);
}

.feature-item i {
  font-size: 2.5rem;
  color: var(--color-primary);
  margin-bottom: 15px;
}

.feature-item h4 {
  font-size: 1.1rem;
  font-weight: 600;
  margin-bottom: 10px;
  color: var(--color-text-primary);
}

.feature-item p {
  font-size: 0.9rem;
  color: var(--color-text-secondary);
  line-height: 1.5;
}

/* 购物车侧边栏 */
.cart-sidebar {
  position: fixed;
  top: 0;
  right: -400px;
  width: 380px;
  height: 100vh;
  background: var(--glass-bg-white);
  backdrop-filter: blur(var(--glass-blur));
  box-shadow: -5px 0 15px rgba(0, 0, 0, 0.1);
  z-index: 1001;
  transition: right 0.3s ease;
  display: flex;
  flex-direction: column;
  color: var(--color-text-primary);
}

.cart-sidebar.active {
  right: 0;
}

.cart-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  border-bottom: 1px solid var(--color-border);
}

.cart-header h3 {
  margin: 0;
  font-size: 1.2rem;
  color: var(--color-text-primary);
}

.cart-header i {
  font-size: 1.2rem;
  cursor: pointer;
  color: var(--color-text-disabled);
  transition: color 0.3s;
}

.cart-header i:hover {
  color: var(--color-primary);
}

.cart-content {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}

.empty-cart {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: var(--color-text-disabled);
}

.empty-cart i {
  font-size: 4rem;
  margin-bottom: 20px;
  color: var(--color-primary);
}

.empty-cart p {
  margin-bottom: 20px;
  color: var(--color-text-secondary);
}

.cart-items {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.cart-item {
  display: flex;
  padding: 15px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--glass-bg-white-light);
}

.item-image {
  width: 80px;
  height: 80px;
  border-radius: 6px;
  overflow: hidden;
  margin-right: 15px;
  flex-shrink: 0;
}

.item-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.item-details {
  flex: 1;
}

.item-name {
  font-size: 0.95rem;
  font-weight: 600;
  margin-bottom: 5px;
  color: var(--color-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-price {
  font-size: 1rem;
  font-weight: 700;
  color: var(--color-error);
  margin-bottom: 10px;
}

.quantity-control {
  display: flex;
  align-items: center;
  gap: 10px;
}

.quantity-control button {
    width: 28px;
    height: 28px;
    display: flex;
    align-items: center;
    justify-content: center;
    background-color: var(--color-primary) !important;
    border-color: var(--color-primary) !important;
    color: var(--color-white) !important;
}

.quantity-control button:hover:not(:disabled) {
    background-color: var(--color-primary-dark) !important;
    border-color: var(--color-primary-dark) !important;
    color: var(--color-white) !important;
}

.quantity-control button:disabled {
  background-color: var(--color-bg-secondary) !important;
  border-color: var(--color-bg-secondary) !important;
  color: var(--color-text-disabled) !important;
}

.quantity {
  font-weight: 600;
  min-width: 30px;
  text-align: center;
}

.item-actions {
  display: flex;
  align-items: flex-start;
}

.cart-footer {
  padding: 20px;
  border-top: 1px solid var(--color-border);
  background: var(--glass-bg-white);
}

.cart-total {
    font-size: 1.2rem;
    font-weight: 700;
    color: var(--color-primary) !important;
    margin-bottom: 15px;
    text-align: center;
    background: var(--gradient-primary);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
    background-clip: text;
}

.cart-actions {
  display: flex;
  gap: 10px;
}

.cart-actions .el-button {
  flex: 1;
}

/* 购物车遮罩层 */
.cart-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.5);
  z-index: 1000;
}

/* 悬浮购物车 */
.floating-cart {
    position: fixed;
    bottom: 80px;
    right: 30px;
    width: 60px;
    height: 60px;
    background: var(--color-primary) !important;
    border-radius: 50%;
    display: flex;
    justify-content: center;
    align-items: center;
    color: var(--color-white) !important;
    font-size: 1.5rem;
    cursor: pointer;
    box-shadow: 0 4px 15px rgba(108, 92, 231, 0.3);
    transition: all 0.3s ease;
    z-index: 999;
}

.floating-cart:hover {
  transform: scale(1.1);
  background: var(--color-primary-dark) !important;
}

.cart-badge {
  position: absolute;
  top: -5px;
  right: -5px;
  min-width: 24px;
  height: 24px;
  background: var(--color-error);
  color: var(--color-white);
  border-radius: 50%;
  font-size: 0.75rem;
  display: flex;
  justify-content: center;
  align-items: center;
  font-weight: 600;
  padding: 0 8px;
  box-shadow: 0 2px 5px rgba(0, 0, 0, 0.2);
  transition: all 0.2s ease;
  z-index: 1000;
}

.cart-badge:hover {
  transform: scale(1.1);
}

/* 响应式设计 */
@media (max-width: 992px) {
  .product-list {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .slide-content {
    max-width: 70%;
  }
  
  .slide-content h2 {
    font-size: 2rem;
  }
  
  .filter-options {
    gap: 15px;
  }
  
  .cart-sidebar {
    width: 320px;
  }
  
  .sort-section {
    flex-direction: column;
    align-items: flex-start;
    gap: 15px;
  }
  
  .no-data-icon {
    font-size: 48px;
  }
  
  .no-data-text {
    font-size: 16px;
  }
}

@media (max-width: 768px) {
  .music-shop {
    padding: 15px;
  }
  
  .carousel-section {
    margin-bottom: 30px;
  }
  
  .slide-content {
    max-width: 80%;
    padding: 0 30px;
  }
  
  .slide-content h2 {
    font-size: 1.8rem;
  }
  
  .filter-options {
    gap: 10px;
  }
  
  .product-list {
    grid-template-columns: 1fr;
    gap: 20px;
  }
  
  .floating-cart {
    bottom: 20px;
    right: 20px;
    width: 50px;
    height: 50px;
    font-size: 1.3rem;
  }
  
  .cart-sidebar {
    width: 300px;
  }
  
  .brand-list {
    gap: 20px;
  }
  
  .brand-logo {
    width: 100px;
    height: 50px;
  }
}

@media (max-width: 576px) {
  .slide-content {
    max-width: 90%;
    padding: 0 20px;
  }
  
  .slide-content h2 {
    font-size: 1.5rem;
  }
  
  .slide-content p {
    font-size: 1rem;
  }
  
  .filter-options {
    justify-content: space-between;
  }
  
  .filter-option {
    flex: 1;
    min-width: auto;
    padding: 10px;
  }
  
  .filter-option i {
    font-size: 1.5rem;
  }
  
  .cart-sidebar {
    width: 100%;
    right: -100%;
  }
  
  .product-price-section {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }
  
  .brand-list {
    gap: 15px;
  }
  
  .brand-logo {
    width: 80px;
    height: 40px;
  }
  
  /* 快速访问区域响应式 */
  .quick-access-content h3 {
    font-size: 1.3rem;
  }
  
  .quick-access-content p {
    font-size: 0.9rem;
  }
  
  .quick-access-btn {
    padding: 8px 16px !important;
    font-size: 0.9rem !important;
  }
  
  /* 店铺商品弹窗样式 */
  .shop-products-dialog {
    max-height: 60vh;
    overflow-y: auto;
  }
  
  .shop-products-list {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
    gap: 20px;
  }
  
  .shop-product-item {
    background: var(--glass-bg-white);
    border-radius: 12px;
    overflow: hidden;
    box-shadow: var(--glass-shadow);
    transition: all 0.3s ease;
    cursor: pointer;
    display: flex;
    flex-direction: column;
    height: 100%;
  }
  
  .shop-product-item:hover {
    transform: translateY(-5px);
    box-shadow: 0 12px 40px rgba(108, 92, 231, 0.2);
  }
  
  .shop-product-item .product-image {
    position: relative;
    width: 100%;
    height: 150px;
    overflow: hidden;
  }
  
  .shop-product-item .product-image img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    transition: transform 0.5s ease;
  }
  
  .shop-product-item:hover .product-image img {
    transform: scale(1.05);
  }
  
  .shop-product-item .product-info {
    padding: 15px;
    display: flex;
    flex-direction: column;
    flex-grow: 1;
  }
  
  .shop-product-item .product-name {
    font-size: 1rem;
    font-weight: 600;
    margin-bottom: 8px;
    color: var(--color-text-primary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  
  .shop-product-item .product-description {
    font-size: 0.85rem;
    color: var(--color-text-secondary);
    margin-bottom: 10px;
    flex-grow: 1;
    overflow: hidden;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    line-clamp: 2;
    -webkit-box-orient: vertical;
  }
  
  .shop-product-item .product-price {
    display: flex;
    align-items: center;
    gap: 10px;
  }
  
  .shop-product-item .current-price {
    font-size: 1.1rem;
    font-weight: 700;
    color: var(--color-primary);
  }
  
  .shop-product-item .original-price {
    font-size: 0.85rem;
    color: var(--color-text-disabled);
    text-decoration: line-through;
  }
  
  .no-products {
    text-align: center;
    padding: 60px 0;
    color: var(--color-text-secondary);
  }
  
  .no-products i {
    font-size: 48px;
    margin-bottom: 20px;
    color: var(--color-primary);
  }
  
  .no-products p {
    font-size: 16px;
    margin: 0;
  }
}
</style>