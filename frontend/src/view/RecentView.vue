<template>
  <div class="recent-container">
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
      <div class="page-header">
        <div class="title-group">
          <h1 class="page-title">最近播放</h1>
          <p class="page-subtitle">您的音乐收听记录</p>
        </div>
        <div class="stats-container">
          <div class="stat-item">
            <div class="stat-value">{{ recentData.totalSongs || 0 }}</div>
            <div class="stat-label">首歌曲</div>
          </div>
        </div>
      </div>
      
      <!-- 时间筛选 -->
      <div class="filter-section">
        <div class="filter-label">时间范围</div>
        <div class="filter-buttons">
          <button 
            v-for="range in timeRanges" 
            :key="range.value" 
            :class="['filter-btn', { 'active': timeRange === range.value }]"
            @click="changeTimeRange(range.value)"
          >
            {{ range.label }}
          </button>
        </div>
      </div>
      
      <!-- 歌曲列表 -->
      <div class="songs-list">
        <div v-if="filteredSongs.length === 0" class="empty-state">
          <div class="empty-icon">
            <i class="el-icon-music"></i>
          </div>
          <h3 class="empty-title">没有播放记录</h3>
          <p class="empty-desc">去发现一些好听的音乐吧</p>
          <el-button type="primary" @click="goToDiscover">去发现音乐</el-button>
        </div>
        
        <div v-else class="song-cards">
          <div 
            v-for="(song, index) in filteredSongs" 
            :key="song.id" 
            class="song-card"
            :class="{ 'playing': currentPlaying === song.id }"
            @click="playSong(song)"
          >
            <div class="song-header">
              <div class="song-index">{{ index + 1 }}</div>
              <div class="song-play-icon" @click.stop="playSong(song)">
                <i class="el-icon-video-play"></i>
              </div>
            </div>
            <div class="song-content">
              <div class="song-cover">
                <img :src="song.coverUrl || getDefaultCover(song.artist)" :alt="song.name">
              </div>
              <div class="song-details">
                <h3 class="song-name">{{ song.name }}</h3>
                <div class="song-meta">
                  <span class="song-artist">{{ song.artist }}</span>
                  <span class="song-album">· {{ song.album || '未知专辑' }}</span>
                </div>
                <div class="song-tags">
                  <span v-if="song.duration" class="tag duration-tag">{{ formatDuration(song.duration) }}</span>
                  <span v-if="song.liked" class="tag like-tag">喜欢</span>
                </div>

              </div>
            </div>
            <div class="song-time">{{ formatTime(song.playTime) }}</div>
          </div>
        </div>
        
        <!-- 操作按钮 -->
        <div class="action-buttons">
          <el-button type="text" @click="clearHistory" :disabled="filteredSongs.length === 0">清空记录</el-button>
          <el-button type="primary" @click="playAll" icon="el-icon-video-play" :disabled="filteredSongs.length === 0">播放全部</el-button>
        </div>
      </div>
      
      <!-- 播放统计 -->
      <div class="stats-section" v-if="filteredSongs.length > 0">
        <h2 class="stats-title">播放统计</h2>
        <div class="stats-grid">

          <div class="stat-card">
            <div class="stat-icon">
              <i class="el-icon-user"></i>
            </div>
            <div class="stat-content">
              <div class="stat-value">{{ recentData.favoriteArtist || '暂无' }}</div>
              <div class="stat-label">最爱歌手</div>
            </div>
          </div>
          <div class="stat-card">
            <div class="stat-icon">
              <i class="el-icon-time"></i>
            </div>
            <div class="stat-content">
              <div class="stat-value">{{ recentData.mostPlayedSong || '暂无' }}</div>
              <div class="stat-label">播放最多的歌曲</div>
            </div>
          </div>
        </div>
      </div>
      

    </template>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'RecentView',
  data() {
    return {
      loading: true,
      error: null,
      timeRange: 'all',
      currentPlaying: null,
      currentUserId: null,

      recentData: {
        recentSongs: [],
        totalPlayCount: 0,
        totalSongs: 0,
        favoriteArtist: '',
        mostPlayedSong: ''
      },
      timeRanges: [
        { value: 'all', label: '全部' },
        { value: 'today', label: '今天' },
        { value: 'week', label: '本周' },
        { value: 'month', label: '本月' }
      ]
    };
  },
  created() {
    // 在created中获取用户ID并加载数据
    this.getCurrentUserId().then(userId => {
      if (userId) {
        this.currentUserId = userId;
        this.loadData();
      } else {
        this.error = '请先登录查看播放记录';
        this.loading = false;
      }
    }).catch(error => {
      console.error('获取用户ID失败:', error);
      this.error = '获取用户信息失败';
      this.loading = false;
    });
  },
  computed: {
    filteredSongs() {
      if (!this.recentData.recentSongs || this.recentData.recentSongs.length === 0) {
        return [];
      }

      if (this.timeRange === 'all') {
        return this.recentData.recentSongs;
      }

      const now = new Date();
      let filtered = this.recentData.recentSongs;

      if (this.timeRange === 'today') {
        const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
        filtered = filtered.filter(song => {
          const playTime = new Date(song.playTime);
          return playTime >= today;
        });
      } else if (this.timeRange === 'week') {
        const weekAgo = new Date(now.getTime() - 7 * 24 * 60 * 60 * 1000);
        filtered = filtered.filter(song => {
          const playTime = new Date(song.playTime);
          return playTime >= weekAgo;
        });
      } else if (this.timeRange === 'month') {
        const monthAgo = new Date(now.getFullYear(), now.getMonth() - 1, now.getDate());
        filtered = filtered.filter(song => {
          const playTime = new Date(song.playTime);
          return playTime >= monthAgo;
        });
      }

      return filtered.sort((a, b) => new Date(b.playTime) - new Date(a.playTime));
    }
  },
  methods: {
    async getCurrentUserId() {
      console.log('=== 最近播放获取当前用户ID ===');
      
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
        const response = await axios.get('/api/user/current');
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
      

      
      console.log('未获取到用户ID，用户可能未登录');
      return null;
    },

    async loadData() {
      if (!this.currentUserId) {
        this.error = '用户未登录，请先登录';
        this.loading = false;
        return;
      }
      
      this.loading = true;
      this.error = null;
      this.debugInfo = null;
      
      console.log('=== 加载最近播放数据 ===');
      console.log('当前用户ID:', this.currentUserId);
      console.log('当前时间范围:', this.timeRange);
      
      try {
        const response = await axios.get('/api/music/recent', {
          params: {
            userId: this.currentUserId,
            timeRange: this.timeRange
          }
        });

        console.log('最近播放API响应:', response.data);

        if (response.data.success) {
          this.recentData = response.data.data;
          
          // 确保数据格式正确
          if (this.recentData.recentSongs) {
            this.recentData.recentSongs.forEach(song => {
              if (!song.playTime) {
                song.playTime = new Date();
              }
            });
          }
          

          
          console.log('加载成功，歌曲数量:', this.recentData.recentSongs?.length || 0);
        } else {
          this.error = response.data.message || '加载数据失败';
          console.warn('API返回错误:', this.error);
          
          // 如果没有数据，清空数据
          this.recentData = {
            recentSongs: [],
            totalPlayCount: 0,
            totalSongs: 0,
            favoriteArtist: '',
            mostPlayedSong: ''
          };
        }
      } catch (error) {
        console.error('加载最近播放数据失败:', error);
        this.error = '加载数据失败，请检查网络连接';
        
        // 如果没有数据，清空数据
        this.recentData = {
          recentSongs: [],
          totalPlayCount: 0,
          totalSongs: 0,
          favoriteArtist: '',
          mostPlayedSong: ''
        };
      } finally {
        this.loading = false;
      }
    },

    getDefaultCover(text) {
      if (!text) return 'https://picsum.photos/40/40?random=default';
      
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
      }
      
      // 其他使用随机图片
      const hash = Math.abs(text.split('').reduce((acc, char) => char.charCodeAt(0) + acc, 0));
      return `https://picsum.photos/40/40?random=${hash}`;
    },

    formatDuration(seconds) {
      // 检查seconds是否为有效数字
      const duration = Number(seconds);
      if (!duration || isNaN(duration)) return '3:30';
      const minutes = Math.floor(duration / 60);
      const secs = duration % 60;
      return `${minutes}:${secs.toString().padStart(2, '0')}`;
    },

    formatTime(date) {
      if (!date) return '刚刚';
      
      const playTime = new Date(date);
      const now = new Date();
      const diff = now - playTime;
      const days = Math.floor(diff / (1000 * 60 * 60 * 24));
      
      if (days === 0) {
        return '今天 ' + playTime.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
      } else if (days === 1) {
        return '昨天 ' + playTime.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
      } else if (days < 7) {
        return `${days}天前`;
      } else {
        return playTime.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' });
      }
    },

    changeTimeRange(range) {
      this.timeRange = range;
      this.loadData();
    },

    async playSong(song) {
      if (!this.currentUserId) {
        this.$message.warning('请先登录');
        return;
      }
      
      console.log('最近播放页面播放歌曲:', song);
      console.log('当前用户ID:', this.currentUserId);
      
      try {
        // 记录播放
        await axios.post('/api/music/play', null, {
          params: {
            userId: this.currentUserId,
            songId: song.id
          }
        });

        this.currentPlaying = song.id;
        
        // 更新本地播放次数
        if (song.playCount !== undefined) {
          song.playCount = (song.playCount || 0) + 1;
        }
        
        this.$message.success(`正在播放: ${song.name} - ${song.artist}`);
        
        // 跳转到播放页面
        this.$router.push({ 
          name: 'Player', 
          params: { id: song.id },
          query: { 
            name: song.name,
            artist: song.artist,
            cover: song.coverUrl,
            audioUrl: song.audioUrl
          }
        });
      } catch (error) {
        console.error('播放记录失败:', error);
        this.$message.success(`正在播放: ${song.name} - ${song.artist}`);
      }
    },

    playAll() {
      if (this.filteredSongs.length > 0) {
        this.playSong(this.filteredSongs[0]);
      }
    },

    clearHistory() {
      if (!this.currentUserId) {
        this.$message.warning('请先登录');
        return;
      }
      
      this.$confirm('确定要清空播放记录吗？', '提示', { 
        type: 'warning',
        confirmButtonText: '确定',
        cancelButtonText: '取消'
      }).then(() => {
        // 清空本地数据
        this.recentData.recentSongs = [];
        this.recentData.totalPlayCount = 0;
        this.recentData.totalSongs = 0;
        this.$message.success('本地播放记录已清空');
      }).catch(() => {
        // 取消操作
      });
    },

    goToDiscover() {
      this.$router.push('/');
    },
    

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
.recent-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 25px 20px;
  min-height: 80vh;
  background-color: var(--color-bg-primary);
  color: var(--color-text-primary);
}

