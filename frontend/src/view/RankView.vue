
<template>
  <div class="rank-container">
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
      <!-- 页面标题 -->
      <div class="page-title-container">
        <h1 class="page-title">音乐排行榜</h1>
        <p class="page-subtitle">发现最受欢迎的音乐作品</p>
      </div>
      
      <!-- 排行榜分类 -->
      <div class="rank-categories">
        <div class="category-tabs">
          <div 
            v-for="category in categories" 
            :key="category.value" 
            :class="['category-tab', { 'active': currentCategory === category.value }]"
            @click="changeCategory(category.value)"
          >
            {{ category.label }}
          </div>
        </div>
      </div>
      
      <!-- 排行榜内容 -->
      <div class="rank-content">
        <!-- 热歌榜 -->
        <div v-if="currentCategory === 'hot'" class="rank-list">
          <div v-for="(song, index) in rankData.songs" :key="song.id" class="rank-item" @click="playSong(song)">
            <div class="rank-index">
              <span :class="['index-number', { 'top-three': index < 3 }]">{{ index + 1 }}</span>
            </div>
            <div class="rank-song">
              <div class="song-cover">
                <img :src="song.coverUrl || getDefaultCover(song.artist)" :alt="song.name">
              </div>
              <div class="song-info">
                <h3 class="song-name">{{ song.name }}</h3>
                <div class="song-meta">
                  <span class="song-artist">{{ song.artist }}</span>
                  <span class="song-tag" v-if="song.tag">{{ song.tag }}</span>
                </div>
              </div>
            </div>
            <div class="rank-duration">{{ formatDuration(song.duration) }}</div>
            <div class="rank-hot">
              <div class="hot-bar">
                <div class="hot-fill" :style="{ width: `${song.hotValue || 70}%` }"></div>
              </div>
              <span class="hot-value">{{ song.hotValue || 70 }}%</span>
            </div>
          </div>
        </div>
        
        <!-- 新歌榜 -->
        <div v-else-if="currentCategory === 'new'" class="rank-list">
          <div v-for="(song, index) in rankData.songs" :key="song.id" class="rank-item" @click="playSong(song)">
            <div class="rank-index">
              <span :class="['index-number', { 'top-three': index < 3 }]">{{ index + 1 }}</span>
            </div>
            <div class="rank-song">
              <div class="song-cover">
                <img :src="song.coverUrl || getDefaultCover(song.artist)" :alt="song.name">
                <div class="new-badge">NEW</div>
              </div>
              <div class="song-info">
                <h3 class="song-name">{{ song.name }}</h3>
                <div class="song-meta">
                  <span class="song-artist">{{ song.artist }}</span>
                  <span class="song-tag" v-if="song.tag">{{ song.tag }}</span>
                </div>
              </div>
            </div>
            <div class="rank-duration">{{ formatDuration(song.duration) }}</div>
            <div class="rank-hot">
              <div class="hot-bar">
                <div class="hot-fill" :style="{ width: `${song.hotValue || 70}%` }"></div>
              </div>
              <span class="hot-value">{{ song.hotValue || 70 }}%</span>
            </div>
          </div>
        </div>
        

        
        <!-- 其他榜单（未实现） -->
        <div v-else class="coming-soon">
          <div class="coming-soon-icon">
            <i class="el-icon-time"></i>
          </div>
          <h2 class="coming-soon-title">即将上线</h2>
          <p class="coming-soon-desc">{{ getCategoryName(currentCategory) }} 榜单正在筹备中，敬请期待</p>
          <el-button type="primary" @click="currentCategory = 'hot'">查看热歌榜</el-button>
        </div>
      </div>

      <!-- 统计信息 -->
      <div class="rank-stats" v-if="rankData.songs && rankData.songs.length > 0 && ['hot', 'new'].includes(currentCategory)">
        <p>共 {{ rankData.total || rankData.songs.length }} 首歌曲</p>
        <p>数据更新时间：{{ formatDate(new Date()) }}</p>
      </div>
      

    </template>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'RankView',
  data() {
    return {
      loading: true,
      error: null,
      currentCategory: 'hot',
      categories: [
        { value: 'hot', label: '热歌榜' },
        { value: 'new', label: '新歌榜' }
      ],
      rankData: {
        songs: [],
        total: 0,
        category: 'hot'
      }
    };
  },
  created() {
    // 加载排行榜数据
    this.loadData();
  },
  methods: {
    async loadData() {
      this.loading = true;
      this.error = null;
      
      try {
        const params = {
          category: this.currentCategory,
          limit: 50
        };
        
        const response = await axios.get('/api/music/rank', {
          params: params
        });

        if (response.data.success) {
          this.rankData = response.data.data;
          
          // 数据清洗：确保时长数据正确
          if (this.rankData.songs && this.rankData.songs.length > 0) {
            this.rankData.songs = this.rankData.songs.map(song => {
              // 确保duration字段是秒数
              let durationSeconds = song.duration;
              
              // 如果duration是字符串，尝试转换为数字
              if (typeof durationSeconds === 'string') {
                // 如果已经是格式化字符串，提取分钟和秒
                if (durationSeconds.includes(':')) {
                  const parts = durationSeconds.split(':');
                  if (parts.length === 2) {
                    const mins = parseInt(parts[0]) || 0;
                    const secs = parseInt(parts[1]) || 0;
                    durationSeconds = mins * 60 + secs;
                  }
                } else {
                  // 尝试直接转换为数字
                  durationSeconds = parseInt(durationSeconds) || 0;
                }
              }
              
              // 验证时长合理性
              if (durationSeconds <= 0 || durationSeconds > 3600) {
                durationSeconds = 180; // 默认3分钟
              }
              
              // 返回修复后的歌曲对象
              return {
                ...song,
                duration: durationSeconds, // 确保是秒数
                formattedDuration: this.formatDuration(durationSeconds) // 添加格式化后的字符串
              };
            });
          }
        } else {
          this.error = response.data.message || '加载数据失败';
          
          // 如果没有数据，清空数据
          this.rankData = {
            songs: [],
            total: 0,
            category: this.currentCategory
          };
        }
      } catch (error) {
        this.error = '加载数据失败，请检查网络连接';
        
        // 如果没有数据，清空数据
        this.rankData = {
          songs: [],
          total: 0,
          category: this.currentCategory
        };
      } finally {
        this.loading = false;
      }
    },

    getDefaultCover(text) {
      if (!text) return 'https://picsum.photos/60/60?random=default';
      
      // 如果是数据库中的歌手，使用真实图片
      if (text.includes('陈奕迅')) {
        return 'https://soundspace1.oss-cn-shenzhen.aliyuncs.com/images/covers/original/十年-陈奕迅.jpg';
      } else if (text.includes('周杰伦')) {
        return 'https://soundspace1.oss-cn-shenzhen.aliyuncs.com/images/covers/original/晴天-周杰伦.jpg';
      } else if (text.includes('林俊杰')) {
        return 'https://soundspace1.oss-cn-shenzhen.aliyuncs.com/images/covers/original/江南-林俊杰.jpg';
      } else if (text.includes('石进')) {
        return 'https://soundspace1.oss-cn-shenzhen.aliyuncs.com/images/covers/original/夜的钢琴曲五-石进.jpg';
      } else if (text.includes('The Chainsmokers')) {
        return 'https://soundspace1.oss-cn-shenzhen.aliyuncs.com/images/covers/original/Closer-The Chainsmokers&Halsey.jpg';
      } else if (text.includes('Eminem')) {
        return 'https://soundspace1.oss-cn-shenzhen.aliyuncs.com/images/covers/original/Lucky You(Explicit)-Eminem&Joyner Lucas.jpg';
      } else if (text.includes('Post Malone')) {
        return 'https://soundspace1.oss-cn-shenzhen.aliyuncs.com/images/covers/original/Sunflower(Spider-Man_ Into the Spider-Verse)-Post Malone&Swae Lee.jpg';
      }
      
      // 其他使用随机图片
      const hash = Math.abs(text.split('').reduce((acc, char) => char.charCodeAt(0) + acc, 0));
      return `https://picsum.photos/60/60?random=${hash}`;
    },

    formatDate(date) {
      return date.toLocaleDateString('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
      });
    },
    
    // 格式化时长方法
    formatDuration(seconds) {
      console.log('formatDuration 输入:', seconds, '类型:', typeof seconds);
      
      if (seconds == null || seconds === undefined || seconds === '') {
        return '0:00';
      }
      
      // 如果已经是格式化字符串，直接返回
      if (typeof seconds === 'string' && seconds.includes(':')) {
        // 验证格式
        const parts = seconds.split(':');
        if (parts.length === 2) {
          const mins = parseInt(parts[0]) || 0;
          const secs = parseInt(parts[1]) || 0;
          // 确保分钟和秒数合理
          if (mins >= 0 && mins < 60 && secs >= 0 && secs < 60) {
            return seconds;
          }
        }
      }
      
      // 转换为数字
      let secs = Number(seconds);
      
      // 处理异常值
      if (isNaN(secs) || secs < 0) {
        console.warn('时长不是有效数字:', seconds);
        return '0:00';
      }
      
      // 限制最大时长（10分钟 = 600秒）
      if (secs > 3600) { // 超过1小时
        console.warn('时长异常，超过1小时:', secs, '秒');
        secs = secs % 3600; // 取模
      }
      
      if (secs > 600) { // 超过10分钟但小于1小时
        console.warn('时长超过10分钟:', secs, '秒');
        secs = 600; // 限制为10分钟
      }
      
      // 计算分钟和秒
      const mins = Math.floor(secs / 60);
      const remainingSecs = Math.floor(secs % 60);
      
      const result = `${mins}:${remainingSecs.toString().padStart(2, '0')}`;
      console.log('格式化结果:', secs, '秒 ->', result);
      return result;
    },

    async changeCategory(category) {
      this.currentCategory = category;
      this.loadData();
    },

    async playSong(song) {
      // 跳转到播放页面
      this.$router.push({ 
        name: 'Player', 
        params: { id: song.id },
        query: { 
          name: song.name,
          artist: song.artist,
          cover: song.coverUrl,
          audioUrl: song.audioUrl,
          duration: song.duration // 传递秒数
        }
      });
    },

    getCategoryName(category) {
      const names = { 
        hot: '热歌', 
        new: '新歌'
      };
      return names[category] || '未知';
    }
  }
}
</script>

