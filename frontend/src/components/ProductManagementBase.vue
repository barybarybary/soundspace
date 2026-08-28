<template>
  <div :class="containerClass">
    <div class="page-header">
      <h2>{{ pageTitle }}</h2>
      <el-button v-if="showAddButton" type="primary" icon="el-icon-plus" @click="$emit('add-product')" class="add-product-btn">
        添加商品
      </el-button>
    </div>

    <div class="filter-section">
      <el-input
        v-model="localSearchKeyword"
        placeholder="搜索商品名称"
        style="width: 300px;"
        prefix-icon="el-icon-search"
        clearable
        @input="handleSearchInput"
      ></el-input>
      
      <el-select 
        v-model="localCategoryFilter" 
        placeholder="商品分类" 
        style="width: 150px; margin-left: 15px;"
        @change="handleCategoryChange"
      >
        <el-option label="全部" value=""></el-option>
        <el-option label="数字音乐" value="digital"></el-option>
        <el-option label="音乐设备" value="equipment"></el-option>
        <el-option label="乐器" value="instrument"></el-option>
        <el-option label="音频配件" value="accessory"></el-option>
        <el-option label="演出票务" value="ticket"></el-option>
      </el-select>

      <el-select 
        v-model="localStatusFilter" 
        placeholder="商品状态" 
        style="width: 150px; margin-left: 15px;"
        @change="handleStatusChange"
      >
        <el-option label="全部" value=""></el-option>
        <el-option label="已上架" value="published"></el-option>
        <el-option label="已下架" value="unpublished"></el-option>
        <el-option label="草稿" value="draft"></el-option>
      </el-select>

      <el-button type="primary" style="margin-left: 15px;" @click="handleSearch" class="search-btn">搜索</el-button>
      <el-button style="margin-left: 10px;" @click="handleReset" class="reset-btn">重置</el-button>
    </div>

    <el-table :data="products" style="width: 100%" border v-loading="loading">
      <el-table-column type="index" label="序号" width="60" align="center"></el-table-column>
      <el-table-column label="商品封面" width="100" align="center">
        <template slot-scope="scope">
          <img 
            :src="scope.row.cover || getRandomCover(scope.row.name, scope.row.id)" 
            alt="封面" 
            class="product-cover"
            @error="handleImageError($event, scope.row)"
          >
        </template>
      </el-table-column>
      <el-table-column prop="name" label="商品名称" width="200" show-overflow-tooltip></el-table-column>
      <el-table-column label="分类" width="120" align="center">
        <template slot-scope="scope">
          <!-- 优先使用后端返回的 categoryDisplayName -->
          <el-tag :type="getCategoryType(scope.row.category)">
            {{ scope.row.categoryDisplayName || scope.row.categoryName || getCategoryText(scope.row.category) || '未知' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="price" label="价格" width="100" align="center"></el-table-column>
      <el-table-column label="折扣" width="120" align="center">
        <template slot-scope="scope">
          <div v-if="scope.row.hasDiscount && scope.row.discount > 0">
            <el-tag type="danger" size="small">{{ scope.row.discount }}%</el-tag>
            <div class="discount-price">¥{{ (scope.row.price * scope.row.discount / 100).toFixed(2) }}</div>
          </div>
          <div v-else>
            <el-tag type="info" size="small">无折扣</el-tag>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="stock" label="库存" width="100" align="center"></el-table-column>
      <el-table-column prop="sales" label="销量" width="100" align="center"></el-table-column>
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === 'published' ? 'success' : 'info'">
            {{ scope.row.status === 'published' ? '已上架' : '已下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" min-width="200" align="center">
        <template slot-scope="scope">
          <div class="action-buttons-container">
            <el-button 
              size="mini" 
              :type="scope.row.status === 'published' ? 'warning' : 'success'"
              @click="handleToggleStatus(scope.row)"
              class="action-btn"
            >
              {{ scope.row.status === 'published' ? '下架' : '上架' }}
            </el-button>
            <el-button 
              size="mini" 
              type="primary"
              @click="handleEdit(scope.row)"
              class="action-btn"
            >
              编辑
            </el-button>
            <el-button 
              size="mini" 
              type="danger"
              @click="handleDelete(scope.row)"
              class="action-btn"
            >
              删除
            </el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-container">
      <el-pagination
        :current-page="currentPage"
        :page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      ></el-pagination>
    </div>
  </div>
</template>

<script>
export default {
  name: 'ProductManagementBase',
  props: {
    pageTitle: {
      type: String,
      default: '商品管理'
    },
    products: {
      type: Array,
      default: () => []
    },
    loading: {
      type: Boolean,
      default: false
    },
    total: {
      type: Number,
      default: 0
    },
    currentPage: {
      type: Number,
      default: 1
    },
    pageSize: {
      type: Number,
      default: 10
    },
    searchKeyword: {
      type: String,
      default: ''
    },
    categoryFilter: {
      type: String,
      default: ''
    },
    statusFilter: {
      type: String,
      default: ''
    },
    showAddButton: {
      type: Boolean,
      default: true
    },
    containerClass: {
      type: String,
      default: 'product-management-base'
    }
  },
  data() {
    return {
      localSearchKeyword: this.searchKeyword,
      localCategoryFilter: this.categoryFilter,
      localStatusFilter: this.statusFilter
    };
  },
  computed: {
    hasSelectedProducts() {
      return this.selectedProducts.length > 0;
    }
  },
  watch: {
    searchKeyword(newVal) {
      this.localSearchKeyword = newVal;
    },
    categoryFilter(newVal) {
      this.localCategoryFilter = newVal;
    },
    statusFilter(newVal) {
      this.localStatusFilter = newVal;
    }
  },
  methods: {
    getCategoryType(category) {
      const typeMap = {
        // 后端返回的分类
        merchandise: 'primary',
        album: 'success',
        gift: 'warning',
        vip: 'info',
        ticket: 'danger',
        // 前端内部使用的分类
        digital: 'success',
        equipment: 'primary',
        instrument: 'warning',
        accessory: 'info'
      };
      return typeMap[category] || 'info';
    },
    
    getCategoryText(category) {
      const textMap = {
        // 后端返回的分类
        merchandise: '周边商品',
        album: '数字专辑',
        gift: '虚拟礼物',
        vip: '会员服务',
        ticket: '演出票务',
        // 前端内部使用的分类
        digital: '数字音乐',
        equipment: '音乐设备',
        instrument: '乐器',
        accessory: '音频配件'
      };
      return textMap[category] || '未知';
    },
    
    handleSearchInput() {
      this.$emit('update:searchKeyword', this.localSearchKeyword);
    },
    
    handleCategoryChange() {
      this.$emit('update:categoryFilter', this.localCategoryFilter);
    },
    
    handleStatusChange() {
      this.$emit('update:statusFilter', this.localStatusFilter);
    },
    
    handleSearch() {
      this.$emit('search', {
        keyword: this.localSearchKeyword,
        category: this.localCategoryFilter,
        status: this.localStatusFilter,
        page: 1,
        pageSize: this.pageSize
      });
    },
    
    handleReset() {
      this.localSearchKeyword = '';
      this.localCategoryFilter = '';
      this.localStatusFilter = '';
      this.$emit('reset');
      this.$emit('update:searchKeyword', '');
      this.$emit('update:categoryFilter', '');
      this.$emit('update:statusFilter', '');
    },
    
    handleToggleStatus(product) {
      this.$emit('toggle-status', product);
    },
    
    handleEdit(product) {
      this.$emit('edit', product);
    },
    
    handleDelete(product) {
      this.$emit('delete', product);
    },
    
    handleSizeChange(size) {
      this.$emit('size-change', size);
    },
    
    handleCurrentChange(page) {
      this.$emit('current-change', page);
    },
    
    // 获取随机封面图片
    getRandomCover(text, id) {
      if (!text && !id) return 'https://picsum.photos/40/40?random=default';
      const seed = id || Math.abs(text.split('').reduce((acc, char) => char.charCodeAt(0) + acc, 0));
      return `https://picsum.photos/40/40?random=${seed}`;
    },
    
    // 处理图片加载错误
    handleImageError(event, row) {
      event.target.src = this.getRandomCover(row.name, row.id);
    }
  }
};
</script>

<style scoped>
.product-management-base,
.merchant-product-management,
.shop-management {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 64px);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-header h2 {
  margin: 0;
  color: #303133;
  font-size: 24px;
  font-weight: 600;
}

.filter-section {
  background: #ffffff;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  margin-bottom: 20px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.filter-section .el-select,
.filter-section .el-input {
  margin-bottom: 10px;
}

.pagination-container {
  margin-top: 24px;
  text-align: center;
  padding: 16px;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.product-cover {
  width: 40px;
  height: 40px;
  object-fit: cover;
  border-radius: 4px;
}

.discount-price {
  font-size: 12px;
  color: #ff4d4f;
  margin-top: 4px;
}

/* 表格样式优化 */
::v-deep .el-table {
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

::v-deep .el-table th {
  background-color: #f5f7fa;
  color: #303133;
  font-weight: 600;
}

/* 按钮样式优化 */
.add-product-btn {
  border-radius: 6px;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
  transition: all 0.3s ease;
}

.add-product-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.4);
}

.search-btn,
.reset-btn {
  border-radius: 6px;
  transition: all 0.3s ease;
}

.search-btn {
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
}

.search-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.4);
}

.reset-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.action-buttons-container {
  display: flex;
  align-items: center;
  justify-content: space-around;
  gap: 12px;
  width: 100%;
  padding: 0 10px;
}

.action-btn {
  border-radius: 4px;
  transition: all 0.3s ease;
  flex-shrink: 0;
}

.action-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

/* 深色模式适配 */
::v-deep(.dark-mode) .add-product-btn {
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.4);
}

::v-deep(.dark-mode) .add-product-btn:hover {
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.5);
}

::v-deep(.dark-mode) .search-btn {
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.4);
}

::v-deep(.dark-mode) .search-btn:hover {
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.5);
}

::v-deep(.dark-mode) .reset-btn:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
}

::v-deep(.dark-mode) .action-btn:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
}
</style>