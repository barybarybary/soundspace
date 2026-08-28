<template>
  <div class="recommend-container">
    <!-- 页面标题和描述 -->
    <header class="recommend-header">
      <h2 class="page-title">今日推荐</h2>
      <p class="page-subtitle">为你精选的音乐内容，开启美好的一天。</p>
    </header>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <i class="el-icon-loading loading-icon"></i>
      <p>加载中...</p>
    </div>

    <!-- 错误状态 -->
    <div v-else-if="error" class="error-container">
      <i class="el-icon-error error-icon"></i>
      <p>{{ error }}</p>
      <el-button type="primary" @click="loadData">重试</el-button>
    </div>

    <!-- 内容区域 -->
    <template v-else>
      <!-- 推荐卡片网格 - 主要推荐 -->
      <div class="recommend-main-grid">
        <!-- 品牌展示卡片 -->
        <template v-if="brandsLoading">
          <div class="loading-skeleton" v-for="i in 3" :key="i"></div>
        </template>
        <template v-else>
          <div class="main-recommend-card brand-card" v-for="brand in shuffledBrands" :key="brand.id" @click="exploreBrand(brand)">
            <div class="brand-logo" style="cursor: pointer;">
              <img :src="brand.logo" :alt="brand.name" class="brand-logo-img" @error="handleImageError">
            </div>
            <h3 class="brand-name">{{ brand.name }}</h3>
            <p class="brand-description">{{ brand.description }}</p>
          </div>
        </template>

        <!-- 社区互动卡片 -->
        <div class="main-recommend-card community-card">
          <div class="card-icon">
            <i class="el-icon-user"></i>
          </div>
          <h3 class="card-title">音乐社区</h3>
          <p class="card-description">与志同道合的音乐爱好者交流、分享、互动，发现更多好音乐。</p>
          <button class="community-btn" @click="joinCommunity">立即加入</button>
        </div>
      </div>

      <!-- 热门歌曲部分 -->
      <section class="section-container">
        <div class="section-header">
          <div class="section-title-with-sync">
            <h3>热门歌曲</h3>
            <div class="sync-controls">
              <el-tooltip 
                content="同步OSS音频数据到数据库" 
                placement="top"
              >
                <el-button 
                  type="text" 
                  :loading="syncing" 
                  @click="syncOssData"
                  class="sync-btn"
                >
                  <i class="el-icon-refresh"></i>
                  {{ syncing ? '同步中...' : '同步数据' }}
                </el-button>
              </el-tooltip>
              
              <el-tooltip 
                content="从OSS加载数据" 
                placement="top"
                v-if="showLoadFromOss"
              >
                <el-button 
                  type="text" 
                  @click="loadFromOss"
                  class="oss-btn"
                >
                  <i class="el-icon-download"></i>
                  从OSS加载
                </el-button>
              </el-tooltip>
              
              <el-tooltip 
                content="手动刷新热门歌曲" 
                placement="top"
              >
                <el-button 
                  type="text" 
                  @click="manualRefreshSongs"
                  class="refresh-btn"
                >
                  <i class="el-icon-refresh"></i>
                  刷新歌曲
                </el-button>
              </el-tooltip>
            </div>
          </div>
          <router-link to="/rank" class="more-link">查看全部</router-link>
        </div>
        
        <!-- 数据状态提示 -->
        <div v-if="dataStatusMessage" class="data-status-message" :class="dataStatusType">
          <i :class="dataStatusIcon"></i>
          <span>{{ dataStatusMessage }}</span>
          <span v-if="syncResult" class="sync-result">同步结果: {{ syncResult }}</span>
          <el-button 
            v-if="dataStatusType === 'warning' || dataStatusType === 'error'" 
            type="text" 
            size="mini" 
            @click="syncOssData"
            class="status-action-btn"
          >
            立即同步
          </el-button>
        </div>
        

        
        <div class="songs-grid">
          <div class="song-card" v-for="song in recommendData.hotSongs" :key="song.id" @click="playSong(song)">
            <div class="song-image">
              <img :src="song.coverUrl || getRandomCover(song.artist, song.id)" alt="歌曲封面" class="cover-img">
              <div class="song-overlay">
                <button class="play-btn-small">
                  <i class="el-icon-video-play"></i>
                </button>
              </div>
            </div>
            <div class="song-info">
              <h4 class="song-name">{{ song.name }}</h4>
              <p class="song-artist">{{ song.artist }}</p>
              <div class="song-metadata" v-if="song.showMetadata">
                <span v-if="song.duration" class="duration">
                  <i class="el-icon-time"></i> {{ song.duration }}
                </span>
                <span v-if="song.playCount" class="play-count">
                  <i class="el-icon-headset"></i> {{ formatNumber(song.playCount) }}
                </span>
              </div>
            </div>
            <button class="song-like" @click.stop="toggleLike(song)">
              <svg v-if="song.liked" class="w-4 h-4 text-red-500" fill="currentColor" viewBox="0 0 20 20">
                <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
              </svg>
              <svg v-else class="w-4 h-4 text-gray-400 hover:text-gray-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4.318 6.318a4.5 4.5 0 000 6.364L12 20.364l7.682-7.682a4.5 4.5 0 00-6.364-6.364L12 7.636l-1.318-1.318a4.5 4.5 0 00-6.364 0z" />
              </svg>
            </button>
          </div>
          
          <!-- 空状态 -->
          <div v-if="!loading && recommendData.hotSongs.length === 0" class="empty-songs">
            <i class="el-icon-headset"></i>
            <p>暂无热门歌曲</p>
            <p class="empty-hint">请点击上方"同步数据"按钮从OSS加载音乐</p>
            <div class="empty-actions">
              <el-button type="primary" size="small" @click="syncOssData">
                <i class="el-icon-refresh"></i> 同步数据
              </el-button>
              <el-button type="default" size="small" @click="loadFromOss">
                <i class="el-icon-download"></i> 从OSS加载
              </el-button>
            </div>
          </div>
        </div>
      </section>

      <!-- 最新上架部分 -->
      <section class="section-container">
        <div class="section-header">
          <h3>最新上架</h3>
          <router-link to="/shop" class="more-link">查看全部</router-link>
        </div>
        <div class="new-releases-scroll-container">
          <div class="new-releases-grid horizontal-scroll">
            <div class="new-release-card" v-for="item in recommendData.newReleases" :key="item.id" @click="viewItem(item)">
              <div class="release-image">
                <img :src="item.image || getRandomCover(item.name, item.id)" alt="商品图片" class="cover-img">
                <div class="release-badge">新上架</div>
              </div>
              <div class="release-info">
                <h4 class="release-name">{{ item.name }}</h4>
                <p class="release-category">{{ item.category }}</p>
                <div class="release-footer">
                  <span class="price">¥{{ item.price }}</span>
                  <button class="view-btn" @click.stop="viewItem(item)">查看</button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 社区活动部分 -->
      <section class="section-container">
        <div class="section-header">
          <h3>社区活动</h3>
          <router-link to="/events" class="more-link">查看全部</router-link>
        </div>
        <div class="community-events">
          <template v-if="recommendData.communityPosts && recommendData.communityPosts.length > 0">
            <div class="event-card" v-for="event in recommendData.communityPosts" :key="event.id">
              <div class="event-image">
                <img :src="event.avatar" alt="活动图片" class="event-img">
                <div class="event-badge">活动</div>
              </div>
              <div class="event-info">
                <div class="event-header">
                  <h4 class="event-title">{{ event.username }}</h4>
                  <span class="event-time">{{ event.postTime }}</span>
                </div>
                <p class="event-description">{{ event.content }}</p>
                <div class="event-stats">
                  <span class="event-stat">
                    <i class="el-icon-star-off" :class="{ 'liked': event.liked }"></i>
                    {{ event.likes }} 感兴趣
                  </span>
                  <span class="event-stat">
                    <i class="el-icon-chat-dot-round"></i>
                    {{ event.comments }} 评论
                  </span>
                </div>
                <button class="event-btn" @click="viewEvent(event)">查看详情</button>
              </div>
            </div>
          </template>
          <div v-else class="empty-events">
            <i class="el-icon-date"></i>
            <p>暂无社区活动</p>
            <p class="empty-hint">精彩活动即将上线，敬请期待！</p>
          </div>
        </div>
      </section>

      <!-- 精选歌单部分 -->
      <section class="section-container">
        <div class="section-header">
          <div class="section-title-with-sync">
            <h3>精选歌单</h3>
            <div class="sync-controls">
              <el-tooltip 
                content="手动刷新精选歌单" 
                placement="top"
              >
                <el-button 
                  type="text" 
                  @click="manualRefreshPlaylists"
                  class="refresh-btn"
                >
                  <i class="el-icon-refresh"></i>
                  刷新歌单
                </el-button>
              </el-tooltip>
            </div>
          </div>
          <router-link to="/playlists/more" class="more-link">查看全部</router-link>
        </div>
        <div class="playlist-scroll-container">
          <div class="playlist-grid horizontal-scroll">
            <div
              class="playlist-card"
              v-for="playlist in featuredPlaylists"
              :key="playlist.id"
              @click="viewPlaylist(playlist)"
            >
              <div class="card-cover">
                <img :src="playlist.coverUrl || playlist.cover" alt="歌单封面">
                <div class="play-overlay">
                  <button class="play-button" @click.stop="playAll(playlist)">
                    <i class="el-icon-video-play"></i>
                  </button>
                </div>
                <div class="hot-tag" v-if="playlist.isHot">热门</div>
                <div class="song-count">{{ playlist.songCount }}首</div>
              </div>
              <div class="card-content">
                <h3 class="card-title">{{ playlist.title || playlist.name }}</h3>
                <p class="card-desc">{{ playlist.description || playlist.desc }}</p>
                <div class="card-actions">
                  <div class="action-buttons">
                    <button class="action-btn" @click.stop="toggleLikePlaylist(playlist)">
                      <svg v-if="playlist.liked" class="w-4 h-4 text-red-500" fill="currentColor" viewBox="0 0 20 20">
                        <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
                      </svg>
                      <svg v-else class="w-4 h-4 text-gray-400 hover:text-gray-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4.318 6.318a4.5 4.5 0 000 6.364L12 20.364l7.682-7.682a4.5 4.5 0 00-6.364-6.364L12 7.636l-1.318-1.318a4.5 4.5 0 00-6.364 0z" />
                      </svg>
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 推荐关注部分 -->
      <section class="section-container">
        <div class="section-header">
          <h3>推荐关注</h3>
          <router-link to="/community/users" class="more-link">查看全部</router-link>
        </div>
        <div class="users-grid">
          <div class="user-card" v-for="user in filteredRecommendedUsers" :key="user.id">
            <div class="user-avatar-container">
              <el-avatar 
                :size="60" 
                :src="user.avatarUrl" 
                class="user-avatar"
                @error="handleAvatarError"
              >{{ getUserInitial(user.name) }}</el-avatar>
              <div class="verified-badge" v-if="user.verified">
                <i class="el-icon-check"></i>
              </div>
            </div>
            <div class="user-info">
              <h4 class="username">{{ user.name }}</h4>
              <button class="follow-btn" :class="{ 'followed': user.followed }" @click="toggleFollow(user)">
                {{ user.followed ? '已关注' : '关注' }}
              </button>
            </div>
          </div>
        </div>
      </section>
      

    </template>
  </div>
