<template>
  <div class="personal-view">
    <!-- 页面标题区域 -->
    <div class="page-header">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">个人中心</h1>
          <p class="page-description">管理您的个人信息、安全设置和角色功能</p>
        </div>
      </div>
    </div>

    <!-- 主内容区域 -->
    <div class="content-section">
      <div class="main-grid">
        <!-- 左侧主内容 -->
        <div class="main-content">
          <!-- 基本信息卡片 -->
          <div class="profile-card">
            <h2 class="card-title">基本信息</h2>
            <div class="form-grid">
              <div class="form-field">
                <label>用户名</label>
                <input 
                  type="text" 
                  placeholder="请输入用户名" 
                  v-model="userInfo.username" 
                  class="form-control"
                  @input="validateUsername"
                  :readonly="!isEditing"
                >
                <div v-if="usernameError" class="error-message">{{ usernameError }}</div>
                <div v-if="usernameValid && userInfo.username" class="success-message">用户名格式正确</div>
              </div>
              <div class="form-field">
                <label>电子邮箱</label>
                <input 
                  type="email" 
                  placeholder="请输入邮箱" 
                  v-model="userInfo.email" 
                  class="form-control" 
                  readonly
                >
                <div class="form-hint">邮箱用于登录，不可修改</div>
              </div>
              <div class="form-field">
                <label>手机号码</label>
                <div v-if="isEditing">
                  <input 
                    type="tel" 
                    placeholder="请输入11位手机号" 
                    v-model="userInfo.phone" 
                    class="form-control" 
                    maxlength="11"
                    @input="validatePhoneNumber"
                  >
                  <div v-if="phoneNumberError" class="error-message">{{ phoneNumberError }}</div>
                  <div v-if="phoneNumberValid && userInfo.phone" class="success-message">手机号格式正确</div>
                </div>
                <div v-else class="phone-field">
                  <div v-if="userInfo.phone" class="phone-binded">
                    <div class="phone-status">
                      <i class="el-icon-success"></i>
                      <span class="binded-text">已绑定</span>
                    </div>
                    <div class="phone-number">{{ userInfo.phone }}</div>
                  </div>
                  <div v-else class="phone-unbind">
                    <div class="unbind-info">
                      <i class="el-icon-info"></i>
                      <span class="unbind-text">未绑定手机号</span>
                    </div>
                  </div>
                  <div class="phone-tips">
                    <i class="el-icon-info"></i>
                    绑定手机号后，可以使用手机号登录系统
                  </div>
                </div>
              </div>

            </div>
            <div class="form-actions">
              <!-- 未编辑状态显示修改按钮 -->
              <button 
                v-if="!isEditing" 
                class="btn primary" 
                @click="startEdit"
              >
                修改
              </button>
              <!-- 编辑状态显示保存和取消按钮 -->
              <template v-else>
                <button 
                  class="btn primary" 
                  @click="saveProfile" 
                  :disabled="isSaving || !usernameValid || !phoneNumberValid"
                >
                  <i v-if="isSaving" class="el-icon-loading"></i>
                  <span v-if="isSaving">保存中...</span>
                  <span v-else>保存修改</span>
                </button>
                <button class="btn secondary" @click="cancelEdit">取消</button>
              </template>
            </div>
          </div>

          <!-- 音乐人专属内容 -->
          <div v-if="shouldShowMusicianContent" class="musician-content">
            <!-- 创作概览卡片 -->


            <!-- 快速创作操作 -->
            <div class="quick-creation-card">
              <h3 class="card-title">快速创作</h3>
              <div class="creation-actions">
                <button class="creation-btn primary" @click="uploadSong">
                  <i class="el-icon-upload2"></i>
                  <span>上传歌曲</span>
                </button>
              </div>
            </div>

            <!-- 最近作品 -->
            <div class="recent-works-card">
              <div class="card-header">
                <h3 class="card-title">最近作品</h3>
                <button class="link-btn" @click="viewAllWorks">查看全部</button>
              </div>
              <div v-if="loadingRecentWorks" class="loading-works">
                <i class="el-icon-loading"></i> 加载中...
              </div>
              <div v-else-if="recentWorks.length === 0" class="empty-works">
                <p>暂无作品，快去上传吧~</p>
              </div>
              <div v-else class="works-list">
                <div class="work-item" v-for="(work, index) in recentWorks" :key="work.id" @click="playWork(work)">
                  <div class="work-index">{{ index + 1 }}</div>
                  <div class="work-cover">
                    <img :src="work.cover" :alt="work.title">
                  </div>
                  <div class="work-info">
                    <h4 class="work-title">{{ work.title }}</h4>
                    <p class="work-artist">音乐人</p>
                  </div>
                </div>
              </div>
            </div>
            

          </div>

          <!-- 商家专属内容 -->
          <div v-if="shouldShowMerchantContent" class="merchant-card">
            <h2 class="card-title">商家后台</h2>
            
            <!-- 商家申请待审核 -->
            <div v-if="userInfo.typeApplyStatus === 'pending' && userInfo.userType !== 'official_merchant' && !userInfo.shopName && !(shopInfo && shopInfo.shopName)" class="apply-status-section pending">
              <div class="status-icon pending">
                <i class="el-icon-time"></i>
              </div>
              <div class="status-content">
                <h3 class="status-title">商家申请审核中</h3>
                <p class="status-description">您的商家申请正在审核中，请耐心等待。审核通过后，您可以申请开店。</p>
              </div>
            </div>
            
            <!-- 商家申请被拒绝 -->
            <div v-else-if="userInfo.typeApplyStatus === 'rejected' && userInfo.userType !== 'official_merchant'" class="apply-status-section rejected">
              <div class="status-icon rejected">
                <i class="el-icon-close"></i>
              </div>
              <div class="status-content">
                <h3 class="status-title">商家申请未通过</h3>
                <p class="status-description">很抱歉，您的商家申请未通过审核。您可以重新提交申请。</p>
                <button class="btn primary" @click="applyForMerchant">
                  <i class="el-icon-s-shop"></i>
                  重新申请成为商家
                </button>
              </div>
            </div>
            
            <!-- 商家申请通过或官方商家，但未申请开店且无店铺 -->
            <div v-else-if="(userInfo.typeApplyStatus === 'approved' || userInfo.userType === 'official_merchant') && !shopApplicationStatus && !userInfo.shopName && !(shopInfo && shopInfo.shopName)" class="no-shop-section">
              <div class="no-shop-icon">
                <i class="el-icon-info"></i>
              </div>
              <div class="no-shop-content">
                <h3 class="no-shop-title">您已成为商家用户</h3>
                <p class="no-shop-description">恭喜您成为商家用户！现在可以申请开店，开启您的店铺之旅</p>
                <button class="btn primary apply-shop-btn" @click="applyShopDialogVisible = true">
                  <i class="el-icon-s-shop"></i>
                  立即申请开店
                </button>
              </div>
            </div>
            
            <!-- 店铺申请审核中 -->
            <div v-else-if="shopApplicationStatus === 'pending'" class="apply-status-section pending">
              <div class="status-icon pending">
                <i class="el-icon-time"></i>
              </div>
              <div class="status-content">
                <h3 class="status-title">店铺申请审核中</h3>
                <p class="status-description">您的店铺申请正在审核中，请耐心等待。审核通过后，您将获得店铺管理权限。</p>
              </div>
            </div>
            
            <!-- 店铺申请被拒绝 -->
            <div v-else-if="shopApplicationStatus === 'rejected'" class="apply-status-section rejected">
              <div class="status-icon rejected">
                <i class="el-icon-close"></i>
              </div>
              <div class="status-content">
                <h3 class="status-title">店铺申请未通过</h3>
                <p class="status-description">很抱歉，您的店铺申请未通过审核。您可以重新提交申请。</p>
                <button class="btn primary apply-shop-btn" @click="applyShopDialogVisible = true">
                  <i class="el-icon-s-shop"></i>
                  重新申请开店
                </button>
              </div>
            </div>
            
            <!-- 已有店铺或店铺申请已通过 -->
            <div v-else-if="shopApplicationStatus === 'approved' || userInfo.shopName || (shopInfo && shopInfo.shopName)" class="shop-name-section">
              <div class="shop-name-header">
                <i class="el-icon-s-shop"></i>
                <h3 class="shop-name-title">我的店铺</h3>
              </div>
              <div class="shop-name-details">
                <span class="shop-name-label">店铺名称：</span>
                <span class="shop-name-value">{{ shopInfo.shopName || userInfo.shopName || '我的店铺' }}</span>
              </div>
              <div v-if="shopInfo.shopDesc" class="shop-desc">
                <span class="shop-desc-label">店铺描述：</span>
                <span class="shop-desc-value">{{ shopInfo.shopDesc }}</span>
              </div>
              <div v-if="shopInfo.createTime" class="shop-create-time">
                <i class="el-icon-time"></i>
                <span>创建时间：{{ formatShopCreateTime(shopInfo.createTime) }}</span>
              </div>
            </div>
            
            <!-- 商家申请通过或官方商家，但未申请开店且无店铺 -->
            <div v-else-if="!shopApplicationStatus && !userInfo.shopName && !(shopInfo && shopInfo.shopName)" class="no-shop-section">
              <div class="no-shop-icon">
                <i class="el-icon-info"></i>
              </div>
              <div class="no-shop-content">
                <h3 class="no-shop-title">欢迎，商家用户！</h3>
                <p class="no-shop-description">请先申请开店，完成店铺设置后即可使用商家全部功能</p>
                <button class="btn primary apply-shop-btn" @click="applyShopDialogVisible = true">
                  <i class="el-icon-s-shop"></i>
                  立即申请开店
                </button>
              </div>
            </div>
            
            <!-- 已有店铺或店铺申请已通过 -->
            <div v-else class="shop-name-section">
              <div class="shop-name-header">
                <i class="el-icon-s-shop"></i>
                <h3 class="shop-name-title">我的店铺</h3>
              </div>
              <div class="shop-name-details">
                <span class="shop-name-label">店铺名称：</span>
                <span class="shop-name-value">{{ shopInfo.shopName || userInfo.shopName || '我的店铺' }}</span>
              </div>
              <div v-if="shopInfo.shopDesc" class="shop-desc">
                <span class="shop-desc-label">店铺描述：</span>
                <span class="shop-desc-value">{{ shopInfo.shopDesc }}</span>
              </div>
              <div v-if="shopInfo.createTime" class="shop-create-time">
                <i class="el-icon-time"></i>
                <span>创建时间：{{ formatShopCreateTime(shopInfo.createTime) }}</span>
              </div>
            </div>
            
            <!-- 只有店铺申请通过后才显示进入后台按钮和统计信息 -->
            <div v-if="shopApplicationStatus === 'approved' || userInfo.shopName || (shopInfo && shopInfo.shopName)" class="card-actions">
              <button class="btn primary merchant-primary-btn" @click="enterMerchantDashboard">
                <i class="el-icon-s-platform"></i>
                进入商家后台
              </button>
            </div>
            
            <!-- 商家统计信息 -->
            <div v-if="shopApplicationStatus === 'approved' || userInfo.shopName || (shopInfo && shopInfo.shopName)" class="stats-grid merchant-stats-grid">
              <div v-if="loadingMerchantStats" class="stats-loading">
                <i class="el-icon-loading"></i>
                <span>加载中...</span>
              </div>
              <div class="stat-item merchant-stat-item">
                <div class="stat-icon"><i class="el-icon-s-order"></i></div>
                <div class="stat-value">{{ merchantStats.totalOrders }}</div>
                <div class="stat-label">总订单</div>
              </div>
              <div class="stat-item merchant-stat-item">
                <div class="stat-icon"><i class="el-icon-s-finance"></i></div>
                <div class="stat-value">{{ merchantStats.totalRevenue }}</div>
                <div class="stat-label">总收入</div>
              </div>
              <div class="stat-item merchant-stat-item">
                <div class="stat-icon"><i class="el-icon-goods"></i></div>
                <div class="stat-value">{{ merchantStats.activeProducts }}</div>
                <div class="stat-label">在售商品</div>
              </div>

            </div>
            
            <!-- 商家快捷操作 -->
            <div v-if="shopApplicationStatus === 'approved' || userInfo.shopName || (shopInfo && shopInfo.shopName)" class="quick-actions merchant-quick-actions">
              <button class="action-btn merchant-action-btn" @click="manageProducts">
                <i class="el-icon-goods"></i>
                <span>商品管理</span>
              </button>
              <button class="action-btn merchant-action-btn" @click="manageOrders">
                <i class="el-icon-document"></i>
                <span>订单管理</span>
              </button>
              <button class="action-btn merchant-action-btn" @click="shopSettings">
                <i class="el-icon-setting"></i>
                <span>店铺设置</span>
              </button>
              <button class="action-btn merchant-action-btn" @click="viewStatistics">
                <i class="el-icon-data-analysis"></i>
                <span>数据统计</span>
              </button>
            </div>
          </div>
          
          <!-- 开店申请对话框 -->
          <el-dialog
            title="申请开店"
            :visible.sync="applyShopDialogVisible"
            width="500px"
            center
            @close="resetApplyShopForm"
          >
            <div class="apply-shop-form">
              <el-form :model="applyShopForm" label-width="100px">
                <el-form-item label="店铺名称" required>
                  <el-input
                    v-model="applyShopForm.shopName"
                    placeholder="请输入店铺名称"
                    maxlength="50"
                    show-word-limit
                  ></el-input>
                </el-form-item>
              </el-form>
            </div>
            <span slot="footer" class="dialog-footer">
              <el-button @click="applyShopDialogVisible = false">取消</el-button>
              <el-button type="primary" :loading="applyShopLoading" @click="applyForShop">
                提交申请
              </el-button>
            </span>
          </el-dialog>

          <!-- 审核中提示 -->
          <div v-if="isApplying && !userInfo.shopName && !(shopInfo && shopInfo.shopName)" class="apply-pending-card">
            <h2 class="card-title">角色申请状态</h2>
            <div class="apply-status">
              <div class="status-icon">
                <i class="el-icon-time"></i>
              </div>
              <div class="status-content">
                <h3>您的{{ applyRoleName }}申请正在审核中</h3>
                <p>管理员正在审核您的{{ applyRoleName }}申请，请耐心等待。审核通过后，您将获得{{ applyRoleName }}相关功能权限。</p>
              </div>
            </div>
          </div>

          <!-- 审核拒绝提示 -->
          <div v-if="isApplyRejected" class="apply-rejected-card">
            <h2 class="card-title">角色申请状态</h2>
            <div class="apply-status">
              <div class="status-icon">
                <i class="el-icon-close"></i>
              </div>
              <div class="status-content">
                <h3>您的{{ applyRoleName }}申请未通过</h3>
                <p>很抱歉，您的{{ applyRoleName }}申请未通过审核。您可以重新提交申请或联系管理员了解详情。</p>
                <button class="btn primary" @click="reapply">重新申请</button>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧侧边栏 -->
        <div class="sidebar">
          <!-- 头像卡片 -->
          <div class="profile-header-card">
            <div class="avatar-container">
              <div class="avatar-wrapper">
                <el-avatar 
                  :size="120" 
                  :src="avatarSrc" 
                  class="user-avatar"
                  @error="handleAvatarError"
                >{{ avatarFallback }}</el-avatar>
                <div class="avatar-overlay" @click="changeAvatar">
                  <i class="el-icon-camera"></i>
                </div>
                <div v-if="isUploadingAvatar" class="avatar-uploading">
                  <i class="el-icon-loading"></i>
                  <span>上传中...</span>
                </div>
              </div>
              <el-button 
                type="primary" 
                size="small"
                class="change-avatar-btn" 
                @click="changeAvatar"
                :disabled="isUploadingAvatar"
              >
                <i v-if="isUploadingAvatar" class="el-icon-loading"></i>
                <span v-if="isUploadingAvatar">上传中...</span>
                <span v-else>更换头像</span>
              </el-button>
            </div>
            <div class="user-info">
              <h3 class="user-name">{{ userInfo.username || '用户' }}</h3>
              <p class="user-role" :class="{ 'official-merchant': isOfficialMerchant }">{{ roleDisplayName }}</p>
              <div class="user-login-info">
                <div class="login-method">
                  <i class="el-icon-message"></i>
                  <span>邮箱登录</span>
                  <span class="status-indicator status-enabled">
                    <i class="el-icon-check"></i>
                  </span>
                </div>
                <div v-if="userInfo.phone" class="login-method">
                  <i class="el-icon-phone"></i>
                  <span>手机登录</span>
                  <span class="status-indicator status-enabled">
                    <i class="el-icon-check"></i>
                  </span>
                </div>
              </div>
            </div>
          </div>

          <!-- 快捷导航 -->
          <div class="shortcut-nav">
            <h3 class="card-title">快捷导航</h3>
            <div class="nav-list">
              <div class="nav-item" @click="goTo('notifications')">
                <i class="el-icon-bell"></i>
                <span>通知中心</span>
              </div>
              <div class="nav-item" @click="goTo('messages')">
                <i class="el-icon-chat-dot-round"></i>
                <span>私信聊天</span>
              </div>
              <div class="nav-item" @click="goTo('favorites')">
                <i class="el-icon-star-on"></i>
                <span>我的喜欢</span>
              </div>
              <div class="nav-item" @click="goTo('recent')">
                <i class="el-icon-time"></i>
                <span>最近听歌</span>
              </div>
              <div class="nav-item" @click="goTo('following')">
                <i class="el-icon-user-solid"></i>
                <span>我的关注</span>
              </div>
              <div class="nav-item" @click="goTo('orders')">
                <i class="el-icon-document"></i>
                <span>我的订单</span>
              </div>
              <div class="nav-item" @click="goTo('cart')">
                <i class="el-icon-shopping-cart-full"></i>
                <span>购物车</span>
              </div>
            </div>
          </div>

          <!-- 用户申请组件 -->
          <div v-if="shouldShowApplyCard" class="apply-card">
            <h3 class="card-title">角色申请</h3>
            <div class="apply-content">
              <p class="apply-description">申请成为音乐人或商家，解锁更多功能</p>
              
              <!-- 音乐人申请 -->
              <div class="apply-option">
                <div class="apply-info">
                  <i class="el-icon-headset apply-icon"></i>
                  <div class="apply-details">
                    <h4 class="apply-title">音乐人</h4>
                    <p class="apply-benefits">上传歌曲、创建专辑</p>
                  </div>
                </div>
                <button 
                  class="btn apply-btn" 
                  :class="{ 'primary': !isApplyingMusician, 'secondary': isApplyingMusician }"
                  @click="applyForMusician"
                  :disabled="isApplyingMusician || isApplyingMerchant"
                >
                  <i v-if="isApplyingMusician" class="el-icon-loading"></i>
                  <span>{{ isApplyingMusician ? '申请中...' : '立即申请' }}</span>
                </button>
              </div>
              
              <!-- 商家申请 -->
              <div class="apply-option">
                <div class="apply-info">
                  <i class="el-icon-s-shop apply-icon"></i>
                  <div class="apply-details">
                    <h4 class="apply-title">商家</h4>
                    <p class="apply-benefits">销售商品、管理订单、数据分析</p>
                  </div>
                </div>
                <button 
                  class="btn apply-btn" 
                  :class="{ 'primary': !isApplyingMerchant, 'secondary': isApplyingMerchant }"
                  @click="applyForMerchant"
                  :disabled="isApplyingMerchant || isApplyingMusician"
                >
                  <i v-if="isApplyingMerchant" class="el-icon-loading"></i>
                  <span>{{ isApplyingMerchant ? '申请中...' : '立即申请' }}</span>
                </button>
              </div>
              
              <div class="apply-note">
                <i class="el-icon-info"></i>
                <span>申请后需要管理员审核，通常1-3个工作日内完成</span>
              </div>
            </div>
          </div>



          <!-- 下载记录 -->
          <div class="activity-card">
            <h3 class="card-title">下载记录</h3>
            <div class="download-record-section">
              <p class="download-hint">查看您的所有下载记录</p>
              <button class="btn primary" @click="showDownloadRecordDialog = true">
                <i class="el-icon-download"></i>
                查看下载记录
              </button>
            </div>
          </div>
          

        </div>
      </div>
    </div>

    <!-- 绑定手机号对话框 -->
    <el-dialog
      :title="phoneDialogTitle"
      :visible.sync="showBindPhoneDialog"
      width="480px"
      :close-on-click-modal="false"
      @close="resetPhoneDialog"
      class="custom-phone-dialog"
      :before-close="handleDialogClose"
    >
      <div class="phone-dialog-content">
        <div class="dialog-header">
          <i class="el-icon-mobile-phone dialog-icon"></i>
          <h3 class="dialog-subtitle">
            {{ phoneDialogAction }}手机号后，可以使用手机号+密码登录系统
          </h3>
        </div>
        
        <div class="form-field">
          <div class="field-wrapper">
            <div class="field-label">手机号码</div>
            <div class="phone-input-wrapper">
              <span class="country-code">+86</span>
              <input
                type="tel"
                v-model="phoneForm.phone"
                placeholder="请输入11位手机号"
                maxlength="11"
                class="form-control phone-input"
                @input="validatePhone"
              />
            </div>
            <div v-if="phoneError" class="error-message">{{ phoneError }}</div>
            <div v-if="phoneValid && phoneForm.phone" class="success-message">手机号格式正确</div>
          </div>
        </div>
      </div>
      
      <div slot="footer" class="dialog-footer">
        <button class="btn secondary" @click="cancelBindPhone">取消</button>
        <button 
          class="btn primary" 
          @click="confirmBindPhone" 
          :disabled="!canSubmitPhone || isBinding"
        >
          <i v-if="isBinding" class="el-icon-loading"></i>
          <span>{{ isBinding ? '处理中...' : '确认' + phoneDialogAction }}</span>
        </button>
      </div>
    </el-dialog>

    <!-- 头像上传对话框 -->
    <input
      type="file"
      ref="avatarInput"
      style="display: none"
      accept="image/*"
      @change="onAvatarSelected"
    />

    <!-- 下载记录对话框 -->
    <el-dialog
      title="我的下载记录"
      :visible.sync="showDownloadRecordDialog"
      width="1200px"
      :close-on-click-modal="false"
      class="custom-download-dialog"
      @open="loadDownloadHistory"
    >
      <div class="download-dialog-content">
        <!-- 下载统计 -->
        <div v-if="downloadStats.total > 0" class="download-stats">
          <div class="stat-item">
            <span class="stat-label">总下载数：</span>
            <span class="stat-value">{{ downloadStats.total }}</span>
          </div>
          <div class="stat-item">
            <span class="stat-label">成功下载：</span>
            <span class="stat-value">{{ downloadStats.success }}</span>
          </div>
          <div class="stat-item">
            <span class="stat-label">失败下载：</span>
            <span class="stat-value">{{ downloadStats.failed }}</span>
          </div>
        </div>
        
        <!-- 操作按钮 -->
        <div class="download-actions" v-if="downloadRecords.length > 0">
          <el-button 
            type="primary" 
            size="small" 
            :loading="isRefreshing" 
            @click="loadDownloadHistory"
          >
            <i class="el-icon-refresh"></i> 刷新
          </el-button>
          <el-button 
            type="danger" 
            size="small" 
            :loading="isClearing" 
            @click="clearAllDownloads"
            v-if="downloadRecords.length > 0"
          >
            <i class="el-icon-delete"></i> 清空下载记录
          </el-button>
        </div>
        
        <div class="download-table-wrapper">
          <el-table
            :data="downloadRecords"
            stripe
            border
            style="width: 100%"
            :header-cell-style="{ 'background-color': '#F8FAFC', 'font-weight': 'bold' }"
            v-loading="isLoading"
          >
            <el-table-column label="歌曲信息" min-width="250">
              <template slot-scope="scope">
                <div class="song-info-cell">
                  <div class="song-cover-small">
                    <img :src="scope.row.coverUrl || 'https://picsum.photos/50/50?random=1'" :alt="scope.row.songName">
                  </div>
                  <div class="song-details">
                    <div class="song-name">{{ scope.row.songName || '未知歌曲' }}</div>
                    <div class="song-artist">{{ scope.row.artist || '未知歌手' }}</div>
                    <div class="song-album" v-if="scope.row.album">{{ scope.row.album }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            
            <el-table-column label="下载信息" min-width="200">
              <template slot-scope="scope">
                <div class="download-info">
                  <div class="download-time">
                    <i class="el-icon-time"></i>
                    {{ scope.row.downloadTimeFormatted || scope.row.downloadTime }}
                  </div>
                  <div class="file-info">
                    <span v-if="scope.row.fileSize" class="file-size">
                      <i class="el-icon-document"></i>
                      {{ formatFileSize(scope.row.fileSize) }}
                    </span>
                    <span v-if="scope.row.format" class="file-format">
                      <i class="el-icon-files"></i>
                      {{ scope.row.format.toUpperCase() }}
                    </span>
                  </div>
                </div>
              </template>
            </el-table-column>
            
            <el-table-column label="状态" width="100">
              <template slot-scope="scope">
                <el-tag 
                  :type="scope.row.success ? 'success' : 'danger'" 
                  size="small"
                >
                  {{ scope.row.success ? '成功' : '失败' }}
                </el-tag>
              </template>
            </el-table-column>
            
            <el-table-column label="操作" width="200">
              <template slot-scope="scope">
                <el-button-group>
                  <el-button
                    type="primary"
                    size="small"
                    @click="redownloadFile(scope.row)"
                    :loading="scope.row.redownloading"
                  >
                    <i class="el-icon-refresh"></i> 重新下载
                  </el-button>
                  <el-button
                    type="danger"
                    size="small"
                    @click="deleteDownloadRecord(scope.row)"
                    :loading="scope.row.deleting"
                  >
                    <i class="el-icon-delete"></i> 删除
                  </el-button>
                </el-button-group>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- 分页控件 -->
        <div class="download-pagination" v-if="pagination.total > 0">
          <el-pagination
            :current-page="pagination.page"
            :page-size="pagination.size"
            :total="pagination.total"
            layout="total, sizes, prev, pager, next, jumper"
            :page-sizes="[10, 20, 50, 100]"
            @size-change="handleSizeChange"
            @current-change="handlePageChange"
          />
        </div>

        <div v-if="!isLoading && downloadRecords.length === 0" class="empty-records">
          <i class="el-icon-document"></i>
          <p>暂无下载记录</p>
          <p class="empty-tips">您还没有下载过任何歌曲</p>
        </div>
      </div>
      
      <div slot="footer" class="dialog-footer">
        <div class="footer-left">
          <span class="total-text">
            共 {{ pagination.total }} 条记录，第 {{ pagination.page }} 页
          </span>
        </div>
        <div class="footer-right">
          <el-button @click="showDownloadRecordDialog = false">
            关闭
          </el-button>
        </div>
      </div>
    </el-dialog>
    

  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'PersonalView',
  data() {
    return {
      currentRole: 'user',
      userInfo: {
        id: null,
        username: '',
        email: '',
        phone: '',
        avatar: '',  // 初始化为空，等待从后端加载
        shopName: '',  // 店铺名称，商家用户显示
        userType: '',  // 用户类型
        typeApplyStatus: ''  // 用户类型申请状态
      },
      merchantId: null, // 商家ID
      originalUserInfo: {},
      isSaving: false,
      isEditing: false,
      usernameError: '',
      usernameValid: false,
      phoneNumberError: '',
      phoneNumberValid: false,
      
      // 头像上传相关
      isUploadingAvatar: false,
      
      // 手机号绑定相关
      showBindPhoneDialog: false,
      phoneDialogAction: '绑定',
      phoneDialogTitle: '绑定手机号',
      phoneForm: {
        phone: ''
      },
      phoneError: '',
      phoneValid: false,
      

      isBinding: false,
      
      // 用户申请相关数据
      isApplyingMusician: false,
      isApplyingMerchant: false,
      
      // 商家开店相关数据 - 已修改为使用API
      hasShopApplication: false,
      shopApplicationStatus: '', // pending, approved, rejected
      shopInfo: {
        shopName: '',
        shopDesc: '',
        createTime: null,
        status: '',
        isOpen: true
      },
      // 开店申请对话框
      applyShopDialogVisible: false,
      applyShopForm: {
        shopName: ''
      },
      applyShopLoading: false,
      
      // 下载记录相关
      showDownloadRecordDialog: false,
      downloadRecords: [],
      isLoading: false,
      isRefreshing: false,
      isClearing: false,
      
      // 分页相关
      pagination: {
        page: 1,
        size: 10,
        total: 0,
        totalPages: 0
      },
      
      // 下载统计
      downloadStats: {
        total: 0,
        success: 0,
        failed: 0,
        lastDownloadTime: null,
        lastSongName: null
      },
      
      // 其他数据
      userStats: {
        worksCount: 0,
        followers: 0,
        likes: 0
      },
      musicianStats: {
        songsCount: 15,
        totalPlays: 12500,
        monthlyPlays: 3200,
        fansCount: 1250,
        monthlyIncome: 2850,
        fansGrowth: 120
      },
      recentWorks: [
        {
          id: 1,
          title: '夏日回忆',
          cover: 'https://picsum.photos/id/100/200/200',
          type: 'song',
          plays: 1234,
          likes: 89,
          comments: 23
        },
        {
          id: 2,
          title: '星空之下',
          cover: 'https://picsum.photos/id/101/200/200',
          type: 'album',
          plays: 567,
          likes: 45,
          comments: 12
        },
        {
          id: 3,
          title: '城市诗篇',
          cover: 'https://picsum.photos/id/102/200/200',
          type: 'song',
          plays: 890,
          likes: 67,
          comments: 18
        }
      ],
      merchantStats: {
        totalOrders: 0,
        totalRevenue: '¥0',
        activeProducts: 0
      },
      loadingMerchantStats: false,
      // 音乐人相关状态
      musicianId: null,               // 当前用户的音乐人ID
      loadingRecentWorks: false,      // 加载作品状态,

    };
  },
  computed: {
    // 头像源地址，处理默认头像和缓存问题
    avatarSrc() {
      if (this.userInfo.avatar) {
        // 添加时间戳避免缓存
        return this.userInfo.avatar + (this.userInfo.avatar.includes('?') ? '&' : '?') + 't=' + new Date().getTime();
      }
      // 返回默认头像
      return '';
    },
    
    // 头像加载失败时的 fallback
    avatarFallback() {
      return (this.userInfo.username || 'U').charAt(0).toUpperCase();
    },
    
    roleDisplayName() {
      const roles = {
        user: '普通用户',
        musician: '音乐人',
        merchant: '商家',
        official_merchant: '官方商家',
        admin: '管理员'
      };
      
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          
          // 如果有申请状态，根据状态显示
          if (user.typeApplyStatus === 'pending') {
            if (user.userType === 'musician') {
              return '音乐人（审核中）';
            } else if (user.userType === 'merchant') {
              return '商家（审核中）';
            } else if (user.userType === 'official_merchant') {
              return '官方商家（审核中）';
            }
          } else if (user.typeApplyStatus === 'approved') {
            // 审核通过，显示对应的角色
            return roles[user.userType] || '普通用户';
          } else if (user.typeApplyStatus === 'rejected') {
            // 审核拒绝，如果是商家/音乐人申请被拒，显示普通用户
            if (user.userType === 'musician' || user.userType === 'merchant' || user.userType === 'official_merchant') {
              return '普通用户（审核未通过）';
            }
          }
          
          // 默认显示用户类型
          return roles[user.userType] || '普通用户';
        }
      } catch (error) {
        console.error('获取角色显示名失败:', error);
      }
      
      // 默认显示
      return roles[this.currentRole] || '普通用户';
    },
    
    // 检查是否是官方商家
    isOfficialMerchant() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          return user.userType === 'official_merchant' && user.typeApplyStatus === 'approved';
        }
      } catch (error) {
        console.error('检查官方商家失败:', error);
      }
      return false;
    },
    
    // 检查是否应该显示商家内容（商家用户都能看到，无论是否开店）
    shouldShowMerchantContent() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          // 商家用户都能看到商家内容，包括普通商家和官方商家
          return user.userType === 'merchant' || user.userType === 'official_merchant';
        }
      } catch (error) {
        console.error('检查商家内容失败:', error);
      }
      return false;
    },
    
    // 检查是否应该显示音乐人内容
    shouldShowMusicianContent() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          
          // 显示音乐人内容的条件：用户类型是 musician 且审核通过
          if (user.userType === 'musician' && user.typeApplyStatus === 'approved') {
            return true;
          }
        }
      } catch (error) {
        console.error('检查音乐人内容失败:', error);
      }
      return false;
    },
    
    // 检查是否正在申请中（用户类型申请）
    isApplying() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          // 如果用户已经有店铺，即使typeApplyStatus为pending，也不显示申请中状态
          if (user.shopName) {
            return false;
          }
          return user.typeApplyStatus === 'pending' && 
                 (user.userType === 'musician' || user.userType === 'merchant');
        }
      } catch (error) {
        console.error('检查申请状态失败:', error);
      }
      return false;
    },
    
    // 检查申请是否被拒绝（用户类型申请）
    isApplyRejected() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          return user.typeApplyStatus === 'rejected' && 
                 (user.userType === 'musician' || user.userType === 'merchant');
        }
      } catch (error) {
        console.error('检查申请拒绝状态失败:', error);
      }
      return false;
    },
    
    // 检查是否应该显示申请卡片（只有普通用户才能看到）
    shouldShowApplyCard() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          // 只有普通用户才能看到申请卡片
          return user.userType === 'user';
        }
      } catch (error) {
        console.error('检查申请卡片显示条件失败:', error);
      }
      return false;
    },
    
    // 申请角色名称
    applyRoleName() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          if (user.userType === 'musician') return '音乐人';
          if (user.userType === 'merchant') return '商家';
        }
      } catch (error) {
        console.error('获取申请角色名称失败:', error);
      }
      return '';
    },
    
    isUsernameChanged() {
      return this.userInfo.username !== this.originalUserInfo.username;
    },
    canSubmitPhone() {
      return this.phoneForm.phone && 
             this.phoneValid;
    },
    
    // 检查是否是商家用户（审核通过）
    isMerchantApproved() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          return (user.userType === 'merchant' || user.userType === 'official_merchant') && user.typeApplyStatus === 'approved';
        }
      } catch (error) {
        console.error('检查商家用户失败:', error);
      }
      return false;
    }
  },
  created() {
    this.initMerchantId();
    this.loadUserInfo();
    // 延迟加载店铺信息，确保用户信息已加载完成
    setTimeout(() => {
      this.loadShopInfo();
    }, 100);
  },
  mounted() {
    this.loadUserInfo();
    this.syncRoleFromLayout();
    if (this.merchantId) {
      this.loadMerchantStats();
    }
  },
  watch: {
    $route() {
      this.syncRoleFromLayout();
    }
  },
  methods: {
    
    // ==================== 用户信息加载 ====================
    // 加载用户信息 - 修复：正确处理OSS头像URL
    async loadUserInfo() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const parsedUser = JSON.parse(userData);
          const userId = parsedUser.id;
          
          if (userId) {
            try {
              // 关键修改：使用正确的API路径获取用户信息
              const response = await this.$axios.get(`/api/users/${userId}`);
              
              console.log('后端返回的用户数据:', response.data);
              
              if (response.data) {
                const user = response.data;
                
                // 关键修改：正确获取OSS头像URL
                // 从后端返回的用户数据中获取头像URL
                // 优先使用 avatarUrl，如果没有则使用 avatar 字段
                let avatarUrl = user.avatarUrl || user.avatar;
                
                // 如果没有头像URL，使用空字符串，这样会显示用户名首字母
                if (!avatarUrl || avatarUrl.trim() === '') {
                  avatarUrl = '';
                }
                
                // 更新前端数据
                this.userInfo = {
                  id: user.id,
                  username: user.username || '',
                  email: user.email || '',
                  phone: user.phoneNumber || '',
                  avatar: avatarUrl,  // 使用从后端获取的头像URL
                  shopName: user.shopName || '',  // 获取店铺名称
                  userType: user.userType || 'user',
                  typeApplyStatus: user.typeApplyStatus || ''
                };
                
                this.originalUserInfo = { ...this.userInfo };
                
                // 验证用户名
                this.validateUsername(this.userInfo.username);
                
                // 关键：更新 localStorage 中的用户信息
                const updatedUser = {
                  ...parsedUser,
                  username: user.username,
                  email: user.email,
                  phoneNumber: user.phoneNumber,
                  userType: user.userType,
                  typeApplyStatus: user.typeApplyStatus,
                  avatarUrl: avatarUrl,  // 存储头像URL
                  avatar: avatarUrl,     // 也存储在avatar字段
                  shopName: user.shopName || ''
                };
                
                localStorage.setItem('user', JSON.stringify(updatedUser));
                
                // 重新同步角色信息
                this.syncRoleFromLayout();
                
                // 如果是音乐人用户，加载最近作品
                if (this.shouldShowMusicianContent) {
                  await this.loadRecentWorks();   // 直接调用
                }
                
                // 如果是商家用户，加载商家相关信息
                if (this.shouldShowMerchantContent) {
                  // 先获取店铺申请状态
                  const shopStatus = await this.getShopApplicationStatus();
                  
                  // 如果没有申请记录或申请已通过，加载店铺信息
                  if (!shopStatus || shopStatus === 'approved') {
                    await this.loadShopInfo();
                  }
                  
                  // 加载商家统计
                  await this.loadMerchantStats();
                }
                
                console.log('用户信息已更新，头像URL:', avatarUrl);
                return;
              }
            } catch (apiError) {
              console.error('后端API调用失败:', apiError);
              console.log('从localStorage加载完整用户信息作为备用');
            }
            
            // API调用失败时，从localStorage加载完整用户信息
            this.loadFromLocalStorage();
          } else {
            console.warn('未获取到用户ID，从localStorage加载');
            this.loadFromLocalStorage();
          }
        } else {
          console.warn('localStorage中没有用户信息');
          this.$router.push('/login');
        }
      } catch (error) {
        console.error('加载用户信息失败:', error);
        this.loadFromLocalStorage();
      }
    },
    
    // 从localStorage加载完整用户信息
    async loadFromLocalStorage() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          
          // 从localStorage获取完整用户信息
          this.userInfo = {
            id: user.id || user.userId || user.user_id,
            username: user.username || '',
            email: user.email || '',
            phone: user.phoneNumber || user.phone || '',
            avatar: user.avatarUrl || user.avatar || '',
            shopName: user.shopName || '',
            userType: user.userType || 'user',
            typeApplyStatus: user.typeApplyStatus || ''
          };
          
          this.originalUserInfo = { ...this.userInfo };
          
          // 验证用户名
          this.validateUsername(this.userInfo.username);
          
          // 重新同步角色信息
          this.syncRoleFromLayout();
          
          console.log('从localStorage加载用户信息成功:', this.userInfo);
          
          // 如果是音乐人用户，加载最近作品
          if (this.shouldShowMusicianContent) {
            await this.loadRecentWorks();   // 直接调用
          }
          
          // 如果是商家用户，加载商家相关信息
          if (this.shouldShowMerchantContent) {
            // 先获取店铺申请状态
            this.getShopApplicationStatus().then(shopStatus => {
              // 如果没有申请记录或申请已通过，加载店铺信息
              if (!shopStatus || shopStatus === 'approved') {
                this.loadShopInfo();
              }
              // 加载商家统计
              this.loadMerchantStats();
            });
          }
        } else {
          console.warn('localStorage中没有用户信息');
          this.$router.push('/login');
        }
      } catch (e) {
        console.error('从localStorage获取用户信息失败:', e);
        this.$router.push('/login');
      }
    },

    // 生成默认头像（基于用户名）
    generateDefaultAvatar() {
      // 返回空字符串，这样会显示用户名首字母
      return '';
    },

    // ==================== 商家相关API ====================

    // 查询申请状态 - 使用API: GET /api/shop/apply/status
    async getShopApplicationStatus() {
      try {
        // 检查是否有用户信息
        const userData = localStorage.getItem('user');
        if (!userData) {
          console.warn('未获取到用户信息');
          return '';
        }
        
        const user = JSON.parse(userData);
        const userId = user.id;
        
        if (!userId) {
          console.warn('未获取到用户ID');
          return '';
        }
        
        // 关键修改：添加 userId 参数
        const response = await this.$axios.get(`/api/shop/apply/status?userId=${userId}`);
        
        if (response.data && response.data.success) {
          this.shopApplicationStatus = response.data.status || '';
          console.log('店铺申请状态:', this.shopApplicationStatus);
          
          // 如果申请状态为 approved，加载店铺信息
          if (this.shopApplicationStatus === 'approved') {
            await this.loadShopInfo();
          }
          
          return this.shopApplicationStatus;
        }
      } catch (error) {
        console.error('查询店铺申请状态失败:', error);
        // 处理API错误
        if (error.response && error.response.status === 404) {
          // 404表示没有申请记录
          this.shopApplicationStatus = '';
        } else if (error.response && error.response.data) {
          this.$message.error(error.response.data.message || '查询申请状态失败');
        }
        return '';
      }
    },

    // 申请开店 - 使用API: POST /api/shop/apply?shopName=店铺名称
    async applyForShop() {
      try {
        if (!this.applyShopForm.shopName || this.applyShopForm.shopName.trim() === '') {
          this.$message.warning('请输入店铺名称');
          return;
        }

        // 检查是否有用户信息
        const userData = localStorage.getItem('user');
        if (!userData) {
          this.$message.error('用户未登录，请重新登录');
          this.applyShopLoading = false;
          return;
        }

        const user = JSON.parse(userData);
        const userId = user.id;
        
        if (!userId) {
          this.$message.error('用户ID不存在，请重新登录');
          this.applyShopLoading = false;
          return;
        }

        // 检查用户是否是商家用户（审核通过）
        if ((user.userType !== 'merchant' && user.userType !== 'official_merchant') || (user.userType === 'merchant' && user.typeApplyStatus !== 'approved')) {
          this.$message.warning('请先申请成为商家用户并通过审核，才能申请开店');
          // 这里可以引导用户去申请商家
          if (user.userType !== 'merchant' && user.userType !== 'official_merchant') {
            this.$message.info('请先申请成为商家用户');
            // 可以自动弹出商家申请
          } else if (user.typeApplyStatus === 'pending') {
            this.$message.info('您的商家申请正在审核中，请等待审核通过');
          } else if (user.typeApplyStatus === 'rejected') {
            this.$message.info('您的商家申请未通过，请重新申请');
          }
          return;
        }

        this.applyShopLoading = true;
        
        // 使用查询参数方式
        const shopName = encodeURIComponent(this.applyShopForm.shopName.trim());
        
        // 关键修改：添加 userId 参数
        const response = await this.$axios.post(
          `/api/shop/apply?userId=${userId}&shopName=${shopName}`,
          null
        );
        
        if (response.data && response.data.success) {
          this.$message.success('店铺申请提交成功，等待审核');
          this.shopApplicationStatus = 'pending';
          this.applyShopDialogVisible = false;
          
          // 更新店铺申请状态
          await this.getShopApplicationStatus();
          
          // 重置表单
          this.resetApplyShopForm();
          
          // 重新加载用户信息
          await this.loadUserInfo();
        } else {
          this.$message.error(response.data.message || '店铺申请失败');
        }
      } catch (error) {
        console.error('申请开店失败:', error);
        if (error.response && error.response.data) {
          this.$message.error(error.response.data.message || '申请开店失败');
        } else {
          this.$message.error('申请开店失败，请稍后重试');
        }
      } finally {
        this.applyShopLoading = false;
      }
    },

    // 初始化商家ID
    initMerchantId() {
      // 优先从 Vuex 获取
      this.merchantId = this.$store?.state?.currentUser?.id || null;
      
      // 如果 Vuex 中不存在，尝试从 localStorage 恢复
      if (!this.merchantId) {
        try {
          const userStr = localStorage.getItem('user');
          if (userStr) {
            const user = JSON.parse(userStr);
            if (user && user.id) {
              this.merchantId = user.id;
              console.log('从 localStorage 恢复商家ID:', this.merchantId);
            }
          }
        } catch (e) {
          console.error('解析 localStorage user 失败', e);
        }
      }
    },

    // 加载店铺信息 - 使用API: GET /api/shop/info
    async loadShopInfo() {
      try {
        // 检查是否有用户信息
        const userData = localStorage.getItem('user');
        if (!userData) {
          console.warn('未获取到用户信息');
          return;
        }
        
        const user = JSON.parse(userData);
        const userId = user.id;
        
        if (!userId) {
          console.warn('未获取到用户ID');
          return;
        }
        
        // 关键修改：添加 userId 参数
        const response = await this.$axios.get(`/api/shop/info?userId=${userId}`);
        
        if (response.data && response.data.success) {
          // 如果返回的数据中有 shopInfo 对象，使用它
          if (response.data.shopInfo) {
            this.shopInfo = response.data.shopInfo;
            // 更新店铺名称到用户信息中
            this.userInfo.shopName = response.data.shopInfo.shopName || '';
            
            // 更新店铺申请状态为已批准（因为已经有店铺了）
            this.shopApplicationStatus = 'approved';
            
            // 更新本地存储中的店铺名称和申请状态
            const updatedUser = {
              ...user,
              shopName: response.data.shopInfo.shopName,
              typeApplyStatus: 'approved' // 有店铺说明申请已通过
            };
            localStorage.setItem('user', JSON.stringify(updatedUser));
            
            // 更新用户信息中的申请状态
            this.userInfo.typeApplyStatus = 'approved';
            
            console.log('店铺信息加载成功:', this.shopInfo);
          } else if (response.data.hasShop) {
            // 如果直接返回店铺信息
            this.shopInfo = response.data;
            this.userInfo.shopName = response.data.shopName || '';
            this.shopApplicationStatus = 'approved';
            
            // 更新本地存储
            const updatedUser = {
              ...user,
              shopName: response.data.shopName,
              typeApplyStatus: 'approved' // 有店铺说明申请已通过
            };
            localStorage.setItem('user', JSON.stringify(updatedUser));
            
            // 更新用户信息中的申请状态
            this.userInfo.typeApplyStatus = 'approved';
          }
          // 加载店铺信息后，加载商家统计数据
          if (this.merchantId) {
            this.loadMerchantStats();
          }
        }
      } catch (error) {
        console.error('加载店铺信息失败:', error);
        if (error.response && error.response.status === 404) {
          // 404表示没有店铺信息
          console.log('用户暂无店铺信息');
          this.shopInfo = {};
        } else if (error.response && error.response.data) {
          console.error('加载店铺信息失败:', error.response.data.message);
        }
      }
    },

    // 刷新商家数据
    async refreshMerchantData() {
      if (this.merchantId) {
        await this.loadShopInfo();
        await this.loadMerchantStats();
        this.$message.success('数据已刷新');
      }
    },


    // 加载商家统计数据
    async loadMerchantStats() {
      if (!this.merchantId) return;
      
      this.loadingMerchantStats = true;
      try {
        const res = await axios.get('/api/merchant/statistics/summary', {
          params: { merchantId: this.merchantId }
        });
        
        if (res.data) {
          this.merchantStats = {
            totalOrders: res.data.totalOrders || 0,
            totalRevenue: res.data.totalIncome ? `¥${res.data.totalIncome}` : '¥0',
            activeProducts: res.data.activeProducts || 0
          };
          console.log('商家统计加载成功:', this.merchantStats);
        }
      } catch (error) {
        console.error('加载商家统计数据失败:', error);
        // 使用默认值
        this.merchantStats = {
          totalOrders: 0,
          totalRevenue: '¥0',
          activeProducts: 0
        };
      } finally {
        this.loadingMerchantStats = false;
      }
    },

    // 处理头像加载错误
    handleAvatarError(event) {
      console.log('头像加载失败，使用默认头像');
      // 如果OSS头像加载失败，使用默认头像
      event.target.src = '';
    },

    // 同步角色信息
    syncRoleFromLayout() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const parsedUser = JSON.parse(userData);
          // 关键修复：使用 userType 而不是 role
          this.currentRole = parsedUser.userType || 'user';
        }
      } catch (error) {
        console.error('同步角色信息失败:', error);
        this.currentRole = 'user';
      }
    },

    // 加载当前音乐人的最近作品（按上传时间倒序取前3）
    async loadRecentWorks() {
      this.loadingRecentWorks = true;
      try {
        // 直接根据当前用户ID获取音乐人歌曲
        const response = await this.$axios.get(`/api/musician/songs/by-user/${this.userInfo.id}`);
        let songs = response.data || [];

        // 按 id 降序（或按 uploadTime 排序）
        songs.sort((a, b) => b.id - a.id);

        // 转换为模板所需格式，显示所有歌曲
        this.recentWorks = songs.map(song => ({
          id: song.id,
          title: song.songName,
          cover: song.coverUrl || this.generateDefaultCover(song.id),
          audioUrl: song.audioUrl, // 添加音频URL字段
          type: 'song',
          plays: song.totalPlayCount || 0,
          likes: song.totalLikeCount || 0,
          comments: 0,   // 如无评论数据可暂时忽略
        }));

        console.log('最近作品加载成功，数量：', this.recentWorks.length);
      } catch (error) {
        console.error('加载最近作品失败:', error);
        this.$message.error('加载作品数据失败');
      } finally {
        this.loadingRecentWorks = false;
      }
    },

    // 生成默认封面（与原有逻辑保持一致）
    generateDefaultCover(songId) {
      return `https://picsum.photos/200/200?random=${songId % 100 + 1}`;
    },

    // 播放作品
    playWork(work) {
      console.log('播放作品:', work);
      try {
        // 确保有音频URL
        const audioUrl = work.audioUrl || (work.rawData && work.rawData.audioUrl);
        if (!audioUrl) {
          this.$message.error('该歌曲暂无音频文件');
          return;
        }
        
        // 准备播放数据 - 注意字段名要一致
        const playData = {
          id: work.id,
          name: work.title || work.name,
          artist: work.artist || '音乐人',
          cover: work.cover,
          audioUrl: audioUrl, // 这个字段在PlayerView中会作为audioSrc使用
          duration: work.duration,
          liked: work.liked || false
        };
        
        // 发送播放请求到后端更新播放次数
        if (this.$axios) {
          this.$axios.post('/api/song/play', { songId: work.id })
            .catch(error => console.error('更新播放次数失败:', error));
        }
        
        // 跳转到播放器页面并传递数据
        if (this.$router) {
          this.$router.push({
            name: 'Player',
            query: {
              songData: JSON.stringify(playData),
              source: 'personal',
              timestamp: Date.now() // 添加时间戳确保路由变化
            }
          });
          this.$message.success(`开始播放: ${work.title || work.name}`);
        } else {
          console.error('Router not available');
          this.$message.error('播放失败，路由不可用');
        }
      } catch (error) {
        console.error('播放失败:', error);
        this.$message.error('播放失败，请稍后重试');
      }
    },

    // 验证用户名
    validateUsername() {
      const username = this.userInfo.username;
      
      if (!username || username.trim() === '') {
        this.usernameError = '用户名不能为空';
        this.usernameValid = false;
        return false;
      }
      
      if (username.length < 2) {
        this.usernameError = '用户名长度不能少于2个字符';
        this.usernameValid = false;
        return false;
      }
      
      if (username.length > 20) {
        this.usernameError = '用户名长度不能超过20个字符';
        this.usernameValid = false;
        return false;
      }
      
      if (!/^[\u4e00-\u9fa5a-zA-Z0-9_]+$/.test(username)) {
        this.usernameError = '用户名只能包含中文、英文、数字和下划线';
        this.usernameValid = false;
        return false;
      }
      
      this.usernameError = '';
      this.usernameValid = true;
      return true;
    },

    // 保存个人信息
    async saveProfile() {
      if (!this.validateUsername() || !this.validatePhoneNumber()) {
        return;
      }

      this.isSaving = true;
      try {
        // 关键修改：使用正确的API路径
        const updateData = {
          userId: this.userInfo.id,
          username: this.userInfo.username,
          phoneNumber: this.userInfo.phone // 直接传入输入框的值
        };

        const response = await this.$axios.post('/api/users/updateProfile', updateData);
        
        if (response.status === 200) {
          this.$message.success('个人信息更新成功');
          this.originalUserInfo.username = this.userInfo.username;
          this.isEditing = false; // 保存成功后退出编辑状态
          
          // 更新localStorage
          const userData = localStorage.getItem('user');
          if (userData) {
            const parsedUser = JSON.parse(userData);
            parsedUser.username = this.userInfo.username;
            localStorage.setItem('user', JSON.stringify(parsedUser));
          }
          
          // 重新加载用户信息以确保数据同步
          await this.loadUserInfo();
        } else {
          this.$message.error('更新失败');
        }
      } catch (error) {
        console.error('保存失败:', error);
        if (error.response && error.response.status === 400) {
          this.$message.error(error.response.data || '用户名可能已被使用');
        } else {
          this.$message.error('保存失败，请稍后重试');
        }
      } finally {
        this.isSaving = false;
      }
    },

    // 开始编辑
    startEdit() {
      this.isEditing = true;
      this.validateUsername(); // 初始化验证状态
      this.validatePhoneNumber(); // 初始化手机号验证状态
    },
    
    // 取消编辑
    cancelEdit() {
      this.isEditing = false;
      this.resetForm();
    },
    
    // 重置表单
    resetForm() {
      this.userInfo.username = this.originalUserInfo.username;
      this.userInfo.phone = this.originalUserInfo.phone;
      this.usernameError = '';
      this.usernameValid = true;
      this.phoneNumberError = '';
      this.phoneNumberValid = true;
    },

    // 验证手机号
    validatePhone() {
      this.phoneForm.phone = this.phoneForm.phone.trim();
      const phone = this.phoneForm.phone;
      
      if (!phone) {
        this.phoneError = '手机号不能为空';
        this.phoneValid = false;
        return false;
      }
      
      if (!/^1[3-9]\d{9}$/.test(phone)) {
        this.phoneError = '请输入正确的手机号';
        this.phoneValid = false;
        return false;
      }
      
      this.phoneError = '';
      this.phoneValid = true;
      return true;
    },
    
    // 验证手机号（编辑模式）
    validatePhoneNumber() {
      this.userInfo.phone = this.userInfo.phone ? this.userInfo.phone.trim() : '';
      const phone = this.userInfo.phone;
      
      if (!phone) {
        this.phoneNumberError = '';
        this.phoneNumberValid = true;
        return true;
      }
      
      if (!/^1[3-9]\d{9}$/.test(phone)) {
        this.phoneNumberError = '请输入正确的手机号';
        this.phoneNumberValid = false;
        return false;
      }
      
      this.phoneNumberError = '';
      this.phoneNumberValid = true;
      return true;
    },



    // 确认绑定手机号
    async confirmBindPhone() {
      if (!this.validatePhone()) {
        return;
      }

      try {
        this.isBinding = true;
        
        const requestData = {
          userId: this.userInfo.id,
          phoneNumber: this.phoneForm.phone
        };
        
        // 调用后端绑定手机号接口
        const response = await this.$axios.post('/api/users/bind-phone', requestData);
        
        if (response.data && response.data.success) {
          this.$message.success('手机号' + this.phoneDialogAction + '成功！现在可以使用手机号登录');
          
          // 更新用户信息
          if (response.data.user) {
            this.userInfo.phone = response.data.user.phoneNumber;
            this.originalUserInfo.phone = response.data.user.phoneNumber;
            
            // 更新localStorage中的用户信息
            const userData = localStorage.getItem('user');
            if (userData) {
              const parsedUser = JSON.parse(userData);
              parsedUser.phoneNumber = response.data.user.phoneNumber;
              localStorage.setItem('user', JSON.stringify(parsedUser));
            }
          } else {
            this.userInfo.phone = this.phoneForm.phone;
            this.originalUserInfo.phone = this.phoneForm.phone;
          }
          
          this.cancelBindPhone();
          
          // 重新加载用户信息
          await this.loadUserInfo();
        } else {
          this.$message.error(response.data?.message || this.phoneDialogAction + '失败');
        }
      } catch (error) {
        console.error(this.phoneDialogAction + '失败:', error);
        if (error.response && error.response.data && error.response.data.message) {
          this.$message.error(error.response.data.message);
        } else {
          this.$message.error(this.phoneDialogAction + '失败，请稍后重试');
        }
      } finally {
        this.isBinding = false;
      }
    },

    // 取消绑定手机号
    cancelBindPhone() {
      this.showBindPhoneDialog = false;
      this.resetPhoneDialog();
    },

    // 重置手机号对话框
    resetPhoneDialog() {
      this.phoneForm = {
        phone: ''
      };
      this.phoneError = '';
      this.phoneValid = false;
      this.isBinding = false;
      
      // 如果是更换手机号，预填当前手机号
      if (this.userInfo.phone) {
        this.phoneForm.phone = this.userInfo.phone;
        this.phoneDialogAction = '更换';
        this.phoneDialogTitle = '更换手机号';
        this.validatePhone();
      } else {
        this.phoneDialogAction = '绑定';
        this.phoneDialogTitle = '绑定手机号';
      }
    },
    
    // 重置开店申请表单
    resetApplyShopForm() {
      this.applyShopForm = {
        shopName: ''
      };
      this.applyShopLoading = false;
    },
    
    // 处理对话框关闭
    handleDialogClose() {
      if (this.isBinding) {
        // 如果正在处理中，不允许关闭
        return false;
      }
      this.resetPhoneDialog();
      return true;
    },

    // 更换头像
    changeAvatar() {
      if (this.isUploadingAvatar) {
        this.$message.warning('头像正在上传中，请稍候');
        return;
      }
      this.$refs.avatarInput.click();
    },

    // 处理头像选择 - 已修复，现在会调用后端接口
    onAvatarSelected(event) {
      const file = event.target.files[0];
      if (!file) {
        return;
      }
      
      // 验证文件类型
      if (!file.type.startsWith('image/')) {
        this.$message.error('请选择图片文件');
        return;
      }
      
      // 验证文件大小（限制为2MB）
      if (file.size > 2 * 1024 * 1024) {
        this.$message.error('图片大小不能超过2MB');
        return;
      }
      
      // 获取当前用户ID
      const userData = localStorage.getItem('user');
      if (!userData) {
        this.$message.error('请先登录');
        return;
      }
      
      const user = JSON.parse(userData);
      const userId = user.id;
      
      if (!userId) {
        this.$message.error('用户信息异常，请重新登录');
        return;
      }
      
      this.isUploadingAvatar = true;
      this.$message.info('正在上传头像...');
      
      // 创建FormData对象
      const formData = new FormData();
      formData.append('userId', userId);
      formData.append('avatar', file);
      
      // 关键修改：确保使用正确的API路径
      this.$axios.post('/api/users/upload-avatar', formData, {
        headers: {
          'Content-Type': 'multipart/form-data'
        }
      })
      .then(response => {
        if (response.data && response.data.success) {
          this.$message.success('头像上传成功');
          
          // 获取OSS上的头像URL
          const avatarUrl = response.data.avatarUrl;
          
          if (avatarUrl) {
            // 立即更新前端显示
            this.userInfo.avatar = avatarUrl;
            
            // 更新localStorage中的用户头像信息
            const updatedUser = {
              ...user,
              avatarUrl: avatarUrl,
              avatar: avatarUrl
            };
            localStorage.setItem('user', JSON.stringify(updatedUser));
            
            console.log('头像上传成功，OSS URL:', avatarUrl);
            
            // 强制刷新头像显示
            this.$forceUpdate();
          }
        } else {
          this.$message.error(response.data?.message || '头像上传失败');
        }
      })
      .catch(error => {
        console.error('头像上传失败:', error);
        if (error.response && error.response.data && error.response.data.message) {
          this.$message.error(error.response.data.message);
        } else {
          this.$message.error('头像上传失败，请稍后重试');
        }
      })
      .finally(() => {
        this.isUploadingAvatar = false;
        // 重置文件输入，允许重复选择同一文件
        event.target.value = '';
      });
    },

    // 数字格式化函数
    formatNumber(num) {
      if (typeof num !== 'number') num = 0;
      if (num >= 10000) {
        return (num / 10000).toFixed(1) + '万';
      }
      return num.toString();
    },
    
    // 格式化店铺创建时间
    formatShopCreateTime(createTime) {
      if (!createTime) return '未知时间';
      
      try {
        // 如果是字符串，转换为Date对象
        const date = typeof createTime === 'string' ? new Date(createTime) : createTime;
        return date.toLocaleDateString('zh-CN', {
          year: 'numeric',
          month: '2-digit',
          day: '2-digit',
          hour: '2-digit',
          minute: '2-digit'
        });
      } catch (error) {
        console.error('格式化时间失败:', error);
        return createTime;
      }
    },
    
    // 音乐人相关方法
    uploadSong() {
      this.$router.push('/creator/upload');
    },
    
    viewDetailedAnalytics() {
      this.$message.success('打开详细数据分析页面');
    },
    

    
    viewAllWorks() {
      this.$message.info('查看全部作品');
    },
    
    // ==================== 商家相关方法 ====================
    
    // 进入商家后台
    async enterMerchantDashboard() {
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          
          // 检查用户类型和申请状态
          if (user.userType === 'merchant' || user.userType === 'official_merchant') {
            // 官方商家不需要审核状态检查
            if (user.userType === 'official_merchant' || user.typeApplyStatus === 'approved') {
              // 强制刷新店铺信息，确保状态是最新的
              await this.loadShopInfo();
              
              // 检查店铺申请状态
              if (this.shopApplicationStatus === 'approved' || this.userInfo.shopName || (this.shopInfo && this.shopInfo.shopName)) {
                // 检查店铺是否开启
                if (this.shopInfo && this.shopInfo.isOpen === false) {
                  this.$message.warning('您的店铺已被管理员关闭，暂时无法进入后台');
                  return;
                }
                this.$router.push('/merchant/dashboard');
                return;
              } else if (this.shopApplicationStatus === 'pending') {
                this.$message.warning('您的店铺申请正在审核中，请耐心等待');
                return;
              } else if (this.shopApplicationStatus === 'rejected') {
                this.$message.warning('您的店铺申请未通过，请重新申请');
                this.applyShopDialogVisible = true;
                return;
              } else {
                this.$message.warning('请先申请开店');
                this.applyShopDialogVisible = true;
                return;
              }
            } else if (user.typeApplyStatus === 'pending') {
              this.$message.warning('您的商家申请正在审核中，请耐心等待');
              return;
            } else if (user.typeApplyStatus === 'rejected') {
              this.$message.warning('您的商家申请未通过，请重新申请');
              return;
            }
          }
        }
        this.$message.warning('请先完成商家认证');
      } catch (error) {
        console.error('进入商家后台失败:', error);
        this.$message.error('系统错误，请稍后重试');
      }
    },

    // 商品管理
            manageProducts() {
              if (this.shopApplicationStatus === 'approved' || this.userInfo.shopName || (this.shopInfo && this.shopInfo.shopName)) {
                // 新增：检查店铺是否开启
                if (this.shopInfo && this.shopInfo.isOpen === false) {
                  this.$message.warning('您的店铺已被管理员关闭，暂时无法进入后台');
                  return;
                }
                this.$router.push('/merchant/products');
              } else {
                this.showShopStatusWarning();
              }
            },

            // 订单管理
            manageOrders() {
              if (this.shopApplicationStatus === 'approved' || this.userInfo.shopName || (this.shopInfo && this.shopInfo.shopName)) {
                // 新增：检查店铺是否开启
                if (this.shopInfo && this.shopInfo.isOpen === false) {
                  this.$message.warning('您的店铺已被管理员关闭，暂时无法进入后台');
                  return;
                }
                this.$router.push('/merchant/orders');
              } else {
                this.showShopStatusWarning();
              }
            },

            // 店铺设置
            shopSettings() {
              if (this.shopApplicationStatus === 'approved' || this.userInfo.shopName || (this.shopInfo && this.shopInfo.shopName)) {
                // 新增：检查店铺是否开启
                if (this.shopInfo && this.shopInfo.isOpen === false) {
                  this.$message.warning('您的店铺已被管理员关闭，暂时无法进入后台');
                  return;
                }
                this.$router.push('/merchant/settings');
              } else {
                this.showShopStatusWarning();
              }
            },

            // 数据统计
            viewStatistics() {
              if (this.shopApplicationStatus === 'approved' || this.userInfo.shopName || (this.shopInfo && this.shopInfo.shopName)) {
                // 新增：检查店铺是否开启
                if (this.shopInfo && this.shopInfo.isOpen === false) {
                  this.$message.warning('您的店铺已被管理员关闭，暂时无法进入后台');
                  return;
                }
                this.$router.push('/merchant/statistics');
              } else {
                this.showShopStatusWarning();
              }
            },
    
    // 显示店铺状态警告
    showShopStatusWarning() {
      if (this.shopApplicationStatus === 'pending') {
        this.$message.warning('您的店铺申请正在审核中，请耐心等待');
      } else if (this.shopApplicationStatus === 'rejected') {
        this.$message.warning('您的店铺申请未通过，请重新申请');
        this.applyShopDialogVisible = true;
      } else {
        this.$message.warning('请先完成店铺申请并等待审核通过');
        this.applyShopDialogVisible = true;
      }
    },
    
    // 重新申请角色
    reapply() {
      // 重置申请状态，允许重新申请
      try {
        const userData = localStorage.getItem('user');
        if (userData) {
          const user = JSON.parse(userData);
          user.typeApplyStatus = '';
          localStorage.setItem('user', JSON.stringify(user));
          this.$message.success('可以重新申请角色');
        }
      } catch (error) {
        console.error('重置申请状态失败:', error);
      }
    },
    
    // ========== 下载记录相关方法 ==========
    
    // 加载下载历史记录
    async loadDownloadHistory() {
      const userId = this.userInfo.id;
      if (!userId) {
        this.$message.warning('请先登录');
        return;
      }
      
      this.isLoading = true;
      try {
        // 调用后端获取下载历史接口
        const response = await axios.get('/api/download/history', {
          params: {
            userId: userId,
            page: this.pagination.page - 1, // 后端从0开始
            size: this.pagination.size
          }
        });
        
        if (response.data && response.data.success) {
          this.downloadRecords = response.data.data || [];
          
          // 更新分页信息
          this.pagination.total = response.data.total || 0;
          this.pagination.totalPages = response.data.totalPages || 0;
          
          // 加载下载统计信息
          await this.loadDownloadStats();
          
          console.log('下载历史加载成功:', this.downloadRecords.length, '条记录');
        } else {
          this.$message.error(response.data?.message || '加载下载记录失败');
        }
      } catch (error) {
        console.error('加载下载历史失败:', error);
        if (error.response && error.response.data) {
          this.$message.error(error.response.data.message || '加载下载记录失败');
        } else {
          this.$message.error('加载下载记录失败，请稍后重试');
        }
      } finally {
        this.isLoading = false;
        this.isRefreshing = false;
      }
    },
    
    // 加载下载统计信息
    async loadDownloadStats() {
      const userId = this.userInfo.id;
      if (!userId) return;
      
      try {
        const response = await axios.get(`/api/download/user-stats/${userId}`);
        
        if (response.data && response.data.success) {
          this.downloadStats = {
            total: response.data.data.totalDownloads || 0,
            success: response.data.data.successDownloads || 0,
            failed: response.data.data.failedDownloads || 0,
            lastDownloadTime: response.data.data.lastDownloadTime || null,
            lastSongName: response.data.data.lastSongName || null
          };
        }
      } catch (error) {
        console.error('加载下载统计失败:', error);
      }
    },
    
    // 重新下载文件
    async redownloadFile(record) {
      if (!record.songId) {
        this.$message.error('歌曲信息不完整，无法重新下载');
        return;
      }
      
      // 设置下载中状态
      this.$set(record, 'redownloading', true);
      
      try {
        // 调用后端下载接口
        const userId = this.userInfo.id;
        const response = await axios.post('/api/download/song', {
          songId: record.songId,
          userId: userId
        });
        
        if (response.data && response.data.success) {
          const downloadData = response.data;
          const downloadUrl = downloadData.downloadUrl;
          
          if (downloadUrl) {
            // 创建下载链接
            const link = document.createElement('a');
            link.href = downloadUrl;
            link.download = downloadData.fileName || `${record.songName} - ${record.artist}.mp3`;
            link.style.display = 'none';
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);
            
            this.$message.success(`正在重新下载: ${record.songName}`);
          } else {
            this.$message.error('获取下载链接失败');
          }
        } else {
          this.$message.error(response.data?.message || '重新下载失败');
        }
      } catch (error) {
        console.error('重新下载失败:', error);
        if (error.response && error.response.data) {
          this.$message.error(error.response.data.message || '重新下载失败');
        } else {
          this.$message.error('重新下载失败，请稍后重试');
        }
      } finally {
        this.$set(record, 'redownloading', false);
      }
    },
    
    // 删除单条下载记录
    async deleteDownloadRecord(record) {
      if (!record.id) {
        this.$message.error('记录ID不存在');
        return;
      }
      
      try {
        // 确认对话框
        await this.$confirm(`确定要删除下载记录 "${record.songName}" 吗？`, '确认删除', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        });
        
        // 设置删除中状态
        this.$set(record, 'deleting', true);
        
        const userId = this.userInfo.id;
        const response = await axios.delete(`/api/download/record/${record.id}`, {
          params: { userId: userId }
        });
        
        if (response.data && response.data.success) {
          this.$message.success('下载记录删除成功');
          
          // 从列表中移除
          const index = this.downloadRecords.findIndex(item => item.id === record.id);
          if (index !== -1) {
            this.downloadRecords.splice(index, 1);
          }
          
          // 更新统计
          this.downloadStats.total = Math.max(0, this.downloadStats.total - 1);
          
          // 如果当前页为空，且不是第一页，则跳转到前一页
          if (this.downloadRecords.length === 0 && this.pagination.page > 1) {
            this.pagination.page--;
            this.loadDownloadHistory();
          }
        } else {
          this.$message.error(response.data?.message || '删除失败');
        }
      } catch (error) {
        if (error !== 'cancel') {
          console.error('删除下载记录失败:', error);
          if (error.response && error.response.data) {
            this.$message.error(error.response.data.message || '删除失败');
          } else {
            this.$message.error('删除失败，请稍后重试');
          }
        }
      } finally {
        this.$set(record, 'deleting', false);
      }
    },
    
    // 清空所有下载记录
    async clearAllDownloads() {
      const userId = this.userInfo.id;
      if (!userId) return;
      
      try {
        // 确认对话框
        await this.$confirm('确定要清空所有下载记录吗？此操作不可恢复。', '确认清空', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        });
        
        this.isClearing = true;
        
        const response = await axios.delete(`/api/download/clear/${userId}`);
        
        if (response.data && response.data.success) {
          const deletedCount = response.data.deletedCount || 0;
          this.$message.success(`已清空 ${deletedCount} 条下载记录`);
          
          // 清空列表
          this.downloadRecords = [];
          
          // 重置统计和分页
          this.downloadStats = {
            total: 0,
            success: 0,
            failed: 0,
            lastDownloadTime: null,
            lastSongName: null
          };
          
          this.pagination.total = 0;
          this.pagination.page = 1;
        } else {
          this.$message.error(response.data?.message || '清空失败');
        }
      } catch (error) {
        if (error !== 'cancel') {
          console.error('清空下载记录失败:', error);
          if (error.response && error.response.data) {
            this.$message.error(error.response.data.message || '清空失败');
          } else {
            this.$message.error('清空失败，请稍后重试');
          }
        }
      } finally {
        this.isClearing = false;
      }
    },
    
    // 分页大小改变
    handleSizeChange(size) {
      this.pagination.size = size;
      this.pagination.page = 1; // 重置到第一页
      this.loadDownloadHistory();
    },
    
    // 页码改变
    handlePageChange(page) {
      this.pagination.page = page;
      this.loadDownloadHistory();
    },
    
    // 格式化文件大小
    formatFileSize(bytes) {
      if (bytes === 0 || bytes === undefined) return '0 B';
      
      const k = 1024;
      const sizes = ['B', 'KB', 'MB', 'GB'];
      const i = Math.floor(Math.log(bytes) / Math.log(k));
      
      return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
    },
    
    // 申请音乐人
    async applyForMusician() {
      this.isApplyingMusician = true;
      
      try {
        // 从 localStorage 获取当前用户信息
        const userData = localStorage.getItem('user');
        if (!userData) {
          this.$message.error('请先登录');
          this.isApplyingMusician = false;
          return;
        }
        
        const user = JSON.parse(userData);
        const userId = user.id;
        
        if (!userId) {
          this.$message.error('用户信息异常，请重新登录');
          this.isApplyingMusician = false;
          return;
        }
        
        // 发送包含 userId 的请求
        const response = await this.$axios.post('api/users/applyUserType', {
          userId: userId,
          targetUserType: 'musician'
        });
        
        // 处理响应
        if (response.status === 200 || response.status === 201) {
          this.$message.success('音乐人申请已提交，正在审核中');
          
          // 更新 localStorage 中的用户信息
          const updatedUser = {
            ...user,
            userType: 'musician',
            typeApplyStatus: 'pending'
          };
          localStorage.setItem('user', JSON.stringify(updatedUser));
          
          // 重新加载用户信息
          await this.loadUserInfo();
        } else {
          this.$message.error('申请提交失败，请稍后重试');
        }
      } catch (error) {
        console.error('申请音乐人失败:', error);
        
        if (error.response && error.response.data) {
          this.$message.error(error.response.data.message || '申请失败');
        } else {
          this.$message.error('申请失败，请检查网络连接或稍后重试');
        }
      } finally {
        this.isApplyingMusician = false;
      }
    },
    
    // 申请商家
    async applyForMerchant() {
      this.isApplyingMerchant = true;
      
      try {
        const userData = localStorage.getItem('user');
        if (!userData) {
          this.$message.error('请先登录');
          this.isApplyingMerchant = false;
          return;
        }
        
        const user = JSON.parse(userData);
        const userId = user.id;
        
        if (!userId) {
          this.$message.error('用户信息异常，请重新登录');
          this.isApplyingMerchant = false;
          return;
        }
        
        const response = await this.$axios.post('api/users/applyUserType', {
          userId: userId,
          targetUserType: 'merchant'
        });
        
        if (response.status === 200 || response.status === 201) {
          this.$message.success('商家申请已提交，正在审核中');
          
          const updatedUser = {
            ...user,
            userType: 'merchant',
            typeApplyStatus: 'pending'
          };
          localStorage.setItem('user', JSON.stringify(updatedUser));
          
          await this.loadUserInfo();
        } else {
          this.$message.error('申请提交失败，请稍后重试');
        }
      } catch (error) {
        console.error('申请商家失败:', error);
        
        if (error.response && error.response.data) {
          this.$message.error(error.response.data.message || '申请失败');
        } else {
          this.$message.error('申请失败，请检查网络连接或稍后重试');
        }
      } finally {
        this.isApplyingMerchant = false;
      }
    },
    

    // 快捷导航跳转方法
    goTo(path) {
      const routes = {
        'notifications': '/notifications',
        'messages': '/chat',
        'favorites': '/mylike',
        'recent': '/recent',
        'following': '/following',
        'orders': '/orders',
        'cart': '/cart'
      };
      
      if (routes[path]) {
        this.$router.push(routes[path]);
      } else {
        this.$message.warning('页面路径未配置');
      }
    }
  }
};
</script>

