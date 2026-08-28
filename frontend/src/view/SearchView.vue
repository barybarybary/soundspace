<template>
  <div class="search-view">
    <!-- 页面标题 -->
    <div class="page-header">
      <h1 class="page-title">音乐搜索</h1>
      <p class="page-subtitle">发现你喜欢的音乐世界</p>
    </div>
    
    <!-- 居中搜索框 -->
    <div class="centered-search-section">
      <div class="search-container">
        <el-input
          v-model="searchQuery"
          placeholder="搜索歌曲、歌手、专辑..."
          class="search-input"
          size="large"
          @keyup.enter="performSearch"
          @focus="showSuggestions = true"
          @blur="hideSuggestions"
          ref="searchInput"
        >
          <template #append>
            <el-button 
              type="primary" 
              icon="el-icon-search" 
              @click="performSearch"
              :loading="isLoading"
            >
              搜索
            </el-button>
          </template>
        </el-input>
        
        <!-- 搜索建议下拉框 -->
        <div v-if="showSuggestions && suggestions.length > 0" class="suggestions-dropdown">
          <div 
            v-for="(suggestion, index) in suggestions" 
            :key="index"
            class="suggestion-item"
            @click="selectSuggestion(suggestion)"
            @mouseenter="hoveredIndex = index"
            @mouseleave="hoveredIndex = -1"
            :class="{ 'hovered': hoveredIndex === index }"
          >
            <i class="el-icon-search"></i>
            <span>{{ suggestion }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 搜索内容区域 -->
    <div class="search-content">
      <!-- 搜索历史 -->
      <div v-if="!searchResults && searchHistory.length > 0" class="search-section">
        <div class="section-header">
          <h3 class="section-title">搜索历史</h3>
          <button class="clear-history" @click="clearAllHistory">清空</button>
        </div>
        <div class="history-tags">
          <span 
            v-for="(item, index) in searchHistory" 
            :key="index"
            class="history-tag"
            @click="searchFromHistory(item)"
          >
            {{ item }}
            <i class="el-icon-close" @click.stop="removeHistoryItem(index)"></i>
          </span>
        </div>
      </div>

      <!-- 热门搜索 -->
      <div v-if="!searchResults" class="search-section">
        <h3 class="section-title">热门搜索</h3>
        <div class="hot-search-grid">
          <div 
            v-for="(item, index) in hotSearches" 
            :key="index"
            class="hot-search-item"
            @click="searchFromHot(item)"
          >
            <div class="hot-rank" :class="{ 'top-rank': index < 3 }">
              {{ index + 1 }}
            </div>
            <div class="hot-info">
              <h4>{{ item.name }}</h4>
              <p>{{ item.type }} · {{ item.artist || '' }}</p>
            </div>
            <div class="hot-trend">
              <i class="el-icon-trend-up"></i>
            </div>
          </div>
        </div>
      </div>

      <!-- 搜索结果 -->
      <div v-if="searchResults" class="search-results">
        <!-- 搜索结果头部 -->
        <div class="results-header">
          <div class="results-header-top">
            <button class="back-button" @click="clearSearch">
              <i class="el-icon-arrow-left"></i>
              返回
            </button>
            <h2 class="results-title">"{{ searchQuery }}" 的搜索结果</h2>
          </div>
          <div class="results-count">找到 {{ totalResults }} 个结果</div>
        </div>

        <!-- 结果标签页 -->
        <div class="results-tabs">
          <button 
            v-for="tab in resultTabs" 
            :key="tab.key"
            :class="['tab-button', { active: activeTab === tab.key }]"
            @click="activeTab = tab.key"
          >
            {{ tab.name }}
            <span v-if="getTabCount(tab.key) > 0" class="tab-count">
              {{ getTabCount(tab.key) }}
            </span>
          </button>
        </div>

        <!-- 搜索结果内容 -->
        <div class="results-content">
          <!-- 单曲结果 -->
          <div v-if="activeTab === 'songs'" class="songs-results">
            <div v-if="songs.length === 0" class="no-results">
              <i class="el-icon-music"></i>
              <h3>暂无相关歌曲</h3>
              <p>尝试搜索其他关键词</p>
            </div>
            <div class="song-item" v-for="(song, index) in songs" :key="song.id">
              <div class="song-rank">{{ index + 1 }}</div>
              <div class="play-button-container">
                <button 
                  class="play-button" 
                  :class="{ 'playing': currentPlayingId === song.id }"
                  @click="playSong(song)"
                >
                  <i class="el-icon-video-play" v-if="currentPlayingId !== song.id"></i>
                  <i class="el-icon-video-pause" v-if="currentPlayingId === song.id"></i>
                </button>
              </div>
              <div class="song-cover">
                <img :src="song.cover" alt="歌曲封面">
              </div>
              <div class="song-info">
                <h4 class="song-name">{{ song.name }}</h4>
                <p class="song-artist">{{ song.artist }}</p>
              </div>
              <div class="song-duration">{{ song.duration }}</div>
              <div class="song-play-count">
                <i class="el-icon-headset"></i>
                {{ formatPlayCount(song.playCount) }}
              </div>
              <div class="song-actions">
                <i 
                  class="action-icon" 
                  :class="{ 
                    'el-icon-star-on': song.liked, 
                    'el-icon-star-off': !song.liked 
                  }" 
                  @click="toggleLike(song)"
                ></i>
              </div>
            </div>
          </div>

          <!-- 歌手结果 -->
          <div v-if="activeTab === 'artists'" class="artists-results">
            <div v-if="artists.length === 0" class="no-results">
              <i class="el-icon-user"></i>
              <h3>暂无相关歌手</h3>
              <p>尝试搜索其他关键词</p>
            </div>
            <div class="artists-grid">
              <div 
                v-for="artist in artists" 
                :key="artist.id"
                class="artist-card"
                @click="viewArtist(artist)"
              >
                <div class="artist-avatar">
                  <img :src="artist.avatar" alt="歌手头像">
                </div>
                <div class="artist-info">
                  <h4>{{ artist.name }}</h4>
                  <p>{{ artist.fans }} 粉丝 · {{ artist.songCount }} 首歌</p>
                </div>
              </div>
            </div>
          </div>

          <!-- 专辑结果 -->
          <div v-if="activeTab === 'albums'" class="albums-results">
            <div v-if="albums.length === 0" class="no-results">
              <i class="el-icon-collection"></i>
              <h3>暂无相关专辑</h3>
              <p>尝试搜索其他关键词</p>
            </div>
            <div class="albums-grid">
              <div 
                v-for="album in albums" 
                :key="album.id"
                class="album-card"
                @click="viewAlbum(album)"
              >
                <div class="album-cover">
                  <img :src="album.cover" alt="专辑封面">
                </div>
                <div class="album-info">
                  <h4>{{ album.name }}</h4>
                  <p>{{ album.artist }}</p>
                  <span class="album-year">{{ album.year }} · {{ album.songCount }} 首歌</span>
                </div>
              </div>
            </div>
          </div>
          
          <!-- 歌单结果 -->
          <div v-if="activeTab === 'playlists'" class="playlists-results">
            <div v-if="playlists.length === 0" class="no-results">
              <i class="el-icon-collection"></i>
              <h3>暂无相关歌单</h3>
              <p>尝试搜索其他关键词</p>
            </div>
            <div class="playlists-grid">
              <div 
                v-for="playlist in playlists" 
                :key="playlist.id" 
                class="playlist-card" 
                @click="viewPlaylist(playlist)"
              >
                <div class="playlist-cover">
                  <img :src="playlist.coverUrl" alt="歌单封面">
                  <div class="play-count">
                    <i class="el-icon-headset"></i>
                    {{ formatPlayCount(playlist.playCount) }}
                  </div>
                </div>
                <div class="playlist-info">
                  <h4>{{ playlist.title }}</h4>
                  <p>{{ playlist.songCount }} 首歌</p>
                  <button 
                    class="like-btn" 
                    :class="{ liked: playlist.liked }" 
                    @click.stop="togglePlaylistLike(playlist)"
                  >
                    <i :class="playlist.liked ? 'el-icon-star-on' : 'el-icon-star-off'"></i>
                    {{ playlist.liked ? '已收藏' : '收藏' }}
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'SearchView',
  data() {
    return {
      searchQuery: '',
      searchResults: null,
      activeTab: 'songs',
      searchHistory: [],
      totalResults: 0,
      isLoading: false,
      showSuggestions: false,
      suggestions: [],
      hoveredIndex: -1,
      resultTabs: [
        { key: 'songs', name: '单曲' },
        { key: 'artists', name: '歌手' },
        { key: 'albums', name: '专辑' },
        { key: 'playlists', name: '歌单' }
      ],
      hotSearches: [],
      songs: [],
      artists: [],
      albums: [],
      playlists: [],
      currentPlayingId: null,
      currentUserId: null // 改为null，动态获取
    };
  },
  created() {
    // 获取用户ID并初始化
    this.getCurrentUserId().then(userId => {
      this.currentUserId = userId;
      console.log('搜索页面初始化的用户ID:', this.currentUserId);
    });
    
    this.loadSearchHistory();
    this.loadHotSearches();
    
    // 检查URL参数中是否有关键词
    const keyword = this.$route.query.keyword;
    if (keyword) {
      this.searchQuery = keyword;
      this.performSearch();
    }
  },
  watch: {
    searchQuery(newVal) {
      if (newVal.trim()) {
        this.fetchSuggestions(newVal);
      } else {
        this.suggestions = [];
      }
    }
  },
  methods: {
    // 获取当前用户ID
    async getCurrentUserId() {
      console.log('=== 搜索页面获取当前用户ID ===');
      
      // 1. 从localStorage的user对象中获取用户ID
      const userStr = localStorage.getItem('user');
      if (userStr) {
        try {
          const user = JSON.parse(userStr);
          console.log('从localStorage的user对象获取:', user);
          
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
      
      // 7. 尝试从API获取当前用户
      try {
        const response = await axios.get('/api/user/current');
        console.log('从API获取当前用户响应:', response.data);
        
        if (response.data.success && response.data.data) {
          const userData = response.data.data;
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

    async performSearch() {
      if (!this.searchQuery.trim()) {
        this.$message.warning('请输入搜索内容');
        return;
      }
      
      this.isLoading = true;
      this.showSuggestions = false;
      
      try {
        const keyword = this.searchQuery;
        const limit = 20;

        // 并行请求：音乐综合搜索 + 歌单搜索
        const [musicResponse, playlistResponse] = await Promise.all([
          axios.get('/api/music/search', {
            params: { keyword, limit }
          }),
          axios.get('/api/playlists/search', {
            params: { keyword, userId: this.currentUserId, page: 0, size: limit }
          })
        ]);

        // 处理音乐搜索结果
        if (musicResponse.data.success) {
          const data = musicResponse.data.data;
          
          // 更新歌曲数据
          this.songs = (data.songs || []).map(this.transformSong);
          
          // 更新歌手数据
          this.artists = (data.artists || []).map(this.transformArtist);
          
          // 更新专辑数据
          this.albums = (data.albums || []).map(this.transformAlbum);
        } else {
          this.$message.error(musicResponse.data.message || '音乐搜索失败');
        }

        // 处理歌单搜索结果
        if (playlistResponse.data.success) {
          const playlistData = playlistResponse.data.data;
          this.playlists = (playlistData.playlists || []).map(this.transformPlaylist);
          this.totalResults = (musicResponse.data.total || 0) + (playlistData.total || 0);
        } else {
          this.$message.error(playlistResponse.data.message || '歌单搜索失败');
        }

        // 标记搜索结果存在
        this.searchResults = { query: this.searchQuery };
        
        // 设置默认激活的标签页（优先显示有结果的）
        this.setDefaultActiveTab();

        // 添加搜索历史
        this.addToSearchHistory(this.searchQuery);
        
      } catch (error) {
        console.error('搜索失败:', error);
        this.$message.error('搜索失败，请稍后重试');
      } finally {
        this.isLoading = false;
      }
    },
    
    // 播放歌曲 - 修复版
    async playSong(song) {
      try {
        // 1. 确保用户已登录
        if (!this.currentUserId) {
          this.$message.warning('请先登录');
          return;
        }
        
        console.log('搜索页面播放歌曲:', song);
        console.log('当前用户ID:', this.currentUserId);
        console.log('歌曲数据:', song);
        
        // 2. 确保音频URL存在
        const audioUrl = song.audioUrl;
        if (!audioUrl) {
          console.error('歌曲没有音频URL:', song);
          this.$message.error('该歌曲暂无音频文件');
          return;
        }
        
        // 3. 记录播放
        await axios.post('/api/music/play', null, {
          params: {
            userId: this.currentUserId,
            songId: song.id
          }
        }).catch(error => {
          console.error('记录播放失败:', error);
          // 即使记录失败，也继续播放
        });
        
        // 4. 更新播放次数显示
        song.playCount = (song.playCount || 0) + 1;
        
        // 5. 设置当前播放的歌曲ID
        this.currentPlayingId = song.id;
        
        // 6. 准备歌曲数据
        const songData = {
          id: song.id,
          name: song.name,
          artist: song.artist,
          album: song.album || '',
          cover: song.cover || this.getDefaultCover(song.artist),
          audioUrl: audioUrl,
          duration: song.durationSeconds || 210,
          durationFormatted: song.duration || '3:30',
          playCount: song.playCount || 0,
          likeCount: song.likeCount || 0
        };
        
        console.log('准备播放的歌曲数据:', songData);
        
        // 7. 使用Vuex存储当前歌曲（如果可用）
        if (this.$store && this.$store.dispatch) {
          try {
            await this.$store.dispatch('playSong', songData);
          } catch (vuexError) {
            console.error('Vuex播放失败:', vuexError);
          }
        }
        
        // 8. 跳转到播放页面
        this.$router.push({
          path: `/player/${song.id}`,
          query: {
            songData: JSON.stringify(songData),
            source: 'search',
            timestamp: Date.now()
          }
        });
        
        this.$message.success(`正在播放: ${song.name}`);
        
      } catch (error) {
        console.error('播放失败:', error);
        this.$message.error('播放失败: ' + (error.message || '未知错误'));
      }
    },
    
    // 获取默认歌曲封面
    getDefaultCover(artist) {
      if (!artist) return 'https://picsum.photos/60/60?random=default';
      const hash = this.stringHash(artist);
      return `https://picsum.photos/60/60?random=${hash % 100}`;
    },
    
    // 获取默认歌手头像
    getDefaultAvatar(artistName) {
      if (!artistName) return 'https://picsum.photos/100/100?random=avatar';
      const hash = this.stringHash(artistName);
      return `https://picsum.photos/100/100?random=avatar${hash % 100}`;
    },
    
    // 获取默认专辑封面
    getDefaultAlbumCover(albumName) {
      if (!albumName) return 'https://picsum.photos/150/150?random=album';
      const hash = this.stringHash(albumName);
      return `https://picsum.photos/150/150?random=album${hash % 100}`;
    },
    
    // 字符串哈希函数
    stringHash(str) {
      if (!str) return 0;
      let hash = 0;
      for (let i = 0; i < str.length; i++) {
        const char = str.charCodeAt(i);
        hash = ((hash << 5) - hash) + char;
        hash = hash & hash; // Convert to 32bit integer
      }
      return Math.abs(hash);
    },
    
    // 转换歌曲数据
    transformSong(song) {
      const likedSongs = JSON.parse(localStorage.getItem('likedSongs') || '[]');
      return {
        id: song.id,
        name: song.name,
        artist: song.artist,
        cover: song.cover || this.getDefaultCover(song.artist),
        duration: song.duration || '3:30',
        durationSeconds: song.durationSeconds || 210,
        liked: likedSongs.some(s => s.id === song.id),
        playCount: song.playCount || 0,
        likeCount: song.likeCount || 0,
        audioUrl: song.audioUrl,
        album: song.album
      };
    },
    
    // 转换歌手数据
    transformArtist(artist) {
      return {
        id: artist.id,
        name: artist.name,
        avatar: artist.avatar || this.getDefaultAvatar(artist.name),
        fans: artist.fans || '0 粉丝',
        songCount: artist.songCount || 0
      };
    },
    
    // 转换专辑数据
    transformAlbum(album) {
      return {
        id: album.id,
        name: album.name,
        artist: album.artist,
        cover: album.cover || this.getDefaultAlbumCover(album.name),
        year: album.year || '2023',
        songCount: album.songCount || 0
      };
    },
    
    // 转换歌单数据
    transformPlaylist(playlist) {
      return {
        id: playlist.id,
        title: playlist.title,
        description: playlist.description,
        coverUrl: playlist.coverUrl || this.getDefaultPlaylistCover(),
        songCount: playlist.songCount,
        playCount: playlist.playCount,
        liked: playlist.liked || false
      };
    },
    
    // 获取默认歌单封面
    getDefaultPlaylistCover() {
      return 'https://picsum.photos/200/200?random=' + Math.floor(Math.random() * 100);
    },
    
    // 设置默认的活动标签页
    setDefaultActiveTab() {
      const tabOrder = ['songs', 'artists', 'albums', 'playlists'];
      for (const tab of tabOrder) {
        if (this.hasResults(tab)) {
          this.activeTab = tab;
          break;
        }
      }
    },
    
    // 检查是否有结果
    hasResults(tabType) {
      switch(tabType) {
        case 'songs': return this.songs.length > 0;
        case 'artists': return this.artists.length > 0;
        case 'albums': return this.albums.length > 0;
        case 'playlists': return this.playlists.length > 0;
        default: return false;
      }
    },
    
    // 获取标签页结果数量
    getTabCount(tabType) {
      switch(tabType) {
        case 'songs': return this.songs.length;
        case 'artists': return this.artists.length;
        case 'albums': return this.albums.length;
        case 'playlists': return this.playlists.length;
        default: return 0;
      }
    },
    
    // 歌单收藏/取消收藏
    async togglePlaylistLike(playlist) {
      if (!this.currentUserId) {
        this.$message.warning('请先登录');
        return;
      }
      try {
        const response = await axios.post('/api/playlists/like', null, {
          params: {
            userId: this.currentUserId,
            playlistId: playlist.id
          }
        });
        if (response.data.success) {
          playlist.liked = response.data.liked;
          this.$message.success(playlist.liked ? '已收藏歌单' : '已取消收藏');
        }
      } catch (error) {
        console.error('收藏歌单失败:', error);
        this.$message.error('操作失败');
      }
    },
    
    // 查看歌单详情
    viewPlaylist(playlist) {
      this.$router.push(`/playlist/${playlist.id}`);
    },
    
    // 格式化播放次数
    formatPlayCount(count) {
      if (!count) return '0';
      if (count >= 100000000) {
        return (count / 100000000).toFixed(1) + '亿';
      } else if (count >= 10000) {
        return (count / 10000).toFixed(1) + '万';
      }
      return count;
    },
    
    // 获取搜索建议
    async fetchSuggestions(keyword) {
      if (keyword.length < 2) return;
      
      try {
        const response = await axios.get('/api/music/search/suggest', {
          params: {
            keyword: keyword,
            limit: 5
          }
        });
        
        if (response.data.success) {
          this.suggestions = response.data.data || [];
        }
      } catch (error) {
        console.error('获取搜索建议失败:', error);
        this.suggestions = [];
      }
    },
    
    // 选择搜索建议
    selectSuggestion(suggestion) {
      this.searchQuery = suggestion;
      this.performSearch();
    },
    
    // 隐藏建议框
    hideSuggestions() {
      setTimeout(() => {
        this.showSuggestions = false;
      }, 200);
    },
    
    // 加载热门搜索
    async loadHotSearches() {
      try {
        const response = await axios.get('/api/music/search/hot', {
          params: {
            limit: 6
          }
        });
        
        if (response.data.success) {
          this.hotSearches = response.data.data.map((item, index) => ({
            name: item.name,
            type: item.type,
            artist: item.artist,
            rank: index + 1
          }));
        }
      } catch (error) {
        console.error('加载热门搜索失败:', error);
        this.hotSearches = [];
      }
    },
    
    clearSearch() {
      this.searchQuery = '';
      this.searchResults = null;
      this.songs = [];
      this.artists = [];
      this.albums = [];
      this.playlists = [];  // 新增
      this.suggestions = [];
      this.currentPlayingId = null;
    },
    
    addToSearchHistory(query) {
      const index = this.searchHistory.indexOf(query);
      if (index > -1) {
        this.searchHistory.splice(index, 1);
      }
      this.searchHistory.unshift(query);
      
      if (this.searchHistory.length > 10) {
        this.searchHistory = this.searchHistory.slice(0, 10);
      }
      
      this.saveSearchHistory();
    },
    
    removeHistoryItem(index) {
      this.searchHistory.splice(index, 1);
      this.saveSearchHistory();
    },
    
    async clearAllHistory() {
      try {
        // 如果用户已登录，调用API清空搜索历史
        if (this.currentUserId) {
          await axios.delete('/api/music/search/history', {
            params: {
              userId: this.currentUserId
            }
          });
        }
        
        // 同时清空本地搜索历史
        this.searchHistory = [];
        localStorage.removeItem('musicSearchHistory');
        this.$message.success('已清空搜索历史');
      } catch (error) {
        console.error('清空搜索历史失败:', error);
        // 本地清空
        this.searchHistory = [];
        localStorage.removeItem('musicSearchHistory');
        this.$message.success('已清空本地搜索历史');
      }
    },
    
    searchFromHistory(query) {
      this.searchQuery = query;
      this.performSearch();
    },
    
    searchFromHot(item) {
      this.searchQuery = item.name;
      this.performSearch();
    },
    
    loadSearchHistory() {
      try {
        const history = localStorage.getItem('musicSearchHistory');
        if (history) {
          this.searchHistory = JSON.parse(history);
        }
      } catch (e) {
        console.error('加载搜索历史失败:', e);
        this.searchHistory = [];
      }
    },
    
    saveSearchHistory() {
      try {
        localStorage.setItem('musicSearchHistory', JSON.stringify(this.searchHistory));
      } catch (e) {
        console.error('保存搜索历史失败:', e);
      }
    },
    
    async toggleLike(song) {
      // 确保用户已登录
      if (!this.currentUserId) {
        this.$message.warning('请先登录');
        return;
      }
      
      try {
        const response = await axios.post('/api/music/like', null, {
          params: {
            userId: this.currentUserId,
            songId: song.id
          }
        });
        
        if (response.data.success) {
          song.liked = response.data.liked;
          this.$message.success(response.data.liked ? `已收藏 ${song.name}` : `已取消收藏 ${song.name}`);
          
          // 更新本地存储的收藏列表
          this.updateLocalLikedSongs(song);
        }
      } catch (error) {
        console.error('点赞操作失败:', error);
        this.$message.error('操作失败，请稍后重试');
      }
    },
    
    viewArtist(artist) {
      this.$message.info(`查看歌手: ${artist.name}`);
      // 这里可以根据需要跳转到歌手详情页
      // this.$router.push(`/artist/${artist.id}`);
    },
    
    viewAlbum(album) {
      this.$message.info(`查看专辑: ${album.name}`);
      // 这里可以根据需要跳转到专辑详情页
    },
    
    // 更新本地存储的收藏歌曲列表
    updateLocalLikedSongs(song) {
      try {
        const savedLikedSongs = localStorage.getItem('likedSongs') || '[]';
        let likedSongsList = JSON.parse(savedLikedSongs);
        
        if (song.liked) {
          // 添加到收藏列表
          if (!likedSongsList.some(item => item.id === song.id)) {
            likedSongsList.push({
              id: song.id,
              name: song.name,
              artist: song.artist,
              cover: song.cover
            });
          }
        } else {
          // 从收藏列表中移除
          likedSongsList = likedSongsList.filter(item => item.id !== song.id);
        }
        
        localStorage.setItem('likedSongs', JSON.stringify(likedSongsList));
      } catch (error) {
        console.error('更新本地收藏列表失败:', error);
      }
    }
  }
};
</script>

<style scoped>
.search-view {
  min-height: 100vh;
  background-color: var(--color-bg-primary);
  color: var(--color-text-primary);
}

/* 页面标题样式 */
.page-header {
  text-align: center;
  padding: 40px 20px 20px;
}

.page-title {
  font-size: 2.5rem;
  font-weight: 800;
  background: var(--gradient-primary);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  margin: 0 0 12px;
  letter-spacing: -0.5px;
}

.page-subtitle {
  font-size: 1.1rem;
  color: var(--color-text-secondary);
  margin: 0;
  font-weight: 400;
}

/* 居中搜索框 */
.centered-search-section {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 150px;
  padding: 20px;
  background: transparent;
  position: relative;
}

.search-container {
  max-width: 600px;
  width: 100%;
  position: relative;
}

.search-input {
  border-radius: 25px;
  height: 48px;
  font-size: 15px;
  border: 2px solid #e0e0e0;
  transition: all 0.3s ease;
}

.search-input:hover {
  border-color: #409eff;
}

.search-input:focus-within {
  border-color: #409eff;
}

/* 搜索按钮样式 */
.search-input :deep(.el-input-group__append) {
  background-color: var(--color-primary);
  border: none;
  border-radius: 0 25px 25px 0;
  padding: 0 20px;
  transition: all 0.3s ease;
}

.search-input :deep(.el-input-group__append:hover) {
  background-color: var(--color-primary-dark);
  transform: translateY(-1px);
}

.search-input :deep(.el-input-group__append:active) {
  transform: translateY(0);
}

.search-input :deep(.el-input-group__append .el-button) {
  background: transparent;
  border: none;
  color: var(--color-white);
  font-weight: 600;
  font-size: 15px;
  padding: 0 16px;
  height: 100%;
}

.search-input :deep(.el-input-group__append .el-button:hover) {
  background: rgba(255, 255, 255, 0.1);
}

.search-input :deep(.el-input-group__append .el-button:active) {
  background: rgba(255, 255, 255, 0.2);
}

.search-input :deep(.el-input__inner) {
  border: none;
  border-radius: 25px 0 0 25px;
  padding-left: 20px;
  font-size: 15px;
  background: white;
}

.search-input :deep(.el-input__inner::placeholder) {
  color: #999;
  font-size: 14px;
}

/* 搜索建议下拉框样式 */
.suggestions-dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  background: var(--color-bg-primary);
  border: 1px solid var(--glass-border);
  border-radius: 8px;
  margin-top: 4px;
  box-shadow: var(--glass-shadow);
  z-index: 1000;
  max-height: 300px;
  overflow-y: auto;
  backdrop-filter: blur(var(--glass-blur));
}

.suggestion-item {
  padding: 12px 16px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 10px;
  transition: all 0.3s ease;
  color: var(--color-text-primary);
}

.suggestion-item:hover,
.suggestion-item.hovered {
  background: var(--color-bg-secondary);
}

.suggestion-item i {
  color: var(--color-text-secondary);
  font-size: 14px;
}

.suggestion-item span {
  font-size: 14px;
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 搜索内容 */
.search-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 30px 20px;
}

.search-section {
  margin-bottom: 40px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.section-title {
  font-size: 1.5rem;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0;
}

.clear-history {
  color: var(--color-text-secondary);
  background: none;
  border: none;
  cursor: pointer;
  font-size: 14px;
  transition: color 0.3s ease;
}

.clear-history:hover {
  color: var(--color-primary);
}

/* 搜索历史 */
.history-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.history-tag {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: var(--gradient-card);
  border: 1px solid var(--glass-border);
  border-radius: 20px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s ease;
  backdrop-filter: blur(var(--glass-blur));
}

.history-tag:hover {
  background-color: var(--color-primary);
  color: var(--color-white);
  transform: translateY(-2px);
}

.history-tag .el-icon-close {
  font-size: 12px;
  opacity: 0.7;
  transition: opacity 0.3s ease;
}

.history-tag:hover .el-icon-close {
  opacity: 1;
}

/* 热门搜索 */
.hot-search-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 16px;
}

.hot-search-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: var(--gradient-card);
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
  backdrop-filter: blur(var(--glass-blur));
}

.hot-search-item:hover {
  transform: translateY(-2px);
  box-shadow: var(--glass-shadow);
}

.hot-rank {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background-color: var(--color-border);
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  font-size: 14px;
}

.top-rank {
  background-color: var(--color-primary);
  color: var(--color-white);
}

.hot-info {
  flex: 1;
}

.hot-info h4 {
  margin: 0 0 4px 0;
  color: var(--color-text-primary);
  font-size: 16px;
}

.hot-info p {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 14px;
}

.hot-trend {
  color: var(--color-success);
  font-size: 18px;
}

/* 搜索结果 */
.search-results {
  animation: fadeIn 0.5s ease;
}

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

.results-header {
  margin-bottom: 30px;
}

.results-header-top {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 8px;
}

.back-button {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background-color: var(--color-bg-secondary);
  color: var(--color-text-primary);
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s ease;
}

.back-button:hover {
  background-color: var(--color-border);
  transform: translateX(-2px);
}

.results-title {
  font-size: 1.8rem;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0;
}

.results-count {
  color: var(--color-text-secondary);
  font-size: 14px;
}

/* 结果标签页 */
.results-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 30px;
  border-bottom: 1px solid var(--color-border);
  padding-bottom: 8px;
}

.tab-button {
  position: relative;
  padding: 8px 20px;
  background: none;
  border: none;
  color: var(--color-text-secondary);
  cursor: pointer;
  border-radius: 6px;
  transition: all 0.3s ease;
  font-size: 14px;
  font-weight: 500;
}

.tab-button.active {
  background-color: var(--color-primary);
  color: var(--color-white);
}

.tab-button:hover:not(.active) {
  background-color: var(--color-bg-secondary);
  color: var(--color-text-primary);
}

.tab-count {
  position: absolute;
  top: -8px;
  right: -8px;
  background: var(--color-warning);
  color: white;
  font-size: 12px;
  padding: 2px 6px;
  border-radius: 10px;
  min-width: 18px;
  text-align: center;
}

.tab-button.active .tab-count {
  background: white;
  color: var(--color-primary);
}

/* 无结果提示 */
.no-results {
  text-align: center;
  padding: 60px 20px;
  color: var(--color-text-secondary);
}

.no-results i {
  font-size: 48px;
  margin-bottom: 16px;
  color: var(--color-border);
}

.no-results h3 {
  margin: 0 0 8px 0;
  font-size: 18px;
  color: var(--color-text-secondary);
}

.no-results p {
  margin: 0;
  font-size: 14px;
  color: var(--color-text-muted);
}

/* 歌曲结果 */
.song-item {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  background: var(--gradient-card);
  border: 1px solid var(--glass-border);
  border-radius: 8px;
  margin-bottom: 8px;
  transition: all 0.3s ease;
  backdrop-filter: blur(var(--glass-blur));
}

.song-item:hover {
  transform: translateX(4px);
  box-shadow: var(--glass-shadow);
}

.song-rank {
  width: 30px;
  text-align: center;
  font-weight: 600;
  color: var(--color-text-secondary);
  font-size: 14px;
}

.play-button-container {
  margin: 0 10px;
}

.play-button {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background-color: var(--color-primary);
  border: none;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s ease;
}

.play-button:hover {
  background-color: var(--color-primary-dark);
  transform: scale(1.1);
}

.play-button.playing {
  background-color: var(--color-success);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.1);
  }
  100% {
    transform: scale(1);
  }
}

