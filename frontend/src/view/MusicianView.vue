<template>
  <div class="music-artists-page">
    <!-- 背景效果 -->
    <div class="background-effects">
      <div class="bg-circle circle-1"></div>
      <div class="bg-circle circle-2"></div>
      <div class="bg-circle circle-3"></div>
      <div class="bg-circle circle-4"></div>
    </div>
    
    <!-- 页面标题和筛选 -->
    <div class="page-header">
      <div class="header-content">
        <h1 class="text-gradient title">
          <span class="title-text">探索音乐人</span>
          <span class="title-underline"></span>
        </h1>
        <p class="subtitle">发现不同风格的音乐人和他们的作品</p>
        
        <!-- 搜索框 -->
        <div class="search-container">
          <div class="search-input-wrapper">
            <i class="fa fa-search search-icon"></i>
            <input 
              v-model="searchKeyword"
              type="text" 
              placeholder="搜索音乐人..."
              class="search-input"
              @keyup.enter="searchArtists"
              @input="handleSearchInput"
            />
            <button v-if="searchKeyword" class="clear-search" @click="clearSearch">
              <i class="fa fa-times"></i>
            </button>
          </div>
        </div>
        
        <!-- 排序和筛选 -->
        <div class="controls">
          <div class="sort-group">
            <button 
              v-for="sort in sortOptions" 
              :key="sort.value"
              :class="['sort-btn', { active: activeSort === sort.value }]"
              @click="changeSort(sort.value)"
            >
              <span class="btn-text">{{ sort.label }}</span>
              <span class="btn-glow"></span>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 圆形音乐人展示区 -->
    <div class="circles-container">
      <div 
      v-for="artist in displayedArtists" 
      :key="artist.id"
      class="circle-item"
      :style="getCircleStyle(artist)"
      @click="goToArtist(artist)"
    >
      <!-- 圆形图片 -->
      <div class="circle-image-wrapper">
        <img :src="artist.avatar || getDefaultAvatar(artist.id)" :alt="artist.name" class="circle-image" />
        <div class="image-overlay"></div>
      </div>
      
      <!-- 圆形内容（悬停时显示） -->
      <div class="circle-content">
          <div class="content-inner">
            <h3 class="artist-name">{{ artist.name }}</h3>
            <div class="artist-bio">{{ artist.bio || '音乐人' }}</div>
            <p class="artist-desc">{{ artist.description || (artist.bio ? artist.bio.substring(0, 50) + '...' : '暂无描述') }}</p>
            <div class="artist-stats">
              <span class="stat">
                <i class="fa fa-heart"></i>
                {{ formatNumber(artist.fans || 0) }}
              </span>
              <span class="stat">
                <i class="fa fa-music"></i>
                {{ artist.songs || 0 }}
              </span>
            </div>
            <div class="artist-actions">
              <button class="action-btn play-btn" @click.stop="goToArtist(artist)">
                <i class="fa fa-user-circle"></i>
                <span>详情</span>
              </button>
              <button class="action-btn follow-btn" @click.stop="toggleFollow(artist)">
                <i :class="artist.following ? 'fa fa-check' : 'fa fa-plus'"></i>
                <span>{{ artist.following ? '已关注' : '关注' }}</span>
              </button>
            </div>
          </div>
        </div>
        
        <!-- 圆形光晕效果 -->
        <div class="circle-halo"></div>
        <div class="circle-sparkle" :style="{ '--sparkle-delay': artist.sparkleDelay + 's' }"></div>
      </div>
    </div>

    <!-- 加载更多 -->
    <div class="load-more" v-if="hasMore && !loading">
      <button class="load-btn" @click="loadMoreArtists">
        <span class="btn-text">探索更多音乐人</span>
        <span class="btn-icon">
          <i class="fa fa-arrow-down"></i>
        </span>
        <span class="btn-glow"></span>
      </button>
    </div>
    
    <!-- 加载状态 -->
    <div class="loading-indicator" v-if="loading">
      <div class="loading-spinner"></div>
      <p>正在发现更多音乐人...</p>
    </div>

    <!-- 搜索结果提示 -->
    <div v-if="isSearching" class="search-result-info">
      <p>搜索"{{ searchKeyword }}"的结果 ({{ totalElements || 0 }} 个音乐人)</p>
      <button class="back-to-all" @click="clearSearch">返回全部</button>
    </div>
  </div>
