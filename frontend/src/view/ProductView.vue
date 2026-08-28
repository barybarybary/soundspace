<template>
  <div class="product-detail-page">
    <!-- 返回按钮 -->
    <div class="back-nav">
      <el-button 
        type="text" 
        icon="el-icon-arrow-left" 
        class="back-btn"
        @click="goBackToShop"
      >
        返回商品列表
      </el-button>
    </div>

    <div class="product-container">
      <!-- 商品图片区域 -->
      <div class="product-gallery">
        <el-carousel 
          :interval="4000" 
          height="500px" 
          arrow="always"
          indicator-position="outside"
          :autoplay="true"
          :loop="true"
          :pause-on-hover="true"
          class="product-carousel"
          ref="productCarousel"
          @change="handleCarouselChange"
        >
          <el-carousel-item>
            <div class="carousel-item-content">
              <img 
                :src="product.cover || 'https://picsum.photos/500/500?random=product'" 
                :alt="product.name" 
                class="carousel-img"
                @error="handleImageError"
                @mousemove="zoomImage"
                @mouseenter="startZoom"
                @mouseleave="endZoom"
              >
              <div class="zoom-lens" v-if="isZooming" :style="zoomLensStyle"></div>
            </div>
          </el-carousel-item>
          <el-carousel-item v-for="(img, index) in (product.images || [])" :key="index">
            <div class="carousel-item-content">
              <img 
                :src="img.url || 'https://picsum.photos/500/500?random=product'" 
                :alt="product.name" 
                class="carousel-img"
                @error="handleImageError"
                @mousemove="zoomImage"
                @mouseenter="startZoom"
                @mouseleave="endZoom"
              >
              <div class="zoom-lens" v-if="isZooming" :style="zoomLensStyle"></div>
            </div>
          </el-carousel-item>
        </el-carousel>
      </div>

      <!-- 商品信息区域 -->
      <div class="product-info">
        <div class="product-header">
          <h1 class="product-title">{{ product.name }}</h1>
          
          <div class="product-price-section">
            <div class="current-price">¥{{ currentVariant ? currentVariant.price : product.price }}</div>
            <div class="price-meta">
              <div class="original-price" v-if="product.originalPrice && !currentVariant">
                ¥{{ product.originalPrice }}
              </div>
              <div class="discount" v-if="product.discount && product.discount !== 100 && !currentVariant">{{ product.discount }}折</div>
            </div>
          </div>

          <!-- 店铺名称显示 -->
          <div class="shop-info" v-if="product.shopName">
            <i class="el-icon-s-shop"></i>
            <span class="shop-name" @click="goToShopPage(product.shopName)">{{ product.shopName }}</span>
          </div>

          <!-- 发货方式显示 - 直接从商品数据中获取 -->
          <div class="delivery-info" v-if="deliveryMethods.length > 0">
            <i class="el-icon-truck"></i>
            <span class="delivery-label">发货方式：</span>
            <span class="delivery-methods">
              <span class="delivery-tag" v-for="method in deliveryMethods" :key="method">
                {{ method }}
              </span>
            </span>
          </div>

          <div class="product-meta">
            <div class="sales">已售 {{ product.sales }}件</div>
            <div class="stock" :class="{ 'low-stock': currentStock < 10 }">
              库存 {{ currentStock }}件
            </div>

          </div>
        </div>

        <div class="product-options">
          <!-- 商品简介 -->
          <div class="product-brief">
            <p>{{ product.description }}</p>
          </div>

          <!-- 选择区域 - 紧凑布局 -->
          <div class="selections-container">
            <!-- 款式选择 -->
            <div class="compact-selection" v-if="product.variants && product.variants.length > 0">
              <label>款式</label>
              <div class="compact-options">
                <div 
                  v-for="variant in product.variants" 
                  :key="variant.id"
                  :class="['compact-option', { active: selectedVariantId === variant.id }]"
                  @click="selectVariant(variant)"
                  :title="`${variant.name} - ¥${variant.price} - 库存${variant.stock}件`"
                >
                  <div class="variant-color" :style="{ backgroundColor: variant.color }"></div>
                  <span>{{ variant.name }}</span>
                </div>
              </div>
            </div>

            <!-- 颜色选择 -->
            <div class="compact-selection" v-if="product.colors && product.colors.length > 0">
              <label>颜色</label>
              <div class="compact-options">
                <div 
                  v-for="color in product.colors" 
                  :key="color.id"
                  :class="['color-swatch-compact', { active: selectedColorId === color.id }]"
                  @click="selectColor(color)"
                  :style="{ backgroundColor: color.value }"
                  :title="color.name"
                >
                  <span class="check-icon" v-if="selectedColorId === color.id">✓</span>
                </div>
              </div>
            </div>

            <!-- 尺码选择 -->
            <div class="compact-selection" v-if="product.sizes && product.sizes.length > 0">
              <label>尺码</label>
              <div class="compact-options">
                <div 
                  v-for="size in product.sizes" 
                  :key="size.id"
                  :class="['compact-option', { active: selectedSizeId === size.id }]"
                  @click="selectSize(size)"
                  :title="size.name"
                >
                  <span>{{ size.name }}</span>
                </div>
              </div>
            </div>

            <!-- 购买数量 -->
            <div class="compact-quantity">
              <label>数量</label>
              <div class="quantity-wrapper">
                <el-input-number 
                  v-model="quantity" 
                  :min="1" 
                  :max="currentStock" 
                  size="small"
                />
                <span class="stock-hint-mini" v-if="currentStock < 20">仅剩{{ currentStock }}件</span>
              </div>
            </div>
          </div>

          <!-- 操作按钮 -->
          <div class="action-buttons">
            <el-button 
              type="primary" 
              size="large" 
              @click="addToCart"
              :disabled="currentStock === 0"
              class="add-to-cart-btn"
            >
              <i class="el-icon-shopping-cart-1"></i>
              {{ currentStock === 0 ? '暂时缺货' : '加入购物车' }}
            </el-button>
            <el-button 
              type="danger" 
              size="large" 
              @click="buyNow"
              :disabled="currentStock === 0"
              class="buy-now-btn"
            >
              立即购买
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 猜你喜欢 -->
    <div class="recommend-section">
      <h3 class="section-title">猜你喜欢</h3>
      <div class="recommend-products">
        <div 
          class="recommend-product-card" 
          v-for="item in recommendedProducts" 
          :key="item.id"
          @click="goToProductDetail(item.id)"
        >
          <div class="recommend-product-image">
            <img :src="item.cover || 'https://picsum.photos/500/500?random=product'" :alt="item.name" @error="handleImageError" />

          </div>
          <div class="recommend-product-info">
            <h4 class="recommend-product-name">{{ item.name }}</h4>
            <!-- 品牌信息显示 -->
            <div v-if="item.brandName" class="recommend-product-brand">{{ item.brandName }}</div>
            <p class="recommend-product-desc">{{ item.description }}</p>
            <div class="recommend-product-price">
              <span class="current-price">¥{{ item.price }}</span>
              <span v-if="item.originalPrice" class="original-price">¥{{ item.originalPrice }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 合作品牌区域 -->
    <div class="partnership-section">
      <div class="partnership-header">
        <h2 class="section-title">合作品牌</h2>
        <p class="section-subtitle">与全球顶尖音乐品牌深度合作，为您提供最优质的音乐产品与服务</p>
      </div>
      
      <!-- 水平滚动容器 -->
      <div class="partnership-scroll-container">
        <div class="partnership-scroll-wrapper">
          <div class="partnership-card" v-for="brand in brands" :key="brand.id" @click="goToBrandDetail(brand.id)">
            <div class="partnership-logo">
              <img :src="brand.logo || 'https://picsum.photos/120/60?random=brand'" :alt="brand.name" @error="handleImageError" />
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
              <el-button type="primary" size="small" class="explore-btn" @click.stop="exploreBrandProducts(brand.name)">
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

    <!-- 放大镜效果 -->
    <div class="zoom-window" v-if="isZooming" :style="zoomWindowStyle"></div>

    <!-- 店铺商品弹窗 -->
    <el-dialog
      v-model="shopDialogVisible"
      :title="currentShopName"
      width="800px"
      top="10vh"
      :close-on-click-modal="false"
    >
      <div class="shop-products-dialog">
        <div v-if="loadingShopProducts" class="loading-container">
          <el-skeleton :rows="4" animated />
        </div>
        <div v-else-if="shopProducts.length === 0" class="no-products">
          <i class="el-icon-s-goods"></i>
          <p>该店铺暂无商品</p>
        </div>
        <div v-else class="shop-products-list">
          <div 
            v-for="product in shopProducts" 
            :key="product.id"
            class="shop-product-item"
            @click="goToProductView(product)"
          >
            <div class="product-image">
              <img :src="product.cover || 'https://picsum.photos/500/500?random=product'" :alt="product.name" @error="handleImageError" />
              <div class="product-tags">
              <span v-if="product.stock < 10" class="tag low-stock">仅剩{{ product.stock }}件</span>
            </div>
            </div>
            <div class="product-info">
              <h4 class="product-name">{{ product.name }}</h4>
              <p class="product-description">{{ product.description }}</p>
              <div class="product-price">
                <span class="current-price">¥{{ product.price.toLocaleString() }}</span>
                <span v-if="product.originalPrice" class="original-price">¥{{ product.originalPrice.toLocaleString() }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 放大镜效果 -->
    <div class="zoom-window" v-if="isZooming" :style="zoomWindowStyle"></div>
  </div>
</template>

<script>
export default {
  name: 'ProductView',
  props: ['id'],
  data() {
    return {
      product: {},
      selectedImage: '',
      selectedVariantId: null,
      selectedColorId: null,
      selectedSizeId: null,
      quantity: 1,
      currentSlide: 0,
      isZooming: false,
      zoomLensStyle: {},
      zoomWindowStyle: {},
      recommendedProducts: [],
      loading: false,
      // 店铺弹窗相关
      shopDialogVisible: false,
      currentShopName: '',
      shopProducts: [],
      loadingShopProducts: false,
      // 发货方式列表（从商品详情接口获取）
      deliveryMethods: [],
      // 品牌数据
      brands: [
        { id: 1, name: 'GRADO', logo: 'https://picsum.photos/120/60?random=grado' },
        { id: 2, name: 'HIFIMAN', logo: 'https://picsum.photos/120/60?random=hifiman' },
        { id: 3, name: 'XIARRY GUITAR', logo: 'https://picsum.photos/120/60?random=xiarry' },
        { id: 4, name: 'SENNHEISER', logo: 'https://picsum.photos/120/60?random=sennheiser' },
        { id: 5, name: 'YAMAHA', logo: 'https://picsum.photos/120/60?random=yamaha' },
        { id: 6, name: 'ROLAND', logo: 'https://picsum.photos/120/60?random=roland' },
        { id: 7, name: 'SHURE', logo: 'https://picsum.photos/120/60?random=shure' },
        { id: 8, name: 'FOCUSRITE', logo: 'https://picsum.photos/120/60?random=focusrite' }
      ],
      // 本地商品模拟数据（API不可用时的fallback）
      products: [
        // 票务商品
        { 
          id: 101, 
          name: '周杰伦2024巡回演唱会-上海站', 
          price: 580, 
          cover: 'https://picsum.photos/500/500?random=ticket1', 
          type: 'ticket', 
          sales: 1245, 
          stock: 50,
          hot: true,
          description: '2024年8月15日 上海体育场',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=ticket1' }
          ]
        },
        { 
          id: 102, 
          name: '五月天「好好好想见到你」演唱会', 
          price: 380, 
          cover: 'https://picsum.photos/500/500?random=ticket2', 
          type: 'ticket', 
          sales: 892, 
          stock: 30,
          hot: true,
          description: '2024年7月20日 北京鸟巢',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=ticket2' }
          ]
        },
        { 
          id: 103, 
          name: 'Taylor Swift The Eras Tour', 
          price: 880, 
          cover: 'https://picsum.photos/500/500?random=ticket3', 
          type: 'ticket', 
          sales: 567, 
          stock: 20,
          description: '2024年9月10日 东京巨蛋',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=ticket3' }
          ]
        },
        
        // 乐器商品
        { 
          id: 1, 
          name: '电吉他套装', 
          price: 5299, 
          originalPrice: 5999, 
          cover: 'https://picsum.photos/500/500?random=guitar1', 
          type: 'instrument', 
          sales: 245, 
          stock: 15,
          hot: true,
          discount: 8.8,
          description: '含音箱、效果器、配件全套',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=guitar1' }
          ]
        },
        { 
          id: 2, 
          name: '吉他配件套装', 
          price: 399, 
          cover: 'https://picsum.photos/500/500?random=guitar2', 
          type: 'accessory', 
          sales: 189, 
          stock: 8,
          description: '含琴弦、拨片、调音器、清洁套装',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=guitar2' }
          ]
        },
        { 
          id: 3, 
          name: '无线蓝牙耳机', 
          price: 899, 
          originalPrice: 1099, 
          cover: 'https://picsum.photos/500/500?random=headphone1', 
          type: 'audio', 
          sales: 356, 
          stock: 23,
          hot: true,
          discount: 8.2,
          description: '主动降噪，30小时续航',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=headphone1' }
          ]
        },
        { 
          id: 4, 
          name: '录音室监听音箱', 
          price: 7699, 
          cover: 'https://picsum.photos/500/500?random=speaker1', 
          type: 'audio', 
          sales: 204, 
          stock: 12,
          description: '专业级音质，适合录音室和制作环境',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=speaker1' }
          ]
        },
        { 
          id: 5, 
          name: '雅马哈FG800民谣吉他', 
          price: 1899, 
          originalPrice: 2199, 
          cover: 'https://picsum.photos/500/500?random=guitar3', 
          type: 'instrument', 
          sales: 245, 
          stock: 15,
          hot: true,
          discount: 8.6,
          description: '经典入门级民谣吉他，音色均衡',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=guitar3' }
          ]
        },
        { 
          id: 6, 
          name: 'Roland FP-30X数码钢琴', 
          price: 4299, 
          cover: 'https://picsum.photos/500/500?random=piano1', 
          type: 'instrument', 
          sales: 189, 
          stock: 8,
          description: '便携式数码钢琴，真实钢琴触感',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=piano1' }
          ]
        },
        { 
          id: 7, 
          name: 'Shure SM58动圈麦克风', 
          price: 899, 
          originalPrice: 1099, 
          cover: 'https://picsum.photos/500/500?random=mic1', 
          type: 'audio', 
          sales: 356, 
          stock: 23,
          hot: true,
          discount: 8.2,
          description: '经典人声麦克风，现场演出首选',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=mic1' }
          ]
        },
        { 
          id: 8, 
          name: 'Focusrite Scarlett 2i2声卡', 
          price: 1299, 
          cover: 'https://picsum.photos/500/500?random=audio1', 
          type: 'audio', 
          sales: 204, 
          stock: 12,
          description: '专业录音声卡，高品质音频接口',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=audio1' }
          ]
        },
        { 
          id: 9, 
          name: 'Audio-Technica ATH-M50x耳机', 
          price: 1199, 
          originalPrice: 1499, 
          cover: 'https://picsum.photos/500/500?random=headphone2', 
          type: 'audio', 
          sales: 421, 
          stock: 5,
          hot: true,
          discount: 8,
          description: '专业监听耳机，精准音频还原',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=headphone2' }
          ]
        },
        { 
          id: 10, 
          name: 'KORG minilogue合成器', 
          price: 3299, 
          cover: 'https://picsum.photos/500/500?random=synth1', 
          type: 'instrument', 
          sales: 87, 
          stock: 3,
          description: '模拟合成器，丰富音色创作',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=synth1' }
          ]
        },
        { 
          id: 11, 
          name: '吉他弦套装', 
          price: 89, 
          cover: 'https://picsum.photos/500/500?random=guitar3', 
          type: 'accessory', 
          sales: 512, 
          stock: 45,
          description: '优质吉他弦，音色明亮持久',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=guitar3' }
          ]
        },
        { 
          id: 12, 
          name: '专业乐谱架', 
          price: 159, 
          cover: 'https://picsum.photos/500/500?random=music1', 
          type: 'accessory', 
          sales: 178, 
          stock: 20,
          description: '稳固乐谱架，可调节高度',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=music1' }
          ]
        },
        { 
          id: 13, 
          name: '电子鼓套装', 
          price: 6899, 
          originalPrice: 7899, 
          cover: 'https://picsum.photos/500/500?random=drum1', 
          type: 'instrument', 
          sales: 134, 
          stock: 6,
          hot: true,
          discount: 8.7,
          description: '专业电子鼓套装，带力度感应',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=drum1' }
          ]
        },
        { 
          id: 14, 
          name: '便携音响系统', 
          price: 2499, 
          cover: 'https://picsum.photos/500/500?random=speaker2', 
          type: 'audio', 
          sales: 278, 
          stock: 18,
          description: '户外演出便携音响系统',
          images: [
            { id: 1, url: 'https://picsum.photos/500/500?random=speaker2' }
          ]
        }
      ]
    };
  },
  computed: {
    currentVariant() {
      if (!this.selectedVariantId) return null;
      return this.product.variants?.find(v => v.id === this.selectedVariantId);
    },
    currentStock() {
      if (this.currentVariant) {
        return this.currentVariant.stock;
      }
      return this.product.stock || 0;
    }
    // 已删除：deliveryMethods 计算属性（不再从 Vuex 获取）
  },
  methods: {
    // ----- 用户身份相关（与 CartView.vue 保持一致）-----
    getCurrentUserId() {
      // 方式1：从 Vuex store 获取
      if (this.$store && this.$store.state.currentUser) {
        return this.$store.state.currentUser.id || this.$store.state.currentUser.userId;
      }
      // 方式2：从 localStorage 解析
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          return user.id || user.userId || user.user_id;
        }
      } catch (e) {
        console.error('解析用户信息失败', e);
      }
      return null;
    },

    // ----- 商品详情加载 -----
    async fetchProductDetail() {
      this.loading = true;
      try {
        const response = await this.$axios.get(`/api/products/${this.id}`);
        if (response.data) {
          // 复制商品对象，避免修改原始数据
          this.product = JSON.parse(JSON.stringify(response.data));
          
          this.selectedImage = this.product.cover;
          // 从返回的数据中获取发货方式
          this.deliveryMethods = response.data.deliveryMethods || [];
          if (this.product.variants && this.product.variants.length > 0) {
            this.selectedVariantId = this.product.variants[0].id;
          }
          if (this.product.colors && this.product.colors.length > 0) {
            this.selectedColorId = this.product.colors[0].id;
          }
          if (this.product.sizes && this.product.sizes.length > 0) {
            this.selectedSizeId = this.product.sizes[0].id;
          }
          this.getRecommendedProducts();
        } else {
          this.handleLocalFallback();
        }
      } catch (error) {
        console.error('API获取商品详情失败，尝试本地回退', error);
        this.handleLocalFallback();
      } finally {
        this.loading = false;
      }
    },

    // 生成随机商品数据
    generateRandomProduct(productId) {
      // 商品名称列表
      const productNames = [
        '电吉他套装', '吉他配件套装', '无线蓝牙耳机', '录音室监听音箱',
        '雅马哈FG800民谣吉他', 'Roland FP-30X数码钢琴', 'Shure SM58动圈麦克风',
        'Focusrite Scarlett 2i2声卡', 'Audio-Technica ATH-M50x耳机', 'KORG minilogue合成器',
        '吉他弦套装', '专业乐谱架', '电子鼓套装', '便携音响系统',
        '周杰伦2024巡回演唱会-上海站', '五月天「好好好想见到你」演唱会', 'Taylor Swift The Eras Tour',
        '陈奕迅2024世界巡回演唱会', '林俊杰2024《JJ20》世界巡回演唱会', '张惠妹2024《ASMR》世界巡回演唱会'
      ];
      
      // 商品类型
      const productTypes = ['TICKET', 'INSTRUMENT', 'AUDIO', 'ACCESSORY'];
      
      // 店铺名称
      const shopNames = ['演唱会票务专卖', '乐器专家', '专业音频设备店', '音乐商品专卖', 'lbr的小店'];
      
      // 随机选择商品名称
      const productName = productNames[Math.floor(Math.random() * productNames.length)];
      
      // 随机选择商品类型
      const productType = productTypes[Math.floor(Math.random() * productTypes.length)];
      
      // 随机选择店铺名称
      const shopName = shopNames[Math.floor(Math.random() * shopNames.length)];
      
      // 随机生成价格
      let price;
      if (productType === 'TICKET') {
        price = Math.floor(Math.random() * 1000) + 200; // 票务价格 200-1200
      } else if (productType === 'INSTRUMENT') {
        price = Math.floor(Math.random() * 8000) + 1000; // 乐器价格 1000-9000
      } else if (productType === 'AUDIO') {
        price = Math.floor(Math.random() * 5000) + 500; // 音频设备价格 500-5500
      } else {
        price = Math.floor(Math.random() * 500) + 50; // 配件价格 50-550
      }
      
      // 随机生成原始价格（可能有折扣）
      const hasDiscount = Math.random() > 0.5;
      const originalPrice = hasDiscount ? Math.round(price * (1.1 + Math.random() * 0.3)) : null;
      const discount = hasDiscount ? Math.round((price / originalPrice) * 10 * 10) / 10 : null;
      
      // 随机生成库存和销量
      const stock = Math.floor(Math.random() * 50) + 1;
      const sales = Math.floor(Math.random() * 500) + 10;
      
      // 随机生成描述
      const descriptions = [
        '高品质产品，值得拥有',
        '专业级设备，性能卓越',
        '畅销商品，口碑良好',
        '性价比高，物超所值',
        '最新款式，时尚设计'
      ];
      const description = descriptions[Math.floor(Math.random() * descriptions.length)];
      
      // 随机生成是否热卖
      const isHot = Math.random() > 0.7;
      
      // 随机生成图片
      const cover = `https://picsum.photos/500/500?random=${Math.floor(Math.random() * 1000)}`;
      const images = [
        { id: 1, url: `https://picsum.photos/500/500?random=${Math.floor(Math.random() * 1000)}` },
        { id: 2, url: `https://picsum.photos/500/500?random=${Math.floor(Math.random() * 1000)}` },
        { id: 3, url: `https://picsum.photos/500/500?random=${Math.floor(Math.random() * 1000)}` }
      ];
      
      // 创建商品对象
      const product = {
        id: productId,
        name: productName,
        price: price,
        originalPrice: originalPrice,
        cover: cover,
        images: images,
        type: productType,
        sales: sales,
        stock: stock,
        isHot: isHot,
        discount: discount,
        description: description,
        shopName: shopName
      };
      
      return product;
    },
    
    // 本地回退方案
    handleLocalFallback() {
      const productId = parseInt(this.id);
      // 从本地模拟数据中找到对应商品
      let foundProduct = this.products.find(p => p.id === productId);
      
      if (foundProduct) {
        // 复制商品对象，避免修改原始数据
        this.product = JSON.parse(JSON.stringify(foundProduct));
      } else {
        // 如果找不到商品，使用本地模拟数据的第一个商品作为默认
        this.product = JSON.parse(JSON.stringify(this.products[0]));
        this.product.id = productId;
      }
      
      this.selectedImage = this.product.cover;
      // 本地回退设置默认发货方式
      this.deliveryMethods = ['快递'];
      if (this.product.variants?.length) {
        this.selectedVariantId = this.product.variants[0].id;
      }
      if (this.product.colors?.length) {
        this.selectedColorId = this.product.colors[0].id;
      }
      if (this.product.sizes?.length) {
        this.selectedSizeId = this.product.sizes[0].id;
      }
      this.getRecommendedProducts();
    },

    // ----- 推荐商品 -----
    async getRecommendedProducts() {
      try {
        const response = await this.$axios.get('/api/products/hot', { params: { limit: 4 } });
        let products = response.data || [];
        console.log('推荐商品过滤前:', products.map(p => ({ id: p.id, status: p.status })));
        products = products.filter(p => !this.isProductUnpublished(p));
        console.log('推荐商品过滤后:', products.map(p => p.id));
        this.recommendedProducts = products;
      } catch (error) {
        console.error('获取推荐商品失败，使用本地模拟', error);
        // 本地 fallback 数据也要过滤
        let fallback = [...this.products];
        fallback = fallback.filter(p => !this.isProductUnpublished(p));
        this.recommendedProducts = fallback
          .filter(item => item.id !== this.product.id)
          .sort(() => Math.random() - 0.5)
          .slice(0, 4);
      }
    },

    // ----- 加入购物车（对接后端接口）-----
    async addToCart() {
      if (this.currentStock === 0) {
        this.$message.warning('该商品暂时缺货');
        return;
      }

      const userId = this.getCurrentUserId();
      if (!userId) {
        this.$message.warning('请先登录');
        return;
      }

      if (this.product.sizes?.length && !this.selectedSizeId) {
        this.$message.warning('请选择尺码');
        return;
      }
      if (this.product.colors?.length && !this.selectedColorId) {
        this.$message.warning('请选择颜色');
        return;
      }

      const params = {
        userId,
        productId: this.product.id,
        quantity: this.quantity
      };

      if (this.selectedVariantId) {
        params.variantId = this.selectedVariantId;
      }

      if (this.selectedColorId) {
        const color = this.product.colors?.find(c => c.id === this.selectedColorId);
        params.color = color?.name || color?.value || '';
      }
      if (this.selectedSizeId) {
        const size = this.product.sizes?.find(s => s.id === this.selectedSizeId);
        params.size = size?.name || '';
      }

      try {
        await this.$axios.post('/api/cart/add', null, { params });
        this.$message.success('已添加到购物车');
      } catch (error) {
        console.error('添加购物车失败', error);
        const msg = error.response?.data?.message || '添加失败，请稍后重试';
        this.$message.error(msg);
      }
    },

    // ----- 立即购买（修改后的关键方法）-----
    buyNow() {
      if (this.currentStock === 0) {
        this.$message.warning('该商品暂时缺货');
        return;
      }
      // 如果商品有尺码且未选择，提示
      if (this.product.sizes && this.product.sizes.length > 0 && !this.selectedSizeId) {
        this.$message.warning('请选择尺码');
        return;
      }

      // 款式信息：优先从变体获取，否则从颜色/尺寸数组获取
      let selectedColorName = null;
      let selectedSizeName = null;
      let selectedStyleName = null; // 新增：款式名称

      if (this.selectedVariantId) {
        // 用户选择了变体
        const variant = this.currentVariant;
        selectedColorName = variant?.color || null;
        selectedSizeName = variant?.size || null;
        selectedStyleName = variant?.name || null; // 获取变体名称
      } else {
        // 无变体时，从独立的颜色/尺寸数组中获取
        selectedColorName = this.product.colors?.find(c => c.id === this.selectedColorId)?.name;
        selectedSizeName = this.product.sizes?.find(s => s.id === this.selectedSizeId)?.name;
      }

      // 颜色代码转名称映射表（可根据数据库实际颜色补充）
      const colorCodeToName = {
        '#556B2F': '暗橄榄绿',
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
        '#3CB371': '中等海绿色',
        '#8B4513': '棕色',
        '#4169E1': '皇家蓝',
        '#228B22': '森林绿',
        '#D2B48C': '原木色',
        '#FF4500': '橙红色',
        '#8A2BE2': '极光紫',
        '#B76E79': '玫瑰金',
        '#808080': '灰色',
        // 可继续添加
      };
      // 如果颜色值是代码（以#开头），则转换为名称
      if (selectedColorName && selectedColorName.startsWith('#')) {
        selectedColorName = colorCodeToName[selectedColorName] || selectedColorName;
      }

      const checkoutData = {
        type: 'direct',
        items: [{
          id: this.product.id,
          productId: this.product.id,
          name: this.product.name,
          cover: this.product.cover,
          price: this.currentVariant ? this.currentVariant.price : this.product.price,
          quantity: this.quantity,
          selectedVariantId: this.selectedVariantId,
          selectedColor: selectedColorName,
          selectedSize: selectedSizeName,
          selectedStyle: selectedStyleName, // 新增款式名称
          variantId: this.selectedVariantId,
          shopName: this.product.shopName,  // 关键：添加店铺名称
          // 新增品牌信息
          brandId: this.product.brandId,
          brandName: this.product.brandName
        }],
        totalPrice: (this.currentVariant ? this.currentVariant.price : this.product.price) * this.quantity,
        source: 'buyNow'
      };

      sessionStorage.setItem('checkoutData', JSON.stringify(checkoutData));
      this.$router.push({ name: 'Payment' });
    },

    // ----- 路由跳转 -----
    goBackToShop() {
      this.$router.push({ name: 'Shop' });
    },
    goToProductDetail(productId) {
      if (this.$route.name === 'Product' && this.$route.params.id === String(productId)) {
        return;
      }
      this.$router.push({ name: 'Product', params: { id: productId } });
    },
    goToShopPage(shopName) {
      this.$router.push({ name: 'ShopDetail', params: { shopName: encodeURIComponent(shopName) } });
    },
    goToBrandDetail(brandId) {
      this.$router.push({ name: 'BrandDetail', params: { id: brandId } });
    },
    exploreBrandProducts(brandName) {
      this.$router.push({ name: 'Shop', query: { search: brandName } });
    },

    // ----- 规格选择 -----
    selectVariant(variant) {
      this.selectedVariantId = variant.id;
      this.quantity = 1;
    },
    selectColor(color) {
      this.selectedColorId = color.id;
      this.quantity = 1;
    },
    selectSize(size) {
      this.selectedSizeId = size.id;
      this.quantity = 1;
    },

    // ----- 轮播图相关方法 -----
    handleCarouselChange(index) {
      this.currentSlide = index;
      // 可以在这里添加轮播图变化时的其他逻辑
    },
    prevSlide() {
      if (this.$refs.productCarousel) {
        this.$refs.productCarousel.prev();
      }
    },
    nextSlide() {
      if (this.$refs.productCarousel) {
        this.$refs.productCarousel.next();
      }
    },

    // ----- 图片放大镜 -----
    startZoom() {
      this.isZooming = true;
    },
    zoomImage(event) {
      if (!this.isZooming) return;
      const imageElement = event.target;
      const { left, top, width, height } = imageElement.getBoundingClientRect();
      const x = ((event.clientX - left) / width) * 100;
      const y = ((event.clientY - top) / height) * 100;
      this.zoomLensStyle = {
        left: `${x}%`,
        top: `${y}%`,
        transform: 'translate(-50%, -50%)'
      };
      this.zoomWindowStyle = {
        backgroundImage: `url(${event.target.src})`,
        backgroundPosition: `${x}% ${y}%`,
        backgroundSize: `${width * 2}px ${height * 2}px`
      };
    },
    endZoom() {
      this.isZooming = false;
    },

    // ----- 品牌描述 -----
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

    // ----- 店铺商品弹窗 -----
    openShopDialog(shopName) {
      this.currentShopName = shopName;
      this.shopDialogVisible = true;
      this.fetchShopProducts(shopName);
    },
    async fetchShopProducts(shopName) {
      this.loadingShopProducts = true;
      try {
        const response = await this.$axios.get('/api/products/shop', { params: { shopName } });
        this.shopProducts = response.data || [];
      } catch (error) {
        console.error('获取店铺商品失败，使用本地回退', error);
        // 过滤出该店铺的商品，并为每个商品添加随机图片
        this.shopProducts = this.products
          .filter(product => product.shopName === shopName)
          .sort(() => Math.random() - 0.5)
          .map(product => ({
            ...product,
            cover: `https://picsum.photos/500/500?random=${Math.floor(Math.random() * 1000)}`
          }));
      } finally {
        this.loadingShopProducts = false;
      }
    },
    goToProductView(product) {
      if (this.$route.name === 'Product' && this.$route.params.id === String(product.id)) {
        return;
      }
      this.$router.push({ name: 'Product', params: { id: product.id } });
    },
    // 已删除：loadDeliveryMethods 方法（不再需要）
    
    // 图片错误处理
    handleImageError(event) {
      event.target.src = 'https://picsum.photos/500/500?random=product';
    },
    
    // 缩略图错误处理
    handleThumbnailError(event, type) {
      event.target.src = `https://picsum.photos/100/100?random=${type}`;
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
    }
  },
  created() {
    if (!this.id) {
      this.$message.error('商品ID不存在');
      this.goBackToShop();
      return;
    }
    this.fetchProductDetail();
    // 已删除：loadDeliveryMethods 调用
  }
};
</script>

