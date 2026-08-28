<template>
  <div>
    <div class="music-detail-container" v-if="musician">
      <!-- 主内容区 -->
      <main class="main-content">
        <!-- 音乐人头部信息 -->
        <section class="artist-hero">
          <div class="hero-overlay"></div>
          <div class="hero-wave"></div>
          
          <div class="hero-content">
            <div class="artist-profile">
              <div class="artist-avatar" data-aos="fade-right">
                <img :src="musician.avatar || getDefaultAvatar(musician.id)" :alt="musician.name">
              </div>
              <div class="artist-info" data-aos="fade-left">
                <h1 class="artist-name">{{ musician.name }}</h1>
                <p class="artist-bio">音乐人</p>
                
                <!-- 合作方信息 -->
                <div class="partner-info" v-if="contractInfo && contractInfo.length > 0">
                  <div class="partner-list">
                    <span
                      v-for="contract in contractInfo"
                      :key="contract.id"
                      class="partner-tag"
                    >
                      {{ contract.partner }}
                    </span>
                  </div>
                </div>
                
                <div class="artist-actions">
                  <button class="play-all-btn" @click="playAllSongs" v-if="songs.length > 0">
                    <i class="fa fa-play"></i>
                    <span>播放全部</span>
                  </button>
                  <div class="creator-actions" v-if="isCurrentUserMusician">

                    <button class="upload-btn" @click="uploadNewSong">
                      <i class="fa fa-upload"></i>
                      <span>上传歌曲</span>
                    </button>
                  </div>

                </div>
              </div>
            </div>
          </div>
        </section>
        
        <!-- 内容区域 -->
        <section class="content-section">
          <div class="container">
            <div class="content-wrapper">
              <!-- 左侧：关于音乐人 -->
              <div class="content-left">
                <!-- 导航标签 -->
                <div class="content-nav" data-aos="fade-up">
                  <button 
                    :class="{ active: activeTab === 'songs' }" 
                    @click="activeTab = 'songs'"
                  >
                    <i class="fa fa-music"></i>
                    歌曲
                  </button>
                  <button 
                    :class="{ active: activeTab === 'about' }" 
                    @click="activeTab = 'about'"
                  >
                    <i class="fa fa-info-circle"></i>
                    关于
                  </button>
                  <button 
                    :class="{ active: activeTab === 'top-songs' }" 
                    @click="activeTab = 'top-songs'"
                  >
                    <i class="fa fa-fire"></i>
                    热门
                  </button>
                </div>
                
                <!-- 歌曲标签内容 -->
                <div v-if="activeTab === 'songs'" data-aos="fade-up">
                  <div class="content-card">
                    <h2 class="section-title">
                      <i class="fa fa-music"></i>
                      全部歌曲
                    </h2>
                    <div class="songs-list" v-if="songs.length > 0">
                      <div 
                        class="song-item" 
                        v-for="(song, index) in songs" 
                        :key="song.id"
                        @click="playSong(song)"
                      >
                        <img class="song-cover" :src="song.coverUrl || getDefaultCover(song.id)" :alt="song.songName" />
                        <div class="song-rank">{{ index + 1 }}</div>
                        <div class="song-info">
                          <h3 class="song-title">{{ song.songName }}</h3>
                          <p class="song-meta">{{ musician.name }}</p>
                        </div>
                        <div class="song-duration">{{ formatDuration(song.duration) }}</div>
                        <button class="play-song-btn" @click.stop="playSong(song)">
                          <i class="el-icon-video-play"></i>
                        </button>
                      </div>
                    </div>
                    <div v-else class="empty-content">
                      <p>暂无歌曲</p>
                    </div>
                  </div>
                </div>
                
                <!-- 热门歌曲标签内容 -->
                <div v-if="activeTab === 'top-songs'" data-aos="fade-up">
                  <div class="content-card">
                    <h2 class="section-title">
                      <i class="fa fa-fire"></i>
                      热门歌曲
                    </h2>
                    <div class="songs-list" v-if="topSongs.length > 0">
                      <div 
                        class="song-item" 
                        v-for="(song, index) in topSongs" 
                        :key="song.id"
                        @click="playSong(song)"
                      >
                        <img class="song-cover" :src="song.coverUrl || getDefaultCover(song.id)" :alt="song.songName" />
                        <div class="song-rank">{{ index + 1 }}</div>
                        <div class="song-info">
                          <h3 class="song-title">{{ song.songName }}</h3>
                          <p class="song-meta">{{ musician.name }}</p>
                        </div>
                        <div class="song-duration">{{ formatDuration(song.duration) }}</div>
                        <button class="play-song-btn" @click.stop="playSong(song)">
                          <i class="el-icon-video-play"></i>
                        </button>
                      </div>
                    </div>
                    <div v-else class="empty-content">
                      <p>暂无热门歌曲</p>
                    </div>
                  </div>
                </div>
                
                <!-- 关于标签内容 -->
                <div v-if="activeTab === 'about'" data-aos="fade-up">
                  <div class="content-card">
                    <h2 class="section-title">
                      <i class="fa fa-info-circle"></i>
                      关于 {{ musician.name }}
                    </h2>
                    
                    <div class="info-section" v-if="musician.created">
                      <h3><i class="fa fa-user"></i> 基本信息</h3>
                      <div class="info-grid">
                        <div class="info-item">
                          <span class="info-label">加入时间：</span>
                          <span class="info-value">{{ formatDate(musician.created) }}</span>
                        </div>
                        <div class="info-item">
                          <span class="info-label">粉丝数量：</span>
                          <span class="info-value">{{ formatNumber(musician.fans || 0) }}</span>
                        </div>
                        <div class="info-item">
                          <span class="info-label">歌曲数量：</span>
                          <span class="info-value">{{ musician.songs || 0 }}</span>
                        </div>
                        <div class="info-item">
                          <span class="info-label">最后更新：</span>
                          <span class="info-value">{{ formatDate(musician.updated) }}</span>
                        </div>
                      </div>
                    </div>
                    
                    <!-- 合作方信息 -->
                    <div class="info-section" v-if="contractInfo && contractInfo.length > 0">
                      <h3><i class="fa fa-handshake-o"></i> 合作方</h3>
                      <div class="partner-list">
                        <span
                          v-for="contract in contractInfo"
                          :key="contract.id"
                          class="partner-tag"
                        >
                          {{ contract.partner }}
                        </span>
                      </div>
                    </div>
                    <div v-else-if="contractInfo !== null && contractInfo.length === 0" class="empty-content">
                      <p>暂无合作方信息</p>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 右侧：相似音乐人 -->
              <div class="content-right">
