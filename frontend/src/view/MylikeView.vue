<template>
  <div class="mylike-container">
    <!-- 我喜欢的歌曲 -->
    <div class="content-section">
      <div class="section-header">
        <h3 class="section-title">我喜欢的歌曲</h3>
        <div class="section-actions">
          <el-button
            type="primary"
            icon="el-icon-caret-right"
            class="play-all-btn"
            @click="playAllLikedSongs"
            :disabled="likedSongs.length === 0"
            :loading="loadingLikedSongs"
          >
            播放全部
          </el-button>
        </div>
      </div>

      <div v-if="likedSongs.length > 0" class="songs-grid">
        <div
          class="song-card"
          v-for="song in likedSongs"
          :key="song.id"
          @click="playSong(song)"
        >
          <div class="song-cover-wrapper">
            <img
              :src="getSongCover(song)"
              alt="歌曲封面"
              class="song-cover-img"
              @error="handleImageError($event, 'song')"
            >
            <div class="song-hover-overlay">
              <button class="play-btn">
                <i class="el-icon-video-play"></i>
              </button>
            </div>
          </div>
          <div class="song-info">
            <div class="song-title">{{ getSongName(song) }}</div>
            <div class="song-artist">{{ getSongArtist(song) }}</div>
          </div>
          <div class="song-actions">
            <button
              class="action-btn remove-btn"
              @click.stop="removeFromLiked(song)"
              title="从喜欢中移除"
              :disabled="removingSongId === song.id"
            >
              <i v-if="removingSongId !== song.id" class="el-icon-star-off"></i>
              <i v-else class="el-icon-loading"></i>
            </button>
          </div>
          <div class="song-duration">{{ formatDuration(song.duration) }}</div>
        </div>
      </div>

      <div v-else-if="!loadingLikedSongs" class="empty-state">
        <div class="empty-icon">
          <i class="el-icon-star"></i>
        </div>
        <h3 class="empty-title">还没有喜欢的音乐</h3>
        <p class="empty-description">去发现更多好听的音乐吧</p>
        <el-button
          type="primary"
          size="medium"
          @click="$router.push('/discover')"
          class="discover-btn"
        >
          发现音乐
        </el-button>
      </div>

      <div v-else class="loading-state">
        <div class="loading-spinner">
          <i class="el-icon-loading"></i>
        </div>
        <p class="loading-text">正在加载喜欢的歌曲...</p>
      </div>
    </div>



    <!-- 收藏的歌单 (新增) -->
    <div class="content-section" v-if="favoritePlaylists.length > 0">
      <div class="section-header">
        <h3 class="section-title">收藏的歌单</h3>
        <div class="section-actions">
          <el-button
            type="text"
            class="view-all-btn"
            @click="$router.push('/playlists/favorites')"
          >
            查看更多 <i class="el-icon-arrow-right"></i>
          </el-button>
        </div>
      </div>

      <div v-if="loadingFavoritePlaylists" class="loading-state">
        <div class="loading-spinner"><i class="el-icon-loading"></i></div>
        <p class="loading-text">正在加载收藏的歌单...</p>
      </div>

      <div v-else class="playlists-grid">
        <div
          class="playlist-card"
          v-for="playlist in favoritePlaylists"
          :key="playlist.id"
          @click="viewPlaylist(playlist)"
        >
          <div class="playlist-cover-wrapper">
            <img
              :src="playlist.cover || getDefaultPlaylistCover(0)"
              alt="歌单封面"
              class="playlist-cover-img"
              @error="handleImageError($event, 'playlist')"
            >
            <div class="playlist-hover-overlay">
              <button class="play-btn">
                <i class="el-icon-video-play"></i>
              </button>
            </div>
            <div class="playlist-count">
              <i class="el-icon-headset"></i> {{ playlist.songCount || 0 }}
            </div>
          </div>
          <div class="playlist-info">
            <h4 class="playlist-title">{{ playlist.name }}</h4>
            <p class="playlist-description">{{ playlist.description || '暂无描述' }}</p>
          </div>
          <div class="playlist-actions">
            <button
              class="action-btn delete-btn"
              @click.stop="unfavoritePlaylist(playlist.id)"
              title="取消收藏"
              :disabled="unfavoritingPlaylistId === playlist.id"
            >
              <i v-if="unfavoritingPlaylistId !== playlist.id" class="el-icon-star-off"></i>
              <i v-else class="el-icon-loading"></i>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 如果没有收藏歌单，显示空状态 -->
    <div v-else-if="!loadingFavoritePlaylists && favoritePlaylists.length === 0" class="empty-state" style="margin-top: 20px;">
      <div class="empty-icon"><i class="el-icon-star-off"></i></div>
      <h3 class="empty-title">暂无收藏的歌单</h3>
      <p class="empty-description">去发现并收藏你喜欢的歌单吧</p>
      <el-button
        type="primary"
        size="medium"
        @click="$router.push('/playlists/more')"
        class="discover-btn"
      >
        发现歌单
      </el-button>
    </div>


  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'MylikeView',
  data() {
    return {
      // 用户资料
      username: '音乐爱好者',
      userAvatar: '',
      userBio: '享受音乐，享受生活',
      userVip: false,
      defaultAvatar: 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png',
      userStats: {
        likedCount: 0,
        playlistCount: 0,
        favoritePlaylistCount: 0,
        followers: 0,
      },

      // 歌曲相关
      likedSongs: [],
      loadingLikedSongs: false,
      removingSongId: null,

      // 歌单相关
      myPlaylists: [],
      creatingPlaylist: false,
      deletingPlaylistId: null,

      // 新增：收藏的歌单
      favoritePlaylists: [],
      loadingFavoritePlaylists: false,
      unfavoritingPlaylistId: null,



      // 其他
      defaultCovers: {
        song: 'https://picsum.photos/60/60?random=music',
        playlist: 'https://picsum.photos/140/140?random=playlist'
      }
    };
  },
  computed: {
    currentUserId() {
      const userData = localStorage.getItem('user');
      if (userData) {
        try {
          const user = JSON.parse(userData);
          return user.id || user.userId;
        } catch (e) {
          return null;
        }
      }
      return null;
    }
  },
  created() {
    this.initPage();
  },
  methods: {
    // 初始化页面
    async initPage() {
      await this.loadLikedSongs();
      await this.loadPlaylists();
      await this.loadFavoritePlaylists(); // 新增
      this.loadUserStats(); // 加载用户统计
    },

    // 加载用户统计
    loadUserStats() {
      // 从后端获取用户统计信息，此处简单使用本地数据
      this.userStats = {
        likedCount: this.likedSongs.length,
        playlistCount: this.myPlaylists.length,
        favoritePlaylistCount: this.favoritePlaylists.length,
        followers: 128,
      };
    },

    // 从后端加载喜欢的歌曲
    async loadLikedSongs() {
      if (!this.currentUserId) {
        this.$message.warning('请先登录');
        return;
      }

      this.loadingLikedSongs = true;
      try {
        const response = await axios.get(`/api/music/liked?userId=${this.currentUserId}`);

        if (response.data.success) {
          this.likedSongs = response.data.data.map(song => ({
            ...song,
            isLiked: true
          }));

          // 更新本地存储和用户统计
          this.saveLikedSongs();
          this.userStats.likedCount = this.likedSongs.length;
        } else {
          this.$message.error('获取喜欢歌曲失败: ' + response.data.message);
          this.loadLikedSongsFromLocal();
        }
      } catch (error) {
        console.error('加载喜欢的歌曲失败:', error);
        this.$message.error('加载喜欢的歌曲失败，请检查网络连接');
        this.loadLikedSongsFromLocal();
      } finally {
        this.loadingLikedSongs = false;
      }
    },

    // 从本地存储加载喜欢的歌曲（备用）
    loadLikedSongsFromLocal() {
      const savedLikedSongs = localStorage.getItem('likedSongs');
      if (savedLikedSongs) {
        try {
          this.likedSongs = JSON.parse(savedLikedSongs);
          console.log('从本地存储加载喜欢的歌曲:', this.likedSongs.length + '首');
        } catch (e) {
          console.error('解析本地喜欢歌曲失败:', e);
          this.likedSongs = [];
        }
      }
    },

    // 从喜欢中移除歌曲
    async removeFromLiked(song) {
      if (!this.currentUserId) {
        this.$message.warning('请先登录');
        return;
      }

      this.removingSongId = song.id;
      try {
        // 调用后端API取消点赞
        const response = await axios.post(`/api/music/like?userId=${this.currentUserId}&songId=${song.id}`);

        if (response.data.success) {
          // 从前端列表中移除
          this.likedSongs = this.likedSongs.filter(item => item.id !== song.id);

          // 更新本地存储和用户统计
          this.saveLikedSongs();
          this.userStats.likedCount = this.likedSongs.length;

          this.$message.success('已从喜欢中移除');
        } else {
          this.$message.error('移除失败: ' + response.data.message);
        }
      } catch (error) {
        console.error('移除喜欢失败:', error);
        this.$message.error('移除失败，请检查网络连接');
      } finally {
        this.removingSongId = null;
      }
    },

    // 加载歌单
    async loadPlaylists() {
      // 先尝试从API加载我创作的歌单
      if (!this.currentUserId) {
        this.$message.warning('请先登录');
        return;
      }

      try {
        console.log('开始加载用户歌单，用户ID:', this.currentUserId);
        
        // 直接使用与歌单页面相同的API路径
        const response = await axios.get('/api/playlists', {
          params: { userId: this.currentUserId },
          headers: {
            'Cache-Control': 'no-cache'
          }
        });

        console.log('歌单API响应:', response.data);
        
        if (response.data.success) {
          let playlists = response.data.data || [];
          
          // 确保返回的数据是数组
          if (!Array.isArray(playlists)) {
            playlists = [];
          }
          
          // 处理API返回的歌单数据
          this.myPlaylists = playlists.map(playlist => ({
            ...playlist,
            id: playlist.id || playlist.playlistId,
            name: playlist.title || playlist.name || playlist.playlistName,
            cover: playlist.coverUrl || playlist.cover || playlist.playlistCover,
            songCount: playlist.songCount || playlist.count || playlist.numOfSongs || 0,
            creator: playlist.creator || playlist.creatorName || '我自己'
          }));

          console.log('从后端加载我创作的歌单成功:', this.myPlaylists.length + '个');
          console.log('歌单数据:', this.myPlaylists);

          // 保存到本地存储
          this.savePlaylists();
        } else {
          console.error('API返回失败:', response.data.message);
          // API返回失败，尝试从本地存储加载
          this.loadPlaylistsFromLocal();
        }
      } catch (error) {
        console.error('从后端加载歌单失败:', error);
        // API调用失败，尝试从本地存储加载
        this.loadPlaylistsFromLocal();
      }

      // 更新用户统计中的歌单数量
      this.userStats.playlistCount = this.myPlaylists.length;
    },
    
    // 从本地存储加载歌单
    loadPlaylistsFromLocal() {
      const savedPlaylists = localStorage.getItem('myPlaylists');
      if (savedPlaylists) {
        try {
          this.myPlaylists = JSON.parse(savedPlaylists);
          console.log('从本地存储加载歌单:', this.myPlaylists.length + '个');
        } catch (e) {
          console.error('解析本地歌单失败:', e);
          this.myPlaylists = [];
        }
      } else {
        this.myPlaylists = [];
      }
    },

    // 加载默认歌单
    loadDefaultPlaylists() {
      this.myPlaylists = [
        {
          id: 1,
          name: '我的2024年度歌单',
          songCount: 56,
          cover: 'https://p3-doubao-search-sign.byteimg.com/labis/6bc28fed60808927c2ec7fd67dca700b~tplv-be4g95zd3a-image.jpeg',
          description: '回顾2024年，那些陪伴我的旋律。',
          creator: '我自己',
          createdTime: '2024-12-15',
          songs: []
        },
        {
          id: 2,
          name: '驾车必听',
          songCount: 24,
          cover: 'https://p3-doubao-search-sign.byteimg.com/labis/36ac96e3731d86905330a6245948d61b~tplv-be4g95zd3a-image.jpeg',
          description: '开着车，听着歌，享受在路上的每一刻。',
          creator: '我自己',
          createdTime: '2024-11-20',
          songs: []
        },
        {
          id: 3,
          name: '专注学习',
          songCount: 32,
          cover: 'https://p11-doubao-search-sign.byteimg.com/labis/e7b1a88e685bcd5265a584c0bdbf0acc~tplv-be4g95zd3a-image.jpeg',
          description: '让音乐为你的学习之旅保驾护航。',
          creator: '我自己',
          createdTime: '2024-10-10',
          songs: []
        },
        {
          id: 4,
          name: '复古DISCO',
          songCount: 45,
          cover: 'https://p11-doubao-search-sign.byteimg.com/labis/9e0c8b5cc42948474fe9e715238d0e3b~tplv-be4g95zd3a-image.jpeg',
          description: '穿越时空，重温迪斯科的黄金时代。',
          creator: '我自己',
          createdTime: '2024-09-05',
          songs: []
        }
      ];
      this.savePlaylists();
    },

    // 保存歌单到本地存储
    savePlaylists() {
      localStorage.setItem('myPlaylists', JSON.stringify(this.myPlaylists));
    },

    // 保存喜欢的歌曲到本地存储
    saveLikedSongs() {
      localStorage.setItem('likedSongs', JSON.stringify(this.likedSongs));
    },

    // 创建歌单
    createPlaylist() {
      this.$prompt('请输入歌单名称', '创建歌单', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputPlaceholder: '请输入歌单名称',
        inputValidator: (value) => {
          if (!value || value.trim() === '') {
            return '歌单名称不能为空';
          }
          if (value.length > 30) {
            return '歌单名称不能超过30个字符';
          }
          return true;
        }
      }).then(({ value }) => {
        this.creatingPlaylist = true;

        // 模拟创建延迟
        setTimeout(() => {
          const newPlaylist = {
            id: Date.now(),
            name: value.trim(),
            songCount: 0,
            cover: this.getDefaultPlaylistCover(this.myPlaylists.length),
            description: '暂无描述',
            creator: this.username || '我自己',
            createdTime: new Date().toISOString(),
            songs: []
          };

          this.myPlaylists.unshift(newPlaylist);
          this.savePlaylists();

          // 更新用户统计
          this.userStats.playlistCount = this.myPlaylists.length;

          this.creatingPlaylist = false;
          this.$message.success('歌单创建成功');
        }, 500);
      }).catch(() => {
        this.$message.info('取消创建');
      });
    },

    // 删除歌单
    deletePlaylist(playlistId) {
      const playlist = this.myPlaylists.find(p => p.id === playlistId);
      if (!playlist) return;

      this.$confirm(`确定要删除歌单"${playlist.name}"吗?`, '确认删除', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.deletingPlaylistId = playlistId;

        // 模拟删除延迟
        setTimeout(() => {
          this.myPlaylists = this.myPlaylists.filter(p => p.id !== playlistId);
          this.savePlaylists();

          // 更新用户统计
          this.userStats.playlistCount = this.myPlaylists.length;

          this.deletingPlaylistId = null;
          this.$message.success('歌单已删除');
        }, 500);
      }).catch(() => {
        this.$message.info('已取消删除');
      });
    },

    // 查看歌单详情
    viewPlaylist(playlist) {
      this.$router.push({
        name: 'PlaylistDetail',
        params: { id: playlist.id }
      });
    },



    // 播放单曲
    async playSong(song) {
      // 记录播放历史到后端
      if (this.currentUserId) {
        await this.recordPlay(song.id);
      }

      this.showNotification(`正在播放: ${this.getSongName(song)} - ${this.getSongArtist(song)}`);
      
      // 跳转到播放器页面并传递当前歌曲
      const playData = {
        id: song.id,
        name: this.getSongName(song),
        artist: this.getSongArtist(song),
        cover: song.coverUrl || song.cover,
        audioUrl: song.audioUrl,
        duration: song.duration,
        liked: true
      };
      
      this.$router.push({
        name: 'Player',
        query: {
          songData: JSON.stringify(playData),
          playlistData: JSON.stringify({
            playlistName: '我的喜欢',
            songs: this.likedSongs.map(s => ({
              id: s.id,
              name: this.getSongName(s),
              artist: this.getSongArtist(s),
              cover: s.coverUrl || s.cover || 'https://picsum.photos/300/300?random=20',
              audioUrl: s.audioUrl,
              duration: s.duration,
              liked: true
            }))
          }),
          source: 'liked',
          timestamp: Date.now()
        }
      });
    },

    // 播放全部喜欢的歌曲
    async playAllLikedSongs() {
      if (this.likedSongs.length === 0) {
        this.$message.warning('暂无喜欢的歌曲');
        return;
      }

      try {
        const userId = this.currentUserId;
        const firstSong = this.likedSongs[0];
        
        // 记录第一首歌的播放
        if (userId) {
          await this.recordPlay(firstSong.id);
        }
        
        this.showNotification(`开始播放 ${this.likedSongs.length} 首喜欢的歌曲`);
        
        // 跳转到播放器页面，传递整个播放列表
        const playData = {
          id: firstSong.id,
          name: this.getSongName(firstSong),
          artist: this.getSongArtist(firstSong),
          cover: firstSong.coverUrl || firstSong.cover,
          audioUrl: firstSong.audioUrl,
          duration: firstSong.duration,
          liked: true
        };
        
        this.$router.push({
          name: 'Player',
          query: {
            songData: JSON.stringify(playData),
            playlistData: JSON.stringify({
              playlistName: '我的喜欢',
              songs: this.likedSongs.map(song => ({
                id: song.id,
                name: this.getSongName(song),
                artist: this.getSongArtist(song),
                cover: song.coverUrl || song.cover || 'https://picsum.photos/300/300?random=20',
                audioUrl: song.audioUrl,
                duration: song.duration,
                liked: true
              }))
            }),
            source: 'liked-all',
            timestamp: Date.now()
          }
        });
        
      } catch (error) {
        console.error('播放失败:', error);
        this.$message.error('播放失败，请稍后重试');
      }
    },

    // 记录播放历史到后端
    async recordPlay(songId) {
      try {
        await axios.post(`/api/music/play?userId=${this.currentUserId}&songId=${songId}`);
      } catch (error) {
        console.error('记录播放历史失败:', error);
      }
    },

    // 编辑资料
    editProfile() {
      this.$message.info('编辑资料功能正在开发中');
    },

    // ================== 新增方法：收藏歌单相关 ==================

    // 加载收藏的歌单
    async loadFavoritePlaylists() {
      if (!this.currentUserId) return;
      this.loadingFavoritePlaylists = true;
      try {
        const response = await axios.get('/api/playlists/favorites', {
          params: { userId: this.currentUserId }
        });
        if (response.data.success) {
          this.favoritePlaylists = response.data.data.map(playlist => ({
            ...playlist,
            name: playlist.title,
            cover: playlist.coverUrl,
            creator: playlist.creatorName || playlist.creator || playlist.author || '未知',
            createdAt: playlist.createdAt,
          }));
        }
        // 更新用户统计
        this.userStats.favoritePlaylistCount = this.favoritePlaylists.length;
      } catch (error) {
        console.error('加载收藏歌单失败:', error);
        this.$message.error('加载收藏歌单失败');
      } finally {
        this.loadingFavoritePlaylists = false;
      }
    },

    // 取消收藏歌单
    async unfavoritePlaylist(playlistId) {
      this.unfavoritingPlaylistId = playlistId;
      try {
        const response = await axios.post('/api/playlists/like', null, {
          params: {
            userId: this.currentUserId,
            playlistId: playlistId
          }
        });
        if (response.data.success) {
          this.favoritePlaylists = this.favoritePlaylists.filter(p => p.id !== playlistId);
          this.userStats.favoritePlaylistCount = this.favoritePlaylists.length;
          this.$message.success('已取消收藏');
        }
      } catch (error) {
        console.error('取消收藏失败:', error);
        this.$message.error('操作失败');
      } finally {
        this.unfavoritingPlaylistId = null;
      }
    },

    // ================== 辅助方法 ==================

    getSongCover(song) {
      return song.cover || song.coverUrl || this.defaultCovers.song;
    },

    getSongName(song) {
      return song.name || song.songName || '未知歌曲';
    },

    getSongArtist(song) {
      return song.artist || '未知歌手';
    },

    getDefaultPlaylistCover(index) {
      const covers = [
        'https://picsum.photos/140/140?random=playlist1',
        'https://picsum.photos/140/140?random=playlist2',
        'https://picsum.photos/140/140?random=playlist3',
        'https://picsum.photos/140/140?random=playlist4',
        'https://picsum.photos/140/140?random=playlist5'
      ];
      return covers[index % covers.length] || this.defaultCovers.playlist;
    },

    handleImageError(event, type) {
      event.target.src = type === 'song' ? this.defaultCovers.song : this.defaultCovers.playlist;
    },

    formatDuration(seconds) {
      if (!seconds) return '0:00';
      if (typeof seconds === 'string' && seconds.includes(':')) return seconds;

      const mins = Math.floor(seconds / 60);
      const secs = seconds % 60;
      return `${mins}:${secs.toString().padStart(2, '0')}`;
    },

    formatDate(dateString) {
      if (!dateString) return '';

      try {
        const date = new Date(dateString);
        if (isNaN(date.getTime())) {
          return dateString;
        }

        const now = new Date();
        const diffTime = Math.abs(now - date);
        const diffDays = Math.floor(diffTime / (1000 * 60 * 60 * 24));

        if (diffDays === 0) {
          return '今天';
        } else if (diffDays === 1) {
          return '昨天';
        } else if (diffDays < 7) {
          return `${diffDays}天前`;
        } else if (diffDays < 30) {
          return `${Math.floor(diffDays / 7)}周前`;
        } else {
          return date.toLocaleDateString();
        }
      } catch (e) {
        return dateString;
      }
    },

    showNotification(message) {
      this.$message({
        message,
        type: 'success',
        duration: 2000,
        customClass: 'custom-notification'
      });
    }
  }
};
</script>