</template>

<script>
export default {
  name: 'RecommendView',
  data() {
    return {
      loading: true,
      error: null,
      syncing: false, // 同步状态
      showLoadFromOss: true, // 显示从OSS加载按钮
      syncResult: null, // 同步结果消息
      dataStatusMessage: '', // 数据状态消息
      dataStatusType: '', // 数据状态类型: info, success, warning, error
      dataStatusIcon: '', // 数据状态图标
      forceRefresh: false, // 强制刷新标志
      refreshCount: 0, // 刷新计数器
      refreshSeed: null, // 刷新随机种子
      manualRefreshFlag: false, // 手动刷新标志
      currentOffset: 0, // 当前偏移量
      
      recommendData: {
        hotSongs: [],
        newReleases: [],
        featuredPlaylists: [],
        recommendedUsers: [],
        communityPosts: []
      },
      
      // 精选歌单数据
      featuredPlaylists: [],
      
      // 默认头像（不使用，而是显示用户首字母）
      defaultAvatar: '',
      
      // 品牌数据
      brands: [],           // 改为空数组
      brandsLoading: false, // 用于显示加载状态
      
      currentUserId: null // 初始化为null，稍后获取
    };
  },
  created() {
    // 在created中获取用户ID并加载数据
    this.initializePage();
  },
  computed: {
    // 打乱品牌顺序并限制显示数量
    shuffledBrands() {
      return this.shuffleArray([...this.brands]).slice(0, 3);
    },
    
    // 过滤推荐用户，排除管理员
    filteredRecommendedUsers() {
      return (this.recommendData.recommendedUsers || []).filter(user => {
        // 排除管理员用户，考虑不同格式的管理员标识
        const userType = String(user.userType || user.role || user.type || user.user_role || '').toLowerCase();
        const userName = String(user.name || user.username || '').toLowerCase();
        // 排除管理员用户类型和名称中包含admin的用户
        return !userType.includes('admin') && !userName.includes('admin');
      });
    }
  },
  methods: {
    // 获取品牌数据
    async fetchBrands() {
      this.brandsLoading = true;
      try {
        const response = await this.$axios.get('/api/brands');
        let brandsData = [];

        // 兼容后端可能的返回格式
        if (Array.isArray(response.data)) {
          brandsData = response.data;
        } else if (response.data && response.data.content) {
          brandsData = response.data.content;
        } else if (response.data && response.data.success && response.data.data) {
          brandsData = response.data.data;
        }

        // 只保留已上架的品牌（enabled === true）
        this.brands = brandsData.filter(b => b.enabled === true);
      } catch (error) {
        console.error('获取品牌列表失败:', error);
        // 可选：降级使用静态默认品牌
        this.brands = [];
      } finally {
        this.brandsLoading = false;
      }
    },

    // 初始化页面
    async initializePage() {
      // 清除本地存储的旧状态
      localStorage.removeItem('lastSongsState');
      localStorage.removeItem('lastRefreshSeed');
      
      // 生成新的随机种子
      this.refreshSeed = this.generateRandomSeed();
      console.log('页面初始化，生成随机种子:', this.refreshSeed);
      
      this.getCurrentUserId().then(async userId => {
        if (userId) {
          this.currentUserId = userId;
          // 先获取品牌数据
          await this.fetchBrands();
          // 再加载其他数据
          this.loadData();
        } else {
          // 用户未登录，仍然可以加载推荐数据
          // 先获取品牌数据
          await this.fetchBrands();
          // 再加载其他数据
          this.loadData();
        }
      }).catch(async error => {
        console.error('获取用户ID失败:', error);
        // 即使获取失败也加载数据
        // 先获取品牌数据
        await this.fetchBrands();
        // 再加载其他数据
        this.loadData();
      });
    },
    
    // 生成随机种子
    generateRandomSeed() {
      return Math.random().toString(36).substring(2, 15) + 
             Math.random().toString(36).substring(2, 15);
    },
    
    async loadData() {
      this.loading = true;
      this.error = null;
      this.syncResult = null;
      
      // 生成新的随机种子，确保每次刷新都不同
      this.refreshSeed = this.generateRandomSeed();
      console.log('生成新的随机种子:', this.refreshSeed);
      
      // 计算偏移量，确保每次刷新不同
      
      // 基于种子计算偏移量
      const seedHash = Math.abs(this.refreshSeed.split('').reduce((acc, char) => 
        char.charCodeAt(0) + acc, 0));
      this.currentOffset = seedHash % 20; // 0-19的偏移量
      
      // 如果是手动刷新，使用更大的偏移量范围
      if (this.manualRefreshFlag) {
        this.currentOffset = (seedHash + Date.now()) % 50; // 0-49的偏移量
      }
      
      console.log('加载数据参数:', {
        seed: this.refreshSeed,
        offset: this.currentOffset,
        refreshCount: this.refreshCount,
        manualRefresh: this.manualRefreshFlag
      });
      
      try {
        // 准备请求参数 - 使用新的API参数
        const params = {
          timestamp: Date.now(), // 添加时间戳防止缓存
          refresh: this.refreshCount, // 刷新计数器
          random: true, // 请求随机排序
          seed: this.refreshSeed, // 随机种子
          limit: 20, // 增加限制数量，确保有足够的用户数据
          offset: this.currentOffset, // 偏移量
          shuffle: true // 兼容旧参数
        };
        
        if (this.currentUserId && this.currentUserId > 0) {
          params.userId = this.currentUserId;
        }
        
        console.log('发送请求参数:', params);
        
        const response = await this.$axios.get('/api/music/recommend', {
          params: params,
          headers: {
            'Cache-Control': 'no-cache, no-store, must-revalidate',
            'Pragma': 'no-cache',
            'Expires': '0'
          }
        });

        console.log('推荐数据响应:', response.data);
        
        // 更新刷新计数器
        this.refreshCount++;
        
        if (response.data.success) {
          // 只获取非用户相关数据，用户数据将通过发现用户API获取
          this.recommendData = {
            hotSongs: response.data.data.hotSongs || [],
            newReleases: response.data.data.newReleases || [],
            featuredPlaylists: response.data.data.featuredPlaylists || [],
            communityPosts: response.data.data.communityPosts || [],
            recommendedUsers: [] // 清空，稍后通过发现用户API获取
          };
          
          // 加载发现用户数据
          await this.loadDiscoverUsers();
          
          console.log('处理后的推荐用户数据:', this.recommendData.recommendedUsers);
          console.log('推荐用户数量:', this.recommendData.recommendedUsers ? this.recommendData.recommendedUsers.length : 0);
          
          // 限制歌曲数量为10首
          if (this.recommendData.hotSongs && this.recommendData.hotSongs.length > 10) {
            this.recommendData.hotSongs = this.recommendData.hotSongs.slice(0, 10);
            console.log('已限制歌曲数量为10首');
          }
          
          // 检查是否真的有新歌曲
          const currentSongIds = new Set(this.recommendData.hotSongs.map(song => song.id));
          console.log('当前歌曲ID集合:', currentSongIds);
          
          // 如果是手动刷新，确保歌曲不同
          if (this.manualRefreshFlag && this.recommendData.hotSongs && this.recommendData.hotSongs.length > 1) {
            // 深度复制并打乱数组
            this.recommendData.hotSongs = this.shuffleArray([...this.recommendData.hotSongs]);
            console.log('手动刷新：已打乱歌曲顺序，新歌曲数量:', this.recommendData.hotSongs.length);
            console.log('新歌曲列表:', this.recommendData.hotSongs.map(s => s.name));
          }
          
          // 加载商品数据
          try {
            console.log('开始加载商品数据...');
            // 为商品请求添加随机参数，确保每次刷新都能获取不同的商品
            const productsParams = {
              page: 1,
              pageSize: 10,
              sortBy: 'newest',
              random: true,
              seed: this.refreshSeed,
              timestamp: Date.now(),
              offset: this.currentOffset
            };
            const productsResponse = await this.$axios.get('/api/products', {
              params: productsParams
            });
            console.log('商品请求参数:', productsParams);
            console.log('商品数据响应:', productsResponse.data);
            
            // 处理商品数据：兼容 PagedModel 格式和自定义包装格式
            let productsData = [];
            if (productsResponse.data && productsResponse.data.content) {
              // PagedModel 格式：直接使用 content 数组
              productsData = productsResponse.data.content;
              console.log('使用 PagedModel 格式的商品数据');
            } else if (productsResponse.data && productsResponse.data.success && productsResponse.data.data) {
              // 自定义包装格式
              productsData = productsResponse.data.data;
              console.log('使用自定义包装格式的商品数据');
            } else {
              console.warn('商品数据格式未知，使用默认数据');
            }
            
            if (productsData && productsData.length > 0) {
              console.log('原始商品数据数量:', productsData.length);
              console.log('原始商品数据:', productsData);
              
              // 过滤掉下架的商品
              productsData = productsData.filter(product => product.status !== 'unpublished');
              console.log('过滤后商品数据数量:', productsData.length);
              
              // 将商品数据映射为新上架格式
              let mappedProducts = productsData.map(product => {
                // 确保价格字段有效
                const productPrice = product.price || product.price === 0 ? product.price : 99.00;
                
                return {
                  id: product.id,
                  name: product.name,
                  category: product.categoryName || product.category || '商品', // 注意字段名
                  price: productPrice,
                  image: product.cover || product.image || this.getRandomCover(product.name, product.id), // 关键映射：cover 到 image
                  description: product.description,
                  badge: 'new'
                };
              });
              
              console.log('映射后商品数据数量:', mappedProducts.length);
              
              // 随机打乱商品顺序，确保每次刷新都不同
              mappedProducts = this.shuffleArray(mappedProducts);
              
              this.recommendData.newReleases = mappedProducts;
              console.log('已加载并打乱商品数据数量:', this.recommendData.newReleases.length);
              console.log('已加载并打乱商品数据:', this.recommendData.newReleases);
              console.log('商品价格列表:', this.recommendData.newReleases.map(p => p.price));
            } else {
              // 无数据时使用默认商品数据
              console.log('使用默认商品数据');
              this.useDefaultProducts();
              console.log('默认商品数据数量:', this.recommendData.newReleases.length);
            }
          } catch (productsError) {
            console.error('加载商品数据失败:', productsError);
            // 如果加载失败，使用默认数据
            this.useDefaultProducts();
          }
          
          // 加载事件数据作为社区活动
          try {
            const eventResponse = await this.$axios.get('/api/event/list', {
              params: {
                page: 1,
                pageSize: 5,
                sortBy: 'popular'
              }
            });
            if (eventResponse.data.success && eventResponse.data.events) {
              // 将事件数据映射为社区活动格式
              this.recommendData.communityPosts = eventResponse.data.events.map(event => ({
                id: event.id,
                avatar: `https://picsum.photos/300/300?random=${event.id}`,
                
                username: event.title,
                postTime: this.formatTime(new Date(event.date).getTime()),
                content: event.description.substring(0, 120) + (event.description.length > 120 ? '...' : ''),
                likes: event.interestedCount || 0,
                comments: event.commentCount || 0,
                shares: 0,
                liked: false,
                date: event.date,
                location: event.location,
                price: event.price
              }));
              console.log('已加载事件数据作为社区活动:', this.recommendData.communityPosts);
            }
          } catch (eventError) {
            console.error('加载事件数据失败:', eventError);
            // 如果加载失败，使用默认数据
            this.recommendData.communityPosts = [
              {
                id: 1,
                avatar: 'https://picsum.photos/300/300?random=1',
                
                username: '国际电音嘉年华',
                postTime: this.formatTime(Date.now() - 3600000),
                content: '跨年夜电音派对 - 跨年倒计时电子音乐派对，迎接2027年的到来',
                likes: 6700,
                comments: 567,
                shares: 0,
                liked: false,
                date: new Date().toISOString(),
                location: '上海体育馆',
                price: '¥298'
              },
              {
                id: 2,
                avatar: 'https://picsum.photos/300/300?random=2',
                
                username: '秋日摇滚音乐节',
                postTime: this.formatTime(Date.now() - 7200000),
                content: '秋季户外摇滚音乐节，集结中国摇滚乐坛代表人物',
                likes: 5600,
                comments: 456,
                shares: 0,
                liked: false,
                date: new Date().toISOString(),
                location: '北京朝阳公园',
                price: '¥398'
              },
              {
                id: 3,
                avatar: 'https://picsum.photos/300/300?random=3',
                
                username: '春季电子音乐节',
                postTime: this.formatTime(Date.now() - 10800000),
                content: '春季最大的电子音乐盛会，24小时不间断音乐狂欢',
                likes: 4500,
                comments: 239,
                shares: 0,
                liked: false,
                date: new Date().toISOString(),
                location: '广州琶洲会展中心',
                price: '¥498'
              },
              {
                id: 4,
                avatar: 'https://picsum.photos/300/300?random=4',
                
                username: '维也纳爱乐乐团',
                postTime: this.formatTime(Date.now() - 14400000),
                content: '世界顶级交响乐团首次来华演出，带来贝多芬全套交响曲',
                likes: 3800,
                comments: 189,
                shares: 0,
                liked: false,
                date: new Date().toISOString(),
                location: '国家大剧院',
                price: '¥888'
              }
            ];
          }
          // 加载歌单数据
          await this.loadPlaylists();
          
          // 检查数据状态
          this.checkDataStatus();
          
          // 检查是否有足够数据，如果没有则显示从OSS加载按钮
          const hasHotSongs = this.recommendData.hotSongs && this.recommendData.hotSongs.length > 0;
          const hasNewReleases = this.recommendData.newReleases && this.recommendData.newReleases.length > 0;
          
          if (!hasHotSongs && !hasNewReleases) {
            this.setDataStatus('warning', '暂无歌曲数据，请先同步OSS数据', 'el-icon-warning');
            this.showLoadFromOss = true;
          } else {
            this.clearDataStatus();
            this.showLoadFromOss = false;
          }
          
          // 重置强制刷新标志和手动刷新标志
          this.forceRefresh = false;
          this.manualRefreshFlag = false;
          
          // 显示成功消息
          this.$message.success(`已加载 ${this.recommendData.hotSongs.length} 首新歌曲和 ${this.recommendData.newReleases.length} 个新商品`);
          
        } else {
          this.error = response.data.message || '加载数据失败';
          this.setDataStatus('error', this.error, 'el-icon-error');
        }
      } catch (error) {
        console.error('加载推荐数据失败:', error);
        
        // 即使推荐数据加载失败，也要加载发现用户数据
        try {
          await this.loadDiscoverUsers();
        } catch (userError) {
          console.error('加载发现用户数据失败:', userError);
        }
        
        // 如果是网络错误或API未响应，尝试从OSS加载
        if (error.code === 'ERR_NETWORK' || error.response?.status === 404) {
          this.error = '推荐接口暂不可用，正在从OSS加载数据...';
          // 保存已获取的商品数据，避免被OSS数据覆盖
          const existingNewReleases = [...this.recommendData.newReleases];
          await this.loadFromOss();
          // 如果已有商品数据，保留它
          if (existingNewReleases && existingNewReleases.length > 0) {
            this.recommendData.newReleases = existingNewReleases;
            console.log('保留了从/api/products获取的商品数据');
          }
        } else {
          this.error = '加载数据失败，请检查网络连接';
          this.setDataStatus('error', this.error, 'el-icon-error');
        }
      } finally {
        this.loading = false;
      }
    },
    
    // 加载发现用户数据
    async loadDiscoverUsers() {
      try {
        const params = {
          excludeUserId: this.currentUserId,
          page: 1,
          size: 8, // 只获取8个用户
          random: true, // 随机排序
          seed: this.refreshSeed // 使用随机种子确保每次刷新都不同
        };

        const res = await this.$axios.get('/api/users/discover', { params });

        // 兼容两种返回格式：新格式 PageResult 或旧格式 { success, data }
        let users = [];

        if (res.data.success !== undefined) {
          // 可能是统一返回结构 { success, data }
          if (res.data.data) {
            // data 可能是 PageResult 或直接是数组
            if (res.data.data.content) {
              users = res.data.data.content;
            } else if (Array.isArray(res.data.data)) {
              users = res.data.data;
            }
          }
        } else {
          // 直接是 PageResult
          if (res.data.content) {
            users = res.data.content;
          } else if (Array.isArray(res.data)) {
            users = res.data;
          }
        }

        // 如果还没获取到数据，尝试兼容旧格式的 users 字段
        if (users.length === 0 && res.data.users) {
          users = res.data.users;
        }

        // 获取每个用户的关注状态
        const usersWithStatus = await Promise.all(
          users.map(async (user) => {
            let isFollowing = false;
            if (this.currentUserId) {
              const isFollowingRes = await this.$axios.get('/api/follow/check', {
                params: {
                  followerId: this.currentUserId,
                  followingId: user.id
                }
              }).catch(() => ({ data: { isFollowing: false } }));
              isFollowing = isFollowingRes.data.isFollowing || false;
            }

            return {
              ...user,
              // 统一头像字段
              avatarUrl: user.avatarUrl || user.avatar,
              // 统一粉丝数字段
              followers: user.followers || user.fans || user.followerCount || 0,
              // 统一用户名字段
              name: user.name || user.username,
              // 关注状态
              followed: isFollowing
            };
          })
        );

        // 打乱用户顺序，确保每次刷新都不同
        this.recommendData.recommendedUsers = this.shuffleArray(usersWithStatus);

      } catch (error) {
        console.error('加载发现用户失败:', error);
        // 失败时使用备用方案
        await this.loadFallbackDiscoverUsers();
      }
    },
    
    // 备用发现用户数据（使用 /api/users/page）
    async loadFallbackDiscoverUsers() {
      try {
        const res = await this.$axios.get('/api/users/page', {
          params: {
            page: 1,
            size: 8,
            random: true,
            seed: this.refreshSeed
          }
        });

        if (res.data.content) {
          let users = res.data.content;

          // 排除当前用户
          if (this.currentUserId) {
            users = users.filter(user => user.id !== this.currentUserId);
          }

          // 获取每个用户的关注状态
          const usersWithStatus = await Promise.all(
            users.map(async (user) => {
              let isFollowing = false;
              if (this.currentUserId) {
                const isFollowingRes = await this.$axios.get('/api/follow/check', {
                  params: { followerId: this.currentUserId, followingId: user.id }
                }).catch(() => ({ data: { isFollowing: false } }));
                isFollowing = isFollowingRes.data.isFollowing || false;
              }

              return {
                ...user,
                // 统一头像字段
                avatarUrl: user.avatarUrl || user.avatar,
                // 统一粉丝数字段
                followers: user.followers || user.fans || user.followerCount || 0,
                // 统一用户名字段
                name: user.name || user.username,
                // 关注状态
                followed: isFollowing
              };
            })
          );

          this.recommendData.recommendedUsers = usersWithStatus;
        } else {
          // 如果没有数据，使用模拟用户
          this.recommendData.recommendedUsers = [
            { id: 1, name: '用户1', avatarUrl: `https://picsum.photos/200/200?random=${this.refreshSeed}1`, followers: 1000, followed: false },
            { id: 2, name: '用户2', avatarUrl: '', followers: 1500, followed: false },
            { id: 3, name: '用户3', avatarUrl: `https://picsum.photos/200/200?random=${this.refreshSeed}3`, followers: 2000, followed: false },
            { id: 4, name: '用户4', avatarUrl: '', followers: 2500, followed: false },
            { id: 5, name: '用户5', avatarUrl: `https://picsum.photos/200/200?random=${this.refreshSeed}5`, followers: 3000, followed: false },
            { id: 6, name: '用户6', avatarUrl: `https://picsum.photos/200/200?random=${this.refreshSeed}6`, followers: 3500, followed: false },
            { id: 7, name: '用户7', avatarUrl: '', followers: 4000, followed: false },
            { id: 8, name: '用户8', avatarUrl: `https://picsum.photos/200/200?random=${this.refreshSeed}8`, followers: 4500, followed: false }
          ];
        }
      } catch (error) {
        console.error('备用加载失败:', error);
        // 完全失败时使用模拟数据
        this.recommendData.recommendedUsers = [
          { id: 1, name: '用户1', avatarUrl: `https://picsum.photos/200/200?random=${this.refreshSeed}1`, followers: 1000, followed: false },
          { id: 2, name: '用户2', avatarUrl: '', followers: 1500, followed: false },
          { id: 3, name: '用户3', avatarUrl: `https://picsum.photos/200/200?random=${this.refreshSeed}3`, followers: 2000, followed: false },
          { id: 4, name: '用户4', avatarUrl: '', followers: 2500, followed: false },
          { id: 5, name: '用户5', avatarUrl: `https://picsum.photos/200/200?random=${this.refreshSeed}5`, followers: 3000, followed: false },
          { id: 6, name: '用户6', avatarUrl: `https://picsum.photos/200/200?random=${this.refreshSeed}6`, followers: 3500, followed: false },
          { id: 7, name: '用户7', avatarUrl: '', followers: 4000, followed: false },
          { id: 8, name: '用户8', avatarUrl: `https://picsum.photos/200/200?random=${this.refreshSeed}8`, followers: 4500, followed: false }
        ];
      }
    },
    
    // 使用默认商品数据
    useDefaultProducts() {
      // 提供更多的默认商品数据，确保每次刷新都有不同的商品
      const allDefaultProducts = [
        {
          id: 1,
          name: '音乐主题T恤',
          category: '周边',
          price: 129.00,
          image: 'https://picsum.photos/300/300?random=101',
          badge: 'new'
        },
        {
          id: 2,
          name: '限量版黑胶唱片',
          category: '收藏品',
          price: 299.00,
          image: 'https://picsum.photos/300/300?random=102',
          badge: 'new'
        },
        {
          id: 3,
          name: '无线蓝牙耳机',
          category: '音频设备',
          price: 799.00,
          image: 'https://picsum.photos/300/300?random=103',
          badge: 'new'
        },
        {
          id: 4,
          name: '乐感隔音降噪套装',
          category: '音频设备',
          price: 286.11,
          image: 'https://picsum.photos/300/300?random=104',
          badge: 'new'
        },
        {
          id: 5,
          name: '雅马哈FG800民谣吉他',
          category: '乐器',
          price: 1899.00,
          image: 'https://picsum.photos/300/300?random=105',
          badge: 'new'
        },
        {
          id: 6,
          name: '电吉它套装',
          category: '乐器',
          price: 5299.00,
          image: 'https://picsum.photos/300/300?random=106',
          badge: 'new'
        },
        {
          id: 7,
          name: 'Sennheiser HD600开放式耳机',
          category: '音频设备',
          price: 2499.00,
          image: 'https://picsum.photos/300/300?random=107',
          badge: 'new'
        },
        {
          id: 8,
          name: '录音室监听音箱',
          category: '音频设备',
          price: 7699.00,
          image: 'https://picsum.photos/300/300?random=108',
          badge: 'new'
        },
        {
          id: 9,
          name: 'Focusrite Scarlett 2i2声卡',
          category: '音频设备',
          price: 1299.00,
          image: 'https://picsum.photos/300/300?random=109',
          badge: 'new'
        },
        {
          id: 10,
          name: 'Taylor Swift数字专辑套装',
          category: '数字音乐',
          price: 699.00,
          image: 'https://picsum.photos/300/300?random=110',
          badge: 'new'
        },
        {
          id: 11,
          name: 'JBL Professional 305 Mkii 有源监听音箱',
          category: '音频设备',
          price: 1999.00,
          image: 'https://picsum.photos/300/300?random=111',
          badge: 'new'
        },
        {
          id: 12,
          name: '便携式音响',
          category: '音频设备',
          price: 2499.00,
          image: 'https://picsum.photos/300/300?random=112',
          badge: 'new'
        },
        {
          id: 13,
          name: '电吉他效果器',
          category: '乐器配件',
          price: 3499.00,
          image: 'https://picsum.photos/300/300?random=113',
          badge: 'new'
        },
        {
          id: 14,
          name: '专业录音麦克风套装',
          category: '音频设备',
          price: 5999.00,
          image: 'https://picsum.photos/300/300?random=114',
          badge: 'new'
        },
        {
          id: 15,
          name: '蓝牙音箱',
          category: '音频设备',
          price: 1299.00,
          image: 'https://picsum.photos/300/300?random=115',
          badge: 'new'
        },
        {
          id: 16,
          name: '古典音乐精选集',
          category: '数字音乐',
          price: 399.00,
          image: 'https://picsum.photos/300/300?random=116',
          badge: 'new'
        },
        {
          id: 17,
          name: '电子琴',
          category: '乐器',
          price: 4999.00,
          image: 'https://picsum.photos/300/300?random=117',
          badge: 'new'
        },
        {
          id: 18,
          name: 'DJ控制器',
          category: '音频设备',
          price: 6999.00,
          image: 'https://picsum.photos/300/300?random=118',
          badge: 'new'
        }
      ];
      
      // 随机打乱所有商品顺序
      const shuffledProducts = this.shuffleArray([...allDefaultProducts]);
      
      // 随机选择10个不同的商品
      const selectedProducts = shuffledProducts.slice(0, 10);
      
      this.recommendData.newReleases = selectedProducts;
      console.log('使用默认商品数据，随机选择10个:', this.recommendData.newReleases);
    },
    
    // 探索品牌
    exploreBrand(brand) {
      this.$message({
        message: `正在探索 ${brand.name} 的产品`,
        type: 'info'
      });
      // 跳转到品牌详情页
      this.$router.push({
        name: 'BrandDetail',
        params: { id: brand.id }
      });
    },
    
    // 加载歌单数据
    async loadPlaylists() {
      const userId = await this.getCurrentUserId();
      const displayLimit = 12;           // 最终显示的个数
      const fetchLimit = 30;             // 从后端获取的个数

      try {
        // 为歌单请求添加随机参数，确保每次刷新都能获取不同的歌单
        const playlistsParams = {
          userId: userId,
          limit: fetchLimit,
          random: true,
          seed: this.refreshSeed,
          timestamp: Date.now(),
          offset: this.currentOffset
        };
        const response = await this.$axios.get('/api/playlists/recommended', {
          params: playlistsParams
        });
        console.log('歌单请求参数:', playlistsParams);

        if (response.data.success) {
          let playlistList = response.data.data.map(this.convertToFrontendFormat);
          playlistList = this.shuffleArray(playlistList);                 // 随机打乱
          this.featuredPlaylists = playlistList.slice(0, displayLimit);   // 取前6个
          console.log('精选歌单:', this.featuredPlaylists);
        } else {
          this.featuredPlaylists = [];
          console.warn('获取精选歌单失败:', response.data.message);
        }
      } catch (error) {
        console.error('加载歌单失败:', error);
        // 错误时使用默认数据
        this.featuredPlaylists = [
          {
            id: 1,
            title: '流行热歌榜',
            description: '最新流行歌曲合集',
            coverUrl: 'https://picsum.photos/400/400?random=1',
            songCount: 50,
            playCount: 1234567,
            liked: false,
            isHot: true
          },
          {
            id: 2,
            title: '古典音乐精选',
            description: '经典古典音乐作品',
            coverUrl: 'https://picsum.photos/400/400?random=2',
            songCount: 30,
            playCount: 567890,
            liked: false
          },
          {
            id: 3,
            title: '电子音乐派对',
            description: '适合派对的电子音乐',
            coverUrl: 'https://picsum.photos/400/400?random=3',
            songCount: 45,
            playCount: 890123,
            liked: false
          },
          {
            id: 4,
            title: '民谣治愈系',
            description: '温暖治愈的民谣歌曲',
            coverUrl: 'https://picsum.photos/400/400?random=4',
            songCount: 35,
            playCount: 456789,
            liked: false
          },
          {
            id: 5,
            title: '摇滚精选',
            description: '经典摇滚歌曲合集',
            coverUrl: 'https://picsum.photos/400/400?random=5',
            songCount: 40,
            playCount: 678901,
            liked: false
          },
          {
            id: 6,
            title: '华语金曲',
            description: '华语经典歌曲',
            coverUrl: 'https://picsum.photos/400/400?random=6',
            songCount: 55,
            playCount: 901234,
            liked: false
          }
        ];
      }
    },
    
    // 转换歌单数据格式
    convertToFrontendFormat(playlist) {
      return {
        id: playlist.id,
        title: playlist.title,
        name: playlist.title, // 兼容模板中的name字段
        description: playlist.description,
        desc: playlist.description, // 兼容模板中的desc字段
        coverUrl: playlist.coverUrl,
        cover: playlist.coverUrl, // 兼容模板中的cover字段
        songCount: playlist.songCount || 0,
        playCount: playlist.playCount || 0,
        category: playlist.theme || 'pop',
        liked: playlist.liked || false,
        isHot: playlist.playCount > 1000000,
        theme: playlist.theme,
        isPublic: playlist.isPublic,
        createdAt: playlist.createdAt,
        userId: playlist.userId // 添加userId字段
      };
    },
    
    // 格式化播放次数
    formatPlayCount(count) {
      if (!count) return '0';
      if (count >= 1000000) {
        return (count / 1000000).toFixed(1) + 'M';
      } else if (count >= 1000) {
        return (count / 1000).toFixed(1) + 'K';
      }
      return count.toString();
    },
    
    // 查看歌单详情
    viewPlaylist(playlist) {
      this.$router.push(`/playlist/${playlist.id}`);
    },
    
    // 播放歌单全部歌曲
    playAll(playlist) {
      this.$message.success(`正在播放${playlist.title || playlist.name}中的全部歌曲`);
      // 这里可以调用播放API
    },
    
    // 切换歌单收藏状态
    async toggleLikePlaylist(playlist) {
      try {
        const userId = await this.getCurrentUserId();
        const response = await this.$axios.post('/api/playlists/like', null, {
          params: {
            userId: userId,
            playlistId: playlist.id
          }
        });

        if (response.data.success) {
          playlist.liked = response.data.liked; // 后端返回最新的收藏状态
          this.$message.success(response.data.message);
        } else {
          this.$message.error(response.data.message || '操作失败');
        }
      } catch (error) {
        console.error('收藏操作失败:', error);
        this.$message.error('操作失败，请稍后重试');
      }
    },
    
    // 显示歌单更多操作
    showMoreActions(playlist) {
      this.$message.info(`显示${playlist.title || playlist.name}的更多操作`);
    },
    
    // 处理歌单操作
    handlePlaylistAction(command) {
      const { action, playlist } = command;
      switch (action) {
        case 'edit':
          this.$message.info(`编辑歌单: ${playlist.title || playlist.name}`);
          // 跳转到编辑页面
          this.$router.push(`/playlist/edit/${playlist.id}`);
          break;
        case 'delete':
          this.$confirm('确定要删除这个歌单吗？', '删除歌单', {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning'
          }).then(() => {
            this.$message.success(`已删除歌单: ${playlist.title || playlist.name}`);
            // 这里可以调用删除API
          }).catch(() => {
            this.$message.info('已取消删除');
          });
          break;
        default:
          break;
      }
    },
    
    // 获取用户名首字母
    getUserInitial(name) {
      if (!name) return 'U';
      return name.charAt(0).toUpperCase();
    },
    
    // 根据用户名生成头像颜色
    getAvatarColor(name) {
      const colors = [
        '#4285F4', '#EA4335', '#FBBC05', '#34A853',
        '#9C27B0', '#FF9800', '#795548', '#607D8B',
        '#E91E63', '#3F51B5', '#00BCD4', '#4CAF50'
      ];
      const hash = name.split('').reduce((acc, char) => {
        return char.charCodeAt(0) + ((acc << 5) - acc);
      }, 0);
      const index = Math.abs(hash) % colors.length;
      return colors[index];
    },
    
    // 手动刷新歌曲方法（增强版）
    manualRefreshSongs() {
      // 生成新的随机种子
      this.refreshSeed = this.generateRandomSeed();
      
      // 重新计算偏移量，确保每次刷新都不同
      const seedHash = Math.abs(this.refreshSeed.split('').reduce((acc, char) => 
        acc + char.charCodeAt(0), 0
      ));
      this.currentOffset = seedHash % 50; // 0-49的偏移量，范围更大
      
      // 设置手动刷新标志和强制刷新标志
      this.manualRefreshFlag = true;
      this.forceRefresh = true;
      
      // 保存到本地存储，确保每次刷新不同
      localStorage.setItem('lastRefreshSeed', this.refreshSeed);
      localStorage.setItem('refreshTime', Date.now().toString());
      
      // 清除上次歌曲状态，强制重新加载
      localStorage.removeItem('lastSongsState');
      this.lastSongsState = null;
      
      // 增加刷新计数器
      this.refreshCount++;
      
      console.log('手动刷新：种子=', this.refreshSeed, '计数=', this.refreshCount, '偏移量=', this.currentOffset);
      this.$message.success('正在刷新热门歌曲和商品，将显示不同内容...');
      this.loadData();
    },
    
    // 强制获取新歌曲（调试用）
    forceNewSongs() {
      // 生成完全不同的种子
      this.refreshSeed = Date.now().toString(36) + Math.random().toString(36).substring(2);
      
      // 重新计算偏移量，确保每次刷新都不同
      const seedHash = Math.abs(this.refreshSeed.split('').reduce((acc, char) => 
        acc + char.charCodeAt(0), 0
      ));
      this.currentOffset = seedHash % 50; // 0-49的偏移量，范围更大
      
      this.manualRefreshFlag = true;
      this.forceRefresh = true;
      this.refreshCount = 0; // 重置计数器
      
      console.log('强制刷新：种子=', this.refreshSeed, '偏移量=', this.currentOffset);
      this.$message.info('强制获取全新歌曲和商品...');
      this.loadData();
    },
    
    // 手动刷新歌单方法
    manualRefreshPlaylists() {
      // 生成新的随机种子
      this.refreshSeed = this.generateRandomSeed();
      
      // 重新计算偏移量，确保每次刷新都不同
      const seedHash = Math.abs(this.refreshSeed.split('').reduce((acc, char) => 
        acc + char.charCodeAt(0), 0
      ));
      this.currentOffset = seedHash % 50; // 0-49的偏移量，范围更大
      
      // 增加刷新计数器
      this.refreshCount++;
      
      console.log('手动刷新歌单：种子=', this.refreshSeed, '计数=', this.refreshCount, '偏移量=', this.currentOffset);
      this.$message.success('正在刷新精选歌单，将显示不同内容...');
      this.loadPlaylists();
    },
    


    async getCurrentUserId() {
      console.log('=== 推荐页面获取当前用户ID ===');
      
      // 1. 先尝试从localStorage的user对象中获取用户ID
      const userStr = localStorage.getItem('user');
      if (userStr) {
        try {
          const user = JSON.parse(userStr);
          console.log('从localStorage的user对象获取:', user);
          
          // 检查各种可能的ID字段
          if (user.id) {
            console.log('从user.id获取的用户ID:', user.id);
            return user.id;
          }
          if (user.userId) {
            console.log('从user.userId获取的用户ID:', user.userId);
            return user.userId;
          }
          if (user.user_id) {
            console.log('从user.user_id获取的用户ID:', user.user_id);
            return user.user_id;
          }
        } catch (e) {
          console.error('解析用户信息失败:', e);
        }
      }
      
      // 2. 从localStorage的userId字段获取
      let userId = localStorage.getItem('userId');
      if (userId) {
        console.log('从localStorage的userId字段获取的用户ID:', userId);
        return userId;
      }
      
      // 3. 从sessionStorage获取
      userId = sessionStorage.getItem('userId');
      if (userId) {
        console.log('从sessionStorage获取的用户ID:', userId);
        return userId;
      }
      
      // 4. 从cookie获取
      const cookies = document.cookie.split(';');
      for (let cookie of cookies) {
        const [name, value] = cookie.trim().split('=');
        if (name === 'userId') {
          userId = value;
          console.log('从cookie获取的用户ID:', userId);
          return userId;
        }
      }
      
      // 5. 从路由参数获取
      if (this.$route.params.userId) {
        userId = this.$route.params.userId;
        console.log('从路由参数获取的用户ID:', userId);
        return userId;
      }
      
      // 6. 从URL查询参数获取
      if (this.$route.query.userId) {
        userId = this.$route.query.userId;
        console.log('从URL查询参数获取的用户ID:', userId);
        return userId;
      }
      
      // 7. 尝试从当前登录状态获取
      try {
        const response = await this.$axios.get('/api/user/current');
        console.log('从API获取当前用户响应:', response.data);
        
        if (response.data.success && response.data.data) {
          const userData = response.data.data;
          // 检查各种可能的ID字段
          if (userData.id) {
            userId = userData.id;
            console.log('从API获取的当前用户ID:', userId);
            
            // 保存到localStorage
            localStorage.setItem('userId', userId.toString());
            localStorage.setItem('user', JSON.stringify(userData));
            return userId;
          }
        }
      } catch (error) {
        console.warn('获取当前用户API失败:', error);
      }
      
      // 8. 如果还是没有获取到，尝试从Vuex获取（如果有的话）
      if (this.$store && this.$store.state.user) {
        const userData = this.$store.state.user;
        if (userData.id) {
          userId = userData.id;
          console.log('从Vuex获取的用户ID:', userId);
          return userId;
        }
      }
      
      // 9. 检查是否有特定的测试用户（用于开发）
      const testUserId = localStorage.getItem('testUserId');
      if (testUserId) {
        console.log('使用测试用户ID:', testUserId);
        return testUserId;
      }
      
      console.log('未获取到用户ID，用户可能未登录');
      return null;
    },

    getRandomCover(text, id) {
      if (!text && !id) return 'https://picsum.photos/60/60?random=default';
      const seed = id || Math.abs(text.split('').reduce((acc, char) => char.charCodeAt(0) + acc, 0));
      // 使用随机偏移确保每次不同
      const randomOffset = Math.floor(Math.random() * 1000);
      return `https://picsum.photos/60/60?random=${seed + randomOffset}`;
    },
    
    // 获取随机图片（用于推荐卡片）
    getRandomImage(type) {
      const types = {
        album: [1, 2, 3, 4, 5, 6],
        peripheral: [7, 8, 9, 10, 11, 12],
        event: [13, 14, 15, 16, 17, 18]
      };
      
      const typeOptions = types[type] || [1];
      const randomIndex = Math.floor(Math.random() * typeOptions.length);
      return `https://picsum.photos/400/300?random=${typeOptions[randomIndex] + Math.floor(Math.random() * 100)}`;
    },

    formatNumber(num) {
      if (!num) return '0';
      const n = typeof num === 'string' ? parseInt(num) : num;
      if (n >= 10000) return (n / 1000).toFixed(1) + 'k';
      if (n >= 1000) return (n / 1000).toFixed(1) + 'k';
      return n.toString();
    },

    // 同步OSS数据到数据库
    async syncOssData() {
      this.syncing = true;
      this.syncResult = null;
      
      try {
        const response = await this.$axios.post('/api/music/sync-oss', null, {
          params: {
            refresh: Date.now() // 防止缓存
          }
        });
        
        if (response.data.success) {
          this.syncResult = response.data.result || response.data.message;
          
          this.$message({
            message: '同步成功！' + this.syncResult,
            type: 'success',
            duration: 3000
          });
          
          // 同步成功后强制刷新数据
          this.forceRefresh = true;
          this.refreshSeed = this.generateRandomSeed(); // 生成新种子
          setTimeout(() => {
            this.loadData();
          }, 1500);
        } else {
          this.$message.error('同步失败: ' + (response.data.message || '未知错误'));
          this.syncResult = response.data.message || '同步失败';
        }
      } catch (error) {
        console.error('同步失败:', error);
        this.$message.error('同步失败: ' + (error.message || '网络错误'));
        this.syncResult = error.message || '同步失败';
      } finally {
        this.syncing = false;
      }
    },

    // 直接从OSS加载数据（不通过数据库）
    async loadFromOss() {
      this.loading = true;
      this.error = null;
      
      try {
        // 从OSS获取音频数据 - 添加随机参数
        const randomOffset = Math.floor(Math.random() * 50); // 更大的随机偏移量
        const audioResponse = await this.$axios.get('/api/oss/audio/latest-with-cover', {
          params: { 
            limit: 15,
            offset: randomOffset, // 随机偏移，获取不同数据
            shuffle: true // 请求随机排序
          }
        });

        console.log('OSS音频数据:', audioResponse.data);

        if (audioResponse.data.success) {
          let audioList = audioResponse.data.data || [];
          
          // 如果请求了随机排序但后端不支持，前端自己打乱顺序
          if (audioList.length > 1) {
            audioList = this.shuffleArray([...audioList]);
          }
          
          // 获取本地存储的收藏歌曲列表
          const savedLikedSongs = localStorage.getItem('likedSongs') || '[]';
          let likedSongsList;
          try {
            likedSongsList = JSON.parse(savedLikedSongs);
          } catch (e) {
            likedSongsList = [];
          }
          
          // 转换数据格式
          this.recommendData.hotSongs = audioList.map((audio, index) => {
            // 获取文件扩展名
            const audioFormat = audio.originalFileName 
              ? audio.originalFileName.split('.').pop().toUpperCase()
              : 'MP3';
            
            // 生成唯一ID（使用文件路径hash）
            const songId = audio.id || this.generateSongId(audio.originalFileName || audio.name || 'song' + index);
            
            // 检查歌曲是否已被收藏
            const isLiked = likedSongsList.some(song => song.id === songId);
            
            return {
              id: songId,
              name: audio.name || audio.originalFileName?.split('.')[0] || '未知歌曲',
              artist: audio.artist || '未知歌手',
              coverUrl: audio.coverUrl || this.getRandomCover(audio.artist || '', index),
              audioUrl: audio.audioUrl,
              duration: audio.durationFormatted || this.generateRandomDuration(),
              liked: isLiked,
              playCount: Math.floor(Math.random() * 10000), // 模拟播放次数
              likeCount: Math.floor(Math.random() * 1000), // 模拟点赞数
              audioFormat: audioFormat,
              fileSize: audio.audioSize || 0,
              uploadTime: audio.uploadTime,
              showMetadata: true
            };
          });

          // 填充最新上架数据 - 随机打乱顺序
          const shuffledReleases = this.shuffleArray([...audioList.slice(0, 8)]);
          this.recommendData.newReleases = shuffledReleases.slice(0, 6).map((audio, index) => {
            const categories = ["专辑", "周边", "门票", "活动", "数字专辑", "实体CD"];
            const prices = [88.00, 128.00, 199.00, 268.00, 480.00, 666.00, 99.00, 168.00];
            
            // 随机选择价格
            const randomPrice = prices[Math.floor(Math.random() * prices.length)];
            
            return {
              id: audio.id || index + 1000,
              name: audio.name || audio.originalFileName?.split('.')[0] || '未知商品',
              category: categories[Math.floor(Math.random() * categories.length)],
              price: randomPrice,
              image: audio.coverUrl || this.getRandomCover(audio.artist || '', index + 10),
              audioUrl: audio.audioUrl,
              badge: 'new'
            };
          });
          
          console.log('从OSS生成的商品数据:', this.recommendData.newReleases);

          // 更新推荐卡片数据
          this.updateRecommendationCards();
          
          // 设置数据状态
          this.setDataStatus(
            'success', 
            `成功从OSS加载 ${this.recommendData.hotSongs.length} 首歌曲（随机排序）`, 
            'el-icon-success'
          );
          
          console.log('从OSS加载的数据:', this.recommendData);
        } else {
          this.error = '从OSS加载数据失败: ' + audioResponse.data.message;
          this.setDataStatus('error', this.error, 'el-icon-error');
        }
      } catch (error) {
        console.error('从OSS加载数据失败:', error);
        this.error = '从OSS加载数据失败，请检查网络连接';
        this.setDataStatus('error', this.error, 'el-icon-error');
      } finally {
        this.loading = false;
      }
    },
    
    // 工具方法：生成随机ID
    generateSongId(name) {
      let hash = 0;
      for (let i = 0; i < name.length; i++) {
        hash = ((hash << 5) - hash) + name.charCodeAt(i);
        hash = hash & hash;
      }
      return Math.abs(hash) + Date.now() % 1000;
    },
    
    // 工具方法：生成随机时长
    generateRandomDuration() {
      const minutes = Math.floor(Math.random() * 5) + 2;
      const seconds = Math.floor(Math.random() * 60);
      return `${minutes}:${seconds.toString().padStart(2, '0')}`;
    },
    
    // 工具方法：打乱数组顺序
    shuffleArray(array) {
      const shuffled = [...array];
      for (let i = shuffled.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]];
      }
      return shuffled;
    },

    // 检查数据状态
    checkDataStatus() {
      const hotSongsCount = this.recommendData.hotSongs?.length || 0;
      const newReleasesCount = this.recommendData.newReleases?.length || 0;
      
      if (hotSongsCount === 0 && newReleasesCount === 0) {
        this.setDataStatus('warning', '暂无歌曲数据，请先同步OSS数据', 'el-icon-warning');
      } else if (hotSongsCount < 5 || newReleasesCount < 3) {
        this.setDataStatus('info', `数据较少，建议同步更多数据`, 'el-icon-info');
      } else {
        this.clearDataStatus();
      }
    },

    // 设置数据状态
    setDataStatus(type, message, icon) {
      this.dataStatusType = type;
      this.dataStatusMessage = message;
      this.dataStatusIcon = icon;
    },

    // 清除数据状态
    clearDataStatus() {
      this.dataStatusType = '';
      this.dataStatusMessage = '';
      this.dataStatusIcon = '';
    },

    // 播放歌曲方法 - 修复播放记录问题
    async playSong(song) {
      // 确保用户已登录
      if (!this.currentUserId) {
        this.$message.warning('请先登录');
        return;
      }
      
      console.log('推荐页面播放歌曲:', song);
      console.log('当前用户ID:', this.currentUserId);
      console.log('歌曲ID:', song.id);
      
      try {
        // 记录播放
        const playResponse = await this.$axios.post('/api/music/play', null, {
          params: {
            userId: this.currentUserId,
            songId: song.id
          }
        });
        
        if (playResponse.data.success) {
          console.log('播放记录成功:', playResponse.data);
          
          // 更新本地播放次数显示
          if (song.playCount !== undefined) {
            song.playCount = (song.playCount || 0) + 1;
          }
          
          this.$message.success(`开始播放: ${song.name} - ${song.artist}`);
        } else {
          console.warn('播放记录API返回失败:', playResponse.data);
          this.$message.warning(`开始播放: ${song.name} - ${song.artist} (播放记录保存失败)`);
        }
      } catch (error) {
        console.error('播放记录失败:', error);
        this.$message.info(`开始播放: ${song.name} - ${song.artist} (网络错误)`);
      }
      
      // 确保有音频URL 
      const audioUrl = song.audioUrl || (song.rawData && song.rawData.audioUrl);
      if (!audioUrl) {
        this.$message.error('该歌曲暂无音频文件');
        return;
      }
      
      // 准备播放数据 - 注意字段名要一致
      const playData = {
        id: song.id,
        name: song.name,
        artist: song.artist,
        cover: song.coverUrl || song.cover,
        audioUrl: audioUrl,
        duration: song.duration,
        liked: song.liked || false
      };
      
      // 跳转到播放器页面并传递数据
      this.$router.push({
        name: 'Player',
        query: {
          songData: JSON.stringify(playData),
          source: 'recommend',
          timestamp: Date.now()
        }
      });
    },

    async toggleLike(song) {
      if (!this.currentUserId) {
        this.$message.warning('请先登录');
        return;
      }
      
      const newLikedState = !song.liked;
      
      try {
        // 使用相对路径，与迷你播放器保持一致
        const response = await this.$axios.post('/api/music/like', null, {
          params: {
            userId: this.currentUserId,
            songId: song.id
          }
        });

        if (response.data.success) {
          song.liked = newLikedState;
          this.updateLocalLikedSongs(song);
          this.$message[newLikedState ? 'success' : 'info'](
            newLikedState ? `已收藏 ${song.name}` : `已取消收藏 ${song.name}`
          );
        } else {
          this.$message.error('操作失败: ' + response.data.message);
        }
      } catch (error) {
        console.error('点赞操作失败:', error);
        // 降级处理：仍更新本地状态
        song.liked = newLikedState;
        this.updateLocalLikedSongs(song);
        this.$message[newLikedState ? 'success' : 'info'](
          newLikedState ? `已收藏 ${song.name}` : `已取消收藏 ${song.name}`
        );
      }
    },
    
    // 更新本地存储中的喜欢歌曲列表
    updateLocalLikedSongs(song) {
      const savedLikedSongs = localStorage.getItem('likedSongs') || '[]';
      let likedSongs;
      
      try {
        likedSongs = JSON.parse(savedLikedSongs);
      } catch (e) {
        likedSongs = [];
      }
      
      if (song.liked) {
        // 收藏：添加到本地存储
        if (!likedSongs.some(item => item.id === song.id)) {
          likedSongs.push({
            ...song,
            isLiked: true
          });
        }
      } else {
        // 取消收藏：从本地存储移除
        likedSongs = likedSongs.filter(item => item.id !== song.id);
      }
      
      // 保存回本地存储
      localStorage.setItem('likedSongs', JSON.stringify(likedSongs));
    },



    joinCommunity() {
      this.$message.info('欢迎加入音乐社区！');
      // 跳转到社区页面
      this.$router.push('/community');
    },

    viewItem(item) {
      console.log('查看商品:', item.name);
      // 如果是票务商品，给用户选择
      if (item.type === 'TICKET') {
        this.showTicketNavigationDialog(item);
      } else {
        // 非票务商品，正常跳转
        this.$router.push({ 
          name: 'Product', 
          params: { id: item.id }
        });
      }
    },
    
    // 显示票务导航对话框
    showTicketNavigationDialog(product) {
      const message = `
        <div style="text-align: left;">
          <p><strong>${product.name}</strong></p>
          <p>这是一张演出票务，您可以选择：</p>
          <ul style="margin-left: 20px; margin-top: 10px;">
            <li><strong>专业票务页面</strong>：查看更多演出、筛选城市/艺人</li>
            <li><strong>直接购买</strong>：直接选择座位并购买此票</li>
          </ul>
        </div>
      `;
      
      this.$confirm(message, '票务导航', {
        confirmButtonText: '去专业票务页面',
        cancelButtonText: '取消',
        type: 'info',
        dangerouslyUseHTMLString: true
      }).then(() => {
        // 跳转到专业票务页面
        this.$router.push({ name: 'Tickets' });
      }).catch(() => {
        // 点击取消，不跳转任何页面
        this.$message.info('已取消票务操作');
      });
    },

    viewEvent(event) {
      console.log('查看活动详情:', event.username);
      // 跳转到事件页面
      this.$router.push('/events');
    },

    likePost(post) {
      post.liked = !post.liked;
      post.likes += post.liked ? 1 : -1;
    },

    commentPost() {
      this.$message.info('评论功能正在开发中');
    },

    async sharePost(post) {
      try {
        // 调用后端分享API
        const response = await this.$axios.post('/api/posts/share', {
          postId: post.id
        });
        
        if (response.data.success) {
          // 生成分享链接
          const shareUrl = `${window.location.origin}/post/${post.id}`;
          const shareText = `我在SoundScape上看到了一个有趣的帖子，快来看看吧！${shareUrl}`;
          
          // 复制到剪贴板
          if (navigator.clipboard && window.isSecureContext) {
            await navigator.clipboard.writeText(shareText);
            this.$message.success('分享成功！链接已复制到剪贴板');
          } else {
            // 备用复制方法
            const textArea = document.createElement('textarea');
            textArea.value = shareText;
            textArea.style.position = 'fixed';
            textArea.style.left = '-999999px';
            textArea.style.top = '-999999px';
            document.body.appendChild(textArea);
            textArea.focus();
            textArea.select();
            document.execCommand('copy');
            document.body.removeChild(textArea);
            this.$message.success('分享成功！链接已复制到剪贴板');
          }
          
          // 更新分享数
          post.shares += 1;
        } else {
          this.$message.error('分享失败: ' + (response.data.message || '未知错误'));
        }
      } catch (error) {
        console.error('分享失败:', error);
        this.$message.error('分享失败: ' + (error.message || '网络错误'));
      }
    },

    bookmarkPost() {
      this.$message.info('收藏功能正在开发中');
    },

    playPlaylist(playlist) {
      this.$message.info(`播放歌单: ${playlist.title}`);
    },



    async toggleFollow(user) {
      try {
        const userId = await this.getCurrentUserId();
        if (!userId) {
          this.$message.warning('请先登录');
          return;
        }
        
        if (user.followed) {
          // 取消关注
          const response = await this.$axios.post('/api/follow/unfollow', null, {
            params: {
              followerId: userId,      // 修改：userId -> followerId
              followingId: user.id     // 修改：targetUserId -> followingId
            }
          });
          if (response.data.success) {
            user.followed = false;
            this.$message.success('取消关注成功');
          } else {
            this.$message.error(response.data.message || '操作失败');
          }
        } else {
          // 关注
          const response = await this.$axios.post('/api/follow/follow', null, {
            params: {
              followerId: userId,      // 修改：userId -> followerId
              followingId: user.id     // 修改：targetUserId -> followingId
            }
          });
          if (response.data.success) {
            user.followed = true;
            this.$message.success('关注成功');
          } else {
            this.$message.error(response.data.message || '操作失败');
          }
        }
      } catch (error) {
        console.error('切换关注状态失败:', error);
        this.$message.error('操作失败，请稍后重试');
      }
    },
    
    // 处理头像加载错误
    handleAvatarError(event) {
      console.log('头像加载失败，清空src以显示文本');
      // 清空src以显示文本
      event.target.src = '';
    },
    
    // 处理图片加载错误
    handleImageError(event) {
      // 使用备用图片链接
      event.target.src = `https://picsum.photos/300/300?random=${Date.now()}_${Math.random().toString(36).substr(2, 9)}`;
    },
    
    // 格式化时间
    formatTime(timestamp) {
      if (!timestamp) return '';
      const now = new Date().getTime();
      const diff = now - timestamp;
      
      if (diff < 60 * 1000) return '刚刚';
      if (diff < 60 * 60 * 1000) return `${Math.floor(diff / (60 * 1000))}分钟前`;
      if (diff < 24 * 60 * 60 * 1000) return `${Math.floor(diff / (60 * 60 * 1000))}小时前`;
      return `${Math.floor(diff / (24 * 60 * 60 * 1000))}天前`;
    }
  }
};
</script>