<!-- 相似音乐人 -->
                <div class="sidebar-card" v-if="similarMusicians.length > 0" data-aos="fade-up" data-aos-delay="100">
                  <div class="sidebar-header">
                    <h3 class="sidebar-title">
                      <i class="el-icon-user"></i>
                      相似音乐人
                    </h3>
                    <button class="refresh-btn" @click="refreshSimilarMusicians">
                      <i class="el-icon-refresh"></i>
                    </button>
                  </div>
                  <div class="similar-artists">
                    <div 
                      class="similar-card" 
                      v-for="artist in displayedSimilarMusicians" 
                      :key="artist.id"
                      @click="goToArtist(artist.id)"
                    >
                      <img :src="artist.avatar || getDefaultAvatar(artist.id)" class="similar-avatar" :alt="artist.name">
                      <div class="similar-info">
                        <h4 class="similar-name">{{ artist.name }}</h4>
                      </div>
                    </div>
                  </div>
                </div>
                
                <!-- 热门歌曲 -->
                <div class="sidebar-card" data-aos="fade-up" data-aos-delay="200">
                  <h3 class="sidebar-title">
                    <i class="fa fa-fire"></i>
                    热门歌曲
                  </h3>
                  <div class="top-songs-sidebar">
                    <div class="top-song" v-for="(song, index) in topSongs.slice(0, 5)" :key="song.id" @click="playSong(song)">
                      <img class="top-song-cover" :src="song.coverUrl || getDefaultCover(song.id)" :alt="song.songName" />
                      <div class="song-rank-sm">{{ index + 1 }}</div>
                      <div class="song-info-sm">
                        <h4>{{ song.songName }}</h4>

                      </div>
                      <button class="play-btn-sm" @click.stop="playSong(song)">
                        <i class="el-icon-video-play"></i>
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>
      </main>

    </div>
    <div v-else-if="loading" class="loading-container">
      <div class="loading-spinner"></div>
      <p>加载中...</p>
    </div>
    <div v-else class="error-container">
      <div class="error-icon">
        <i class="fa fa-exclamation-triangle"></i>
      </div>
      <p>音乐人不存在或已删除</p>
      <button class="back-btn" @click="$router.push('/musicians')">返回音乐人列表</button>
    </div>


  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'MusicDetail',
  data() {
    return {
      activeTab: 'songs',
      musician: null,
      songs: [],
      topSongs: [],
      similarMusicians: [],
      loading: true,
      totalPlays: 0,
      maintainDetail: false,
      contractInfo: null,  // 存储版权合同信息
      refreshSeed: 0 // 用于触发相似音乐人随机刷新
    };
  },
  created() {
    this.loadMusicianDetail();
    this.initAOS();
  },
  beforeUnmount() {
    // 清理AOS
  },
  watch: {
    '$route.params.id': {
      handler() {
        this.loadMusicianDetail();
      },
      immediate: false
    }
  },
  computed: {
    currentPlaylist() {
      return this.activeTab === 'top-songs' ? this.topSongs : this.songs;
    },
    isCurrentUserMusician() {
      try {
        const userData = localStorage.getItem('userInfo');
        if (userData) {
          const userInfo = JSON.parse(userData);
          const userId = (userInfo.userid || userInfo.id).toString();
          
          // 调试信息
          console.log('用户信息:', userInfo);
          console.log('当前用户ID:', userId);
          console.log('音乐人信息:', this.musician);
          
          // 尝试不同的字段名来匹配用户ID，确保都转换为字符串比较
          const result = this.musician && (
            (this.musician.userId || '').toString() === userId ||
            (this.musician.user_id || '').toString() === userId ||
            (this.musician.id || '').toString() === userId
          );
          
          console.log('是否为当前用户的音乐人页面:', result);
          return result;
        }
      } catch (error) {
        console.error('判断当前用户是否为音乐人失败:', error);
      }
      return false;
    },
    // 随机选择3个相似音乐人
    displayedSimilarMusicians() {
      // 确保使用refreshSeed作为依赖，Vue会追踪这个响应式数据的变化
      const seed = this.refreshSeed;
      
      console.log('=== 刷新相似音乐人 ===');
      console.log('刷新种子值:', seed);
      console.log('相似音乐人总数:', this.similarMusicians ? this.similarMusicians.length : 0);
      console.log('原始相似音乐人列表:', this.similarMusicians ? this.similarMusicians.map(m => m.name) : []);
      
      if (!this.similarMusicians || this.similarMusicians.length <= 3) {
        console.log('相似音乐人数量不足3个，直接返回');
        return this.similarMusicians;
      }
      
      // 深拷贝数组以避免修改原数据
      const shuffled = [...this.similarMusicians];
      
      // 直接使用JavaScript内置的随机函数，确保每次都有不同的结果
      // 实现Fisher-Yates洗牌算法
      for (let i = shuffled.length - 1; i > 0; i--) {
        // 生成0到i之间的随机索引
        const j = Math.floor(Math.random() * (i + 1));
        // 交换元素
        [shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]];
      }
      
      // 打印随机后的结果
      console.log('随机后的相似音乐人:', shuffled.slice(0, 3).map(m => m.name));
      
      // 返回前3个
      return shuffled.slice(0, 3);
    }
  },
  methods: {

    
    async loadContractInfo() {
      try {
        const response = await fetch(`/api/contract/musician/${this.musician.id}`);
        const result = await response.json();
        if (result.success) {
          this.contractInfo = result.data;
        } else {
          this.contractInfo = [];
        }
      } catch (error) {
        console.error('获取版权信息出错:', error);
        this.contractInfo = [];
      }
    },
    

    
    async playSong(song) {
      console.log('=== 开始播放歌曲 ===');
      console.log('点击的歌曲对象:', song);
      console.log('歌曲ID:', song.id);
      console.log('歌曲名称:', song.songName || song.name);
      console.log('原始音频URL:', song.audioUrl);
      console.log('音乐人名称:', this.musician.name);
      
      try {
        // === 调试：检查所有可能的用户存储位置 ===
        console.log('=== 调试用户信息 ===');
        console.log('localStorage user:', localStorage.getItem('user'));
        console.log('localStorage userId:', localStorage.getItem('userId'));
        console.log('localStorage userInfo:', localStorage.getItem('userInfo'));
        console.log('sessionStorage userId:', sessionStorage.getItem('userId'));
        
        // === 增强用户ID获取逻辑（与推荐页面保持一致）===
        let userId = null;
        
        // 1. 先尝试从localStorage的user对象中获取用户ID
        const userStr = localStorage.getItem('user');
        if (userStr) {
          try {
            const user = JSON.parse(userStr);
            console.log('从localStorage的user对象获取:', user);
            
            // 检查各种可能的ID字段
            if (user.id) {
              userId = user.id;
              console.log('从user.id获取的用户ID:', userId);
            } else if (user.userId) {
              userId = user.userId;
              console.log('从user.userId获取的用户ID:', userId);
            } else if (user.user_id) {
              userId = user.user_id;
              console.log('从user.user_id获取的用户ID:', userId);
            }
          } catch (e) {
            console.error('解析user信息失败:', e);
          }
        }
        
        // 2. 从localStorage的userId字段获取
        if (!userId) {
          userId = localStorage.getItem('userId');
          if (userId) {
            console.log('从localStorage的userId字段获取的用户ID:', userId);
          }
        }
        
        // 3. 从sessionStorage获取
        if (!userId) {
          userId = sessionStorage.getItem('userId');
          if (userId) {
            console.log('从sessionStorage获取的用户ID:', userId);
          }
        }
        
        // 4. 从cookie获取
        if (!userId) {
          const cookies = document.cookie.split(';');
          for (let cookie of cookies) {
            const [name, value] = cookie.trim().split('=');
            if (name === 'userId') {
              userId = value;
              console.log('从cookie获取的用户ID:', userId);
              break;
            }
          }
        }
        
        // 5. 从路由参数获取
        if (!userId && this.$route.params.userId) {
          userId = this.$route.params.userId;
          console.log('从路由参数获取的用户ID:', userId);
        }
        
        // 6. 从URL查询参数获取
        if (!userId && this.$route.query.userId) {
          userId = this.$route.query.userId;
          console.log('从URL查询参数获取的用户ID:', userId);
        }
        
        // 7. 最后尝试从userInfo获取（原始方式）
        if (!userId) {
          const userData = localStorage.getItem('userInfo');
          if (userData) {
            try {
              const userInfo = JSON.parse(userData);
              userId = userInfo.userid || userInfo.id;
              console.log('从userInfo获取的用户ID:', userId);
            } catch (error) {
              console.error('解析userInfo失败:', error);
            }
          }
        }
        
        // 8. 检查是否有特定的测试用户（用于开发）
        if (!userId) {
          const testUserId = localStorage.getItem('testUserId');
          if (testUserId) {
            userId = testUserId;
            console.log('使用测试用户ID:', userId);
          }
        }
        
        console.log('最终获取的用户ID:', userId);
        
        if (!userId) {
          console.warn('用户未登录，仅播放不记录历史');
          // 提示用户登录
          this.$message.warning('请先登录以记录播放历史');
        }
        
        // 2. 确保音频URL存在
        let audioUrl = song.audioUrl;
        
        if (!audioUrl || audioUrl.trim() === '') {
          console.warn('歌曲音频URL为空，使用默认测试音频');
          audioUrl = this.getDefaultAudioUrl(song.id);
        }
        
        // 3. 检查音频URL是否有效
        if (!audioUrl || audioUrl.trim() === '') {
          console.error('音频URL无效，无法播放');
          alert('歌曲音频文件不存在，无法播放');
          return;
        }
        
        console.log('最终使用的音频URL:', audioUrl);
        
        // === 确保播放计数记录成功 ===
        // 4. 记录播放历史（如果有用户登录）
        if (userId) {
          try {
            console.log('开始记录播放历史，用户ID:', userId, '歌曲ID:', song.id);
            
            // 使用与推荐页面完全一致的axios调用方式
            const response = await axios.post('/api/music/play', null, {
              params: {
                userId: userId,
                songId: song.id
              }
            });
            
            console.log('播放历史记录成功:', response.data);
            
            // 如果API返回成功，更新本地播放次数显示
            if (response.data.success && response.data.data) {
              // 在歌曲列表中更新播放次数
              const songIndex = this.songs.findIndex(s => s.id === song.id);
              if (songIndex !== -1) {
                this.songs[songIndex].playCount = (this.songs[songIndex].playCount || 0) + 1;
              }
              
              // 在热门歌曲列表中更新播放次数
              const topSongIndex = this.topSongs.findIndex(s => s.id === song.id);
              if (topSongIndex !== -1) {
                this.topSongs[topSongIndex].playCount = (this.topSongs[topSongIndex].playCount || 0) + 1;
              }
              
              // 更新总播放量
              this.totalPlays = (this.totalPlays || 0) + 1;
              
              this.$message.success(`播放记录已保存，播放次数+1`);
            }
            
          } catch (playError) {
            console.warn('记录播放历史失败，但不影响播放:', playError);
            // 不中断播放流程，仅记录警告
            this.$message.warning('播放记录保存失败，但不影响播放');
          }
        } else {
          console.log('用户未登录，跳过播放历史记录');
        }
        
        // 5. 构建播放数据
        const playData = {
          id: song.id,
          name: song.songName || song.name || '未知歌曲',
          artist: this.musician.name || '未知歌手',
          album: song.album || '',
          cover: song.coverUrl || this.getDefaultCover(song.id),
          audioUrl: audioUrl,
          duration: song.duration || 180,
          liked: song.isLiked || false
        };
        
        console.log('构建的播放数据:', playData);
        
        // 6. 构建播放列表数据
        const playlistData = {
          playlistName: `${this.musician.name}的歌曲`,
          songs: this.currentPlaylist.map(s => ({
            id: s.id,
            name: s.songName || s.name || '未知歌曲',
            artist: this.musician.name,
            cover: s.coverUrl || this.getDefaultCover(s.id),
            audioUrl: s.audioUrl || audioUrl,
            duration: s.duration || 180,
            isLiked: s.isLiked || false
          }))
        };
        
        console.log('播放列表数据:', playlistData);
        
        // 7. 跳转到播放器页面
        this.$router.push({
          name: 'Player',
          query: {
            songData: JSON.stringify(playData),
            playlistData: JSON.stringify(playlistData),
            source: 'musician',
            timestamp: Date.now()
          }
        });
        
        console.log('跳转到播放器完成');
        
      } catch (error) {
        console.error('播放歌曲失败:', error);
        alert('播放失败，请稍后重试。错误信息：' + error.message);
      }
    },
    
    // 播放全部歌曲
    async playAllSongs() {
      if (this.currentPlaylist.length === 0) {
        alert('没有歌曲可以播放');
        return;
      }
      
      // 播放第一首歌曲
      await this.playSong(this.currentPlaylist[0]);
    },
    
    goToArtist(artistId) {
      this.$router.push(`/musician/${artistId}`);
    },
    
    // 刷新相似音乐人
    refreshSimilarMusicians() {
      console.log('=== 点击刷新按钮 ===');
      // 更新随机种子，触发computed重新计算
      this.refreshSeed = Math.floor(Math.random() * 1000000);
      console.log('新的种子值:', this.refreshSeed);
      // 添加随机参数确保每次获取不同的相似音乐人
      this.loadMusicianDetail(true);
    },
    
    async loadMusicianDetail(refreshSimilar = false) {
      console.log('=== 加载音乐人详情 ===');
      console.log('刷新标志:', refreshSimilar);
      this.loading = true;
      const musicianId = this.$route.params.id;
      
      try {
        const userData = localStorage.getItem('userInfo');
        let userId = null;
        if (userData) {
          const userInfo = JSON.parse(userData);
          userId = userInfo.userid || userInfo.id;
        }
        
        const headers = {};
        if (userId) {
          headers['userid'] = userId.toString();
        }
        
        // 加载音乐人详情，添加随机参数确保刷新时获取不同的相似音乐人
        const timestamp = Date.now();
        const url = refreshSimilar 
          ? `/api/musician/detail/${musicianId}?refresh=${timestamp}` 
          : `/api/musician/detail/${musicianId}`;
        
        console.log('请求URL:', url);
        
        const detailResponse = await fetch(url, {
          // 添加缓存控制，确保每次都从服务器获取最新数据
          cache: 'no-cache',
          headers: {
            ...headers,
            'Cache-Control': 'no-cache, no-store, must-revalidate',
            'Pragma': 'no-cache',
            'Expires': '0'
          }
        });
        
        if (!detailResponse.ok) {
          if (detailResponse.status === 404) {
            this.musician = null;
            return;
          }
          throw new Error('请求失败');
        }
        
        const data = await detailResponse.json();
        console.log('=== 服务器返回数据 ===');
        console.log('返回的相似音乐人数量:', data.similarMusicians ? data.similarMusicians.length : 0);
        console.log('返回的相似音乐人列表:', data.similarMusicians ? data.similarMusicians.map(m => m.name) : []);
        
        this.musician = data.musician;
        this.songs = data.songs || [];
        this.topSongs = data.topSongs || [];
        this.similarMusicians = data.similarMusicians || [];
        
        // 打印音乐人对象结构，查看用户ID字段名
        console.log('音乐人对象结构:', this.musician);
        
        // 计算总播放量
        this.totalPlays = this.songs.reduce((sum, song) => sum + (song.playCount || 0), 0);
        
        console.log('加载音乐人详情成功:', {
          musician: this.musician,
          songsCount: this.songs.length,
          topSongsCount: this.topSongs.length,
          totalPlays: this.totalPlays
        });
        
        // 检查歌曲数据
        if (this.songs.length > 0) {
          console.log('第一首歌曲数据:', this.songs[0]);
          console.log('歌曲audioUrl:', this.songs[0].audioUrl);
        }
        
        // 加载合同信息
        if (this.musician && this.musician.id) {
          this.loadContractInfo();
        }
        
      } catch (error) {
        console.error('获取音乐人详情失败:', error);
        this.musician = null;
      } finally {
        this.loading = false;
      }
    },
    

    
    openSocial(platform) {
      const platforms = {
        weibo: `https://weibo.com/search?q=${encodeURIComponent(this.musician.name)}`,
        instagram: `https://instagram.com/explore/tags/${encodeURIComponent(this.musician.name)}`,
        youtube: `https://youtube.com/results?search_query=${encodeURIComponent(this.musician.name)}`
      };
      
      if (platforms[platform]) {
        window.open(platforms[platform], '_blank');
      } else if (platform === 'wechat') {
        alert('请打开微信扫描分享');
      }
    },
    
    formatNumber(num) {
      if (num >= 100000000) {
        return (num / 100000000).toFixed(1) + '亿';
      }
      if (num >= 10000) {
        return (num / 10000).toFixed(1) + '万';
      }
      return num.toString();
    },
    
    formatDuration(seconds) {
      if (!seconds) return '0:00';
      const mins = Math.floor(seconds / 60);
      const secs = Math.floor(seconds % 60);
      return `${mins}:${secs < 10 ? '0' + secs : secs}`;
    },
    
    formatDate(dateStr) {
      if (!dateStr) return '未知';
      try {
        const date = new Date(dateStr);
        return date.toLocaleDateString('zh-CN', {
          year: 'numeric',
          month: 'long',
          day: 'numeric'
        });
      } catch (e) {
        return dateStr;
      }
    },
    
    formatDateShort(dateStr) {
      if (!dateStr) return '未知';
      try {
        const date = new Date(dateStr);
        const now = new Date();
        const diffYears = now.getFullYear() - date.getFullYear();
        
        if (diffYears > 0) {
          return `${diffYears}年前`;
        }
        
        const diffMonths = now.getMonth() - date.getMonth();
        if (diffMonths > 0) {
          return `${diffMonths}月前`;
        }
        
        const diffDays = now.getDate() - date.getDate();
        if (diffDays > 0) {
          return `${diffDays}天前`;
        }
        
        return '今天';
      } catch (e) {
        return dateStr;
      }
    },
    

    
    uploadNewSong() {
      this.$message.success('进入上传歌曲页面');
      // 这里可以跳转到上传歌曲页面
    },
    
    getDefaultAvatar(id) {
      return `https://source.unsplash.com/random/200x200/?portrait,singer&seed=${id}`;
    },
    
    // 获取默认音频URL（用于测试）
    getDefaultAudioUrl(songId) {
      // 这里使用一个公开可访问的测试音频
      const testAudios = [
        'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3',
        'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3',
        'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3'
      ];
      
      // 基于songId选择测试音频，确保一致性
      const index = (songId || 0) % testAudios.length;
      return testAudios[index];
    },
    
    // 获取默认封面图片
    getDefaultCover(songId) {
      return `https://source.unsplash.com/random/100x100/?music,album&seed=${songId}`;
    },
    
    initAOS() {
      if (typeof AOS !== 'undefined') {
        /* eslint-disable-next-line no-undef */
        AOS.init({
          duration: 800,
          easing: 'ease-out',
          once: true
        });
      }
    },
    
    // 新增缺失的toggleMaintainDetail方法
    toggleMaintainDetail() {
      this.maintainDetail = !this.maintainDetail;
    },
    
    // 新增playMusic方法，用于处理可能存在的错误调用
    playMusic(song) {
      // 这个方法是为了解决错误信息中提到的playMusic方法不存在的问题
      // 它会调用现有的playSong方法，确保功能正常工作
      console.warn('调用了playMusic方法，已重定向到playSong方法');
      this.playSong(song);
    }
  }
};
</script>