<style scoped>
/* 页面容器 */
.personal-view {
  background-color: var(--color-bg-primary);
  min-height: 100vh;
  color: var(--color-text-primary);
}

.loading-works, .empty-works {
  text-align: center;
  padding: 2rem;
  color: var(--color-text-secondary);
}

/* 官方商家特殊样式 */
.user-role.official-merchant {
  color: var(--color-primary);
  font-weight: bold;
  position: relative;
}

.user-role.official-merchant::after {
  content: '✓';
  display: inline-block;
  margin-left: 5px;
  color: var(--color-success);
  font-size: 12px;
  vertical-align: middle;
}

/* 页面头部 */
.page-header {
  background: var(--gradient-primary);
  padding: 2rem 2rem;
  color: var(--color-white);
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
}

.title-section .page-title {
  font-size: 2rem;
  font-weight: 600;
  margin-bottom: 0.5rem;
  color: var(--color-white);
}

.title-section .page-description {
  color: rgba(255, 255, 255, 0.9);
  font-size: 1rem;
}

/* 内容区域 */
.content-section {
  max-width: 1200px;
  margin: 0 auto;
  padding: 2rem;
}

.main-grid {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 2rem;
}

/* 主内容区域 */
.main-content {
  display: flex;
  flex-direction: column;
  gap: 2rem;
}

