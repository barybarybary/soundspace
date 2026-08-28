<template>
  <div class="login-container">
    <div class="login-box">
      <div class="login-header">
        <i class="el-icon-shop"></i>
        <h2>商家登录</h2>
      </div>
      
      <el-form 
        :model="loginForm" 
        :rules="loginRules" 
        ref="loginForm" 
        class="login-form"
        @submit.native.prevent="handleLogin"
      >
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="请输入用户名"
            prefix-icon="el-icon-user"
            clearable
          ></el-input>
        </el-form-item>
        
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密码"
            prefix-icon="el-icon-lock"
            show-password
            @keyup.enter.native="handleLogin"
          ></el-input>
        </el-form-item>
        
        <el-form-item>
          <el-button 
            type="primary" 
            class="login-button" 
            :loading="loading"
            @click="handleLogin"
          >
            {{ loading ? '登录中...' : '登录' }}
          </el-button>
        </el-form-item>
      </el-form>
      
      <div class="login-footer">
        <p>还没有账号？<el-link type="primary" href="/register">立即注册</el-link></p>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  data() {
    return {
      loginForm: {
        username: '',
        password: ''
      },
      loginRules: {
        username: [
          { required: true, message: '请输入用户名', trigger: 'blur' }
        ],
        password: [
          { required: true, message: '请输入密码', trigger: 'blur' },
          { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
        ]
      },
      loading: false
    };
  },
  methods: {
    handleLogin() {
      this.$refs.loginForm.validate((valid) => {
        if (valid) {
          this.loading = true;
          
          // 模拟登录请求
          setTimeout(() => {
            // 这里应该是实际的API调用
            // 为了演示，我们使用模拟数据
            const mockMerchant = {
              id: 1,
              username: this.loginForm.username,
              shopName: '我的音乐商店',
              role: 'merchant'
            };
            
            // 保存商家信息到localStorage
            localStorage.setItem('merchant', JSON.stringify(mockMerchant));
            
            // 同时更新Vuex store中的用户信息
            const userData = {
              id: 1,
              username: this.loginForm.username,
              email: this.loginForm.username + '@example.com',
              name: this.loginForm.username,
              userType: 'official_merchant', // 这里设置为官方商家类型
              loginTime: new Date().toISOString()
            };
            
            this.$store.dispatch('userLogin', {
              userData: userData,
              userType: 'official_merchant'
            });
            
            this.loading = false;
            this.$message.success('登录成功');
            this.$router.push('/merchant/products');
          }, 1000);
        }
      });
    }
  }
};
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-box {
  width: 100%;
  max-width: 400px;
  padding: 40px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 10px;
  box-shadow: 0 15px 35px rgba(0, 0, 0, 0.2);
  backdrop-filter: blur(10px);
}

.login-header {
  text-align: center;
  margin-bottom: 30px;
}

.login-header i {
  font-size: 48px;
  color: #409EFF;
  margin-bottom: 15px;
}

.login-header h2 {
  margin: 0;
  color: #333;
  font-size: 28px;
}

.login-form {
  margin-bottom: 20px;
}

.login-button {
  width: 100%;
  height: 45px;
  font-size: 16px;
  margin-top: 10px;
}

.login-footer {
  text-align: center;
  color: #666;
}

.login-footer p {
  margin: 0;
}
</style>