<style scoped>
/* 全局样式 */
.music-detail-container {
  background-color: #FFFFFF;
  color: #1A1A2E;
  font-family: 'Inter', system-ui, sans-serif;
  min-height: 100vh;
  display: flex;
  position: relative;
}

/* 主内容区 */
.main-content {
  flex: 1;
  margin-left: 0;
  position: relative;
}

/* 音乐人头图 */
.artist-hero {
  height: 60vh;
  position: relative;
  overflow: hidden;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.hero-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.3);
  z-index: 1;
}

.hero-wave {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  height: 100px;
  background: url('data:image/svg+xml;utf8,<svg viewBox="0 0 1440 320" xmlns="http://www.w3.org/2000/svg"><path fill="%23FFFFFF" fill-opacity="1" d="M0,224L48,213.3C96,203,192,181,288,181.3C384,181,480,203,576,202.7C672,203,768,181,864,181.3C960,181,1056,203,1152,202.7C1248,203,1344,181,1392,170.7L1440,160L1440,320L1392,320C1344,320,1248,320,1152,320C1056,320,960,320,864,320C768,320,672,320,576,320C480,320,384,320,288,320C192,320,96,320,48,320L0,320Z"></path></svg>');
  background-size: 1440px 100px;
  animation: wave 10s linear infinite;
  z-index: 2;
}