<style scoped>
/* 基础样式 - 现代化配色方案 */
:root {
  /* 主色调 - 深蓝紫色系 */
  --background-dark: #0a0b12;
  --surface-dark: #12141d;
  --surface-light: #1a1d2a;
  --primary-accent: #7c3aed;
  --primary-hover: #6d28d9;
  --secondary-accent: #ec4899;

  /* 文字颜色 */
  --text-light: #f8fafc;
  --text-primary: #e2e8f0;
  --text-secondary: #94a3b8;
  --text-muted: #64748b;

  /* 边框和阴影 */
  --border-color: #2d3748;
  --border-light: #4a5568;
  --card-shadow: 0 8px 32px rgba(0, 0, 0, 0.4);
  --hover-shadow: 0 16px 48px rgba(0, 0, 0, 0.6);
  --glow-shadow: 0 0 20px rgba(124, 58, 237, 0.3);

  /* 功能色 */
  --success-color: #10b981;
  --warning-color: #f59e0b;
  --danger-color: #ef4444;
  --info-color: #3b82f6;

  /* 渐变 */
  --gradient-primary: linear-gradient(135deg, #7c3aed, #6366f1);
  --gradient-accent: linear-gradient(135deg, #ec4899, #f97316);
}

.mylike-container {
  min-height: 100vh;
  background: linear-gradient(135deg, var(--background-dark) 0%, #1a1d2a 100%);
  color: var(--text-light);
  padding: 32px 40px;
  font-family: 'Inter', -apple-system, BlinkMacSystemFont, sans-serif;
  position: relative;
}

.mylike-container::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 240px;
  background: linear-gradient(135deg, rgba(124, 58, 237, 0.1) 0%, rgba(236, 72, 153, 0.05) 100%);
  pointer-events: none;
}

/* 用户资料卡片 */
.user-profile-card {
  background: linear-gradient(135deg, var(--surface-dark) 0%, var(--surface-light) 100%);
  border-radius: 24px;
  padding: 32px;
  margin-bottom: 40px;
  box-shadow: var(--card-shadow);
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  border: 1px solid var(--border-light);
  backdrop-filter: blur(20px);
  position: relative;
  overflow: hidden;
}

.user-profile-card::before {
  content: '';
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle, rgba(124, 58, 237, 0.1) 0%, transparent 70%);
  animation: rotate 10s linear infinite;
}

@keyframes rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.profile-content {
  flex: 1;
  display: flex;
  align-items: center;
}

.avatar-section {
  display: flex;
  align-items: center;
  margin-right: 40px;
}

.avatar-wrapper {
  position: relative;
  margin-right: 20px;
}

.avatar-img {
  width: 96px;
  height: 96px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid var(--primary-accent);
  box-shadow: 0 0 20px rgba(124, 58, 237, 0.3);
}

.online-status {
  position: absolute;
  bottom: 8px;
  right: 8px;
  width: 16px;
  height: 16px;
  background-color: #1db954;
  border-radius: 50%;
  border: 2px solid var(--surface-dark);
}

.vip-badge {
  position: absolute;
  top: -4px;
  right: -4px;
  background: linear-gradient(135deg, #ffd700, #ffa500);
  color: #000;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  border: 2px solid var(--surface-dark);
}

.avatar-info {
  text-align: left;
}

.user-name {
  font-size: 28px;
  font-weight: 700;
  margin: 0 0 8px 0;
}

.user-bio {
  font-size: 14px;
  color: var(--text-muted);
  margin: 0;
}

.stats-section {
  flex: 1;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 32px;
}

.stat-item {
  text-align: center;
}

.stat-number {
  font-size: 28px;
  font-weight: 700;
  color: var(--primary-accent);
  margin-bottom: 4px;
}

.stat-label {
  font-size: 13px;
  color: var(--text-muted);
  font-weight: 500;
}

.profile-actions {
  align-self: center;
}

.edit-profile-btn {
  background: var(--gradient-primary);
  border: none;
  border-radius: 24px;
  padding: 12px 28px;
  font-weight: 600;
  color: white;
  transition: all 0.3s ease;
}

.edit-profile-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(124, 58, 237, 0.4);
}

/* 内容区域 */
.content-section {
  background: linear-gradient(135deg, var(--surface-dark) 0%, var(--surface-light) 100%);
  border-radius: 20px;
  padding: 32px;
  margin-bottom: 32px;
  box-shadow: var(--card-shadow);
  border: 1px solid var(--border-light);
  backdrop-filter: blur(10px);
  position: relative;
  overflow: hidden;
}

.content-section::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 1px;
  background: linear-gradient(90deg, transparent, var(--primary-accent), transparent);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.section-title {
  font-size: 22px;
  font-weight: 700;
  margin: 0;
  color: var(--text-light);
}

.section-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.play-all-btn {
  background: var(--gradient-primary);
  border: none;
  border-radius: 24px;
  padding: 12px 28px;
  font-weight: 600;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  color: white;
  position: relative;
  overflow: hidden;
}

.play-all-btn::before {
  content: '';
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.2), transparent);
  transition: left 0.6s;
}