<style scoped>
/* 自定义样式补充 - 主要处理Tailwind无法覆盖的特殊情况 */
.product-detail-page {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
  min-height: 100vh;
  background-color: #fff;
  font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
  color: #333;
}

/* 深色模式样式 */
.dark-mode .product-detail-page {
  background-color: var(--color-bg-primary);
  color: var(--color-text-primary);
}

/* 返回按钮样式 */
.back-nav {
  margin-bottom: 30px;
}

.back-btn {
  background-color: transparent;
  border: 1px solid #e0e0e0;
  color: #666;
  transition: all 0.3s ease;
  border-radius: 6px;
  padding: 8px 16px;
}

.back-btn:hover {
  background-color: #f5f5f5;
  transform: translateX(-3px);
  box-shadow: 0 2px 5px rgba(0,0,0,0.1);
}

.product-container {
  display: flex;
  gap: 40px;
  margin-bottom: 40px;
}

/* 商品图片区域 */
.product-gallery {
  flex: 1;
  max-width: 500px;
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.product-carousel {
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.08);
  transition: box-shadow 0.3s ease;
  background: #f9f9f9;
}

.product-carousel:hover {
  box-shadow: 0 12px 35px rgba(0, 0, 0, 0.15);
}

.carousel-item-content {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f9f9f9;
}