@keyframes wave {
  0% { background-position-x: 0; }
  100% { background-position-x: 1440px; }
}

.hero-content {
  position: relative;
  z-index: 3;
  height: 100%;
  display: flex;
  align-items: center;
  padding: 0 40px;
}

.artist-profile {
  display: flex;
  align-items: center;
  gap: 40px;
  max-width: 1200px;
  margin: 0 auto;
  width: 100%;
}

.artist-avatar {
  width: 240px;
  height: 240px;
  border-radius: 50%;
  overflow: hidden;
  border: 4px solid rgba(255, 255, 255, 0.3);
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.5);
  flex-shrink: 0;
}

.artist-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.artist-info {
  color: white;
}

.artist-name {
  font-size: 48px;
  font-weight: bold;
  margin-bottom: 8px;
  color: white;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.artist-bio {
  font-size: 20px;
  color: #E0E7FF;
  margin-bottom: 16px;
  font-weight: 500;
}

.artist-description {
  font-size: 16px;
  color: #E5E7EB;
  margin-bottom: 24px;
  max-width: 600px;
}

.artist-actions {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}

.artist-actions button {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 24px;
  border-radius: 25px;
  font-size: 16px;
  font-weight: 500;
  border: none;
  cursor: pointer;
  transition: all 0.3s;
}

.play-all-btn {
  background: #6366F1;
  color: white;
}

.play-all-btn:hover {
  background: #4F46E5;
  transform: translateY(-2px);
  box-shadow: 0 10px 20px rgba(99, 102, 241, 0.3);
}

/* 创作者操作按钮样式 */
.creator-actions {
  display: flex;
  gap: 12px;
}

.edit-btn {
  background: #3B82F6;
  color: white;
}

.edit-btn:hover {
  background: #2563EB;
  transform: translateY(-2px);
  box-shadow: 0 10px 20px rgba(59, 130, 246, 0.3);
}

.upload-btn {
  background: #22C55E;
  color: white;
}

.upload-btn:hover {
  background: #16A34A;
  transform: translateY(-2px);
  box-shadow: 0 10px 20px rgba(34, 197, 94, 0.3);
}

/* 内容区域 */
.content-section {
  padding: 20px;
  max-width: 1400px;
  margin: 0 auto;
}

.container {
  max-width: 1400px;
  margin: 0 auto;
}

.content-wrapper {
  display: grid;
  grid-template-columns: 1fr 350px;
  gap: 40px;
  padding: 20px 0;
}

/* 导航标签 */
.content-nav {
  display: flex;
  gap: 8px;
  margin-bottom: 30px;
  background: #F8F9FA;
  border-radius: 12px;
  padding: 8px;
}

.content-nav button {
  flex: 1;
  padding: 12px 24px;
  background: transparent;
  border: none;
  color: #94A3B8;
  font-size: 16px;
  font-weight: 500;
  border-radius: 8px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: all 0.3s;
}

.content-nav button:hover {
  color: #6366F1;
  background: rgba(99, 102, 241, 0.1);
}

.content-nav button.active {
  background: rgba(139, 92, 246, 0.2);
  color: #8B5CF6;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
}

/* 内容卡片 */
.content-card {
  background: #FFFFFF;
  border-radius: 16px;
  padding: 24px;
  margin-bottom: 30px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  border: 1px solid #E9ECEF;
  overflow: hidden;
}

.section-title {
  font-size: 24px;
  font-weight: 600;
  margin-bottom: 24px;
  color: #1A1A2E;
  display: flex;
  align-items: center;
  gap: 12px;
}

.section-title i {
  color: #FF2A6D;
}

/* 歌曲列表 */
.songs-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.song-item {
  display: flex;
  align-items: center;
  padding: 16px;
  border-radius: 8px;
  background: rgba(248, 249, 250, 0.8);
  cursor: pointer;
  transition: all 0.3s;
  margin-bottom: 8px;
  gap: 16px;
}

.song-cover {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
}

.song-item:hover {
  background: rgba(139, 92, 246, 0.1);
  transform: translateX(4px);
}

.song-rank {
  width: 40px;
  font-size: 18px;
  font-weight: 600;
  color: #94A3B8;
  text-align: center;
}

.song-info {
  flex: 1;
  padding: 0 16px;
}

.song-title {
  font-size: 16px;
  font-weight: 500;
  margin-bottom: 4px;
  color: #1A1A2E;
}

.song-meta {
  font-size: 14px;
  color: #6C757D;
}

.song-duration {
  font-size: 14px;
  color: #94A3B8;
  width: 60px;
  text-align: right;
}

.play-song-btn {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: rgba(139, 92, 246, 0.2);
  border: none;
  color: #8B5CF6;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
  opacity: 1;
}

.song-item:hover .play-song-btn {
  background: #8B5CF6;
  color: white;
}

.play-song-btn:hover {
  background: #8B5CF6;
  color: white;
  transform: scale(1.1);
}

/* 关于内容 */
.about-content {
  color: #333333;
  line-height: 1.6;
  margin-bottom: 30px;
}

.info-section {
  margin-bottom: 30px;
}

.info-section h3 {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 16px;
  color: #1A1A2E;
  display: flex;
  align-items: center;
  gap: 8px;
}

.info-section h3 i {
  color: #6366F1;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.info-item {
  background: #F8F9FA;
  padding: 12px;
  border-radius: 8px;
}

.info-label {
  color: #6C757D;
  font-size: 14px;
}

.info-value {
  color: #1A1A2E;
  font-size: 14px;
  font-weight: 500;
}

/* 合作方信息 */
.partner-info {
  margin: 16px 0;
}

.partner-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.partner-tag {
  background: rgba(255, 255, 255, 0.2);
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 14px;
  color: white;
  border: 1px solid rgba(255, 255, 255, 0.3);
  transition: all 0.3s;
  backdrop-filter: blur(10px);
}

.partner-tag:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: translateY(-2px);
}