/* 卡片通用样式 */
.profile-card, .merchant-card,
.profile-header-card, .stats-card, .activity-card,
.apply-pending-card, .apply-rejected-card {
  background: var(--gradient-card);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  box-shadow: var(--glass-shadow);
  padding: 1.5rem;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.profile-card:hover, .merchant-card:hover, .profile-header-card:hover, 
.stats-card:hover, .activity-card:hover,
.apply-pending-card:hover, .apply-rejected-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.15);
}

.card-title {
  font-size: 1.25rem;
  font-weight: 600;
  margin-bottom: 1.25rem;
  color: var(--color-text-primary);
  display: flex;
  align-items: center;
}

.card-title::after {
  content: '';
  flex-grow: 1;
  height: 1px;
  background-color: var(--color-border);
  margin-left: 1rem;
  opacity: 0.5;
}

/* 申请状态卡片 */
.apply-pending-card {
  background: linear-gradient(135deg, rgba(255, 193, 7, 0.1), rgba(255, 193, 7, 0.05));
  border: 1px solid rgba(255, 193, 7, 0.2);
}

.apply-rejected-card {
  background: linear-gradient(135deg, rgba(244, 67, 54, 0.1), rgba(244, 67, 54, 0.05));
  border: 1px solid rgba(244, 67, 54, 0.2);
}

