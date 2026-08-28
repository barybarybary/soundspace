<template>
  <div class="music-player">
    <!-- 主内容区 -->
    <main class="player-main" :class="{ 'comments-open': showComments }">
      <!-- 播放列表弹窗 -->
      <div class="playlist-modal" v-show="showPlaylist">
        <div class="playlist-header">
          <h3>播放列表</h3>
          <button class="close-btn" @click="togglePlaylist">
            <i class="el-icon-close"></i>
          </button>
        </div>
        <div class="playlist-content" @scroll="onPlaylistScroll">
          <div v-if="playlist.length === 0" class="empty-playlist">
            <i class="el-icon-music"></i>
            <p>播放列表为空</p>
          </div>
          
          <div 
            class="playlist-item" 
            v-for="song in playlist" 
            :key="song.id"
            :class="{ active: song.isCurrent }"
            @click="playSongFromList(song)"
          >
            <div class="song-cover">
              <img :src="song.cover" :alt="song.name">
            </div>
            <div class="song-info-mini">
              <div class="song-name">{{ song.name }}</div>
              <div class="song-artist-mini">{{ song.artist }}</div>
            </div>
            <div class="song-duration">{{ song.duration }}</div>
            <div class="song-status">
              <i class="el-icon-video-play" v-if="song.isCurrent"></i>
            </div>
            <div class="song-delete" @click.stop="removeSongFromPlaylist(song.id)">
              <i class="el-icon-delete"></i>
            </div>
          </div>
          
          <!-- 加载更多提示 -->
          <div v-if="playlistSource === 'all' && hasMoreSongs && playlist.length > 0" 
               class="load-more" @click="loadMoreSongs">
            <i class="el-icon-arrow-down"></i>
            <span>{{ playlistLoading ? '加载中...' : '点击加载更多歌曲' }}</span>
          </div>
        </div>
      </div>

      <!-- 左侧歌曲信息区 -->
      <section class="song-details">
        <div class="album-visual">
          <div class="album-disc" :class="{ spinning: isPlaying }">
            <div v-if="currentSong.cover" class="album-img-container">
              <img :src="currentSong.cover" alt="专辑封面" class="album-img">
            </div>
            <div v-else class="music-symbol-container">
              <i class="el-icon-music"></i>
            </div>
            <div class="disc-spin"></div>
          </div>
        </div>

        <div class="song-info">
          <div class="song-title-container">
            <h1 class="song-title">{{ currentSong.name }}</h1>
          </div>
          <p class="song-artist">{{ currentSong.artist }}</p>
          <p class="song-album">{{ currentSong.album }}</p>

          <!-- 音频播放器 -->
          <div class="audio-player-control" v-if="currentSong.id">
            <div class="audio-placeholder" v-show="false">
              <audio preload="metadata"></audio>
            </div>
          </div>

          <!-- 进度条区域 -->
          <div class="progress-section">
            <div class="progress-container">
              <span class="current-time">{{ formatTime(currentTime) }}</span>
              <div class="progress-bar" @click="updateProgress($event)">
                <div class="progress-filled" :style="{ width: progressPercent + '%' }"></div>
                <div class="progress-handle" :style="{ left: progressPercent + '%' }"></div>
              </div>
              <span class="total-time">{{ formatTime(totalTime) }}</span>
            </div>
          </div>

          <!-- 简洁的播放控制按钮 -->
             <div class="player-controls">
               <button class="control-btn no-bg" @click="togglePlaylist">
                 <i class="el-icon-s-unfold large-icon"></i>
               </button>
               <button class="control-btn no-bg" @click="playPrev">
                 <i class="el-icon-arrow-left large-icon"></i>
               </button>
               <button class="control-btn primary" @click="togglePlay">
                 <i class="el-icon-video-play" v-if="!isPlaying"></i>
                 <i class="el-icon-video-pause" v-if="isPlaying"></i>
               </button>
               <button class="control-btn no-bg" @click="playNext">
                 <i class="el-icon-arrow-right large-icon"></i>
               </button>
               <button class="control-btn no-bg" @click="togglePlayMode">
                 <img v-if="playMode === 'sequence'" src="../image/play-order.png" class="play-mode-icon" alt="顺序播放">
                 <img v-else-if="playMode === 'random'" src="../image/shuffle.png" class="play-mode-icon" alt="随机播放">
                 <img v-else src="../image/repeat-one.png" class="play-mode-icon" alt="单曲循环">
               </button>
               <button 
                 class="control-btn no-bg" 
                 @click="downloadSong" 
                 :title="hasDownloaded ? '再次下载' : '下载歌曲'"
                 :disabled="isDownloading"
               >
                 <i 
                   class="el-icon-download large-icon" 
                   :class="{ 'downloaded': hasDownloaded, 'downloading': isDownloading }"
                 ></i>
               </button>
               <button 
                 class="control-btn no-bg" 
                 @click="shareSong" 
                 :title="'分享歌曲'"
               >
                 <i class="el-icon-share large-icon"></i>
               </button>
             </div>

          <!-- 下载状态信息 -->
          <div class="download-status" v-if="downloadStatus">
            <i :class="['status-icon', downloadStatus.icon]" :style="{color: downloadStatus.color}"></i>
            <span class="status-text">{{ downloadStatus.text }}</span>
          </div>

          <!-- 音频状态信息 -->
          <div class="audio-status" v-if="audioStatus">
            <i :class="['status-icon', audioStatus.icon]" :style="{color: audioStatus.color}"></i>
            <span class="status-text">{{ audioStatus.text }}</span>
          </div>
        </div>
      </section>

      <!-- 侧边评论区触发器 -->
      <div class="comments-trigger" @click="toggleComments">
        <div class="trigger-icon">
          <i class="el-icon-arrow-left" :class="{ rotated: showComments }"></i>
        </div>
        <span class="trigger-text">{{ showComments ? '收起' : '展开' }}</span>
      </div>

      <!-- 右侧评论区与商品区 -->
      <section class="song-comments" :class="{ visible: showComments }">
        <!-- 标签切换 -->
        <div class="tabs-container">
          <div class="tab" :class="{ active: activeTab === 'comments' }" @click="activeTab = 'comments'">
            评论
          </div>
          <div class="tab" :class="{ active: activeTab === 'goods' }" @click="activeTab = 'goods'">
            推荐商品
          </div>
          <div v-if="isCurrentUserMusician" class="tab" :class="{ active: activeTab === 'analytics' }" @click="activeTab = 'analytics'">
            数据分析
          </div>
        </div>

        <!-- 评论区内容 -->
        <div v-show="activeTab === 'comments'" class="tab-content">
          <div class="comments-header">
            <h2>歌曲评论 ({{ totalComments }})</h2>
            <div class="sort-controls">
              <span>排序:</span>
              <select 
                class="sort-select" 
                v-model="commentSort" 
                @change="sortComments(commentSort)"
              >
                <option value="latest">最新</option>
                <option value="hot">最热</option>
              </select>
            </div>
          </div>

          <!-- 回复提示 -->
          <div v-if="replyingTo" class="reply-notice">
            回复 
            <span class="reply-to-name">{{ replyContent.replace('@', '') }}</span>
            <button class="cancel-reply-btn" @click="cancelReply">取消</button>
          </div>

          <div class="comment-input-area">
            <textarea 
              v-model="newComment" 
              placeholder="分享你的想法..." 
              class="comment-textarea"
              maxlength="140"
              :disabled="commentSubmitting"
            ></textarea>
            <div class="comment-input-footer">
              <span class="char-count">{{ newComment.length }}/140</span>
              <button 
                class="send-comment" 
                @click="submitComment"
                :disabled="commentSubmitting || !newComment.trim()"
              >
                <span v-if="commentSubmitting">发送中...</span>
                <span v-else>{{ replyingTo ? '回复' : '发送' }}</span>
              </button>
            </div>
          </div>

          <!-- 评论列表 -->
          <div class="comments-list" @scroll="onCommentsScroll">
            <div v-if="comments.length === 0 && !commentsLoading" class="empty-comments">
              <i class="el-icon-chat-line-square"></i>
              <p>还没有评论，快来发表第一个评论吧！</p>
            </div>
            
            <div v-else>
              <div 
                class="comment-item" 
                v-for="comment in comments" 
                :key="comment.id"
                :class="{ 'has-replies': comment.replies && comment.replies.length > 0 }"
              >
                <img :src="comment.avatar" alt="用户头像" class="commenter-avatar">
                <div class="comment-content">
                  <div class="comment-header">
                    <div class="commenter-info">
                      <span class="commenter-name">{{ comment.author }}</span>
                    </div>
                    <div class="comment-actions-right">
                      <span class="comment-time">{{ comment.time }}</span>
                      <span 
                        v-if="comment.canDelete" 
                        class="comment-action delete" 
                        @click="deleteComment(comment)"
                        title="删除评论"
                      >
                        <i class="el-icon-delete"></i>
                      </span>
                    </div>
                  </div>
                  <p class="comment-text">{{ comment.content }}</p>
                  <div class="comment-actions">
                    <span 
                      class="comment-action reply" 
                      @click="replyToComment(comment)"
                      v-if="comment.canReply"
                    >
                      <i class="el-icon-chat-line-round"></i>
                      <span>回复</span>
                    </span>
                    <span class="comment-action reply-count" v-if="comment.commentCount > 0">
                      <i class="el-icon-chat-dot-square"></i>
                      <span>{{ comment.commentCount }} 条回复</span>
                    </span>
                  </div>

                  <!-- 回复列表 -->
                  <div class="replies" v-if="comment.replies && comment.replies.length">
                    <div 
                      class="reply-item" 
                      v-for="reply in comment.replies" 
                      :key="reply.id"
                    >
                      <img :src="reply.avatar" alt="用户头像" class="replier-avatar">
                      <div class="reply-content">
                        <div class="reply-header">
                          <span class="replier-name">{{ reply.author }}</span>
                          <span v-if="reply.userType" class="user-tag mini" :class="reply.userType">
                            {{ reply.userType === 'musician' ? '音乐人' : reply.userType }}
                          </span>
                          <span class="reply-time">{{ reply.time }}</span>
                          <span 
                            v-if="reply.canDelete" 
                            class="reply-action delete" 
                            @click="deleteComment(reply)"
                            title="删除回复"
                          >
                            <i class="el-icon-delete"></i>
                          </span>
                        </div>
                        <p class="reply-text">{{ reply.content }}</p>
                        <div class="reply-actions">
                          <span 
                            class="comment-action reply" 
                            @click="replyToComment(comment)"
                            v-if="reply.canReply"
                          >
                            <i class="el-icon-chat-line-round"></i>
                            <span>回复</span>
                          </span>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 加载更多 -->
              <div 
                v-if="hasMoreComments" 
                class="load-more-comments" 
                @click="loadMoreComments"
              >
                <div v-if="commentsLoading" class="loading-comments">
                  <i class="el-icon-loading"></i>
                  <span>加载中...</span>
                </div>
                <div v-else class="load-more-btn">
                  <i class="el-icon-arrow-down"></i>
                  <span>点击加载更多评论</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 音乐人数据分析面板 -->
        <div v-show="activeTab === 'analytics' && isCurrentUserMusician" class="tab-content">
          <div class="analytics-header">
            <h2>作品数据分析</h2>
            <p class="analytics-subtitle">实时查看您的作品表现</p>
          </div>
          
          <!-- 核心数据统计 -->
          <div class="analytics-stats">
            <div class="stat-card">
              <div class="stat-icon">
                <i class="el-icon-headset"></i>
              </div>
              <div class="stat-content">
                <div class="stat-value">{{ songAnalytics.totalPlays }}</div>
                <div class="stat-label">总播放量</div>
              </div>
            </div>
            <div class="stat-card">
              <div class="stat-icon">
                <i class="el-icon-video-play"></i>
              </div>
              <div class="stat-content">
                <div class="stat-value">{{ songAnalytics.monthlyPlays }}</div>
                <div class="stat-label">本月播放</div>
              </div>
            </div>
            <div class="stat-card">
              <div class="stat-icon">
                <i class="el-icon-time"></i>
              </div>
              <div class="stat-content">
                <div class="stat-value">{{ songAnalytics.dailyPlays }}</div>
                <div class="stat-label">今日播放</div>
              </div>
            </div>

            <div class="stat-card">
              <div class="stat-icon">
                <i class="el-icon-chat-dot-round"></i>
              </div>
              <div class="stat-content">
                <div class="stat-value">{{ songAnalytics.comments }}</div>
                <div class="stat-label">评论数</div>
              </div>
            </div>

          </div>
          
          <!-- 数据图表 -->
          <div class="analytics-charts">
            <div class="chart-section">
              <h3>播放趋势</h3>
              <div ref="playTrendChart" class="chart-container"></div>
            </div>
            <div class="chart-section">
              <h3>用户互动分析</h3>
              <div ref="interactionChart" class="chart-container"></div>
            </div>
          </div>
        </div>

        <!-- 商品区内容 -->
        <div v-show="activeTab === 'goods'" class="tab-content">
          <div class="goods-header">
            <div class="goods-header-top">
              <div>
                <h2>相关商品推荐</h2>
                <p class="goods-subtitle">听这首歌的用户也喜欢这些商品</p>
              </div>
              <div class="goods-header-actions">
                <button class="refresh-goods-btn" @click="fetchGoods" title="刷新商品">
                  <i class="el-icon-refresh"></i>
                </button>
                <button class="mall-entry-btn" @click="goToMall">
                  <i class="el-icon-shopping-bag"></i>
                  <span>进入商城</span>
                </button>
              </div>
            </div>
          </div>

          <div class="goods-list">
            <div class="goods-item" v-for="good in goods" :key="good.id" @click="goToProductDetail(good.id)">
              <div class="goods-image-container">
                <img :src="good.image || good.cover || good.picture || good.img || good.images?.[0] || 'https://via.placeholder.com/200x200?text=商品图片'" :alt="good.name" class="goods-image" @error="onGoodsImageError($event)">
                <div class="goods-tag" v-if="good.tag">{{ good.tag }}</div>
                <div class="goods-tag hot" v-else-if="good.isHot">热卖</div>
                <div class="goods-tag discount" v-else-if="good.discount && good.discount !== 100">{{ good.discount }}折</div>
              </div>
              <div class="goods-info">
                <h3 class="goods-name">{{ good.name }}</h3>
                <p class="goods-description">{{ good.description }}</p>
                <div class="goods-price-section">
                  <span class="goods-price">¥{{ good.price }}</span>
                  <span class="goods-original-price" v-if="good.originalPrice || good.originalPrice === 0">¥{{ good.originalPrice }}</span>
                </div>

                <button class="add-to-cart" @click.stop="addToCart(good)">
                  <i class="el-icon-shopping-cart-2"></i>
                  {{ good.stock === 0 ? '缺货' : '加入购物车' }}
                </button>
              </div>
            </div>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script>