/* 深色模式下的轮播图样式 */
.dark-mode .product-carousel {
  background: var(--glass-bg-white);
  box-shadow: var(--glass-shadow);
}

.dark-mode .product-carousel:hover {
  box-shadow: 0 12px 35px rgba(0, 0, 0, 0.3);
}

.dark-mode .carousel-item-content {
  background: var(--glass-bg-white);
}

.carousel-img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  transition: transform 0.3s ease;
}

.product-carousel:hover .carousel-img {
  transform: scale(1.02);
}

/* 轮播图指示器样式 */
.el-carousel__indicators {
  bottom: 15px;
}

.el-carousel__button {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background-color: rgba(255, 255, 255, 0.5);
  margin: 0 5px;
  transition: all 0.3s ease;
}

.el-carousel__button:hover {
  background-color: rgba(255, 255, 255, 0.8);
}

.el-carousel__button.is-active {
  background-color: #fff;
  width: 20px;
  border-radius: 5px;
}

/* 轮播图箭头样式 */
.el-carousel__arrow {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background-color: rgba(0, 0, 0, 0.3);
  transition: all 0.3s ease;
}

.el-carousel__arrow:hover {
  background-color: rgba(0, 0, 0, 0.5);
}

.el-carousel__arrow::before {
  font-size: 18px;
}