.apply-status {
  display: flex;
  align-items: center;
  gap: 1.5rem;
}

.status-icon {
  font-size: 2.5rem;
  color: var(--color-warning);
}

.apply-rejected-card .status-icon {
  color: var(--color-danger);
}

/* 下载记录卡片样式 */
.download-record-section {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  padding: 1rem 0;
}

.download-hint {
  color: var(--color-text-secondary);
  margin: 0;
  font-size: 0.9rem;
}

/* 下载记录对话框样式 */
.custom-download-dialog {
  border-radius: 12px;
  overflow: hidden;
  max-height: 80vh;
}

.download-dialog-content {
  padding: 0;
  overflow: hidden;
}

.download-dialog-content .dialog-header {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 1.5rem;
  padding-bottom: 1rem;
  border-bottom: 1px solid var(--color-border);
}

.download-dialog-content .dialog-icon {
  font-size: 1.5rem;
  color: var(--color-primary);
}

.download-dialog-content .dialog-subtitle {
  margin: 0;
  font-size: 1.1rem;
  font-weight: 500;
  color: var(--color-text-primary);
}

/* 下载统计样式 */
.download-stats {
  display: flex;
  gap: 2rem;
  margin-bottom: 1.5rem;
  padding: 1rem;
  background-color: var(--color-bg-secondary);
  border-radius: 8px;
  border: 1px solid var(--color-border);
}