.page-header {
  margin-bottom: 25px;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.title-group {
  flex: 1;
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

.stats-container {
  display: flex;
  gap: 20px;
}

.stat-item {
  background: var(--color-bg-secondary);
  border-radius: 10px;
  padding: 15px 20px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
  text-align: center;
  transition: all 0.3s ease;
}

.stat-value {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-primary);
  margin-bottom: 5px;
}

.stat-label {
  font-size: 14px;
  color: var(--color-text-secondary);
}

.filter-section {
  margin-bottom: 25px;
}

.filter-label {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-bottom: 8px;
  font-weight: 500;
}

.filter-buttons {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.filter-btn {
  padding: 8px 16px;
  border: 1px solid var(--color-border);
  border-radius: 20px;
  background: var(--color-bg-secondary);
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: all 0.2s ease;
  font-size: 13px;
}

.filter-btn.active {
  background: var(--color-primary);
  color: var(--color-text-light);
  border-color: var(--color-primary);
}

.filter-btn:hover:not(.active) {
  background: var(--color-bg-tertiary);
}

.songs-list {
  margin-bottom: 35px;
}

.empty-state {
  text-align: center;
  padding: 40px 20px;
  border-radius: 10px;
  background: var(--color-bg-secondary);
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
  color: var(--color-text-primary);
}

.empty-icon {
  font-size: 48px;
  color: var(--color-primary);
  margin-bottom: 20px;
}

.empty-title {
  font-size: 20px;
  color: var(--color-text-primary);
  margin-bottom: 10px;
}

.empty-desc {
  color: var(--color-text-secondary);
  margin-bottom: 20px;
  font-size: 14px;
}

.song-cards {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.song-card {
  display: flex;
  background: var(--color-bg-secondary);
  border-radius: 10px;
  padding: 15px 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  transition: all 0.3s ease;
  cursor: pointer;
  border-left: 4px solid var(--color-border);
  color: var(--color-text-primary);
}

.song-card.playing {
  border-left: 4px solid var(--color-primary);
  background: var(--color-primary-light);
}

.song-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.song-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 40px;
}

.song-index {
  font-weight: 600;
  color: var(--color-text-secondary);
  font-size: 14px;
}

.song-play-icon {
  font-size: 18px;
  color: var(--color-primary);
  opacity: 0;
  transition: opacity 0.2s;
}

.song-card:hover .song-play-icon {
  opacity: 1;
}

.song-content {
  display: flex;
  flex: 1;
  gap: 15px;
  align-items: center;
}

.song-cover {
  width: 50px;
  height: 50px;
  border-radius: 6px;
  overflow: hidden;
  flex-shrink: 0;
}

.song-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.song-details {
  flex: 1;
}

.song-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.song-meta {
  color: var(--color-text-secondary);
  font-size: 13px;
  margin-bottom: 5px;
}

.song-artist {
  font-weight: 500;
  color: var(--color-text-primary);
}

.song-album {
  color: var(--color-text-tertiary);
  margin-left: 4px;
}

.song-tags {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
}

.tag {
  padding: 2px 6px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 500;
  color: white;
}

.duration-tag {
  background: var(--color-primary);
}

.like-tag {
  background: var(--color-error);
}

.song-play-count {
  color: var(--color-text-secondary);
  font-size: 13px;
}

.song-time {
  color: var(--color-text-tertiary);
  font-size: 13px;
  min-width: 120px;
  text-align: right;
}

.action-buttons {
  display: flex;
  justify-content: flex-end;
  gap: 15px;
  margin-top: 20px;
}

.stats-section {
  margin-top: 40px;
}

.stats-title {
  font-size: 22px;
  color: var(--color-text-primary);
  margin-bottom: 25px;
  font-weight: 700;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 20px;
}

.stat-card {
  background: var(--color-bg-secondary);
  border-radius: 10px;
  padding: 20px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
  display: flex;
  align-items: center;
  gap: 15px;
  color: var(--color-text-primary);
}

.stat-icon {
  width: 50px;
  height: 50px;
  background: linear-gradient(135deg, var(--color-primary), var(--color-primary-dark));
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-light);
  font-size: 20px;
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin-bottom: 5px;
}

.stat-label {
  font-size: 14px;
  color: var(--color-text-secondary);
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    gap: 15px;
  }
  
  .stats-container {
    width: 100%;
    justify-content: space-between;
  }
  
  .stat-item {
    flex: 1;
  }
  
  .filter-buttons {
    gap: 5px;
  }
  
  .filter-btn {
    padding: 6px 12px;
    font-size: 12px;
  }
  
  .song-card {
    flex-direction: column;
    gap: 10px;
  }
  
  .song-content {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .song-time {
    text-align: left;
    margin-top: 10px;
    min-width: auto;
  }
  
  .stats-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 480px) {
  .stats-container {
    flex-direction: column;
    gap: 10px;
  }
  
  .song-header {
    width: 100%;
    justify-content: space-between;
    margin-bottom: 10px;
  }
}
</style>