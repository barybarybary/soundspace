<template>
  <div class="mini-player-container">
    <!-- 底部触发区域 -->
    <div 
      class="player-trigger" 
      v-show="!isPlayerVisible && hasSong && !isAdminOrMerchantPage"
      @click="showPlayer"
    >
      <div class="trigger-content">
        <i class="el-icon-arrow-up"></i>
      </div>
    </div>
    
    <!-- 迷你播放器 -->
    <div 
      class="mini-player" 
      v-show="isPlayerVisible && hasSong && !isPlayerPage && !isAdminOrMerchantPage" 
      :style="{ left: playerLeft + 'px', right: '0' }"
      @mouseenter="keepPlayerVisible = true"
      @mouseleave="keepPlayerVisible = false"
    >
      <!-- 专辑封面 - 添加点击事件 -->
      <div class="album-cover" @click="goToFullPlayer">
        <img v-if="currentSong && currentSong.cover" :src="currentSong.cover" alt="专辑封面">
        <div v-else class="no-cover">
          <i class="el-icon-music"></i>
        </div>
      </div>

      <!-- 歌曲信息 - 添加点击事件 -->
      <div class="song-info" @click="goToFullPlayer" style="cursor: pointer;">
        <h4 class="song-title">{{ currentSong ? currentSong.name : '' }}</h4>
        <p class="song-artist">{{ currentSong ? currentSong.artist : '' }}</p>
      </div>

      <!-- 播放控制按钮 -->
      <div class="player-controls">
        <button class="control-btn" @click="prevSong">
          <i class="el-icon-arrow-left"></i>
        </button>
        <button class="control-btn primary" @click="togglePlay">
          <i class="el-icon-video-play" v-if="!isPlaying"></i>
          <i class="el-icon-video-pause" v-if="isPlaying"></i>
        </button>
        <button class="control-btn" @click="nextSong">
          <i class="el-icon-arrow-right"></i>
        </button>
      </div>

      <!-- 爱心按钮 -->
      <button class="like-btn" @click="toggleLike" :class="{ liked: isLiked }">
        <img src="../image/heart.png" class="like-icon" :class="{ liked: isLiked }" alt="喜欢">
      </button>

      <!-- 分享按钮 -->
      <button class="share-btn" @click="shareSong" title="分享歌曲">
        <i class="el-icon-share"></i>
      </button>

      <!-- 播放进度 -->
      <div class="progress-section">
        <span class="current-time">{{ formatTime(currentTime) }}</span>
        <div class="progress-bar" @click="updateProgress($event)">
          <div class="progress-filled" :style="{ width: progressPercent + '%' }"></div>
          <div class="progress-handle" :style="{ left: progressPercent + '%' }"></div>
        </div>
        <span class="total-time">{{ formatTime(totalTime) }}</span>
      </div>

      <!-- 播放模式 -->
      <button class="mode-btn" @click="togglePlayMode">
        <img v-if="playMode === 'sequence'" src="../image/play-order.png" class="mode-icon" alt="顺序播放">
        <img v-else-if="playMode === 'random'" src="../image/shuffle.png" class="mode-icon" alt="随机播放">
        <img v-else src="../image/repeat-one.png" class="mode-icon" alt="单曲循环">
      </button>

      <!-- 最近播放按钮 -->
      <button class="recent-btn" @click="goToRecent" title="最近播放">
        <i class="el-icon-time"></i>
      </button>
      
      <!-- 音量控制 -->
      <div class="volume-control">
        <button class="volume-btn" @click="toggleMute">
          <img v-if="!isMuted && volume > 50" src="../image/voice.png" class="volume-icon" alt="音量">
          <img v-else-if="!isMuted && volume > 0" src="../image/voice.png" class="volume-icon" alt="音量">
          <img v-else src="../image/voice.png" class="volume-icon muted-icon" alt="静音">
        </button>
        <div class="volume-slider" @click="updateVolume($event)">
          <div class="volume-filled" :style="{ width: volume + '%' }"></div>
        </div>
      </div>
      
      <!-- 隐藏按钮 -->
      <button class="hide-btn" @click="hidePlayer">
        <i class="el-icon-arrow-down"></i>
      </button>

      <!-- 可选：添加一个专门的完整播放器按钮 -->
      <button class="full-player-btn" @click="goToFullPlayer" title="打开完整播放器">
        <i class="el-icon-full-screen"></i>
      </button>
    </div>
  </div>