.download-stats .stat-item {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.download-stats .stat-label {
  font-size: 0.9rem;
  color: var(--color-text-secondary);
}

.download-stats .stat-value {
  font-weight: 600;
  font-size: 1.1rem;
  color: var(--color-primary);
}

/* 下载操作按钮 */
.download-actions {
  display: flex;
  gap: 1rem;
  margin-bottom: 1rem;
  padding-bottom: 1rem;
  border-bottom: 1px solid var(--color-border);
}

.download-table-wrapper {
  margin: 1rem 0;
  max-height: 400px;
  overflow-x: auto;
  overflow-y: auto;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  padding: 0 8px 8px 0;
}

/* 自定义滚动条样式 */
.download-table-wrapper::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

.download-table-wrapper::-webkit-scrollbar-track {
  background: rgba(255, 255, 255, 0.1);
  border-radius: 3px;
}

.download-table-wrapper::-webkit-scrollbar-thumb {
  background: var(--color-primary-light);
  border-radius: 3px;
}

.download-table-wrapper::-webkit-scrollbar-thumb:hover {
  background: var(--color-primary);
}

/* 歌曲信息单元格样式 */
.song-info-cell {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.song-cover-small {
  width: 50px;
  height: 50px;
  border-radius: 4px;
  overflow: hidden;
  flex-shrink: 0;
}

.song-cover-small img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.song-details {
  flex: 1;
  min-width: 0;
}

.song-name {
  font-weight: 600;
  font-size: 0.95rem;
  margin-bottom: 0.25rem;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.song-artist {
  font-size: 0.85rem;
  color: var(--color-text-secondary);
  margin-bottom: 0.25rem;
}

.song-album {
  font-size: 0.8rem;
  color: var(--color-text-tertiary);
  font-style: italic;
}

/* 下载信息单元格样式 */
.download-info {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.download-time {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.85rem;
  color: var(--color-text-secondary);
}

.download-time i {
  color: var(--color-primary);
}

.file-info {
  display: flex;
  gap: 1rem;
  font-size: 0.8rem;
  color: var(--color-text-tertiary);
}

.file-size, .file-format {
  display: flex;
  align-items: center;
  gap: 0.25rem;
}

/* 分页样式 */
.download-pagination {
  display: flex;
  justify-content: center;
  margin-top: 1.5rem;
  padding-top: 1rem;
  border-top: 1px solid var(--color-border);
}

/* 空记录样式 */
.empty-records {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 3rem 0;
  color: var(--color-text-secondary);
}

.empty-records i {
  font-size: 3rem;
  margin-bottom: 1rem;
  opacity: 0.5;
}

.empty-records p {
  margin: 0;
  font-size: 1rem;
}

.empty-tips {
  font-size: 0.9rem !important;
  margin-top: 0.5rem !important;
  color: var(--color-text-tertiary) !important;
}

/* 对话框页脚 */
.dialog-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.footer-left {
  color: var(--color-text-secondary);
  font-size: 0.9rem;
}

.footer-right {
  display: flex;
  gap: 1rem;
}

.status-content h3 {
  font-size: 1.1rem;
  font-weight: 600;
  margin-bottom: 0.5rem;
  color: var(--color-text-primary);
}

.status-content p {
  color: var(--color-text-secondary);
  margin-bottom: 1rem;
}

/* 表单样式 */
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1.25rem;
  margin-bottom: 1.5rem;
}

.form-field {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.form-field label {
  font-size: 0.9rem;
  font-weight: 500;
  color: var(--color-text-primary);
}

.form-control {
  width: 100%;
  padding: 12px 16px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background-color: var(--color-white);
  font-size: 14px;
  transition: all 0.3s ease;
}

.form-control:focus {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 2px rgba(108, 92, 231, 0.2);
  outline: none;
}

.form-control:read-only {
  background-color: var(--color-bg-secondary);
  cursor: not-allowed;
}

.form-hint {
  font-size: 0.8rem;
  color: var(--color-text-secondary);
  margin-top: 0.25rem;
}

/* 手机号字段样式 */
.phone-field {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.phone-binded {
  display: flex;
  align-items: center;
  gap: 1rem;
  padding: 12px 16px;
  background-color: rgba(103, 194, 58, 0.1);
  border: 1px solid rgba(103, 194, 58, 0.3);
  border-radius: 8px;
}

.phone-unbind {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  padding: 12px 16px;
  background-color: rgba(64, 158, 255, 0.1);
  border: 1px dashed rgba(64, 158, 255, 0.3);
  border-radius: 8px;
}

.phone-status {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.unbind-info {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.binded-text {
  color: var(--color-success);
  font-weight: 500;
}

.unbind-text {
  color: var(--color-text-secondary);
}

.phone-number {
  flex: 1;
  font-weight: 500;
}

.change-btn, .bind-btn {
  padding: 6px 12px;
  font-size: 0.85rem;
  white-space: nowrap;
}

.bind-btn {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding: 8px 16px;
  font-weight: 500;
}

.phone-tips {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.8rem;
  color: var(--color-text-secondary);
  padding: 8px 12px;
  background-color: var(--color-bg-secondary);
  border-radius: 6px;
  margin-top: 0.5rem;
}

/* 错误和成功消息 */
.error-message {
  color: var(--color-error);
  font-size: 0.8rem;
  margin-top: 0.25rem;
}

.success-message {
  color: var(--color-success);
  font-size: 0.8rem;
  margin-top: 0.25rem;
}

/* 表单操作按钮 */
.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 1rem;
  margin-top: 1.5rem;
}

/* 按钮样式 */
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  padding: 10px 20px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
  border: none;
  outline: none;
  gap: 0.5rem;
  min-width: 80px;
}

.btn.primary {
  background-color: var(--color-primary);
  color: var(--color-white);
}

.btn.primary:hover:not(:disabled) {
  background-color: var(--color-primary-dark);
  transform: translateY(-1px);
}

.btn.primary:disabled {
  background-color: var(--color-primary-light);
  cursor: not-allowed;
  opacity: 0.6;
}

.btn.primary:active:not(:disabled) {
  transform: translateY(0);
  box-shadow: inset 0 2px 4px rgba(0, 0, 0, 0.2);
}

.btn.secondary {
  background: var(--gradient-secondary);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--color-primary);
  color: var(--color-primary);
}

.btn.secondary:hover {
  background: linear-gradient(135deg, rgba(168, 216, 234, 0.4), rgba(170, 150, 218, 0.3));
}

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 链接按钮 */
.link-btn {
  color: var(--color-primary);
  background: none;
  border: none;
  font-size: 0.9rem;
  font-weight: 500;
  cursor: pointer;
  padding: 0.5rem;
  transition: all 0.3s ease;
}

.link-btn:hover {
  color: var(--color-primary-dark);
  text-decoration: underline;
}

/* 音乐人专属样式 */
.musician-content {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.creation-overview-card {
  background: var(--gradient-primary);
  color: white;
  border-radius: 12px;
  padding: 1.5rem;
  box-shadow: 0 8px 32px rgba(59, 130, 246, 0.3);
}

.card-header-with-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1rem;
}

.card-header-with-actions .link-btn {
  color: rgba(255, 255, 255, 0.9);
  font-size: 0.9rem;
}

.card-header-with-actions .link-btn:hover {
  color: white;
  text-decoration: underline;
}

.creation-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 1rem;
  margin-top: 1rem;
}

.stat-item {
  text-align: center;
  padding: 0.75rem;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 8px;
  backdrop-filter: blur(10px);
}

.stat-value {
  font-size: 1.5rem;
  font-weight: 600;
  margin-bottom: 0.25rem;
}

.stat-label {
  font-size: 0.8rem;
  opacity: 0.9;
}

.quick-creation-card {
  background: var(--gradient-card);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  padding: 1.5rem;
}

.creation-actions {
  display: grid;
  grid-template-columns: 1fr;
  gap: 1rem;
  margin-top: 1rem;
}

.creation-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 1.5rem 1rem;
  background: var(--gradient-secondary);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
  color: var(--color-text-primary);
}

.creation-btn.primary {
  background: var(--gradient-primary);
  color: white;
  border-color: transparent;
}

.creation-btn.primary:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.15);
}