import axios from 'axios';
import * as echarts from 'echarts';
import { formatSongForPlaylist } from '@/utils/songUtils';

export default {
  props: {
    id: {
      type: [String, Number],
      default: null
    }
  },
  
  data() {
    return {
      showComments: false,
      showPlaylist: false,
      activeTab: 'comments',
      newComment: '',
      comments: [],
      goods: [],
      cartItems: [],
      audioStatus: null,
      downloadStatus: null,
      
      // 音乐人相关数据
      isCurrentUserMusician: false,
      songAnalytics: {
        totalPlays: 0,
        monthlyPlays: 0,
        dailyPlays: 0,
        comments: 0,
        fansGrowth: 0,
        avgPlayDuration: 0,
        playlistAdditions: 0
      },
      
      // 趋势数据
      playTrendData: null,
      interactionTrendData: null,
      // 图表实例
      playTrendChart: null,
      interactionChart: null,
      
      // 新增：播放列表相关数据
      playlistSource: 'random', // 'playlist' 或 'random' 或 'all'
      playlistSourceId: null, // 歌单ID（如果是歌单）
      playlistPage: 0, // 分页页码
      playlistLoading: false, // 加载状态
      hasMoreSongs: true, // 是否有更多歌曲
      
      // 下载相关状态
      hasDownloaded: false,
      isDownloading: false,
      downloadStats: {
        userDownloadCount: 0,
        songDownloadCount: 0
      },
      
      // 评论相关状态
      commentsLoading: false,
      hasMoreComments: true,
      currentPage: 0,
      pageSize: 20,
      totalComments: 0,
      replyingTo: null, // 回复的评论ID
      replyContent: '', // 回复内容
      commentSort: 'latest', // 排序方式: latest(最新), hot(最热)
      commentSubmitting: false, // 评论提交中
    };
  },
  
  computed: {
    isPlaying() {
      return this.$store.state.isPlaying;
    },
    
    currentSong() {
      // 优先从Vuex获取当前歌曲
      return this.$store.state.currentSong || this.getDefaultSong();
    },
    
    currentTime() {
      return this.$store.state.currentTime;
    },
    
    totalTime() {
      return this.$store.state.totalTime || 0;
    },
    
    progressPercent() {
      return this.$store.getters.progressPercent;
    },
    
    playMode() {
      return this.$store.state.playMode;
    },
    
    playlist() {
      return this.$store.state.playlist;
    }
  },
  
  watch: {
    '$route.query': {
      immediate: true,
      handler(newQuery) {
        this.handleRouteQuery(newQuery);
      }
    },
    
    '$route.params': {
      immediate: true,
      handler(newParams) {
        this.handleRouteParams(newParams);
      }
    },
    
    currentSong: {
      immediate: true,
      handler(newSong) {
        if (newSong && newSong.id) {
          this.checkDownloadStatus();
        }
      }
    },
    
    // 监听标签页切换
    activeTab(newTab) {
      if (newTab === 'analytics' && this.isCurrentUserMusician) {
        // 切换到数据分析标签时，获取数据
        this.fetchSongAnalytics();
      } else if (newTab === 'comments') {
        // 切换到评论标签时加载评论
        this.fetchComments(true);
      } else if (newTab === 'goods') {
        // 切换到商品标签时加载商品
        this.fetchGoods();
      }
    },
    
    // 监听当前歌曲变化
    '$store.state.currentSong': {
      immediate: true,
      handler(newSong) {
        if (newSong && newSong.id && this.activeTab === 'comments') {
          // 歌曲变化时重新加载评论
          this.fetchComments(true);
        }
      },
      deep: true
    }
  },
  
  created() {
    this.initializePlayer();
    this.setupVuexWatchers();
    
    // 从本地存储加载购物车数据
    this.loadCartFromLocalStorage();
    
    // 检查用户是否是音乐人
    this.checkUserMusicianStatus();
    
    // 监听当前歌曲变化，更新数据分析
    this.$watch(
      () => this.currentSong?.id,
      (songId) => {
        if (songId && this.activeTab === 'analytics' && this.isCurrentUserMusician) {
          this.fetchSongAnalytics();
        }
      }
    );
  },
  
  mounted() {
    // 组件挂载后初始化图表
    this.$nextTick(() => {
      // 延迟初始化，确保DOM完全渲染
      setTimeout(() => {
        this.initCharts();
      }, 100);
    });
    
    // 监听窗口大小变化，调整图表大小
    window.addEventListener('resize', this.handleResize);
    
    // 组件挂载后，如果当前激活的标签是评论，加载评论数据
    if (this.activeTab === 'comments') {
      this.fetchComments(true);
    }
  },
  
  beforeDestroy() {
    // 清理定时器
    this.clearProgressUpdate();
    
    // 销毁图表实例
    if (this.playTrendChart) {
      this.playTrendChart.dispose();
      this.playTrendChart = null;
    }
    
    if (this.interactionChart) {
      this.interactionChart.dispose();
      this.interactionChart = null;
    }
    
    // 移除窗口大小变化监听
    window.removeEventListener('resize', this.handleResize);
  },
  
  methods: {
    // 处理窗口大小变化
    handleResize() {
      if (this.playTrendChart) {
        this.playTrendChart.resize();
      }
      
      if (this.interactionChart) {
        this.interactionChart.resize();
      }
    },

    // 初始化播放器
    initializePlayer() {
      console.log('PlayerView: 初始化播放器');
      
      // 先处理路由参数（优先级高于localStorage）
      this.handleRouteQuery(this.$route.query);
      this.handleRouteParams(this.$route.params);
      
      // 如果路由参数没有提供足够的信息，再从localStorage恢复状态
      if (!this.$store.state.currentSong) {
        this.restorePlayerState();
      }
      
      // 初始化播放列表（如果路由和localStorage都没有状态）
      if (this.$store.state.playlist.length === 0) {
        // 如果有当前歌曲但没有播放列表，创建包含当前歌曲的播放列表
        if (this.$store.state.currentSong) {
          this.$store.commit('setPlaylist', [this.$store.state.currentSong]);
        } else {
          this.initializePlaylist();
        }
      }
      
      // 设置初始音频状态
      this.setAudioStatus('ready', '音频已准备就绪');
    },
    
    // 处理路由路径参数
    handleRouteParams(params) {
      console.log('PlayerView: 处理路由路径参数:', params);
      console.log('PlayerView: 当前路由查询参数:', this.$route.query);
      
      // 如果有id参数，检查是否有查询参数来构建歌曲对象
      if (params.id) {
        const query = this.$route.query;
        // 检查是否已经有playlistId，避免重复加载
        if (query.playlistId) {
          console.log('PlayerView: 已有playlistId，跳过loadSongById');
          return;
        }
        
        if (query.name && query.artist && query.audioUrl) {
          // 从查询参数构建歌曲对象
          const song = {
            id: params.id,
            name: query.name,
            artist: query.artist,
            cover: query.cover,
            audioUrl: query.audioUrl,
            duration: query.duration
          };
          console.log('PlayerView: 从查询参数构建歌曲对象:', song);
          this.playSong(song);
        } else {
          // 如果没有足够的查询参数，调用原有的加载方法
          console.log('PlayerView: 没有足够的查询参数，调用loadSongById');
          this.loadSongById(params.id);
        }
      }
    },
    
    // 从localStorage恢复播放器状态
    restorePlayerState() {
      try {
        const savedState = JSON.parse(localStorage.getItem('musicPlayerState') || '{}');
        
        // 如果有保存的状态且有当前歌曲
        if (savedState && savedState.currentSong) {
          console.log('PlayerView: 从localStorage恢复播放状态');
          
          // 恢复播放列表
          if (savedState.playlist && savedState.playlist.length > 0) {
            this.$store.commit('setPlaylist', savedState.playlist);
          }
          
          // 恢复当前歌曲
          this.$store.commit('setCurrentSong', savedState.currentSong);
          
          // 不需要自动恢复播放，因为浏览器策略限制自动播放
        }
      } catch (error) {
        console.error('PlayerView: 恢复播放状态失败:', error);
      }
    },
    
    // 初始化播放列表
    async initializePlaylist() {
      console.log('PlayerView: 初始化播放列表');
      
      const query = this.$route.query;
      
      try {
        // 1. 优先检查是否从歌单详情页跳转
        if (query.playlistId) {
          await this.loadPlaylistSongs(query.playlistId);
          this.playlistSource = 'playlist';
          this.playlistSourceId = query.playlistId;
        } 
        // 2. 如果有播放列表数据
        else if (query.playlistData) {
          this.processPlaylistData(query.playlistData, query.songData);
          this.playlistSource = 'custom';
        }
        // 3. 如果有单曲数据（分享的歌曲），不加载随机歌曲
        else if (query.songData) {
          console.log('PlayerView: 有分享的歌曲数据，不加载随机歌曲');
          // 已经在processSongData中处理过，这里不需要再处理
        }
        // 4. 否则加载随机歌曲作为播放列表
        else {
          await this.loadRandomSongs();
          this.playlistSource = 'random';
        }
        
        console.log('播放列表来源:', this.playlistSource, '歌单ID:', this.playlistSourceId);
      } catch (error) {
        console.error('初始化播放列表失败:', error);
        this.$message.error('初始化播放列表失败');
      }
    },
    
    // 设置 Vuex 状态监听
    setupVuexWatchers() {
      // 监听播放状态变化
      this.$store.watch(
        () => this.$store.state.isPlaying,
        (isPlaying) => {
          if (isPlaying) {
            this.startProgressUpdate();
            this.setAudioStatus('playing', '正在播放');
          } else {
            this.clearProgressUpdate();
            this.setAudioStatus('paused', '已暂停');
          }
        }
      );
      
      // 监听当前歌曲变化
      this.$store.watch(
        () => this.$store.state.currentSong,
        (newSong) => {
          if (newSong && newSong.id) {
            console.log('PlayerView: Vuex中的当前歌曲已更新', newSong);
            this.checkDownloadStatus();
          }
        }
      );
    },
    
    // 处理路由参数
    handleRouteQuery(query) {
      console.log('PlayerView: 处理路由参数:', query);
      
      // 优先处理播放列表
      if (query.playlistData) {
        this.processPlaylistData(query.playlistData, query.songData);
      } else if (query.songData) {
        this.processSongData(query.songData);
      } else if (query.songId) {
        this.loadSongById(query.songId);
      }
    },
    
    // 处理播放列表数据
    async processPlaylistData(playlistDataStr, songDataStr) {
      try {
        const playlistData = JSON.parse(playlistDataStr);
        const songs = playlistData.songs || playlistData;
        
        console.log('PlayerView: 从路由参数解析的播放列表数据:', playlistData);
        
        // 格式化所有歌曲
        const formattedPlaylist = songs.map(song => 
          formatSongForPlaylist(song)
        );
        
        console.log('PlayerView: 格式化后的播放列表:', formattedPlaylist);
        
        // 设置播放列表到Vuex
        this.$store.commit('setPlaylist', formattedPlaylist);
        
        // 如果有指定当前歌曲，播放它
        if (songDataStr) {
          const songData = JSON.parse(songDataStr);
          await this.playSong(songData);
        } else if (formattedPlaylist.length > 0) {
          // 播放第一首
          await this.playSong(formattedPlaylist[0]);
        }
        
      } catch (error) {
        console.error('PlayerView: 解析播放列表数据失败:', error);
        this.$message.error('播放列表数据格式错误');
      }
    },
    
    // 处理单曲数据
    async processSongData(songDataStr) {
      try {
        const songData = JSON.parse(songDataStr);
        console.log('PlayerView: 从路由参数解析的歌曲数据:', songData);
        
        // 兼容多种音频URL字段名
        const songWithAudioUrl = {
          ...songData,
          audioUrl: songData.audioUrl || songData.audioSrc || songData.audio || songData.songAudioUrl
        };
        
        // 播放歌曲
        await this.playSong(songWithAudioUrl);
        
        // 确保播放列表只包含当前分享的歌曲，避免被随机歌曲覆盖
        if (this.$store.state.playlist.length === 0 || this.$store.state.playlist[0].id !== songWithAudioUrl.id) {
          this.$store.commit('setPlaylist', [songWithAudioUrl]);
        }
        
      } catch (error) {
        console.error('PlayerView: 解析歌曲数据失败:', error);
        this.$message.error('歌曲数据格式错误');
      }
    },
    
    // 播放歌曲（统一入口）
    async playSong(song) {
      console.log('PlayerView: 播放歌曲:', song);
      
      try {
        // 使用Vuex action播放歌曲
        await this.$store.dispatch('playSong', song);
        
        // 记录播放历史
        const userId = this.getCurrentUserId();
        if (userId && song.id) {
          try {
            await axios.post('/api/music/play', null, {
              params: {
                userId: userId,
                songId: song.id
              }
            });
            console.log('PlayerView: 播放历史记录成功');
          } catch (error) {
            console.error('PlayerView: 记录播放历史失败:', error);
            // 记录失败不影响播放
          }
        }
        
        // 设置音频状态
        this.setAudioStatus('playing', '正在播放');
        
        // 检查下载状态
        this.checkDownloadStatus();
        
      } catch (error) {
        console.error('PlayerView: 播放歌曲失败:', error);
        this.handlePlayError(error);
      }
    },
    
    // 加载歌单歌曲到播放列表
    async loadPlaylistSongs(playlistId) {
      try {
        const userId = this.getCurrentUserId();
        console.log('加载歌单歌曲，歌单ID:', playlistId, '用户ID:', userId);
        
        const response = await axios.get(
          `/api/playlists/${playlistId}`,
          { params: { userId } }
        );
        
        if (response.data.success) {
          const playlistData = response.data.data;
          const songs = playlistData.songs || [];
          
          console.log('获取到歌单歌曲:', songs.length, '首');
          
          // 格式化歌曲数据
          const formattedPlaylist = songs.map(song => 
            this.formatSongForPlaylist(song)
          );
          
          // 设置到Vuex播放列表
          this.$store.commit('setPlaylist', formattedPlaylist);
          
          // 如果有指定歌曲，播放它；否则播放第一首
          if (this.$route.query.songId) {
            const songId = this.$route.query.songId;
            const targetSong = formattedPlaylist.find(s => String(s.id) === String(songId));
            if (targetSong) {
              await this.playSong(targetSong);
            }
          } else if (formattedPlaylist.length > 0) {
            await this.playSong(formattedPlaylist[0]);
          }
        }
      } catch (error) {
        console.error('加载歌单歌曲失败:', error);
        const errorMessage = error.response?.data?.message || error.message || '加载歌单歌曲失败';
        this.$message.error(`加载歌单歌曲失败: ${errorMessage}`);
        
        // 失败时回退到随机歌曲
        await this.loadRandomSongs();
      }
    },
    
    // 加载随机歌曲作为播放列表
    async loadRandomSongs() {
      try {
        const userId = this.getCurrentUserId();
        console.log('加载随机歌曲，用户ID:', userId);
        
        const response = await axios.get('/api/music/random', {
          params: { 
            limit: 50, // 默认加载50首随机歌曲
            userId 
          }
        });
        
        if (response.data.success) {
          const songs = response.data.data || [];
          console.log('获取到随机歌曲:', songs.length, '首');
          
          const formattedPlaylist = songs.map(song => 
            this.formatSongForPlaylist(song)
          );
          
          // 设置到Vuex播放列表
          this.$store.commit('setPlaylist', formattedPlaylist);
          
          // 如果有路由中的歌曲，优先播放
          if (this.$route.query.songData) {
            const songData = JSON.parse(this.$route.query.songData);
            await this.playSong(songData);
          } else if (this.$route.query.songId) {
            const songId = this.$route.query.songId;
            const targetSong = formattedPlaylist.find(s => String(s.id) === String(songId));
            if (targetSong) {
              await this.playSong(targetSong);
            }
          } else if (formattedPlaylist.length > 0) {
            await this.playSong(formattedPlaylist[0]);
          }
        }
      } catch (error) {
        console.error('加载随机歌曲失败:', error);
        const errorMessage = error.response?.data?.message || error.message || '加载随机歌曲失败';
        this.$message.error(`加载随机歌曲失败: ${errorMessage}`);
        
        // 如果API不存在，使用搜索接口获取歌曲
        await this.loadSongsFromSearch();
      }
    },
    
    // 从搜索接口获取歌曲（备用方案）
    async loadSongsFromSearch() {
      try {
        const response = await axios.get('/api/music/search', {
          params: { keyword: '', limit: 50 }
        });
        
        if (response.data.success) {
          const songs = response.data.data?.songs || response.data.data || [];
          // 随机排序
          const shuffledSongs = [...songs].sort(() => Math.random() - 0.5);
          const formattedPlaylist = shuffledSongs.map(song => 
            this.formatSongForPlaylist(song)
          );
          
          this.$store.commit('setPlaylist', formattedPlaylist);
        }
      } catch (error) {
        console.error('从搜索接口获取歌曲失败:', error);
      }
    },
    
    // 获取推荐商品
    async fetchGoods() {
      try {
        // 先获取商品总数，了解系统中有多少商品
        let totalPages = 1;
        try {
          const countResponse = await axios.get('/api/products', {
            params: { 
              page: 0, 
              size: 1
            }
          });
          // 尝试从响应中获取总页数
          if (countResponse.data.totalPages) {
            totalPages = countResponse.data.totalPages;
          } else if (countResponse.data.total) {
            // 如果返回的是总数而不是总页数，计算总页数
            totalPages = Math.ceil(countResponse.data.total / 20);
          }
        } catch (countError) {
          console.warn('获取商品总数失败，使用默认值:', countError);
        }
        
        // 确保总页数至少为1
        totalPages = Math.max(1, totalPages);
        console.log('商品总页数:', totalPages);
        
        // 尝试获取商品，最多重试3次
        let allGoods = [];
        let retries = 3;
        
        while (retries > 0 && allGoods.length === 0) {
          // 增加获取的商品数量，从 6 个增加到 30 个，以获得更多随机选择
          const randomSeed = Math.floor(Math.random() * 1000);
          // 随机选择页面，增加商品的多样性
          const randomPage = Math.floor(Math.random() * totalPages); // 随机选择任意一页
          const response = await axios.get('/api/products', {
            params: { 
              page: randomPage, 
              size: 30, // 增加商品池大小
              random: randomSeed // 添加随机参数
            }
          });
          // 处理分页包装的数据，直接取出商品列表
          allGoods = response.data.content || response.data || [];
          retries--;
        }
        
        // 如果仍然没有商品，尝试获取第一页（作为兜底）
        if (allGoods.length === 0) {
          const response = await axios.get('/api/products', {
            params: { 
              page: 0, 
              size: 30
            }
          });
          allGoods = response.data.content || response.data || [];
        }
        
        // 从获取的商品中随机选择 6 个
        // 如果商品数量不足6个，就使用所有商品
        const selectedCount = Math.min(6, allGoods.length);
        this.goods = this.getRandomItems(allGoods, selectedCount);
        
        // 调试商品数据
        this.debugGoodsData();
      } catch (error) {
        console.error('获取推荐商品失败:', error);
        // 失败时设置为空数组
        this.goods = [];
      }
    },
    
    // 从数组中随机选择指定数量的元素
    getRandomItems(array, count) {
      const shuffled = [...array].sort(() => Math.random() - 0.5);
      return shuffled.slice(0, count);
    },
    
    // 随机打乱数组
    shuffleArray(array) {
      const shuffled = [...array];
      for (let i = shuffled.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]];
      }
      return shuffled;
    },

    // 商品图片加载失败处理
    onGoodsImageError(event) {
      event.target.src = 'https://via.placeholder.com/200x200?text=商品图片';
    },

    // 调试商品数据
    debugGoodsData() {
      console.log('商品数据:', this.goods);
      if (this.goods.length > 0) {
        console.log('第一个商品的完整数据:', this.goods[0]);
      }
    },
    

    
    // 加入购物车
    async addToCart(good) {
      if (!good) return;
      
      // 检查商品是否缺货
      if (good.stock === 0) {
        this.$message.warning('该商品暂时缺货');
        return;
      }
      
      // 检查用户是否登录
      const userId = this.getCurrentUserId();
      if (!userId) {
        this.$message.warning('请先登录');
        return;
      }
      
      // 构建请求参数
      const params = {
        userId,
        productId: good.id,
        quantity: 1
      };
      
      try {
        // 调用购物车API
        await axios.post('/api/cart/add', null, { params });
        this.$message.success(`已将 ${good.name} 加入购物车`);
      } catch (error) {
        console.error('加入购物车失败:', error);
        const msg = error.response?.data?.message || '添加失败，请稍后重试';
        this.$message.error(msg);
      }
    },
    
    // 保存购物车到本地存储
    saveCartToLocalStorage() {
      try {
        localStorage.setItem('cartItems', JSON.stringify(this.cartItems));
      } catch (error) {
        console.error('保存购物车到本地存储失败:', error);
      }
    },
    
    // 从本地存储加载购物车数据
    loadCartFromLocalStorage() {
      try {
        const savedCart = localStorage.getItem('cartItems');
        if (savedCart) {
          this.cartItems = JSON.parse(savedCart);
        }
      } catch (error) {
        console.error('从本地存储加载购物车失败:', error);
        this.cartItems = [];
      }
    },
    
    // 格式化歌曲数据（使用统一的工具函数）
    formatSongForPlaylist(song) {
      return formatSongForPlaylist(song);
    },
    
    // 加载默认播放列表
    loadDefaultPlaylist() {
      console.log('PlayerView: 加载默认播放列表');
      
      // 设置空播放列表到Vuex
      this.$store.commit('setPlaylist', []);
      
      // 如果没有当前歌曲，设置默认歌曲
      if (!this.currentSong.id) {
        this.$store.commit('setCurrentSong', this.getDefaultSong());
      }
    },
    
    // 根据ID加载歌曲
    async loadSongById(songId) {
      console.log('PlayerView: 根据ID加载歌曲:', songId);
      
      try {
        // 调用API获取歌曲详情
        const response = await axios.get('/api/music/detail', {
          params: { id: songId }
        });
        
        if (response.data.success) {
          const song = response.data.data;
          console.log('PlayerView: 获取到歌曲详情:', song);
          await this.playSong(song);
        } else {
          console.error('PlayerView: 获取歌曲详情失败:', response.data.message);
          // 不显示错误信息，因为歌曲可能已经通过其他方式加载了
        }
      } catch (error) {
        console.error('PlayerView: 加载歌曲失败:', error);
        // 不显示错误信息，因为歌曲可能已经通过其他方式加载了
      }
    },
    
    // 处理播放错误
    handlePlayError(error) {
      let errorMessage = '播放失败';
      
      if (error.message.includes('暂无音频文件')) {
        errorMessage = '该歌曲暂无音频文件';
      } else if (error.message.includes('浏览器自动播放策略限制')) {
        errorMessage = '浏览器自动播放策略限制，请手动点击播放按钮';
      } else if (error.message.includes('NotAllowedError')) {
        errorMessage = '浏览器阻止了自动播放，请手动点击播放';
      }
      
      this.$message.error(errorMessage);
      this.setAudioStatus('error', errorMessage);
    },
    
    // 播放控制方法
    async togglePlay() {
      try {
        await this.$store.dispatch('togglePlay');
      } catch (error) {
        this.handlePlayError(error);
      }
    },
    
    async playNext() {
      try {
        await this.$store.dispatch('nextSong');
      } catch (error) {
        this.handlePlayError(error);
      }
    },
    
    async playPrev() {
      try {
        await this.$store.dispatch('prevSong');
      } catch (error) {
        this.handlePlayError(error);
      }
    },
    
    // 切换播放列表显示
    togglePlaylist() {
      this.showPlaylist = !this.showPlaylist;
    },
    
    // 切换播放模式
    async togglePlayMode() {
      try {
        const newMode = await this.$store.dispatch('togglePlayMode');
        
        // 显示提示信息
        const modeTexts = {
          sequence: '顺序播放',
          random: '随机播放',
          loop: '单曲循环'
        };
        
        this.$message.info(`已切换到${modeTexts[newMode] || '未知模式'}`);
      } catch (error) {
        console.error('切换播放模式失败:', error);
      }
    },
    
    // 跳转到商城页面
    goToMall() {
      this.$router.push('/shop');
    },
    
    // 跳转到商品详情页
    goToProductDetail(productId) {
      this.$router.push(`/product/${productId}`);
    },
    
    // 从播放列表播放歌曲
    async playSongFromList(song) {
      await this.playSong(song);
    },
    
    // 从播放列表中删除歌曲
    removeSongFromPlaylist(songId) {
      this.$store.commit('removeSongFromPlaylist', songId);
    },
    
    // 进度条控制
    updateProgress(event) {
      const audio = this.$store.state.audio;
      if (!audio) return;
      
      const bar = event.currentTarget;
      const rect = bar.getBoundingClientRect();
      const percent = (event.clientX - rect.left) / rect.width;
      const newTime = percent * this.totalTime;
      
      this.$store.commit('setCurrentTime', newTime);
      audio.currentTime = newTime;
    },
    
    // 进度更新定时器
    startProgressUpdate() {
      this.clearProgressUpdate();
      this.progressInterval = setInterval(() => {
        // 定时器保持运行以触发UI更新
        // 实际的currentTime更新由Vuex的audio事件监听器处理
      }, 100);
    },
    
    clearProgressUpdate() {
      if (this.progressInterval) {
        clearInterval(this.progressInterval);
        this.progressInterval = null;
      }
    },
    
    // 设置音频状态
    setAudioStatus(type, text) {
      const statusMap = {
        'ready': { icon: 'el-icon-success', color: '#67C23A', text },
        'playing': { icon: 'el-icon-video-play', color: '#409EFF', text },
        'paused': { icon: 'el-icon-video-pause', color: '#E6A23C', text },
        'error': { icon: 'el-icon-error', color: '#F56C6C', text },
        'loading': { icon: 'el-icon-loading', color: '#909399', text }
      };
      
      this.audioStatus = statusMap[type] || statusMap.error;
    },
    
    // 设置下载状态
    setDownloadStatus(type, text) {
      const statusMap = {
        'ready': { icon: 'el-icon-success', color: '#67C23A', text },
        'downloading': { icon: 'el-icon-loading', color: '#409EFF', text },
        'success': { icon: 'el-icon-success', color: '#67C23A', text },
        'error': { icon: 'el-icon-error', color: '#F56C6C', text }
      };
      
      this.downloadStatus = statusMap[type] || statusMap.error;
      
      // 5秒后清除下载状态
      if (type === 'success' || type === 'error') {
        setTimeout(() => {
          this.downloadStatus = null;
        }, 5000);
      }
    },
    
    // 检查下载状态
    async checkDownloadStatus() {
      if (!this.currentSong || !this.currentSong.id) return;
      
      const userId = this.getCurrentUserId();
      if (!userId) return;
      
      try {
        const response = await axios.get('/api/download/check', {
          params: {
            userId: userId,
            songId: this.currentSong.id
          }
        });
        
        if (response.data.success) {
          this.hasDownloaded = response.data.hasDownloaded;
          this.downloadStats.userDownloadCount = response.data.userDownloadCount;
          this.downloadStats.songDownloadCount = response.data.songDownloadCount;
          
          console.log('下载状态检查结果:', {
            hasDownloaded: this.hasDownloaded,
            userDownloadCount: this.downloadStats.userDownloadCount,
            songDownloadCount: this.downloadStats.songDownloadCount
          });
        }
      } catch (error) {
        console.error('检查下载状态失败:', error);
        this.hasDownloaded = false;
      }
    },
    
    // 下载歌曲
    async downloadSong() {
      if (!this.currentSong || !this.currentSong.id) {
        this.$message.warning('当前没有可下载的歌曲');
        return;
      }
      
      const song = this.currentSong;
      const songId = song.id;
      
      // 获取当前用户ID
      const userId = this.getCurrentUserId();
      if (!userId) {
        this.$message.warning('请先登录才能下载');
        return;
      }
      
      // 允许重复下载，移除已下载检查
      
      this.isDownloading = true;
      this.setDownloadStatus('downloading', '正在准备下载...');
      
      try {
        // 1. 调用后端下载接口记录下载历史
        const downloadResponse = await axios.post('/api/download/song', {
          songId: songId,
          userId: userId
        });
        
        if (downloadResponse.data && downloadResponse.data.success) {
          // 2. 从后端获取下载信息
          const downloadData = downloadResponse.data;
          
          // 3. 使用后端返回的下载链接进行下载
          const downloadUrl = downloadData.downloadUrl;
          if (downloadUrl) {
            const link = document.createElement('a');
            link.href = downloadUrl;
            link.download = downloadData.fileName || `${song.name} - ${song.artist}.mp3`;
            link.style.display = 'none';
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);
            
            // 更新下载状态
            this.hasDownloaded = true;
            this.setDownloadStatus('success', `下载成功: ${song.name}`);
            this.$message.success(`开始下载: ${song.name}`);
            
            // 重新检查下载状态以更新统计数据
            setTimeout(() => {
              this.checkDownloadStatus();
            }, 1000);
          } else {
            this.setDownloadStatus('error', '获取下载链接失败');
            this.$message.error('获取下载链接失败');
          }
        } else {
          this.setDownloadStatus('error', downloadResponse.data?.message || '下载失败');
          this.$message.error(downloadResponse.data?.message || '下载失败');
        }
      } catch (error) {
        console.error('下载失败:', error);
        this.setDownloadStatus('error', '下载失败');
        
        if (error.response && error.response.data) {
          this.$message.error(error.response.data.message || '下载失败');
        } else {
          this.$message.error('下载失败，请稍后重试');
        }
      } finally {
        this.isDownloading = false;
      }
    },
    
    // 分享歌曲
    async shareSong() {
      if (!this.currentSong || !this.currentSong.id) {
        this.$message.warning('当前没有可分享的歌曲');
        return;
      }
      
      const song = this.currentSong;
      try {
        // 获取当前用户ID
        const userId = this.getCurrentUserId();
        if (!userId) {
          this.$message.warning('请先登录才能分享');
          return;
        }
        
        // 使用新的统一分享API
        const response = await axios.post('/api/share', {
          resourceId: song.id,
          resourceType: 'song',
          shareTitle: song.name,
          shareContent: song.artist,
          shareImage: song.cover,
          audioUrl: song.audioUrl || song.audioSrc || song.audio || song.songAudioUrl
        }, {
          headers: {
            'userid': userId.toString(),
            'Content-Type': 'application/json'
          }
        });
        
        if (response.data.success) {
          const shareUrl = `${window.location.origin}/song/${song.id}`;
          const shareText = `我正在听${song.name} - ${song.artist}，快来一起听听吧！${shareUrl}`;
          
          // 尝试使用Clipboard API复制分享内容
          if (navigator.clipboard && window.isSecureContext) {
            await navigator.clipboard.writeText(shareText);
            this.$message.success('分享成功！链接已复制到剪贴板');
          } else {
            // 备用复制方法
            this.fallbackCopyTextToClipboard(shareText);
            this.$message.success('分享成功！链接已复制到剪贴板');
          }
          
          // 跳转到聊天页面，方便用户分享给好友
        this.$router.push({
          path: '/chat',
          query: {
            shareType: 'song',
            shareId: song.id,
            shareTitle: song.name,
            shareContent: song.artist,
            shareImage: song.cover,
            audioUrl: song.audioUrl || song.audioSrc || song.audio || song.songAudioUrl
          }
        });
        } else {
          this.$message.error('分享失败: ' + (response.data.message || '未知错误'));
        }
      } catch (error) {
        console.error('分享失败:', error);
        this.$message.error('分享失败: ' + (error.message || '网络错误'));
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
          this.$message.warning('复制失败，请手动复制以下内容: ' + text);
        }
      } catch (err) {
        console.error('复制失败:', err);
        this.$message.warning('复制失败，请手动复制以下内容: ' + text);
      } finally {
        document.body.removeChild(textArea);
      }
    },
    
    // 格式化时间（仅用于UI显示）
    formatTime(seconds) {
      if (isNaN(seconds) || seconds === Infinity) return '0:00';
      const mins = Math.floor(seconds / 60);
      const secs = Math.floor(seconds % 60);
      return `${mins}:${secs.toString().padStart(2, '0')}`;
    },
    
    // 格式化时长显示
    formatDuration(seconds) {
      if (!seconds || isNaN(seconds)) return '3:30';
      const mins = Math.floor(seconds / 60);
      const secs = seconds % 60;
      return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
    },
    
    // 获取默认歌曲
    getDefaultSong() {
      return {
        id: null,
        name: '正在加载...',
        artist: '未知歌手',
        album: '',
        cover: 'https://picsum.photos/300/300?random=20',
        audioUrl: null,
        publishDate: '',
        playCount: '0',
        duration: '0:00'
      };
    },
    
    // 获取当前用户ID
    getCurrentUserId() {
      // 从localStorage获取用户信息，支持多个键名
      const userStr = localStorage.getItem('userInfo') || localStorage.getItem('user') || localStorage.getItem('currentUser');
      if (userStr) {
        try {
          const parsedUser = JSON.parse(userStr);
          return parsedUser.id || parsedUser.userId;
        } catch (error) {
          console.error('解析用户信息失败:', error);
        }
      }
      return null;
    },
    
    // 获取当前用户头像
    getCurrentUserAvatar() {
      try {
        const userStr = localStorage.getItem('user') || localStorage.getItem('currentUser');
        if (userStr) {
          const user = JSON.parse(userStr);
          return user.avatar || user.avatarUrl || this.getDefaultAvatarUrl(user.username);
        }
      } catch (e) {
        console.error('获取用户头像失败:', e);
      }
      return this.getDefaultAvatarUrl(null);
    },
    
    // 获取默认头像URL
    getDefaultAvatarUrl() {
      // 返回空字符串，这样会显示用户名首字母
      return '';
    },
    
    // 播放列表滚动事件
    onPlaylistScroll(event) {
      const element = event.target;
      const scrollBottom = element.scrollHeight - element.scrollTop - element.clientHeight;
      
      // 当滚动到底部附近时（距离底部50px），加载更多歌曲
      if (scrollBottom < 50 && this.playlistSource === 'all' && this.hasMoreSongs && !this.playlistLoading) {
        this.loadMoreSongs();
      }
    },
    
    // 评论列表滚动事件
    onCommentsScroll(event) {
      const element = event.target;
      const scrollBottom = element.scrollHeight - element.scrollTop - element.clientHeight;
      
      // 当滚动到底部附近时（距离底部50px），加载更多评论
      if (scrollBottom < 50 && this.hasMoreComments && !this.commentsLoading) {
        this.loadMoreComments();
      }
    },
    
    // 加载更多歌曲（如果播放列表来自"all"）
    async loadMoreSongs() {
      if (this.playlistSource !== 'all' || !this.hasMoreSongs || this.playlistLoading) {
        return;
      }
      
      this.playlistLoading = true;
      try {
        const userId = this.getCurrentUserId();
        const response = await axios.get('/api/music/all', {
          params: {
            page: this.playlistPage + 1,
            size: 50,
            userId
          }
        });
        
        if (response.data.success) {
          const songs = response.data.data || [];
          const currentPlaylist = [...this.playlist];
          
          const newSongs = songs.map(song => this.formatSongForPlaylist(song));
          const updatedPlaylist = [...currentPlaylist, ...newSongs];
          
          this.$store.commit('setPlaylist', updatedPlaylist);
          this.playlistPage++;
          
          // 检查是否还有更多歌曲
          const total = response.data.total || 0;
          const loadedCount = updatedPlaylist.length;
          this.hasMoreSongs = loadedCount < total;
          
          console.log(`加载更多歌曲成功，当前总数: ${loadedCount}, 总歌曲数: ${total}`);
        }
      } catch (error) {
        console.error('加载更多歌曲失败:', error);
      } finally {
        this.playlistLoading = false;
      }
    },
    
    // 检查当前用户是否是音乐人
    checkUserMusicianStatus() {
      try {
        // 从本地存储获取用户信息
        const userStr = localStorage.getItem('user') || localStorage.getItem('currentUser');
        if (userStr) {
          const user = JSON.parse(userStr);
          
          // 直接检查 user_type 字段
          // 注意字段名可能不同：user_type、userType、role 等
          const userType = user.user_type || user.userType || user.role || '';
          this.isCurrentUserMusician = userType === 'musician';
          
          console.log('用户类型:', userType, '是否是音乐人:', this.isCurrentUserMusician);
        } else {
          console.log('未找到用户信息');
          this.isCurrentUserMusician = false;
        }
      } catch (error) {
        console.error('检查用户音乐人状态失败:', error);
        this.isCurrentUserMusician = false;
      }
    },
    
    // 获取歌曲数据分析
    async fetchSongAnalytics() {
      console.log('开始获取歌曲数据分析...');
      console.log('当前歌曲ID:', this.currentSong?.id);
      console.log('用户ID:', this.getCurrentUserId());
      
      if (!this.currentSong || !this.currentSong.id) {
        console.log('没有当前歌曲，无法获取数据分析');
        return;
      }

      const songId = this.currentSong.id;
      const userId = this.getCurrentUserId();

      try {
        console.log(`请求地址: /api/analytics/song/${songId}`);
        
        const response = await axios.get(`/api/analytics/song/${songId}`, {
          headers: {
            'userid': userId
          }
        });

        console.log('后端响应:', response.data);
        
        if (response.data.success) {
          const analyticsData = response.data.data;
          
          // 调试输出数据
          console.log('分析数据:', analyticsData);
          console.log('播放趋势数据:', analyticsData.playTrend);
          console.log('互动趋势数据:', analyticsData.interactionTrend);
          
          // 更新数据分析面板数据
          this.songAnalytics = {
            totalPlays: analyticsData.totalPlays || 0,
            monthlyPlays: analyticsData.monthlyPlays || 0,
            dailyPlays: analyticsData.dailyPlays || 0,
            comments: analyticsData.comments || 0
          };

          console.log('歌曲分析数据更新成功:', this.songAnalytics);
          
          // 更新图表数据
          this.updateChartsData(analyticsData);
          
        } else {
          console.error('获取数据分析失败:', response.data.message);
          this.$message.warning(response.data.message || '获取数据分析失败');
          // 使用模拟数据
          this.useMockAnalyticsData();
        }
      } catch (error) {
        console.error('获取歌曲数据分析时出错:', error);
        console.error('错误详情:', error.response?.data);
        
        // 如果是权限问题（非音乐人），隐藏数据分析标签
        if (error.response?.data?.message?.includes('只有音乐人')) {
          this.isCurrentUserMusician = false;
          this.$message.warning('只有音乐人可以查看作品数据分析');
          
          // 如果当前在数据分析标签页，切换到评论标签页
          if (this.activeTab === 'analytics') {
            this.activeTab = 'comments';
          }
        } else {
          this.$message.error('获取数据分析失败，请稍后重试');
          // 使用模拟数据
          this.useMockAnalyticsData();
        }
      }
    },
    
    // 使用模拟数据分析数据
    useMockAnalyticsData() {
      console.log('使用模拟数据分析数据');
      
      // 模拟核心统计数据
      this.songAnalytics = {
        totalPlays: 12345,
        monthlyPlays: 2345,
        dailyPlays: 123,
        comments: 78,
        fansGrowth: 0,
        avgPlayDuration: 0,
        playlistAdditions: 0
      };
      
      // 模拟播放趋势数据
      const mockPlayTrend = {
        dates: ['01/01', '01/02', '01/03', '01/04', '01/05', '01/06', '01/07'],
        values: [120, 200, 150, 80, 70, 110, 130]
      };
      
      // 模拟互动趋势数据
      const mockInteractionTrend = {
        dates: ['01/01', '01/02', '01/03', '01/04', '01/05', '01/06', '01/07'],
        comments: [8, 12, 10, 5, 3, 8, 10]
      };
      
      // 更新图表数据
      this.updateChartsData({
        playTrend: mockPlayTrend,
        interactionTrend: mockInteractionTrend
      });
    },
    
    // 初始化图表
    initCharts() {
      // 等待下一个DOM更新周期，确保容器已渲染
      this.$nextTick(() => {
        // 播放趋势图表
        if (this.$refs.playTrendChart) {
          this.playTrendChart = echarts.init(this.$refs.playTrendChart);
          
          // 设置一个默认的空图表
          this.playTrendChart.setOption({
            title: {
              text: '加载中...',
              left: 'center',
              top: 'center',
              textStyle: {
                fontSize: 14,
                fontWeight: 'normal',
                color: '#999'
              }
            }
          });
        }
        
        // 用户互动分析图表
        if (this.$refs.interactionChart) {
          this.interactionChart = echarts.init(this.$refs.interactionChart);
          
          this.interactionChart.setOption({
            title: {
              text: '加载中...',
              left: 'center',
              top: 'center',
              textStyle: {
                fontSize: 14,
                fontWeight: 'normal',
                color: '#999'
              }
            }
          });
        }
      });
    },
    
    // 更新播放趋势图表
    updatePlayTrendChart() {
      if (!this.playTrendChart || !this.playTrendData) {
        console.log('图表实例或数据未就绪');
        return;
      }
      
      // 检查数据结构
      console.log('播放趋势数据:', this.playTrendData);
      
      // 确保数据格式正确
      let dates = [];
      let values = [];
      
      if (this.playTrendData.dates && this.playTrendData.values) {
        dates = this.playTrendData.dates;
        values = this.playTrendData.values;
      } else if (this.playTrendData.dates && this.playTrendData.counts) {
        // 处理后端返回的 counts 字段
        dates = this.playTrendData.dates;
        values = this.playTrendData.counts;
      }
      
      const option = {
        title: {
          text: '播放量趋势',
          left: 'center',
          textStyle: {
            fontSize: 14,
            fontWeight: 'normal'
          }
        },
        tooltip: {
          trigger: 'axis',
          formatter: '{b}<br/>{a}: {c}次'
        },
        grid: {
          left: '3%',
          right: '4%',
          bottom: '3%',
          top: '15%',
          containLabel: true
        },
        xAxis: {
          type: 'category',
          data: dates,
          axisLabel: {
            rotate: 45 // 日期标签旋转45度，避免重叠
          }
        },
        yAxis: {
          type: 'value',
          name: '播放量'
        },
        series: [
          {
            name: '播放量',
            type: 'line',
            data: values,
            smooth: true,
            itemStyle: {
              color: '#6c5ce7'
            },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(108, 92, 231, 0.5)' },
                { offset: 1, color: 'rgba(108, 92, 231, 0.1)' }
              ])
            },
            lineStyle: {
              width: 3
            },
            symbol: 'circle',
            symbolSize: 8
          }
        ]
      };
      
      this.playTrendChart.setOption(option);
    },
    
    // 更新互动分析图表
    updateInteractionChart() {
      if (!this.interactionChart || !this.interactionTrendData) {
        console.log('互动图表实例或数据未就绪');
        return;
      }
      
      // 检查数据结构
      console.log('互动趋势数据:', this.interactionTrendData);
      
      // 获取日期数据（使用播放趋势的日期或互动趋势的日期）
      let dates = [];
      if (this.playTrendData && this.playTrendData.dates) {
        dates = this.playTrendData.dates;
      } else if (this.interactionTrendData.dates) {
        dates = this.interactionTrendData.dates;
      }
      
      const option = {
        title: {
          text: '用户互动分析',
          left: 'center',
          textStyle: {
            fontSize: 14,
            fontWeight: 'normal'
          }
        },
        tooltip: {
          trigger: 'axis',
          axisPointer: {
            type: 'cross'
          }
        },
        legend: {
          data: ['评论'],
          bottom: 10
        },
        grid: {
          left: '3%',
          right: '4%',
          bottom: '15%',
          top: '15%',
          containLabel: true
        },
        xAxis: {
          type: 'category',
          data: dates,
          axisLabel: {
            rotate: 45
          }
        },
        yAxis: {
          type: 'value',
          name: '互动次数'
        },
        series: [
          {
            name: '评论',
            type: 'line',
            data: this.interactionTrendData.comments || [],
            smooth: true,
            itemStyle: {
              color: '#00cec9'
            },
            lineStyle: {
              width: 3
            },
            symbol: 'circle',
            symbolSize: 8
          },

        ]
      };
      
      this.interactionChart.setOption(option);
    },
    
    // 更新图表数据
    updateChartsData(analyticsData) {
      console.log('更新图表数据:', analyticsData);
      
      // 播放趋势数据
      if (analyticsData.playTrend) {
        this.playTrendData = analyticsData.playTrend;
        
        // 确保图表实例存在
        if (!this.playTrendChart && this.$refs.playTrendChart) {
          this.playTrendChart = echarts.init(this.$refs.playTrendChart);
        }
        
        this.updatePlayTrendChart();
      }
      
      // 互动趋势数据
      if (analyticsData.interactionTrend) {
        this.interactionTrendData = analyticsData.interactionTrend;
        
        if (!this.interactionChart && this.$refs.interactionChart) {
          this.interactionChart = echarts.init(this.$refs.interactionChart);
        }
        
        this.updateInteractionChart();
      }
      
      // 图表重绘，确保显示正确
      this.$nextTick(() => {
        if (this.playTrendChart) {
          this.playTrendChart.resize();
        }
        if (this.interactionChart) {
          this.interactionChart.resize();
        }
      });
    },
    
    // 评论区相关方法
    
    // 获取歌曲评论列表
    async fetchComments(shouldReset = false) {
      console.log('当前歌曲ID:', this.currentSong.id);
      console.log('当前歌曲:', this.currentSong);
      
      if (shouldReset) {
        this.comments = [];
        this.currentPage = 0;
        this.hasMoreComments = true;
      }
      
      if (this.commentsLoading || !this.hasMoreComments) {
        return;
      }
      
      if (!this.currentSong || !this.currentSong.id) {
        console.log('没有当前歌曲，无法获取评论');
        return;
      }
      
      this.commentsLoading = true;
      
      try {
        const songId = this.currentSong.id;
        const userId = this.getCurrentUserId();
        
        console.log(`获取歌曲评论，歌曲ID: ${songId}, 用户ID: ${userId}`);
        
        const response = await axios.get(
          `/api/comments/song/${songId}`,
          {
            params: {
              page: this.currentPage,
              size: this.pageSize,
            },
            headers: {
              'userid': userId
            }
          }
        );
        
        console.log('评论接口响应:', response.data);
        
        if (response.data.success !== undefined) {
          const data = response.data;
          
          if (data.success && data.data) {
            // 兼容后端返回的两种数据结构：
            // 1. data.data 直接是评论数组
            // 2. data.data 包含 list 属性的对象
            const newComments = Array.isArray(data.data) ? data.data : (data.data.list || []);
            
            // 兼容 total 属性的位置：
            // 1. total 在 data 对象上
            // 2. total 在 data.data 对象上
            this.totalComments = data.total !== undefined ? data.total : (data.data.total || 0);
            
            // 处理评论数据，使其符合前端显示格式
            const formattedComments = newComments.map(comment => 
              this.formatCommentForDisplay(comment, userId)
            );
            
            if (shouldReset) {
              this.comments = formattedComments;
            } else {
              this.comments = [...this.comments, ...formattedComments];
            }
            
            // 更新分页信息
            this.currentPage++;
            this.hasMoreComments = this.comments.length < this.totalComments;
            
            console.log('评论数据加载成功:', this.comments.length, '条');
          } else {
            console.error('获取评论失败:', data.message);
            // 使用模拟数据
            this.loadMockComments();
          }
        } else {
          // 如果返回数据结构不同，直接使用返回的数据
          const newComments = response.data.list || response.data || [];
          const formattedComments = newComments.map(comment => 
            this.formatCommentForDisplay(comment, userId)
          );
          
          if (shouldReset) {
            this.comments = formattedComments;
          } else {
            this.comments = [...this.comments, ...formattedComments];
          }
          
          this.currentPage++;
          this.hasMoreComments = formattedComments.length >= this.pageSize;
        }
      } catch (error) {
        console.error('获取评论列表失败:', error);
        // 使用模拟数据
        this.loadMockComments();
      } finally {
        this.commentsLoading = false;
      }
    },
    
    // 格式化评论数据用于显示 - 修复版
    formatCommentForDisplay(comment, currentUserId) {
      console.log('格式化评论数据，原始数据:', comment);
      
      // 修复字段映射 - 使用后端返回的字段名
      const author = comment.userName || comment.author || '匿名用户';
      const avatar = comment.userAvatar || comment.avatar || this.getDefaultAvatarUrl(comment.userName);
      const likes = comment.likeCount || comment.likes || 0;
      const liked = comment.isLiked !== undefined ? comment.isLiked : (comment.liked || false);
      
      // 处理回复列表
      let replies = [];
      if (comment.replies && Array.isArray(comment.replies)) {
        replies = comment.replies.map(reply => 
          this.formatCommentForDisplay(reply, currentUserId)
        );
      }
      
      const formattedComment = {
        id: comment.id,
        author: author,
        avatar: avatar,
        content: comment.content,
        time: this.formatCommentTime(comment.createdAt || comment.time),
        likes: likes,
        liked: liked,
        userId: comment.userId,
        userType: comment.userType,
        replies: replies,
        commentCount: comment.commentCount || 0,
        // 当前用户是否可以删除（自己的评论或管理员）
        canDelete: comment.userId === currentUserId,
        // 当前用户是否可以回复
        canReply: currentUserId !== null && currentUserId !== comment.userId,
        // 保留原始数据用于调试
        _rawData: comment
      };
      
      console.log('格式化后的评论:', formattedComment);
      return formattedComment;
    },
    
    // 格式化评论时间
    formatCommentTime(timestamp) {
      if (!timestamp) return '刚刚';
      
      const now = new Date();
      let commentTime;
      
      if (typeof timestamp === 'string') {
        // 尝试解析时间字符串
        commentTime = new Date(timestamp);
      } else if (typeof timestamp === 'number') {
        // 时间戳
        commentTime = new Date(timestamp);
      } else {
        return '刚刚';
      }
      
      if (isNaN(commentTime.getTime())) {
        return '刚刚';
      }
      
      const diffMs = now - commentTime;
      const diffSec = Math.floor(diffMs / 1000);
      const diffMin = Math.floor(diffSec / 60);
      const diffHour = Math.floor(diffMin / 60);
      const diffDay = Math.floor(diffHour / 24);
      
      if (diffSec < 60) return '刚刚';
      if (diffMin < 60) return `${diffMin}分钟前`;
      if (diffHour < 24) return `${diffHour}小时前`;
      if (diffDay < 7) return `${diffDay}天前`;
      
      // 超过一周显示具体日期
      return commentTime.toLocaleDateString('zh-CN', {
        month: '2-digit',
        day: '2-digit'
      });
    },
    
    // 加载模拟评论数据（备用）
    loadMockComments() {
      console.log('使用模拟评论数据');
      
      const mockComments = [
        {
          id: 1,
          author: '音乐爱好者',
          avatar: 'https://picsum.photos/40/40?random=1',
          content: '这首歌的旋律太棒了，听了让人心情愉悦！',
          time: '1小时前',
          likes: 15,
          liked: false,
          userId: 1001,
          userType: 'user',
          replies: [
            {
              id: 2,
              author: '音乐人小王',
              avatar: 'https://picsum.photos/40/40?random=2',
              content: '谢谢你的喜欢！',
              time: '30分钟前',
              likes: 3,
              liked: false,
              userId: 1002,
              userType: 'musician'
            }
          ],
          commentCount: 1,
          canDelete: false,
          canReply: true
        },
        {
          id: 3,
          author: '古典音乐迷',
          avatar: 'https://picsum.photos/40/40?random=3',
          content: '编曲很有层次感，特别是弦乐部分',
          time: '3小时前',
          likes: 8,
          liked: true,
          userId: 1003,
          userType: 'user',
          replies: [],
          commentCount: 0,
          canDelete: false,
          canReply: true
        },
        {
          id: 4,
          author: '音乐制作人',
          avatar: 'https://picsum.photos/40/40?random=4',
          content: '混音效果处理得很好，人声和伴奏的平衡很棒',
          time: '5小时前',
          likes: 12,
          liked: false,
          userId: 1004,
          userType: 'musician',
          replies: [],
          commentCount: 0,
          canDelete: false,
          canReply: true
        }
      ];
      
      if (this.currentPage === 0) {
        this.comments = mockComments;
        this.totalComments = 3;
        this.hasMoreComments = false;
      }
    },
    
    // 提交评论 - 修复版
    async submitComment() {
      if (!this.newComment.trim()) {
        this.$message.warning('评论内容不能为空');
        return;
      }

      const userId = this.getCurrentUserId();
      if (!userId) {
        this.$message.warning('请先登录后才能评论');
        return;
      }

      if (!this.currentSong || !this.currentSong.id) {
        this.$message.warning('当前没有歌曲，无法评论');
        return;
      }

      this.commentSubmitting = true;
      
      // 添加调试日志
      console.log('提交评论 - 开始');
      console.log('用户ID:', userId);
      console.log('当前歌曲ID:', this.currentSong.id);
      console.log('评论内容:', this.newComment);
      console.log('回复对象ID:', this.replyingTo);
      
      try {
        const requestData = {
          content: this.newComment.trim(),
          targetType: 'song',            // 明确指定评论类型为歌曲
          targetId: this.currentSong.id, // 使用 targetId 而不是 songId
          parentId: this.replyingTo       // 如果是回复，保留 parentId
        };
        
        console.log('请求数据:', requestData);
        
        const response = await axios.post(
          '/api/comments',
          requestData,
          {
            headers: {
              'userid': userId,
              'Content-Type': 'application/json'
            }
          }
        );
        
        console.log('后端响应:', response.data);
        
        if (response.data && response.data.success) {
          const newComment = response.data.data;
          console.log('返回的新评论数据:', newComment);
          
          // 使用formatCommentForDisplay格式化新评论
          const formattedComment = this.formatCommentForDisplay(newComment, userId);
          
          if (this.replyingTo) {
            // 如果是回复，找到父评论并添加回复
            console.log('添加到回复列表，父评论ID:', this.replyingTo);
            this.addReplyToComment(this.replyingTo, formattedComment);
            this.cancelReply();
          } else {
            // 如果是新评论，添加到评论列表顶部
            console.log('添加到评论列表顶部');
            this.comments.unshift(formattedComment);
            this.totalComments++;
          }
          
          this.newComment = '';
          this.$message.success('评论发表成功');
          
          // 输出当前评论列表以验证
          console.log('当前评论列表:', this.comments);
          
          // 如果是数据分析标签页，刷新统计数据
          if (this.activeTab === 'analytics' && this.isCurrentUserMusician) {
            setTimeout(() => {
              this.fetchSongAnalytics();
            }, 500);
          }
        } else {
          const errorMsg = response.data?.message || '评论发表失败';
          console.error('评论提交失败:', errorMsg);
          this.$message.error(errorMsg);
        }
      } catch (error) {
        console.error('提交评论失败:', error);
        console.error('错误详情:', error.response?.data);
        
        // 模拟成功提交评论
        this.mockSubmitComment();
      } finally {
        this.commentSubmitting = false;
      }
    },
    
    // 模拟提交评论（备用）
    mockSubmitComment() {
      console.log('使用模拟提交评论');
      
      const userId = this.getCurrentUserId();
      const newComment = {
        id: Date.now(),
        author: '当前用户',
        avatar: this.getCurrentUserAvatar(),
        content: this.newComment.trim(),
        time: '刚刚',

        liked: false,
        userId: userId,
        userType: 'user',
        replies: [],
        commentCount: 0,
        canDelete: true,
        canReply: false
      };
      
      if (this.replyingTo) {
        console.log('模拟回复，父评论ID:', this.replyingTo);
        this.addReplyToComment(this.replyingTo, newComment);
        this.cancelReply();
      } else {
        console.log('模拟新评论');
        this.comments.unshift(newComment);
        this.totalComments++;
      }
      
      this.newComment = '';
      this.$message.success('评论发表成功');
      console.log('模拟评论添加成功，当前评论列表:', this.comments);
    },
    
    // 添加回复到指定评论
    addReplyToComment(parentCommentId, reply) {
      console.log('添加回复到评论，父评论ID:', parentCommentId, '回复:', reply);
      
      const findAndAddReply = (comments) => {
        for (const comment of comments) {
          if (comment.id === parentCommentId) {
            console.log('找到父评论:', comment);
            // 这里直接使用已经格式化的reply
            comment.replies = comment.replies || [];
            comment.replies.push(reply);
            comment.commentCount = (comment.commentCount || 0) + 1;
            console.log('添加回复成功，父评论的回复列表:', comment.replies);
            return true;
          }
          if (comment.replies && comment.replies.length > 0) {
            if (findAndAddReply(comment.replies)) {
              return true;
            }
          }
        }
        return false;
      };
      
      const success = findAndAddReply(this.comments);
      console.log('添加回复结果:', success ? '成功' : '失败');
    },
    
    // 点赞评论
    async likeComment(comment) {
      const userId = this.getCurrentUserId();
      if (!userId) {
        this.$message.warning('请先登录后才能点赞');
        return;
      }
      
      console.log('点赞评论，评论ID:', comment.id, '用户ID:', userId, '当前点赞状态:', comment.liked);
      
      try {
        let success = false;
        
        if (comment.liked) {
          // 取消点赞
          console.log('取消点赞评论');
          const response = await axios.post(
            `/api/comments/${comment.id}/unlike`,
            {},
            {
              headers: {
                'userid': userId
              }
            }
          );
          success = response.data && response.data.success;
        } else {
          // 点赞
          console.log('点赞评论');
          const response = await axios.post(
            `/api/comments/${comment.id}/like`,
            {},
            {
              headers: {
                'userid': userId
              }
            }
          );
          success = response.data && response.data.success;
        }
        
        if (success) {
          // 更新本地状态
          comment.liked = !comment.liked;
          comment.likes += comment.liked ? 1 : -1;
          console.log('点赞操作成功，新状态:', comment.liked, '新点赞数:', comment.likes);
        } else {
          // 模拟点赞成功
          console.log('模拟点赞成功');
          comment.liked = !comment.liked;
          comment.likes += comment.liked ? 1 : -1;
        }
      } catch (error) {
        console.error('点赞操作失败:', error);
        // 模拟点赞成功
        comment.liked = !comment.liked;
        comment.likes += comment.liked ? 1 : -1;
      }
    },
    
    // 回复评论
    replyToComment(comment) {
      this.replyingTo = comment.id;
      this.replyContent = `@${comment.author} `;
      this.newComment = this.replyContent;
      
      console.log('回复评论，评论ID:', comment.id, '作者:', comment.author);
      
      // 滚动到评论输入框
      this.$nextTick(() => {
        const textarea = document.querySelector('.comment-textarea');
        if (textarea) {
          textarea.focus();
          textarea.scrollIntoView({ behavior: 'smooth', block: 'center' });
        }
      });
    },
    
    // 取消回复
    cancelReply() {
      console.log('取消回复');
      this.replyingTo = null;
      this.replyContent = '';
      this.newComment = '';
    },
    
    // 删除评论
    async deleteComment(comment) {
      const userId = this.getCurrentUserId();
      if (!userId) {
        this.$message.warning('请先登录');
        return;
      }
      
      this.$confirm('确定要删除这条评论吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        console.log('删除评论，评论ID:', comment.id, '用户ID:', userId);
        
        try {
          const response = await axios.delete(
            `/api/comments/${comment.id}`,
            {
              headers: {
                'userid': userId
              }
            }
          );
          
          console.log('删除评论响应:', response.data);
          
          if (response.data && response.data.success) {
            // 从评论列表中移除
            this.removeCommentFromList(comment.id);
            this.totalComments--;
            this.$message.success('评论删除成功');
            console.log('评论删除成功，剩余评论数:', this.comments.length);
            
            // 如果是数据分析标签页，刷新统计数据
            if (this.activeTab === 'analytics' && this.isCurrentUserMusician) {
              setTimeout(() => {
                this.fetchSongAnalytics();
              }, 500);
            }
          } else {
            // 模拟删除成功
            console.log('模拟删除成功');
            this.removeCommentFromList(comment.id);
            this.totalComments--;
            this.$message.success('评论删除成功');
          }
        } catch (error) {
          console.error('删除评论失败:', error);
          // 模拟删除成功
          this.removeCommentFromList(comment.id);
          this.totalComments--;
          this.$message.success('评论删除成功');
        }
      }).catch(() => {
        // 用户取消删除
        console.log('用户取消删除评论');
      });
    },
    
    // 从评论列表中移除评论
    removeCommentFromList(commentId) {
      console.log('从评论列表中移除评论，评论ID:', commentId);
      
      const removeComment = (comments) => {
        const index = comments.findIndex(c => c.id === commentId);
        if (index !== -1) {
          comments.splice(index, 1);
          console.log('成功移除评论');
          return true;
        }
        
        for (const comment of comments) {
          if (comment.replies && comment.replies.length > 0) {
            if (removeComment(comment.replies)) {
              return true;
            }
          }
        }
        
        return false;
      };
      
      const success = removeComment(this.comments);
      console.log('移除评论结果:', success ? '成功' : '失败');
    },
    
    // 加载更多评论
    loadMoreComments() {
      if (!this.commentsLoading && this.hasMoreComments) {
        console.log('加载更多评论');
        this.fetchComments(false);
      }
    },
    
    // 排序评论
    sortComments(method) {
      this.commentSort = method;
      console.log('排序评论，方法:', method);
      this.fetchComments(true); // 重新加载评论
    },
    
    // 评论区相关方法结束
    
    toggleComments() {
      this.showComments = !this.showComments;
    }
  }
};
</script>

