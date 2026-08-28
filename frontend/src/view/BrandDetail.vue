<!-- BrandDetail.vue -->
<template>
  <div class="brand-detail-page">
    <!-- 返回按钮和面包屑导航 -->
    <div class="nav-section">
      <button 
        class="back-btn"
        @click="goBack"
      >
        <span class="back-icon">←</span>
        返回
      </button>
      <div class="breadcrumb">
        <a href="/" class="breadcrumb-item">首页</a>
        <span class="breadcrumb-separator">/</span>
        <a href="/shop" class="breadcrumb-item">商店</a>
        <span class="breadcrumb-separator">/</span>
        <span class="breadcrumb-item active">{{ brand.name }}</span>
      </div>
    </div>

    <!-- 品牌头部信息 -->
    <div class="brand-header">
      <div class="brand-info">
        <div class="brand-logo">
          <img 
            :src="brand.logo || 'https://picsum.photos/200/200?random=brand'" 
            :alt="brand.name" 
            @error="handleImageError"
          />
        </div>
        <div class="brand-meta">
          <h1 class="brand-name">{{ brand.name }}</h1>
          <p class="brand-description">{{ brand.description }}</p>
          <div class="brand-tags">
            <!-- 新增上架状态标签 -->
            <span v-if="brand.enabled" class="tag enabled">已上架</span>
            <span v-else class="tag disabled">已下架</span>
            
            <span v-if="brand.isOfficial" class="tag official">官方授权</span>
            <span v-if="brand.isRecommended" class="tag recommended">推荐品牌</span>
          </div>
          <div class="brand-links">
            <a :href="brand.website" target="_blank" rel="noopener noreferrer" class="website-link">
              <span class="link-icon">🔗</span>
              访问官网
            </a>
          </div>
        </div>
      </div>
    </div>



    <!-- 品牌产品 -->
    <div class="brand-products">
      <div class="section-header">
        <h2>品牌产品</h2>
        <div class="product-filter">
          <select v-model="productFilter" class="filter-select">
            <option value="all">全部产品</option>
            <option value="hot">热卖产品</option>
            <option value="new">新品上市</option>
          </select>
          <select v-model="productSort" class="filter-select">
            <option value="sales">销量优先</option>
            <option value="price_asc">价格从低到高</option>
            <option value="price_desc">价格从高到低</option>
          </select>
        </div>
      </div>
      
      <!-- 产品列表 -->
      <div v-if="loading" class="loading-container">
        <div class="loading-skeleton" v-for="i in 6" :key="i"></div>
      </div>
      <div v-else-if="products.length === 0" class="no-products">
        <div class="empty-state">
          <span class="empty-icon">📦</span>
          <p class="empty-text">暂无产品</p>
        </div>
      </div>
      <div v-else class="product-list">
        <div 
          class="product-card" 
          v-for="product in products" 
          :key="product.id"
          @click="goToProduct(product.id)"
        >
          <div class="product-image">
            <img 
              :src="product.cover || 'https://picsum.photos/500/500?random=product'" 
              :alt="product.name" 
              @error="handleImageError"
            />
            <div class="product-tags">
              <span v-if="product.stock < 10" class="tag low-stock">仅剩{{ product.stock }}件</span>
            </div>
          </div>
          <div class="product-info">
            <h3 class="product-name">{{ product.name }}</h3>
            <p class="product-desc">{{ product.description }}</p>
            <div class="product-price">
              <span class="current-price">¥{{ product.price }}</span>
              <span v-if="product.originalPrice" class="original-price">¥{{ product.originalPrice }}</span>
            </div>
            <div class="product-sales">已售 {{ product.sales }}件</div>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <div v-if="!loading && products.length > 0" class="pagination">
        <button 
          class="page-btn" 
          :disabled="currentPage === 1"
          @click="handlePageChange(currentPage - 1)"
        >
          上一页
        </button>
        <div class="page-info">
          第 {{ currentPage }} 页，共 {{ Math.ceil(total / pageSize) }} 页
        </div>
        <button 
          class="page-btn" 
          :disabled="currentPage >= Math.ceil(total / pageSize)"
          @click="handlePageChange(currentPage + 1)"
        >
          下一页
        </button>
      </div>
    </div>

    <!-- 品牌优势 -->
    <div class="brand-advantages">
      <div class="section-header">
        <h2>品牌优势</h2>
      </div>
      <div class="advantages-list">
        <div class="advantage-item">
          <div class="advantage-icon">
            <span class="icon">🏆</span>
          </div>
          <div class="advantage-content">
            <h4>品质保证</h4>
            <p>所有产品均经过严格质量检测，确保正品</p>
          </div>
        </div>
        <div class="advantage-item">
          <div class="advantage-icon">
            <span class="icon">🎧</span>
          </div>
          <div class="advantage-content">
            <h4>专业服务</h4>
            <p>专业团队提供一对一咨询和技术支持</p>
          </div>
        </div>
        <div class="advantage-item">
          <div class="advantage-icon">
            <span class="icon">🚚</span>
          </div>
          <div class="advantage-content">
            <h4>快速配送</h4>
            <p>全国大部分地区支持次日达服务</p>
          </div>
        </div>
        <div class="advantage-item">
          <div class="advantage-icon">
            <span class="icon">🔄</span>
          </div>
          <div class="advantage-content">
            <h4>无忧售后</h4>
            <p>7天无理由退换，1年质保服务</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'BrandDetail',
  props: {
    id: {
      type: [String, Number],
      required: true
    }
  },
  data() {
    return {
      brand: {
        id: '',
        name: '',
        logo: '',
        description: '',
        website: '',
        story: '',
        isOfficial: false,
        isRecommended: false
      },
      products: [],
      loading: false,
      currentPage: 1,
      pageSize: 12,
      total: 0,
      productFilter: 'all',
      productSort: 'sales'
    };
  },
  mounted() {
    this.fetchBrandDetail();
    this.fetchBrandProducts();
  },
  methods: {
    // 获取品牌详情
    async fetchBrandDetail() {
      try {
        console.log('获取品牌详情，ID:', this.id);
        const response = await this.$axios.get(`/api/brands/${this.id}`);
        console.log('品牌详情响应:', response.data);
        this.brand = response.data;
      } catch (error) {
        console.error('获取品牌详情失败:', error);
        // 模拟数据，当 API 失败时使用
        this.brand = {
          id: this.id,
          name: '默认品牌',
          logo: 'https://picsum.photos/200/200?random=brand',
          description: '品牌详情加载失败，显示默认数据',
          isOfficial: true,
          isRecommended: true
        };
        this.$message.error('获取品牌详情失败，显示默认数据');
      }
    },

    // 获取品牌产品
    async fetchBrandProducts() {
      this.loading = true;
      try {
        console.log('获取品牌产品，品牌ID:', this.id);
        const params = {
          page: this.currentPage - 1,
          size: this.pageSize,
          sort: this.productSort,
          filter: this.productFilter
        };
        const response = await this.$axios.get(`/api/brands/${this.id}/products`, { params });
        console.log('品牌产品响应:', response.data);
        // 获取原始商品数组
        let products = response.data.content || [];
        console.log('过滤前商品数量:', products.length);
        products.forEach(p => console.log(`商品${p.id} 状态字段:`, { status: p.status, enabled: p.enabled, productStatus: p.productStatus }));
        
        // 过滤下架商品
        products = products.filter(product => !this.isProductUnpublished(product));
        console.log('过滤后商品数量:', products.length);
        
        this.products = products;
        this.total = products.length;  // 注意：total 改为过滤后的长度，否则分页可能错位
      } catch (error) {
        console.error('获取品牌产品失败:', error);
        // 模拟数据，当 API 失败时使用
        this.products = [];
        this.total = 0;
        this.$message.error('获取品牌产品失败，显示默认数据');
      } finally {
        this.loading = false;
      }
    },

    // 分页处理
    handlePageChange(page) {
      this.currentPage = page;
      this.fetchBrandProducts();
    },

    // 返回上一页
    goBack() {
      this.$router.back();
    },

    // 跳转到产品详情
    goToProduct(productId) {
      this.$router.push({ 
        name: 'Product', 
        params: { id: productId }
      });
    },

    // 处理图片加载错误
    handleImageError(event) {
      event.target.src = 'https://picsum.photos/500/500?random=product';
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
  }
};
</script>