</template>

<script>
export default {
  name: 'MusicArtistsCircle',
  data() {
    return {
      activeSort: 'popular',

      currentPage: 1,
      pageSize: 30,
      totalPages: 1,
      totalElements: 0,
      artists: [],
      displayedArtists: [],
      circlePositions: [],
      containerHeight: 1200,
      loading: false,
      loadingMore: false,
      resizeTimer: null,
      searchKeyword: '',
      searchTimer: null,
      isSearching: false,
      
      sortOptions: [
        { label: '最受欢迎', value: 'popular' },
        { label: '最新加入', value: 'newest' },
        { label: 'A-Z排序', value: 'alphabetical' }
      ],
    }
  },
  
  computed: {
    hasMore() {
      return this.currentPage < this.totalPages;
    }
  },
  
  mounted() {
    this.loadArtists();
    window.addEventListener('resize', this.handleResize);
    
    // 初始化AOS动画库（如果可用）
    if (typeof AOS !== 'undefined') {
      /* eslint-disable-next-line no-undef */
      AOS.init({
        duration: 800,
        easing: 'ease-out-cubic',
        once: true
      });
    }
  },
  
  // 监听路由变化，当从详情页返回时重新加载数据
  watch: {
    '$route': {
      handler() {
        // 重置页码
        this.currentPage = 1;
        // 重新加载数据
        this.loadArtists();
      },
      // 深度监听路由变化
      deep: true
    }
  },
  
  beforeDestroy() {
    // 移除窗口大小变化监听器
    window.removeEventListener('resize', this.handleResize);
    
    // 清除搜索计时器
    if (this.searchTimer) {
      clearTimeout(this.searchTimer);
      this.searchTimer = null;
    }
    
    // 清理AOS动画库（如果可用）
    /* eslint-disable-next-line no-undef */
    if (typeof AOS !== 'undefined' && AOS.refreshHard) {
      try {
        // 尝试重置AOS
        /* eslint-disable-next-line no-undef */
        AOS.refreshHard();
      } catch (e) {
        console.log('AOS cleanup failed:', e);
      }
    }
  },
  
  // 当组件被激活时（如从缓存中恢复），重新加载数据
  activated() {
    this.currentPage = 1;
    this.loadArtists();
  },
  
  methods: {
    async loadArtists() {
      this.loading = true;
      try {
        const userData = localStorage.getItem('userInfo');
        let userId = null;
        if (userData) {
          const userInfo = JSON.parse(userData);
          userId = userInfo.userid || userInfo.id;
        }
        
        let url = `/api/musician/list?sortBy=${this.activeSort}&page=${this.currentPage}&size=${this.pageSize}`;
        
        if (this.isSearching && this.searchKeyword.trim()) {
          url = `/api/musician/search?keyword=${encodeURIComponent(this.searchKeyword)}&page=${this.currentPage}&size=${this.pageSize}`;
        }
        
        const headers = {};
        if (userId) {
          headers['userid'] = userId.toString();
        }
        
        const response = await fetch(url, { headers });
        
        if (!response.ok) {
          throw new Error('请求失败');
        }
        
        const data = await response.json();
        this.totalPages = data.totalPages;
        this.totalElements = data.totalElements;
        
        // 如果是第一页，重置数据
        if (this.currentPage === 1) {
          this.artists = data.content || [];
          this.displayedArtists = data.content || [];
        } else {
          // 如果是加载更多，追加数据
          this.artists = [...this.artists, ...(data.content || [])];
          this.displayedArtists = [...this.displayedArtists, ...(data.content || [])];
        }
        
        // 为每个艺术家添加样式属性
        this.displayedArtists.forEach((artist) => {
          if (!artist.sparkleDelay) {
            artist.sparkleDelay = Math.random() * 5;
          }
          // 添加明显的随机旋转角度
          artist.rotation = (Math.random() - 0.5) * 30; // -15度到15度的随机旋转
          if (artist.floatDelay === undefined) {
            artist.floatDelay = Math.random() * 5;
          }
          if (artist.floatSpeed === undefined) {
            artist.floatSpeed = 4 + Math.random() * 4;
          }
          // 添加明显的随机大小变化
          artist.size = 160 + Math.random() * 80; // 160px到240px的随机大小
          // 添加大范围的随机order值，产生明显的打乱效果
          artist.order = Math.floor(Math.random() * 200) - 100; // -100到100的随机order值
          // 添加随机定位偏移
          artist.translateX = (Math.random() - 0.5) * 20; // -10px到10px的随机X偏移
          artist.translateY = (Math.random() - 0.5) * 20; // -10px到10px的随机Y偏移
        });
      } catch (error) {
        console.error('加载音乐人失败:', error);
        this.artists = [];
        this.displayedArtists = [];
      } finally {
        this.loading = false;
        this.loadingMore = false;
      }
    },
    
    // 移除随机定位逻辑，使用CSS网格布局
    
    getCircleStyle(artist) {
      return {
        width: `${artist.size}px`,
        height: `${artist.size}px`,
        transform: `translate(${artist.translateX}px, ${artist.translateY}px) rotate(${artist.rotation}deg)`,
        '--rotation': `${artist.rotation}deg`,
        animationDelay: `${artist.floatDelay}s`,
        animationDuration: `${artist.floatSpeed}s`,
        order: artist.order // 使用随机order值打乱网格排列
      };
    },
    
    changeSort(sort) {
      this.activeSort = sort;
      this.currentPage = 1;
      this.loadArtists();
    },
    
    async searchArtists() {
      if (!this.searchKeyword.trim()) {
        this.clearSearch();
        return;
      }
      
      this.isSearching = true;
      this.currentPage = 1;
      this.loadArtists();
    },
    
    handleSearchInput() {
      if (this.searchTimer) {
        clearTimeout(this.searchTimer);
      }
      
      this.searchTimer = setTimeout(() => {
        if (this.searchKeyword.trim()) {
          this.searchArtists();
        } else {
          this.clearSearch();
        }
      }, 500);
    },
    
    clearSearch() {
      this.searchKeyword = '';
      this.isSearching = false;
      this.currentPage = 1;
      this.loadArtists();
    },
    
    goToArtist(artist) {
      this.$router.push(`/musician/${artist.id}`);
    },
    
    async toggleFollow(artist) {
      const userData = localStorage.getItem('userInfo');
      let userId = null;
      
      if (userData) {
        const userInfo = JSON.parse(userData);
        userId = userInfo.userid || userInfo.id;
      }
      
      if (!userId) {
        this.$router.push('/login');
        return;
      }
      
      try {
        const response = await fetch(`/api/musician/${artist.id}/follow`, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'userid': userId.toString()
          }
        });
        
        if (!response.ok) {
          if (response.status === 401) {
            this.$router.push('/login');
            return;
          }
          throw new Error('操作失败');
        }
        
        const data = await response.json();
        if (data.success) {
          artist.following = data.following;
          if (data.following) {
            artist.fans = (artist.fans || 0) + 1;
          } else {
            artist.fans = Math.max(0, (artist.fans || 1) - 1);
          }
        }
      } catch (error) {
        console.error('关注操作失败:', error);
      }
    },
    
    async loadMoreArtists() {
      if (this.loadingMore || !this.hasMore) return;
      
      this.loadingMore = true;
      this.currentPage++;
      await this.loadArtists();
    },
    
    // 移除窗口调整大小的处理，网格布局会自动调整
    
    formatNumber(num) {
      if (num >= 10000000) {
        return (num / 10000000).toFixed(1) + '千万';
      }
      if (num >= 10000) {
        return (num / 10000).toFixed(1) + '万';
      }
      if (num >= 1000) {
        return (num / 1000).toFixed(1) + '千';
      }
      return num;
    },
    
    getDefaultAvatar(id) {
      return `https://source.unsplash.com/random/200x200/?portrait,singer&seed=${id}`;
    }
  }
}
</script>