/* 关于标签页的合作方样式 */
.info-section .partner-list {
  gap: 12px;
  margin-top: 12px;
}

.info-section .partner-tag {
  background: #F8F9FA;
  padding: 8px 16px;
  color: #6366F1;
  border: 1px solid #E9ECEF;
  backdrop-filter: none;
}

.info-section .partner-tag:hover {
  background: rgba(99, 102, 241, 0.1);
}

.social-section {
  margin-top: 30px;
}

.social-section h3 {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 16px;
  color: #1A1A2E;
  display: flex;
  align-items: center;
  gap: 8px;
}

.social-section h3 i {
  color: #6366F1;
}

.social-links {
  display: flex;
  gap: 16px;
}

.social-link {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  background: #F8F9FA;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #6366F1;
  font-size: 20px;
  text-decoration: none;
  transition: all 0.3s;
}

.social-link:hover {
  background: rgba(99, 102, 241, 0.2);
  color: #6366F1;
  transform: translateY(-3px);
}

/* 右侧边栏 */
.sidebar-card {
  background: #FFFFFF;
  border-radius: 16px;
  padding: 20px;
  margin-bottom: 30px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  border: 1px solid #E9ECEF;
}

.sidebar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.sidebar-title {
  font-size: 18px;
  font-weight: 600;
  color: #1A1A2E;
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
}

