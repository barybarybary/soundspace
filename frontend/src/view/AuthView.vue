<template>
  <div class="min-h-screen flex items-center justify-center bg-gray-50 p-4">
    <div class="auth-container relative flex w-full max-w-6xl h-[90vh] min-h-[600px] rounded-2xl overflow-hidden shadow-2xl mx-auto">
    <!-- 左侧品牌展示区 -->
    <div class="brand-container relative bg-dark text-white p-8 flex flex-col justify-center items-center transition-all duration-500 ease-in-out" 
         :style="{ width: showForm ? '50%' : '100%', backgroundColor: '#0f172a' }">
      <div class="visualizer-container">
        <img src="https://p3-flow-imagex-sign.byteimg.com/tos-cn-i-a9rns2rl98/rc/pc/super_tool/7f2d0140bce949d08cc1f9e58e1783c0~tplv-a9rns2rl98-image.image?rcl=20251128135925D84E468F0D3BF4FF0923&rk3s=8e244e95&rrcfp=f06b921b&x-expires=1766901607&x-signature=Hq%2F3Jrlf8pqUqiblnjzdLImNgiE%3D" 
             alt="音频可视化背景" 
             class="visualizer-bg">
        <div class="visualizer-overlay"></div>
      </div>
      
      <div class="relative z-10 text-center w-full">
        <img src="@/image/logo.png" 
             alt="SoundSpace Logo" 
             class="w-32 h-32 mx-auto mb-6 animate-float">
        
        <h1 class="text-4xl font-bold mb-4">SoundSpace</h1>
        <p class="text-xl text-gray-300 mb-8">探索音乐的无限可能</p>
        
        <div class="sound-wave mb-8 mx-auto w-40">
          <span v-for="i in 10" :key="i"></span>
        </div>
        
        <p class="text-gray-400 max-w-md mx-auto mb-8 px-4">
          加入我们的音乐社区，与全球音乐人一起创作、分享和发现精彩音乐。
        </p>
        
        <button @click="showForm = true" class="btn-primary px-8 py-3 text-lg mx-auto" v-if="!showForm">
          <span>开始探索</span>
          <i class="fa fa-arrow-right ml-2"></i>
        </button>
      </div>
    </div>
    
    <!-- 右侧表单区 -->
    <div class="form-container absolute right-0 top-0 bottom-0 w-1/2 bg-white p-8 flex flex-col transition-all duration-500 ease-in-out overflow-y-auto" 
         :style="{ transform: showForm ? 'translateX(0)' : 'translateX(100%)' }">
      <!-- 关闭按钮 -->
      <button @click="showForm = false" class="absolute top-4 right-4 text-gray-500 hover:text-gray-700 z-10">
        <i class="fa fa-times text-xl"></i>
      </button>
      
      <!-- 登录页面 -->
      <div class="page" v-if="currentPage === 'login'">
        <div class="text-center mb-8">
          <h2 class="text-3xl font-bold text-gray-800 mb-2">欢迎回来</h2>
          <p class="text-gray-600">登录您的SoundSpace账号</p>
        </div>
        
        <form @submit.prevent="handleLogin" class="space-y-6">
          <div class="form-group">
            <label for="login-account" class="form-label">邮箱/手机号</label>
            <div class="relative">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-gray-500">
                <i class="fa fa-user"></i>
              </span>
              <input type="text" v-model="loginForm.account" id="login-account" 
                     class="form-input pl-10" placeholder="请输入邮箱或手机号" required>
            </div>
            <div class="error-text" v-if="loginErrors.account">{{ loginErrors.account }}</div>
            <div class="text-xs text-gray-500 mt-1">
              支持邮箱或已绑定的手机号登录
            </div>
          </div>
          
          <div class="form-group">
            <label for="login-password" class="form-label">密码</label>
            <div class="relative">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-gray-500">
                <i class="fa fa-lock"></i>
              </span>
              <input :type="loginPasswordVisible ? 'text' : 'password'" 
                     v-model="loginForm.password" id="login-password" 
                     class="form-input pl-10 pr-10" placeholder="请输入密码" required>
              <button type="button" @click="loginPasswordVisible = !loginPasswordVisible" 
                      class="absolute inset-y-0 right-0 flex items-center pr-3 text-gray-500 hover:text-gray-700">
                <i :class="loginPasswordVisible ? 'fa fa-eye' : 'fa fa-eye-slash'"></i>
              </button>
            </div>
            <div class="error-text" v-if="loginErrors.password">{{ loginErrors.password }}</div>
          </div>
          
          <div class="flex items-center justify-between">
            <div class="flex items-center">
              <input type="checkbox" v-model="loginForm.rememberMe" id="remember-me" 
                     class="h-4 w-4 text-accent focus:ring-accent border-gray-300 rounded">
              <label for="remember-me" class="ml-2 block text-sm text-gray-700">记住我</label>
            </div>
            <a href="#" class="text-sm text-accent hover:text-secondary" @click.prevent="handleForgotPassword">忘记密码?</a>
          </div>
          
          <div>
            <button type="submit" class="w-full btn-primary flex justify-center items-center" :disabled="loading">
              <span v-if="!loading">登录</span>
              <span v-if="loading"><i class="fa fa-spinner fa-spin mr-2"></i>登录中...</span>
            </button>
          </div>
        </form>
        
        <div class="mt-6 text-center">
          <p class="text-sm text-gray-600">
            还没有账号? <a href="#" @click.prevent="currentPage = 'register'" 
                          class="text-accent hover:text-secondary font-medium">立即注册</a>
          </p>
        </div>
      </div>

      <!-- 图形验证码对话框 -->
      <el-dialog
        title="图形验证码验证"
        :visible.sync="captchaDialogVisible"
        width="400px"
        :close-on-click-modal="false"
        :close-on-press-escape="false"
        :show-close="false"
        append-to-body
      >
        <div class="captcha-dialog-content">
          <p>请输入下方图形验证码以继续发送邮箱验证码</p>
          <div class="captcha-container">
            <el-input
              v-model="captchaDialogForm.captcha"
              placeholder="请输入图形验证码"
              prefix-icon="el-icon-picture"
              clearable
              class="captcha-input"
              @keyup.enter.native="verifyCaptchaAndSendCode"
            ></el-input>
            <div class="captcha-image" @click="refreshCaptcha">
              <img :src="captchaImageUrl" alt="图形验证码" class="captcha-img" v-if="captchaImageUrl">
              <div v-else class="flex items-center justify-center h-full text-gray-500">加载中...</div>
            </div>
          </div>
          <div class="mt-2 text-xs text-gray-500">
            看不清？点击图片刷新验证码
          </div>
        </div>
        <div slot="footer" class="dialog-footer">
          <el-button @click="cancelCaptchaDialog">取消</el-button>
          <el-button 
            type="primary" 
            :loading="captchaDialogLoading"
            @click="verifyCaptchaAndSendCode"
          >
            验证并发送
          </el-button>
        </div>
      </el-dialog>
      
      <!-- 注册页面 -->
      <div class="page" v-if="currentPage === 'register'">
        <div class="text-center mb-8">
          <h2 class="text-3xl font-bold text-gray-800 mb-2">创建账号</h2>
          <p class="text-gray-600">加入SoundSpace音乐社区</p>
        </div>
        
        <form @submit.prevent="handleRegister" class="space-y-6">
          <div class="form-group">
            <label for="register-username" class="form-label">用户名</label>
            <div class="relative">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-gray-500">
                <i class="fa fa-user-circle"></i>
              </span>
              <input type="text" v-model="registerForm.username" id="register-username" 
                     class="form-input pl-10" placeholder="请输入您的用户名" required>
            </div>
            <div class="error-text" v-if="registerErrors.username">{{ registerErrors.username }}</div>
          </div>
          
          <div class="form-group">
            <label for="register-account" class="form-label">邮箱</label>
            <div class="relative">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-gray-500">
                <i class="fa fa-envelope"></i>
              </span>
              <input type="email" v-model="registerForm.account" id="register-account" 
                     class="form-input pl-10" placeholder="请输入邮箱" required>
              <div class="text-xs text-gray-500 mt-1">
                请使用邮箱注册，我们将发送邮箱验证码
              </div>
            </div>
            <div class="error-text" v-if="registerErrors.account">{{ registerErrors.account }}</div>
          </div>
          
          <div class="form-group">
            <label for="register-code" class="form-label">验证码</label>
            <div class="flex space-x-2">
              <div class="relative flex-1">
                <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-gray-500">
                  <i class="fa fa-code"></i>
                </span>
                <input type="text" v-model="registerForm.code" id="register-code" 
                       class="form-input pl-10" placeholder="请输入验证码" required>
              </div>
              <button type="button" @click="sendVerificationCode" 
                      class="btn-secondary whitespace-nowrap" :disabled="isCodeButtonDisabled">
                {{ codeButtonText }}
              </button>
            </div>
            <div class="error-text" v-if="registerErrors.code">{{ registerErrors.code }}</div>
          </div>
          
          <div class="form-group">
            <label for="register-password" class="form-label">设置密码</label>
            <div class="relative">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-gray-500">
                <i class="fa fa-lock"></i>
              </span>
              <input :type="registerPasswordVisible ? 'text' : 'password'" 
                     v-model="registerForm.password" id="register-password" 
                     @input="checkPasswordStrength"
                     class="form-input pl-10 pr-10" placeholder="请设置密码" required>
              <button type="button" @click="registerPasswordVisible = !registerPasswordVisible" 
                      class="absolute inset-y-0 right-0 flex items-center pr-3 text-gray-500 hover:text-gray-700">
                <i :class="registerPasswordVisible ? 'fa fa-eye' : 'fa fa-eye-slash'"></i>
              </button>
            </div>
            <div class="mt-1 flex items-center">
              <div class="w-full bg-gray-200 rounded-full h-2">
                <div :class="passwordStrengthColor" class="h-2 rounded-full" :style="{ width: passwordStrength + '%' }"></div>
              </div>
              <span class="ml-2 text-xs text-gray-500">{{ passwordStrengthText }}</span>
            </div>
          </div>
          
          <div class="form-group">
            <label for="register-confirm-password" class="form-label">确认密码</label>
            <div class="relative">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-gray-500">
                <i class="fa fa-lock"></i>
              </span>
              <input :type="confirmPasswordVisible ? 'text' : 'password'" 
                     v-model="registerForm.confirmPassword" id="register-confirm-password" 
                     class="form-input pl-10 pr-10" placeholder="请再次输入密码" required>
              <button type="button" @click="confirmPasswordVisible = !confirmPasswordVisible" 
                      class="absolute inset-y-0 right-0 flex items-center pr-3 text-gray-500 hover:text-gray-700">
                <i :class="confirmPasswordVisible ? 'fa fa-eye' : 'fa fa-eye-slash'"></i>
              </button>
            </div>
            <div class="error-text" v-if="registerErrors.confirmPassword">{{ registerErrors.confirmPassword }}</div>
          </div>
          
          <div>
            <button type="submit" class="w-full btn-primary flex justify-center items-center" :disabled="loading">
              <span v-if="!loading">注册</span>
              <span v-if="loading"><i class="fa fa-spinner fa-spin mr-2"></i>注册中...</span>
            </button>
          </div>
        </form>
        
        <div class="mt-6 text-center">
          <p class="text-sm text-gray-600">
            已有账号? <a href="#" @click.prevent="currentPage = 'login'" 
                          class="text-accent hover:text-secondary font-medium">立即登录</a>
          </p>
        </div>
      </div>
      
      <!-- 忘记密码页面 -->
      <div class="page" v-if="currentPage === 'forgotPassword'">
        <div class="text-center mb-8">
          <h2 class="text-3xl font-bold text-gray-800 mb-2">重置密码</h2>
          <p class="text-gray-600">请输入您的邮箱地址来重置密码</p>
        </div>
        
        <form @submit.prevent="handleForgotPasswordSubmit" class="space-y-6">
          <div class="form-group">
            <label for="forgot-email" class="form-label">邮箱地址</label>
            <div class="relative">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-gray-500">
                <i class="fa fa-envelope"></i>
              </span>
              <input type="email" v-model="forgotPasswordForm.email" id="forgot-email" 
                     class="form-input pl-10" placeholder="请输入您的邮箱地址" required>
            </div>
            <div class="error-text" v-if="forgotPasswordErrors.email">{{ forgotPasswordErrors.email }}</div>
          </div>
          
          <div class="form-group">
            <label for="forgot-code" class="form-label">邮箱验证码</label>
            <div class="flex space-x-2">
              <div class="relative flex-1">
                <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-gray-500">
                  <i class="fa fa-code"></i>
                </span>
                <input type="text" v-model="forgotPasswordForm.code" id="forgot-code" 
                       class="form-input pl-10" placeholder="请输入邮箱验证码" required>
              </div>
              <button type="button" @click="showCaptchaDialog" 
                      class="btn-secondary whitespace-nowrap" :disabled="isForgotPasswordCodeButtonDisabled">
                {{ forgotPasswordCodeButtonText }}
              </button>
            </div>
            <div class="error-text" v-if="forgotPasswordErrors.code">{{ forgotPasswordErrors.code }}</div>
          </div>
          
          <div class="form-group">
            <label for="forgot-new-password" class="form-label">新密码</label>
            <div class="relative">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-gray-500">
                <i class="fa fa-lock"></i>
              </span>
              <input :type="forgotPasswordNewPasswordVisible ? 'text' : 'password'" 
                     v-model="forgotPasswordForm.newPassword" id="forgot-new-password" 
                     @input="checkForgotPasswordStrength"
                     class="form-input pl-10 pr-10" placeholder="请设置新密码" required>
              <button type="button" @click="forgotPasswordNewPasswordVisible = !forgotPasswordNewPasswordVisible" 
                      class="absolute inset-y-0 right-0 flex items-center pr-3 text-gray-500 hover:text-gray-700">
                <i :class="forgotPasswordNewPasswordVisible ? 'fa fa-eye' : 'fa fa-eye-slash'"></i>
              </button>
            </div>
            <div class="mt-1 flex items-center">
              <div class="w-full bg-gray-200 rounded-full h-2">
                <div :class="forgotPasswordStrengthColor" class="h-2 rounded-full" :style="{ width: forgotPasswordStrength + '%' }"></div>
              </div>
              <span class="ml-2 text-xs text-gray-500">{{ forgotPasswordStrengthText }}</span>
            </div>
          </div>
          
          <div class="form-group">
            <label for="forgot-confirm-password" class="form-label">确认新密码</label>
            <div class="relative">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-gray-500">
                <i class="fa fa-lock"></i>
              </span>
              <input :type="forgotPasswordConfirmPasswordVisible ? 'text' : 'password'" 
                     v-model="forgotPasswordForm.confirmPassword" id="forgot-confirm-password" 
                     class="form-input pl-10 pr-10" placeholder="请再次输入新密码" required>
              <button type="button" @click="forgotPasswordConfirmPasswordVisible = !forgotPasswordConfirmPasswordVisible" 
                      class="absolute inset-y-0 right-0 flex items-center pr-3 text-gray-500 hover:text-gray-700">
                <i :class="forgotPasswordConfirmPasswordVisible ? 'fa fa-eye' : 'fa fa-eye-slash'"></i>
              </button>
            </div>
            <div class="error-text" v-if="forgotPasswordErrors.confirmPassword">{{ forgotPasswordErrors.confirmPassword }}</div>
          </div>
          
          <div>
            <button type="submit" class="w-full btn-primary flex justify-center items-center" :disabled="forgotPasswordLoading">
              <span v-if="!forgotPasswordLoading">重置密码</span>
              <span v-if="forgotPasswordLoading"><i class="fa fa-spinner fa-spin mr-2"></i>重置中...</span>
            </button>
          </div>
        </form>
        
        <div class="mt-6 text-center">
          <p class="text-sm text-gray-600">
            想起密码了? <a href="#" @click.prevent="currentPage = 'login'" 
                          class="text-accent hover:text-secondary font-medium">返回登录</a>
          </p>
        </div>
      </div>
      
      <!-- 用户类型选择页面 -->
      <div class="page" v-if="currentPage === 'userType'">
        <div class="text-center mb-8">
          <h2 class="text-3xl font-bold text-gray-800 mb-2">选择您的身份</h2>
          <p class="text-gray-600">请选择您在SoundSpace的身份类型</p>
        </div>
        
        <div class="grid grid-cols-1 gap-6">
          <div class="user-type-card bg-white shadow-md p-6 border border-gray-200" 
               :class="{ 'selected': selectedUserType === 'user' }"
               @click="selectedUserType = 'user'">
            <div class="flex items-start">
              <div class="bg-blue-100 p-3 rounded-full mr-4">
                <i class="fa fa-user text-blue-500 text-xl"></i>
              </div>
              <div class="flex-1">
                <h3 class="text-xl font-semibold text-gray-800 mb-2">普通用户</h3>
                <p class="text-gray-600 mb-4">享受音乐 streaming、收藏喜爱的歌曲、关注音乐人等基础功能。</p>
                <div class="flex items-center">
                  <span class="text-green-500 text-sm font-medium">无需审核</span>
                  <span class="ml-2 text-xs text-gray-500">立即生效</span>
                </div>
              </div>
            </div>
          </div>
          
          <div class="user-type-card bg-white shadow-md p-6 border border-gray-200" 
               :class="{ 'selected': selectedUserType === 'musician' }"
               @click="selectedUserType = 'musician'">
            <div class="flex items-start">
              <div class="bg-purple-100 p-3 rounded-full mr-4">
                <i class="fa fa-music text-purple-500 text-xl"></i>
              </div>
              <div class="flex-1">
                <h3 class="text-xl font-semibold text-gray-800 mb-2">音乐人</h3>
                <p class="text-gray-600 mb-4">上传原创音乐作品、创建音乐人主页、获取数据分析等专业功能。</p>
                <div class="flex items-center">
                  <span class="text-yellow-500 text-sm font-medium">需要审核</span>
                  <span class="ml-2 text-xs text-gray-500">1-3个工作日</span>
                </div>
              </div>
            </div>
          </div>
          
          <div class="user-type-card bg-white shadow-md p-6 border border-gray-200" 
               :class="{ 'selected': selectedUserType === 'merchant' }"
               @click="selectedUserType = 'merchant'">
            <div class="flex items-start">
              <div class="bg-green-100 p-3 rounded-full mr-4">
                <i class="fa fa-store text-green-500 text-xl"></i>
              </div>
              <div class="flex-1">
                <h3 class="text-xl font-semibold text-gray-800 mb-2">商家</h3>
                <p class="text-gray-600 mb-4">创建品牌主页、发布音乐周边商品、进行商业合作等商业功能。</p>
                <div class="flex items-center">
                  <span class="text-yellow-500 text-sm font-medium">需要审核</span>
                  <span class="ml-2 text-xs text-gray-500">3-5个工作日</span>
                </div>
              </div>
            </div>
          </div>
        </div>
        
        <div class="mt-8">
          <button @click="submitUserType" 
                  class="w-full btn-primary flex justify-center items-center"
                  :class="{ 'opacity-50 cursor-not-allowed': !selectedUserType }"
                  :disabled="!selectedUserType">
            <span>提交</span>
          </button>
        </div>
        
        <div class="mt-6 text-center">
          <p class="text-sm text-gray-600">
            已有账号? <a href="#" @click.prevent="currentPage = 'login'" 
                          class="text-accent hover:text-secondary font-medium">返回登录</a>
          </p>
        </div>
      </div>
    </div>
  </div>
  </div>