<style scoped>
/* 加载状态样式 */
.loading-container, .error-container {
  text-align: center;
  padding: 100px 20px;
  background: var(--color-bg-secondary);
  border-radius: 10px;
  margin: 20px 0;
  color: var(--color-text-primary);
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

/* 页面基础样式 */
.rank-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 25px 20px;
  min-height: 80vh;
  background-color: var(--color-bg-primary);
  color: var(--color-text-primary);
}

.page-title-container {
  margin-bottom: 30px;
}

.page-title {
  font-size: 28px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin-bottom: 8px;
}

.page-subtitle {
  font-size: 16px;
  color: var(--color-text-secondary);
  font-weight: 400;
}

.rank-categories {
  margin-bottom: 30px;
}

.category-tabs {
  display: flex;
  gap: 15px;
  overflow-x: auto;
  padding: 5px 0;
  scrollbar-width: none;
}

.category-tabs::-webkit-scrollbar {
  display: none;
}

.category-tab {
  padding: 10px 20px;
  border-radius: 20px;
  background: var(--color-bg-tertiary);
  color: var(--color-text-secondary);
  cursor: pointer;
  font-weight: 500;
  transition: all 0.2s ease;
  white-space: nowrap;
  flex-shrink: 0;
}

.category-tab.active {
  background: var(--color-primary);
  color: var(--color-text-light);
}