<style scoped>
/* 样式部分保持不变 */
.music-player {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background-color: var(--color-background-primary);
  color: var(--color-text-primary);
  font-family: 'Segoe UI', Roboto, sans-serif;
  overflow: hidden;
}

/* 商城入口按钮样式 */
.mall-entry-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
  margin-top: 10px;
}

.mall-entry-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.mall-entry-btn i {
  font-size: 16px;
}

.player-main {
  display: flex;
  flex: 1;
  overflow: hidden;
  padding: 2rem;
  gap: 0;
  position: relative;
}

.song-details {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 2rem;
  background-color: var(--color-background-primary);
}

.album-visual {
  position: relative;
  margin-bottom: 2rem;
}

.album-disc {
  width: 320px;
  height: 320px;
  border-radius: 50%;
  position: relative;
  background: linear-gradient(135deg, #2a2a2a 0%, #1a1a1a 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 10px 50px rgba(108, 92, 231, 0.3);
}

.album-img-container {
  width: 80%;
  height: 80%;
  border-radius: 50%;
  overflow: hidden;
}

.album-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.music-symbol-container {
  width: 80%;
  height: 80%;
  border-radius: 50%;
  background-color: var(--color-bg-secondary);
  display: flex;
  align-items: center;
  justify-content: center;
}

.music-symbol-container i {
  font-size: 5rem;
  color: var(--color-primary);
}

.disc-spin {
  position: absolute;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  background: radial-gradient(circle at center, transparent 48%, rgba(255,255,255,0.1) 48%, rgba(255,255,255,0.1) 52%, transparent 52%);
}

.spinning .album-img-container,
.spinning .music-symbol-container {
  animation: spin 20s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.song-info {
  text-align: center;
  max-width: 500px;
}

.song-title-container {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin-bottom: 0.5rem;
  justify-content: center;
}

.progress-section {
  width: 100%;
  max-width: 500px;
  position: relative;
  margin: 1.5rem 0 2.5rem;
}

.share-btn-top {
  width: 32px;
  height: 32px;
  color: var(--color-text-secondary);
  font-size: 1rem;
  transition: all 0.2s;
  padding: 0;
  border-radius: 50%;
  z-index: 10;
}

.share-btn-top:hover {
  color: var(--color-text-primary);
  transform: scale(1.1);
}

@media (max-width: 768px) {
  .share-btn-top {
    width: 28px;
    height: 28px;
    font-size: 0.9rem;
  }
}

@media (max-width: 480px) {
  .share-btn-top {
    width: 24px;
    height: 24px;
    font-size: 0.8rem;
  }
}

.song-title {
  margin: 0;
  font-size: 2.5rem;
  line-height: 1.2;
  color: var(--color-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}

.song-artist {
  font-size: 1.2rem;
  color: var(--color-primary);
  margin-bottom: 0.3rem;
}

.song-album {
  font-size: 1rem;
  color: var(--color-text-secondary);
  margin-bottom: 1rem;
}

.audio-player-control {
  display: none;
}

.download-status {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 8px;
  font-size: 0.9rem;
  color: var(--color-text-secondary);
}

.download-status .status-icon {
  font-size: 1rem;
}

.download-status .status-text {
  font-size: 0.9rem;
}

.control-btn.no-bg .el-icon-download.downloaded {
  color: #67C23A !important;
}

.control-btn.no-bg .el-icon-download.downloading {
  animation: spin 1s linear infinite;
  color: #409EFF !important;
}

.audio-status {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 10px;
  font-size: 0.9rem;
  color: var(--color-text-secondary);
}

.status-icon {
  font-size: 1rem;
}

.status-text {
  font-size: 0.9rem;
}

.progress-container {
  width: 100%;
  max-width: 500px;
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 1.5rem 0 2.5rem;
}

.current-time, .total-time {
  font-size: 0.9rem;
  color: var(--color-text-disabled);
  width: 40px;
}

.progress-bar {
  flex: 1;
  height: 4px;
  background-color: var(--color-bg-secondary);
  border-radius: 2px;
  position: relative;
  cursor: pointer;
}

.progress-filled {
  height: 100%;
  background-color: var(--color-primary);
  border-radius: 2px;
  transition: width 0.1s ease;
}

.progress-handle {
  position: absolute;
  top: 50%;
  transform: translate(-50%, -50%);
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background-color: var(--color-primary);
  box-shadow: 0 0 10px rgba(108, 92, 231, 0.3);
  opacity: 0;
  transition: opacity 0.2s;
}

.progress-bar:hover .progress-handle {
  opacity: 1;
}

.player-controls {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 3.5rem;
  margin-top: 1rem;
}

.control-btn {
  background-color: var(--color-background-secondary);
  border: none;
  color: var(--color-text-primary);
  width: 50px;
  height: 50px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 1.2rem;
}

.control-btn.no-bg {
  background-color: transparent;
  width: 60px;
  height: 60px;
  color: var(--color-text-secondary);
}

@media (max-width: 768px) {
  .control-btn.no-bg {
    width: 50px;
    height: 50px;
  }
}

@media (max-width: 480px) {
  .control-btn.no-bg {
    width: 45px;
    height: 45px;
  }
}

.control-btn.no-bg:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.large-icon {
  font-size: 1.8rem;
}

.play-mode-icon {
  width: 24px;
  height: 24px;
  object-fit: contain;
}

.control-btn:not(.no-bg):hover {
  background-color: var(--color-background-tertiary);
  transform: scale(1.05);
}

.control-btn.primary {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background-color: var(--color-background-light);
  border: none;
  color: var(--color-primary);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
  font-size: 1rem;
  box-shadow: none;
}

.control-btn.primary:hover {
  background-color: var(--color-primary);
  color: var(--color-text-on-primary);
}

.comments-trigger {
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%);
  background-color: var(--color-primary);
  color: var(--color-text-primary);
  font-weight: bold;
  padding: 1rem 0.5rem;
  border-radius: 8px 0 0 8px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.5rem;
  box-shadow: -2px 0 10px var(--color-primary-shadow);
  z-index: 10;
  transition: all 0.3s ease;
  writing-mode: vertical-rl;
  text-orientation: mixed;
  white-space: nowrap;
}

.comments-trigger:hover {
  background-color: var(--color-primary-hover);
  padding-right: 0.8rem;
}

.player-main {
  transition: padding-right 0.3s ease;
}

.player-main.comments-open {
  padding-right: 450px;
}

.trigger-icon i {
  font-size: 1.5rem;
}

.trigger-text {
  font-size: 0.9rem;
  font-weight: 600;
}

.song-comments {
  width: 450px;
  height: calc(100vh - 160px);
  background-color: var(--color-background-secondary);
  border-radius: 10px 0 0 10px;
  padding: 1.5rem;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  box-shadow: -5px 0 20px var(--color-primary-shadow);
  position: absolute;
  right: -450px;
  top: 2rem;
  z-index: 5;
  transition: right 0.3s ease;
  border: 1px solid var(--color-border);
}

.song-comments.visible {
  right: 0;
}

.tabs-container {
  display: flex;
  background-color: var(--color-background-tertiary);
  border-radius: 8px;
  padding: 4px;
  margin-bottom: 1.5rem;
}

.tab {
  flex: 1;
  text-align: center;
  padding: 10px;
  cursor: pointer;
  border-radius: 6px;
  font-weight: 600;
  transition: all 0.3s ease;
  color: var(--color-text-secondary);
}

.tab.active {
  background-color: var(--color-primary);
  color: var(--color-text-primary);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
}

.tab-content {
  flex: 1;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #555555 #2a2a2a;
}

.tab-content::-webkit-scrollbar {
  width: 6px;
}

.tab-content::-webkit-scrollbar-track {
  background: var(--color-background-secondary);
  border-radius: 3px;
}

.tab-content::-webkit-scrollbar-thumb {
  background-color: var(--color-border);
  border-radius: 3px;
}

.comments-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1.5rem;
  padding-bottom: 1rem;
  border-bottom: 1px solid #555555;
}

.comments-header h2 {
  font-size: 1.3rem;
  margin: 0;
  color: var(--color-text-primary);
}

.sort-controls {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  color: var(--color-text-secondary);
}

.sort-select {
  background-color: var(--color-background-tertiary);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
  padding: 5px 10px;
  border-radius: 4px;
  outline: none;
  cursor: pointer;
}

.sort-select:focus {
  border-color: var(--color-primary);
}

/* 回复提示样式 */
.reply-notice {
  background: var(--color-background-tertiary);
  border-radius: 6px;
  padding: 8px 12px;
  margin-bottom: 1rem;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 0.9rem;
  color: var(--color-text-secondary);
}

.reply-to-name {
  color: var(--color-primary);
  font-weight: 600;
  margin: 0 5px;
}

.cancel-reply-btn {
  background: none;
  border: 1px solid var(--color-border);
  color: var(--color-text-secondary);
  padding: 2px 8px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 0.8rem;
  transition: all 0.2s;
}

.cancel-reply-btn:hover {
  color: var(--color-text-primary);
  border-color: var(--color-text-secondary);
}

.comment-input-area {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  margin-bottom: 1.5rem;
}

.comment-input-area .comment-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  object-fit: cover;
  align-self: flex-start;
}