</template>

<script>
import axios from 'axios';
import { Message } from 'element-ui';

export default {
  name: 'AuthView',
  data() {
    return {
      // 页面状态控制
      showForm: false,
      currentPage: 'login',
      loading: false,
      
      // 登录表单数据
      loginForm: {
        account: '',
        password: '',
        rememberMe: false
      },
      loginErrors: {},
      loginPasswordVisible: false,
      
      // 注册表单数据
      registerForm: {
        username: '',
        account: '',
        code: '',
        password: '',
        confirmPassword: ''
      },
      registerErrors: {},
      registerPasswordVisible: false,
      confirmPasswordVisible: false,
      
      // 验证码相关
      isCodeButtonDisabled: false,
      codeButtonText: '发送验证码',
      countdown: 60,
      
      // 密码强度
      passwordStrength: 0,
      passwordStrengthText: '弱',
      passwordStrengthColor: 'bg-red-500',
      
      // 用户类型选择
      selectedUserType: null,
      
      // 存储注册成功的用户信息
      registeredUser: null,
      
      // 忘记密码表单数据
      forgotPasswordForm: {
        email: '',
        code: '',
        newPassword: '',
        confirmPassword: ''
      },
      forgotPasswordErrors: {},
      forgotPasswordNewPasswordVisible: false,
      forgotPasswordConfirmPasswordVisible: false,
      
      // 忘记密码验证码相关
      isForgotPasswordCodeButtonDisabled: false,
      forgotPasswordCodeButtonText: '发送验证码',
      forgotPasswordCountdown: 60,
      forgotPasswordTimer: null, // 新增：存储定时器引用
      
      // 忘记密码密码强度
      forgotPasswordStrength: 0,
      forgotPasswordStrengthText: '弱',
      forgotPasswordStrengthColor: 'bg-red-500',
      
      // 忘记密码加载状态
      forgotPasswordLoading: false,
      
      // 图形验证码相关
      captchaImageUrl: '',
      captchaKey: '',
      captchaDialogVisible: false,
      captchaDialogForm: {
        captcha: ''
      },
      captchaDialogLoading: false
    };
  },
  mounted() {
    this.initVisualizer();
    this.loadRememberedCredentials();
  },
  beforeDestroy() {
    // 清理定时器防止内存泄漏
    if (this.forgotPasswordTimer) {
      clearInterval(this.forgotPasswordTimer);
    }
  },
  methods: {
    // 登录处理 - 支持邮箱和手机号登录
    async handleLogin() {
      this.loginErrors = {};
      let isValid = true;
      
      // 验证账号（邮箱或手机号）
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
      const phoneRegex = /^1[3-9]\d{9}$/; // 中国手机号正则
      const account = this.loginForm.account.trim();
      
      // 移除手机号中的非数字字符进行验证
      const cleanPhone = account.replace(/\D/g, '');
      const isPhone = phoneRegex.test(cleanPhone);
      const isEmail = emailRegex.test(account);
      
      if (!isEmail && !isPhone) {
        this.loginErrors.account = '请输入有效的邮箱地址或手机号';
        isValid = false;
      }
      
      // 验证密码
      if (this.loginForm.password.length < 6) {
        this.loginErrors.password = '密码长度至少为6位';
        isValid = false;
      }
      
      if (!isValid) return;
      
      this.loading = true;
      try {
        console.group('=== 登录请求开始 ===');
        console.log('登录账号:', account);
        console.log('登录密码:', '********'); // 密码脱敏
        console.log('请求URL:', '/api/users/login');
        
        const response = await axios.post(
          '/api/users/login',
          {
            account: account,
            password: this.loginForm.password
          },
          { 
            headers: { 'Content-Type': 'application/json' },
            timeout: 30000
          }
        );
        
        console.log('登录响应状态:', response.status);
        console.log('登录响应数据:', response.data);
        console.log('响应头:', response.headers);
        
        if (response.data && response.data.success) {
          console.log('登录成功！');
          const userData = response.data.user;
          console.log('获取到的用户数据:', userData);
          
          // 存储用户信息到localStorage
          try {
            localStorage.setItem('user', JSON.stringify(userData));
            console.log('用户信息已存储到localStorage');
            
            // 同时设置userId字段以保持兼容性
            if (userData.id || userData.userId) {
              const userId = userData.id || userData.userId;
              localStorage.setItem('userId', userId);
              console.log('用户ID已存储:', userId);
            }
            
            // 存储token（如果后端返回）
            if (response.data.token) {
              localStorage.setItem('token', response.data.token);
              console.log('Token已存储:', response.data.token);
            }
            
            // 打印localStorage存储结果
            console.log('localStorage存储结果:');
            console.log('- user:', localStorage.getItem('user'));
            console.log('- userId:', localStorage.getItem('userId'));
            console.log('- token:', localStorage.getItem('token'));
          } catch (storageError) {
            console.error('localStorage存储失败:', storageError);
          }
          
          // 更新 Vuex store 中的用户状态
          try {
            if (this.$store) {
              this.$store.commit('setCurrentUser', userData);
              this.$store.commit('setCurrentUserType', userData.userType || 'user');
              this.$store.commit('setUserLoginTime', new Date().toISOString());
              console.log('Vuex store已更新');
            } else {
              console.warn('Vuex store不存在');
            }
          } catch (storeError) {
            console.error('Vuex store更新失败:', storeError);
          }
          
          // 记住密码功能
          try {
            if (this.loginForm.rememberMe) {
              const rememberData = {
                account: this.loginForm.account,
                password: this.loginForm.password,
                timestamp: Date.now()
              };
              localStorage.setItem('rememberedCredentials', JSON.stringify(rememberData));
              console.log('密码已记住');
            } else {
              // 如果不记住密码，清除之前保存的凭据
              localStorage.removeItem('rememberedCredentials');
              console.log('已清除记住的密码');
            }
          } catch (rememberError) {
            console.error('记住密码功能失败:', rememberError);
          }
          
          Message.success('登录成功！');
          
          // 触发用户信息更新事件
          try {
            if (this.$EventBus) {
              this.$EventBus.$emit('userInfoUpdated', userData);
              this.$EventBus.$emit('loginSuccess', userData);
              console.log('用户信息更新事件已触发');
            } else {
              console.warn('EventBus不存在');
            }
          } catch (eventError) {
            console.error('事件触发失败:', eventError);
          }
          
          // 延迟跳转，确保Session Cookie已设置
          console.log('准备跳转到首页...');
          console.log('当前路由:', this.$router.currentRoute.value);
          console.log('路由对象:', this.$router);
          
          try {
            setTimeout(() => {
              console.log('执行路由跳转...');
              this.$router.push('/home').then(() => {
                console.log('路由跳转成功');
              }).catch((error) => {
                console.error('路由跳转失败:', error);
                // 尝试直接跳转到首页
                window.location.href = '/home';
                console.log('已通过window.location跳转到首页');
              });
            }, 500);
          } catch (routerError) {
            console.error('路由跳转异常:', routerError);
            // 尝试直接跳转到首页
            window.location.href = '/home';
            console.log('已通过window.location跳转到首页');
          }
          console.groupEnd();
        } else {
          console.log('登录失败:', response.data?.message || '未知错误');
          Message.error(response.data?.message || '登录失败，请检查账号或密码');
          console.groupEnd();
        }
      } catch (error) {
        console.error('登录错误:', error);
        console.log('错误详情:');
        console.log('- 错误代码:', error.code);
        console.log('- 错误消息:', error.message);
        console.log('- 错误响应:', error.response);
        console.log('- 错误配置:', error.config);
        
        if (error.code === 'ECONNABORTED') {
          console.log('登录请求超时');
          Message.error('登录请求超时，请检查网络连接');
        } else if (error.response && error.response.data) {
          console.log('服务器返回错误:', error.response.data);
          if (error.response.data.message) {
            Message.error(error.response.data.message);
          } else {
            Message.error(error.response.data || '登录失败，请稍后重试');
          }
        } else {
          console.log('未知错误');
          Message.error('登录失败，请稍后重试');
        }
        console.groupEnd();
      } finally {
        this.loading = false;
      }
    },
    
    // 加载保存的账号密码
    loadRememberedCredentials() {
      try {
        const savedData = localStorage.getItem('rememberedCredentials');
        if (savedData) {
          const rememberData = JSON.parse(savedData);
          // 检查数据是否过期（30天内有效）
          const thirtyDays = 30 * 24 * 60 * 60 * 1000; // 30天的毫秒数
          if (Date.now() - rememberData.timestamp < thirtyDays) {
            this.loginForm.account = rememberData.account;
            this.loginForm.password = rememberData.password;
            this.loginForm.rememberMe = true;
          } else {
            // 数据过期，清除保存的凭据
            localStorage.removeItem('rememberedCredentials');
          }
        }
      } catch (error) {
        console.error('加载保存的凭据时出错:', error);
        // 如果解析出错，清除无效数据
        localStorage.removeItem('rememberedCredentials');
      }
    },

    // 注册处理 - 仅支持邮箱注册
    async handleRegister() {
      this.registerErrors = {};
      let isValid = true;
      
      // 验证用户名
      if (this.registerForm.username.length < 2) {
        this.registerErrors.username = '用户名长度至少为2位';
        isValid = false;
      }
      
      // 验证邮箱格式
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
      if (!emailRegex.test(this.registerForm.account)) {
        this.registerErrors.account = '请输入有效的邮箱地址';
        isValid = false;
      }
      
      // 验证验证码
      if (this.registerForm.code.length !== 6) {
        this.registerErrors.code = '验证码长度为6位';
        isValid = false;
      }
      
      // 验证密码
      if (this.registerForm.password.length < 6) {
        this.registerErrors.password = '密码长度至少为6位';
        isValid = false;
      }
      
      if (this.registerForm.password !== this.registerForm.confirmPassword) {
        this.registerErrors.confirmPassword = '两次输入的密码不一致';
        isValid = false;
      }
      
      if (!isValid) return;
      
      this.loading = true;
      try {
        // 构建用户注册对象
        const userData = {
          username: this.registerForm.username,
          email: this.registerForm.account,
          password: this.registerForm.password,
          verificationCode: this.registerForm.code
        };
        
        const response = await axios.post(
          '/api/users/register',
          userData,
          { timeout: 30000 }
        );
        
        if (response.status === 201) {
          this.registeredUser = response.data;
          Message.success('注册成功！请选择您的用户类型');
          
          // 触发用户信息更新事件
          if (this.$EventBus) {
            this.$EventBus.$emit('userInfoUpdated', response.data);
          }
          
          this.currentPage = 'userType';
        } else {
          Message.error('注册失败，请重试');
        }
      } catch (error) {
        console.error('注册错误:', error);
        if (error.code === 'ECONNABORTED') {
          Message.error('注册请求超时，请检查网络连接');
        } else {
          Message.error(error.response?.data || '注册失败，请稍后重试');
        }
      } finally {
        this.loading = false;
      }
    },
    
    // 发送验证码 - 仅支持邮箱
    async sendVerificationCode() {
      const account = this.registerForm.account;
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
      
      if (!emailRegex.test(account)) {
        this.registerErrors.account = '请输入有效的邮箱地址';
        return;
      }
      
      this.isCodeButtonDisabled = true;
      this.startCountdown();
      
      try {
        const response = await axios.post(
          '/api/users/sendVerificationCode',
          { account: account },
          { timeout: 30000 }
        );
        
        if (response.status === 200) {
          Message.success('验证码已发送，请注意查收');
        } else {
          Message.error(response.data || '发送验证码失败');
        }
      } catch (error) {
        console.error('发送验证码错误:', error);
        if (error.code === 'ECONNABORTED') {
          Message.error('发送验证码请求超时，请检查网络');
        } else if (error.response && error.response.data) {
          Message.error(error.response.data);
        } else {
          Message.error('发送验证码失败，请检查网络');
        }
        this.resetCodeButton();
      }
    },
    
    // 验证码倒计时
    startCountdown() {
      const timer = setInterval(() => {
        this.countdown--;
        this.codeButtonText = `${this.countdown}秒后重发`;
        
        if (this.countdown <= 0) {
          clearInterval(timer);
          this.resetCodeButton();
        }
      }, 1000);
    },
    
    // 重置验证码按钮
    resetCodeButton() {
      this.isCodeButtonDisabled = false;
      this.codeButtonText = '发送验证码';
      this.countdown = 60;
    },
    
    // 检查密码强度
    checkPasswordStrength() {
      const password = this.registerForm.password;
      let strength = 0;
      
      if (password.length >= 6) strength++;
      if (password.match(/[A-Z]/)) strength++;
      if (password.match(/[0-9]/)) strength++;
      if (password.match(/[^A-Za-z0-9]/)) strength++;
      
      // 更新强度显示
      switch(strength) {
        case 0: case 1:
          this.passwordStrength = 25;
          this.passwordStrengthText = '弱';
          this.passwordStrengthColor = 'bg-red-500';
          break;
        case 2:
          this.passwordStrength = 50;
          this.passwordStrengthText = '中';
          this.passwordStrengthColor = 'bg-yellow-500';
          break;
        case 3:
          this.passwordStrength = 75;
          this.passwordStrengthText = '强';
          this.passwordStrengthColor = 'bg-blue-500';
          break;
        case 4:
          this.passwordStrength = 100;
          this.passwordStrengthText = '非常强';
          this.passwordStrengthColor = 'bg-green-500';
          break;
      }
    },
    
    // 提交用户类型
    async submitUserType() {
      if (!this.selectedUserType || !this.registeredUser) return;
      
      try {
        const response = await axios.post(
          '/api/users/applyUserType',
          {
            userId: this.registeredUser.id,
            targetUserType: this.selectedUserType
          },
          { timeout: 30000 }
        );
        
        if (response.status === 200) {
          Message.success(`已选择${this.getUserTypeText()}身份`);
          
          // 更新用户信息并触发事件
          const updatedUser = { ...this.registeredUser, userType: this.selectedUserType };
          localStorage.setItem('user', JSON.stringify(updatedUser));
          if (this.$EventBus) {
            this.$EventBus.$emit('userInfoUpdated', updatedUser);
          }
          
          if (this.selectedUserType === 'user') {
            Message.success('您的账号已激活，即将跳转到首页');
            setTimeout(() => {
              this.$router.push('/home');
            }, 1500);
          } else {
            Message.success(`您的${this.getUserTypeText()}申请已提交，我们将尽快审核`);
            setTimeout(() => {
              this.$router.push('/home');
            }, 1500);
          }
        } else {
          Message.error('提交失败，请稍后重试');
        }
      } catch (error) {
        console.error('用户类型申请错误:', error);
        if (error.code === 'ECONNABORTED') {
          Message.error('提交请求超时，请检查网络');
        } else {
          Message.error(error.response?.data || '提交失败，请稍后重试');
        }
      }
    },
    
    // 处理忘记密码点击
    handleForgotPassword() {
      this.currentPage = 'forgotPassword';
      this.resetForgotPasswordForm();
    },
    
    // 重置忘记密码表单
    resetForgotPasswordForm() {
      this.forgotPasswordForm = {
        email: '',
        code: '',
        newPassword: '',
        confirmPassword: ''
      };
      this.forgotPasswordErrors = {};
      this.forgotPasswordStrength = 0;
      this.forgotPasswordStrengthText = '弱';
      this.forgotPasswordStrengthColor = 'bg-red-500';
      this.resetForgotPasswordCodeButton();
      this.captchaDialogForm = {
        captcha: ''
      };
      this.captchaDialogVisible = false;
      this.captchaDialogLoading = false;
      this.captchaImageUrl = '';
      this.captchaKey = '';
    },

    // 显示图形验证码对话框
    async showCaptchaDialog() {
      // 如果按钮正在倒计时，不允许点击
      if (this.isForgotPasswordCodeButtonDisabled) {
        return;
      }
      
      // 验证邮箱格式
      if (!this.forgotPasswordForm.email) {
        Message.error('请输入邮箱地址');
        return;
      }
      
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
      if (!emailRegex.test(this.forgotPasswordForm.email)) {
        Message.error('请输入有效的邮箱地址');
        return;
      }
      
      // 显示对话框
      this.captchaDialogVisible = true;
      this.captchaDialogForm.captcha = '';
      this.captchaDialogLoading = true;
      
      // 加载图形验证码
      const captchaLoaded = await this.loadCaptcha();
      
      if (!captchaLoaded) {
        Message.error('验证码加载失败，请点击验证码图片刷新重试');
      }
      
      this.captchaDialogLoading = false;
    },

    // 验证图形验证码并发送邮箱验证码 - 修复超时问题
    async verifyCaptchaAndSendCode() {
      if (!this.captchaDialogForm.captcha) {
        Message.error('请输入图形验证码');
        return;
      }
      
      this.captchaDialogLoading = true;
      
      try {
        // 直接调用后端发送重置密码验证码接口
        const response = await axios.post(
          '/api/users/send-reset-password-code',
          {
            email: this.forgotPasswordForm.email,
            captcha: this.captchaDialogForm.captcha,
            captchaKey: this.captchaKey
          },
          {
            timeout: 30000 // 增加到30秒超时
          }
        );
        
        console.log('验证码发送响应:', response.data);
        
        if (response.data && response.data.success) {
          Message.success('验证码已发送到您的邮箱');
          
          // 关闭图形验证码对话框
          this.captchaDialogVisible = false;
          
          // 清除图形验证码输入
          this.captchaDialogForm.captcha = '';
          this.captchaKey = '';
          this.captchaImageUrl = '';
          
          // 开始忘记密码验证码倒计时
          this.startForgotPasswordCountdown();
        } else {
          Message.error(response.data?.message || '发送验证码失败');
          // 刷新图形验证码
          await this.refreshCaptcha();
        }
      } catch (error) {
        console.error('发送验证码错误:', error);
        let errorMessage = '发送验证码失败';
        
        if (error.code === 'ECONNABORTED') {
          errorMessage = '请求超时（30秒），请检查网络连接或稍后重试';
          // 清除当前输入的验证码
          this.captchaDialogForm.captcha = '';
          // 刷新图形验证码
          await this.refreshCaptcha();
        } else if (error.response && error.response.data) {
          if (typeof error.response.data === 'string') {
            errorMessage = error.response.data;
          } else if (error.response.data.message) {
            errorMessage = error.response.data.message;
          } else if (error.response.data.error) {
            errorMessage = error.response.data.error;
          }
        } else if (error.message && error.message.includes('Network Error')) {
          errorMessage = '网络错误，请检查连接';
          // 刷新图形验证码
          await this.refreshCaptcha();
        }
        
        Message.error(errorMessage);
      } finally {
        this.captchaDialogLoading = false;
      }
    },

    // 取消图形验证码对话框
    cancelCaptchaDialog() {
      this.captchaDialogVisible = false;
      this.captchaDialogForm.captcha = '';
      this.captchaDialogLoading = false;
      // 不重置验证码按钮状态，因为用户没有成功发送验证码
    },
    
    // 加载图形验证码（只使用后端真实验证码）
    async loadCaptcha() {
      try {
        // 添加时间戳防止缓存
        const timestamp = new Date().getTime();
        const response = await axios.get(`/api/users/captcha?t=${timestamp}`, {
          timeout: 10000 // 10秒超时，获取验证码应该很快
        });
        
        console.log('获取验证码响应:', response.data);
        
        if (response.data.key && response.data.image) {
          this.captchaKey = response.data.key;
          this.captchaImageUrl = response.data.image;
          console.log('图形验证码加载成功，key:', this.captchaKey);
          return true;
        } else {
          console.error('获取图形验证码失败，响应数据:', response.data);
          Message.error('获取图形验证码失败');
          return false;
        }
      } catch (error) {
        console.error('加载图形验证码失败:', error);
        let errorMessage = '加载验证码失败';
        
        if (error.code === 'ECONNABORTED') {
          errorMessage = '验证码加载超时，请检查网络';
        } else if (error.message && error.message.includes('Network Error')) {
          errorMessage = '网络错误，请检查连接';
        }
        
        Message.error(errorMessage);
        return false;
      }
    },
    
    // 刷新图形验证码
    async refreshCaptcha() {
      this.captchaDialogLoading = true;
      this.captchaDialogForm.captcha = '';
      
      try {
        const success = await this.loadCaptcha();
        if (!success) {
          Message.error('刷新验证码失败，请重试');
        }
      } catch (error) {
        console.error('刷新验证码失败:', error);
        Message.error('刷新验证码失败');
      } finally {
        this.captchaDialogLoading = false;
      }
    },
    
    // 开始忘记密码验证码倒计时
    startForgotPasswordCountdown() {
      // 清除现有定时器
      if (this.forgotPasswordTimer) {
        clearInterval(this.forgotPasswordTimer);
      }
      
      this.isForgotPasswordCodeButtonDisabled = true;
      this.forgotPasswordCountdown = 60;
      this.forgotPasswordCodeButtonText = `${this.forgotPasswordCountdown}秒后重发`;
      
      this.forgotPasswordTimer = setInterval(() => {
        this.forgotPasswordCountdown--;
        this.forgotPasswordCodeButtonText = `${this.forgotPasswordCountdown}秒后重发`;
        
        if (this.forgotPasswordCountdown <= 0) {
          clearInterval(this.forgotPasswordTimer);
          this.resetForgotPasswordCodeButton();
        }
      }, 1000);
    },
    
    // 重置忘记密码验证码按钮
    resetForgotPasswordCodeButton() {
      this.isForgotPasswordCodeButtonDisabled = false;
      this.forgotPasswordCodeButtonText = '发送验证码';
      this.forgotPasswordCountdown = 60;
      
      // 清除定时器
      if (this.forgotPasswordTimer) {
        clearInterval(this.forgotPasswordTimer);
        this.forgotPasswordTimer = null;
      }
    },
    
    // 检查忘记密码密码强度
    checkForgotPasswordStrength() {
      const password = this.forgotPasswordForm.newPassword;
      let strength = 0;
      
      if (password.length >= 6) strength++;
      if (password.match(/[A-Z]/)) strength++;
      if (password.match(/[0-9]/)) strength++;
      if (password.match(/[^A-Za-z0-9]/)) strength++;
      
      // 更新强度显示
      switch(strength) {
        case 0: case 1:
          this.forgotPasswordStrength = 25;
          this.forgotPasswordStrengthText = '弱';
          this.forgotPasswordStrengthColor = 'bg-red-500';
          break;
        case 2:
          this.forgotPasswordStrength = 50;
          this.forgotPasswordStrengthText = '中';
          this.forgotPasswordStrengthColor = 'bg-yellow-500';
          break;
        case 3:
          this.forgotPasswordStrength = 75;
          this.forgotPasswordStrengthText = '强';
          this.forgotPasswordStrengthColor = 'bg-blue-500';
          break;
        case 4:
          this.forgotPasswordStrength = 100;
          this.forgotPasswordStrengthText = '非常强';
          this.forgotPasswordStrengthColor = 'bg-green-500';
          break;
      }
    },
    
    // 处理忘记密码提交
    async handleForgotPasswordSubmit() {
      console.log('=== 开始重置密码流程 ===');
      console.log('表单数据:', this.forgotPasswordForm);
      
      this.forgotPasswordErrors = {};
      let isValid = true;
      
      // 验证邮箱
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
      if (!emailRegex.test(this.forgotPasswordForm.email)) {
        this.forgotPasswordErrors.email = '请输入有效的邮箱地址';
        isValid = false;
      }
      
      // 验证验证码
      if (this.forgotPasswordForm.code.length !== 6) {
        this.forgotPasswordErrors.code = '验证码长度为6位';
        isValid = false;
      }
      
      // 验证密码
      if (this.forgotPasswordForm.newPassword.length < 6) {
        this.forgotPasswordErrors.newPassword = '密码长度至少为6位';
        isValid = false;
      }
      
      if (this.forgotPasswordForm.newPassword !== this.forgotPasswordForm.confirmPassword) {
        this.forgotPasswordErrors.confirmPassword = '两次输入的密码不一致';
        isValid = false;
      }
      
      console.log('表单验证结果:', { isValid, errors: this.forgotPasswordErrors });
      
      if (!isValid) return;
      
      this.forgotPasswordLoading = true;
      try {
        console.log('准备调用重置密码API...');
        console.log('请求URL:', '/api/users/reset-password');
        console.log('请求参数:', {
          email: this.forgotPasswordForm.email,
          verificationCode: this.forgotPasswordForm.code,
          newPassword: '********' // 密码脱敏
        });
        
        // 调用后端重置密码接口
        const response = await axios.post(
          '/api/users/reset-password',
          {
            email: this.forgotPasswordForm.email,
            verificationCode: this.forgotPasswordForm.code,
            newPassword: this.forgotPasswordForm.newPassword
          },
          { timeout: 30000 }
        );

        console.log('重置密码响应:', response.data);

        if (response.data && response.data.success) {
          console.log('密码重置成功！');
          Message.success('密码重置成功！');
          this.currentPage = 'login';
          this.resetForgotPasswordForm();
        } else {
          // 显示后端返回的具体错误信息
          const errorMsg = response.data?.message || '重置密码失败，请重试';
          console.log('密码重置失败:', errorMsg);
          Message.error(errorMsg);
        }
      } catch (error) {
        console.error('重置密码错误:', error);
        let errorMessage = '重置密码失败';
        if (error.response && error.response.data) {
          errorMessage = error.response.data?.message || error.response.data || errorMessage;
        }
        console.log('最终错误消息:', errorMessage);
        Message.error(errorMessage);
      } finally {
        console.log('=== 重置密码流程结束 ===');
        this.forgotPasswordLoading = false;
      }
    },
    
    // 获取用户类型文本
    getUserTypeText() {
      switch(this.selectedUserType) {
        case 'user': return '普通用户';
        case 'musician': return '音乐人';
        case 'merchant': return '商家';
        default: return '';
      }
    },
    
    // 初始化音频可视化
    initVisualizer() {
      const visualizerBg = document.querySelector('.visualizer-bg');
      let scale = 1;
      let growing = true;
      
      setInterval(() => {
        if (growing) {
          scale += 0.001;
          if (scale >= 1.05) growing = false;
        } else {
          scale -= 0.001;
          if (scale <= 0.95) growing = true;
        }
        
        if (visualizerBg) {
          visualizerBg.style.transform = `scale(${scale})`;
        }
      }, 30);
    }
  }
};
</script>

