<template>
  <div class="admin-management">
    <el-card class="card-wrapper" shadow="hover">
      <div slot="header" class="card-header">
        <span>管理员管理</span>
        <el-button type="primary" icon="el-icon-plus" @click="showAddDialog">添加管理员</el-button>
      </div>
      
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="管理员账号">
          <el-input v-model="searchForm.username" placeholder="请输入管理员账号" @keyup.enter="search"></el-input>
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="searchForm.email" placeholder="请输入邮箱" @keyup.enter="search"></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table 
        :data="adminList" 
        stripe 
        style="width: 100%" 
        :row-style="{height: '60px'}"
        v-loading="loading"
      >
        <el-table-column prop="id" label="ID" width="80" align="center"></el-table-column>
        <el-table-column prop="username" label="管理员账号" width="200"></el-table-column>
        <el-table-column prop="email" label="邮箱" width="250"></el-table-column>
        <el-table-column prop="password" label="密码" width="180">
          <template slot-scope="scope">
            {{ scope.row.password ? '******' : '未设置' }}
          </template>
        </el-table-column>
        <el-table-column prop="userType" label="用户类型" width="120" align="center">
          <template>
            <el-tag type="danger">管理员</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right" align="center">
          <template slot-scope="scope">
            <el-button type="primary" size="small" class="mr-2" @click="showEditDialog(scope.row)">编辑</el-button>
            <el-button type="info" size="small" class="mr-2" @click="showSendEmailDialog(scope.row)">发送通知</el-button>
            <el-button 
              type="danger" 
              size="small" 
              @click="handleDelete(scope.row.id)" 
              :disabled="scope.row.id === currentAdminId"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          :page-size.sync="pageSize"
          :current-page.sync="currentPage"
          :page-sizes="[5, 10, 20, 50]"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        ></el-pagination>
      </div>
    </el-card>

    <!-- 添加/编辑管理员对话框 -->
    <el-dialog
      :title="dialogTitle"
      :visible.sync="dialogVisible"
      width="500px"
      :close-on-click-modal="false"
      @closed="handleDialogClosed"
    >
      <el-form :model="formData" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="管理员账号" prop="username">
          <el-input v-model="formData.username" placeholder="请输入管理员账号" :disabled="isEdit"></el-input>
        </el-form-item>
        <el-form-item label="密码" prop="password" v-if="!isEdit">
          <el-input 
            v-model="formData.password" 
            type="password" 
            placeholder="请输入密码（至少6位）"
            show-password
          ></el-input>
        </el-form-item>
        <el-form-item label="密码" v-if="isEdit">
          <el-input 
            v-model="formData.password" 
            type="password" 
            placeholder="请输入新密码，留空则不修改"
            show-password
          ></el-input>
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="formData.email" placeholder="请输入邮箱"></el-input>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">{{ isEdit ? '保存' : '注册并发送邮箱' }}</el-button>
      </div>
    </el-dialog>

    <!-- 发送邮箱通知对话框 -->
    <el-dialog
      title="发送邮箱通知"
      :visible.sync="emailDialogVisible"
      width="500px"
      :close-on-click-modal="false"
      @closed="handleEmailDialogClosed"
    >
      <el-form :model="emailForm" :rules="emailRules" ref="emailFormRef" label-width="100px">
        <el-form-item label="接收邮箱">
          <el-input v-model="emailForm.email" disabled></el-input>
        </el-form-item>
        <el-form-item label="通知主题" prop="subject">
          <el-input v-model="emailForm.subject" placeholder="请输入通知主题"></el-input>
        </el-form-item>
        <el-form-item label="通知内容" prop="content">
          <el-input v-model="emailForm.content" type="textarea" :rows="4" placeholder="请输入通知内容"></el-input>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="emailDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="sendEmail" :loading="sendingEmail">发送</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'AdminManagement',
  data() {
    return {
      // 搜索表单
      searchForm: {
        username: '',
        email: ''
      },
      // 管理员列表数据
      adminList: [],
      // 分页信息
      currentPage: 1,
      pageSize: 10,
      total: 0,
      loading: false,
      // 对话框相关
      dialogVisible: false,
      dialogTitle: '添加管理员',
      isEdit: false,
      submitting: false,
      // 表单数据
      formData: {
        id: '',
        username: '',
        password: '',
        email: ''
      },
      // 表单验证规则
      rules: {
        username: [
          { required: true, message: '请输入管理员账号', trigger: 'blur' },
          { min: 3, max: 20, message: '账号长度在 3 到 20 个字符', trigger: 'blur' }
        ],
        password: [
          { 
            required: true, 
            validator: (rule, value, callback) => {
              if (this.isEdit) {
                // 编辑时密码可以为空（表示不修改）
                callback();
              } else if (!value || value.trim() === '') {
                callback(new Error('请输入密码'));
              } else if (value.length < 6) {
                callback(new Error('密码长度至少为 6 个字符'));
              } else {
                callback();
              }
            },
            trigger: 'blur'
          }
        ],
        email: [
          { required: true, message: '请输入邮箱', trigger: 'blur' },
          { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
        ]
      },
      // 邮箱通知相关
      emailDialogVisible: false,
      sendingEmail: false,
      emailForm: {
        email: '',
        subject: '',
        content: ''
      },
      emailRules: {
        subject: [
          { required: true, message: '请输入通知主题', trigger: 'blur' }
        ],
        content: [
          { required: true, message: '请输入通知内容', trigger: 'blur' }
        ]
      },
      // 当前登录管理员ID
      currentAdminId: ''
    };
  },
  created() {
    this.getCurrentAdminInfo();
    this.fetchAdminList();
  },
  methods: {
    // 获取当前登录管理员信息
    getCurrentAdminInfo() {
      try {
        const adminInfo = JSON.parse(localStorage.getItem('admin'));
        if (adminInfo && adminInfo.id) {
          this.currentAdminId = adminInfo.id;
        }
      } catch (error) {
        console.error('获取当前管理员信息失败:', error);
      }
    },
    // 获取管理员列表
    fetchAdminList() {
      this.loading = true;
      
      // 构建API URL（注意后端页码从0开始）
      let url = `/api/users/admins/page?page=${this.currentPage - 1}&size=${this.pageSize}`;
      
      // 添加搜索条件
      const searchParams = [];
      if (this.searchForm.username) {
        searchParams.push(`searchKeyword=${encodeURIComponent(this.searchForm.username)}`);
      }
      if (this.searchForm.email) {
        // 如果有邮箱搜索，需要特殊处理，因为后端接口只支持一个搜索字段
        // 我们可以将邮箱合并到搜索关键词中
        if (searchParams.length > 0) {
          // 如果已经有搜索关键词，我们可以通过后端逻辑处理多个条件
          // 这里我们简单地将两个条件合并
          searchParams[0] = `searchKeyword=${encodeURIComponent(this.searchForm.username + ' ' + this.searchForm.email)}`;
        } else {
          searchParams.push(`searchKeyword=${encodeURIComponent(this.searchForm.email)}`);
        }
      }
      
      if (searchParams.length > 0) {
        url += `&${searchParams.join('&')}`;
      }
      
      this.$axios.get(url)
        .then(response => {
          const data = response.data;
          console.log('后端返回的管理员数据:', data.content); // 添加调试信息
          // 适配后端 PageResult 格式
          this.adminList = data.content || [];
          this.total = data.totalElements || 0;
          // 后端页码从0开始，转换为前端1开始
          this.currentPage = (data.number !== undefined) ? data.number + 1 : this.currentPage;
          this.loading = false;
        })
        .catch(error => {
          console.error('获取管理员列表失败:', error);
          this.$message.error('获取管理员列表失败');
          this.loading = false;
        });
    },
    // 查询
    search() {
      this.currentPage = 1;
      this.fetchAdminList();
    },
    // 重置
    reset() {
      this.searchForm = {
        username: '',
        email: ''
      };
      this.currentPage = 1;
      this.fetchAdminList();
    },
    // 显示添加对话框
    showAddDialog() {
      this.dialogTitle = '添加管理员';
      this.isEdit = false;
      this.formData = {
        id: '',
        username: '',
        password: '',
        email: ''
      };
      
      // 重置表单验证
      if (this.$refs.formRef) {
        this.$refs.formRef.clearValidate();
      }
      
      this.dialogVisible = true;
    },
    // 显示编辑对话框
    showEditDialog(row) {
      this.dialogTitle = '编辑管理员';
      this.isEdit = true;
      this.formData = {
        id: row.id,
        username: row.username,
        password: '',
        email: row.email
      };
      
      // 重置表单验证
      if (this.$refs.formRef) {
        this.$refs.formRef.clearValidate();
      }
      
      this.dialogVisible = true;
    },
    // 添加管理员
    addAdmin() {
      this.submitting = true;
      
      const adminData = {
        username: this.formData.username,
        email: this.formData.email,
        password: this.formData.password
        // 管理员注册不需要验证码
      };
      
      // 使用管理员注册专用接口
      this.$axios.post('/api/users/registerAdmin', adminData, { timeout: 30000 })
        .then(() => {
          this.$message.success('添加管理员成功');
          this.dialogVisible = false;
          this.fetchAdminList();
          this.submitting = false;
        })
        .catch(error => {
          console.error('添加管理员失败:', error);
          const errorMsg = error.response?.data || '添加管理员失败，请检查账号是否已存在';
          this.$message.error(errorMsg);
          this.submitting = false;
        });
    },
    // 更新管理员
    updateAdmin() {
      this.submitting = true;
      
      const updateData = {
        userId: this.formData.id,
        username: this.formData.username,
        email: this.formData.email,
        userType: 'admin'
      };
      
      // 如果有密码，添加密码字段
      if (this.formData.password && this.formData.password.trim() !== '') {
        updateData.password = this.formData.password;
      }
      
      // 使用现有的用户更新接口
      this.$axios.post('/api/users/updateProfile', updateData)
        .then(() => {
          this.$message.success('管理员信息更新成功');
          this.dialogVisible = false;
          this.fetchAdminList();
          this.submitting = false;
        })
        .catch(error => {
          console.error('更新管理员失败:', error);
          const errorMsg = error.response?.data || '更新管理员失败';
          this.$message.error(errorMsg);
          this.submitting = false;
        });
    },
    // 提交表单
    submitForm() {
      this.$refs.formRef.validate((valid) => {
        if (valid) {
          if (this.isEdit) {
            this.updateAdmin();
          } else {
            this.addAdmin();
          }
        } else {
          return false;
        }
      });
    },
    // 显示发送邮箱通知对话框
    showSendEmailDialog(row) {
      this.emailForm = {
        email: row.email,
        subject: '',
        content: ''
      };
      
      // 重置表单验证
      if (this.$refs.emailFormRef) {
        this.$refs.emailFormRef.clearValidate();
      }
      
      this.emailDialogVisible = true;
    },
    // 发送邮箱通知
    sendEmail() {
      this.$refs.emailFormRef.validate((valid) => {
        if (valid) {
          this.sendingEmail = true;
          
          const notificationData = {
            email: this.emailForm.email,
            subject: this.emailForm.subject,
            content: this.emailForm.content
          };
          
          this.$axios.post('/api/users/send-notification', notificationData, { timeout: 30000 })
            .then(() => {
              this.$message.success('通知发送成功');
              this.emailDialogVisible = false;
              this.sendingEmail = false;
            })
            .catch(error => {
              console.error('发送通知失败:', error);
              if (error.code === 'ECONNABORTED') {
                this.$message.error('发送通知请求超时，请检查网络连接');
              } else {
                this.$message.error(error.response?.data || '发送通知失败，请稍后重试');
              }
              this.sendingEmail = false;
            });
        } else {
          return false;
        }
      });
    },
    // 删除管理员
    handleDelete(id) {
      // 不能删除自己
      if (id === this.currentAdminId) {
        this.$message.warning('不能删除当前登录的管理员');
        return;
      }
      
      this.$confirm('确定要删除该管理员吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.$axios.delete(`/api/users/${id}`)
          .then(() => {
            this.$message.success('删除成功');
            this.fetchAdminList();
          })
          .catch(error => {
            console.error('删除失败:', error);
            this.$message.error('删除失败');
          });
      }).catch(() => {
        this.$message.info('已取消删除');
      });
    },
    // 分页大小改变
    handleSizeChange(size) {
      this.pageSize = size;
      this.currentPage = 1;
      this.fetchAdminList();
    },
    // 当前页改变
    handleCurrentChange(current) {
      this.currentPage = current;
      this.fetchAdminList();
    },
    // 格式化日期时间
    formatDateTime(dateTime) {
      if (!dateTime) return '-';
      try {
        return new Date(dateTime).toLocaleString('zh-CN');
      } catch (error) {
        console.error('格式化日期时间失败:', error, dateTime);
        return '-';
      }
    },
    // 对话框关闭后的处理
    handleDialogClosed() {
      if (this.$refs.formRef) {
        this.$refs.formRef.clearValidate();
      }
    },
    // 邮箱对话框关闭后的处理
    handleEmailDialogClosed() {
      if (this.$refs.emailFormRef) {
        this.$refs.emailFormRef.clearValidate();
      }
    }
  }
};
</script>