.category-tab:hover:not(.active) {
  background: var(--color-bg-secondary);
}

.rank-content {
  background: var(--color-bg-secondary);
  border-radius: 10px;
  padding: 20px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
  margin-bottom: 20px;
  color: var(--color-text-primary);
}

.rank-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.rank-item {
  display: flex;
  align-items: center;
  padding: 15px 20px;
  border-radius: 8px;
  background: var(--color-bg-secondary);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
  cursor: pointer;
  transition: all 0.2s ease;
}

.rank-item:hover {
  background: var(--color-bg-tertiary);
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(0, 0, 0, 0.1);
}

.rank-index {
  width: 40px;
  font-weight: 600;
  font-size: 16px;
  text-align: center;
}

.index-number {
  display: inline-block;
  width: 24px;
  height: 24px;
  line-height: 24px;
  border-radius: 50%;
  background: var(--color-bg-tertiary);
  color: var(--color-text-secondary);
}

.index-number.top-three {
  background: var(--color-primary);
  color: var(--color-text-light);
}

.rank-song {
  display: flex;
  align-items: center;
  gap: 15px;
  flex: 1;
}

.song-cover {
  width: 50px;
  height: 50px;
  border-radius: 6px;
  overflow: hidden;
  position: relative;
  flex-shrink: 0;
}