.play-all-btn:hover {
  background: var(--gradient-primary);
  transform: translateY(-3px) scale(1.05);
  box-shadow: 0 12px 30px rgba(124, 58, 237, 0.4);
}

.play-all-btn:hover::before {
  left: 100%;
}

.play-all-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  transform: none;
}

.view-all-btn {
  color: var(--text-muted);
  font-weight: 500;
}

.view-all-btn:hover {
  color: var(--primary-accent);
}

.create-playlist-btn {
  background-color: transparent;
  border: 1px solid var(--primary-accent);
  color: var(--primary-accent);
  border-radius: 20px;
  padding: 8px 20px;
  font-weight: 600;
  transition: all 0.3s ease;
}

.create-playlist-btn:hover {
  background-color: rgba(99, 102, 241, 0.1);
}

/* 歌曲网格 */
.songs-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 24px;
}

.song-card {
  background: linear-gradient(135deg, var(--surface-dark) 0%, var(--surface-light) 100%);
  border-radius: 16px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  overflow: hidden;
  border: 1px solid var(--border-light);
  backdrop-filter: blur(8px);
}

.song-card:hover {
  background: linear-gradient(135deg, var(--surface-light) 0%, rgba(124, 58, 237, 0.1) 100%);
  transform: translateY(-6px) scale(1.02);
  box-shadow: var(--hover-shadow), var(--glow-shadow);
  border-color: var(--primary-accent);
}