<style scoped>
.admin-management {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: calc(100vh - 120px);
}

.card-wrapper {
  margin-bottom: 20px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 20px;
  background-color: #fafafa;
  border-bottom: 1px solid #ebeef5;
}

.card-header span {
  font-size: 18px;
  font-weight: bold;
  color: #303133;
}

.search-form {
  margin: 20px;
  padding: 15px;
  background-color: #fafafa;
  border-radius: 4px;
  border: 1px solid #ebeef5;
}

.search-form .el-form-item {
  margin-bottom: 0;
  margin-right: 15px;
}

.pagination-container {
  margin: 20px;
  display: flex;
  justify-content: flex-end;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  padding: 10px 20px 20px;
}

.dialog-footer .el-button {
  margin-left: 10px;
}

/* 表格样式优化 */
.el-table {
  font-size: 14px;
}

.el-table th {
  background-color: #f5f7fa;
  font-weight: bold;
  color: #303133;
  padding: 12px 0;
}

.el-table td {
  padding: 12px 0;
}

/* 按钮样式优化 */
.el-button {
  border-radius: 4px;
  font-size: 12px;
  padding: 8px 12px;
}

.mr-2 {
  margin-right: 8px;
}

/* 输入框样式 */
.el-input {
  width: 100%;
}

/* 表单样式 */
.el-form {
  padding: 10px 0;
}

.el-form-item {
  margin-bottom: 20px;
}

/* 对话框样式 */
.el-dialog {
  border-radius: 4px;
  overflow: hidden;
}

.el-dialog__header {
  padding: 15px 20px;
  background-color: #fafafa;
  border-bottom: 1px solid #ebeef5;
}

.el-dialog__title {
  font-size: 16px;
  font-weight: bold;
  color: #303133;
}

.el-dialog__body {
  padding: 20px;
}

/* 加载状态 */
.v-loading {
  position: relative;
}

/* 标签样式 */
.el-tag {
  font-size: 12px;
}
</style>