.creation-btn.primary i {
  color: white;
}

.creation-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  border-color: var(--color-primary);
}

.creation-btn i {
  font-size: 1.5rem;
  margin-bottom: 0.5rem;
  color: var(--color-primary);
}

.recent-works-card {
  background: var(--gradient-card);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  padding: 1.5rem;
  margin-top: 1.5rem;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1rem;
}

.card-title {
  font-size: 1.25rem;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0;
}

.link-btn {
  font-size: 0.9rem;
  color: var(--color-primary);
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
  transition: color 0.3s ease;
}

.link-btn:hover {
  color: var(--color-primary-dark);
  text-decoration: underline;
}

.works-list {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  max-height: 240px;
  overflow-y: auto;
  border-radius: 8px;
}

.works-list::-webkit-scrollbar {
  width: 6px;
}

.works-list::-webkit-scrollbar-track {
  background: rgba(255, 255, 255, 0.1);
  border-radius: 3px;
}

.works-list::-webkit-scrollbar-thumb {
  background: var(--color-primary-light);
  border-radius: 3px;
}

.works-list::-webkit-scrollbar-thumb:hover {
  background: var(--color-primary);
}

.work-item {
  display: flex;
  align-items: center;
  gap: 1rem;
  padding: 1rem;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 8px;
  border: 1px solid var(--color-border);
  transition: all 0.3s ease;
  cursor: pointer;
}