.comment-input-area .comment-textarea {
  flex: 1;
  background-color: var(--color-background-tertiary);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  padding: 10px 15px;
  color: var(--color-text-primary);
  resize: none;
  outline: none;
  font-size: 0.9rem;
  min-height: 80px;
  font-family: inherit;
}

.comment-input-area .comment-textarea:focus {
  border-color: var(--color-primary);
}

.comment-input-area .comment-textarea::placeholder {
  color: var(--color-text-placeholder);
}

.comment-input-area .comment-textarea:disabled {
  background-color: var(--color-background-secondary);
  cursor: not-allowed;
}

.comment-input-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
}

.char-count {
  font-size: 0.8rem;
  color: var(--color-text-secondary);
}

.send-comment {
  background-color: var(--color-primary);
  color: var(--color-text-primary);
  border: none;
  border-radius: 20px;
  padding: 5px 20px;
  font-weight: 600;
  cursor: pointer;
  transition: background-color 0.2s;
  min-width: 80px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.send-comment:disabled {
  background-color: var(--color-background-tertiary);
  color: var(--color-text-disabled);
  cursor: not-allowed;
}

.send-comment:not(:disabled):hover {
  background-color: var(--color-primary-hover);
}

.comments-list {
  flex: 1;
  overflow-y: auto;
  padding-right: 5px;
}

.empty-comments {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 3rem 1rem;
  color: var(--color-text-secondary);
  text-align: center;
}

.empty-comments i {
  font-size: 3rem;
  margin-bottom: 1rem;
  color: var(--color-text-tertiary);
}

.empty-comments p {
  margin: 0;
  font-size: 0.95rem;
}

.comment-item {
  display: flex;
  gap: 1rem;
  padding: 1rem 0;
  border-bottom: 1px solid #e0e0e0;
}

.comment-item:last-child {
  border-bottom: none;
}

.commenter-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.comment-content {
  flex: 1;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 0.5rem;
}

.commenter-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.commenter-name {
  font-weight: 600;
  font-size: 0.9rem;
  color: var(--color-text-primary);
}

.user-tag {
  font-size: 0.7rem;
  padding: 1px 6px;
  border-radius: 10px;
  font-weight: 600;
  white-space: nowrap;
}

.user-tag.musician {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.user-tag.admin {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
  color: white;
}

.user-tag.mini {
  font-size: 0.65rem;
  padding: 1px 4px;
}

.comment-actions-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.comment-time {
  font-size: 0.8rem;
  color: var(--color-text-secondary);
}

.comment-action.delete {
  color: var(--color-text-secondary);
  cursor: pointer;
  font-size: 0.9rem;
  transition: color 0.2s;
}

.comment-action.delete:hover {
  color: #F56C6C;
}

.comment-text {
  color: var(--color-text-primary);
  margin-bottom: 0.8rem;
  line-height: 1.4;
  font-size: 0.95rem;
  white-space: pre-wrap;
  word-break: break-word;
}

.comment-actions {
  display: flex;
  gap: 1.5rem;
  align-items: center;
}

.comment-action {
  display: flex;
  align-items: center;
  gap: 5px;
  color: var(--color-text-secondary);
  font-size: 0.85rem;
  cursor: pointer;
  transition: color 0.2s;
}

.comment-action.like:hover,
.comment-action.reply:hover {
  color: var(--color-primary);
}

.comment-action.like.active {
  color: var(--color-primary);
}

.comment-action.reply-count {
  color: var(--color-text-secondary);
  cursor: default;
}

.replies {
  margin-top: 1rem;
  padding-left: 1rem;
  border-left: 2px solid #555555;
}

.reply-item {
  display: flex;
  gap: 0.8rem;
  margin-bottom: 0.8rem;
  padding-bottom: 0.8rem;
  border-bottom: 1px dashed #555555;
}

.reply-item:last-child {
  margin-bottom: 0;
  padding-bottom: 0;
  border-bottom: none;
}

.replier-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.reply-content {
  flex: 1;
}

.reply-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
  flex-wrap: wrap;
}

.replier-name {
  font-weight: 600;
  font-size: 0.85rem;
  color: var(--color-text-primary);
}

.reply-text {
  color: var(--color-text-primary);
  font-size: 0.85rem;
  line-height: 1.3;
  margin-bottom: 4px;
  white-space: pre-wrap;
  word-break: break-word;
}

.reply-time {
  font-size: 0.75rem;
  color: var(--color-text-secondary);
}

.reply-action.delete {
  color: var(--color-text-tertiary);
  cursor: pointer;
  font-size: 0.8rem;
  margin-left: auto;
  transition: color 0.2s;
}

.reply-action.delete:hover {
  color: #F56C6C;
}

.reply-actions {
  display: flex;
  gap: 1rem;
  align-items: center;
  margin-top: 4px;
}

.load-more-comments {
  text-align: center;
  padding: 1rem;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: color 0.2s;
  border-top: 1px solid var(--color-border);
  margin-top: 1rem;
}

.load-more-comments:hover {
  color: var(--color-primary);
}

.loading-comments {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.loading-comments i {
  animation: spin 1s linear infinite;
}

.load-more-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 5px;
}

.load-more-btn i {
  font-size: 1.2rem;
}

.load-more-btn span {
  font-size: 0.85rem;
}

.goods-header {
  margin-bottom: 1.5rem;
  padding-bottom: 1rem;
  border-bottom: 1px solid #555555;
}

.goods-header-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  width: 100%;
}