<style scoped>
/* 加载状态样式 */
.loading-container, .error-container {
  text-align: center;
  padding: 80px 20px;
  background: var(--color-bg-secondary);
  border-radius: 10px;
  margin: 16px 0;
  border: 1px solid var(--color-border);
}

/* 关注模块样式 */
.users-grid {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 12px;
  margin-top: 16px;
}

.user-card {
  background: var(--color-bg-secondary);
  border-radius: 12px;
  padding: 15px;
  text-align: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
}

.user-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
  background-color: var(--color-bg-secondary-light);
}

.user-avatar-container {
  position: relative;
  display: inline-block;
  margin-bottom: 15px;
}

.user-avatar {
  border-radius: 50%;
  border: 3px solid var(--color-primary);
}

.verified-badge {
  position: absolute;
  bottom: 0;
  right: 0;
  background: var(--color-primary);
  color: white;
  border-radius: 50%;
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  border: 2px solid var(--color-bg-secondary);
}

.username {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 8px 0;
  color: var(--color-text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 100%;
}

.user-stats {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0 0 15px 0;
}

.follow-btn {
  width: 100%;
  padding: 8px 16px;
  border: 1px solid var(--color-primary);
  background: transparent;
  color: var(--color-primary);
  border-radius: 20px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}

.follow-btn:hover {
  background: var(--color-primary);
  color: var(--color-text-light);
}

.follow-btn.followed {
  background: var(--color-success);
  border-color: var(--color-success);
  color: var(--color-text-light);
}

.follow-btn.followed:hover {
  background: var(--color-success-dark);
  border-color: var(--color-success-dark);
}

.loading-icon {
  font-size: 48px;
  color: var(--color-primary);
  margin-bottom: 20px;
  animation: rotate 2s linear infinite;
}

.error-icon {
  font-size: 48px;
  color: var(--color-error);
  margin-bottom: 20px;
}

@keyframes rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

/* 标题区域样式 */
.recommend-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 16px;
  background-color: var(--color-bg-primary);
  color: var(--color-text-primary);
}