<style scoped>
/* 引入原HTML中的样式 */
@layer utilities {
  .text-gradient {
    background-clip: text;
    -webkit-background-clip: text;
    color: transparent;
    background-image: linear-gradient(to right, #3b82f6, #9333ea);
  }
  .bg-gradient-primary {
  background: linear-gradient(to right, #3b82f6, #9333ea);
  }
  .input-focus {
    border-color: #3b82f6;
    box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.2);
    outline: none;
  }
  .card-hover {
    box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1), 0 4px 6px -2px rgba(0, 0, 0, 0.05);
    transform: translateY(-0.25rem);
    transition: all 0.3s ease;
  }
  .btn-primary {
    background: linear-gradient(to right, #1a2b6d, #9f4dca);
    color: #fff;
    font-weight: 500;
    padding: 0.5rem 1rem;
    border-radius: 0.5rem;
    transition: all 0.3s ease;
    box-shadow: 0 4px 6px -1px rgba(59, 130, 246, 0.2), 0 2px 4px -2px rgba(59, 130, 246, 0.2);
  }
  .btn-primary:hover {
    box-shadow: 0 10px 15px -3px rgba(59, 130, 246, 0.3), 0 4px 6px -4px rgba(59, 130, 246, 0.3);
    transform: translateY(-0.125rem);
  }
  .btn-primary:focus {
    outline: none;
    box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.5);
  }
  .btn-secondary {
    background-color: white;
    color: #2563eb;
    font-weight: 500;
    padding: 0.5rem 1rem;
    border-radius: 0.5rem;
    border: 1px solid #2563eb;
    transition: all 0.3s ease;
    outline: none;
  }
  .btn-secondary:hover {
    background-color: #eff6ff;
  }
  .btn-secondary:focus {
    box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.3);
  }
  .form-input {
    width: 100%;
    padding: 0.5rem 1rem;
    border-radius: 0.5rem;
    border: 1px solid #d1d5db;
    transition: all 0.3s ease;
    outline: none;
    box-shadow: 0 0 0 2px transparent;
  }
  .form-input:focus {
    border-color: #9f4dca;
    box-shadow: 0 0 0 2px rgba(159, 77, 202, 0.3);
  }
  .form-label {
    display: block;
    font-size: 0.875rem;
    font-weight: 500;
    color: #374151;
    margin-bottom: 0.25rem;
  }
  .form-group {
    margin-bottom: 1rem;
  }
  .error-text {
    color: #ef4444;
    font-size: 0.875rem;
    margin-top: 0.25rem;
  }
  .success-text {
    color: #10b981;
    font-size: 0.875rem;
    margin-top: 0.25rem;
  }
}


