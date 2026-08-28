<template>
  <div class="min-h-screen" style="background-color: var(--color-bg-primary)">
    <!-- 主内容区 -->
    <main class="container mx-auto px-4 py-8">
      <!-- 页面标题 -->
      <div class="mb-8">
        <h1 class="text-3xl font-bold mb-2" style="color: var(--color-text-primary)">购物车</h1>
        <p style="color: var(--color-text-secondary)">查看和管理您的音乐周边商品</p>
      </div>
      
      <div class="flex flex-col lg:flex-row gap-8">
        <!-- 商品列表区域 -->
        <div class="lg:w-2/3">
          <!-- 购物车为空状态 -->
          <div v-if="cartItems.length === 0" class="glass-card text-center py-12">
            <div class="w-32 h-32 mx-auto mb-6 rounded-full flex items-center justify-center" style="background-color: var(--color-border)">
              <i class="el-icon-shopping-cart-1" style="font-size: 3rem; color: var(--color-text-disabled)"></i>
            </div>
            <h3 class="text-xl font-semibold mb-2" style="color: var(--color-text-primary)">购物车还是空的</h3>
            <p class="mb-6" style="color: var(--color-text-secondary)">去商城逛逛，挑选您喜爱的音乐周边商品吧！</p>
            <button @click="goBackToShop" class="btn btn-primary">
              去商城购物
            </button>
          </div>
          
          <!-- 商品列表 -->
          <div v-else-if="!loading" class="space-y-4 max-h-96 overflow-y-auto custom-scrollbar">
            <!-- 商品项 -->
            <div v-for="item in cartItems" :key="item.id" 
                 class="p-4" style="background: var(--glass-bg-white); border: 1px solid var(--glass-border); border-radius: 12px;">
              <div class="flex items-center">
                <!-- 选择框 -->
                <div class="mr-4">
                  <input type="checkbox" v-model="item.selected" 
                         class="w-5 h-5 rounded" 
                         style="border-color: var(--color-border); color: var(--color-primary)">
                </div>
                
                <!-- 商品图片 -->
                <div class="w-20 h-20 rounded-lg overflow-hidden mr-4 flex-shrink-0">
                  <img :src="item.cover" :alt="item.productName" @error="handleImageError"
                       class="w-full h-full object-cover">
                </div>
                
                <!-- 商品信息 -->
                <div class="flex-1 min-w-0">
                  <h3 class="font-semibold text-lg mb-1" style="color: var(--color-text-primary)">{{ item.productName }}</h3>
                  <!-- 店铺名称显示 -->
                  <p class="text-sm mb-2" style="color: var(--color-primary)">
                    <i class="el-icon-s-shop mr-1"></i>{{ item.shopName }}
                  </p>
                  <div class="flex items-center space-x-4 text-sm">
                    <span class="font-medium" style="color: var(--color-warning)">限量库存 {{ item.stock || 99 }}</span>
                    <span style="color: var(--color-text-disabled)">ID: {{ item.productId }}</span>
                  </div>
                </div>
                
                <!-- 价格和操作 -->
                <div class="text-right flex-shrink-0">
                  <div class="text-2xl font-bold mb-2" style="color: var(--color-primary)">¥{{ formatPrice(item.price) }}</div>
                  <div class="flex items-center space-x-2 justify-end">
                    <button @click="decreaseQuantity(item)" 
                            class="w-8 h-8 rounded-full border flex items-center justify-center transition-colors"
                            :disabled="item.quantity <= 1"
                            style="border-color: var(--color-border)">
                      <i class="el-icon-minus" style="font-size: 12px; color: var(--color-text-secondary)"></i>
                    </button>
                    <span class="w-8 text-center font-medium" style="color: var(--color-text-primary)">{{ item.quantity }}</span>
                    <button @click="increaseQuantity(item)" 
                            class="w-8 h-8 rounded-full border flex items-center justify-center transition-colors"
                            :disabled="item.quantity >= (item.stock || 99)"
                            style="border-color: var(--color-border)">
                      <i class="el-icon-plus" style="font-size: 12px; color: var(--color-text-secondary)"></i>
                    </button>
                    <el-button 
                      @click="showRemoveConfirm(item)" 
                      type="danger" 
                      icon="el-icon-delete" 
                      circle 
                      size="mini"
                      class="ml-4">
                    </el-button>
                  </div>
                </div>
              </div>
            </div>
            
            <!-- 底部操作栏 -->
            <div class="glass-card p-4 mt-6">
              <div class="flex flex-col sm:flex-row items-center justify-between space-y-4 sm:space-y-0">
                <div class="flex items-center space-x-4">
                  <label class="flex items-center space-x-2 cursor-pointer">
                    <input type="checkbox" v-model="selectAll" class="w-5 h-5 rounded" 
                           style="border-color: var(--color-border); color: var(--color-primary)">
                    <span style="color: var(--color-text-primary)">全选</span>
                  </label>
                  <button @click="clearCart" class="transition-colors" style="color: var(--color-text-secondary)">
                    清空购物车
                  </button>
                </div>
                
                <div class="flex items-center space-x-4">
                  <button @click="goBackToShop" class="transition-colors" style="color: var(--color-primary)">
                    继续购物
                  </button>
                  <button @click="deleteSelectedItems" class="transition-colors" style="color: var(--color-warning)">
                    删除选中
                  </button>
                </div>
              </div>
              
              <div class="mt-4 pt-4 border-t text-right" style="border-color: var(--color-border)">
                <span style="color: var(--color-text-secondary)">共 {{ totalCartQuantity }} 件商品，总价 </span>
                <span class="text-2xl font-bold ml-2" style="color: var(--color-primary)">¥{{ formatPrice(selectedTotalPrice) }}</span>
              </div>
            </div>
          </div>
        </div>
        
        <!-- 订单摘要 -->
        <div class="lg:w-1/3">
          <div class="glass-card p-6 sticky top-4">
            <h2 class="text-xl font-bold mb-6" style="color: var(--color-text-primary)">订单摘要</h2>
            
            <!-- 价格明细 -->
            <div class="space-y-3 mb-6">
              <div class="flex justify-between">
                <span style="color: var(--color-text-secondary)">商品总价</span>
                <span class="font-medium" style="color: var(--color-text-primary)">¥{{ formatPrice(selectedTotalPrice) }}</span>
              </div>
              <div class="flex justify-between">
                <span style="color: var(--color-text-secondary)">运费</span>
                <span style="color: var(--color-text-secondary)">¥0.00</span>
              </div>
              <div class="border-t pt-3 flex justify-between font-bold text-lg" style="border-color: var(--color-border)">
                <span style="color: var(--color-text-primary)">应付总额</span>
                <span style="color: var(--color-primary)">¥{{ formatPrice(finalTotal) }}</span>
              </div>
            </div>
            
            <!-- 结算按钮 -->
            <button @click="goToPayment" 
                    :disabled="selectedItemsCount === 0"
                    class="w-full btn btn-primary py-3 font-semibold text-sm"
                    :class="{ 'disabled': selectedItemsCount === 0 }"
                    :style="{ opacity: selectedItemsCount === 0 ? 0.6 : 1, cursor: selectedItemsCount === 0 ? 'not-allowed' : 'pointer' }">
              去结算 ({{ selectedItemsCount }})
            </button>

            <!-- 支付方式 -->
            <div class="mt-6 pt-6 border-t" style="border-color: var(--color-border)">
              <h3 class="text-sm font-medium mb-3" style="color: var(--color-text-secondary)">支持的支付方式</h3>
              <div class="grid grid-cols-3 gap-2">
                <div class="p-2 border rounded-lg flex items-center justify-center" style="border-color: var(--color-border); background-color: var(--color-bg-primary)">
                  <i class="el-icon-eleme" style="font-size: 1.25rem; color: #1677ff"></i>
                  <span class="ml-2 text-xs" style="color: var(--color-text-secondary)">支付宝</span>
                </div>
                <div class="p-2 border rounded-lg flex items-center justify-center" style="border-color: var(--color-border); background-color: var(--color-bg-primary)">
                  <i class="el-icon-receiving" style="font-size: 1.25rem; color: #4caf50"></i>
                  <span class="ml-2 text-xs" style="color: var(--color-text-secondary)">到货支付</span>
                </div>
                <div class="p-2 border rounded-lg flex items-center justify-center" style="border-color: var(--color-border); background-color: var(--color-bg-primary)">
                  <i class="el-icon-time" style="font-size: 1.25rem; color: #ff9800"></i>
                  <span class="ml-2 text-xs" style="color: var(--color-text-secondary)">待支付</span>
                </div>
              </div>
            </div>
            
            <!-- 安全保障 -->
            <div class="mt-4 text-center text-sm rounded-lg p-3" style="background-color: rgba(0, 184, 148, 0.1); color: var(--color-success)">
              <i class="el-icon-lock mr-1"></i>
              安全支付 · 极速发货 · 7天无理由退换
            </div>
          </div>
        </div>
      </div>
      
      <!-- 猜你喜欢 -->
      <section v-if="!loadingRecommended && recommendedProducts.length > 0" class="mt-10">
        <h2 class="text-xl font-bold mb-6 flex items-center" style="color: var(--color-text-primary)">
          <span class="w-1 h-6 mr-2 rounded-full" style="background-color: var(--color-primary)"></span>
          猜你喜欢
        </h2>
        <div class="recommended-scroll-container">
          <div class="recommended-scroll-wrapper">
            <div 
              class="recommended-card" 
              v-for="product in recommendedProducts" 
              :key="product.id"
              @click="goToProductDetail(product.id)"
            >
              <div class="product-image">
                <img :src="product.cover" :alt="product.name" @error="handleImageError" />
              </div>
              <div class="product-info">
                <h3 class="product-name">{{ product.name }}</h3>
                <p class="product-description">{{ product.description }}</p>
                <div class="product-price-section">
                  <div class="product-price">
                    <span class="current-price">¥{{ formatPrice(product.price) }}</span>
                  </div>
                  <div class="product-actions">
                    <el-button 
                      type="primary" 
                      size="small" 
                      @click.stop="addToCart(product)"
                      class="add-to-cart-btn"
                    >
                      加入购物车
                    </el-button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script>