.recommend-header {
  margin-bottom: 24px;
}

.page-title {
  font-size: 36px;
  color: var(--color-text-primary);
  margin: 0 0 10px 0;
  font-weight: 700;
}

.page-subtitle {
  font-size: 16px;
  color: var(--color-text-secondary);
  margin: 0;
}

/* 热门歌曲部分样式增强 */
.section-title-with-sync {
  display: flex;
  align-items: center;
  gap: 15px;
  flex-wrap: wrap;
}

.section-title-with-sync h3 {
  margin: 0;
  font-size: 24px;
  color: var(--color-text-primary);
  font-weight: 600;
}

.sync-controls {
  display: flex;
  align-items: center;
  gap: 10px;
}

.sync-btn, .oss-btn, .refresh-btn {
  font-size: 14px;
  padding: 6px 12px;
  border-radius: 4px;
  transition: all 0.3s ease;
  color: var(--color-text-secondary);
}

.sync-btn:hover {
  background-color: rgba(102, 126, 234, 0.1);
  color: var(--color-primary);
}

.sync-btn:active {
  background-color: rgba(102, 126, 234, 0.2);
}

.oss-btn:hover {
  background-color: rgba(76, 175, 80, 0.1);
  color: var(--color-success);
}

.refresh-btn:hover {
  background-color: rgba(33, 150, 243, 0.1);
  color: var(--color-info);
}