.play-button i {
  font-size: 16px;
}

.song-cover {
  width: 50px;
  height: 50px;
  border-radius: 8px;
  overflow: hidden;
  margin: 0 16px;
}

.song-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.song-info {
  flex: 1;
}

.song-name {
  margin: 0 0 4px 0;
  color: var(--color-text-primary);
  font-size: 16px;
  font-weight: 600;
}

.song-artist {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 14px;
}

.song-duration {
  color: var(--color-text-secondary);
  margin: 0 20px;
  font-size: 14px;
  min-width: 40px;
}

.song-play-count {
  color: var(--color-text-secondary);
  margin: 0 20px;
  font-size: 14px;
  min-width: 60px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.song-actions {
  display: flex;
  gap: 12px;
}

.action-icon {
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: all 0.3s ease;
  font-size: 18px;
}

.action-icon:hover {
  color: var(--color-primary);
  transform: scale(1.1);
}

.action-icon.el-icon-star-on {
  color: #ff0000;
}

/* 歌手结果 */
.artists-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
}

.artist-card {
  background: var(--gradient-card);
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  padding: 20px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;
  backdrop-filter: blur(var(--glass-blur));
}

.artist-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--glass-shadow);
}

.artist-avatar {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  overflow: hidden;
  margin: 0 auto 16px;
  border: 3px solid var(--color-border);
}