.work-item:hover {
  background: rgba(255, 255, 255, 0.1);
  border-color: var(--color-primary);
}

.work-index {
  width: 24px;
  font-size: 1rem;
  font-weight: 600;
  color: var(--color-text-secondary);
  text-align: center;
}

.work-cover {
  width: 48px;
  height: 48px;
  border-radius: 4px;
  overflow: hidden;
  flex-shrink: 0;
}

.work-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.work-info {
  flex: 1;
  min-width: 0;
}

.work-title {
  font-size: 1rem;
  font-weight: 600;
  margin: 0 0 0.25rem 0;
  color: var(--color-text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.work-artist {
  font-size: 0.85rem;
  color: var(--color-text-secondary);
  margin: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 商家卡片样式优化 */
.merchant-primary-btn {
  display: inline-flex;
  align-items: center;
  gap: 0.75rem;
  padding: 0.75rem 1.5rem;
  font-size: 1rem;
  font-weight: 600;
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-dark));
  color: white;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.merchant-primary-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.2);
  background: linear-gradient(135deg, var(--color-primary-dark), var(--color-primary));
}

.merchant-primary-btn:active {
  transform: translateY(0);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.merchant-primary-btn i {
  font-size: 1.25rem;
}

.card-actions {
  margin-bottom: 1.5rem;
}

.merchant-stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 1.25rem;
  margin-bottom: 2rem;
  position: relative;
}

.stats-loading {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  align-items: center;
  gap: 0.5rem;
  color: var(--color-text-secondary);
  font-size: 0.9rem;
  background: rgba(255, 255, 255, 0.9);
  padding: 1rem 2rem;
  border-radius: 8px;
  box-shadow: var(--glass-shadow);
  z-index: 10;
}

.stats-loading .el-icon-loading {
  animation: rotate 1s linear infinite;
}

@keyframes rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.merchant-stat-item {
  position: relative;
  padding: 1.5rem;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.1), rgba(255, 255, 255, 0.05));
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  backdrop-filter: blur(15px);
  text-align: center;
  transition: all 0.3s ease;
  overflow: hidden;
}

.merchant-stat-item::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 3px;
  background: linear-gradient(90deg, var(--color-primary), var(--color-secondary));
}

.merchant-stat-item:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  border-color: rgba(255, 255, 255, 0.2);
}

.merchant-stat-item .stat-icon {
  font-size: 1.5rem;
  color: var(--color-primary);
  margin-bottom: 0.75rem;
  transition: all 0.3s ease;
}

.merchant-stat-item:hover .stat-icon {
  transform: scale(1.1);
  color: var(--color-secondary);
}

.merchant-stat-item .stat-value {
  font-size: 1.75rem;
  font-weight: 700;
  margin-bottom: 0.25rem;
  color: var(--color-text-primary);
}

.merchant-stat-item .stat-label {
  font-size: 0.85rem;
  color: var(--color-text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.merchant-quick-actions {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 1rem;
}

.merchant-action-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  padding: 1.25rem 1rem;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.1), rgba(255, 255, 255, 0.05));
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 10px;
  color: var(--color-text-primary);
  cursor: pointer;
  transition: all 0.3s ease;
  text-align: center;
}

.merchant-action-btn:hover {
  transform: translateY(-3px);
  background: linear-gradient(135deg, var(--color-primary-light), var(--color-primary));
  border-color: var(--color-primary);
  color: white;
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.15);
}

.merchant-action-btn i {
  font-size: 1.5rem;
  transition: all 0.3s ease;
}

.merchant-action-btn:hover i {
  transform: scale(1.1) rotate(5deg);
}

.merchant-action-btn span {
  font-size: 0.85rem;
  font-weight: 500;
}

/* 店铺状态显示样式 */
.apply-status-section {
  display: flex;
  align-items: flex-start;
  gap: 1rem;
  margin-bottom: 1.5rem;
  padding: 1.5rem;
  border-radius: var(--border-radius);
}

.apply-status-section.pending {
  background-color: rgba(245, 158, 11, 0.1);
  border-left: 3px solid var(--color-warning);
}

.apply-status-section.rejected {
  background-color: rgba(239, 68, 68, 0.1);
  border-left: 3px solid var(--color-error);
}

.status-icon {
  font-size: 2rem;
}

.status-icon.pending {
  color: var(--color-warning);
}

.status-icon.rejected {
  color: var(--color-error);
}

.status-content {
  flex: 1;
}

.status-title {
  font-size: 1rem;
  font-weight: 600;
  margin-bottom: 0.5rem;
  color: var(--color-text-primary);
}

.status-description {
  font-size: 0.9rem;
  color: var(--color-text-secondary);
  line-height: 1.4;
  margin-bottom: 1rem;
}

/* 店铺名称样式 - 修改版 */
.shop-name-section {
  margin-bottom: 1.5rem;
  padding: 1.5rem;
  background: linear-gradient(135deg, rgba(108, 92, 231, 0.1), rgba(108, 92, 231, 0.05));
  border-radius: 12px;
  border-left: 4px solid var(--color-primary);
  box-shadow: 0 2px 8px rgba(108, 92, 231, 0.1);
}

