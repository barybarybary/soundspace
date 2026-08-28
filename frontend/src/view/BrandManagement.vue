<!-- BrandManagement.vue -->
<template>
  <div class="brand-management">
    <el-card>
      <div slot="header" class="clearfix">
        <span>品牌管理</span>
        <el-button style="float: right;" type="primary" @click="showAddDialog">
          添加品牌
        </el-button>
      </div>
      
      <!-- 搜索栏 -->
      <div class="search-bar">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索品牌名称或描述"
          style="width: 300px; margin-right: 10px;"
          @keyup.enter="handleSearch"
        />
        <el-select v-model="filterStatus" placeholder="筛选状态" clearable>
          <el-option label="官方授权" value="official" />
          <el-option label="推荐品牌" value="recommended" />
        </el-select>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </div>
      
      <!-- 品牌列表 -->
      <el-table :data="brands" v-loading="loading" style="margin-top: 20px;">
        <el-table-column prop="name" label="品牌名称" width="150" />
        <el-table-column label="品牌Logo" width="120">
          <template #default="{ row }">
            <el-image 
              :src="row.logo" 
              style="width: 80px; height: 40px;"
              :preview-src-list="[row.logo]"
              fit="contain"
              @error="handleImageError"
            />
          </template>
        </el-table-column>
        <el-table-column prop="description" label="品牌描述" show-overflow-tooltip />
        <el-table-column prop="website" label="官网" width="150">
          <template #default="{ row }">
            <a :href="row.website" target="_blank" style="color: #409EFF;" v-if="row.website">
              {{ row.website }}
            </a>
            <span v-else>未设置</span>
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column label="上架状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'" size="small">
              {{ row.enabled ? '已上架' : '已下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="150">
          <template #default="{ row }">
            <el-tag v-if="row.isOfficial" type="success" size="small">官方授权</el-tag>
            <el-tag v-if="row.isRecommended" type="warning" size="small">推荐</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button size="mini" @click="editBrand(row)">编辑</el-button>
            <el-button
              size="mini"
              :type="row.enabled ? 'warning' : 'success'"
              @click="toggleEnabled(row)"
            >
              {{ row.enabled ? '下架' : '上架' }}
            </el-button>
            <el-button size="mini" type="danger" @click="deleteBrand(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <!-- 分页 -->
      <div class="pagination" v-if="total > 0">
        <el-pagination
          background
          layout="prev, pager, next, total"
          :total="total"
          :page-size="pageSize"
          :current-page="currentPage"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>

    <!-- 添加/编辑对话框 -->
    <el-dialog 
      :title="dialogTitle" 
      :visible.sync="dialogVisible" 
      width="600px"
      @close="resetForm"
    >
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="品牌名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入品牌名称" />
        </el-form-item>

        <el-form-item label="品牌Logo" prop="logo">
          <el-input v-model="form.logo" placeholder="请输入Logo URL" />
          <div class="logo-preview" v-if="form.logo">
            <img :src="form.logo" alt="Logo预览" style="max-width: 100px; max-height: 60px;" />
          </div>
        </el-form-item>
        <el-form-item label="品牌描述" prop="description">
          <el-input 
            v-model="form.description" 
            type="textarea" 
            :rows="3" 
            placeholder="请输入品牌描述"
          />
        </el-form-item>
        <el-form-item label="官网链接" prop="website">
          <el-input v-model="form.website" placeholder="请输入品牌官网URL" />
        </el-form-item>
        <el-form-item label="排序序号">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
        </el-form-item>
        <el-form-item label="品牌状态">
          <el-checkbox v-model="form.isOfficial">官方授权</el-checkbox>
          <el-checkbox v-model="form.isRecommended">推荐品牌</el-checkbox>
        </el-form-item>
        <el-form-item label="上架状态">
          <el-switch
            v-model="form.enabled"
            active-color="#13ce66"
            inactive-color="#ff4949"
            active-text="上架"
            inactive-text="下架"
          />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveBrand">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'BrandManagement',
  data() {
    return {
      brands: [],
      loading: false,
      dialogVisible: false,
      dialogTitle: '添加品牌',
      form: {
        name: '',
        logo: '',
        description: '',
        website: '',
        sortOrder: 0,
        isOfficial: false,
        isRecommended: false,
        enabled: true      // 新增
      },
      rules: {
        name: [
          { required: true, message: '请输入品牌名称', trigger: 'blur' },
          { min: 2, max: 50, message: '品牌名称长度在2到50个字符', trigger: 'blur' }
        ],
        logo: [
          { required: true, message: '请输入Logo URL', trigger: 'blur' }
        ]
      },
      isEditMode: false,
      editingId: null,
      searchKeyword: '',
      filterStatus: '',
      currentPage: 1,
      pageSize: 10,
      total: 0
    };
  },
  created() {
    this.fetchBrands();
  },
  methods: {
    async fetchBrands() {
      this.loading = true;
      try {
        const params = {
          page: this.currentPage - 1,
          size: this.pageSize,
          keyword: this.searchKeyword,
          isOfficial: this.filterStatus === 'official' ? true : null,
          isRecommended: this.filterStatus === 'recommended' ? true : null,
          includeDisabled: true   // 后台管理需要看到所有品牌
        };
        
        const response = await this.$axios.get('/api/brands/search', { params });
        this.brands = response.data.content || [];
        this.total = response.data.totalElements || 0;
      } catch (error) {
        console.error('获取品牌列表失败:', error);
        this.$message.error('获取品牌列表失败');
      } finally {
        this.loading = false;
      }
    },
    
    handleSearch() {
      this.currentPage = 1;
      this.fetchBrands();
    },
    
    resetSearch() {
      this.searchKeyword = '';
      this.filterStatus = '';
      this.currentPage = 1;
      this.fetchBrands();
    },
    
    handlePageChange(page) {
      this.currentPage = page;
      this.fetchBrands();
    },
    
    showAddDialog() {
      this.dialogTitle = '添加品牌';
      this.isEditMode = false;
      this.resetForm();
      this.dialogVisible = true;
    },
    
    editBrand(brand) {
      this.dialogTitle = '编辑品牌';
      this.isEditMode = true;
      this.editingId = brand.id;
      this.form = { ...brand };
      this.dialogVisible = true;
    },
    
    async saveBrand() {
      try {
        // 如果是新增品牌且没有设置logo，自动生成随机logo
        if (!this.isEditMode && !this.form.logo) {
          // 生成随机logo URL
          this.form.logo = `https://picsum.photos/300/300?random=${Date.now()}_${Math.random().toString(36).substr(2, 9)}`;
        }
        
        await this.$refs.formRef.validate();
        
        if (this.isEditMode) {
          await this.$axios.put(`/api/brands/${this.editingId}`, this.form);
          this.$message.success('品牌更新成功');
        } else {
          await this.$axios.post('/api/brands', this.form);
          this.$message.success('品牌添加成功');
        }
        
        this.dialogVisible = false;
        this.fetchBrands();
      } catch (error) {
        console.error('保存品牌失败:', error);
        const errorMsg = error.response?.data || '保存品牌失败';
        this.$message.error(typeof errorMsg === 'string' ? errorMsg : '保存品牌失败');
      }
    },
    
    async deleteBrand(brand) {
      try {
        await this.$confirm(`确定要删除品牌 "${brand.name}" 吗？`, '提示', {
          type: 'warning'
        });
        
        await this.$axios.delete(`/api/brands/${brand.id}`);
        this.$message.success('品牌删除成功');
        this.fetchBrands();
      } catch (error) {
        if (error !== 'cancel') {
          console.error('删除品牌失败:', error);
          this.$message.error('删除品牌失败');
        }
      }
    },
    
    resetForm() {
      this.form = {
        name: '',
        logo: '',
        description: '',
        website: '',
        sortOrder: 0,
        isOfficial: false,
        isRecommended: false,
        enabled: true
      };
      if (this.$refs.formRef) {
        this.$refs.formRef.clearValidate();
      }
      this.editingId = null;
      this.isEditMode = false;
    },
    
    async toggleEnabled(brand) {
      const action = brand.enabled ? '下架' : '上架';
      try {
        await this.$confirm(`确定要${action}品牌 "${brand.name}" 吗？`, '提示', {
          type: 'warning'
        });
        await this.$axios.patch(`/api/brands/${brand.id}/toggle-enabled`);
        this.$message.success(`${action}成功`);
        this.fetchBrands(); // 刷新列表
      } catch (error) {
        if (error !== 'cancel') {
          console.error(`${action}失败:`, error);
          this.$message.error(`${action}失败`);
        }
      }
    },

    // 处理图片加载错误
    handleImageError(event) {
      // 使用备用图片链接
      event.target.src = `https://picsum.photos/300/300?random=${Date.now()}_${Math.random().toString(36).substr(2, 9)}`;
    }
  }
};
</script>

<style scoped>
.brand-management {
  padding: 20px;
}

.search-bar {
  margin-bottom: 20px;
}

.logo-preview {
  margin-top: 10px;
  padding: 10px;
  border: 1px dashed #dcdfe6;
  border-radius: 4px;
  background-color: #f5f7fa;
}

.pagination {
  margin-top: 20px;
  text-align: center;
}
</style>