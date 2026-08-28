<template>
  <el-dialog
    :title="dialogTitle"
    :visible.sync="dialogVisible"
    width="70%"
    :close-on-click-modal="false"
    :before-close="handleClose"
  >
    <el-form
      ref="productForm"
      :model="productForm"
      :rules="rules"
      label-width="100px"
      label-position="top"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="商品名称" prop="name">
            <el-input
              v-model="productForm.name"
              placeholder="请输入商品名称"
              maxlength="100"
              show-word-limit
            />
          </el-form-item>

          <el-form-item label="商品分类" prop="categoryId">
            <el-cascader
              v-model="productForm.categoryId"
              :options="categories"
              :props="{ label: 'name', value: 'id', checkStrictly: true }"
              placeholder="请选择商品分类"
              :clearable="true"
            />
          </el-form-item>

          <el-form-item label="商品价格" prop="price">
            <el-input-number
              v-model="productForm.price"
              :min="0"
              :precision="2"
              :step="0.01"
              placeholder="请输入商品价格"
            />
          </el-form-item>

          <el-form-item label="库存数量" prop="stock">
            <el-input-number
              v-model="productForm.stock"
              :min="0"
              :step="1"
              placeholder="请输入库存数量"
            />
          </el-form-item>

          <el-form-item label="商品状态" prop="status">
            <el-radio-group v-model="productForm.status">
              <el-radio :label="1">上架</el-radio>
              <el-radio :label="0">下架</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="销售价" prop="salePrice">
            <el-input-number
              v-model="productForm.salePrice"
              :min="0"
              :precision="2"
              :step="0.01"
              placeholder="请输入销售价"
            />
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="商品主图">
            <el-upload
              v-model="productForm.mainImage"
              action="/api/upload/image"
              :show-file-list="false"
              :on-success="handleImageUploadSuccess"
              :before-upload="beforeImageUpload"
            >
              <img v-if="productForm.mainImage" :src="productForm.mainImage" class="preview-image">
              <div v-else class="upload-placeholder">
                <i class="el-icon-plus"></i>
                <div>点击上传主图</div>
              </div>
            </el-upload>
          </el-form-item>

          <el-form-item label="商品描述">
            <el-input
              v-model="productForm.description"
              type="textarea"
              placeholder="请输入商品描述"
              :rows="4"
            />
          </el-form-item>

          <el-form-item label="商品详情" prop="detail">
            <el-input
              v-model="productForm.detail"
              type="textarea"
              placeholder="请输入商品详情"
              :rows="6"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="商品标签" prop="tags">
        <el-select
          v-model="productForm.tags"
          multiple
          collapse-tags
          placeholder="请选择商品标签"
          style="width: 100%"
        >
          <el-option
            v-for="tag in availableTags"
            :key="tag"
            :label="tag"
            :value="tag"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="商品属性">
        <div v-for="(attr, index) in productForm.attributes" :key="index" class="attribute-item">
          <el-row :gutter="10" align="middle">
            <el-col :span="8">
              <el-input
                v-model="attr.name"
                placeholder="属性名称"
                maxlength="50"
              />
            </el-col>
            <el-col :span="14">
              <el-input
                v-model="attr.value"
                placeholder="属性值"
                maxlength="100"
              />
            </el-col>
            <el-col :span="2">
              <el-button
                type="danger"
                icon="el-icon-delete"
                circle
                size="mini"
                @click="removeAttribute(index)"
              />
            </el-col>
          </el-row>
        </div>
        <el-button type="primary" plain @click="addAttribute">添加属性</el-button>
      </el-form-item>
    </el-form>

    <div slot="footer" class="dialog-footer">
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" @click="handleSubmit">保存</el-button>
    </div>
  </el-dialog>
</template>