/* 调试信息区域 */
.debug-info-section {
  background-color: #f5f7fa;
  border-radius: 8px;
  padding: 15px;
  margin-bottom: 20px;
  border: 1px solid #e4e7ed;
}

.debug-info-section h4 {
  color: #606266;
  margin: 0 0 12px 0;
  font-size: 14px;
  font-weight: 600;
}

.debug-info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

@media (max-width: 768px) {
  .debug-info-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 576px) {
  .debug-info-grid {
    grid-template-columns: 1fr;
  }
}

.debug-info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background-color: white;
  border-radius: 4px;
  border: 1px solid #ebeef5;
}

.debug-label {
  font-size: 12px;
  color: #909399;
  font-weight: 500;
}

.debug-value {
  font-size: 12px;
  color: #303133;
  font-weight: 600;
  font-family: monospace;
}

/* 数据状态提示 */
.data-status-message {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  margin-bottom: 20px;
  border-radius: 8px;
  font-size: 14px;
  animation: fadeIn 0.5s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(-10px); }
  to { opacity: 1; transform: translateY(0); }
}

.data-status-message.info {
  background-color: rgba(33, 150, 243, 0.1);
  color: var(--color-info);
  border-left: 4px solid var(--color-info);
}

.data-status-message.success {
  background-color: rgba(76, 175, 80, 0.1);
  color: var(--color-success);
  border-left: 4px solid var(--color-success);
}

