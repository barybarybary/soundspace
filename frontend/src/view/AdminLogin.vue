<template>
  <div class="admin-login-container">
    <div class="login-box">
      <div class="login-header">
        <i class="el-icon-music"></i>
        <h2>SoundSpace 管理后台</h2>
      </div>
      
      <el-form 
        :model="loginForm" 
        :rules="loginRules" 
        ref="loginForm" 
        class="login-form"
        @submit.native.prevent="handleLogin"
      >
        <el-form-item prop="email">
          <el-input
            v-model="loginForm.email"
            placeholder="管理员邮箱"
            prefix-icon="el-icon-message"
            size="large"
          ></el-input>
        </el-form-item>
        
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="密码"
            prefix-icon="el-icon-lock"
            size="large"
            show-password
          ></el-input>
        </el-form-item>
        
        <el-form-item>
          <el-button 
            type="primary" 
            size="large" 
            class="login-btn"
            :loading="loading"
            @click="handleLogin"
          >
            登录
          </el-button>
        </el-form-item>
      </el-form>
      
      <div class="login-tips">
        <p>提示：请使用管理员邮箱和密码登录</p>
      </div>
      
      <div v-if="errorMessage" class="error-message">
        {{ errorMessage }}
      </div>
    </div>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'AdminLogin',
  data() {
    return {
      loginForm: {
        email: '',
        password: ''
      },
      loading: false,
      errorMessage: '',
      loginRules: {
        email: [
          { required: true, message: '请输入管理员邮箱', trigger: 'blur' },
          { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
        ],
        password: [
          { required: true, message: '请输入密码', trigger: 'blur' },
          { min: 6, message: '密码长度至少6位', trigger: 'blur' }
        ]
      }
    };
  },
  methods: {
    async handleLogin() {
      this.$refs.loginForm.validate(async valid => {
        if (valid) {
          this.loading = true;
          this.errorMessage = '';
          
          try {
            // 调用后端管理员登录API - 后端端口8081
            const response = await axios.post('/api/users/admin/login', {
              email: this.loginForm.email,
              password: this.loginForm.password
            });
            
            if (response.data && response.data.user) {
              // 保存用户信息到localStorage
              const adminInfo = {
                id: response.data.user.id,
                username: response.data.user.username,
                email: response.data.user.email,
                userType: response.data.user.userType,
                loginTime: new Date().toISOString()
              };
              
              localStorage.setItem('admin', JSON.stringify(adminInfo));
              
              this.$message.success('登录成功');
              
              // 跳转到管理后台首页
              this.$router.push('/admin');
            }
          } catch (error) {
            console.error('登录失败:', error);
            
            if (error.response) {
              // 服务器返回错误
              if (error.response.status === 401) {
                this.errorMessage = '邮箱或密码错误，或不是管理员账号';
              } else if (error.response.status === 400) {
                this.errorMessage = '请求参数错误';
              } else {
                this.errorMessage = `登录失败: ${error.response.data || error.response.statusText}`;
              }
            } else if (error.request) {
              // 请求发出但没有收到响应
              this.errorMessage = '无法连接到服务器，请检查后端服务是否启动（端口8081）';
            } else {
              // 其他错误
              this.errorMessage = `登录失败: ${error.message}`;
            }
            
            this.$message.error(this.errorMessage);
          } finally {
            this.loading = false;
          }
        }
      });
    }
  },
  mounted() {
    // 如果已登录，直接跳转到管理后台
    const adminInfo = localStorage.getItem('admin');
    if (adminInfo) {
      try {
        const admin = JSON.parse(adminInfo);
        if (admin.userType === 'admin') {
          this.$router.push('/admin');
        }
      } catch (e) {
        console.error('解析admin信息失败:', e);
        localStorage.removeItem('admin');
      }
    }
  }
};
</script>

<style scoped>
.admin-login-container {
  height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  justify-content: center;
  align-items: center;
}

.login-box {
  width: 420px;
  padding: 40px;
  background: white;
  border-radius: 10px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.2);
}

.login-header {
  text-align: center;
  margin-bottom: 30px;
}

.login-header i {
  font-size: 48px;
  color: #409EFF;
  margin-bottom: 10px;
}

.login-header h2 {
  color: #333;
  margin: 0;
}

.login-form {
  margin-bottom: 20px;
}

.login-btn {
  width: 100%;
  margin-top: 10px;
}

.login-tips {
  text-align: center;
  color: #666;
  font-size: 13px;
  margin-top: 20px;
  line-height: 1.5;
}

.error-message {
  margin-top: 15px;
  padding: 10px;
  background-color: #fef0f0;
  color: #f56c6c;
  border-radius: 4px;
  font-size: 13px;
  text-align: center;
}
</style>