<style scoped>
/* 搜索框样式 */
.search-container {
  max-width: 600px;
  margin: 30px auto 40px;
}

.search-input-wrapper {
  position: relative;
  width: 100%;
}

.search-input {
  width: 100%;
  padding: 16px 50px 16px 50px;
  background: rgba(248, 249, 250, 0.8);
  border: 2px solid rgba(223, 227, 235, 0.8);
  border-radius: 30px;
  color: #1A1A2E;
  font-size: 1.1rem;
  font-family: inherit;
  backdrop-filter: blur(10px);
  transition: all 0.3s ease;
}

.search-input:focus {
  outline: none;
  border-color: #6366F1;
  box-shadow: 0 0 20px rgba(99, 102, 241, 0.3);
  background: rgba(255, 255, 255, 0.9);
}

.search-icon {
  position: absolute;
  left: 20px;
  top: 50%;
  transform: translateY(-50%);
  color: rgba(26, 26, 46, 0.7);
  font-size: 1.2rem;
}

.clear-search {
  position: absolute;
  right: 20px;
  top: 50%;
  transform: translateY(-50%);
  background: none;
  border: none;
  color: rgba(26, 26, 46, 0.7);
  cursor: pointer;
  font-size: 1.2rem;
  padding: 5px;
  border-radius: 50%;
  transition: all 0.3s ease;
}