</template>

<script>
export default {
  name: 'MiniPlayer',
  computed: {
    currentSong() {
      return this.$store.state.currentSong;
    },
    isPlaying() {
      return this.$store.state.isPlaying;
    },
    hasSong() {
      return !!this.currentSong;
    },
    currentTime() {
      return this.$store.state.currentTime;
    },
    totalTime() {
      return this.$store.state.totalTime || (this.currentSong ? this.currentSong.totalTime : 0);
    },
    progressPercent() {
      if (!this.currentSong || !this.totalTime) return 0;
      return Math.min((this.currentTime / this.totalTime) * 100, 100);
    },
    playerLeft() {
      // 根据侧边栏状态动态调整左边距
      const sidebarWidth = this.$store.state.sidebarExpanded ? 240 : 64;
      return sidebarWidth;
    },
    isPlayerPage() {
      // 检查当前是否在完整播放器页面
      return this.$route.path.startsWith('/player');
    },
    // 检查当前是否在管理或商家页面
    isAdminOrMerchantPage() {
      return this.$route.path.startsWith('/admin') || this.$route.path.startsWith('/merchant');
    },
    // 从Vuex获取播放模式
    playMode() {
      return this.$store.state.playMode;
    },
    // 从Vuex获取播放列表
    playlist() {
      return this.$store.state.playlist;
    }
  },
  data() {
    // 从localStorage加载保存的设置
    const savedSettings = JSON.parse(localStorage.getItem('miniPlayerSettings') || '{}');
    
    return {
      isLiked: false,
      progressInterval: null,
      volume: savedSettings.volume || 80,
      isMuted: savedSettings.isMuted || false,
      isPlayerVisible: savedSettings.isPlayerVisible || false,
      keepPlayerVisible: false,
      autoHideTimer: null,
      routeWatcher: null
    };
  },
  created() {
    // 如果没有当前歌曲，设置一个默认歌曲
    if (!this.currentSong) {
      const defaultSong = {
        id: 1,
        name: '7 rings (Remix)',
        artist: 'Ariana Grande',
        album: '7 rings (Remix)',
        cover: 'https://picsum.photos/300/300?random=20',
        audioSrc: '', // 实际项目中需要添加音频源
        totalTime: 215
      };
      this.$store.commit('setCurrentSong', defaultSong);
      
      // 设置默认播放列表
      const defaultPlaylist = [
        {
          id: 1,
          name: '7 rings (Remix)',
          artist: 'Ariana Grande',
          album: '7 rings (Remix)',
          cover: 'https://picsum.photos/300/300?random=20',
          duration: '3:35',
          isCurrent: true,
          audioUrl: defaultSong.audioSrc
        },
        {
          id: 2,
          name: 'thank u, next',
          artist: 'Ariana Grande',
          album: 'thank u, next',
          cover: 'https://picsum.photos/300/300?random=21',
          duration: '3:27',
          isCurrent: false,
          audioUrl: 'https://example.com/audio2.mp3'
        },
        {
          id: 3,
          name: 'break up with your girlfriend, i\'m bored',
          artist: 'Ariana Grande',
          album: 'thank u, next',
          cover: 'https://picsum.photos/300/300?random=22',
          duration: '3:19',
          isCurrent: false,
          audioUrl: 'https://example.com/audio3.mp3'
        }
      ];
      this.$store.commit('setPlaylist', defaultPlaylist);
    }
    
    // 新增：获取当前歌曲的喜欢状态
    this.fetchLikeStatus();
  },
  watch: {
    currentSong: {
      handler(newSong) {
        if (newSong) {
          this.fetchLikeStatus();
        }
      },
      immediate: true   // 立即执行一次
    }
  },
  mounted() {
    this.restorePlayerState();
    // 初始化喜欢状态
    this.fetchLikeStatus();
    
    // 监听路由变化，确保播放器状态正确更新
    this.routeWatcher = this.$watch(
      () => this.$route.path,
      () => {
        // 路由变化时保持播放器状态
        if (this.isPlaying && this.hasSong) {
          this.showPlayer();
        }
      }
    );
    
    // 监听播放状态变化，自动显示播放器
    this.$watch(
      () => this.isPlaying,
      (newValue) => {
        if (newValue && this.hasSong) {
          this.showPlayer();
        }
      }
    );
    
    // 监听歌曲变化，自动显示播放器和更新喜欢状态
    this.$watch(
      () => this.currentSong,
      (newValue) => {
        if (newValue) {
          this.showPlayer();
          this.fetchLikeStatus();
        }
      }
    );

    // 监听路由变化，当离开播放器页面时显示迷你播放器
    this.$watch(
      () => this.$route.path,
      (newPath) => {
        // 如果从播放器页面跳转到其他页面，且当前正在播放，显示迷你播放器
        if (!newPath.startsWith('/player') && this.isPlaying && this.hasSong) {
          this.showPlayer();
        }
      }
    );
  },
  methods: {
    togglePlay() {
      const { isPlaying, audio } = this.$store.state;
      if (isPlaying) {
        audio && audio.pause();
        this.$store.commit('setIsPlaying', false);
        this.clearProgressUpdate();
      } else {
        if (!audio) {
          // 如果没有audio实例，确保有正确的音频源属性
          const songToPlay = {
            ...this.currentSong,
            audioSrc: this.currentSong.audioSrc || this.currentSong.audioUrl
          };
          // 使用Vuex action创建并播放
          this.$store.dispatch('playSong', songToPlay);
        } else {
          audio.play();
          this.$store.commit('setIsPlaying', true);
        }
        this.startProgressUpdate();
        this.showPlayer();
      }
    },
    prevSong() {
      if (this.playlist.length === 0) return;
      this.$store.dispatch('prevSong');
    },
    nextSong() {
      if (this.playlist.length === 0) return;
      this.$store.dispatch('nextSong');
    },
    // 从播放列表中播放歌曲
    playSongFromList(song) {
      // 更新播放列表中当前播放的歌曲
      const updatedPlaylist = this.playlist.map(s => ({
        ...s,
        isCurrent: s.id === song.id
      }));
      this.$store.commit('setPlaylist', updatedPlaylist);
      
      // 切换到新歌曲
      this.switchToNewSong(song);
    },
    // 切换到新歌曲
    switchToNewSong(song) {
      // 使用Vuex action来播放歌曲
      this.$store.dispatch('playSong', {
        ...song,
        audioSrc: song.audioUrl || song.audioSrc
      });
      
      // 开始进度更新
      this.startProgressUpdate();
      this.showPlayer();
    },
    async toggleLike() {
      if (!this.currentSong) {
        this.$message.warning('没有正在播放的歌曲');
        return;
      }
      
      // 获取当前用户ID
      const userData = localStorage.getItem('user');
      let currentUserId = null;
      if (userData) {
        try {
          const user = JSON.parse(userData);
          currentUserId = user.id || user.userId;
        } catch (e) {
          console.error('解析用户数据失败:', e);
        }
      }
      
      if (!currentUserId) {
        this.$message.warning('请先登录');
        return;
      }
      
      const newLikedState = !this.isLiked;
      
      try {
        // ✅ 修改点：使用 query 参数传递 userId 和 songId，并添加 /api 前缀
        const response = await this.$axios.post(`/api/music/like`, null, {
          params: {
            userId: currentUserId,
            songId: this.currentSong.id
          }
        });
        
        if (response.data.success) {
          this.isLiked = newLikedState;
          this.updateLocalLikedSongs();
          this.$message[newLikedState ? 'success' : 'info'](
            newLikedState ? `已收藏 ${this.currentSong.name}` : `已取消收藏 ${this.currentSong.name}`
          );
        } else {
          this.$message.error('操作失败: ' + response.data.message);
        }
      } catch (error) {
        console.error('点赞操作失败:', error);
        // 降级处理：仍更新本地状态
        this.isLiked = newLikedState;
        this.updateLocalLikedSongs();
        this.$message[newLikedState ? 'success' : 'info'](
          newLikedState ? `已收藏 ${this.currentSong.name}` : `已取消收藏 ${this.currentSong.name}`
        );
      }
    },
    
    // 添加 fetchLikeStatus 方法（初始化喜欢状态）
    async fetchLikeStatus() {
      if (!this.currentSong?.id) return;
      
      // 获取当前用户ID
      const userData = localStorage.getItem('user');
      let currentUserId = null;
      if (userData) {
        try {
          const user = JSON.parse(userData);
          currentUserId = user.id || user.userId;
        } catch (e) {
          console.error('解析用户数据失败:', e);
        }
      }
      
      if (!currentUserId) {
        this.isLiked = false;
        return;
      }
      
      try {
        // 调用后端获取用户喜欢的歌曲列表
        const response = await this.$axios.get(`/api/music/liked`, {
          params: { userId: currentUserId }
        });
        if (response.data.success) {
          const likedSongIds = response.data.data.map(song => song.id);
          this.isLiked = likedSongIds.includes(this.currentSong.id);
        } else {
          this.isLiked = false;
        }
      } catch (error) {
        console.error('获取喜欢状态失败:', error);
        // 降级：从本地存储读取
        const savedLikedSongs = localStorage.getItem('likedSongs');
        if (savedLikedSongs) {
          try {
            const likedSongs = JSON.parse(savedLikedSongs);
            this.isLiked = likedSongs.some(song => song.id === this.currentSong.id);
          } catch (e) {
            // 解析失败时保持默认值 false
          }
        }
      }
    },
    
    // 更新本地存储中的喜欢歌曲列表
    updateLocalLikedSongs() {
      if (!this.currentSong) return;
      
      const savedLikedSongs = localStorage.getItem('likedSongs') || '[]';
      let likedSongs;
      
      try {
        likedSongs = JSON.parse(savedLikedSongs);
      } catch (e) {
        likedSongs = [];
      }
      
      if (this.isLiked) {
        // 收藏：添加到本地存储
        if (!likedSongs.some(item => item.id === this.currentSong.id)) {
          likedSongs.push({
            ...this.currentSong,
            isLiked: true
          });
        }
      } else {
        // 取消收藏：从本地存储移除
        likedSongs = likedSongs.filter(item => item.id !== this.currentSong.id);
      }
      
      // 保存回本地存储
      localStorage.setItem('likedSongs', JSON.stringify(likedSongs));
    },
    expandPlayer() {
      // 跳转到完整播放器页面
      this.$router.push(`/player?id=${this.currentSong.id}`);
    },
    togglePlayMode() {
      // 切换播放模式
      const modes = ['sequence', 'random', 'loop'];
      const currentIndex = modes.indexOf(this.playMode);
      const newMode = modes[(currentIndex + 1) % modes.length];
      
      // 更新Vuex中的播放模式
      this.$store.commit('setPlayMode', newMode);
      
      // 显示切换提示
      let modeText = '顺序播放';
      if (newMode === 'random') modeText = '随机播放';
      else if (newMode === 'loop') modeText = '单曲循环';
      
      this.$message.info(`已切换到${modeText}`);
      
      // 保存设置
      this.saveSettings();
    },
    toggleMute() {
      this.isMuted = !this.isMuted;
      if (this.$store.state.audio) {
        this.$store.state.audio.muted = this.isMuted;
      }
      this.saveSettings();
    },
    
    goToRecent() {
      this.$router.push('/recent');
    },
    
    // 跳转到完整播放器页面 - 修改为使用Vuex状态共享
    goToFullPlayer() {
      if (this.currentSong) {
        console.log('跳转到完整播放器，当前歌曲:', this.currentSong);
        
        // 确保当前歌曲信息是最新的
        const songToPlay = {
          ...this.currentSong,
          // 确保有音频URL
          audioUrl: this.currentSong.audioSrc || this.currentSong.audioUrl || '',
          totalTime: this.totalTime || 0,
          currentTime: this.currentTime || 0
        };
        
        // 更新Vuex状态，确保完整播放器能获取到正确的数据
        this.$store.commit('setCurrentSong', songToPlay);
        this.$store.commit('setCurrentTime', this.currentTime || 0);
        this.$store.commit('setTotalTime', this.totalTime || 0);
        
        console.log('Vuex状态已更新，准备跳转到完整播放器');
        
        // 跳转到正确的播放器路由，包含歌曲ID
        const playerRoute = `/player/${this.currentSong.id}`;
        this.$router.push(playerRoute).then(() => {
          console.log('成功跳转到完整播放器页面:', playerRoute);
        }).catch(err => {
          console.error('路由跳转失败:', err);
          // 备用方案：使用window.location
          window.location.href = `${window.location.origin}/player/${this.currentSong.id}`;
        });
        
        // 隐藏迷你播放器
        this.hidePlayer();
      } else {
        // 如果没有当前歌曲，直接跳转到播放器页面
        this.$router.push('/player');
      }
    },
    
    updateVolume(event) {
      const slider = event.currentTarget;
      const rect = slider.getBoundingClientRect();
      const clickX = event.clientX - rect.left;
      const width = rect.width;
      let newVolume = (clickX / width) * 100;
      newVolume = Math.max(0, Math.min(100, newVolume));
      
      this.volume = newVolume;
      this.isMuted = newVolume === 0;
      
      if (this.$store.state.audio) {
        this.$store.state.audio.volume = newVolume / 100;
        this.$store.state.audio.muted = this.isMuted;
      }
      this.saveSettings();
    },
    updateProgress(event) {
      const progressBar = event.currentTarget;
      const rect = progressBar.getBoundingClientRect();
      const clickX = event.clientX - rect.left;
      const width = rect.width;
      const percent = clickX / width;
      
      if (this.$store.state.audio) {
        const newTime = percent * this.currentSong.totalTime;
        this.$store.state.audio.currentTime = newTime;
        this.$store.commit('setCurrentTime', newTime);
      }
    },
    startProgressUpdate() {
      this.progressInterval = setInterval(() => {
        if (this.$store.state.audio) {
          this.$store.commit('setCurrentTime', this.$store.state.audio.currentTime);
        }
      }, 1000);
    },
    clearProgressUpdate() {
      if (this.progressInterval) {
        clearInterval(this.progressInterval);
        this.progressInterval = null;
      }
    },
    formatTime(seconds) {
      const mins = Math.floor(seconds / 60);
      const secs = Math.floor(seconds % 60);
      return `${mins}:${secs < 10 ? '0' : ''}${secs}`;
    },
    showPlayer() {
      this.isPlayerVisible = true;
      this.keepPlayerVisible = true;
      
      // 清除之前的自动隐藏计时器
      if (this.autoHideTimer) {
        clearTimeout(this.autoHideTimer);
      }
      
      // 保存播放器显示状态
      this.saveSettings();
      
      // 移除自动隐藏逻辑，改为完全手动控制
      // 播放器将一直保持显示，直到用户手动隐藏
    },
    hidePlayer() {
      this.isPlayerVisible = false;
      this.keepPlayerVisible = false;
      this.saveSettings();
    },
    
    // 保存播放器设置到localStorage
    saveSettings() {
      const settings = {
        volume: this.volume,
        isMuted: this.isMuted,
        isPlayerVisible: this.isPlayerVisible
      };
      localStorage.setItem('miniPlayerSettings', JSON.stringify(settings));
    },
    
    // 分享歌曲
    shareSong() {
      if (!this.currentSong || !this.currentSong.id) {
        this.$message.warning('当前没有可分享的歌曲');
        return;
      }
      
      const song = this.currentSong;
      const shareUrl = `${window.location.origin}/song/${song.id}`;
      const shareText = `我正在听${song.name} - ${song.artist}，快来一起听听吧！${shareUrl}`;
      
      // 尝试使用Clipboard API复制分享内容
      if (navigator.clipboard && window.isSecureContext) {
        navigator.clipboard.writeText(shareText).then(() => {
          this.$message.success('分享链接已复制到剪贴板');
        }).catch(err => {
          console.error('复制失败:', err);
          this.fallbackCopyTextToClipboard(shareText);
        });
      } else {
        // 备用复制方法
        this.fallbackCopyTextToClipboard(shareText);
      }
    },
    
    // 备用复制方法
    fallbackCopyTextToClipboard(text) {
      const textArea = document.createElement('textarea');
      textArea.value = text;
      
      // 设置文本区域的样式以隐藏它
      textArea.style.position = 'fixed';
      textArea.style.opacity = '0';
      textArea.style.left = '-999999px';
      textArea.style.top = '-999999px';
      
      document.body.appendChild(textArea);
      textArea.focus();
      textArea.select();
      
      try {
        const successful = document.execCommand('copy');
        if (successful) {
          this.$message.success('分享链接已复制到剪贴板');
        } else {
          this.$message.warning('复制失败，请手动复制分享链接');
        }
      } catch (err) {
        console.error('复制失败:', err);
        this.$message.warning('复制失败，请手动复制分享链接');
      } finally {
        document.body.removeChild(textArea);
      }
    },
    
    // 恢复播放器状态
    restorePlayerState() {
      // 获取保存的播放状态
      const savedState = JSON.parse(localStorage.getItem('musicPlayerState') || '{}');
      
      // 如果有保存的状态
      if (savedState) {
        // 恢复播放列表
        if (savedState.playlist && savedState.playlist.length > 0) {
          this.$store.commit('setPlaylist', savedState.playlist);
        }
        
        // 恢复当前歌曲（如果没有的话）
        if (savedState.currentSong) {
          this.$store.commit('setCurrentSong', savedState.currentSong);
        }
        
        // 恢复播放模式
        if (savedState.playMode) {
          this.$store.commit('setPlayMode', savedState.playMode);
        }
        
        // 恢复音量设置
        if (savedState.volume !== undefined) {
          this.volume = savedState.volume;
          this.$store.commit('setVolume', savedState.volume);
        }
        if (savedState.isMuted !== undefined) {
          this.isMuted = savedState.isMuted;
          this.$store.commit('setIsMuted', savedState.isMuted);
        }
        
        // 如果有当前歌曲且之前正在播放
        if (this.currentSong && savedState.isPlaying) {
          // 检查是否已经有音频实例
          if (!this.$store.state.audio) {
            // 如果没有音频实例，重新创建并播放
            this.$store.dispatch('playSong', {
              ...this.currentSong,
              audioSrc: this.currentSong.audioUrl || this.currentSong.audioSrc
            }).then(() => {
              // 设置恢复的当前时间
              if (this.$store.state.audio && savedState.currentTime) {
                this.$store.state.audio.currentTime = savedState.currentTime;
                this.$store.commit('setCurrentTime', savedState.currentTime);
              }
            }).catch(error => {
              console.log('自动恢复播放失败:', error);
              // 如果恢复播放失败，保持暂停状态
              this.$store.commit('setIsPlaying', false);
            });
          } else {
            // 如果已有音频实例，直接设置当前时间并尝试播放
            this.$store.state.audio.currentTime = savedState.currentTime;
            this.$store.commit('setCurrentTime', savedState.currentTime);
            
            // 尝试恢复播放，处理浏览器自动播放策略
            this.$store.state.audio.play().then(() => {
              this.$store.commit('setIsPlaying', true);
              this.startProgressUpdate();
            }).catch(error => {
              console.log('自动恢复播放失败:', error);
              // 如果恢复播放失败，保持暂停状态
              this.$store.commit('setIsPlaying', false);
            });
          }
        }
        
        // 恢复音量设置
        if (this.$store.state.audio) {
          this.$store.state.audio.volume = this.volume / 100;
          this.$store.state.audio.muted = this.isMuted;
        }
        
        // 显示播放器
        this.showPlayer();
      }
    }
  },
  beforeDestroy() {
    this.clearProgressUpdate();
    // 清理路由监听器
    if (this.routeWatcher) {
      this.routeWatcher();
    }
    
    // 清理自动隐藏计时器
    if (this.autoHideTimer) {
      clearTimeout(this.autoHideTimer);
    }
  }
};
</script>