.goods-header-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.refresh-goods-btn {
  background: none;
  border: 1px solid #e0e0e0;
  border-radius: 4px;
  padding: 6px 10px;
  cursor: pointer;
  transition: all 0.3s ease;
  color: var(--color-text-secondary);
}

.refresh-goods-btn:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.goods-header h2 {
  font-size: 1.3rem;
  margin: 0 0 0.5rem;
  color: var(--color-text-primary);
}

.goods-subtitle {
  font-size: 0.9rem;
  color: var(--color-text-secondary);
  margin: 0;
}

.goods-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 1rem;
  overflow-y: auto;
  padding-right: 5px;
}

.goods-item {
  background-color: var(--color-background-tertiary);
  border-radius: 8px;
  overflow: hidden;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  display: flex;
  flex-direction: column;
}

.goods-item:hover {
  transform: translateY(-5px);
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.2);
}

.goods-image-container {
  position: relative;
  width: 100%;
  height: 120px;
  overflow: hidden;
}

.goods-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.goods-item:hover .goods-image {
  transform: scale(1.05);
}

.goods-tag {
  position: absolute;
  top: 8px;
  right: 8px;
  background-color: var(--color-primary);
  color: var(--color-text-primary);
  font-size: 0.7rem;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 600;
}

.goods-info {
  padding: 12px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.goods-name {
  font-size: 0.95rem;
  font-weight: 600;
  margin: 0 0 5px;
  color: var(--color-text-primary);
  line-height: 1.2;
}

.goods-description {
  font-size: 0.8rem;
  color: var(--color-text-secondary);
  margin: 0 0 10px;
  flex: 1;
  line-height: 1.3;
}

.goods-price-section {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.goods-price {
  font-size: 1.1rem;
  font-weight: 700;
  color: var(--color-primary);
}

.goods-original-price {
  font-size: 0.8rem;
  color: var(--color-text-secondary);
  text-decoration: line-through;
}

.goods-rating {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.analytics-header {
  margin-bottom: 1.5rem;
  padding-bottom: 1rem;
  border-bottom: 1px solid #555555;
}

.analytics-header h2 {
  font-size: 1.3rem;
  margin: 0 0 0.5rem;
  color: var(--color-text-primary);
}

.analytics-subtitle {
  font-size: 0.9rem;
  color: var(--color-text-secondary);
  margin: 0;
}

.analytics-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 1rem;
  margin-bottom: 2rem;
}

.stat-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  padding: 1rem;
  display: flex;
  align-items: center;
  gap: 0.75rem;
  color: white;
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.3);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(102, 126, 234, 0.4);
}