.shop-name-header {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 1rem;
}

.shop-name-header i {
  font-size: 1.5rem;
  color: var(--color-primary);
}

.shop-name-title {
  font-size: 1.25rem;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.shop-name-details {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin-bottom: 0.75rem;
  padding: 0.75rem;
  background-color: rgba(255, 255, 255, 0.8);
  border-radius: 8px;
}

.shop-name-label {
  font-weight: 500;
  color: var(--color-text-secondary);
  font-size: 0.95rem;
}

.shop-name-value {
  font-weight: 600;
  color: var(--color-primary);
  font-size: 1.1rem;
}

.shop-desc {
  display: flex;
  align-items: flex-start;
  gap: 0.5rem;
  margin-bottom: 0.75rem;
  padding: 0.75rem;
  background-color: rgba(255, 255, 255, 0.6);
  border-radius: 8px;
  font-size: 0.9rem;
  line-height: 1.4;
}

.shop-desc-label {
  font-weight: 500;
  color: var(--color-text-secondary);
  white-space: nowrap;
}

.shop-desc-value {
  color: var(--color-text-primary);
  flex: 1;
}

.shop-create-time {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.85rem;
  color: var(--color-text-secondary);
  padding: 0.5rem 0.75rem;
  background-color: rgba(255, 255, 255, 0.4);
  border-radius: 6px;
}

.shop-create-time i {
  color: var(--color-primary);
}

/* 无店铺提示样式 */
.no-shop-section {
  display: flex;
  align-items: flex-start;
  gap: 1rem;
  margin-bottom: 1.5rem;
  padding: 1.5rem;
  background-color: rgba(245, 158, 11, 0.1);
  border-radius: var(--border-radius);
  border-left: 3px solid var(--color-warning);
}

.no-shop-icon {
  font-size: 1.5rem;
  color: var(--color-warning);
  margin-top: 0.25rem;
}

.no-shop-content {
  flex: 1;
}

.no-shop-title {
  font-size: 1rem;
  font-weight: 600;
  color: var(--color-warning);
  margin-bottom: 0.5rem;
}

.no-shop-description {
  font-size: 0.9rem;
  color: var(--color-text-secondary);
  line-height: 1.4;
  margin-bottom: 1rem;
}

.apply-shop-btn {
  margin-top: 0.5rem;
}

.apply-shop-btn:hover {
  background: linear-gradient(135deg, var(--color-primary-light), var(--color-primary));
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .merchant-stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .merchant-quick-actions {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .merchant-stats-grid {
    grid-template-columns: 1fr;
  }
  
  .merchant-quick-actions {
    grid-template-columns: 1fr;
  }
  
  .merchant-primary-btn {
    width: 100%;
    justify-content: center;
  }
}

/* 侧边栏样式 */
.sidebar {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

/* 头像卡片 */
.profile-header-card {
  text-align: center;
}

.avatar-container {
  margin-bottom: 1.5rem;
}

.avatar-wrapper {
  position: relative;
  width: 140px;
  height: 140px;
  margin: 0 auto 1rem;
  border-radius: 50%;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  cursor: pointer;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-avatar {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  object-fit: cover;
  border: none;
  transition: all 0.3s ease;
}

.avatar-wrapper:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  transform: scale(1.02);
}

.avatar-overlay {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  background-color: rgba(0, 0, 0, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: all 0.3s ease;
}

.avatar-wrapper:hover .avatar-overlay {
  opacity: 1;
}

.avatar-overlay i {
  color: white;
  font-size: 1.5rem;
}

/* 添加上传中的遮罩样式 */
.avatar-uploading {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  background-color: rgba(0, 0, 0, 0.7);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  z-index: 10;
}

.avatar-uploading i {
  font-size: 1.5rem;
  margin-bottom: 0.5rem;
  animation: spin 1s linear infinite;
}

.avatar-uploading span {
  font-size: 0.8rem;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

/* 禁用按钮样式 */
.change-avatar-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.change-avatar-btn {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
  border-radius: 8px;
  padding: 0.5rem 1rem;
  font-size: 0.85rem;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
  color: var(--color-primary);
}

.change-avatar-btn:hover:not(:disabled) {
  background: var(--gradient-secondary);
}

.user-name {
  font-size: 1.25rem;
  font-weight: 600;
  margin-bottom: 0.25rem;
  color: var(--color-text-primary);
}

.user-role {
  display: inline-block;
  background-color: rgba(108, 92, 231, 0.1);
  color: var(--color-primary);
  font-size: 0.8rem;
  padding: 0.25rem 0.75rem;
  border-radius: 999px;
  margin-bottom: 0.75rem;
}

.user-login-info {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  margin-top: 1rem;
}

.login-method {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  font-size: 0.85rem;
  color: var(--color-text-secondary);
}

.status-indicator {
  display: flex;
  align-items: center;
  justify-content: center;
}

.status-enabled i {
  color: var(--color-success);
  font-size: 0.8rem;
}

/* 快捷导航 */
.shortcut-nav {
  background: var(--gradient-card);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  box-shadow: var(--glass-shadow);
  padding: 1.5rem;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.shortcut-nav:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.1);
}

.nav-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 1rem;
  margin-top: 1rem;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  padding: 0.75rem 1rem;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
  color: var(--color-text-primary);
}

.nav-item:hover {
  border-color: var(--color-primary);
  background: rgba(108, 92, 231, 0.05);
  transform: translateX(4px);
}

.nav-item i {
  font-size: 1.25rem;
  color: var(--color-primary);
  width: 24px;
  text-align: center;
}

.nav-item span {
  font-size: 0.9rem;
  font-weight: 500;
}

/* 统计卡片 */
.stats-list {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.stat-row {
  display: flex;
  justify-content: space-between;
  padding: 0.5rem 0;
  border-bottom: 1px solid var(--color-border);
}

.stat-row:last-child {
  border-bottom: none;
}

.stat-label {
  color: var(--color-text-secondary);
  font-size: 0.9rem;
}

.stat-value {
  font-weight: 600;
  color: var(--color-primary);
}

/* 活动卡片 */
.activity-list {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.activity-item {
  display: flex;
  gap: 1rem;
  padding: 0.5rem 0;
  border-bottom: 1px solid var(--color-border);
}

.activity-item:last-child {
  border-bottom: none;
}

.activity-item i {
  color: var(--color-primary);
  font-size: 1.1rem;
  margin-top: 0.25rem;
}

.activity-content {
  flex: 1;
}

.activity-text {
  display: block;
  font-size: 0.9rem;
  margin-bottom: 0.25rem;
  color: var(--color-text-primary);
}

.activity-time {
  font-size: 0.8rem;
  color: var(--color-text-disabled);
}

/* 分享记录 */
.share-list {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.share-item {
  display: flex;
  gap: 1rem;
  padding: 0.5rem 0;
  border-bottom: 1px solid var(--color-border);
}

.share-item:last-child {
  border-bottom: none;
}

.share-type-icon {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  flex-shrink: 0;
}

.share-type-icon.post {
  background: rgba(24, 144, 255, 0.1);
  color: var(--color-primary);
}

.share-type-icon.song {
  background: rgba(16, 185, 129, 0.1);
  color: var(--color-success);
}

.share-type-icon.event {
  background: rgba(245, 158, 11, 0.1);
  color: var(--color-warning);
}

.share-content {
  flex: 1;
}

.share-text {
  display: block;
  font-size: 0.9rem;
  margin-bottom: 0.25rem;
  color: var(--color-text-primary);
  line-height: 1.4;
}

.share-time {
  font-size: 0.8rem;
  color: var(--color-text-disabled);
}

.card-header-with-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1rem;
}

.card-header-with-actions .link-btn {
  font-size: 0.8rem;
  color: var(--color-primary);
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
  transition: color 0.3s ease;
}

.card-header-with-actions .link-btn:hover {
  color: var(--color-primary-dark);
  text-decoration: underline;
}

/* 用户申请组件样式 */
.apply-card {
  background: var(--gradient-card);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  box-shadow: var(--glass-shadow);
  padding: 1.5rem;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.apply-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.1);
}

.apply-content {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.apply-description {
  color: var(--color-text-secondary);
  margin: 0;
}

.apply-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 1.25rem;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  transition: all 0.3s ease;
}

.apply-option:hover {
  border-color: var(--color-primary);
  background: rgba(108, 92, 231, 0.05);
}

.apply-info {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.apply-icon {
  font-size: 1.75rem;
  color: var(--color-primary);
}

.apply-details {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}

.apply-title {
  font-size: 1.1rem;
  font-weight: 600;
  margin: 0;
}

.apply-benefits {
  font-size: 0.85rem;
  color: var(--color-text-secondary);
  margin: 0;
}

.apply-btn {
  min-width: 100px;
}

.apply-note {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 0.8rem;
  color: var(--color-text-secondary);
  padding: 0.75rem 1rem;
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.2);
  border-radius: 8px;
}

.apply-note i {
  color: var(--color-error);
  font-size: 0.9rem;
}

/* 自定义手机绑定对话框样式 */
.custom-phone-dialog .el-dialog__header {
  padding-bottom: 10px;
  border-bottom: 1px solid var(--color-border);
}

.custom-phone-dialog .el-dialog__body {
  padding: 24px 20px;
}

.custom-phone-dialog .el-dialog__footer {
  padding: 16px 20px;
  border-top: 1px solid var(--color-border);
}

.phone-dialog-content {
  padding: 0;
}

.dialog-header {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  margin-bottom: 24px;
}

.dialog-icon {
  font-size: 48px;
  color: var(--color-primary);
  margin-bottom: 12px;
}

.dialog-subtitle {
  font-size: 14px;
  color: var(--color-text-secondary);
  font-weight: normal;
  margin: 0;
  line-height: 1.5;
}

.field-wrapper {
  margin-bottom: 20px;
}

.field-label {
  display: block;
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 8px;
}

.input-with-verify {
  display: flex;
  gap: 12px;
  align-items: center;
}

.phone-input-wrapper {
  flex: 1;
  display: flex;
  align-items: center;
  background-color: var(--color-bg-primary);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  overflow: hidden;
  transition: all 0.3s ease;
}

.phone-input-wrapper:focus-within {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 2px rgba(108, 92, 231, 0.1);
}

.country-code {
  padding: 0 12px;
  font-size: 14px;
  color: var(--color-text-secondary);
  border-right: 1px solid var(--color-border);
}

.phone-input {
  flex: 1;
  border: none;
  background: transparent;
  padding: 12px;
  font-size: 14px;
  outline: none;
}

.code-input {
  padding: 12px;
  font-size: 14px;
  letter-spacing: 2px;
}

.verify-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 12px 20px;
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-dark));
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  white-space: nowrap;
  min-width: 110px;
  transition: all 0.3s ease;
  box-shadow: 0 2px 4px rgba(108, 92, 231, 0.2);
  gap: 5px;
}

.verify-btn:hover:not(.disabled) {
  transform: translateY(-1px);
  box-shadow: 0 4px 8px rgba(108, 92, 231, 0.3);
}

.verify-btn.disabled {
  background-color: var(--color-text-disabled);
  background-image: none;
  cursor: not-allowed;
  opacity: 0.6;
  box-shadow: none;
}

.field-tips {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-top: 6px;
}

.dialog-notice {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 12px 16px;
  background-color: rgba(108, 92, 231, 0.05);
  border: 1px solid rgba(108, 92, 231, 0.1);
  border-radius: 8px;
  margin-top: 8px;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.dialog-notice i {
  color: var(--color-primary);
  margin-top: 2px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 16px;
}

.dialog-footer .btn {
  min-width: 90px;
  padding: 10px 20px;
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .main-grid {
    grid-template-columns: 1fr;
  }
  
  .sidebar {
    order: -1;
  }
  
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .download-stats {
    flex-direction: column;
    gap: 1rem;
  }
}

@media (max-width: 768px) {
  .content-section {
    padding: 1rem;
  }
  
  .form-grid {
    grid-template-columns: 1fr;
  }
  
  .creation-stats {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .creation-actions {
    grid-template-columns: 1fr;
  }
  
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .quick-actions {
    flex-direction: column;
  }
  
  .input-with-verify {
    flex-direction: column;
  }
  
  .verify-btn {
    width: 100%;
  }
  
  .apply-status {
    flex-direction: column;
    text-align: center;
  }
  
  .dialog-footer {
    flex-direction: column;
    gap: 1rem;
  }
  
  .footer-left, .footer-right {
    width: 100%;
    justify-content: center;
  }
  
  .song-info-cell {
    flex-direction: column;
    align-items: flex-start;
    gap: 0.5rem;
  }
}

@media (max-width: 480px) {
  .page-header {
    padding: 1rem;
  }
  
  .title-section .page-title {
    font-size: 1.5rem;
  }
  
  .card-title {
    font-size: 1.1rem;
  }
  
  .form-actions {
    flex-direction: column;
  }
  
  .btn {
    width: 100%;
    justify-content: center;
  }
  
  .stats-grid {
    grid-template-columns: 1fr;
  }
  
  .avatar-wrapper {
    width: 120px;
    height: 120px;
  }
  
  .phone-binded {
    flex-direction: column;
    align-items: flex-start;
    gap: 0.5rem;
  }
  
  .dialog-footer {
    flex-direction: column;
  }
  
  .dialog-footer .btn {
    width: 100%;
  }
  
  .download-actions {
    flex-direction: column;
  }
  
  .el-button-group {
    display: flex;
    flex-direction: column;
    gap: 0.5rem;
  }
}
</style>