<style scoped>
/* 全局样式重置 */
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

.brand-detail-page {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
  min-height: 100vh;
  background-color: var(--color-bg-primary);
  font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
  color: var(--color-text-primary);
}

/* 导航部分 */
.nav-section {
  margin-bottom: 30px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 15px;
}

.back-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background-color: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  color: var(--color-text-primary);
  transition: all 0.3s ease;
}

.back-btn:hover {
  background-color: var(--color-bg-tertiary);
  border-color: var(--color-border);
}

.back-icon {
  font-size: 16px;
  font-weight: bold;
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: var(--color-text-secondary);
}

.breadcrumb-item {
  color: var(--color-text-secondary);
  text-decoration: none;
  transition: color 0.3s ease;
}

.breadcrumb-item:hover {
  color: var(--color-primary);
}

.breadcrumb-item.active {
  color: var(--color-text-primary);
  font-weight: 500;
}

.breadcrumb-separator {
  color: var(--color-text-tertiary);
}

/* 品牌头部 */
.brand-header {
  background: var(--color-bg-secondary);
  border-radius: 16px;
  padding: 40px;
  margin-bottom: 30px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  transition: box-shadow 0.3s ease;
}

.brand-header:hover {
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.12);
}

/* 品牌轮播图 */
.brand-carousel-section {
  margin-bottom: 40px;
}