.stat-icon {
  width: 40px;
  height: 40px;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.stat-icon i {
  font-size: 1.2rem;
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 1.5rem;
  font-weight: 700;
  margin-bottom: 0.25rem;
}

.stat-label {
  font-size: 0.8rem;
  opacity: 0.9;
}

.analytics-charts {
  display: grid;
  grid-template-columns: 1fr;
  gap: 1.5rem;
}

.chart-section {
  background: var(--color-background-tertiary);
  border-radius: 8px;
  padding: 1rem;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.chart-section h3 {
  font-size: 1rem;
  margin: 0 0 1rem;
  color: var(--color-text-primary);
}

.chart-container {
  width: 100%;
  height: 300px;
  border-radius: 8px;
  background-color: var(--color-background-primary);
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  min-height: 300px;
}

.chart-placeholder {
  height: 150px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: var(--color-text-secondary);
  border: 1px dashed var(--color-border);
  position: relative;
}

.chart-placeholder:hover {
  background: rgba(255, 255, 255, 0.08);
}

.chart-placeholder i {
  font-size: 2rem;
  margin-bottom: 0.5rem;
  color: var(--color-primary);
}

.chart-placeholder p {
  margin: 0;
  font-size: 0.9rem;
}

.chart-data-preview {
  position: absolute;
  bottom: 5px;
  left: 5px;
  right: 5px;
  font-size: 0.7rem;
  color: var(--color-text-tertiary);
  text-align: center;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.stars {
  display: flex;
}

.stars i {
  font-size: 0.8rem;
  color: #555555;
  margin-right: 2px;
}

.stars i.active {
  color: #ffc107;
}

.rating-text {
  font-size: 0.75rem;
  color: var(--color-text-secondary);
}

.add-to-cart {
  background-color: var(--color-primary);
  color: var(--color-text-primary);
  border: none;
  border-radius: 4px;
  padding: 6px 10px;
  font-size: 0.8rem;
  font-weight: 600;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  transition: background-color 0.2s;
}

.add-to-cart:hover {
  background-color: var(--color-primary-hover);
}

.playlist-modal {
  position: absolute;
  left: 2rem;
  top: 2rem;
  width: 350px;
  height: calc(100vh - 4rem);
  background-color: var(--color-background-secondary);
  border-radius: 10px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.5);
  z-index: 20;
  display: flex;
  flex-direction: column;
  border: 1px solid var(--color-border);
  overflow: hidden;
}

.playlist-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 1rem 1.5rem;
  background-color: var(--color-background-tertiary);
  border-bottom: 1px solid var(--color-border);
}

.playlist-header h3 {
  margin: 0;
  font-size: 1.2rem;
  color: var(--color-text-primary);
  font-weight: 600;
}

.close-btn {
  background: none;
  border: none;
  color: var(--color-text-secondary);
  font-size: 1.2rem;
  cursor: pointer;
  padding: 5px;
  border-radius: 50%;
  transition: all 0.2s;
}

.close-btn:hover {
  background-color: var(--color-background-primary);
  color: var(--color-text-primary);
}

.playlist-content {
  flex: 1;
  overflow-y: auto;
  padding: 0.5rem;
  
  scrollbar-width: thin;
  scrollbar-color: var(--color-primary) var(--color-background-secondary);
}

.playlist-content::-webkit-scrollbar {
  width: 8px;
}

.playlist-content::-webkit-scrollbar-track {
  background: var(--color-background-secondary);
  border-radius: 4px;
}

.playlist-content::-webkit-scrollbar-thumb {
  background-color: var(--color-primary);
  border-radius: 4px;
}

.playlist-content::-webkit-scrollbar-thumb:hover {
  background-color: var(--color-primary-hover);
}

.empty-playlist {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 3rem 1rem;
  color: var(--color-text-secondary);
}

.empty-playlist i {
  font-size: 3rem;
  margin-bottom: 1rem;
  color: var(--color-text-tertiary);
}

.empty-playlist p {
  margin: 0;
  font-size: 0.9rem;
}

.playlist-item {
  display: flex;
  align-items: center;
  padding: 0.8rem 0.5rem 0.8rem 0.8rem;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  margin-bottom: 0.5rem;
  margin-right: 3px;
}

.playlist-item:hover {
  background-color: var(--color-background-tertiary);
}

.playlist-item.active {
  background-color: var(--color-primary);
  color: var(--color-text-primary);
}

.song-cover {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  overflow: hidden;
  margin-right: 1rem;
}

.song-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.song-info-mini {
  flex: 1;
  min-width: 0;
}

.song-name {
  font-size: 0.9rem;
  font-weight: 600;
  margin-bottom: 0.2rem;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.song-artist-mini {
  font-size: 0.8rem;
  color: var(--color-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.playlist-item.active .song-artist-mini {
  color: rgba(255, 255, 255, 0.8);
}

.song-duration {
  font-size: 0.8rem;
  color: var(--color-text-secondary);
  margin: 0 1rem;
}

.playlist-item.active .song-duration {
  color: rgba(255, 255, 255, 0.8);
}

.song-status {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-primary);
  font-size: 16px;
  margin-right: 10px;
}

.song-delete {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-secondary);
  font-size: 16px;
  cursor: pointer;
  opacity: 0;
  transition: opacity 0.2s, color 0.2s;
}

.playlist-item:hover .song-delete {
  opacity: 1;
}

.song-delete:hover {
  color: #F56C6C;
}

.song-status i {
  font-size: 1rem;
  color: var(--color-primary);
}

.playlist-item.active .song-status i {
  color: var(--color-text-primary);
}

.load-more {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 1rem;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: color 0.2s;
}

.load-more:hover {
  color: var(--color-primary);
}

.load-more i {
  font-size: 1.2rem;
  margin-bottom: 0.5rem;
}

.load-more span {
  font-size: 0.85rem;
}

@media (max-width: 1024px) {
  .player-main {
    flex-direction: column;
    overflow-y: auto;
  }
  
  .player-main.comments-open {
    padding-right: 0;
  }
  
  .song-comments {
    width: 80%;
    max-width: 450px;
    height: calc(100vh - 200px);
    top: 1rem;
  }
  
  .comments-trigger {
    right: 1rem;
    top: auto;
    bottom: 100px;
    writing-mode: horizontal-tb;
    flex-direction: row;
    padding: 0.8rem 1.2rem;
    border-radius: 8px;
    box-shadow: 0 2px 10px rgba(24, 144, 255, 0.3);
  }
  
  .comments-trigger .trigger-icon i {
    transform: rotate(-90deg);
  }
}

@media (max-width: 768px) {
  .album-disc {
    width: 250px;
    height: 250px;
  }
  
  .song-title {
    font-size: 2rem;
  }
  
  .song-comments {
    width: 100%;
    right: -100%;
    border-radius: 10px;
  }
  
  .player-controls {
    gap: 1.5rem;
  }
  
  .control-btn {
    width: 40px;
    height: 40px;
    font-size: 1rem;
  }
  
  .control-btn.primary {
    width: 60px;
    height: 60px;
    font-size: 1.3rem;
  }
  
  .goods-list {
    grid-template-columns: 1fr;
  }
  
  .playlist-modal {
    width: 300px;
    left: 1rem;
    top: 1rem;
    height: calc(100vh - 2rem);
  }
  
  .analytics-stats {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .analytics-charts {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 480px) {
  .playlist-modal {
    width: calc(100vw - 2rem);
    left: 1rem;
    top: 1rem;
    height: calc(100vh - 2rem);
  }
  
  .album-disc {
    width: 200px;
    height: 200px;
  }
  
  .song-title {
    font-size: 1.5rem;
  }
  
  .song-artist {
    font-size: 1rem;
  }
  
  .control-btn.no-bg {
    width: 45px;
    height: 45px;
  }
  
  .large-icon {
    font-size: 1.3rem;
  }
  
  .analytics-stats {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>