<script>
export default {
  name: 'ProductDetailDialog',
  props: {
    visible: {
      type: Boolean,
      default: false
    },
    product: {
      type: Object,
      default: null
    },
    mode: {
      type: String,
      default: 'create', // create 或 edit
      validator: (value) => ['create', 'edit'].includes(value)
    },
    categories: {
      type: Array,
      default: () => []
    }
  },
  data() {
    return {
      dialogVisible: this.visible,
      availableTags: ['热销', '新品', '限时', '推荐', '特惠'],
      productForm: {
        id: null,
        name: '',
        categoryId: null,
        price: 0,
        stock: 0,
        status: 1,
        salePrice: 0,
        mainImage: '',
        description: '',
        detail: '',
        tags: [],
        attributes: []
      },
      rules: {
        name: [
          { required: true, message: '请输入商品名称', trigger: 'blur' }
        ],
        categoryId: [
          { required: true, message: '请选择商品分类', trigger: 'change' }
        ],
        price: [
          { required: true, message: '请输入商品价格', trigger: 'blur' },
          { type: 'number', min: 0, message: '价格不能为负数', trigger: 'blur' }
        ],
        stock: [
          { required: true, message: '请输入库存数量', trigger: 'blur' },
          { type: 'number', min: 0, message: '库存不能为负数', trigger: 'blur' }
        ]
      }
    }
  },
  computed: {
    dialogTitle() {
      return this.mode === 'create' ? '新增商品' : '编辑商品'
    }
  },
  watch: {
    visible(val) {
      this.dialogVisible = val
      if (val) {
        this.initForm()
      }
    },
    product() {
      if (this.dialogVisible && this.mode === 'edit') {
        this.initForm()
      }
    },
    dialogVisible(val) {
      this.$emit('update:visible', val)
    }
  },
  methods: {
    initForm() {
      if (this.mode === 'create') {
        // 重置表单
        this.$refs.productForm?.resetFields()
        this.productForm = {
          id: null,
          name: '',
          categoryId: null,
          price: 0,
          stock: 0,
          status: 1,
          salePrice: 0,
          mainImage: '',
          description: '',
          detail: '',
          tags: [],
          attributes: []
        }
      } else if (this.mode === 'edit' && this.product) {
        // 填充表单数据
        this.productForm = {
          ...this.product,
          attributes: Array.isArray(this.product.attributes) ? [...this.product.attributes] : []
        }
      }
    },
    handleClose() {
      this.$emit('close')
      this.dialogVisible = false
      if (this.$refs.productForm) {
        this.$refs.productForm.resetFields()
      }
    },
    async handleSubmit() {
      this.$refs.productForm.validate(async (valid) => {
        if (valid) {
          try {
            // 提交前的处理
            const submitData = {
              ...this.productForm
            }
            
            this.$emit('submit', submitData)
          } catch (error) {
            this.$message.error('保存失败：' + (error.message || '未知错误'))
          }
        }
      })
    },
    handleImageUploadSuccess(res) {
      if (res.code === 200 && res.data?.url) {
        this.productForm.mainImage = res.data.url
      } else {
        this.$message.error('图片上传失败')
      }
    },
    beforeImageUpload(file) {
      const isJPG = file.type === 'image/jpeg' || file.type === 'image/png'
      const isLt2M = file.size / 1024 / 1024 < 2

      if (!isJPG) {
        this.$message.error('只支持JPG/PNG格式的图片')
      }
      if (!isLt2M) {
        this.$message.error('图片大小不能超过2MB')
      }
      return isJPG && isLt2M
    },
    addAttribute() {
      this.productForm.attributes.push({
        name: '',
        value: ''
      })
    },
    removeAttribute(index) {
      this.productForm.attributes.splice(index, 1)
    }
  }
}
</script>

<style scoped>
.preview-image {
  width: 100%;
  max-height: 200px;
  object-fit: contain;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.preview-image:hover {
  transform: scale(1.02);
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.upload-placeholder {
  height: 200px;
  border: 1px dashed #dcdfe6;
  border-radius: 4px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #909399;
  transition: all 0.3s ease;
}

.upload-placeholder:hover {
  border-color: #409EFF;
  color: #409EFF;
}

.upload-placeholder i {
  font-size: 32px;
  margin-bottom: 8px;
}

.attribute-item {
  margin-bottom: 12px;
  padding: 12px;
  background-color: #f5f7fa;
  border-radius: 4px;
  transition: all 0.3s ease;
}

.attribute-item:hover {
  background-color: #ecf5ff;
}

.attribute-item .el-input {
  margin-bottom: 0;
}

.dialog-footer {
  text-align: right;
}
</style>