/* 放大镜样式 */
.zoom-lens {
  position: absolute;
  width: 150px;
  height: 150px;
  border: 2px solid #1E90FF;
  background-color: rgba(30, 144, 255, 0.2);
  pointer-events: none;
  z-index: 10;
  border-radius: 50%;
}



.zoom-window {
  position: fixed;
  top: 50%;
  right: 50px;
  transform: translateY(-50%);
  width: 400px;
  height: 400px;
  border: 1px solid #e0e0e0;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.2);
  z-index: 1000;
  background-color: white;
  background-repeat: no-repeat;
  transition: opacity 0.3s ease;
}

/* 深色模式下的放大镜样式 */
.dark-mode .zoom-window {
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow);
  background-color: var(--glass-bg-white);
}

/* 商品信息区域 */
.product-info {
  flex: 1;
  max-width: 600px;
  display: flex;
  flex-direction: column;
  gap: 25px;
}

.product-header {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding-bottom: 20px;
  border-bottom: 1px solid #f0f0f0;
}

.product-title {
  font-size: 1.8rem;
  font-weight: 700;
  color: #222;
  line-height: 1.3;
  margin: 0;
  letter-spacing: -0.5px;
}

.product-price-section {
  display: flex;
  align-items: center;
  gap: 15px;
  flex-wrap: wrap;
}

