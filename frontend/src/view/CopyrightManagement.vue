<template>
  <div class="copyright-management">
    <div class="page-header">
      <h1 class="page-title">版权管理</h1>
      <div class="header-line"></div>
    </div>
    <div class="content">
      <el-card>
        <template slot="header">
          <div class="card-header">
            <span>音乐人签约管理</span>
            <el-button type="primary" @click="handleAdd">添加签约</el-button>
          </div>
        </template>
        
        <el-table :data="contractList" style="width: 100%" v-loading="loading">
          <el-table-column prop="id" label="ID" width="80"></el-table-column>
          <el-table-column prop="musicianName" label="音乐人名称"></el-table-column>
          <el-table-column prop="partner" label="合作方"></el-table-column>
          <el-table-column prop="startDate" label="签约开始日期"></el-table-column>
          <el-table-column prop="endDate" label="签约结束日期"></el-table-column>
          <el-table-column prop="fee" label="签约费用">
            <template slot-scope="scope">
              {{ scope.row.fee | currency }}
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态">
            <template slot-scope="scope">
              <el-tag :type="scope.row.status === 'active' ? 'success' : scope.row.status === 'expired' ? 'warning' : 'danger'">
                {{ scope.row.status === 'active' ? '有效' : scope.row.status === 'expired' ? '已过期' : '未生效' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150">
            <template slot-scope="scope">
              <el-button size="small" @click="handleEdit(scope.row)">编辑</el-button>
              <el-button size="small" type="danger" @click="handleDelete(scope.row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        
        <div class="pagination" v-if="total > 0">
          <el-pagination
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
            :current-page="currentPage"
            :page-sizes="[10, 20, 50, 100]"
            :page-size="pageSize"
            layout="total, sizes, prev, pager, next, jumper"
            :total="total"
          ></el-pagination>
        </div>
      </el-card>
    </div>
    
    <!-- 编辑对话框 -->
    <el-dialog
      :title="dialogTitle"
      :visible.sync="dialogVisible"
      width="500px"
      @close="resetForm"
    >
      <el-form :model="form" :rules="rules" ref="form" label-width="120px">
        <el-form-item label="音乐人" prop="musicianId">
          <el-select v-model="form.musicianId" placeholder="请选择音乐人" filterable>
            <el-option
              v-for="item in musicianOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="合作方" prop="partner">
          <el-input v-model="form.partner"></el-input>
        </el-form-item>
        <el-form-item label="签约开始日期" prop="startDate">
          <el-date-picker
            v-model="form.startDate"
            type="date"
            placeholder="选择日期"
            style="width: 100%"
            value-format="yyyy-MM-dd"
          ></el-date-picker>
        </el-form-item>
        <el-form-item label="签约结束日期" prop="endDate">
          <el-date-picker
            v-model="form.endDate"
            type="date"
            placeholder="选择日期"
            style="width: 100%"
            value-format="yyyy-MM-dd"
          ></el-date-picker>
        </el-form-item>
        <el-form-item label="签约费用" prop="fee">
          <el-input v-model="form.fee" type="number" placeholder="请输入费用"></el-input>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio label="active">有效</el-radio>
            <el-radio label="expired">已过期</el-radio>
            <el-radio label="inactive">未生效</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'CopyrightManagement',
  data() {
    return {
      contractList: [],
      total: 0,
      currentPage: 1,
      pageSize: 10,
      loading: false,
      submitting: false,
      dialogVisible: false,
      dialogTitle: '',
      musicianOptions: [],
      form: {
        id: '',
        musicianId: '',
        partner: '',
        startDate: '',
        endDate: '',
        fee: '',
        status: 'active'
      },
      rules: {
        musicianId: [
          { required: true, message: '请选择音乐人', trigger: 'change' }
        ],
        partner: [
          { required: true, message: '请输入合作方', trigger: 'blur' }
        ],
        startDate: [
          { required: true, message: '请选择签约开始日期', trigger: 'change' }
        ],
        endDate: [
          { required: true, message: '请选择签约结束日期', trigger: 'change' }
        ],
        fee: [
          { required: true, message: '请输入签约费用', trigger: 'blur' },
          { pattern: /^\d+(\.\d{1,2})?$/, message: '请输入有效的金额（最多两位小数）', trigger: 'blur' }
        ]
      }
    };
  },
  filters: {
    currency(value) {
      if (!value && value !== 0) return '¥0.00';
      return '¥' + parseFloat(value).toFixed(2);
    }
  },
  mounted() {
    this.fetchContractList();
    this.fetchMusicianOptions();
  },
  methods: {
    async fetchContractList() {
      this.loading = true;
      try {
        const params = new URLSearchParams({
          page: this.currentPage,
          size: this.pageSize
        });
        const response = await fetch(`/api/contract/list?${params.toString()}`);
        const result = await response.json();
        if (result.success) {
          this.contractList = result.data;
          this.total = result.total;
        } else {
          this.$message.error(result.message || '获取签约列表失败');
        }
      } catch (error) {
        this.$message.error('网络错误，请稍后重试');
        console.error(error);
      } finally {
        this.loading = false;
      }
    },

    async fetchMusicianOptions() {
      try {
        const response = await fetch('/api/musician/simple');
        const result = await response.json();
        if (result.success) {
          this.musicianOptions = result.data;
        }
      } catch (error) {
        console.error('获取音乐人列表失败', error);
      }
    },

    handleAdd() {
      this.dialogTitle = '添加签约';
      this.form = {
        id: '',
        musicianId: '',
        partner: '',
        startDate: '',
        endDate: '',
        fee: '',
        status: 'active'
      };
      this.dialogVisible = true;
      this.$nextTick(() => {
        this.$refs.form?.clearValidate();
      });
    },

    handleEdit(row) {
      this.dialogTitle = '编辑签约';
      this.form = { ...row };
      this.dialogVisible = true;
      this.$nextTick(() => {
        this.$refs.form?.clearValidate();
      });
    },

    handleDelete(id) {
      this.$confirm('确定要删除这条签约信息吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          const response = await fetch(`/api/contract/delete/${id}`, {
            method: 'DELETE'
          });
          const result = await response.json();
          if (result.success) {
            this.$message.success('删除成功');
            this.fetchContractList();
          } else {
            this.$message.error(result.message || '删除失败');
          }
        } catch (error) {
          this.$message.error('删除失败，请稍后重试');
        }
      }).catch(() => {});
    },

    handleSubmit() {
      this.$refs.form.validate(async (valid) => {
        if (valid) {
          this.submitting = true;
          try {
            let url, method;
            if (this.form.id) {
              url = '/api/contract/update';
              method = 'PUT';
            } else {
              url = '/api/contract/add';
              method = 'POST';
            }
            const response = await fetch(url, {
              method,
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify(this.form)
            });
            const result = await response.json();
            if (result.success) {
              this.$message.success(this.form.id ? '更新成功' : '添加成功');
              this.dialogVisible = false;
              this.fetchContractList();
            } else {
              this.$message.error(result.message || '操作失败');
            }
          } catch (error) {
            this.$message.error('操作失败，请稍后重试');
          } finally {
            this.submitting = false;
          }
        }
      });
    },

    handleSizeChange(size) {
      this.pageSize = size;
      this.currentPage = 1;
      this.fetchContractList();
    },

    handleCurrentChange(current) {
      this.currentPage = current;
      this.fetchContractList();
    },

    resetForm() {
      this.$refs.form?.resetFields();
    }
  }
};
</script>

<style scoped>
.copyright-management {
  padding: 20px;
}

.page-header {
  margin-bottom: 30px;
}

.page-title {
  font-size: 24px;
  font-weight: 600;
  color: #333;
  margin: 0 0 10px 0;
  display: flex;
  align-items: center;
}

.header-line {
  height: 3px;
  width: 80px;
  background: linear-gradient(90deg, #409EFF, #67C23A);
  border-radius: 3px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>