.sidebar-title i {
  color: #6366F1;
}

.refresh-btn {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(99, 102, 241, 0.1);
  border: none;
  color: #6366F1;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
}

.refresh-btn:hover {
  background: rgba(99, 102, 241, 0.2);
  transform: rotate(180deg);
}

/* 统计数据 */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.stat-item {
  background: #F8F9FA;
  border-radius: 12px;
  padding: 20px;
  text-align: center;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #6366F1;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  color: #6C757D;
}

/* 相似音乐人 */
.similar-artists {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.similar-card {
  display: flex;
  align-items: center;
  padding: 12px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s;
}

.similar-card:hover {
  background: rgba(255, 255, 255, 0.1);
  transform: translateX(4px);
}

.similar-avatar {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  object-fit: cover;
  margin-right: 12px;
}

.similar-info {
  flex: 1;
}

.similar-name {
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 2px;
  color: #1A1A2E;
}

.similar-bio {
  font-size: 12px;
  color: #6366F1;
  margin-bottom: 2px;
}

.similar-stats {
  font-size: 12px;
  color: #6C757D;
}

/* 热门歌曲侧边栏 */
.top-songs-sidebar {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.top-song {
  display: flex;
  align-items: center;
  padding: 12px;
  background: rgba(248, 249, 250, 0.8);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  gap: 12px;
}

.top-song:hover {
  background: rgba(255, 42, 109, 0.1);
}

.top-song-cover {
  width: 40px;
  height: 40px;
  border-radius: 6px;
  object-fit: cover;
  flex-shrink: 0;
}

.song-rank-sm {
  width: 30px;
  height: 30px;
  background: rgba(255, 42, 109, 0.2);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
  color: #FF2A6D;
  flex-shrink: 0;
}

.song-info-sm {
  flex: 1;
}

.song-info-sm h4 {
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 2px;
  color: #1A1A2E;
}

.song-info-sm p {
  font-size: 12px;
  color: #6C757D;
}

.play-btn-sm {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: rgba(255, 42, 109, 0.2);
  border: none;
  color: #FF2A6D;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
  flex-shrink: 0;
}

.play-btn-sm:hover {
  background: #FF2A6D;
  color: white;
  transform: scale(1.1);
}

/* 音频播放器 */
.audio-player {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  height: 80px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  border-top: 1px solid rgba(223, 227, 235, 0.8);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 40px;
  z-index: 40;
  transform: translateY(100%);
  transition: transform 0.3s ease;
}

.audio-player.active {
  transform: translateY(0);
}

.player-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.now-playing-cover {
  width: 56px;
  height: 56px;
  border-radius: 8px;
  overflow: hidden;
}

.now-playing-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.now-playing-info h4 {
  font-size: 16px;
  font-weight: 500;
  color: #1A1A2E;
  margin-bottom: 4px;
}

.now-playing-info p {
  font-size: 14px;
  color: #6C757D;
}

.player-center {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  flex: 1;
  max-width: 600px;
}

.player-controls {
  display: flex;
  align-items: center;
  gap: 24px;
}

.control-btn {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: transparent;
  border: none;
  color: #94A3B8;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
}

.control-btn:hover {
  color: #F5F5F5;
  background: rgba(255, 255, 255, 0.1);
}

.control-btn i.active {
  color: #FF2A6D;
}

.play-pause-btn {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: #FF2A6D;
  border: none;
  color: white;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
}

.play-pause-btn:hover {
  background: #e0245f;
  transform: scale(1.1);
}

.progress-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}

.progress-track {
  flex: 1;
  height: 4px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 2px;
  cursor: pointer;
  position: relative;
}

.progress-fill {
  position: absolute;
  top: 0;
  left: 0;
  height: 100%;
  background: #FF2A6D;
  border-radius: 2px;
}

.current-time,
.total-time {
  font-size: 12px;
  color: #6C757D;
  min-width: 40px;
}

.player-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.volume-control {
  display: flex;
  align-items: center;
  gap: 8px;
}

.volume-control i {
  color: #94A3B8;
  font-size: 16px;
}

.volume-track {
  width: 80px;
  height: 4px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 2px;
  cursor: pointer;
  position: relative;
}

.volume-fill {
  position: absolute;
  top: 0;
  left: 0;
  height: 100%;
  background: #05D9E8;
  border-radius: 2px;
}

/* 加载状态 */
.loading-container,
.error-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: #FFFFFF;
  color: #1A1A2E;
}