.clear-search:hover {
  color: #FF2A6D;
  background: rgba(255, 42, 109, 0.1);
}

/* 排序按钮组 */
.sort-group {
  display: flex;
  flex-wrap: wrap;
  gap: 15px;
  justify-content: center;
  max-width: 500px;
}

.sort-btn {
  padding: 14px 28px;
  border: 2px solid rgba(223, 227, 235, 0.8);
  background: rgba(248, 249, 250, 0.8);
  color: rgba(26, 26, 46, 0.8);
  border-radius: 50px;
  font-size: 1rem;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  backdrop-filter: blur(10px);
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 120px;
}

.sort-btn .btn-text {
  position: relative;
  z-index: 2;
}

.sort-btn .btn-glow {
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, 
    transparent, 
    rgba(255, 255, 255, 0.1), 
    transparent);
  transition: left 0.6s ease;
}

.sort-btn:hover .btn-glow {
  left: 100%;
}

.sort-btn:hover {
  border-color: rgba(139, 92, 246, 0.5);
  color: #8B5CF6;
  transform: translateY(-3px);
  box-shadow: 0 10px 25px rgba(139, 92, 246, 0.2);
}

.sort-btn.active {
  background: linear-gradient(135deg, #8B5CF6, #7C3AED);
  color: white;
  border-color: transparent;
  box-shadow: 
    0 10px 30px rgba(139, 92, 246, 0.4),
    0 0 40px rgba(139, 92, 246, 0.2),
    inset 0 1px 0 rgba(255, 255, 255, 0.2);
  transform: translateY(-3px);
}

/* 搜索结果提示 */
.search-result-info {
  position: relative;
  z-index: 2;
  text-align: center;
  padding: 20px 0 40px;
  color: rgba(26, 26, 46, 0.9);
}

.search-result-info p {
  font-size: 1.2rem;
  margin-bottom: 15px;
}

.back-to-all {
  padding: 10px 25px;
  background: rgba(248, 249, 250, 0.8);
  color: #1A1A2E;
  border: 1px solid rgba(223, 227, 235, 0.8);
  border-radius: 25px;
  font-size: 0.9rem;
  cursor: pointer;
  transition: all 0.3s ease;
  backdrop-filter: blur(10px);
}

.back-to-all:hover {
  background: rgba(255, 255, 255, 0.2);
  border-color: #6366F1;
  color: #6366F1;
}

/* 其他原有样式保持不变... */
.music-artists-page {
  min-height: 100vh;
  background: #FFFFFF;
  color: #1A1A2E;
  padding: 40px 20px 80px;
  font-family: 'Inter', 'PingFang SC', 'Microsoft YaHei', sans-serif;
  position: relative;
  overflow-x: hidden;
}

/* 背景效果 */
.background-effects {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 0;
  overflow: hidden;
}

.bg-circle {
  display: none;
}

.circle-1 {
  width: 400px;
  height: 400px;
  background: linear-gradient(135deg, #6366F1, #4F46E5);
  top: 10%;
  left: 5%;
  animation-delay: 0s;
}

.circle-2 {
  width: 500px;
  height: 500px;
  background: linear-gradient(135deg, #8B5CF6, #7C3AED);
  top: 60%;
  right: 10%;
  animation-delay: 5s;
}

.circle-3 {
  width: 300px;
  height: 300px;
  background: linear-gradient(135deg, #F59E0B, #D97706);
  bottom: 10%;
  left: 20%;
  animation-delay: 10s;
}

.circle-4 {
  width: 350px;
  height: 350px;
  background: linear-gradient(135deg, #10B981, #059669);
  top: 20%;
  right: 20%;
  animation-delay: 15s;
}

/* 页面标题区域 */
.page-header {
  position: relative;
  z-index: 2;
  margin-bottom: 80px;
  text-align: center;
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
}

.title {
  font-size: 4.5rem;
  font-weight: 900;
  margin-bottom: 20px;
  position: relative;
  display: inline-block;
}

.title-text {
  background: linear-gradient(135deg, 
    #6366F1 0%, 
    #8B5CF6 25%, 
    #F59E0B 50%, 
    #10B981 75%, 
    #3B82F6 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  background-size: 300% 300%;
  animation: gradient 8s ease infinite;
  display: inline-block;
  position: relative;
  z-index: 2;
}

@keyframes gradient {
  0% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}

.title-underline {
  position: absolute;
  bottom: -10px;
  left: 10%;
  width: 80%;
  height: 4px;
  background: linear-gradient(to right, transparent, #6366F1, #8B5CF6, transparent);
  border-radius: 2px;
  opacity: 0.7;
}

.subtitle {
  font-size: 1.4rem;
  color: rgba(26, 26, 46, 0.8);
  margin-bottom: 20px;
  font-weight: 300;
  letter-spacing: 1px;
}

/* 圆形容器 */
.circles-container {
  position: relative;
  width: 100%;
  max-width: 1400px;
  margin: 0 auto;
  z-index: 1;
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  align-items: center;
  padding: 40px 20px;
  gap: 20px;
}

/* 圆形项目 */
.circle-item {
  position: relative;
  border-radius: 50%;
  overflow: visible;
  cursor: pointer;
  transition: all 0.6s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  z-index: 1;
  animation: floatCircle 6s ease-in-out infinite;
  transform-origin: center;
  will-change: transform;
  box-shadow: 
    0 10px 30px rgba(0, 0, 0, 0.15),
    inset 0 1px 0 rgba(255, 255, 255, 0.2);
}

@keyframes floatCircle {
  0%, 100% { 
    transform: translateY(0) rotate(var(--rotation, 0deg)); 
  }
  50% { 
    transform: translateY(-10px) rotate(var(--rotation, 0deg)); 
  }
}

.circle-item:hover {
  z-index: 100;
  transform: scale(1.15) rotate(0deg) !important;
  animation-play-state: paused;
  box-shadow: 
    0 20px 50px rgba(0, 0, 0, 0.5),
    0 0 60px rgba(99, 102, 241, 0.3),
    inset 0 1px 0 rgba(255, 255, 255, 0.2);
}

/* 圆形图片 */
.circle-image-wrapper {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  overflow: hidden;
}

.circle-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: brightness(0.85) contrast(1.1);
  transition: all 0.6s ease;
}

.circle-item:hover .circle-image {
  filter: brightness(1.1) contrast(1.2);
  transform: scale(1.05);
}

.image-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(
    135deg, 
    rgba(255, 42, 109, 0.2) 0%, 
    rgba(5, 217, 232, 0.1) 50%, 
    rgba(26, 26, 46, 0.4) 100%
  );
  border-radius: 50%;
  transition: all 0.6s ease;
}

.circle-item:hover .image-overlay {
  background: linear-gradient(
    135deg, 
    rgba(255, 42, 109, 0.3) 0%, 
    rgba(5, 217, 232, 0.2) 50%, 
    rgba(26, 26, 46, 0.2) 100%
  );
}

/* 圆形内容 */
.circle-content {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, 
    rgba(26, 26, 46, 0.95), 
    rgba(22, 33, 62, 0.98));
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 25px;
  opacity: 0;
  transform: scale(0.85);
  transition: all 0.6s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  text-align: center;
  border: 2px solid transparent;
  overflow: hidden;
}

.circle-content.active {
  opacity: 1;
  transform: scale(1);
  border-color: rgba(255, 42, 109, 0.5);
  box-shadow: 
    inset 0 0 40px rgba(255, 255, 255, 0.05),
    0 0 40px rgba(255, 42, 109, 0.4),
    0 0 80px rgba(5, 217, 232, 0.3);
}

.content-inner {
  position: relative;
  z-index: 2;
  width: 100%;
}

.artist-name {
  font-size: 1.8rem;
  font-weight: 800;
  color: white;
  margin: 0 0 10px;
  text-shadow: 0 2px 8px rgba(0, 0, 0, 0.5);
  line-height: 1.2;
}

.artist-bio {
  display: inline-block;
  padding: 6px 16px;
  background: linear-gradient(135deg, #05D9E8, #00B4D8);
  color: white;
  font-size: 0.85rem;
  font-weight: 600;
  border-radius: 20px;
  margin-bottom: 15px;
  text-transform: uppercase;
  letter-spacing: 1px;
  box-shadow: 0 4px 12px rgba(5, 217, 232, 0.3);
}

.artist-desc {
  color: rgba(255, 255, 255, 0.8);
  font-size: 0.95rem;
  line-height: 1.5;
  margin: 0 0 20px;
  max-height: 70px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  line-clamp: 3;
  -webkit-box-orient: vertical;
}

.artist-stats {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-bottom: 25px;
}

.stat {
  display: flex;
  align-items: center;
  gap: 6px;
  color: rgba(255, 255, 255, 0.9);
  font-size: 0.9rem;
  font-weight: 500;
}

.stat i {
  color: #FF2A6D;
  font-size: 1rem;
}

.artist-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
}

.action-btn {
  padding: 10px 20px;
  border: none;
  border-radius: 25px;
  font-size: 0.9rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 100px;
  justify-content: center;
}

.play-btn {
  background: linear-gradient(135deg, #FF2A6D, #D800A6);
  color: white;
  box-shadow: 0 5px 15px rgba(255, 42, 109, 0.4);
}

.play-btn:hover {
  background: linear-gradient(135deg, #FF2A6D, #FF005C);
  transform: translateY(-3px);
  box-shadow: 0 8px 20px rgba(255, 42, 109, 0.6);
}

.follow-btn {
  background: rgba(255, 255, 255, 0.1);
  color: white;
  border: 1px solid rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(10px);
}

.follow-btn:hover {
  background: rgba(255, 255, 255, 0.2);
  transform: translateY(-3px);
  border-color: rgba(5, 217, 232, 0.5);
}

/* 圆形光晕效果 */
.circle-halo {
  position: absolute;
  top: -15px;
  left: -15px;
  right: -15px;
  bottom: -15px;
  border-radius: 50%;
  background: radial-gradient(
    circle, 
    rgba(255, 42, 109, 0.3) 0%, 
    rgba(5, 217, 232, 0.2) 30%, 
    transparent 70%
  );
  opacity: 0;
  transition: opacity 0.6s ease;
  z-index: -1;
}

.circle-item:hover .circle-halo {
  opacity: 1;
}

.circle-sparkle {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  background: conic-gradient(
    from 0deg,
    transparent 0deg,
    rgba(255, 255, 255, 0.1) 10deg,
    transparent 20deg,
    rgba(255, 255, 255, 0.1) 30deg,
    transparent 40deg,
    rgba(255, 255, 255, 0.1) 50deg,
    transparent 60deg,
    rgba(255, 255, 255, 0.1) 70deg,
    transparent 80deg,
    rgba(255, 255, 255, 0.1) 90deg,
    transparent 100deg,
    rgba(255, 255, 255, 0.1) 110deg,
    transparent 120deg,
    rgba(255, 255, 255, 0.1) 130deg,
    transparent 140deg,
    rgba(255, 255, 255, 0.1) 150deg,
    transparent 160deg,
    rgba(255, 255, 255, 0.1) 170deg,
    transparent 180deg,
    rgba(255, 255, 255, 0.1) 190deg,
    transparent 200deg,
    rgba(255, 255, 255, 0.1) 210deg,
    transparent 220deg,
    rgba(255, 255, 255, 0.1) 230deg,
    transparent 240deg,
    rgba(255, 255, 255, 0.1) 250deg,
    transparent 260deg,
    rgba(255, 255, 255, 0.1) 270deg,
    transparent 280deg,
    rgba(255, 255, 255, 0.1) 290deg,
    transparent 300deg,
    rgba(255, 255, 255, 0.1) 310deg,
    transparent 320deg,
    rgba(255, 255, 255, 0.1) 330deg,
    transparent 340deg,
    rgba(255, 255, 255, 0.1) 350deg,
    transparent 360deg
  );
  transform: translate(-50%, -50%);
  opacity: 0;
  transition: opacity 0.6s ease;
  animation: rotateSparkle 20s linear infinite;
  animation-delay: var(--sparkle-delay);
  z-index: -1;
}

@keyframes rotateSparkle {
  0% { transform: translate(-50%, -50%) rotate(0deg); }
  100% { transform: translate(-50%, -50%) rotate(360deg); }
}

.circle-item:hover .circle-sparkle {
  opacity: 0.5;
}

/* 加载更多 */
.load-more {
  position: relative;
  z-index: 2;
  text-align: center;
  padding: 80px 0 40px;
}

.load-btn {
  padding: 18px 50px;
  background: linear-gradient(135deg, #FF2A6D, #05D9E8, #9B51E0);
  background-size: 300% 300%;
  color: white;
  border: none;
  border-radius: 50px;
  font-size: 1.1rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  box-shadow: 
    0 10px 30px rgba(255, 42, 109, 0.3),
    0 0 50px rgba(5, 217, 232, 0.2);
  position: relative;
  overflow: hidden;
  display: inline-flex;
  align-items: center;
  gap: 12px;
  animation: gradientShift 5s ease infinite;
}

@keyframes gradientShift {
  0% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}

.load-btn .btn-text {
  position: relative;
  z-index: 2;
}

.load-btn .btn-icon {
  position: relative;
  z-index: 2;
  font-size: 1.2rem;
}

.load-btn .btn-glow {
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, 
    transparent, 
    rgba(255, 255, 255, 0.2), 
    transparent);
  transition: left 0.6s ease;
}

.load-btn:hover {
  transform: translateY(-5px) scale(1.05);
  box-shadow: 
    0 15px 40px rgba(255, 42, 109, 0.5),
    0 0 60px rgba(5, 217, 232, 0.3);
}

.load-btn:hover .btn-glow {
  left: 100%;
}

/* 加载状态 */
.loading-indicator {
  position: relative;
  z-index: 2;
  text-align: center;
  padding: 40px 0;
  color: rgba(255, 255, 255, 0.8);
}

.loading-spinner {
  width: 50px;
  height: 50px;
  border: 3px solid rgba(255, 255, 255, 0.1);
  border-top: 3px solid #FF2A6D;
  border-right: 3px solid #05D9E8;
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin: 0 auto 20px;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

/* 响应式设计 */
@media (max-width: 1400px) {
  .circles-container {
    max-width: 1200px;
  }
}

@media (max-width: 1200px) {
  .title {
    font-size: 3.8rem;
  }
  
  .circles-container {
    max-width: 1000px;
  }
}

@media (max-width: 992px) {
  .music-artists-page {
    padding: 30px 15px 60px;
  }
  
  .title {
    font-size: 3.2rem;
  }
  
  .subtitle {
    font-size: 1.2rem;
  }
  
  .sort-group {
    gap: 12px;
  }
  
  .sort-btn {
    padding: 12px 22px;
    font-size: 0.95rem;
    min-width: 110px;
  }
  
  .circle-item {
    animation-duration: 8s !important;
  }
  
  .artist-name {
    font-size: 1.5rem;
  }
  
  .artist-desc {
    font-size: 0.9rem;
    -webkit-line-clamp: 2;
    line-clamp: 2;
  }
  
  .action-btn {
    padding: 8px 16px;
    min-width: 90px;
    font-size: 0.85rem;
  }
  
  .search-input {
    padding: 14px 45px 14px 45px;
    font-size: 1rem;
  }
}

@media (max-width: 768px) {
  .music-artists-page {
    padding: 25px 12px 50px;
  }
  
  .title {
    font-size: 2.5rem;
  }
  
  .subtitle {
    font-size: 1.1rem;
    margin-bottom: 30px;
  }
  
  .page-header {
    margin-bottom: 50px;
  }
  
  .sort-group {
    gap: 10px;
  }
  
  .sort-btn {
    padding: 10px 18px;
    font-size: 0.9rem;
    min-width: 100px;
  }
  
  .circles-container {
    min-height: 800px;
  }
  
  .containerHeight {
    min-height: 1000px;
  }
  
  .circle-item {
    animation-duration: 10s !important;
  }
  
  .load-btn {
    padding: 16px 35px;
    font-size: 1rem;
  }
  
  .search-container {
    margin: 20px auto 30px;
  }
}

@media (max-width: 576px) {
  .title {
    font-size: 2.2rem;
  }
  
  .subtitle {
    font-size: 1rem;
  }
  
  .sort-group {
    flex-direction: column;
    align-items: center;
    gap: 8px;
  }
  
  .sort-btn {
    padding: 8px 16px;
    font-size: 0.85rem;
    min-width: 180px;
  }
  
  .circles-container {
    min-height: 600px;
  }
  
  .containerHeight {
    min-height: 800px;
  }
  
  .artist-name {
    font-size: 1.3rem;
  }
  
  .artist-actions {
    flex-direction: column;
    gap: 8px;
  }
  
  .action-btn {
    width: 100%;
  }
  
  .load-btn {
    width: 100%;
    padding: 14px 0;
    justify-content: center;
  }
  
  .search-input {
    padding: 12px 40px 12px 40px;
    font-size: 0.9rem;
  }
}

/* 自定义滚动条 */
::-webkit-scrollbar {
  width: 12px;
}

::-webkit-scrollbar-track {
  background: linear-gradient(to bottom, #0A0A1A, #1A1A2E);
  border-radius: 6px;
}

::-webkit-scrollbar-thumb {
  background: linear-gradient(to bottom, #FF2A6D, #05D9E8);
  border-radius: 6px;
  border: 3px solid #1A1A2E;
}

::-webkit-scrollbar-thumb:hover {
  background: linear-gradient(to bottom, #FF2A6D, #D800A6);
}
</style>