.data-status-message.warning {
  background-color: rgba(255, 193, 7, 0.1);
  color: var(--color-warning);
  border-left: 4px solid var(--color-warning);
}

.data-status-message.error {
  background-color: rgba(244, 67, 54, 0.1);
  color: var(--color-error);
  border-left: 4px solid var(--color-error);
}

.data-status-message i {
  font-size: 18px;
}

.sync-result {
  margin-left: auto;
  font-weight: 500;
  color: var(--color-text-secondary);
}

.status-action-btn {
  margin-left: 10px;
  font-weight: 600;
}

/* 歌曲网格样式 */
.songs-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 12px;
  min-height: 120px;
}

.song-card {
  background-color: var(--color-bg-secondary);
  border-radius: 8px;
  padding: 12px;
  display: flex;
  align-items: center;
  transition: all 0.3s ease;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
}

.song-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  background-color: var(--color-bg-secondary-light);
}

.song-image {
  position: relative;
  width: 48px;
  height: 48px;
  margin-right: 12px;
  border-radius: 6px;
  overflow: hidden;
  flex-shrink: 0;
}

.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.song-card:hover .cover-img {
  transform: scale(1.1);
}

.song-overlay {
  position: absolute;
  inset: 0;
  background-color: rgba(0, 0, 0, 0.4);
  opacity: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: opacity 0.3s ease;
}