.current-price {
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-dark));
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  font-size: 2.2rem;
  font-weight: 700;
}

.price-meta {
  display: flex;
  align-items: center;
  gap: 10px;
}

.original-price {
  font-size: 1.2rem;
  color: var(--color-text-disabled);
  text-decoration: line-through;
}

.discount {
  background: var(--color-warning);
  color: var(--color-white);
  padding: 4px 10px;
  border-radius: 4px;
  font-size: 0.9rem;
  font-weight: 600;
}

.product-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  padding-top: 10px;
}

.product-meta > div {
  display: flex;
  align-items: center;
  font-size: 0.9rem;
  color: var(--color-text-secondary);
  padding: 5px 10px;
  background: var(--glass-bg-white);
  border-radius: 4px;
}

.stock.low-stock {
  color: #ff4757;
  font-weight: 600;
  background: rgba(255, 71, 87, 0.1);
}

/* 店铺信息样式 */
.shop-info {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 15px;
  color: var(--color-text-secondary);
  font-size: 0.95rem;
}

/* 发货方式样式 */
.delivery-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 15px;
  color: var(--color-text-secondary);
  font-size: 0.95rem;
  flex-wrap: wrap;
}

.delivery-icon {
  color: var(--color-primary);
}

.delivery-methods {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.delivery-tag {
  padding: 4px 12px;
  background: var(--glass-bg-white);
  border-radius: 12px;
  font-size: 0.85rem;
  color: var(--color-primary);
  border: 1px solid var(--color-primary-light);
}

.shop-info i {
  color: var(--color-primary);
  font-size: 1.1rem;
}

.shop-name {
  color: var(--color-primary);
  font-weight: 500;
  transition: color 0.3s ease;
}

/* 品牌信息样式 */
.brand-info {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 15px;
  color: var(--color-text-secondary);
  font-size: 0.95rem;
}

.brand-info i {
  color: var(--color-primary);
  font-size: 1.1rem;
}

.brand-name {
  color: var(--color-primary);
  font-weight: 500;
  transition: color 0.3s ease;
}

.shop-name:hover {
  color: var(--color-primary-dark);
  text-decoration: underline;
  cursor: pointer;
}

/* 商品选项区域 */
.product-options {
  display: flex;
  flex-direction: column;
  gap: 30px;
  padding: 20px;
  background: #f8f9fa;
  border-radius: 12px;
}

/* 商品简介 */
.product-brief {
  margin-bottom: 20px;
  padding: 15px;
  background-color: #f9f9f9;
  border-radius: 8px;
  border-left: 3px solid #1E90FF;
}

.product-brief p {
  color: #555;
  line-height: 1.6;
  margin: 0;
}

/* 深色模式下的选项区域和简介样式 */
.dark-mode .product-options {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
}

.dark-mode .product-brief {
  background-color: var(--glass-bg-white-light);
  border-left: 3px solid var(--color-primary);
}

.dark-mode .product-brief p {
  color: var(--color-text-secondary);
}

/* 选择区域容器 */
.selections-container {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
  border-radius: 8px;
  padding: 15px;
  margin-top: 15px;
  backdrop-filter: blur(var(--glass-blur));
}

/* 紧凑选择器样式 */
.compact-selection {
  margin-bottom: 15px;
}

.compact-selection:last-child {
  margin-bottom: 0;
}

.compact-selection label {
  display: block;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 8px;
  font-size: 14px;
}

.compact-options {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

/* 紧凑款式选项 */
.compact-option {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  border: 1px solid #d9d9d9;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s ease;
  font-size: 14px;
}

.compact-option:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.compact-option.active {
  border-color: var(--color-primary);
  background-color: var(--color-primary);
  color: var(--color-white);
}

.compact-option .variant-color {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  margin-right: 8px;
  border: 1px solid #e8e8e8;
}

/* 紧凑颜色选择器 */
.color-swatch-compact {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  cursor: pointer;
  position: relative;
  border: 2px solid #d9d9d9;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: center;
}

.color-swatch-compact:hover {
  transform: scale(1.1);
}

.color-swatch-compact.active {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 1px #fff, 0 0 0 3px var(--color-primary);
}

.color-swatch-compact .check-icon {
  color: white;
  font-weight: bold;
  font-size: 14px;
  text-shadow: 0 0 2px rgba(0,0,0,0.5);
}

/* 紧凑数量选择器 */
.compact-quantity {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
}

.compact-quantity label {
  margin-bottom: 0;
}

.quantity-wrapper {
  display: flex;
  align-items: center;
  gap: 10px;
}

.stock-hint-mini {
  font-size: 12px;
  color: var(--color-warning);
}

/* 操作按钮 */
.action-buttons {
  display: flex;
  gap: 15px;
  margin-bottom: 10px;
}

.add-to-cart-btn {
  flex: 1;
  height: 50px;
  font-size: 1.1rem;
  font-weight: 600;
  transition: all 0.3s ease;
  border-radius: 8px;
  box-shadow: 0 4px 10px rgba(108, 92, 231, 0.2);
  background-color: var(--color-primary);
  border-color: var(--color-primary);
  color: var(--color-white);
}

.buy-now-btn {
  flex: 1;
  height: 50px;
  font-size: 1.1rem;
  font-weight: 600;
  transition: all 0.3s ease;
  border-radius: 8px;
  box-shadow: 0 4px 10px rgba(253, 121, 168, 0.2);
  background-color: var(--color-warning);
  border-color: var(--color-warning);
  color: var(--color-white);
}

.add-to-cart-btn i {
  margin-right: 8px;
}

.add-to-cart-btn:hover, .buy-now-btn:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 15px rgba(0, 0, 0, 0.15);
}

.add-to-cart-btn:active, .buy-now-btn:active {
  transform: translateY(0);
  box-shadow: 0 2px 5px rgba(0,0,0,0.1);
}

/* 猜你喜欢 */
.recommend-section {
  margin-top: 50px;
  padding: 30px 0;
  border-top: 1px solid #f0f0f0;
}

/* 深色模式下的推荐区域样式 */
.dark-mode .recommend-section {
  border-top: 1px solid var(--color-border);
}

.section-title {
  font-size: 1.8rem;
  font-weight: 700;
  text-align: center;
  margin-bottom: 30px;
  color: var(--color-text-primary);
}

.recommend-products {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 25px;
  margin-top: 20px;
}

.recommend-product-card {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: var(--glass-shadow);
  transition: all 0.3s ease;
  cursor: pointer;
}

.recommend-product-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.15);
}