// 假设 Axios 已全局挂载至 Vue.prototype.$axios
// 若挂载为 this.$http，请将下面所有 this.$axios 替换为 this.$http

export default {
  name: 'CartView',
  data() {
    return {
      userId: null,                    // 当前登录用户ID
      cartItems: [],                  // 购物车列表（后端返回后加上 selected 字段）
      shipping: 0,                   // 运费
      recommendedProducts: [],         // 从API获取推荐数据
      loading: false,                  // 加载状态
      loadingRecommended: false,        // 推荐商品加载状态
    }
  },

  computed: {
    // 选中的商品列表
    selectedItems() {
      return this.cartItems.filter(item => item.selected)
    },
    // 选中的商品总件数（累加 quantity）
    selectedItemsCount() {
      return this.selectedItems.reduce((total, item) => total + (item.quantity || 1), 0)
    },
    // 选中的商品总价
    selectedTotalPrice() {
      return this.cartItems.reduce((total, item) => {
        if (item.selected) {
          return total + (item.price || 0) * (item.quantity || 1)
        }
        return total
      }, 0)
    },
    // 购物车全部商品总件数
    totalCartQuantity() {
      return this.cartItems.reduce((total, item) => total + (item.quantity || 1), 0)
    },
    // 应付总额（商品总价 + 运费）
    finalTotal() {
      return this.selectedTotalPrice + this.shipping
    },
    // 全选/全不选（双向绑定）
    selectAll: {
      get() {
        return this.cartItems.length > 0 && this.cartItems.every(item => item.selected)
      },
      set(value) {
        this.cartItems.forEach(item => {
          item.selected = value
        })
        // 全选状态仅前端维护，无需同步后端
      }
    }
  },

  async mounted() {
    // 1. 获取当前登录用户ID
    this.userId = this.getCurrentUserId()
    if (!this.userId) {
      this.$message.warning('请先登录')
      // 可跳转至登录页
      // this.$router.push('/login')
    }

    // 2. 从后端加载购物车数据
    await this.fetchCartItems()
    // 3. 加载推荐商品（无论购物车是否为空）
    await this.fetchRecommendedProducts()
  },

  methods: {
    // ----- 用户身份相关 -----
    getCurrentUserId() {
      // 根据您的项目实际情况获取用户ID
      // 方式1：从 Vuex store 获取
      if (this.$store && this.$store.state.user) {
        return this.$store.state.user.id || this.$store.state.user.userId
      }
      // 方式2：从 localStorage 解析
      try {
        const userData = localStorage.getItem('user')
        if (userData) {
          const user = JSON.parse(userData)
          return user.id || user.userId
        }
      } catch (e) {
        console.error('解析用户信息失败', e)
      }
      return null
    },

    // ----- 购物车数据加载 -----
    async fetchCartItems() {
      this.loading = true
      try {
        const res = await this.$axios.get('/api/cart', {
          params: { userId: this.userId }
        })
        // 后端返回 CartItemDTO 数组，为每个项添加前端所需的 selected 字段（默认选中）
        this.cartItems = res.data.map(item => ({
          ...item,
          selected: true,    // 默认选中，可根据业务调整
          // 兼容模板中的字段名
          productName: item.productName || item.name,
          productId: item.productId || item.id,
          shopName: item.shopName || item.storeName || item.shop_name || item.store_name || 'SoundScape'  // 关键：保留店铺名称，增加更多可能的字段名
        }))
      } catch (error) {
        console.error('获取购物车失败', error)
        this.$message.error('加载购物车失败，请稍后重试')
        // 使用模拟数据作为 fallback，确保有店铺名称
        this.cartItems = [
          {
            id: 1,
            productId: 1,
            productName: '吉他背带套装',
            cover: 'https://picsum.photos/200/200?random=1',
            price: 157.41,
            quantity: 1,
            stock: 49,
            selected: true,
            shopName: '乐器专家'  // 模拟店铺名称
          }
        ]
      } finally {
        this.loading = false
      }
    },

    // ----- 加载推荐商品 -----
    async fetchRecommendedProducts() {
      this.loadingRecommended = true
      try {
        // 使用与商城页面相同的API获取商品数据
        const response = await this.$axios.get('/api/products', {
          params: {
            page: 0, // 后端页码从0开始
            size: 30, // 获取30个商品
            sort: 'createdAt,desc' // 按创建时间倒序，获取最新商品
          }
        })
        
        if (response.data && response.data.content) {
          // 确保商品有必要的字段
          const products = response.data.content.map(product => ({
            ...product,
            // 确保有必要的字段
            name: product.name || product.productName,
            price: product.price,
            cover: product.cover || 'https://picsum.photos/500/500?random=product',
            description: product.description || '',
            rating: product.rating || (4.0 + Math.random() * 1.0).toFixed(1) // 如果没有评分，生成随机评分
          }))
          
          // 随机排序商品
          this.recommendedProducts = this.shuffleArray(products).slice(0, 8) // 显示8个商品
        } else {
          // 没有数据时显示空数组
          this.recommendedProducts = []
        }
      } catch (error) {
        console.error('获取推荐商品失败', error)
        // API调用失败时显示空数组
        this.recommendedProducts = []
      } finally {
        this.loadingRecommended = false
      }
    },
    
    // 随机排序数组
    shuffleArray(array) {
      const newArray = [...array]
      for (let i = newArray.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1))
        ;[newArray[i], newArray[j]] = [newArray[j], newArray[i]]
      }
      return newArray
    },

    // ----- 添加商品到购物车 -----
    async addToCart(product) {
      if (!this.userId) {
        this.$message.warning('请先登录')
        return
      }

      try {
        await this.$axios.post('/api/cart/add', null, {
          params: {
            userId: this.userId,
            productId: product.id,
            quantity: 1,   // 默认加1，如需自定义可扩展
            // variantId, color, size 等参数暂不处理
          }
        })
        // 刷新购物车列表
        await this.fetchCartItems()
        this.$message.success(`已添加 ${product.name} 到购物车`)
        // 触发全局购物车更新事件
        this.$EventBus && this.$EventBus.$emit('cartUpdated')
      } catch (error) {
        console.error('添加购物车失败', error)
        const msg = error.response?.data?.message || '添加失败'
        this.$message.error(msg)
      }
    },

    // ----- 增加数量 -----
    async increaseQuantity(item) {
      if (item.quantity >= (item.stock || 99)) {
        this.$message.warning(`库存不足，最多购买 ${item.stock || 99} 件`)
        return
      }
      try {
        await this.$axios.put(`/api/cart/${item.id}/quantity`, null, {
          params: { quantity: item.quantity + 1 }
        })
        // 局部更新数量，避免全量刷新（也可调用 fetchCartItems）
        item.quantity++
        // 但为了确保与后端完全一致，建议刷新
        // 这里为提升体验，采用乐观更新，若需强一致可改用 this.fetchCartItems()
      } catch (error) {
        console.error('更新数量失败', error)
        this.$message.error(error.response?.data?.message || '操作失败')
      }
    },

    // ----- 减少数量 -----
    async decreaseQuantity(item) {
      if (item.quantity <= 1) return
      try {
        await this.$axios.put(`/api/cart/${item.id}/quantity`, null, {
          params: { quantity: item.quantity - 1 }
        })
        item.quantity--
      } catch (error) {
        console.error('更新数量失败', error)
        this.$message.error(error.response?.data?.message || '操作失败')
      }
    },

    // ----- 删除单个商品（确认框）-----
    showRemoveConfirm(item) {
      this.$confirm('确定要从购物车中移除该商品吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.removeItem(item)
      }).catch(() => {})
    },

    async removeItem(item) {
      try {
        await this.$axios.delete(`/api/cart/${item.id}`)
        // 从本地数组中移除
        const index = this.cartItems.findIndex(i => i.id === item.id)
        if (index !== -1) this.cartItems.splice(index, 1)
        this.$message.success('商品已移除')
        // 触发全局购物车更新事件
        this.$EventBus && this.$EventBus.$emit('cartUpdated')
      } catch (error) {
        console.error('删除失败', error)
        this.$message.error('删除失败，请重试')
      }
    },

    // ----- 清空购物车 -----
    async clearCart() {
      if (this.cartItems.length === 0) {
        this.$message.info('购物车已经是空的')
        return
      }
      this.$confirm('确定要清空购物车吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          await this.$axios.delete('/api/cart/clear', {
            params: { userId: this.userId }
          })
          this.cartItems = []
        this.$message.success('购物车已清空')
        // 触发全局购物车更新事件
        this.$EventBus && this.$EventBus.$emit('cartUpdated')
        } catch (error) {
          console.error('清空购物车失败', error)
          this.$message.error('清空失败，请重试')
        }
      }).catch(() => {})
    },

    // ----- 删除选中的商品 -----
    async deleteSelectedItems() {
      const selectedIds = this.cartItems
        .filter(item => item.selected)
        .map(item => item.id)

      if (selectedIds.length === 0) {
        this.$message.warning('请先选择要删除的商品')
        return
      }

      this.$confirm(`确定要删除选中的 ${selectedIds.length} 件商品吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          // DELETE 请求携带请求体（Spring MVC 可通过 @RequestBody 接收）
          await this.$axios.delete('/api/cart/selected', {
            params: { userId: this.userId },
            data: selectedIds   // axios DELETE 使用 data 字段传递请求体
          })
          // 刷新购物车
        await this.fetchCartItems()
        this.$message.success(`已删除 ${selectedIds.length} 件商品`)
        // 触发全局购物车更新事件
        this.$EventBus && this.$EventBus.$emit('cartUpdated')
        } catch (error) {
          console.error('删除选中商品失败', error)
          this.$message.error('删除失败，请重试')
        }
      }).catch(() => {})
    },

    // ----- 路由跳转 -----
    goBackToShop() {
      this.$router.push('/shop')
    },

    goToPayment() {
      if (this.selectedItems.length === 0) {
        this.$message.warning('请选择要结算的商品');
        return;
      }

      // 构造结算数据
      const checkoutData = {
        type: 'cart',
        items: this.selectedItems.map(item => ({
          id: item.productId,
          productId: item.productId,
          name: item.productName,
          cover: item.cover,
          price: item.price,
          quantity: item.quantity,
          shopName: item.shopName,  // 关键：传递店铺名称
          // 如有规格信息，可继续添加
        })),
        totalPrice: this.selectedTotalPrice,
        shopName: this.selectedItems[0]?.shopName || '',
        source: 'cart'
      };

      sessionStorage.setItem('checkoutData', JSON.stringify(checkoutData));
      this.$router.push('/payment');
    },

    // ----- 跳转到商品详情页 -----
    goToProductDetail(productId) {
      this.$router.push(`/product/${productId}`)
    },

    // ----- 工具方法 -----
    formatPrice(price) {
      return Number(price || 0).toFixed(2)
    },

    handleImageError(event) {
      event.target.src = 'https://picsum.photos/200/200?random=fallback'
    }
  }
}
</script>

<style scoped>
/* 自定义样式补充 - 主要处理Tailwind无法覆盖的特殊情况 */

/* 确保图片加载失败时的备用样式 */
img {
  object-fit: cover;
}

/* 自定义滚动条样式 */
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
  
  /* 移动端商品项布局优化（如需启用请添加相应类名） */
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

/* 文本截断样式 */
.line-clamp-1 {
  display: -webkit-box;
  -webkit-line-clamp: 1;
  line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* 猜你喜欢水平滚动容器 */
.recommended-scroll-container {
  position: relative;
  margin-bottom: 40px;
}

.recommended-scroll-wrapper {
  display: flex;
  gap: 20px;
  overflow-x: auto;
  overflow-y: hidden;
  padding: 10px 0;
  scroll-behavior: smooth;
  -webkit-overflow-scrolling: touch;
  scrollbar-width: thin;
  scrollbar-color: var(--color-primary) var(--color-border);
}

/* 自定义滚动条样式 */
.recommended-scroll-wrapper::-webkit-scrollbar {
  height: 6px;
}

.recommended-scroll-wrapper::-webkit-scrollbar-track {
  background: var(--color-border);
  border-radius: 3px;
}

.recommended-scroll-wrapper::-webkit-scrollbar-thumb {
  background: var(--color-primary);
  border-radius: 3px;
}

.recommended-scroll-wrapper::-webkit-scrollbar-thumb:hover {
  background: var(--color-primary-dark);
}

.recommended-card {
  background: var(--glass-bg-white);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: var(--glass-shadow);
  transition: all 0.3s ease;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  min-width: 280px;
  max-width: 280px;
  flex-shrink: 0;
  height: auto;
}

.recommended-card:hover {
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

.recommended-card:hover .product-image img {
  transform: scale(1.05);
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

/* 加载动画（如需使用） */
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