.song-card:hover .song-overlay {
  opacity: 1;
}

.play-btn-small {
  width: 28px;
  height: 28px;
  background-color: #8A2BE2;
  color: white;
  border: none;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background-color 0.3s ease;
}

.play-btn-small:hover {
  background-color: #7B1FA2;
  transform: scale(1.1);
}

.play-btn-small i {
  font-size: 14px;
}

.song-info {
  flex: 1;
  min-width: 0;
  overflow: hidden;
}

.song-name {
  font-size: 14px;
  color: var(--color-text-primary);
  margin: 0 0 4px 0;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.song-artist {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin: 0 0 6px 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.song-metadata {
  display: flex;
  gap: 10px;
  font-size: 11px;
  color: var(--color-text-secondary);
}

.song-metadata .duration,
.song-metadata .play-count {
  display: flex;
  align-items: center;
  gap: 3px;
}

.song-metadata i {
  font-size: 10px;
}

.song-like {
  background: none;
  border: none;
  color: var(--color-text-secondary);
  cursor: pointer;
  padding: 4px;
  transition: color 0.3s ease;
  flex-shrink: 0;
}

.song-like:hover {
  color: var(--color-error);
}

.song-like i.liked {
  color: var(--color-error);
}

/* 空状态样式 */
.empty-songs {
  grid-column: 1 / -1;
  text-align: center;
  padding: 40px 20px;
  background: var(--gradient-secondary);
  border-radius: 12px;
  border: 2px dashed var(--color-border);
}

.empty-songs i {
  font-size: 48px;
  color: var(--color-text-secondary);
  margin-bottom: 16px;
}

.empty-songs p {
  color: var(--color-text-secondary);
  margin-bottom: 8px;
}

.empty-hint {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-bottom: 20px;
}

.empty-actions {
  display: flex;
  justify-content: center;
  gap: 10px;
}

/* 调试部分样式 */
.debug-section {
  margin-top: 40px;
  padding: 20px;
  background: #f5f5f5;
  border-radius: 8px;
  border: 1px dashed #ccc;
}

.debug-section h3 {
  color: #666;
  margin-bottom: 15px;
  font-size: 16px;
}

.debug-buttons {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

/* 原有样式保持不变... */
.recommend-main-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 32px;
}

.main-recommend-card {
  background-color: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  padding: 12px;
}

.main-recommend-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 10px 20px rgba(0, 0, 0, 0.12);
}

.card-image {
  position: relative;
  width: 100%;
  height: 180px;
  overflow: hidden;
}

.card-overlay {
  position: absolute;
  inset: 0;
  background-color: rgba(0, 0, 0, 0.4);
  opacity: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: opacity 0.3s ease;
}

.main-recommend-card:hover .card-overlay {
  opacity: 1;
}

.play-btn {
  width: 56px;
  height: 56px;
  background-color: #8A2BE2;
  color: white;
  border: none;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background-color 0.3s ease;
}

.play-btn:hover {
  background-color: #7B1FA2;
}

.play-btn i {
  font-size: 24px;
}

.card-badge {
  position: absolute;
  top: 12px;
  right: 12px;
  background-color: #8A2BE2;
  color: white;
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 20px;
}

.card-badge.hot {
  background-color: #8A2BE2;
}

.card-badge.limited {
  background-color: #e74c3c;
}

.card-content {
  padding: 16px;
}

.card-title {
  font-size: 18px;
  color: #333;
  margin: 0 0 8px 0;
  font-weight: 600;
}

.card-subtitle {
  font-size: 14px;
  color: #999;
  margin: 0 0 16px 0;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.price {
  font-size: 18px;
  color: #8A2BE2;
  font-weight: 600;
}

.action-btn {
  background-color: #8A2BE2;
  color: white;
  border: none;
  border-radius: 20px;
  padding: 8px 16px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: background-color 0.3s ease, box-shadow 0.3s ease;
}

.action-btn:hover {
  background-color: #7B1FA2;
  box-shadow: 0 4px 12px rgba(138, 43, 226, 0.2);
}

.community-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 24px 16px;
  background-color: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
}

.community-card:hover {
  background-color: var(--color-bg-secondary-light);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}

.community-card .card-icon {
  width: 60px;
  height: 60px;
  background-color: rgba(108, 92, 231, 0.1);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 20px;
}

.community-card .card-icon i {
  font-size: 30px;
  color: var(--color-primary);
}

.community-card .card-title {
  font-size: 24px;
  margin-bottom: 12px;
  color: var(--color-text-primary);
}

.community-card .card-description {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-bottom: 24px;
  max-width: 240px;
}

.community-btn {
  background-color: var(--color-primary);
  color: white;
  border: none;
  border-radius: 24px;
  padding: 12px 24px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: background-color 0.3s ease, box-shadow 0.3s ease;
}

.community-btn:hover {
  background-color: var(--color-primary-dark);
  box-shadow: 0 4px 12px rgba(108, 92, 231, 0.2);
}

/* 品牌卡片样式 */
.brand-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 24px 16px;
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
}

.brand-logo {
  width: 80px;
  height: 60px;
  background: var(--color-white);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 20px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  padding: 10px;
}

.brand-logo-img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.brand-name {
  font-size: 18px;
  font-weight: 600;
  margin: 0 0 8px 0;
  color: var(--color-text-primary);
}

.brand-description {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0 0 20px 0;
  line-height: 1.5;
}

.brand-btn {
  padding: 8px 20px;
  background: var(--gradient-primary);
  color: var(--color-white);
  border: none;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}

.brand-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(108, 92, 231, 0.3);
}

/* 精选歌单 - 水平滚动容器 */
.playlist-scroll-container {
  overflow-x: auto;
  padding-bottom: 12px;
  scrollbar-width: thin;
  scrollbar-color: var(--color-primary) var(--color-bg-secondary);
}

.playlist-scroll-container::-webkit-scrollbar {
  height: 6px;
}

.playlist-scroll-container::-webkit-scrollbar-track {
  background: var(--color-bg-secondary);
  border-radius: 3px;
}

.playlist-scroll-container::-webkit-scrollbar-thumb {
  background: var(--color-primary);
  border-radius: 3px;
}

.playlist-scroll-container::-webkit-scrollbar-thumb:hover {
  background: var(--color-primary-dark);
}

/* 水平滚动的歌单网格 */
.playlist-grid.horizontal-scroll {
  display: flex;
  gap: 16px;
  padding-bottom: 8px;
  min-width: max-content;
}

.playlist-grid.horizontal-scroll .playlist-card {
  flex: 0 0 200px;
  width: 200px;
}

/* 歌单卡片 */
.playlist-card {
  background: var(--color-bg-secondary);
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  border: 1px solid var(--color-border);
  display: flex;
  flex-direction: column;
  height: 100%;
  color: var(--color-text-primary);
}