.recommend-product-image {
  position: relative;
  width: 100%;
  height: 180px;
  overflow: hidden;
}

.recommend-product-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.recommend-product-card:hover .recommend-product-image img {
  transform: scale(1.05);
}

.recommend-product-info {
  padding: 15px;
}

.recommend-product-name {
  font-size: 1rem;
  font-weight: 600;
  margin-bottom: 8px;
  color: var(--color-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.recommend-product-brand {
  font-size: 0.85rem;
  color: var(--color-primary);
  margin-bottom: 6px;
  font-weight: 500;
}

.recommend-product-desc {
  font-size: 0.9rem;
  color: var(--color-text-secondary);
  margin-bottom: 10px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
}

.recommend-product-price {
  display: flex;
  align-items: center;
  gap: 10px;
}

.recommend-product-price .current-price {
  font-size: 1.2rem;
  font-weight: 700;
  color: #ff4757;
}

.recommend-product-price .original-price {
  font-size: 0.9rem;
  color: #999;
  text-decoration: line-through;
}



/* 商品标签 */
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
  color: var(--color-white);
}

/* 合作品牌区域样式 */
.partnership-section {
  margin: 80px 0;
  padding: 60px 0;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  border-radius: 20px;
  position: relative;
  overflow: hidden;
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
  color: #333;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.section-subtitle {
  font-size: 1.1rem;
  color: #666;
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
  scrollbar-color: #667eea #e0e0e0;
}

/* 自定义滚动条样式 */
.partnership-scroll-wrapper::-webkit-scrollbar {
  height: 6px;
}

.partnership-scroll-wrapper::-webkit-scrollbar-track {
  background: #e0e0e0;
  border-radius: 3px;
}

.partnership-scroll-wrapper::-webkit-scrollbar-thumb {
  background: #667eea;
  border-radius: 3px;
}

.partnership-scroll-wrapper::-webkit-scrollbar-thumb:hover {
  background: #764ba2;
}

.partnership-card {
  background: white;
  border-radius: 16px;
  padding: 25px;
  border: 1px solid #e0e0e0;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.1);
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
  box-shadow: 0 15px 40px rgba(102, 126, 234, 0.2);
  border-color: #667eea;
}

/* 滚动提示 */
.scroll-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 15px;
  color: #999;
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
  background: white;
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
  color: #333;
}