.song-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.new-badge {
  position: absolute;
  top: 4px;
  right: 4px;
  background: var(--color-error);
  color: var(--color-text-light);
  padding: 2px 6px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 600;
}

.rising-badge {
  position: absolute;
  top: 4px;
  right: 4px;
  width: 20px;
  height: 20px;
  background: var(--color-warning);
  color: var(--color-text-light);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
}

.song-info {
  flex: 1;
  min-width: 0;
}

.song-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.song-meta {
  color: var(--color-text-secondary);
  font-size: 13px;
}

.song-artist {
  font-weight: 500;
  margin-right: 8px;
}

.song-tag {
  background: var(--color-primary-light);
  color: var(--color-primary);
  padding: 2px 6px;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 500;
}

.rank-duration {
  width: 80px;
  font-size: 13px;
  color: var(--color-text-secondary);
  text-align: center;
}

.rank-hot {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 120px;
}

.hot-bar {
  flex: 1;
  height: 6px;
  background: var(--color-border);
  border-radius: 3px;
  overflow: hidden;
}

.hot-fill {
  height: 100%;
  background: linear-gradient(to right, var(--color-error), var(--color-warning));
  border-radius: 3px;
  transition: width 0.3s ease;
}

.hot-value {
  font-size: 13px;
  color: var(--color-text-secondary);
  min-width: 35px;
}

.coming-soon {
  text-align: center;
  padding: 50px 20px;
  color: var(--color-text-tertiary);
}

.coming-soon-icon {
  font-size: 60px;
  margin-bottom: 20px;
  color: var(--color-border);
}

.coming-soon-title {
  font-size: 20px;
  margin-bottom: 10px;
  color: var(--color-text-secondary);
}

.coming-soon-desc {
  font-size: 16px;
  max-width: 500px;
  margin: 0 auto 20px;
  color: var(--color-text-tertiary);
}

.rank-stats {
  text-align: center;
  color: var(--color-text-tertiary);
  font-size: 14px;
  padding: 10px;
  background: var(--color-bg-tertiary);
  border-radius: 8px;
}

.rank-stats p {
  margin: 5px 0;
}



@media (max-width: 768px) {
  .category-tabs {
    gap: 10px;
    padding: 3px 0;
  }
  
  .category-tab {
    padding: 8px 15px;
    font-size: 13px;
  }
  
  .rank-item {
    flex-direction: column;
    gap: 10px;
    padding: 15px;
  }
  
  .rank-song {
    width: 100%;
  }
  
  .rank-duration, .rank-hot {
    width: 100%;
    justify-content: space-between;
  }
  
  .rank-hot {
    margin-top: 5px;
  }
  
  .debug-buttons {
    flex-direction: column;
  }
}

@media (max-width: 480px) {
  .page-title {
    font-size: 24px;
  }
  
  .page-subtitle {
    font-size: 14px;
  }
  
  .song-info {
    max-width: calc(100% - 65px);
  }
}
</style>