.artist-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.artist-info h4 {
  margin: 0 0 8px 0;
  color: var(--color-text-primary);
  font-size: 16px;
  font-weight: 600;
}

.artist-info p {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 14px;
}

/* 专辑结果 */
.albums-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 24px;
}

.album-card {
  background: var(--gradient-card);
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s ease;
  backdrop-filter: blur(var(--glass-blur));
}

.album-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--glass-shadow);
}

.album-cover {
  width: 100%;
  padding-top: 100%;
  position: relative;
  overflow: hidden;
}

.album-cover img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.album-info {
  padding: 16px;
}

.album-info h4 {
  margin: 0 0 8px 0;
  color: var(--color-text-primary);
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.album-info p {
  margin: 0 0 4px 0;
  color: var(--color-text-secondary);
  font-size: 12px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.album-year {
  color: var(--color-text-muted);
  font-size: 11px;
}

/* 歌单结果 */
.playlists-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 24px;
  margin-top: 20px;
}

.playlist-card {
  background: var(--gradient-card);
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s ease;
  backdrop-filter: blur(var(--glass-blur));
}

.playlist-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--glass-shadow);
}

.playlist-cover {
  position: relative;
  width: 100%;
  padding-top: 100%;
  overflow: hidden;
}

.playlist-cover img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.play-count {
  position: absolute;
  bottom: 8px;
  right: 8px;
  background: rgba(0, 0, 0, 0.6);
  color: white;
  padding: 4px 8px;
  border-radius: 20px;
  font-size: 12px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.playlist-info {
  padding: 12px;
}

.playlist-info h4 {
  margin: 0 0 6px 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.playlist-info p {
  margin: 0 0 12px 0;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.like-btn {
  background: none;
  border: 1px solid var(--color-border);
  border-radius: 20px;
  padding: 4px 12px;
  font-size: 12px;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: all 0.3s ease;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.like-btn:hover {
  background: var(--color-primary);
  color: white;
  border-color: var(--color-primary);
}

.like-btn.liked {
  background: var(--color-primary);
  color: white;
  border-color: var(--color-primary);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .search-container {
    padding: 0 16px;
  }
  
  .hot-search-grid {
    grid-template-columns: 1fr;
  }
  
  .artists-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .albums-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .song-item {
    padding: 12px;
  }
  
  .song-cover {
    margin: 0 12px;
  }
  
  .song-duration {
    margin: 0 12px;
  }
  
  .song-play-count {
    display: none;
  }
}

@media (max-width: 480px) {
  .search-content {
    padding: 20px 16px;
  }
  
  .artists-grid {
    grid-template-columns: 1fr;
  }
  
  .albums-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .results-tabs {
    flex-wrap: wrap;
  }
  
  .tab-button {
    flex: 1;
    min-width: calc(50% - 4px);
    text-align: center;
  }
}
</style>