.song-cover-wrapper {
  position: relative;
  width: 60px;
  height: 60px;
  flex-shrink: 0;
}

.song-cover-img {
  width: 100%;
  height: 100%;
  border-radius: 8px;
  object-fit: cover;
}

.song-hover-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.5);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.song-card:hover .song-hover-overlay {
  opacity: 1;
}

.play-btn {
  background: var(--primary-accent);
  color: white;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: none;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s ease;
}

.play-btn:hover {
  background: #4f46e5;
  transform: scale(1.1);
}

.song-info {
  flex: 1;
  min-width: 0;
}

.song-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-light);
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.song-artist {
  font-size: 13px;
  color: var(--text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.song-actions {
  display: flex;
  gap: 8px;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.song-card:hover .song-actions {
  opacity: 1;
}

.action-btn {
  background: transparent;
  border: 1px solid var(--border-color);
  color: var(--text-muted);
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s ease;
}

.action-btn:hover:not(:disabled) {
  background: rgba(255, 255, 255, 0.05);
  border-color: var(--text-muted);
}

.action-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.remove-btn:hover:not(:disabled) {
  color: var(--danger-color);
  border-color: rgba(239, 68, 68, 0.3);
}

.add-btn:hover:not(:disabled) {
  color: var(--primary-accent);
  border-color: rgba(99, 102, 241, 0.3);
}

.song-duration {
  font-size: 13px;
  color: var(--text-muted);
  margin-left: auto;
}

/* 歌单网格 */
.playlists-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
}

.playlist-card {
  background: var(--gradient-card);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: var(--glass-shadow);
  position: relative;
}

.playlist-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.15);
}