<style scoped>
.mini-player-container {
  position: relative;
}

/* 底部触发区域 */
.player-trigger {
  position: fixed;
  bottom: 0;
  left: 64px; /* 默认侧边栏收缩时的宽度 */
  right: 0;
  height: 30px;
  z-index: 998;
  background: var(--color-background-player);
  backdrop-filter: blur(10px);
  border-top: 1px solid var(--color-border);
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  align-items: center;
  justify-content: center;
}

.player-trigger:hover {
  background: var(--color-background-hover);
}

.trigger-content {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--color-text-secondary);
  font-size: 12px;
}

.trigger-content i {
  font-size: 14px;
}

/* 当侧边栏展开时调整触发区域位置 */
.sidebar-expanded ~ .main-content .player-trigger {
  left: 240px;
}

.mini-player {
  position: fixed;
  bottom: 0;
  left: 64px; /* 默认侧边栏收缩时的宽度 */
  right: 0;
  height: 64px;
  background: var(--color-background-player);
  backdrop-filter: blur(10px);
  box-shadow: 0 -2px 10px var(--color-shadow-primary);
  display: flex;
  align-items: center;
  padding: 0 20px;
  z-index: 999;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  transform: translateY(0);
}

/* 隐藏按钮 */
.hide-btn {
  background: none;
  border: none;
  color: var(--color-text-secondary);
  font-size: 16px;
  cursor: pointer;
  padding: 8px;
  margin-left: 10px;
  transition: all 0.3s ease;
  border-radius: 4px;
}

