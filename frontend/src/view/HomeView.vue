<template>
  <div class="home">
    <!-- 顶部轮播图 - 优化版 -->
    <div class="carousel-section">
      <el-carousel 
        :interval="4000" 
        height="500px" 
        arrow="always" 
        indicator-position="outside"
        :autoplay="true"
        :loop="true"
        :pause-on-hover="true"
        class="enhanced-carousel"
        ref="myCarousel"
      >
        <el-carousel-item v-for="(slide, index) in carouselSlides" :key="index">
          <div 
            class="carousel-slide-content" 
            @mouseenter="handleSlideHover(index)"
            @mouseleave="handleSlideLeave(index)"
            @click="handleSlideClick(index)"
            :class="{ 'active-slide': currentSlide === index }"
          >
            <div class="slide-image-wrapper">
              <!-- 背景图片 -->
              <img :src="slide.image" :alt="slide.title" class="slide-image" />
              
              <!-- 渐变遮罩 -->
              <div class="gradient-overlay"></div>
              
              <!-- 内容区域 -->
              <div class="slide-content">
                <!-- 标签区域 -->
                <div class="slide-header">
                  <div class="category-tag" v-if="slide.category">
                    <span>{{ slide.category }}</span>
                  </div>
                  <div class="slide-indicator">
                    {{ index + 1 }} / {{ carouselSlides.length }}
                  </div>
                </div>
                
                <!-- 标题区域 -->
                <div class="title-section">
                  <h2 class="slide-title">{{ slide.title }}</h2>
                  <p class="slide-subtitle" v-if="slide.subtitle">{{ slide.subtitle }}</p>
                </div>
                

              </div>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </div>

    <!-- 搜索框区域 -->
    <div class="search-section">
      <div class="search-container">
        <el-input
          v-model="searchQuery"
          placeholder="搜索歌曲、歌手、专辑、歌单..."
          class="search-input"
          size="large"
          @keyup.enter="performSearch"
          @click.stop=""
        >
          <template #append>
            <el-button type="primary" icon="el-icon-search" @click.stop="performSearch">搜索</el-button>
          </template>
        </el-input>
      </div>
    </div>

    <!-- 快速访问 -->
    <div class="quick-access">
      <div class="section-header">
        <h2 class="section-title">快速访问</h2>
        <p class="section-desc">直达你喜欢的音乐内容</p>
      </div>
      <div class="access-container">
        <div class="access-grid">
          <!-- 添加搜索入口 -->
          <div class="access-item" @click="goToSearch">
            <div class="access-icon" style="background-color: var(--color-success)">
              <i class="el-icon-search"></i>
            </div>
            <div class="access-info">
              <h3>音乐搜索</h3>
              <p>发现更多好音乐</p>
            </div>
            <i class="el-icon-arrow-right access-arrow"></i>
          </div>
          
          <div class="access-item" v-for="item in accessItems" :key="item.id" @click="handleAccess(item)">
            <div class="access-icon" :style="{backgroundColor: item.color}">
              <i :class="item.icon"></i>
            </div>
            <div class="access-info">
              <h3>{{ item.title }}</h3>
              <p>{{ item.desc }}</p>
            </div>
            <i class="el-icon-arrow-right access-arrow"></i>
          </div>
        </div>
      </div>
    </div>

    <!-- 推荐歌单 -->
    <div class="recommend-playlists">
      <div class="section-header">
        <h2 class="section-title">推荐歌单</h2>
        <router-link to="/playlists/more" class="view-more">查看更多 <i class="el-icon-arrow-right"></i></router-link>
      </div>
      
      <!-- 加载状态 -->
      <div v-if="loadingPlaylists" class="loading-playlists">
        <div class="loading-playlist-item" v-for="n in 5" :key="n">
          <div class="playlist-cover skeleton"></div>
          <div class="playlist-info">
            <div class="playlist-name skeleton"></div>
            <div class="playlist-desc skeleton"></div>
          </div>
        </div>
      </div>
      
      <div v-else class="playlists-grid">
        <div class="playlist-item" v-for="playlist in playlists" :key="playlist.id" @click="goToPlaylistDetail(playlist)">
          <div class="playlist-cover">
            <img :src="playlist.cover" alt="歌单封面">
            <div class="playlist-overlay">
              <div class="play-actions">
                <i class="el-icon-video-play play-icon"></i>
              </div>
            </div>
          </div>
          <div class="playlist-info">
            <h4 class="playlist-name">{{ playlist.name }}</h4>
            <p class="playlist-desc">{{ playlist.desc }}</p>
          </div>
        </div>
        
        <!-- 无数据时显示 -->
        <div v-if="!loadingPlaylists && playlists.length === 0" class="no-playlists">
          <i class="el-icon-folder-opened"></i>
          <p>暂无推荐歌单</p>
          <el-button type="text" @click="fetchRecommendedPlaylists">刷新</el-button>
        </div>
      </div>
    </div>

    <!-- 新歌首发 -->
    <div class="new-songs">
      <div class="section-header">
        <div class="section-title-wrapper">
          <h2 class="section-title">新歌首发</h2>
          <!-- 刷新控制区域 -->
          <div class="refresh-controls">
            <i 
              class="el-icon-refresh refresh-icon" 
              @click="refreshNow"
              :class="{ 'refreshing': loadingSongs }"
              :title="loadingSongs ? '正在刷新...' : '手动刷新'"
            ></i>
            <span class="auto-refresh-info" v-if="lastRefreshTime">
              自动刷新
            </span>
          </div>
        </div>
        <button class="view-more" @click="goToRankPage">查看更多 <i class="el-icon-arrow-right"></i></button>
      </div>
      
      <!-- 加载状态 -->
      <div v-if="loadingSongs" class="loading-songs">
        <div class="loading-item" v-for="n in 5" :key="n">
          <div class="song-rank skeleton"></div>
          <div class="song-cover skeleton"></div>
          <div class="song-details">
            <div class="song-name skeleton"></div>
            <div class="song-artist skeleton"></div>
          </div>
          <div class="song-duration skeleton"></div>
          <div class="song-actions">
            <div class="action-icon skeleton"></div>
            <div class="heart-icon skeleton"></div>
          </div>
        </div>
      </div>
      
      <!-- 歌曲列表 -->
      <div v-else class="songs-list">
        <div 
          class="song-item" 
          v-for="(song, index) in newSongs" 
          :key="song.id" 
          @click="playSong(song)"
          :title="`点击播放: ${song.name} - ${song.artist}`"
        >
          <div class="song-rank">
            <span :class="{ 'top-rank': index < 3 }">{{ index + 1 }}</span>
          </div>
          <div class="song-cover" @click.stop="showSongDetail(song)">
            <img :src="song.cover" alt="歌曲封面" @error="song.cover = getDefaultCover(song.artist)">
            <div class="song-cover-overlay">
              <i class="el-icon-video-play play-overlay-icon"></i>
            </div>
          </div>
          <div class="song-details">
            <h4 class="song-name" @click.stop="showSongDetail(song)">
              {{ song.name }}
              <span v-if="song.audioFormat" class="song-format">({{ song.audioFormat }})</span>
            </h4>
            <p class="song-artist">{{ song.artist }}</p>
          </div>
          <div class="song-duration">{{ song.duration }}</div>
          <div class="song-actions">
            <i 
              class="el-icon-video-play action-icon" 
              @click.stop="playSong(song)"
              title="播放"
            ></i>
            <div 
              class="action-icon heart-icon cursor-pointer transition-all duration-300 ease-in-out transform hover:scale-120"
              @click.stop="toggleLike(song)"
              :title="song.liked ? '取消收藏' : '收藏'"
            >
              <svg v-if="song.liked" class="w-5 h-5 text-red-500" fill="currentColor" viewBox="0 0 20 20">
                <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
              </svg>
              <svg v-else class="w-5 h-5 text-gray-400 hover:text-gray-600" fill="currentColor" viewBox="0 0 20 20">
                <path fill-rule="evenodd" d="M3.172 5.172a4 4 0 015.656 0L10 6.343l1.172-1.171a4 4 0 115.656 5.656L10 17.657l-6.828-6.829a4 4 0 010-5.656z" clip-rule="evenodd" />
              </svg>
            </div>
            <i 
              class="el-icon-info action-icon info-icon"
              @click.stop="showSongDetail(song)"
              title="详细信息"
            ></i>
          </div>
        </div>
        
        <!-- 无数据时显示 -->
        <div v-if="!loadingSongs && newSongs.length === 0" class="no-songs">
          <i class="el-icon-headset"></i>
          <p>暂无新歌，请稍后再试</p>
          <el-button type="text" @click="refreshNow">刷新</el-button>
        </div>
      </div>
    </div>

    <!-- 热门歌手 -->
    <div class="hot-artists">
      <div class="section-header">
        <h2 class="section-title">热门歌手</h2>
        <router-link to="/musician" class="view-more">查看更多 <i class="el-icon-arrow-right"></i></router-link>
      </div>
      
      <!-- 歌手加载状态 -->
      <div v-if="loadingArtists" class="artists-loading">
        <div class="loading-artist-item" v-for="n in 5" :key="n">
          <div class="artist-avatar skeleton"></div>
          <div class="artist-info">
            <div class="artist-name skeleton"></div>
          </div>
        </div>
      </div>
      
      <!-- 歌手列表 -->
      <div v-else class="artists-grid">
        <div class="artist-item" v-for="artist in hotArtists" :key="artist.id" @click="viewArtistDetail(artist)">
          <div class="artist-avatar">
            <img :src="artist.avatar" alt="歌手头像" @error="artist.avatar = getDefaultArtistAvatar(artist.name)">
            <div class="artist-overlay">
              <i class="el-icon-video-play"></i>
            </div>
          </div>
          <div class="artist-info">
            <h4 class="artist-name">{{ artist.name }}</h4>
          </div>
        </div>
      </div>
    </div>

    <!-- 热门商品 -->
    <div class="hot-products">
      <div class="section-header">
        <h2 class="section-title">热门商品</h2>
        <router-link to="/shop" class="view-more">查看更多 <i class="el-icon-arrow-right"></i></router-link>
      </div>
      
      <!-- 加载状态 -->
      <div v-if="loadingProducts" class="products-loading">
        <div class="loading-product-item" v-for="n in 4" :key="n">
          <div class="product-image skeleton"></div>
          <div class="product-info">
            <div class="product-name skeleton"></div>
            <div class="product-desc skeleton"></div>
            <div class="product-price">
              <div class="current-price skeleton"></div>
              <div class="original-price skeleton"></div>
            </div>
          </div>
        </div>
      </div>
      
      <div v-else class="products-grid">
        <div class="product-item" v-for="product in hotProducts" :key="product.id" @click="goToProductDetail(product)">
          <div class="product-image">
            <img :src="product.cover" alt="商品图片">
            <div class="product-overlay">
              <el-button type="primary" size="small" class="add-to-cart" @click.stop="addToCart(product)">加入购物车</el-button>
            </div>
            <div class="product-tag discount" v-if="product.discount && product.discount < 99">{{ product.discount }}折</div>
          </div>
          <div class="product-info">
            <h4 class="product-name">{{ product.name }}</h4>
            <p class="product-desc">{{ product.description }}</p>
            <div class="product-meta" v-if="product.type === 'TICKET' && product.eventDate">
              <span class="event-date">{{ product.eventDate }}</span>
              <span class="event-venue" v-if="product.venue">{{ product.venue }}</span>
            </div>
            <div class="product-price">
              <span class="current-price">¥{{ product.price }}</span>
              <span class="original-price" v-if="product.originalPrice">¥{{ product.originalPrice }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 音乐活动 -->
    <div class="events-section">
      <div class="section-header">
        <h2 class="section-title">音乐活动</h2>
        <router-link to="/events" class="view-more">查看更多 <i class="el-icon-arrow-right"></i></router-link>
      </div>
      
      <!-- 加载状态 -->
      <div v-if="loadingEvents" class="events-loading">
        <div class="loading-event-item" v-for="n in 4" :key="n">
          <div class="event-image skeleton"></div>
          <div class="event-info">
            <div class="event-title skeleton"></div>
            <div class="event-artist skeleton"></div>
            <div class="event-details">
              <div class="detail-item skeleton"></div>
              <div class="detail-item skeleton"></div>
            </div>
          </div>
        </div>
      </div>
      
      <div v-else class="events-grid">
        <div class="event-card" v-for="event in upcomingEvents" :key="event.id" @click="goToEventDetail(event)">
          <div class="event-image">
            <img :src="event.coverImage || event.cover" alt="活动图片">
            <div class="event-tag" :class="event.type">{{ getEventTypeText(event.type) }}</div>
            <div class="event-date" v-if="event.startTime">
              <div class="date-day">{{ formatEventDay(event.startTime) }}</div>
              <div class="date-month">{{ formatEventMonth(event.startTime) }}</div>
            </div>
          </div>
          <div class="event-info">
            <h4 class="event-title">{{ event.title }}</h4>
            <p class="event-artist" v-if="event.artist">{{ event.artist }}</p>
            <div class="event-details">
              <div class="detail-item" v-if="event.venue">
                <i class="el-icon-location"></i>
                <span>{{ event.venue }}</span>
              </div>
              <div class="detail-item" v-if="event.startTime">
                <i class="el-icon-time"></i>
                <span>{{ formatEventTime(event.startTime) }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>


export default {
  name: 'HomeView',
  data() {
    return {
      searchQuery: '',
      currentSlide: 0,
      loadingSongs: false,
      loadingArtists: false, // 新增：歌手加载状态
      loadingProducts: false, // 新增：商品加载状态
      loadingEvents: false, // 新增：活动加载状态
      loadingPlaylists: false, // 新增：歌单加载状态
      refreshTimer: null,
      lastRefreshTime: null,
      refreshInterval: 60 * 60 * 1000,
      
      // 热门歌手数据 - 从接口获取
      hotArtists: [],
      
      // 快速访问项
      accessItems: [
        {
          id: 1,
          icon: 'el-icon-trophy',
          title: '排行榜',
          desc: '热门歌曲榜单',
          color: 'var(--color-primary)',
          route: '/rank'
        },
        {
          id: 2,
          icon: 'el-icon-shopping-cart-full',
          title: '音乐商城',
          desc: '正版音乐周边',
          color: 'var(--color-warning)',
          route: '/shop'
        },
        {
          id: 3,
          icon: 'el-icon-chat-dot-round',
          title: '音乐社区',
          desc: '与乐迷交流',
          color: 'var(--color-primary)',
          route: '/community'
        },
        {
          id: 4,
          icon: 'el-icon-mic',
          title: '音乐人',
          desc: '发现优秀音乐人',
          color: 'var(--color-warning)',
          route: '/musician'
        },
        {
          id: 5,
          icon: 'el-icon-tickets',
          title: '演唱会票务',
          desc: '热门演出门票',
          color: 'var(--color-primary)',
          route: '/tickets'
        },
        {
          id: 6,
          icon: 'el-icon-time',
          title: '最近播放',
          desc: '回顾你的音乐',
          color: 'var(--color-warning)',
          route: '/recent'
        }
      ],
      // 轮播图数据 - 优化版，包含多样化内容和跳转链接
      carouselSlides: [
        {
          title: '2026音乐 festival',
          subtitle: '夏日音乐盛宴，汇聚全球顶尖音乐人，打造极致听觉体验',
          image: 'https://picsum.photos/1200/600?random=festival1',
          category: '音乐活动',
          stats: {
            attendees: '50K',
            artists: '30+',
            days: '3',
            stages: '5'
          },
          link: '/events',
          type: 'event'
        },
        {
          title: '音乐排行榜',
          subtitle: '最新音乐榜单，发现热门歌曲，跟随潮流趋势',
          image: 'https://picsum.photos/1200/600?random=rank1',
          category: '音乐榜单',
          stats: {
            weekly: 'Updated',
            tracks: '100+',
            genres: '20+',
            countries: 'Global'
          },
          link: '/rank',
          type: 'rank'
        },
        {
          title: '音乐商城新品首发',
          subtitle: '限量版音乐周边，独家签名专辑，错过再等一年',
          image: 'https://picsum.photos/1200/600?random=shop1',
          category: '音乐商城',
          stats: {
            items: '100+',
            discounts: 'Up to 50%',
            limited: 'Yes',
            exclusive: 'Yes'
          },
          link: '/shop',
          type: 'shop'
        },
        {
          title: '音乐人专区',
          subtitle: '发现优秀音乐人，了解创作故事，支持原创音乐',
          image: 'https://picsum.photos/1200/600?random=musician1',
          category: '音乐人',
          stats: {
            artists: '500+',
            genres: '30+',
            tracks: '10K+',
            fans: '1M+'
          },
          link: '/musician',
          type: 'musician'
        },
        {
          title: '音乐社区嘉年华',
          subtitle: '与志同道合的音乐爱好者一起，分享音乐，交流心得',
          image: 'https://picsum.photos/1200/600?random=community1',
          category: '音乐社区',
          stats: {
            members: '100K+',
            posts: '500K+',
            events: '50+',
            groups: '100+'
          },
          link: '/community',
          type: 'community'
        }
      ],

      // 推荐歌单数据 - 从API获取
      playlists: [],
      
      // 修改为从OSS接口获取
      newSongs: [],
      
      hotProducts: [],
      upcomingEvents: [],
    };
  },
  computed: {
    // 移除不存在的swiper引用
  },
  mounted() {
    // 使用Element UI内置的自动轮播功能，无需自定义定时器
    this.fetchLatestSongs(); // 获取最新歌曲
    this.fetchHotArtists(); // 获取热门歌手
    this.fetchHotProducts(); // 获取热门商品
    this.fetchUpcomingEvents(); // 获取即将举行的活动
    this.fetchRecommendedPlaylists(); // 获取推荐歌单
    
    // 设置自动刷新定时器
    this.startAutoRefresh();
    
    // 页面可见性变化监听
    document.addEventListener('visibilitychange', this.handleVisibilityChange);
  },
  
  activated() {
    // 使用keep-alive后，返回页面时会执行此钩子
    // 检查是否需要刷新（如果上次刷新超过1小时）
    if (this.lastRefreshTime) {
      const now = Date.now();
      const timeSinceLastRefresh = now - this.lastRefreshTime;
      
      if (timeSinceLastRefresh >= this.refreshInterval) {
        console.log('页面激活，距离上次刷新已超过1小时，自动刷新');
        this.fetchLatestSongs();
        this.fetchHotProducts();
        this.fetchUpcomingEvents();
      }
    } else if (!this.newSongs || this.newSongs.length === 0) {
      // 如果没有数据，加载数据
      this.fetchLatestSongs();
      this.fetchHotProducts();
      this.fetchUpcomingEvents();
    }
    
    // 重新启动自动刷新
    this.startAutoRefresh();
  },
  
  deactivated() {
    // 页面失活时停止定时器
    this.stopAutoRefresh();
    document.removeEventListener('visibilitychange', this.handleVisibilityChange);
  },
  
  beforeDestroy() {
    // 移除定时器清理代码，因为不再使用自定义定时器
    // 移除自动刷新定时器
    this.stopAutoRefresh();
    document.removeEventListener('visibilitychange', this.handleVisibilityChange);
  },
  
  methods: {
    // 获取热门歌手数据
    async fetchHotArtists() {
      this.loadingArtists = true;
      try {
        console.log('正在获取热门歌手数据...');
        
        // 调用音乐人接口获取热门歌手（按粉丝数排序，取前5个）
        const response = await this.$axios.get('/api/musician/list', {
          params: {
            sortBy: 'popular', // 按粉丝数排序
            page: 1,
            size: 5 // 只获取5个，保持首页美观
          }
        });
        
        if (response.data && response.data.content) {
          this.hotArtists = response.data.content.map(artist => ({
            id: artist.id,
            name: artist.name,
            avatar: artist.avatar || this.getDefaultArtistAvatar(artist.name),
            fans: artist.fans || 0
          }));
          
          console.log('热门歌手数据获取成功，共', this.hotArtists.length, '位歌手');
        } else {
          console.warn('API返回数据格式不正确，使用备用数据');
          this.useFallbackArtists();
        }
      } catch (error) {
        console.error('获取热门歌手数据失败:', error);
        this.$message.error('获取热门歌手失败，使用演示数据');
        this.useFallbackArtists();
      } finally {
        this.loadingArtists = false;
      }
    },
    
    // 备用歌手数据
    useFallbackArtists() {
      this.hotArtists = [
        {
          id: 1,
          name: '周杰伦',
          avatar: 'https://picsum.photos/100/100?random=21',
          fans: 12500000
        },
        {
          id: 2,
          name: 'Taylor Swift',
          avatar: 'https://picsum.photos/100/100?random=22',
          fans: 9800000
        },
        {
          id: 3,
          name: '林俊杰',
          avatar: 'https://picsum.photos/100/100?random=23',
          fans: 8900000
        },
        {
          id: 4,
          name: 'Adele',
          avatar: 'https://picsum.photos/100/100?random=24',
          fans: 7600000
        },
        {
          id: 5,
          name: '陈奕迅',
          avatar: 'https://picsum.photos/100/100?random=25',
          fans: 6800000
        }
      ];
    },
    
    // 格式化粉丝数量
    formatFansCount(fans) {
      if (!fans) return '0';
      if (fans >= 100000000) {
        return (fans / 100000000).toFixed(1) + '亿';
      } else if (fans >= 10000) {
        return (fans / 10000).toFixed(1) + '万';
      }
      return fans.toString();
    },
    
    // 格式化播放量
    formatPlayCount(count) {
      if (!count) return '0';
      if (count >= 1000000) {
        return (count / 1000000).toFixed(1) + 'M';
      } else if (count >= 1000) {
        return (count / 1000).toFixed(1) + 'K';
      } else if (count >= 10000) {
        return (count / 10000).toFixed(1) + '万';
      }
      return count.toString();
    },
    
    // 获取当前用户ID
    getCurrentUserId() {
      try {
        // 从localStorage获取当前用户ID
        // 尝试多个可能的存储位置
        const userStr = localStorage.getItem('user') || 
                        localStorage.getItem('currentUser') ||
                        localStorage.getItem('loginUser') ||
                        localStorage.getItem('authUser');
        
        if (userStr) {
          const userData = JSON.parse(userStr);
          // 尝试多种可能的ID字段名
          const userId = userData.id || userData.userId || userData.user_id || userData.uid || userData.userid;
          
          if (userId) {
            return userId;
          }
        }
        
        // 如果有token，可以尝试从token解码获取用户ID
        const token = localStorage.getItem('token');
        if (token) {
          // 暂时先返回1，但应该正确处理
          return 1;
        }
      } catch (e) {
        console.error('获取用户ID失败:', e);
      }
      
      return 1; // 测试用默认用户ID
    },
    
    // 获取推荐歌单数据
    async fetchRecommendedPlaylists() {
      this.loadingPlaylists = true;
      const userId = this.getCurrentUserId();
      const randomParam = Math.floor(Math.random() * 1000);
      
      try {
        console.log('正在获取推荐歌单数据...');
        
        // 调用推荐歌单接口
        const response = await this.$axios.get('/api/playlists/recommended', {
          params: {
            userId,
            limit: 5, // 只获取5个，保持首页美观
            _t: randomParam
          }
        });
        
        if (response.data && response.data.success) {
          this.playlists = response.data.data.map(playlist => ({
            id: playlist.id,
            name: playlist.title || playlist.name,
            desc: playlist.description || playlist.desc || '暂无描述',
            cover: playlist.coverUrl || playlist.cover || `https://picsum.photos/200/200?random=${playlist.id}`,
            playCount: this.formatPlayCount(playlist.playCount || 0)
          }));
          
          console.log('推荐歌单数据获取成功，共', this.playlists.length, '个歌单');
        } else {
          console.warn('API返回数据格式不正确，使用备用数据');
          this.useFallbackPlaylists();
        }
      } catch (error) {
        console.error('获取推荐歌单失败:', error);
        this.$message.error('获取推荐歌单失败，使用演示数据');
        this.useFallbackPlaylists();
      } finally {
        this.loadingPlaylists = false;
      }
    },
    
    // 备用歌单数据
    useFallbackPlaylists() {
      this.playlists = [
        {
          id: 1,
          name: '每日推荐',
          desc: '根据你的口味生成',
          cover: 'https://picsum.photos/200/200?random=1',
          playCount: '125万'
        },
        {
          id: 2,
          name: '热歌榜',
          desc: '全网最热歌曲',
          cover: 'https://picsum.photos/200/200?random=2',
          playCount: '89万'
        },
        {
          id: 3,
          name: '新歌榜',
          desc: '最新发布歌曲',
          cover: 'https://picsum.photos/200/200?random=3',
          playCount: '67万'
        },
        {
          id: 4,
          name: '欧美流行',
          desc: '最新欧美流行音乐',
          cover: 'https://picsum.photos/200/200?random=4',
          playCount: '45万'
        },
        {
          id: 5,
          name: '华语经典',
          desc: '经典华语歌曲',
          cover: 'https://picsum.photos/200/200?random=5',
          playCount: '78万'
        }
      ];
    },
    
    // 获取默认歌手头像
    getDefaultArtistAvatar() {
      return `https://picsum.photos/100/100?random=${Math.floor(Math.random() * 100)}`;
    },
    
    // 自动刷新相关方法
    startAutoRefresh() {
      // 清除现有定时器
      this.stopAutoRefresh();
      
      // 启动新定时器（每小时刷新一次）
      this.refreshTimer = setInterval(() => {
        console.log('自动刷新数据，时间：', new Date().toLocaleTimeString());
        this.fetchLatestSongs();
        this.fetchHotProducts();
        this.fetchUpcomingEvents();
      }, this.refreshInterval);
      
      // 记录开始时间
      this.lastRefreshTime = Date.now();
      
      console.log('自动刷新已启动，间隔：', this.refreshInterval / 60000, '分钟');
    },
    
    stopAutoRefresh() {
      if (this.refreshTimer) {
        clearInterval(this.refreshTimer);
        this.refreshTimer = null;
        console.log('自动刷新已停止');
      }
    },
    
    // 页面可见性变化处理
    handleVisibilityChange() {
      if (document.hidden) {
        // 页面不可见时停止定时器以节省资源
        this.stopAutoRefresh();
      } else {
        // 页面重新可见时恢复定时器
        this.startAutoRefresh();
      }
    },
    
    // 手动刷新方法
    refreshNow() {
      console.log('手动刷新数据');
      this.$message.info('正在刷新数据...');
      this.fetchLatestSongs();
      this.fetchHotProducts();
      this.fetchUpcomingEvents();
    },
    
    // 轮播图相关方法
    handleSlideHover(index) {
      this.isHovering = true;
      this.currentSlide = index;
      // Element UI Carousel已通过pause-on-hover属性实现暂停功能，无需手动调用
    },
    
    handleSlideLeave() {
      this.isHovering = false;
      // Element UI Carousel已通过autoplay属性实现自动播放功能，无需手动调用
    },
    
    handleSlideClick(index) {
      const slide = this.carouselSlides[index];
      if (slide.link) {
        this.$router.push(slide.link);
      } else {
        this.$message.success(`正在播放: ${slide.title}`);
        console.log('Playing slide:', slide);
      }
    },
    
    // 导航按钮方法
    prevSlide() {
      if (this.$refs.myCarousel) {
        this.$refs.myCarousel.prev();
      }
    },
    
    nextSlide() {
      if (this.$refs.myCarousel) {
        this.$refs.myCarousel.next();
      }
    },
    
    // 移除自定义自动播放方法，使用Element UI内置功能
    
    
    // 播放按钮点击
    playSlide(slide) {
      if (slide.link) {
        this.$router.push(slide.link);
      } else {
        this.$message.success(`开始播放: ${slide.title}`);
        console.log('Playing slide:', slide);
      }
    },
    
    // 收藏按钮点击
    likeSlide(slide) {
      this.$message.success(`已收藏: ${slide.title}`);
      console.log('Liked slide:', slide);
    },
    
    // 分享按钮点击
    shareSlide(slide) {
      this.$message.info(`分享: ${slide.title}`);
      console.log('Sharing slide:', slide);
    },
    
    handleAccess(item) {
      if (item.route) {
        this.$router.push(item.route);
      }
    },
    
    goToPlaylistDetail(playlist) {
      this.$router.push(`/playlist/${playlist.id}`);
    },
    
    viewArtistDetail(artist) {
      this.$router.push({
        name: 'MusicianDetail',
        params: { id: artist.id }
      });
    },
    
    // 播放歌曲方法 - 跳转到播放器页面
    playSong(song) {
      console.log('播放歌曲:', song);
      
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
        cover: song.cover,
        audioUrl: audioUrl, // 这个字段在PlayerView中会作为audioSrc使用
        duration: song.duration,
        liked: song.liked || false
      };
      
      // 跳转到播放器页面并传递数据
      this.$router.push({
        name: 'Player',
        query: {
          songData: JSON.stringify(playData),
          source: 'home',
          timestamp: Date.now() // 添加时间戳确保路由变化
        }
      });
    },
    
    addToCart(product) {
      this.$message.success(`已添加 ${product.name} 到购物车`);
    },
    
    // 收藏/取消收藏歌曲
    async toggleLike(song) {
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
      
      const newLikedState = !song.liked;
      
      try {
        // 调用后端API切换收藏状态
        const response = await this.$axios.post('/api/music/like', null, {
          params: {
            userId: currentUserId,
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
        console.error('收藏操作失败:', error);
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
    
    goToRankPage() {
      // Prevent duplicate navigation
      if (this.$route.path === '/rank' && this.$route.query.tab === 'new') {
        return;
      }
      this.$router.push({ path: '/rank', query: { tab: 'new' } });
    },
    
    // 添加搜索跳转方法
    goToSearch() {
      this.$router.push('/search');
    },
    
    // 执行搜索方法
    performSearch() {
      if (this.searchQuery.trim()) {
        this.$router.push({ path: '/search', query: { keyword: this.searchQuery } });
      } else {
        this.$router.push('/search');
      }
    },
    
    // 搜索框容器点击跳转方法
    goToSearchPage() {
      this.$router.push('/search');
    },
    
    // 获取最新歌曲数据 - 修改为使用OSS接口
    async fetchLatestSongs() {
      this.loadingSongs = true;
      try {
        // 记录刷新开始时间
        const refreshStartTime = Date.now();
        
        // 使用OSS接口获取最新音频文件
        const response = await this.$axios.get('/api/oss/audio/latest-with-cover', {
          params: { 
            limit: 5 
          },
          headers: {
            'Cache-Control': 'no-cache, no-store, must-revalidate',
            'Pragma': 'no-cache',
            'Expires': '0',
            'X-Refresh-Time': refreshStartTime // 添加时间戳避免缓存
          }
        });
        
        console.log('刷新新歌数据（使用OSS接口），时间：', new Date().toLocaleTimeString());
        
        if (response.data.success && response.data.data) {
          // 获取本地存储的收藏歌曲列表
          const savedLikedSongs = localStorage.getItem('likedSongs') || '[]';
          let likedSongsList;
          try {
            likedSongsList = JSON.parse(savedLikedSongs);
          } catch (e) {
            likedSongsList = [];
          }
          
          // 将OSS返回的音频数据转换为歌曲格式
          this.newSongs = response.data.data.map((audio, index) => {
            // 检查歌曲是否已被收藏（使用音频URL作为标识）
            const isLiked = likedSongsList.some(likedSong => likedSong.audioUrl === audio.audioUrl);
            
            return {
              id: audio.id || index + 1, // 使用OSS返回的ID或索引
              name: audio.name || '未知歌曲',
              artist: audio.artist || '未知歌手',
              cover: audio.coverUrl || this.getDefaultCover(audio.artist || ''),
              duration: audio.durationFormatted || '3:45',
              audioUrl: audio.audioUrl,
              liked: isLiked,
              audioFormat: audio.audioFormat || 'MP3',
              fileSize: audio.audioSize || 0,
              uploadTime: audio.uploadTime,
              // 保存原始数据
              rawData: audio
            };
          });
          
          // 更新上次刷新时间
          this.lastRefreshTime = Date.now();
          
          console.log('新歌列表刷新成功，获取到', this.newSongs.length, '首歌曲（来自OSS）');
          this.$message.success('新歌列表已刷新');
        } else {
          console.warn('OSS API返回数据格式不正确:', response.data);
          this.useFallbackData();
        }
      } catch (error) {
        console.error('获取OSS音频文件失败:', error);
        this.$message.error('获取最新歌曲失败，使用演示数据');
        this.useFallbackData();
      } finally {
        this.loadingSongs = false;
      }
    },
    
    // 备用数据
    useFallbackData() {
      // 获取本地存储的收藏歌曲列表
      const savedLikedSongs = localStorage.getItem('likedSongs') || '[]';
      let likedSongsList;
      try {
        likedSongsList = JSON.parse(savedLikedSongs);
      } catch (e) {
        likedSongsList = [];
      }
      
      this.newSongs = [
        {
          id: 1,
          name: '夏天的风',
          artist: '周杰伦',
          cover: 'https://picsum.photos/60/60?random=11',
          duration: '4:15',
          liked: likedSongsList.some(song => song.id === 1),
          audioUrl: 'https://example.com/audio1.mp3',
          audioFormat: 'MP3',
          fileSize: 1024000,
          uploadTime: new Date(),
          rawData: { name: '夏天的风', artist: '周杰伦' }
        },
        {
          id: 2,
          name: '星辰大海',
          artist: '林俊杰',
          cover: 'https://picsum.photos/60/60?random=12',
          duration: '3:48',
          liked: likedSongsList.some(song => song.id === 2),
          audioUrl: 'https://example.com/audio2.mp3',
          audioFormat: 'MP3',
          fileSize: 1024000,
          uploadTime: new Date(),
          rawData: { name: '星辰大海', artist: '林俊杰' }
        },
        {
          id: 3,
          name: '追光者',
          artist: 'Taylor Swift',
          cover: 'https://picsum.photos/60/60?random=13',
          duration: '3:52',
          liked: likedSongsList.some(song => song.id === 3),
          audioUrl: 'https://example.com/audio3.mp3',
          audioFormat: 'MP3',
          fileSize: 1024000,
          uploadTime: new Date(),
          rawData: { name: '追光者', artist: 'Taylor Swift' }
        },
        {
          id: 4,
          name: '夜曲',
          artist: '肖邦',
          cover: 'https://picsum.photos/60/60?random=14',
          duration: '5:20',
          liked: likedSongsList.some(song => song.id === 4),
          audioUrl: 'https://example.com/audio4.mp3',
          audioFormat: 'MP3',
          fileSize: 1024000,
          uploadTime: new Date(),
          rawData: { name: '夜曲', artist: '肖邦' }
        },
        {
          id: 5,
          name: '彩虹',
          artist: 'Coldplay',
          cover: 'https://picsum.photos/60/60?random=15',
          duration: '4:08',
          liked: likedSongsList.some(song => song.id === 5),
          audioUrl: 'https://example.com/audio5.mp3',
          audioFormat: 'MP3',
          fileSize: 1024000,
          uploadTime: new Date(),
          rawData: { name: '彩虹', artist: 'Coldplay' }
        }
      ];
    },
    
    // 获取默认封面
    getDefaultCover(artist) {
      if (!artist || artist === '未知歌手') {
        return `https://picsum.photos/60/60?random=${Math.floor(Math.random() * 100)}`;
      }
      const hash = Array.from(artist).reduce((acc, char) => {
        return char.charCodeAt(0) + ((acc << 5) - acc);
      }, 0);
      const randomId = Math.abs(hash) % 100;
      return `https://picsum.photos/60/60?random=${randomId}`;
    },
    
    // 显示歌曲详情
    showSongDetail(song) {
      console.log('歌曲详情:', song.rawData || song);
      this.$message.info(`歌曲: ${song.name}\n歌手: ${song.artist}\n时长: ${song.duration}`);
    },
    
    // 获取热门商品数据
    async fetchHotProducts() {
      this.loadingProducts = true;
      try {
        console.log('正在获取热门商品数据...');
        
        // 调用商品接口获取热门商品（按销量排序，获取更多以便随机选择）
        const response = await this.$axios.get('/api/products', {
          params: {
            sort: 'sales', // 按销量排序
            page: 0,
            size: 50, // 增加商品池大小，提高随机性
            _t: Date.now() // 添加时间戳避免缓存
          },
          headers: {
            'Cache-Control': 'no-cache, no-store, must-revalidate',
            'Pragma': 'no-cache',
            'Expires': '0'
          }
        });
        
        if (response.data && response.data.content) {
          // 先映射数据
          let products = response.data.content.map(product => ({
            id: product.id,
            name: product.name,
            description: product.description,
            cover: product.cover,
            price: product.price,
            originalPrice: product.originalPrice,
            isHot: product.isHot,
            discount: product.discount,
            type: product.type,
            eventDate: product.eventDate,
            venue: product.venue,
            status: product.status
          }));
          
          // 过滤掉下架的商品
          products = products.filter(product => product.status !== 'unpublished');
          
          // 随机选择4个商品
          this.hotProducts = this.getRandomItems(products, 4);
          
          console.log('热门商品数据获取成功，共', this.hotProducts.length, '个商品');
        } else {
          console.warn('API返回数据格式不正确，使用备用数据');
          this.useFallbackProducts();
        }
      } catch (error) {
        console.error('获取热门商品数据失败:', error);
        this.$message.error('获取热门商品失败，使用演示数据');
        this.useFallbackProducts();
      } finally {
        this.loadingProducts = false;
      }
    },
    
    // 备用商品数据
    useFallbackProducts() {
      let products = [
        {
          id: 1,
          name: '周杰伦2024巡回演唱会-上海站',
          description: '2024年8月15日 上海体育场',
          cover: 'https://picsum.photos/400/300?random=51',
          price: '580',
          originalPrice: '680',
          isHot: true,
          type: 'TICKET',
          eventDate: '2024年8月15日',
          venue: '上海体育场'
        },
        {
          id: 2,
          name: '虚拟音乐VIP通行证',
          description: '在线音乐会员VIP体验',
          cover: 'https://picsum.photos/400/300?random=52',
          price: '299',
          isHot: false,
          type: 'DIGITAL'
        },
        {
          id: 3,
          name: '五月天「好好好想见到你」演唱会',
          description: '2024年7月20日 北京鸟巢',
          cover: 'https://picsum.photos/400/300?random=53',
          price: '380',
          originalPrice: '480',
          isHot: true,
          type: 'TICKET',
          eventDate: '2024年7月20日',
          venue: '北京鸟巢'
        },
        {
          id: 4,
          name: '林俊杰「圣所」世界巡回演唱会',
          description: '2024年10月7日 广州天河体育中心',
          cover: 'https://picsum.photos/400/300?random=54',
          price: '680',
          originalPrice: '780',
          isHot: true,
          type: 'TICKET',
          eventDate: '2024年10月7日',
          venue: '广州天河体育中心'
        },
        {
          id: 5,
          name: '无损音乐流媒体年卡',
          description: '高保真音乐流媒体服务',
          cover: 'https://picsum.photos/400/300?random=55',
          price: '699',
          isHot: true,
          type: 'DIGITAL'
        },
        {
          id: 6,
          name: 'Taylor Swift 2024世界巡演-北京站',
          description: '2024年9月20日 国家体育场',
          cover: 'https://picsum.photos/400/300?random=56',
          price: '880',
          originalPrice: '980',
          isHot: true,
          type: 'TICKET',
          eventDate: '2024年9月20日',
          venue: '国家体育场'
        },
        {
          id: 7,
          name: '音乐制作人课程',
          description: '专业音乐制作技巧培训',
          cover: 'https://picsum.photos/400/300?random=57',
          price: '1299',
          isHot: false,
          type: 'DIGITAL'
        },
        {
          id: 8,
          name: '陈奕迅2024巡回演唱会-深圳站',
          description: '2024年11月15日 深圳大运中心',
          cover: 'https://picsum.photos/400/300?random=58',
          price: '580',
          originalPrice: '680',
          isHot: true,
          type: 'TICKET',
          eventDate: '2024年11月15日',
          venue: '深圳大运中心'
        }
      ];
      
      // 随机选择4个备用商品数据
      this.hotProducts = this.getRandomItems(products, 4);
    },
    
    // 跳转到商品详情页
    goToProductDetail(product) {
      if (product.type === 'TICKET') {
        // 票务商品跳转到选座位页面
        this.$router.push({
          name: 'TicketDetail',
          params: { id: product.id }
        });
      } else {
        // 普通商品跳转到商品详情页
        this.$router.push({
          name: 'Product',
          params: { id: product.id }
        });
      }
    },
    
    // 获取即将举行的活动
    async fetchUpcomingEvents() {
      this.loadingEvents = true;
      try {
        console.log('正在获取即将举行的活动...');
        
        // 调用活动接口获取即将举行的活动（使用与EventsView相同的接口）
        const response = await this.$axios.get('/api/event/list', {
          params: {
            page: 1,
            pageSize: 20, // 获取更多活动，以便随机选择
            sortBy: 'soonest', // 按即将开始排序
            _t: Date.now() // 添加时间戳避免缓存
          },
          headers: {
            'Cache-Control': 'no-cache, no-store, must-revalidate',
            'Pragma': 'no-cache',
            'Expires': '0'
          }
        });
        
        if (response.data && response.data.success) {
          // 先映射数据
          let events = response.data.events.map(event => ({
            ...event,
            startTime: event.date, // 确保时间字段一致
            cover: event.coverImage // 确保封面字段一致
          }));
          
          // 随机选择4个活动
          this.upcomingEvents = this.getRandomItems(events, 4);
          console.log('即将举行的活动获取成功，共', this.upcomingEvents.length, '个活动');
        } else {
          console.warn('API返回数据格式不正确，使用备用数据');
          this.useFallbackEvents();
        }
      } catch (error) {
        console.error('获取即将举行的活动失败:', error);
        this.$message.error('获取活动信息失败，使用演示数据');
        this.useFallbackEvents();
      } finally {
        this.loadingEvents = false;
      }
    },
    
    // 备用活动数据
    useFallbackEvents() {
      let events = [
        {
          id: 1,
          title: '周杰伦2024巡回演唱会',
          artist: '周杰伦',
          type: 'concert',
          startTime: '2024-08-15T19:30:00',
          venue: '上海体育场',
          coverImage: 'https://picsum.photos/400/300?random=61'
        },
        {
          id: 2,
          title: '草莓音乐节2024',
          type: 'festival',
          startTime: '2024-09-01T12:00:00',
          venue: '北京国家体育场',
          coverImage: 'https://picsum.photos/400/300?random=62'
        },
        {
          id: 3,
          title: '林俊杰「圣所」世界巡回演唱会',
          artist: '林俊杰',
          type: 'concert',
          startTime: '2024-10-07T20:00:00',
          venue: '广州天河体育中心',
          coverImage: 'https://picsum.photos/400/300?random=63'
        },
        {
          id: 4,
          title: '音乐制作分享会',
          type: 'sharing',
          startTime: '2024-07-20T14:00:00',
          venue: '北京Livehouse',
          coverImage: 'https://picsum.photos/400/300?random=64'
        }
      ];
      
      // 随机选择4个备用活动数据
      this.upcomingEvents = this.getRandomItems(events, 4);
    },
    
    // 跳转到活动详情页
    goToEventDetail(event) {
      this.$router.push({
        name: 'Events',
        query: { id: event.id }
      });
    },
    
    // 获取活动类型文本
    getEventTypeText(type) {
      const typeMap = {
        'concert': '演唱会',
        'festival': '音乐节',
        'livehouse': 'Livehouse',
        'salon': '音乐沙龙',
        'competition': '音乐比赛',
        'sharing': '分享会',
        'free': '免费'
      };
      return typeMap[type] || '活动';
    },
    
    // 格式化活动日期（日）
    formatEventDay(dateStr) {
      const date = new Date(dateStr);
      return date.getDate();
    },
    
    // 格式化活动日期（月）
    formatEventMonth(dateStr) {
      const date = new Date(dateStr);
      const months = ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月'];
      return months[date.getMonth()];
    },
    
    // 格式化活动时间
    formatEventTime(dateStr) {
      const date = new Date(dateStr);
      return date.toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' });
    },
    
    // 随机排序数组的方法
    shuffleArray(array) {
      const newArray = [...array];
      for (let i = newArray.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [newArray[i], newArray[j]] = [newArray[j], newArray[i]];
      }
      return newArray;
    },
    
    // 从数组中随机选择指定数量的元素
    getRandomItems(array, count) {
      const shuffled = this.shuffleArray(array);
      return shuffled.slice(0, count);
    }
  }
};
</script>

<style scoped>
/* 基础配色方案：玻璃态主题 */
.home {
  padding: 30px 40px;
  max-width: 1200px;
  margin: 0 auto;
  background-color: var(--color-bg-primary);
  color: var(--color-text-primary);
}

/* 商品加载状态 */
.products-loading {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
  margin: 20px 0;
}

.loading-product-item {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.loading-product-item .product-image {
  width: 100%;
  height: 150px;
  border-radius: 8px;
}

.loading-product-item .product-name {
  height: 20px;
  width: 80%;
  margin-bottom: 8px;
}

.loading-product-item .product-desc {
  height: 16px;
  width: 90%;
  margin-bottom: 10px;
}

.loading-product-item .current-price {
  height: 18px;
  width: 60%;
  margin-bottom: 5px;
}

.loading-product-item .original-price {
  height: 16px;
  width: 50%;
}

/* Element UI轮播图样式 - 优化版 */
.carousel-section {
  margin-bottom: 50px;
  position: relative;
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 
    0 25px 50px rgba(0, 0, 0, 0.15),
    0 10px 20px rgba(0, 0, 0, 0.1);
}

.enhanced-carousel {
  width: 100%;
  height: 500px;
  border-radius: 20px;
  overflow: hidden;
}

.carousel-slide-content {
  width: 100%;
  height: 100%;
  position: relative;
  border-radius: 20px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.5s cubic-bezier(0.25, 0.46, 0.45, 0.94);
  transform-origin: center;
}

.carousel-slide-content:hover {
  transform: scale(1.01);
}

.carousel-slide-content.active-slide {
  transform: scale(1.02);
}

.slide-image-wrapper {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  overflow: hidden;
  border-radius: 20px;
}

.slide-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.8s ease;
  filter: brightness(0.9);
}

.carousel-slide-content:hover .slide-image {
  transform: scale(1.08);
  filter: brightness(1);
}

.gradient-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(
    135deg,
    rgba(0, 0, 0, 0.4) 0%,
    rgba(0, 0, 0, 0.2) 50%,
    rgba(0, 0, 0, 0.6) 100%
  );
  z-index: 1;
  opacity: 0.7;
  transition: all 0.5s ease;
}

.carousel-slide-content:hover .gradient-overlay {
  opacity: 0.2;
}

.slide-content {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 50px 60px 40px;
  color: white;
  z-index: 3;
  background: linear-gradient(
    to top,
    rgba(0, 0, 0, 0.9) 0%,
    rgba(0, 0, 0, 0.6) 50%,
    rgba(0, 0, 0, 0.3) 80%,
    transparent 100%
  );
  backdrop-filter: blur(8px);
  transition: all 0.5s ease;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.carousel-slide-content:hover .slide-content {
  padding-bottom: 50px;
  background: linear-gradient(
    to top,
    rgba(0, 0, 0, 0.95) 0%,
    rgba(0, 0, 0, 0.8) 40%,
    rgba(0, 0, 0, 0.5) 70%,
    transparent 100%
  );
}

/* 轮播图头部样式 */
.slide-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.category-tag {
  display: inline-flex;
  align-items: center;
  background: linear-gradient(135deg, var(--color-primary) 0%, #66b1ff 100%);
  color: white;
  padding: 8px 20px;
  border-radius: 25px;
  font-size: 0.85rem;
  font-weight: 700;
  letter-spacing: 0.5px;
  box-shadow: 0 4px 15px rgba(64, 158, 255, 0.3);
  transition: all 0.3s ease;
}

.category-tag:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(64, 158, 255, 0.4);
}

.slide-indicator {
  background: rgba(255, 255, 255, 0.15);
  color: rgba(255, 255, 255, 0.9);
  padding: 6px 12px;
  border-radius: 15px;
  font-size: 0.8rem;
  font-weight: 600;
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

/* 标题区域样式 */
.title-section {
  margin-bottom: 10px;
}

.slide-title {
  font-size: 2.8rem;
  font-weight: 800;
  margin-bottom: 15px;
  line-height: 1.1;
  text-shadow: 
    2px 2px 8px rgba(0, 0, 0, 0.6),
    0 0 30px rgba(255, 255, 255, 0.1);
  background: linear-gradient(135deg, #ffffff 0%, #e3f2fd 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  letter-spacing: -0.5px;
}

.slide-subtitle {
  font-size: 1.3rem;
  margin-bottom: 30px;
  opacity: 0.95;
  line-height: 1.5;
  text-shadow: 1px 1px 3px rgba(0, 0, 0, 0.5);
  color: #e3f2fd;
  max-width: 70%;
}

/* 操作按钮样式 */
.slide-actions {
  display: flex;
  gap: 15px;
  margin-bottom: 25px;
  flex-wrap: wrap;
}

.action-btn {
  padding: 14px 28px;
  border-radius: 30px;
  font-weight: 700;
  transition: all 0.4s cubic-bezier(0.25, 0.46, 0.45, 0.94);
  border: 2px solid transparent;
  font-size: 1rem;
  letter-spacing: 0.5px;
}

.action-btn i {
  margin-right: 10px;
  font-size: 1.1rem;
}

.play-btn {
  background: linear-gradient(135deg, #ff6b6b 0%, #ff8e8e 100%);
  border-color: #ff6b6b;
  box-shadow: 0 8px 25px rgba(255, 107, 107, 0.3);
}

.play-btn:hover {
  transform: translateY(-3px);
  box-shadow: 0 12px 35px rgba(255, 107, 107, 0.4);
}

.favorite-btn {
  background: rgba(255, 255, 255, 0.15);
  border-color: rgba(255, 255, 255, 0.3);
  color: white;
  backdrop-filter: blur(10px);
}

.favorite-btn:hover {
  background: rgba(255, 255, 255, 0.25);
  transform: translateY(-2px);
}

.share-btn {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.2);
  color: white;
  backdrop-filter: blur(10px);
}

.share-btn:hover {
  background: rgba(255, 255, 255, 0.2);
  transform: translateY(-2px);
}

/* 统计数据样式 */
.slide-stats {
  display: flex;
  gap: 30px;
  flex-wrap: wrap;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 1rem;
  opacity: 0.95;
  background: rgba(255, 255, 255, 0.1);
  padding: 8px 16px;
  border-radius: 20px;
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.1);
  transition: all 0.3s ease;
}

.stat-item:hover {
  background: rgba(255, 255, 255, 0.15);
  transform: translateY(-1px);
}

.stat-item i {
  font-size: 1.1rem;
  color: var(--color-primary);
}

/* 通用区块样式 */
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.section-title {
  font-size: 1.8rem;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0;
  position: relative;
  padding-left: 12px;
}

.section-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 4px;
  height: 70%;
  background-color: var(--color-primary);
  border-radius: 2px;
}

/* 新歌首发标题区域 */
.section-title-wrapper {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* 刷新控制区域样式 */
.refresh-controls {
  display: flex;
  align-items: center;
  gap: 8px;
}

.auto-refresh-info {
  font-size: 0.75rem;
  color: var(--color-text-secondary);
  background-color: rgba(64, 158, 255, 0.1);
  padding: 2px 6px;
  border-radius: 10px;
}

/* 刷新图标样式 */
.refresh-icon {
  color: var(--color-text-secondary);
  font-size: 1.2rem;
  cursor: pointer;
  transition: all 0.3s ease;
  padding: 6px;
  border-radius: 50%;
}

.refresh-icon:hover {
  color: var(--color-primary);
  background-color: rgba(64, 158, 255, 0.1);
  transform: rotate(90deg);
}

.refresh-icon.refreshing {
  animation: spin 1s linear infinite;
  color: var(--color-primary);
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

.section-desc {
  color: #F5F5F5;
  margin-top: 8px;
  margin-bottom: 0;
}

.view-more {
  color: var(--color-text-secondary);
  text-decoration: none;
  display: flex;
  align-items: center;
  transition: color 0.3s;
  font-weight: 500;
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
}

.view-more:hover {
  color: var(--color-primary);
}

.view-more i {
  margin-left: 4px;
}

/* 搜索框区域 */
.search-section {
  margin: 30px 0;
  padding: 0;
  background: transparent;
  border-radius: 0;
}

.search-container {
  max-width: 600px;
  margin: 0 auto;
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

.search-input :deep(.el-input-group__append) {
  background: #409eff;
  border: none;
  border-radius: 0 25px 25px 0;
  transition: all 0.3s ease;
}

.search-input :deep(.el-input-group__append:hover) {
  background: #66b1ff;
}

.search-input :deep(.el-input-group__append:active) {
  background: #337ecc;
}

.search-input :deep(.el-input-group__append .el-button) {
  color: white;
  border: none;
  height: 44px;
  padding: 0 20px;
  font-size: 15px;
  font-weight: 500;
}

.search-input :deep(.el-input-group__append .el-button:hover) {
  background: transparent;
  color: white;
}

.search-input :deep(.el-input-group__append .el-button:active) {
  background: transparent;
  color: white;
}

.search-input :deep(.el-input__inner) {
  border: none;
  background: transparent;
  height: 44px;
  padding: 0 20px;
  font-size: 15px;
  color: #333;
}

.search-input :deep(.el-input__inner::placeholder) {
  color: #999;
  font-size: 14px;
}

.search-input :deep(.el-input__inner:focus) {
  box-shadow: none;
  outline: none;
}

/* 快速访问 */
.quick-access {
  margin-bottom: 50px;
}

.access-container {
  overflow-x: auto;
  padding-bottom: 10px;
  scroll-behavior: smooth;
}

.access-container::-webkit-scrollbar {
  height: 6px;
}

.access-container::-webkit-scrollbar-track {
  background: var(--color-bg-secondary);
  border-radius: 10px;
}

.access-container::-webkit-scrollbar-thumb {
  background: var(--color-primary);
  border-radius: 10px;
}

.access-container::-webkit-scrollbar-thumb:hover {
  background: var(--color-primary-hover);
}

.access-container {
  scrollbar-width: thin;
  scrollbar-color: var(--color-primary) var(--color-bg-secondary);
}

.access-grid {
  display: flex;
  gap: 16px;
  width: max-content;
  padding: 5px 0;
  min-width: 100%;
}

.access-item {
  min-width: 280px;
  display: flex;
  align-items: center;
  padding: 20px;
  background: var(--gradient-card);
  border-radius: 12px;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
  backdrop-filter: blur(var(--glass-blur));
  cursor: pointer;
  transition: all 0.3s ease;
}

.access-item:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 32px rgba(108, 92, 231, 0.2);
}

.access-icon {
  width: 50px;
  height: 50px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
  background: var(--color-primary);
}

.access-icon i {
  color: var(--color-white);
  font-size: 24px;
}

.access-info {
  flex: 1;
}

.access-info h3 {
  margin: 0 0 4px 0;
  font-size: 1.1rem;
  color: var(--color-text-primary);
}

.access-info p {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 0.9rem;
}

.access-arrow {
  color: var(--color-text-secondary);
  font-size: 16px;
}

/* 推荐歌单 */
.recommend-playlists {
  margin-bottom: 50px;
}

.playlists-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 24px;
}

.playlist-item {
  background: var(--gradient-card);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
  backdrop-filter: blur(var(--glass-blur));
  transition: all 0.3s ease;
  cursor: pointer;
}

.playlist-item:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 32px rgba(108, 92, 231, 0.2);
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
  transition: transform 0.5s;
}

.playlist-item:hover .playlist-cover img {
  transform: scale(1.05);
}

.playlist-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s;
}

.playlist-item:hover .playlist-overlay {
  opacity: 1;
}

.play-actions {
  display: flex;
  gap: 12px;
}

.play-icon {
  color: var(--color-primary);
  font-size: 32px;
  cursor: pointer;
  transition: transform 0.3s;
}

.play-icon:hover {
  transform: scale(1.1);
  color: #5649C4;
}

.play-count {
  position: absolute;
  top: 12px;
  right: 12px;
  background: rgba(0, 0, 0, 0.7);
  color: var(--color-white);
  padding: 4px 8px;
  border-radius: 12px;
  font-size: 0.8rem;
  display: flex;
  align-items: center;
}

.play-count i {
  margin-right: 4px;
  font-size: 0.7rem;
}

.playlist-info {
  padding: 16px;
}

.playlist-name {
  margin: 0 0 8px 0;
  font-size: 1rem;
  color: var(--color-text-primary);
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.playlist-desc {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 0.9rem;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* 新歌首发 */
.new-songs {
  margin-bottom: 50px;
}

/* 加载状态样式 */
.loading-songs {
  background: var(--gradient-card);
  border-radius: 12px;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
  backdrop-filter: blur(var(--glass-blur));
  overflow: hidden;
}

.loading-item {
  display: flex;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid var(--color-border);
}

.loading-item:last-child {
  border-bottom: none;
}

.skeleton {
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
  animation: loading 1.5s infinite;
  border-radius: 4px;
}

@keyframes loading {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

.song-rank.skeleton {
  width: 40px;
  height: 24px;
  margin: 0 auto;
}

.song-cover.skeleton {
  width: 50px;
  height: 50px;
  border-radius: 8px;
  margin: 0 16px;
}

.song-details .song-name.skeleton {
  width: 120px;
  height: 20px;
  margin-bottom: 8px;
}

.song-details .song-artist.skeleton {
  width: 80px;
  height: 16px;
}

.song-duration.skeleton {
  width: 40px;
  height: 20px;
  margin: 0 20px;
}

.song-actions .action-icon.skeleton {
  width: 18px;
  height: 18px;
  margin: 0 4px;
}

.songs-list {
  background: var(--gradient-card);
  border-radius: 12px;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
  backdrop-filter: blur(var(--glass-blur));
  overflow: hidden;
}

.song-item {
  display: flex;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid var(--color-border);
  transition: background-color 0.3s;
  cursor: pointer;
}

.song-item:hover {
  background-color: var(--color-bg-secondary);
}

.song-item:last-child {
  border-bottom: none;
}

.song-rank {
  width: 40px;
  text-align: center;
  font-weight: 600;
  color: var(--color-text-secondary);
}

.top-rank {
  color: var(--color-primary);
  font-size: 1.1rem;
}

/* 歌曲封面悬浮效果 */
.song-cover {
  position: relative;
  width: 50px;
  height: 50px;
  border-radius: 8px;
  overflow: hidden;
  margin: 0 16px;
  cursor: pointer;
}

.song-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.song-item:hover .song-cover img {
  transform: scale(1.1);
}

.song-cover-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.song-cover:hover .song-cover-overlay {
  opacity: 1;
}

.play-overlay-icon {
  color: white;
  font-size: 24px;
}

.song-details {
  flex: 1;
}

.song-name {
  margin: 0 0 4px 0;
  font-size: 1rem;
  color: var(--color-text-primary);
  font-weight: 600;
  display: flex;
  align-items: center;
}

.song-format {
  font-size: 0.8rem;
  color: var(--color-text-secondary);
  margin-left: 6px;
  font-weight: normal;
}

.song-artist {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 0.9rem;
}

.song-duration {
  color: var(--color-text-secondary);
  margin: 0 20px;
}

.song-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}

.action-icon {
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: all 0.3s ease;
  font-size: 18px;
}

.action-icon:hover {
  color: var(--color-primary);
  transform: scale(1.2);
}

.heart-icon.liked {
  color: #ff6b6b;
}

.info-icon {
  font-size: 16px;
}

.info-icon:hover {
  color: #409eff;
}

/* 无数据状态 */
.no-songs {
  text-align: center;
  padding: 40px 20px;
  background: var(--gradient-card);
  border-radius: 12px;
  color: var(--color-text-secondary);
}

.no-songs i {
  font-size: 48px;
  margin-bottom: 16px;
  color: var(--color-border);
}

.no-songs p {
  margin-bottom: 16px;
}

/* 热门歌手 */
.hot-artists {
  margin-bottom: 50px;
}

/* 歌手加载状态 */
.artists-loading {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 24px;
}

.loading-artist-item {
  background: var(--gradient-card);
  border-radius: 12px;
  padding: 20px;
  text-align: center;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
  backdrop-filter: blur(var(--glass-blur));
}

.loading-artist-item .artist-avatar.skeleton {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  margin: 0 auto 16px;
}

.loading-artist-item .artist-name.skeleton {
  width: 80px;
  height: 20px;
  margin: 0 auto 8px;
}

.loading-artist-item .artist-fans.skeleton {
  width: 60px;
  height: 16px;
  margin: 0 auto;
}

.artists-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 24px;
}

.artist-item {
  background: var(--gradient-card);
  border-radius: 12px;
  padding: 20px;
  text-align: center;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
  backdrop-filter: blur(var(--glass-blur));
  transition: all 0.3s ease;
  cursor: pointer;
}

.artist-item:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 32px rgba(108, 92, 231, 0.2);
}

.artist-avatar {
  position: relative;
  width: 100px;
  height: 100px;
  border-radius: 50%;
  overflow: hidden;
  margin: 0 auto 16px;
  border: 3px solid var(--color-border);
}

.artist-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s;
}

.artist-item:hover .artist-avatar img {
  transform: scale(1.1);
}

.artist-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(108, 92, 231, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s;
  border-radius: 50%;
}

.artist-item:hover .artist-overlay {
  opacity: 1;
}

.artist-overlay i {
  color: var(--color-white);
  font-size: 24px;
  background-color: rgba(255, 255, 255, 0.2);
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.artist-name {
  margin: 0 0 8px 0;
  font-size: 1.1rem;
  color: var(--color-text-primary);
  font-weight: 600;
}

.artist-fans {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 0.9rem;
}

/* 热门商品 */
.hot-products {
  margin-bottom: 50px;
}

.products-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 20px;
}

/* 确保在大屏幕上最多显示4列 */
@media (min-width: 1200px) {
  .products-grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

/* 音乐活动区域 */
.events-section {
  margin-bottom: 50px;
}

.events-loading {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 20px;
  margin: 20px 0;
}

.loading-event-item {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.loading-event-item .event-image {
  width: 100%;
  height: 150px;
  border-radius: 8px;
}

.loading-event-item .event-title {
  height: 20px;
  width: 80%;
  margin-bottom: 8px;
}

.loading-event-item .event-artist {
  height: 16px;
  width: 60%;
  margin-bottom: 10px;
}

.loading-event-item .detail-item {
  height: 16px;
  width: 90%;
  margin-bottom: 5px;
}

.events-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 20px;
}

/* 确保在大屏幕上最多显示4列 */
@media (min-width: 1200px) {
  .events-grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

.event-card {
  background: var(--glass-bg-white);
  border-radius: 16px;
  overflow: hidden;
  box-shadow: var(--glass-shadow);
  transition: all 0.3s ease;
  cursor: pointer;
  position: relative;
}

.event-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 15px 30px rgba(0, 0, 0, 0.15);
}

.event-image {
  position: relative;
  height: 150px;
  overflow: hidden;
}

.event-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.event-card:hover .event-image img {
  transform: scale(1.08);
}

.event-tag {
  position: absolute;
  top: 12px;
  left: 12px;
  padding: 6px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
  color: white;
  z-index: 2;
}

.event-tag.concert {
  background: linear-gradient(135deg, #ff6b6b, #ee5a24);
}

.event-tag.festival {
  background: linear-gradient(135deg, #1dd1a1, #10ac84);
}

.event-tag.livehouse {
  background: linear-gradient(135deg, #5f27cd, #341f97);
}

.event-tag.salon {
  background: linear-gradient(135deg, #00d2d3, #01a3a4);
}

.event-tag.sharing {
  background: linear-gradient(135deg, #54a0ff, #2e86de);
}

.event-date {
  position: absolute;
  top: 12px;
  right: 12px;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 8px;
  padding: 8px;
  text-align: center;
  z-index: 2;
}

.date-day {
  font-size: 18px;
  font-weight: 700;
  color: var(--color-primary);
  line-height: 1;
}

.date-month {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-top: 2px;
}

.event-info {
  padding: 18px;
}

.event-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 8px;
  color: var(--color-text-primary);
  line-height: 1.3;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.event-artist {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-bottom: 12px;
  line-height: 1.4;
}

.event-details {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.detail-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--color-text-tertiary);
}

.detail-item i {
  color: var(--color-primary);
  font-size: 14px;
}

.product-item {
  background: var(--gradient-card);
  border-radius: 16px;
  overflow: hidden;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
  backdrop-filter: blur(var(--glass-blur));
  transition: all 0.3s ease;
  cursor: pointer;
  position: relative;
}

.product-item:hover {
  transform: translateY(-8px);
  box-shadow: 0 15px 30px rgba(108, 92, 231, 0.3);
}

.product-image {
  position: relative;
  width: 100%;
  padding-top: 75%;
  overflow: hidden;
}

.product-image img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.product-item:hover .product-image img {
  transform: scale(1.08);
}

.product-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.product-item:hover .product-overlay {
  opacity: 1;
}

.add-to-cart {
  border-radius: 25px !important;
  padding: 8px 20px !important;
  font-weight: 600 !important;
  background: linear-gradient(135deg, var(--color-primary) 0%, #66b1ff 100%) !important;
  border: none !important;
  color: white !important;
}

.add-to-cart:hover {
  background: linear-gradient(135deg, #66b1ff 0%, var(--color-primary) 100%) !important;
}

.product-tag {
  position: absolute;
  top: 12px;
  left: 12px;
  padding: 6px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
  z-index: 2;
}

.product-tag.hot {
  background: linear-gradient(135deg, #ff6b6b, #ee5a24);
  color: white;
}

.product-tag.discount {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
}

.product-info {
  padding: 18px;
}

.product-name {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 8px;
  color: var(--color-text-primary);
  line-height: 1.3;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.product-desc {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-bottom: 12px;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.product-meta {
  margin-bottom: 12px;
  font-size: 12px;
  color: var(--color-text-tertiary);
  line-height: 1.3;
}

.event-date {
  display: block;
  margin-bottom: 4px;
}

.event-venue {
  display: block;
}

.product-price {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: auto;
}

.current-price {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-primary);
}

.original-price {
  font-size: 14px;
  color: var(--color-text-muted);
  text-decoration: line-through;
}

/* 限时折扣 */
.discount-section {
  margin-bottom: 50px;
}

.discount-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 24px;
}

.discount-item {
  background: var(--gradient-card);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
  backdrop-filter: blur(var(--glass-blur));
  transition: all 0.3s ease;
  cursor: pointer;
  display: flex;
  flex-direction: column;
}

.discount-item:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 32px rgba(108, 92, 231, 0.2);
}

.discount-image {
  position: relative;
  width: 100%;
  padding-top: 70%;
  overflow: hidden;
}

.discount-image img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s;
}

.discount-item:hover .discount-image img {
  transform: scale(1.05);
}

.discount-tag {
  position: absolute;
  top: 12px;
  right: 12px;
  background: var(--color-warning);
  color: var(--color-text-primary);
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 0.8rem;
  font-weight: 600;
}

.discount-info {
  padding: 16px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.discount-name {
  margin: 0 0 8px 0;
  font-size: 1.1rem;
  color: var(--color-text-primary);
  font-weight: 600;
}

.discount-desc {
  margin: 0 0 12px 0;
  color: var(--color-text-secondary);
  font-size: 0.9rem;
  line-height: 1.4;
  flex: 1;
}

.discount-price {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.time-left {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--color-warning);
  font-size: 0.9rem;
  font-weight: 500;
  margin-top: auto;
}

/* 加载状态 */
.loading-songs {
  padding: 40px 0;
  text-align: center;
}

.loading-item {
  display: flex;
  align-items: center;
  padding: 12px 0;
  gap: 16px;
}

/* 歌单加载状态 */
.loading-playlists {
  padding: 40px 0;
}

.loading-playlist-item {
  display: flex;
  flex-direction: column;
  gap: 12px;
  width: 180px;
}

.skeleton {
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 200% 100%;
  animation: loading 1.5s infinite;
  border-radius: 4px;
}

@keyframes loading {
  0% {
    background-position: 200% 0;
  }
  100% {
    background-position: -200% 0;
  }
}

.song-rank.skeleton {
  width: 30px;
  height: 20px;
}

.song-cover.skeleton {
  width: 50px;
  height: 50px;
  border-radius: 4px;
}

.song-name.skeleton {
  width: 200px;
  height: 16px;
  margin-bottom: 8px;
}

.song-artist.skeleton {
  width: 150px;
  height: 14px;
}

.song-duration.skeleton {
  width: 40px;
  height: 14px;
}

.action-icon.skeleton,
.heart-icon.skeleton {
  width: 24px;
  height: 24px;
  border-radius: 50%;
}

/* 歌单加载骨架 */
.playlist-cover.skeleton {
  width: 180px;
  height: 180px;
  border-radius: 8px;
}

.playlist-name.skeleton {
  width: 120px;
  height: 16px;
  margin-bottom: 8px;
}

.playlist-desc.skeleton {
  width: 160px;
  height: 14px;
}

/* 无歌曲时显示 */
.no-songs {
  text-align: center;
  padding: 60px 0;
  color: #999;
}

.no-songs i {
  font-size: 48px;
  margin-bottom: 16px;
  color: #ccc;
}

.no-songs p {
  margin-bottom: 16px;
  font-size: 16px;
}

.no-songs button {
  color: #6366f1;
}

/* 无歌单时显示 */
.no-playlists {
  text-align: center;
  padding: 60px 0;
  color: #999;
  grid-column: 1 / -1;
}

.no-playlists i {
  font-size: 48px;
  margin-bottom: 16px;
  color: #ccc;
}

.no-playlists p {
  margin-bottom: 16px;
  font-size: 16px;
}

.no-playlists button {
  color: #6366f1;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .home {
    padding: 20px;
  }
  
  .enhanced-carousel {
    height: 400px !important;
  }
  
  .slide-title {
    font-size: 1.8rem;
  }
  
  .slide-subtitle {
    font-size: 1rem;
    max-width: 100%;
  }
  
  .slide-content {
    padding: 30px 25px 25px;
    gap: 15px;
  }
  
  .slide-actions {
    gap: 10px;
    margin-bottom: 20px;
  }
  
  .action-btn {
    padding: 12px 20px;
    font-size: 0.9rem;
  }
  
  .slide-stats {
    gap: 15px;
  }
  
  .stat-item {
    font-size: 0.9rem;
    padding: 6px 12px;
  }
  
  .playlists-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .products-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .artists-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 16px;
  }
  
  .discount-grid {
    grid-template-columns: 1fr;
  }
  
  .song-item {
    padding: 12px 16px;
  }
  
  .song-cover {
    margin: 0 12px;
  }
  
  .song-format {
    display: none;
  }
  
  /* 调整刷新图标大小 */
  .refresh-icon {
    font-size: 1rem;
  }
  
  .auto-refresh-info {
    font-size: 0.7rem;
  }
}

@media (max-width: 480px) {
  .enhanced-carousel {
    height: 350px !important;
  }
  
  .slide-title {
    font-size: 1.5rem;
  }
  
  .slide-subtitle {
    font-size: 0.9rem;
  }
  
  .slide-content {
    padding: 25px 20px 20px;
  }
  
  .slide-actions {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .action-btn {
    width: 100%;
    justify-content: center;
  }
  
  .slide-stats {
    justify-content: space-between;
  }
  
  .stat-item {
    flex: 1;
    justify-content: center;
    text-align: center;
  }
  
  .playlists-grid {
    grid-template-columns: 1fr;
  }
  
  .products-grid {
    grid-template-columns: 1fr;
  }
  
  .artists-grid {
    grid-template-columns: 1fr;
  }
  
  .access-grid {
    flex-direction: column;
  }
  
  .access-item {
    min-width: auto;
  }
  
  .song-details {
    min-width: 0;
    flex: 1;
  }
  
  .song-name {
    font-size: 0.9rem;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  
  .song-artist {
    font-size: 0.8rem;
  }
  
  /* 调整新歌首发标题布局 */
  .section-title-wrapper {
    gap: 8px;
  }
  
  .refresh-icon {
    font-size: 0.9rem;
  }
  
  .auto-refresh-info {
    display: none; /* 在小屏幕上隐藏自动刷新提示 */
  }
}
</style>