.playlist-cover-wrapper {
  position: relative;
  width: 100%;
  aspect-ratio: 1;
  overflow: hidden;
}

.playlist-cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.playlist-card:hover .playlist-cover-img {
  transform: scale(1.08);
}

.playlist-hover-overlay {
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

.playlist-card:hover .playlist-hover-overlay {
  opacity: 1;
}

.playlist-count {
  position: absolute;
  top: 8px;
  right: 36px;
  background: rgba(0, 0, 0, 0.7);
  color: #fff;
  font-size: 12px;
  padding: 4px 8px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  gap: 4px;
  z-index: 1;
}

.playlist-info {
  padding: 16px;
}

.playlist-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-light);
  margin: 0 0 6px 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.playlist-description {
  font-size: 14px;
  color: var(--text-muted);
  margin: 0 0 12px 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.playlist-actions {
  position: absolute;
  top: 8px;
  right: 8px;
  opacity: 1;
  transition: opacity 0.3s ease;
  z-index: 2;
}

.playlist-card:hover .playlist-actions {
  opacity: 1;
}

.delete-btn {
  background: transparent;
  border: none;
  color: var(--text-disabled);
  cursor: pointer;
  font-size: 16px;
  transition: color 0.3s ease;
  padding: 4px;
  border-radius: 4px;
}

.delete-btn:hover:not(:disabled) {
  color: var(--danger-color);
}

/* 播放按钮 */
.play-btn {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background-color: var(--primary-accent);
  border: none;
  color: white;
  font-weight: bold;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.play-btn:hover {
  background-color: var(--primary-hover);
  transform: scale(1.1);
}

/* 空状态和加载状态 */
.empty-state {
  text-align: center;
  padding: 48px 24px;
}

.empty-icon {
  font-size: 64px;
  color: var(--text-muted);
  opacity: 0.2;
  margin-bottom: 24px;
}

.empty-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--text-light);
  margin: 0 0 8px 0;
}