/* 自定义样式 */
.visualizer-container {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  overflow: hidden;
  z-index: -1;
}

.visualizer-bg {
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: 0.8;
  transition: transform 0.3s ease;
}

.visualizer-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(to right, rgba(15, 23, 42, 0.8), rgba(15, 23, 42, 0.6));
}

.form-container {
  background-color: white;
  border-radius: 1rem 0 0 1rem;
  box-shadow: -10px 0 25px -5px rgba(0, 0, 0, 0.1);
  max-height: 100%;
  overflow-y: auto;
}

.page {
  transition: all 0.5s ease-in-out;
}

.user-type-card {
  border-radius: 1rem;
  overflow: hidden;
  transition: all 0.3s ease;
  cursor: pointer;
  border: 2px solid transparent;
}

.user-type-card.selected {
  border-color: #9f4dca;
  box-shadow: 0 0 15px rgba(159, 77, 202, 0.3);
}

.sound-wave {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 60px;
  gap: 3px;
}

.sound-wave span {
  display: block;
  width: 3px;
  height: 100%;
  background: linear-gradient(to bottom, #9f4dca, #1a2b6d);
  border-radius: 3px;
  animation: sound-wave-animation 1.2s ease-in-out infinite;
}

.sound-wave span:nth-child(2n) {
  animation-delay: 0.2s;
}

.sound-wave span:nth-child(3n) {
  animation-delay: 0.4s;
}

.sound-wave span:nth-child(4n) {
  animation-delay: 0.6s;
}

.sound-wave span:nth-child(5n) {
  animation-delay: 0.8s;
}

@keyframes sound-wave-animation {
  0%, 100% {
    height: 10px;
  }
  50% {
    height: 40px;
  }
}

/* 图形验证码相关样式 */
.captcha-dialog-content {
  text-align: center;
}

.captcha-dialog-content p {
  margin-bottom: 15px;
  color: #666;
}

.captcha-container {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.captcha-input {
  flex: 1;
}

.captcha-image {
  width: 120px;
  height: 40px;
  border: 1px solid #ddd;
  border-radius: 4px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #f8f9fa;
}

.captcha-image:hover {
  background-color: #f0f0f0;
}

.captcha-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .auth-container {
    flex-direction: column;
    height: 100vh;
    min-height: 100vh;
    border-radius: 0;
  }
  
  .brand-container {
    width: 100% !important;
    height: 40vh;
    min-height: 300px;
  }
  
  .form-container {
    width: 100% !important;
    height: auto;
    min-height: 60vh;
    max-height: 80vh;
    border-radius: 1rem 1rem 0 0;
    top: auto;
    right: 0;
    left: 0;
    bottom: 0;
    box-shadow: 0 -10px 25px -5px rgba(0, 0, 0, 0.1);
  }
  
  .captcha-container {
    flex-direction: column;
  }
  
  .captcha-image {
    width: 100%;
    margin-top: 10px;
  }
}
</style>