.loading-spinner {
  width: 50px;
  height: 50px;
  border: 3px solid rgba(255, 255, 255, 0.1);
  border-top: 3px solid #FF2A6D;
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin-bottom: 20px;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.error-icon {
  width: 80px;
  height: 80px;
  background: rgba(255, 42, 109, 0.1);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 20px;
}

.error-icon i {
  font-size: 40px;
  color: #FF2A6D;
}

.error-container p {
  font-size: 18px;
  margin-bottom: 20px;
  color: #6C757D;
}

.back-btn {
  padding: 12px 30px;
  background: #FF2A6D;
  color: white;
  border: none;
  border-radius: 25px;
  font-size: 16px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s;
}

.back-btn:hover {
  background: #e0245f;
  transform: translateY(-2px);
}

.empty-content {
  text-align: center;
  padding: 60px 20px;
  color: #94A3B8;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .content-wrapper {
    grid-template-columns: 1fr;
  }
  
  .content-left {
    order: 2;
  }
  
  .content-right {
    order: 1;
  }
}

@media (max-width: 1024px) {
  .artist-profile {
    flex-direction: column;
    text-align: center;
    gap: 30px;
  }
  
  .artist-avatar {
    width: 180px;
    height: 180px;
  }
  
  .artist-name {
    font-size: 36px;
  }
  
  .artist-description {
    max-width: 100%;
  }
}