.playlist-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  background-color: var(--color-bg-secondary-light);
}

.card-cover {
  position: relative;
  width: 100%;
  flex: 1;
  min-height: 180px;
  overflow: hidden;
  padding: 0;
  margin: 0;
}

.card-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
  border-radius: 0;
  padding: 0;
  margin: 0;
  display: block;
}

.playlist-card:hover .card-cover img {
  transform: scale(1.08);
}

.play-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(0,0,0,0.8) 0%, rgba(0,0,0,0) 100%);
  display: flex;
  align-items: flex-end;
  justify-content: flex-end;
  padding: 12px;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.playlist-card:hover .play-overlay {
  opacity: 1;
}

.play-button {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background-color: rgba(0, 0, 0, 0.6);
  border: 2px solid white;
  color: white;
  font-weight: bold;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.play-button:hover {
  background-color: rgba(0, 0, 0, 0.8);
  transform: scale(1.1);
}

.song-count {
  position: absolute;
  top: 8px;
  right: 8px;
  background-color: rgba(0, 0, 0, 0.7);
  color: #fff;
  font-size: 12px;
  padding: 4px 8px;
  border-radius: 12px;
  z-index: 1;
}

.hot-tag {
  position: absolute;
  top: 8px;
  left: 8px;
  background-color: var(--color-error);
  color: var(--color-white);
  font-size: 12px;
  padding: 4px 8px;
  border-radius: 4px;
  font-weight: 500;
}

.card-content {
  padding: 12px;
}

.card-title {
  font-size: 14px;
  font-weight: 600;
  margin: 0 0 4px 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: var(--color-text-primary);
}

.card-desc {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin: 0 0 8px 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.play-count {
  font-size: 12px;
  color: #999;
}

.action-buttons {
  display: flex;
  gap: 12px;
}

.action-btn {
  background: none;
  border: none;
  color: #999;
  cursor: pointer;
  padding: 4px;
  transition: color 0.3s ease;
  font-size: 14px;
}

.action-btn:hover {
  color: #e74c3c;
}

.action-btn .liked {
  color: #e74c3c;
}

.section-container {
  margin-bottom: 32px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.section-header h3 {
  font-size: 24px;
  color: var(--color-text-primary);
  margin: 0;
  font-weight: 600;
}

.more-link {
  color: var(--color-primary);
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  transition: color 0.3s ease;
}

.more-link:hover {
  color: var(--color-primary-dark);
  text-decoration: underline;
}

.new-releases-scroll-container {
  overflow-x: auto;
  padding-bottom: 12px;
  scrollbar-width: thin;
  scrollbar-color: var(--color-primary) var(--color-bg-secondary);
}

.new-releases-scroll-container::-webkit-scrollbar {
  height: 6px;
}

.new-releases-scroll-container::-webkit-scrollbar-track {
  background: var(--color-bg-secondary);
  border-radius: 3px;
}

.new-releases-scroll-container::-webkit-scrollbar-thumb {
  background: var(--color-primary);
  border-radius: 3px;
}

.new-releases-scroll-container::-webkit-scrollbar-thumb:hover {
  background: var(--color-primary-dark);
}

.new-releases-grid.horizontal-scroll {
  display: flex;
  gap: 20px;
  padding-bottom: 8px;
  min-width: max-content;
}

.new-releases-grid.horizontal-scroll .new-release-card {
  flex: 0 0 180px;
  width: 180px;
  background-color: var(--color-bg-secondary);
  border-radius: 8px;
  overflow: hidden;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  cursor: pointer;
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
}

.new-releases-grid.horizontal-scroll .new-release-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.12);
  background-color: var(--color-bg-secondary-light);
}

.release-image {
  position: relative;
  width: 100%;
  height: 140px;
  overflow: hidden;
}

.release-badge {
  position: absolute;
  top: 10px;
  right: 10px;
  background-color: var(--color-success);
  color: var(--color-text-on-primary);
  font-size: 10px;
  font-weight: 600;
  padding: 4px 8px;
  border-radius: 12px;
}

.release-info {
  padding: 12px;
}

.release-name {
  font-size: 13px;
  color: var(--color-text-primary);
  margin: 0 0 4px 0;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.release-category {
  font-size: 11px;
  color: var(--color-text-secondary);
  margin: 0 0 12px 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.release-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.release-footer .price {
  font-size: 14px;
  color: var(--color-error);
  font-weight: 600;
}

.view-btn {
  background-color: var(--color-primary);
  color: var(--color-text-on-primary);
  border: none;
  border-radius: 12px;
  padding: 4px 12px;
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
}

.view-btn:hover {
  background-color: var(--color-primary-dark);
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(59, 130, 246, 0.3);
}

.community-events {
  display: flex;
  flex-direction: row;
  gap: 24px;
  overflow-x: auto;
  padding-bottom: 20px;
  scroll-behavior: smooth;
}

.community-events::-webkit-scrollbar {
  height: 6px;
}

.community-events::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 3px;
}

.community-events::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 3px;
}

.community-events::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

.event-card {
  background-color: var(--color-bg-secondary);
  border-radius: 12px;
  overflow: hidden;
  transition: all 0.3s ease;
  min-width: 260px;
  flex: 0 0 auto;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
}

.event-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
  background-color: var(--color-bg-secondary-light);
}

.event-image {
  position: relative;
  width: 100%;
  height: 140px;
  overflow: hidden;
}

.event-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.event-card:hover .event-img {
  transform: scale(1.05);
}

.event-badge {
  position: absolute;
  top: 8px;
  left: 8px;
  background-color: var(--color-accent);
  color: var(--color-text-on-primary);
  font-size: 10px;
  font-weight: 600;
  padding: 4px 8px;
  border-radius: 16px;
}

.event-info {
  padding: 16px;
}

.event-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 8px;
}

.event-title {
  font-size: 16px;
  color: var(--color-text-primary);
  margin: 0;
  font-weight: 600;
  flex: 1;
}

.event-time {
  font-size: 11px;
  color: var(--color-text-secondary);
  white-space: nowrap;
  margin-left: 8px;
}

.event-description {
  font-size: 12px;
  color: var(--color-text-secondary);
  line-height: 1.4;
  margin-bottom: 12px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.event-stats {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--color-border);
}

.event-stat {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.event-stat i.liked {
  color: var(--color-error);
}

.event-btn {
  width: 100%;
  background-color: var(--color-accent);
  color: var(--color-text-on-primary);
  border: none;
  border-radius: 20px;
  padding: 8px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
}

.event-btn:hover {
  background-color: var(--color-primary-dark);
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(139, 92, 246, 0.3);
}

.playlists-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}

.playlist-card {
  border-radius: 12px;
  padding: 24px;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.playlist-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 10px 20px rgba(0, 0, 0, 0.15);
}

.playlist-card.purple {
  background: linear-gradient(135deg, #8a2be2, #4b0082);
}

.playlist-card.pink {
  background: linear-gradient(135deg, #ff69b4, #dc143c);
}

.playlist-card.blue {
  background: linear-gradient(135deg, #1e90ff, #008b8b);
}

.playlist-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
}

.playlist-title {
  font-size: 24px;
  color: white;
  margin: 0;
  font-weight: 700;
}

.playlist-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.playlist-actions i {
  font-size: 24px;
  color: rgba(255, 255, 255, 0.8);
  cursor: pointer;
  transition: color 0.3s ease, transform 0.3s ease;
}

.like-icon:hover {
  color: #ff4757;
  transform: scale(1.2);
}

.like-icon.liked {
  color: #ff4757;
}

.playlist-actions .el-icon-headset:hover {
  color: #ffd700;
  transform: scale(1.2);
}

.playlist-description {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.9);
  margin: 0 0 24px 0;
  line-height: 1.5;
}

.playlist-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.playlist-stats {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.8);
}

.playlist-play-btn {
  background-color: rgba(255, 255, 255, 0.2);
  color: white;
  border: none;
  border-radius: 20px;
  padding: 8px 16px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  backdrop-filter: blur(10px);
  transition: background-color 0.3s ease;
}

.playlist-play-btn:hover {
  background-color: rgba(255, 255, 255, 0.3);
}

.users-grid {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 15px;
  margin-top: 20px;
}

.user-card {
  background: var(--color-bg-secondary);
  border-radius: 12px;
  padding: 15px;
  text-align: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  transition: all 0.3s ease;
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
}

.user-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
  background-color: var(--color-bg-secondary-light);
}

.user-avatar-container {
  position: relative;
  width: 64px;
  height: 64px;
  margin: 0 auto 12px;
}

.user-avatar {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  border: 2px solid var(--color-primary);
  object-fit: cover;
}

.user-avatar-text {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  border: 2px solid var(--color-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-light);
  font-size: 24px;
  font-weight: 600;
  text-transform: uppercase;
}

.verified-badge {
  position: absolute;
  bottom: 0;
  right: 0;
  width: 20px;
  height: 20px;
  background-color: var(--color-primary);
  color: var(--color-text-light);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.verified-badge i {
  font-size: 10px;
}

.username {
  font-size: 14px;
  color: var(--color-text-primary);
  margin: 0 0 8px 0;
  font-weight: 600;
}

.user-stats {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin: 0 0 16px 0;
}

.follow-btn {
  width: 100%;
  background-color: var(--color-bg-secondary);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
  border-radius: 20px;
  padding: 8px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
}

.follow-btn:hover {
  background-color: var(--color-primary);
  color: var(--color-text-light);
  border-color: var(--color-primary);
}

.follow-btn.followed {
  background-color: var(--color-bg-secondary);
  color: var(--color-text-secondary);
  border-color: var(--color-border);
  cursor: not-allowed;
}

.follow-btn.followed:hover {
  background-color: var(--color-bg-secondary);
  color: var(--color-text-secondary);
  border-color: var(--color-border);
}

/* 空状态样式 */
.empty-community-posts {
  text-align: center;
  padding: 60px 20px;
  background: var(--color-bg-secondary);
  border-radius: 10px;
  margin: 20px 0;
  border: 1px solid var(--color-border);
}

.empty-community-posts i {
  font-size: 48px;
  color: var(--color-text-tertiary);
  margin-bottom: 20px;
}

.empty-community-posts p {
  color: var(--color-text-secondary);
  font-size: 16px;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .recommend-main-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .songs-grid {
    grid-template-columns: repeat(4, 1fr);
  }
  
  .new-releases-grid {
    grid-template-columns: repeat(4, 1fr);
  }
  
  .playlists-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .users-grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

@media (max-width: 768px) {
  .recommend-main-grid {
    grid-template-columns: 1fr;
  }
  
  .songs-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .new-releases-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .playlists-grid {
    grid-template-columns: 1fr;
  }
  
  .users-grid {
    grid-template-columns: repeat(3, 1fr);
  }
  
  .page-title {
    font-size: 28px;
  }
  
  .section-title-with-sync {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }
  
  .sync-controls {
    width: 100%;
    justify-content: flex-start;
  }
}

@media (max-width: 576px) {
  .recommend-container {
    padding: 15px;
  }
  
  .songs-grid {
    grid-template-columns: 1fr;
  }
  
  .new-releases-grid {
    grid-template-columns: 1fr;
  }
  
  .users-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .page-title {
    font-size: 24px;
  }
  
  .page-subtitle {
    font-size: 14px;
  }
  
  .sync-controls {
    flex-wrap: wrap;
  }
}
</style>