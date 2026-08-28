<template>
  <div class="user-management">
    <div class="page-header">
      <h2>用户管理</h2>
      <el-button type="primary" icon="el-icon-plus" @click="showAddDialog">添加用户</el-button>
    </div>

    <div class="search-bar">
      <el-input
        v-model="searchKeyword"
        placeholder="搜索用户名、邮箱或手机号"
        style="width: 300px;"
        prefix-icon="el-icon-search"
        @keyup.enter="searchUsers"
      ></el-input>
      <el-button type="primary" @click="searchUsers">搜索</el-button>
      <el-button @click="resetSearch">重置</el-button>
      
      <el-select v-model="filterUserType" placeholder="按类型筛选" style="margin-left: 10px; width: 120px;">
        <el-option label="全部用户" value=""></el-option>
        <el-option label="普通用户" value="user"></el-option>
        <el-option label="音乐人" value="musician"></el-option>
        <el-option label="商家" value="merchant"></el-option>
      </el-select>
      
      <el-select v-model="filterApplyStatus" placeholder="按状态筛选" style="margin-left: 10px; width: 120px;">
        <el-option label="全部状态" value=""></el-option>
        <el-option label="待审核" value="pending"></el-option>
        <el-option label="已通过" value="approved"></el-option>
        <el-option label="已拒绝" value="rejected"></el-option>
        <el-option label="无需审核" value="not_needed"></el-option>
      </el-select>
    </div>

    <el-table 
      :data="userList" 
      style="width: 100%" 
      border 
      :row-style="{height: '60px'}"
      v-loading="loading"
      @sort-change="handleSortChange"
    >
      <el-table-column type="index" label="序号" width="60" align="center"></el-table-column>
      <el-table-column label="头像" width="80" align="center">
        <template slot-scope="scope">
          <el-avatar size="40" :src="scope.row.avatar || scope.row.avatarUrl">
            {{ scope.row.username.charAt(0).toUpperCase() }}
          </el-avatar>
        </template>
      </el-table-column>
      <el-table-column prop="username" label="用户名" width="120" sortable="custom"></el-table-column>
      <el-table-column prop="email" label="邮箱" width="180" sortable="custom"></el-table-column>
      <el-table-column label="密码" width="150">
        <template slot-scope="scope">
          {{ scope.row.password ? '******' : '未设置' }}
        </template>
      </el-table-column>
      <el-table-column prop="phoneNumber" label="手机号" width="130">
        <template slot-scope="scope">
          {{ scope.row.phoneNumber || '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="userType" label="用户类型" width="120">
        <template slot-scope="scope">
          <el-tag :type="getUserTypeTagType(scope.row.userType)" size="small">
            {{ getUserTypeLabel(scope.row.userType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="typeApplyStatus" label="申请状态" width="120">
        <template slot-scope="scope">
          <el-tag :type="getApplyStatusTagType(scope.row.typeApplyStatus)" size="small">
            {{ getApplyStatusLabel(scope.row.typeApplyStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <!-- ====== 新增：封禁状态列 ====== -->
      <el-table-column label="封禁状态" width="150" align="center">
        <template slot-scope="scope">
          <div v-if="scope.row.isBanned">
            <el-tag type="danger" size="small">已封禁</el-tag>
            <div v-if="scope.row.bannedUntil" style="font-size: 12px; margin-top: 4px;">
              解封时间：{{ formatDateTime(scope.row.bannedUntil) }}
            </div>
            <div v-else style="font-size: 12px; color: #999; margin-top: 4px;">
              永久封禁
            </div>
            <el-tooltip v-if="scope.row.banReason" :content="scope.row.banReason" placement="top">
              <i class="el-icon-info" style="color: #909399; margin-left: 4px;"></i>
            </el-tooltip>
          </div>
          <el-tag v-else type="success" size="small">正常</el-tag>
        </template>
      </el-table-column>
      <!-- ====== 新增结束 ====== -->
      <el-table-column label="申请时间" width="180" sortable="custom" prop="typeApplyTime">
        <template slot-scope="scope">
          {{ formatDateTime(scope.row.typeApplyTime) }}
        </template>
      </el-table-column>

      <el-table-column label="操作" width="350" align="center">
        <template slot-scope="scope">
          <div class="action-buttons">
            <el-button 
              size="mini" 
              type="primary" 
              class="btn-margin" 
              @click="showEditDialog(scope.row)"
              :disabled="scope.row.userType === 'admin'"
            >
              编辑
            </el-button>
            <el-button 
              size="mini" 
              type="danger" 
              class="btn-margin" 
              @click="deleteUser(scope.row.id)"
              :disabled="scope.row.userType === 'admin'"
            >
              删除
            </el-button>
            <el-button 
              size="mini" 
              type="info" 
              class="btn-margin" 
              @click="showResetPasswordDialog(scope.row)"
              :disabled="scope.row.userType === 'admin'"
            >
              重置密码
            </el-button>
            <el-button 
              v-if="showApproveButton(scope.row)" 
              size="mini" 
              type="success" 
              class="btn-margin" 
              @click="showApproveDialog(scope.row)"
            >
              审核
            </el-button>

            <el-button 
              v-if="showSetUserTypeButton(scope.row)"
              size="mini" 
              type="info" 
              class="btn-margin" 
              @click="showSetUserTypeDialog(scope.row)"
            >
              设置类型
            </el-button>
            <!-- ====== 新增：封禁/解封按钮 ====== -->
            <el-button
              v-if="!scope.row.isBanned && scope.row.userType !== 'admin'"
              size="mini"
              type="danger"
              plain
              class="btn-margin"
              @click="showBanDialog(scope.row)"
            >
              封禁
            </el-button>
            <el-button
              v-if="scope.row.isBanned"
              size="mini"
              type="success"
              plain
              class="btn-margin"
              @click="unbanUser(scope.row)"
              :loading="scope.row.unbanLoading"
            >
              解封
            </el-button>
            <!-- ====== 新增结束 ====== -->
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 编辑用户对话框 -->
    <el-dialog
      title="编辑用户"
      :visible.sync="editDialogVisible"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form :model="editForm" label-width="100px" :rules="editRules" ref="editFormRef">
        <el-form-item label="用户ID">
          <el-input v-model="editForm.id" disabled></el-input>
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="editForm.username" placeholder="请输入用户名"></el-input>
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="editForm.email" placeholder="请输入邮箱"></el-input>
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="editForm.phoneNumber" placeholder="请输入手机号"></el-input>
        </el-form-item>
        <el-form-item label="用户类型">
          <el-select v-model="editForm.userType" placeholder="请选择用户类型" style="width: 100%;">
            <el-option label="普通用户" value="user"></el-option>
            <el-option label="音乐人" value="musician"></el-option>
            <el-option label="商家" value="merchant"></el-option>
            <el-option label="官方商家" value="official_merchant"></el-option>
            <el-option label="管理员" value="admin"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="申请状态" v-if="editForm.userType === 'musician' || editForm.userType === 'merchant'">
          <el-select v-model="editForm.typeApplyStatus" placeholder="请选择申请状态" style="width: 100%;">
            <el-option label="待审核" value="pending"></el-option>
            <el-option label="已通过" value="approved"></el-option>
            <el-option label="已拒绝" value="rejected"></el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="updateUser" :loading="updating">保存修改</el-button>
      </span>
    </el-dialog>

    <!-- 审核对话框 -->
    <el-dialog
      title="审核用户申请"
      :visible.sync="approveDialogVisible"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form :model="approveForm" label-width="100px">
        <el-form-item label="用户名">
          <span class="form-value">{{ approveForm.username }}</span>
        </el-form-item>
        <el-form-item label="申请类型">
          <span class="form-value">{{ getUserTypeLabel(approveForm.currentUserType) }}</span>
        </el-form-item>
        <el-form-item label="申请时间">
          <span class="form-value">{{ formatDateTime(approveForm.typeApplyTime) }}</span>
        </el-form-item>
        <el-form-item label="审核结果" required>
          <el-radio-group v-model="approveForm.result">
            <el-radio label="approved">通过</el-radio>
            <el-radio label="rejected">拒绝</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见">
          <el-input
            v-model="approveForm.comment"
            type="textarea"
            :rows="4"
            placeholder="请输入审核意见（拒绝时建议说明原因）"
          ></el-input>
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="approveDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="approveUser" :loading="approving">提交审核</el-button>
      </span>
    </el-dialog>

    <!-- 添加用户对话框 -->
    <el-dialog
      title="添加用户"
      :visible.sync="addDialogVisible"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form :model="addForm" label-width="100px" :rules="addRules" ref="addFormRef">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="addForm.username" placeholder="请输入用户名"></el-input>
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="addForm.email" placeholder="请输入邮箱"></el-input>
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="addForm.password" type="password" placeholder="请输入密码" show-password></el-input>
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="addForm.phoneNumber" placeholder="请输入手机号"></el-input>
        </el-form-item>
        <el-form-item label="用户类型">
          <el-select v-model="addForm.userType" placeholder="请选择用户类型" style="width: 100%;">
            <el-option label="普通用户" value="user"></el-option>
            <el-option label="音乐人" value="musician"></el-option>
            <el-option label="商家" value="merchant"></el-option>
            <el-option label="官方商家" value="official_merchant"></el-option>
            <el-option label="管理员" value="admin"></el-option>
          </el-select>
        </el-form-item>
        <el-alert
          v-if="addForm.userType === 'musician' || addForm.userType === 'merchant'"
          title="注意"
          type="info"
          description="添加音乐人或商家用户需要管理员审核"
          show-icon
          :closable="false"
        ></el-alert>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="addDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="addUser" :loading="adding">添加</el-button>
      </span>
    </el-dialog>

    <!-- 设置用户类型对话框 -->
    <el-dialog
      title="设置用户类型"
      :visible.sync="setUserTypeDialogVisible"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form :model="setUserTypeForm" label-width="100px" ref="setUserTypeFormRef">
        <el-form-item label="用户名">
          <span class="form-value">{{ setUserTypeForm.username }}</span>
        </el-form-item>
        <el-form-item label="当前类型">
          <span class="form-value">{{ getUserTypeLabel(setUserTypeForm.currentUserType) }}</span>
        </el-form-item>
        <el-form-item label="目标类型" required>
          <el-select v-model="setUserTypeForm.targetUserType" placeholder="请选择目标用户类型" style="width: 100%;">
            <el-option label="普通用户" value="user"></el-option>
            <el-option label="音乐人" value="musician"></el-option>
            <el-option label="商家" value="merchant"></el-option>
            <el-option label="官方商家" value="official_merchant"></el-option>
            <el-option label="管理员" value="admin"></el-option>
          </el-select>
        </el-form-item>
        <el-alert
          v-if="setUserTypeForm.targetUserType === 'musician' || setUserTypeForm.targetUserType === 'merchant'"
          title="注意"
          type="warning"
          :description="`将用户类型设置为${getUserTypeLabel(setUserTypeForm.targetUserType)}后，用户需要重新登录才能生效`"
          show-icon
          :closable="false"
        ></el-alert>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="setUserTypeDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="setUserType" :loading="settingUserType">设置</el-button>
      </span>
    </el-dialog>

    <!-- ====== 新增：封禁用户对话框 ====== -->
    <el-dialog
      title="封禁用户"
      :visible.sync="banDialogVisible"
      width="500px"
      :close-on-click-modal="false"
      @close="resetBanForm"
    >
      <el-form :model="banForm" label-width="100px" ref="banFormRef" :rules="banRules">
        <el-form-item label="用户名">
          <span class="form-value">{{ banForm.username }}</span>
        </el-form-item>
        <el-form-item label="封禁原因" prop="reason" required>
          <el-input
            v-model="banForm.reason"
            type="textarea"
            :rows="3"
            placeholder="请输入封禁原因"
            maxlength="500"
            show-word-limit
          ></el-input>
        </el-form-item>
        <el-form-item label="封禁天数" prop="banDays">
          <el-input-number
            v-model="banForm.banDays"
            :min="0"
            :max="9999"
            :step="1"
            placeholder="留空或0表示永久封禁"
            style="width: 100%;"
          ></el-input-number>
          <span class="tip-text" style="color: #909399; font-size: 12px; margin-left: 8px;">
            不填或0表示永久封禁
          </span>
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="banDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="confirmBan" :loading="banning">确认封禁</el-button>
      </span>
    </el-dialog>
    <!-- ====== 新增结束 ====== -->
    
    <!-- 重置密码对话框 -->
    <el-dialog
      title="重置密码"
      :visible.sync="resetPasswordDialogVisible"
      width="400px"
      :close-on-click-modal="false"
    >
      <el-form :model="resetPasswordForm" label-width="100px">
        <el-form-item label="用户名">
          <span class="form-value">{{ resetPasswordForm.username }}</span>
        </el-form-item>
        <el-form-item label="新密码">
          <el-input 
            v-model="resetPasswordForm.newPassword" 
            type="password" 
            placeholder="请输入新密码" 
            show-password
          ></el-input>
        </el-form-item>
        <el-alert
          title="提示"
          type="info"
          description="如果不输入新密码，系统将自动生成默认密码：123456"
          show-icon
          :closable="false"
        ></el-alert>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="resetPasswordDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmResetPassword" :loading="resettingPassword">确认重置</el-button>
      </span>
    </el-dialog>

    <div class="pagination">
      <el-pagination
        :current-page="currentPage"
        :page-size="pageSize"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        :page-sizes="[5, 10, 20, 50]"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      ></el-pagination>
    </div>
  </div>
</template>

<script>
export default {
  name: 'UserManagement',
  data() {
    return {
      // 搜索相关
      searchKeyword: '',
      filterUserType: '',
      filterApplyStatus: '',
      sortField: '',
      sortOrder: '',
      
      // 分页相关
      currentPage: 1,
      pageSize: 10,
      total: 0,
      loading: false,
      
      // 对话框相关
      addDialogVisible: false,
      editDialogVisible: false,
      approveDialogVisible: false,
      setUserTypeDialogVisible: false,
      
      // 操作状态
      updating: false,
      adding: false,
      approving: false,
      settingUserType: false,
      
      // 用户列表
      userList: [],
      
      // 添加表单
      addForm: {
        username: '',
        email: '',
        password: '',
        phoneNumber: '',
        userType: 'user'
      },
      
      // 编辑表单
      editForm: {
        id: '',
        username: '',
        email: '',
        phoneNumber: '',
        userType: 'user',
        typeApplyStatus: ''
      },
      
      // 重置密码对话框
      resetPasswordDialogVisible: false,
      resetPasswordForm: {
        userId: null,
        username: '',
        newPassword: ''
      },
      resettingPassword: false,
      
      // 审核表单
      approveForm: {
        id: '',
        username: '',
        currentUserType: '',
        typeApplyTime: '',
        result: 'approved',
        comment: ''
      },
      
      // 设置用户类型表单
      setUserTypeForm: {
        id: '',
        username: '',
        currentUserType: '',
        targetUserType: ''
      },
      
      // 表单验证规则
      addRules: {
        username: [
          { required: true, message: '请输入用户名', trigger: 'blur' },
          { min: 3, max: 20, message: '用户名长度在 3 到 20 个字符', trigger: 'blur' }
        ],
        email: [
          { required: true, message: '请输入邮箱', trigger: 'blur' },
          { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
        ],
        password: [
          { required: true, message: '请输入密码', trigger: 'blur' },
          { min: 6, message: '密码长度至少 6 个字符', trigger: 'blur' }
        ]
      },
      
      editRules: {
        username: [
          { required: true, message: '请输入用户名', trigger: 'blur' },
          { min: 3, max: 20, message: '用户名长度在 3 到 20 个字符', trigger: 'blur' }
        ],
        email: [
          { required: true, message: '请输入邮箱', trigger: 'blur' },
          { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
        ]
      },

      // ====== 新增：封禁相关 ======
      banDialogVisible: false,
      banForm: {
        userId: null,
        username: '',
        reason: '',
        banDays: null // null 表示永久
      },
      banning: false,
      banRules: {
        reason: [
          { required: true, message: '请输入封禁原因', trigger: 'blur' },
          { min: 2, message: '原因至少2个字符', trigger: 'blur' }
        ]
      }
      // ====== 新增结束 ======
    };
  },
  computed: {
    // ====== 新增：当前管理员ID（假设存储在 localStorage 中） ======
    userId() {
      return localStorage.getItem('userId') || '1';
    }
  },
  mounted() {
    this.fetchUsers();
  },
  watch: {
    filterUserType() {
      this.currentPage = 1;
      this.fetchUsers();
    },
    filterApplyStatus() {
      this.currentPage = 1;
      this.fetchUsers();
    }
  },
  methods: {
    // API调用方法
    async fetchUsers() {
      this.loading = true;
      try {
        let url = `/api/users/page?page=${this.currentPage - 1}&size=${this.pageSize}`;
        
        // 添加搜索条件
        if (this.searchKeyword) {
          url += `&searchKeyword=${encodeURIComponent(this.searchKeyword)}`;
        }
        
        // 如果有排序字段
        if (this.sortField) {
          // 这里可以根据后端支持情况添加排序参数
          console.log(`排序字段: ${this.sortField}, 顺序: ${this.sortOrder}`);
        }
        
        const response = await this.$axios.get(url);
        const data = response.data;
        
        // 适配后端 PageResult 格式
        let users = data.content || [];
        this.total = data.totalElements || 0;
        this.currentPage = (data.number !== undefined) ? data.number + 1 : this.currentPage;
        
        // 前端过滤用户类型和申请状态（仅对当前页数据过滤）
        let filteredUsers = users;
        if (this.filterUserType) {
          filteredUsers = filteredUsers.filter(user => user.userType === this.filterUserType);
        }
        if (this.filterApplyStatus) {
          filteredUsers = filteredUsers.filter(user => user.typeApplyStatus === this.filterApplyStatus);
        }
        if (this.filterUserType || this.filterApplyStatus) {
          this.total = filteredUsers.length;
        }
        
        // ====== 新增：为每个用户添加 unbanLoading 属性 ======
        this.userList = filteredUsers.map(user => ({
          ...user,
          unbanLoading: false
        }));
        // ====== 新增结束 ======
      } catch (error) {
        console.error('获取用户列表失败:', error);
        this.$message.error('获取用户列表失败');
      } finally {
        this.loading = false;
      }
    },
    
    async addUser() {
      try {
        const valid = await this.$refs.addFormRef.validate();
        if (!valid) return;
        
        this.adding = true;
        
        // 根据用户类型决定调用哪个注册接口
        let url = '/api/users/register';
        let data = { ...this.addForm };
        
        if (this.addForm.userType === 'admin') {
          url = '/api/users/registerAdmin';
          // 管理员注册不需要验证码
        } else {
          // 普通用户注册需要验证码，这里暂时设置为空
          data.verificationCode = '000000'; // 测试用
        }
        
        await this.$axios.post(url, data);
        
        this.$message.success('添加用户成功');
        this.addDialogVisible = false;
        this.fetchUsers();
      } catch (error) {
        console.error('添加用户失败:', error);
        this.$message.error(error.response?.data || '添加用户失败');
      } finally {
        this.adding = false;
      }
    },
    
    async updateUser() {
      try {
        const valid = await this.$refs.editFormRef.validate();
        if (!valid) return;
        
        this.updating = true;
        
        const updateData = {
          userId: this.editForm.id,
          username: this.editForm.username,
          email: this.editForm.email,
          phoneNumber: this.editForm.phoneNumber || '',
          userType: this.editForm.userType,
          password: '' // 编辑时不修改密码
        };
        
        // 如果是商家或音乐人，需要设置申请状态
        if ((this.editForm.userType === 'musician' || this.editForm.userType === 'merchant') 
            && this.editForm.typeApplyStatus) {
          // 这里可以调用设置用户类型接口
          await this.$axios.post('/api/users/setUserType', {
            userId: this.editForm.id,
            userType: this.editForm.userType
          });
        }
        
        await this.$axios.post('/api/users/updateProfile', updateData);
        
        this.$message.success('用户信息更新成功');
        this.editDialogVisible = false;
        this.fetchUsers();
      } catch (error) {
        console.error('更新用户失败:', error);
        this.$message.error(error.response?.data || '更新用户失败');
      } finally {
        this.updating = false;
      }
    },
    
    async approveUser() {
      if (!this.approveForm.result) {
        this.$message.warning('请选择审核结果');
        return;
      }
      
      this.approving = true;
      
      try {
        const approveData = {
          userId: this.approveForm.id,
          typeApplyStatus: this.approveForm.result,
          comment: this.approveForm.comment || '管理员审核'
        };
        
        await this.$axios.post('/api/users/approve', approveData);
        
        this.$message.success('审核提交成功');
        this.approveDialogVisible = false;
        this.fetchUsers();
      } catch (error) {
        console.error('审核失败:', error);
        this.$message.error(error.response?.data || '审核失败');
      } finally {
        this.approving = false;
      }
    },
    
    async setUserType() {
      if (!this.setUserTypeForm.targetUserType) {
        this.$message.warning('请选择目标用户类型');
        return;
      }
      
      this.settingUserType = true;
      
      try {
        await this.$axios.post('/api/users/setUserType', {
          userId: this.setUserTypeForm.id,
          userType: this.setUserTypeForm.targetUserType
        });
        
        this.$message.success('设置用户类型成功');
        this.setUserTypeDialogVisible = false;
        this.fetchUsers();
      } catch (error) {
        console.error('设置用户类型失败:', error);
        this.$message.error(error.response?.data || '设置用户类型失败');
      } finally {
        this.settingUserType = false;
      }
    },
    
    async deleteUser(userId) {
      try {
        await this.$confirm('确定要删除该用户吗？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        });
        
        await this.$axios.delete(`/api/users/${userId}`);
        this.$message.success('删除成功');
        this.fetchUsers();
      } catch (error) {
        if (error !== 'cancel') {
          console.error('删除失败:', error);
          this.$message.error('删除失败');
        }
      }
    },
    
    // UI操作方法
    searchUsers() {
      this.currentPage = 1;
      this.fetchUsers();
    },
    
    resetSearch() {
      this.searchKeyword = '';
      this.filterUserType = '';
      this.filterApplyStatus = '';
      this.currentPage = 1;
      this.fetchUsers();
    },
    
    handleSizeChange(size) {
      this.pageSize = size;
      this.currentPage = 1;
      this.fetchUsers();
    },
    
    handleCurrentChange(page) {
      this.currentPage = page;
      this.fetchUsers();
    },
    
    handleSortChange({ prop, order }) {
      this.sortField = prop;
      this.sortOrder = order === 'ascending' ? 'asc' : 'desc';
      this.fetchUsers();
    },
    
    showAddDialog() {
      this.addForm = {
        username: '',
        email: '',
        password: '',
        phoneNumber: '',
        userType: 'user'
      };
      this.addDialogVisible = true;
      this.$nextTick(() => {
        if (this.$refs.addFormRef) {
          this.$refs.addFormRef.clearValidate();
        }
      });
    },
    
    showEditDialog(user) {
      this.editForm = {
        id: user.id,
        username: user.username,
        email: user.email,
        phoneNumber: user.phoneNumber || '',
        userType: user.userType,
        typeApplyStatus: user.typeApplyStatus || ''
      };
      this.editDialogVisible = true;
      this.$nextTick(() => {
        if (this.$refs.editFormRef) {
          this.$refs.editFormRef.clearValidate();
        }
      });
    },
    
    showApproveDialog(user) {
      this.approveForm = {
        id: user.id,
        username: user.username,
        currentUserType: user.userType,
        typeApplyTime: user.typeApplyTime,
        result: 'approved',
        comment: ''
      };
      this.approveDialogVisible = true;
    },
    
    showSetUserTypeDialog(user) {
      this.setUserTypeForm = {
        id: user.id,
        username: user.username,
        currentUserType: user.userType,
        targetUserType: user.userType // 默认选择当前类型
      };
      this.setUserTypeDialogVisible = true;
      this.$nextTick(() => {
        if (this.$refs.setUserTypeFormRef) {
          this.$refs.setUserTypeFormRef.clearValidate();
        }
      });
    },
    
    cancelApproval(userId) {
      this.$confirm('确定要撤销该用户的审核状态吗？用户类型将恢复为普通用户', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          await this.$axios.post('/api/users/approve', {
            userId: userId,
            typeApplyStatus: 'rejected',
            comment: '管理员撤销审核'
          });
          this.$message.success('撤销审核成功');
          this.fetchUsers();
        } catch (error) {
          console.error('撤销审核失败:', error);
          this.$message.error('撤销审核失败');
        }
      }).catch(() => {
        // 用户取消操作
      });
    },
    
    // ====== 新增：封禁相关方法 ======
    showBanDialog(user) {
      this.banForm = {
        userId: user.id,
        username: user.username,
        reason: '',
        banDays: null
      };
      this.banDialogVisible = true;
      this.$nextTick(() => {
        if (this.$refs.banFormRef) {
          this.$refs.banFormRef.clearValidate();
        }
      });
    },

    resetBanForm() {
      this.banForm = {
        userId: null,
        username: '',
        reason: '',
        banDays: null
      };
      if (this.$refs.banFormRef) {
        this.$refs.banFormRef.clearValidate();
      }
    },

    async confirmBan() {
      try {
        await this.$refs.banFormRef.validate();
        this.banning = true;
        await this.$axios.post(`/api/admin/users/${this.banForm.userId}/ban`, {
          reason: this.banForm.reason,
          banDays: this.banForm.banDays // 可以为 null
        }, {
          headers: { userid: this.userId }
        });
        this.$message.success('封禁成功');
        this.banDialogVisible = false;
        this.fetchUsers(); // 刷新列表
      } catch (error) {
        console.error('封禁失败:', error);
        this.$message.error(error.response?.data?.message || '封禁失败');
      } finally {
        this.banning = false;
      }
    },

    async unbanUser(user) {
      try {
        await this.$confirm(`确认解封用户 ${user.username} 吗？`, '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        });
        // 设置该用户的加载状态
        this.$set(user, 'unbanLoading', true);
        await this.$axios.post(`/api/admin/users/${user.id}/unban`, {}, {
          headers: { userid: this.userId }
        });
        this.$message.success('解封成功');
        this.fetchUsers(); // 刷新列表（加载状态会在新列表中被清除）
      } catch (error) {
        if (error !== 'cancel') {
          console.error('解封失败:', error);
          this.$message.error(error.response?.data?.message || '解封失败');
        }
        // 解封失败，取消加载状态
        user.unbanLoading = false;
      }
    },
    
    // 重置密码方法
    showResetPasswordDialog(user) {
      this.resetPasswordForm = {
        userId: user.id,
        username: user.username,
        newPassword: ''
      };
      this.resetPasswordDialogVisible = true;
    },
    
    // 确认重置密码（调用后端接口）
    async confirmResetPassword() {
      if (!this.resetPasswordForm.userId) {
        this.$message.error('用户ID无效');
        return;
      }
      this.resettingPassword = true;
      try {
        const newPassword = this.resetPasswordForm.newPassword.trim();
        const payload = {
          userId: this.resetPasswordForm.userId,
          newPassword: newPassword || undefined   // 不传或传空字符串，后端将使用默认密码 123456
        };
        const response = await this.$axios.post('/api/users/admin/reset-password', payload);
        if (response.data.success) {
          const msg = newPassword ? `密码已重置为：${newPassword}` : '密码已重置为默认密码：123456';
          this.$message.success(msg);
          this.resetPasswordDialogVisible = false;
          this.fetchUsers(); // 刷新用户列表
        } else {
          this.$message.error('重置密码失败');
        }
      } catch (error) {
        console.error('重置密码失败:', error);
        this.$message.error(error.response?.data?.message || '重置密码失败');
      } finally {
        this.resettingPassword = false;
      }
    },
    // ====== 新增结束 =====
    
    // 辅助方法
    showApproveButton(user) {
      // 显示审核按钮的条件：申请状态为pending，且用户类型是musician或merchant
      return user.typeApplyStatus === 'pending' && 
             (user.userType === 'musician' || user.userType === 'merchant');
    },
    
    showCancelButton() {
      // 不显示撤销审核按钮
      return false;
    },
    
    showSetUserTypeButton(user) {
      // 显示设置用户类型按钮的条件：当前用户不是管理员
      return user.userType !== 'admin';
    },
    
    formatDateTime(dateTime) {
      if (!dateTime) return '-';
      try {
        return new Date(dateTime).toLocaleString('zh-CN');
      } catch (error) {
        console.error('格式化日期时间失败:', error);
        return '-';
      }
    },
    
    getUserTypeLabel(userType) {
      const typeMap = {
        'user': '普通用户',
        'musician': '音乐人',
        'merchant': '商家',
        'official_merchant': '官方商家',
        'admin': '管理员'
      };
      return typeMap[userType] || '未知类型';
    },
    
    getUserTypeTagType(userType) {
      const typeMap = {
        'user': 'info',
        'musician': 'warning',
        'merchant': 'success',
        'official_merchant': 'success',
        'admin': 'danger'
      };
      return typeMap[userType] || 'default';
    },
    
    getApplyStatusLabel(status) {
      if (!status) return '未申请';
      const statusMap = {
        'pending': '待审核',
        'approved': '已通过',
        'rejected': '已拒绝',
        'not_needed': '无需审核'
      };
      return statusMap[status] || status;
    },
    
    getApplyStatusTagType(status) {
      if (!status) return 'info';
      const statusMap = {
        'pending': 'warning',
        'approved': 'success',
        'rejected': 'danger',
        'not_needed': 'info'
      };
      return statusMap[status] || 'default';
    }
  }
};
</script>

<style scoped>
.user-management {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: calc(100vh - 120px);
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 15px;
  background-color: #fff;
  border-radius: 4px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.page-header h2 {
  margin: 0;
  color: #303133;
  font-size: 20px;
}

.search-bar {
  margin-bottom: 20px;
  padding: 15px;
  background-color: #fff;
  border-radius: 4px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.pagination {
  margin-top: 20px;
  padding: 15px;
  background-color: #fff;
  border-radius: 4px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  text-align: center;
}

/* 按钮间距样式 */
.action-buttons {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 5px;
}

.btn-margin {
  margin: 2px;
}

/* 对话框表单样式 */
.form-value {
  color: #606266;
  font-weight: 500;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

/* 表格样式优化 */
.el-table {
  background-color: #fff;
  border-radius: 4px;
  overflow: hidden;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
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

/* 响应式调整 */
@media (max-width: 768px) {
  .search-bar {
    flex-direction: column;
    align-items: stretch;
  }
  
  .search-bar > * {
    width: 100%;
    margin-bottom: 10px;
  }
  
  .action-buttons {
    flex-direction: column;
  }
  
  .btn-margin {
    width: 100%;
    margin: 2px 0;
  }
}
</style>