.brand-description {
  font-size: 0.9rem;
  color: #666;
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
  color: #2ed573;
  background: rgba(46, 213, 115, 0.1);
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
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%) !important;
  border: none !important;
  color: white !important;
  border-radius: 8px !important;
  padding: 10px !important;
  font-weight: 500 !important;
}

.explore-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3) !important;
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
  background: white;
  border-radius: 12px;
  border: 1px solid #e0e0e0;
  transition: all 0.3s ease;
}

.feature-item:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.1);
}

.feature-item i {
  font-size: 2.5rem;
  color: #667eea;
  margin-bottom: 15px;
}

.feature-item h4 {
  font-size: 1.1rem;
  font-weight: 600;
  margin-bottom: 10px;
  color: #333;
}

.feature-item p {
  font-size: 0.9rem;
  color: #666;
  line-height: 1.5;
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

/* 响应式适配 */
@media (max-width: 992px) {
  .product-container {
    flex-direction: column;
    gap: 30px;
  }
  
  .product-gallery {
    max-width: 100%;
  }
  
  .product-info {
    max-width: 100%;
  }
  
  .zoom-window {
    display: none;
  }
  
  .shop-products-list {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .product-detail-page {
    padding: 15px;
  }
  
  .product-title {
    font-size: 1.5rem;
  }
  
  .current-price {
    font-size: 1.8rem;
  }
  
  .product-meta {
    gap: 10px;
  }
  
  .action-buttons {
    flex-direction: column;
  }
  
  .product-options {
    padding: 15px;
  }
  
  .selections-container {
    padding: 12px;
  }
  
  .compact-selection label {
    font-size: 13px;
  }
  
  .compact-option {
    font-size: 13px;
    padding: 6px 10px;
  }
  
  .color-swatch-compact {
    width: 32px;
    height: 32px;
  }
  
  .compact-quantity {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
  
  .recommend-products {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .shop-products-list {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 576px) {
  .product-price-section {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }
  
  .product-description {
    padding: 15px;
  }
  
  .recommend-products {
    grid-template-columns: 1fr;
  }
}

/* 确保图片加载失败时的备用样式 */
img {
  object-fit: cover;
}

/* 自定义滚动条样式（全局） */
.custom-scrollbar::-webkit-scrollbar {
  width: 6px;
}

.custom-scrollbar::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 3px;
}

.custom-scrollbar::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 3px;
}

.custom-scrollbar::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

/* 确保粘性定位在移动端正常工作 */
@media (max-width: 1023px) {
  .sticky {
    position: static;
  }
}

/* 移动端优化 */
@media (max-width: 640px) {
  .container {
    padding-left: 1rem;
    padding-right: 1rem;
  }
  
  .cart-item-mobile {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .cart-item-mobile .item-actions {
    width: 100%;
    justify-content: space-between;
    margin-top: 1rem;
  }
}

/* 确保Font Awesome图标正确显示 */
.fa {
  font-family: 'Font Awesome 5 Free', 'Font Awesome 5 Brands';
  font-weight: 900;
}

/* 加载动画 */
.loading-spinner {
  border: 2px solid #f3f3f3;
  border-top: 2px solid #3498db;
  border-radius: 50%;
  width: 20px;
  height: 20px;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}
</style>