.brand-carousel {
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  transition: box-shadow 0.3s ease;
}

.brand-carousel:hover {
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.12);
}

.carousel-item-content {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
}

.carousel-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.brand-carousel:hover .carousel-img {
  transform: scale(1.05);
}

.carousel-overlay {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 40px;
  background: linear-gradient(to top, rgba(0, 0, 0, 0.8), rgba(0, 0, 0, 0));
  color: white;
  transition: all 0.3s ease;
}

.carousel-title {
  font-size: 2rem;
  font-weight: 700;
  margin-bottom: 10px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.5);
}

.carousel-description {
  font-size: 1.1rem;
  max-width: 800px;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.5);
}

/* 轮播图指示器样式 */
.el-carousel__indicators {
  bottom: 20px;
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

.brand-info {
  display: flex;
  align-items: center;
  gap: 40px;
  flex-wrap: wrap;
}

.brand-logo {
  width: 160px;
  height: 160px;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.15);
  background-color: var(--color-bg-tertiary);
  flex-shrink: 0;
}

.brand-logo img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  transition: transform 0.5s ease;
}

.brand-logo:hover img {
  transform: scale(1.05);
}

.brand-meta {
  flex: 1;
  min-width: 300px;
}

.brand-name {
  font-size: 2.8rem;
  font-weight: 700;
  margin-bottom: 20px;
  color: var(--color-text-primary);
  line-height: 1.2;
}

.brand-description {
  font-size: 1.1rem;
  color: var(--color-text-secondary);
  margin-bottom: 24px;
  line-height: 1.6;
}

.brand-tags {
  margin-bottom: 24px;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.tag {
  padding: 6px 12px;
  border-radius: 20px;
  font-size: 0.85rem;
  font-weight: 600;
  color: white;
  transition: all 0.3s ease;
}

.tag.official {
  background: linear-gradient(135deg, var(--color-success), var(--color-success-dark));
}

.tag.recommended {
  background: linear-gradient(135deg, var(--color-warning), var(--color-warning-dark));
}

.tag.enabled {
  background: linear-gradient(135deg, var(--color-success), var(--color-success-dark));
}

.tag.disabled {
  background: linear-gradient(135deg, var(--color-text-tertiary), var(--color-text-disabled));
}

.brand-links {
  display: inline-block;
}

.website-link {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--color-primary);
  text-decoration: none;
  font-size: 15px;
  font-weight: 500;
  transition: all 0.3s ease;
  padding: 8px 16px;
  border: 1px solid var(--color-primary);
  border-radius: 8px;
}

.website-link:hover {
  background-color: var(--color-primary);
  color: var(--color-text-light);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.3);
}

.link-icon {
  font-size: 16px;
}

/* 通用章节样式 */
.brand-story,
.brand-products,
.brand-advantages {
  margin-bottom: 40px;
  background: var(--color-bg-secondary);
  border-radius: 16px;
  padding: 30px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  transition: box-shadow 0.3s ease;
}

.brand-story:hover,
.brand-products:hover,
.brand-advantages:hover {
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.12);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 2px solid var(--color-border);
}

.section-header h2 {
  font-size: 1.8rem;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0;
}



/* 产品筛选 */
.product-filter {
  display: flex;
  gap: 12px;
  align-items: center;
}

.filter-select {
  padding: 8px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  font-size: 14px;
  color: var(--color-text-primary);
  background-color: var(--color-bg-secondary);
  cursor: pointer;
  transition: all 0.3s ease;
}

.filter-select:hover {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.1);
}

.filter-select:focus {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2);
}

/* 加载状态 */
.loading-container {
  margin: 40px 0;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 25px;
}

.loading-skeleton {
  height: 320px;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
  animation: loading 1.5s infinite;
  border-radius: 12px;
}

@keyframes loading {
  0% {
    background-position: 200% 0;
  }
  100% {
    background-position: -200% 0;
  }
}

/* 无产品状态 */
.no-products {
  padding: 80px 0;
  display: flex;
  justify-content: center;
  align-items: center;
}

.empty-state {
  text-align: center;
}