.empty-description {
  font-size: 14px;
  color: var(--text-muted);
  margin: 0 0 24px 0;
}

.loading-state {
  text-align: center;
  padding: 48px 24px;
}

.loading-spinner {
  font-size: 48px;
  color: var(--primary-accent);
  margin-bottom: 16px;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.loading-text {
  font-size: 16px;
  color: var(--text-muted);
  margin: 0;
}

.discover-btn,
.create-btn {
  background: var(--gradient-primary);
  border: none;
  border-radius: 20px;
  padding: 10px 24px;
  font-weight: 600;
  color: white;
  transition: all 0.3s ease;
}

.discover-btn:hover,
.create-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(124, 58, 237, 0.4);
}

/* 对话框样式 */
.playlist-dialog {
  background: var(--surface-dark);
  border-radius: 16px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.playlist-dialog >>> .el-dialog__header {
  background: var(--surface-dark);
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  padding: 20px;
  margin: 0;
}

.playlist-dialog >>> .el-dialog__title {
  color: var(--text-light);
  font-weight: 600;
}

.playlist-dialog >>> .el-dialog__body {
  background: var(--surface-dark);
  padding: 20px;
}

.playlist-dialog >>> .el-dialog__footer {
  background: var(--surface-dark);
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  padding: 20px;
  text-align: right;
}

.playlist-options {
  max-height: 300px;
  overflow-y: auto;
}

.playlist-option {
  display: flex;
  align-items: center;
  padding: 12px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
  border: 1px solid transparent;
  margin-bottom: 8px;
}

.playlist-option:hover {
  background: rgba(255, 255, 255, 0.05);
  border-color: rgba(255, 255, 255, 0.1);
}

.playlist-option.selected {
  background: rgba(124, 58, 237, 0.1);
  border-color: var(--primary-accent);
}

.option-cover {
  width: 50px;
  height: 50px;
  border-radius: 8px;
  object-fit: cover;
  margin-right: 12px;
}

.option-info {
  flex: 1;
}

.option-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-light);
  margin-bottom: 4px;
}