@media (max-width: 768px) {
  .content-section {
    padding: 16px;
  }
  
  .content-wrapper {
    padding: 10px 0;
    gap: 20px;
  }
  
  .artist-hero {
    height: 50vh;
  }
  
  .hero-content {
    padding: 0 16px;
  }
  
  .artist-avatar {
    width: 140px;
    height: 140px;
  }
  
  .artist-name {
    font-size: 28px;
  }
  
  .artist-bio {
    font-size: 18px;
  }
  
  .artist-actions {
    justify-content: center;
  }
  
  .info-grid {
    grid-template-columns: 1fr;
    gap: 12px;
  }
  
  .social-links {
    justify-content: center;
  }
  
  .artist-name {
    font-size: 28px;
  }
  
  .artist-bio {
    font-size: 16px;
  }
  
  .artist-actions {
    justify-content: center;
  }
  
  .audio-player {
    flex-direction: column;
    height: auto;
    padding: 20px;
    gap: 16px;
  }
  
  .player-center {
    order: 1;
    width: 100%;
  }
  
  .player-left,
  .player-right {
    width: 100%;
    justify-content: center;
  }
}

@media (max-width: 480px) {
  .artist-hero {
    height: 40vh;
  }
  
  .artist-avatar {
    width: 100px;
    height: 100px;
    border-width: 2px;
  }
  
  .artist-name {
    font-size: 24px;
  }
  
  .artist-description {
    font-size: 14px;
  }
  
  .artist-actions button {
    padding: 10px 20px;
    font-size: 14px;
  }
  
  .content-card {
    padding: 20px;
  }
  
  .content-nav {
    flex-direction: column;
  }
  
  .info-grid {
    grid-template-columns: 1fr;
  }
  
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .audio-player {
    left: 0;
  }
}

/* 自定义滚动条 */
::-webkit-scrollbar {
  width: 8px;
}

::-webkit-scrollbar-track {
  background: #FFFFFF;
}

::-webkit-scrollbar-thumb {
  background: #6366F1;
  border-radius: 4px;
}

::-webkit-scrollbar-thumb:hover {
  background: #4F46E5;
}
/* 模态框样式 */
.modal-mask {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-color: rgba(0, 0, 0, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}
.modal-container {
  background: #fff;
  border-radius: 16px;
  width: 500px;
  max-width: 90%;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.2);
  overflow: hidden;
}
.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #eee;
}
.modal-header h3 {
  margin: 0;
  font-size: 1.25rem;
  font-weight: 600;
}
.close-btn {
  background: none;
  border: none;
  font-size: 24px;
  cursor: pointer;
  color: #999;
}
.close-btn:hover {
  color: #333;
}
.modal-body {
  padding: 24px;
}
.modal-body textarea {
  width: 100%;
  padding: 12px;
  border: 1px solid #ddd;
  border-radius: 8px;
  font-family: inherit;
  font-size: 1rem;
  resize: vertical;
}
.modal-footer {
  padding: 16px 24px;
  border-top: 1px solid #eee;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
.cancel-btn, .save-btn {
  padding: 8px 20px;
  border-radius: 30px;
  border: none;
  cursor: pointer;
  font-weight: 500;
}
.cancel-btn {
  background: #f1f3f5;
  color: #555;
}
.save-btn {
  background: #6366F1;
  color: white;
}
.save-btn:hover {
  background: #4f46e5;
}
</style>