.empty-icon {
  font-size: 4rem;
  margin-bottom: 20px;
  opacity: 0.5;
}

.empty-text {
  font-size: 1.2rem;
  color: #999;
  margin: 0;
}

/* 产品列表 */
.product-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 25px;
  margin: 20px 0;
}

.product-card {
  background: var(--color-bg-secondary);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  transition: all 0.3s ease;
  cursor: pointer;
  border: 1px solid var(--color-border);
}

.product-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.12);
  border-color: var(--color-border);
}

.product-image {
  position: relative;
  width: 100%;
  height: 200px;
  overflow: hidden;
  background-color: var(--color-bg-tertiary);
}

.product-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.product-card:hover .product-image img {
  transform: scale(1.1);
}

.product-tags {
  position: absolute;
  top: 12px;
  left: 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.tag.hot {
  background: linear-gradient(135deg, var(--color-error), var(--color-error-dark));
}

.tag.discount {
  background: linear-gradient(135deg, var(--color-success), var(--color-primary));
}

.tag.low-stock {
  background: linear-gradient(135deg, var(--color-warning), var(--color-error));
}

.product-info {
  padding: 24px;
}

.product-name {
  font-size: 1.1rem;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--color-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  line-height: 1.4;
}

.product-desc {
  font-size: 0.9rem;
  color: var(--color-text-secondary);
  margin-bottom: 18px;
  line-height: 1.5;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
}

.product-price {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.current-price {
  font-size: 1.4rem;
  font-weight: 700;
  color: var(--color-error);
  font-family: 'Arial', sans-serif;
}

.original-price {
  font-size: 1rem;
  color: var(--color-text-tertiary);
  text-decoration: line-through;
}

.product-sales {
  font-size: 0.85rem;
  color: var(--color-text-tertiary);
}

/* 分页 */
.pagination {
  margin-top: 30px;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 16px;
}

.page-btn {
  padding: 8px 16px;
  background-color: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  color: var(--color-text-primary);
  transition: all 0.3s ease;
}

.page-btn:hover:not(:disabled) {
  background-color: var(--color-bg-tertiary);
  border-color: var(--color-border);
  transform: translateY(-2px);
}

.page-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.page-info {
  font-size: 14px;
  color: var(--color-text-secondary);
  min-width: 150px;
  text-align: center;
}

/* 品牌优势 */
.advantages-list {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 30px;
  margin-top: 30px;
}

.advantage-item {
  display: flex;
  align-items: flex-start;
  gap: 20px;
  padding: 24px;
  background: var(--color-bg-tertiary);
  border-radius: 12px;
  transition: all 0.3s ease;
  border: 1px solid var(--color-border);
}

.advantage-item:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);
  border-color: var(--color-border);
  background: var(--color-bg-secondary);
}

.advantage-icon {
  font-size: 2.2rem;
  margin-top: 2px;
  flex-shrink: 0;
}

.advantage-content h4 {
  font-size: 1.1rem;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--color-text-primary);
}

.advantage-content p {
  font-size: 0.9rem;
  color: var(--color-text-secondary);
  line-height: 1.6;
  margin: 0;
}

/* 响应式适配 */
@media (max-width: 768px) {
  .brand-detail-page {
    padding: 15px;
  }
  
  .nav-section {
    flex-direction: column;
    align-items: flex-start;
    gap: 15px;
  }
  
  .brand-info {
    flex-direction: column;
    text-align: center;
    gap: 30px;
  }
  
  .brand-logo {
    width: 140px;
    height: 140px;
  }
  
  .brand-name {
    font-size: 2.2rem;
  }
  
  .brand-header,
  .brand-story,
  .brand-products,
  .brand-advantages {
    padding: 24px;
  }
  
  .section-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
    text-align: left;
  }
  
  .product-filter {
    width: 100%;
    justify-content: space-between;
  }
  
  .filter-select {
    flex: 1;
  }
  
  .product-list {
    grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
    gap: 20px;
  }
  
  .advantages-list {
    grid-template-columns: 1fr;
    gap: 20px;
  }
  
  .advantage-item {
    flex-direction: column;
    align-items: center;
    text-align: center;
    gap: 16px;
  }
  
  .advantage-icon {
    font-size: 2.5rem;
  }
  
  .pagination {
    flex-wrap: wrap;
  }
}

@media (max-width: 480px) {
  .brand-name {
    font-size: 1.8rem;
  }
  
  .brand-header,
  .brand-story,
  .brand-products,
  .brand-advantages {
    padding: 20px;
  }
  
  .product-list {
    grid-template-columns: 1fr;
  }
  
  .section-header h2 {
    font-size: 1.5rem;
  }
}
</style>