.option-meta {
  display: flex;
  gap: 12px;
  font-size: 13px;
  color: var(--text-muted);
}

.option-check {
  color: var(--primary-accent);
  font-size: 16px;
}

.no-playlists {
  text-align: center;
  padding: 32px;
  color: var(--text-muted);
}

.no-playlists i {
  font-size: 32px;
  margin-bottom: 12px;
  display: block;
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .songs-grid {
    grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  }

  .playlists-grid {
    grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  }
}

@media (max-width: 768px) {
  .mylike-container {
    padding: 16px;
  }

  .user-profile-card {
    flex-direction: column;
    padding: 24px;
  }

  .profile-content {
    flex-direction: column;
    align-items: flex-start;
    margin-bottom: 20px;
  }

  .avatar-section {
    margin-right: 0;
    margin-bottom: 20px;
  }

  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .songs-grid {
    grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  }

  .playlists-grid {
    grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  }

  .section-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .section-actions {
    width: 100%;
    justify-content: space-between;
  }
}

.custom-notification {
  background-color: #4CAF50;
  color: white;
  border: none;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  border-radius: 4px;
}

@media (max-width: 480px) {
  .songs-grid {
    grid-template-columns: 1fr;
  }

  .playlists-grid {
    grid-template-columns: 1fr;
  }

  .stats-grid {
    grid-template-columns: 1fr;
  }
}

/* 动画 */
@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.song-card,
.playlist-card {
  animation: fadeIn 0.5s ease forwards;
}

.song-card:nth-child(odd),
.playlist-card:nth-child(odd) {
  animation-delay: 0.1s;
}

.song-card:nth-child(even),
.playlist-card:nth-child(even) {
  animation-delay: 0.2s;
}

/* 滚动条样式 */
::-webkit-scrollbar {
  width: 8px;
}

::-webkit-scrollbar-track {
  background: var(--border-color);
  border-radius: 4px;
}

::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.2);
  border-radius: 4px;
}

::-webkit-scrollbar-thumb:hover {
  background: rgba(255, 255, 255, 0.3);
}
</style>

<style>
/* 全局通知样式 */
.custom-notification {
  background-color: #121212 !important;
  color: #ffffff !important;
  border: 1px solid rgba(255, 255, 255, 0.1) !important;
  border-radius: 8px !important;
  backdrop-filter: blur(10px) !important;
}

.custom-notification .el-message__content {
  color: #ffffff !important;
}
</style>