.hide-btn:hover {
  background-color: var(--color-background-hover);
  color: var(--color-text-primary);
}

/* 专辑封面 - 添加悬停效果 */
.album-cover {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  overflow: hidden;
  margin-right: 12px;
  transition: all 0.3s ease;
  position: relative;
  flex-shrink: 0;
  cursor: pointer;
}

.album-cover:hover {
  transform: scale(1.05);
  box-shadow: 0 4px 8px rgba(0, 0, 0, 0.2);
}

.album-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.album-cover:hover img {
  transform: scale(1.1);
}

.no-cover {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 18px;
}

/* 歌曲信息 */
.song-info {
  flex: 0 0 auto;
  width: 180px;
  margin-right: 20px;
  overflow: hidden;
  cursor: pointer;
}

.song-title {
  margin: 0 0 2px 0;
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.2s ease;
}

.song-info:hover .song-title {
  color: var(--color-primary);
}

.song-artist {
  margin: 0;
  font-size: 12px;
  color: var(--color-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.2s ease;
}

.song-info:hover .song-artist {
  color: var(--color-primary-hover);
}

/* 播放控制部分 */
.player-controls {
  display: flex;
  align-items: center;
  margin-right: 15px;
}

.control-btn {
  background: none;
  border: none;
  color: var(--color-text-secondary);
  font-size: 18px;
  cursor: pointer;
  padding: 8px;
  margin: 0 4px;
  transition: all 0.3s ease;
}

.control-btn:hover {
  transform: scale(1.1);
  color: var(--color-text-primary);
}

.control-btn.primary {
  width: 36px;
  height: 36px;
  background: var(--color-primary);
  color: var(--color-text-on-primary);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
}

.control-btn.primary:hover {
  background: var(--color-primary-hover);
  transform: scale(1.05);
}

/* 爱心按钮 */
.like-btn {
  background: none;
  border: none;
  cursor: pointer;
  padding: 8px;
  margin-right: 15px;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

/* 分享按钮 */
.share-btn {
  background: none;
  border: none;
  cursor: pointer;
  padding: 8px;
  margin-right: 15px;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-secondary);
  font-size: 16px;
}

.share-btn:hover {
  color: var(--color-text-primary);
  transform: scale(1.1);
}

.like-btn:hover .like-icon {
  transform: scale(1.1);
}

.like-icon {
  width: 20px;
  height: 20px;
  filter: grayscale(100%) drop-shadow(0 0 2px rgba(0, 0, 0, 0.3));
  opacity: 0.8;
  transition: all 0.3s ease;
}

.like-icon.liked {
  opacity: 1;
  filter: drop-shadow(0 0 3px rgba(255, 0, 0, 0.7)) brightness(0) saturate(100%) invert(27%) sepia(100%) saturate(7403%) hue-rotate(350deg);
}

/* 确保按钮容器不干扰填充效果 */
.like-btn.liked {
  background: none;
}

/* 播放进度 */
.progress-section {
  flex: 1;
  display: flex;
  align-items: center;
  margin-right: 15px;
}

.current-time,
.total-time {
  font-size: 11px;
  color: var(--color-text-secondary);
  min-width: 35px;
  flex-shrink: 0;
}

.total-time {
  text-align: right;
}

.progress-bar {
  flex: 1;
  height: 6px;
  background: #333333;
  border-radius: 3px;
  margin: 0 8px;
  cursor: pointer;
  position: relative;
  transition: height 0.3s ease;
  overflow: visible;
}

.progress-bar:hover {
  height: 8px;
}

.progress-filled {
  height: 100%;
  background: var(--color-primary);
  border-radius: 3px;
  position: absolute;
  top: 0;
  left: 0;
  box-shadow: 0 0 6px rgba(108, 92, 231, 0.8);
  transition: width 0.2s linear;
}

.progress-handle {
  width: 12px;
  height: 12px;
  background: var(--color-primary);
  border-radius: 50%;
  position: absolute;
  top: 50%;
  transform: translate(-50%, -50%);
  opacity: 1;
  transition: transform 0.1s ease;
}

/* 播放模式 */
.mode-btn {
  background: none;
  border: none;
  cursor: pointer;
  padding: 8px;
  margin-right: 15px;
  transition: transform 0.3s ease;
}

.mode-btn:hover {
  transform: scale(1.1);
}

.mode-icon {
  width: 18px;
  height: 18px;
  filter: invert(0.4) brightness(0.8);
}

/* 音量控制 */
.volume-control {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.volume-btn {
  background: none;
  border: none;
  cursor: pointer;
  padding: 8px;
  margin-right: 6px;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: center;
}

.volume-btn:hover .volume-icon {
  opacity: 1;
}

.volume-icon {
  width: 18px;
  height: 18px;
  opacity: 1;
  transition: all 0.3s ease;
  filter: invert(0.4) brightness(0.8);
}

.muted-icon {
  filter: grayscale(100%) invert(1);
  opacity: 0.5;
}

.volume-slider {
  width: 60px;
  height: 3px;
  background: #333333;
  border-radius: 2px;
  cursor: pointer;
  position: relative;
  transition: height 0.3s ease;
}

.volume-slider:hover {
  height: 4px;
}

.volume-filled {
  height: 100%;
  background: var(--color-primary);
  border-radius: 2px;
  box-shadow: 0 0 4px rgba(108, 92, 231, 0.6);
}

/* 完整播放器按钮 */
.full-player-btn {
  background: none;
  border: none;
  color: var(--color-text-secondary);
  font-size: 16px;
  cursor: pointer;
  padding: 8px;
  margin-right: 10px;
  transition: all 0.3s ease;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.full-player-btn:hover {
  background-color: var(--color-background-hover);
  color: var(--color-primary);
  transform: scale(1.1);
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .song-info {
    width: 150px;
  }
  
  .mini-player {
    left: 64px;
  }
  
  .player-trigger {
    left: 64px;
  }
}

@media (max-width: 768px) {
  .mini-player {
    padding: 0 12px;
    height: 56px;
    left: 56px;
  }
  
  .player-trigger {
    left: 56px;
    height: 15px;
  }
  
  .song-info {
    display: none;
  }
  
  .like-btn,
  .mode-btn,
  .full-player-btn {
    margin-right: 10px;
  }
  
  .player-controls {
    margin-right: 10px;
  }
  
  .volume-slider {
    width: 40px;
  }
}

@media (max-width: 480px) {
  .mini-player {
    padding: 0 8px;
    left: 0;
  }
  
  .player-trigger {
    left: 0;
    height: 10px;
  }
  
  .album-cover {
    width: 36px;
    height: 36px;
    margin-right: 8px;
  }
  
  .control-btn {
    margin: 0 3px;
    padding: 6px;
    font-size: 16px;
  }
  
  .control-btn.primary {
    width: 32px;
    height: 32px;
    font-size: 14px;
  }
  
  .like-btn,
  .mode-btn,
  .full-player-btn {
    padding: 6px;
    font-size: 16px;
  }
  
  .like-btn,
  .full-player-btn {
    margin-right: 8px;
  }
  
  .progress-section {
    margin-right: 8px;
  }
  
  .current-time,
  .total-time {
    min-width: 30px;
    font-size: 9px;
  }
  
  .progress-bar {
    margin: 0 4px;
    height: 4px;
    background: #333333;
  }

  .progress-bar:hover {
    height: 6px;
  }
  
  .volume-slider {
    width: 30px;
  }
  
  .volume-btn {
    font-size: 16px;
    padding: 6px;
  }
  
  .full-player-btn {
    margin-right: 5px;
  }
}
</style>