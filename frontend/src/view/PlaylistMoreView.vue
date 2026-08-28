<template>
  <div class="music-library">
    <!-- 页面标题和创建歌单按钮 -->
    <div class="page-header">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">歌单库</h1>
          <p class="page-subtitle">发现和创建您喜爱的音乐集合</p>
        </div>
        
        <button class="create-playlist-btn" @click="openCreateDialog">
          <i class="el-icon-plus"></i>
          <span>创建歌单</span>
        </button>
      </div>
    </div>

    <!-- 搜索和筛选 -->
    <div class="search-filter-section">
      <!-- 搜索框 -->
      <div class="search-container">
        <div class="search-box">
          <i class="el-icon-search search-icon"></i>
          <input 
            type="text" 
            v-model="searchQuery" 
            placeholder="搜索歌单..." 
            class="search-input"
            @input="searchPlaylists"
          >
        </div>
      </div>
      
      <!-- 分类选项 -->
      <div class="filter-options">
        <div class="category-pills">
          <button 
            v-for="category in categories" 
            :key="category.id"
            :class="['category-pill', { active: currentCategory === category.id }]"
            @click="switchCategory(category.id)"
          >
            {{ category.name }}
          </button>
        </div>
        
        <!-- 排序选项 -->
        <div class="sort-options">
          <span class="sort-label">排序:</span>
          <select v-model="sortBy" class="sort-select" @change="applySort">
            <option value="popular">热门程度</option>
            <option value="new">最新创建</option>
            <option value="name">名字排序</option>
            <option value="update">最近更新</option>
          </select>
        </div>
      </div>
    </div>



    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <div class="loading-spinner">
        <i class="el-icon-loading"></i>
        <span>加载中...</span>
      </div>
    </div>

    <!-- 内容区域 -->
    <main v-else class="library-content">
      <!-- 我的歌单区块 -->
      <section v-if="(currentCategory === 'all' || currentCategory === 'personal') && myPlaylists.length > 0" class="playlist-section">
        <div class="section-header">
          <h2 class="section-title">我的歌单</h2>
          <button class="see-more" @click="viewAll('my')">查看全部</button>
        </div>
        
        <div class="playlist-grid">
          <!-- 创建新歌单卡片 -->
          <div class="create-card" @click="openCreateDialog">
            <div class="create-icon">
              <i class="el-icon-plus"></i>
            </div>
            <p class="create-text">创建新歌单</p>
            <p class="create-subtext">自定义你的音乐集合</p>
          </div>
          
          <div 
            class="playlist-card" 
            v-for="playlist in filteredMyPlaylists" 
            :key="playlist.id"
            @click="viewPlaylist(playlist)"
            style="cursor: pointer;"
          >
            <div class="card-cover">
              <img :src="playlist.coverUrl || playlist.cover" alt="歌单封面">
              <div class="play-overlay">
                <button class="play-button" @click.stop="playAll(playlist)">
                  <i class="el-icon-video-play"></i>
                </button>
              </div>
              <div class="song-count">{{ playlist.songCount }}首</div>
            </div>
            <div class="card-content">
              <h3 class="card-title">{{ playlist.title || playlist.name }}</h3>
              <p class="card-desc">{{ playlist.description || playlist.desc || '一代人的青春印记' }}</p>
              <div class="card-actions">
                <div class="action-buttons">
                  <button class="action-btn" @click.stop="toggleLike(playlist)">
                    <svg v-if="playlist.liked" class="w-4 h-4 text-red-500" fill="currentColor" viewBox="0 0 20 20">
                      <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
                    </svg>
                    <svg v-else class="w-4 h-4 text-gray-400 hover:text-gray-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4.318 6.318a4.5 4.5 0 000 6.364L12 20.364l7.682-7.682a4.5 4.5 0 00-6.364-6.364L12 7.636l-1.318-1.318a4.5 4.5 0 00-6.364 0z" />
                    </svg>
                  </button>
                  <el-dropdown trigger="click" @command="handleActionMenu">
                    <button class="action-btn" @click.stop>
                      <i class="el-icon-more"></i>
                    </button>
                    <el-dropdown-menu slot="dropdown">
                      <el-dropdown-item :command="{action: 'edit', playlist: playlist}">编辑</el-dropdown-item>
                      <el-dropdown-item :command="{action: 'delete', playlist: playlist}" divided>
                        <span style="color: #f56c6c;">删除</span>
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </el-dropdown>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 热门推荐歌单区块 -->
      <section v-if="(currentCategory === 'all' || currentCategory === 'popular') && hotPlaylists.length > 0" class="playlist-section">
        <div class="section-header">
          <h2 class="section-title">热门推荐</h2>
          <button class="see-more" @click="viewAll('hot')">查看全部</button>
        </div>
        
        <div class="playlist-scroll-container">
          <div class="playlist-grid horizontal-scroll">
            <div 
              class="playlist-card" 
              v-for="playlist in filteredHotPlaylists" 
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
                    <button class="action-btn" @click.stop="toggleLike(playlist)">
                    <svg v-if="playlist.liked" class="w-4 h-4 text-red-500" fill="currentColor" viewBox="0 0 20 20">
                      <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
                    </svg>
                    <svg v-else class="w-4 h-4 text-gray-400 hover:text-gray-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4.318 6.318a4.5 4.5 0 000 6.364L12 20.364l7.682-7.682a4.5 4.5 0 00-6.364-6.364L12 7.636l-1.318-1.318a4.5 4.5 0 00-6.364 0z" />
                    </svg>
                  </button>
                    <button class="action-btn" @click.stop="showMoreActions(playlist)">
                      <i class="el-icon-more"></i>
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 场景歌单区块 -->
      <section v-if="(currentCategory === 'all' || currentCategory === 'new') && scenePlaylists.length > 0" class="playlist-section">
        <div class="section-header">
          <h2 class="section-title">场景歌单</h2>
          <button class="see-more" @click="viewAll('scene')">查看更多</button>
        </div>
        
        <div class="playlist-scroll-container">
          <div class="playlist-grid horizontal-scroll">
            <div 
              class="playlist-card" 
              v-for="playlist in filteredScenePlaylists" 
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
                <div class="song-count">{{ playlist.songCount }}首</div>
              </div>
              <div class="card-content">
                <h3 class="card-title">{{ playlist.title || playlist.name }}</h3>
                <p class="card-desc">{{ playlist.description || playlist.desc }}</p>
                <div class="card-actions">
                  <div class="action-buttons">
                    <button class="action-btn" @click.stop="toggleLike(playlist)">
                    <svg v-if="playlist.liked" class="w-4 h-4 text-red-500" fill="currentColor" viewBox="0 0 20 20">
                      <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
                    </svg>
                    <svg v-else class="w-4 h-4 text-gray-400 hover:text-gray-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4.318 6.318a4.5 4.5 0 000 6.364L12 20.364l7.682-7.682a4.5 4.5 0 00-6.364-6.364L12 7.636l-1.318-1.318a4.5 4.5 0 00-6.364 0z" />
                    </svg>
                  </button>
                    <button class="action-btn" @click.stop="showMoreActions(playlist)">
                      <i class="el-icon-more"></i>
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 无数据提示 -->
      <div v-if="!loading && myPlaylists.length === 0 && hotPlaylists.length === 0 && scenePlaylists.length === 0" class="no-data">
        <div class="no-data-icon">
          <i class="el-icon-folder-opened"></i>
        </div>
        <h3 class="no-data-title">暂无歌单数据</h3>
        <p class="no-data-desc">点击"创建歌单"按钮，开始创建你的第一个歌单吧</p>
        <button class="no-data-btn" @click="openCreateDialog">
          <i class="el-icon-plus"></i>
          <span>创建歌单</span>
        </button>
      </div>

      <!-- 加载更多按钮 -->
      <div v-if="hasMoreData" class="load-more-section">
        <button class="load-more-btn" @click="loadMore">
          <span>加载更多</span>
          <i class="el-icon-arrow-down"></i>
        </button>
      </div>
    </main>

    <!-- 创建/编辑歌单对话框 -->
    <el-dialog 
      :title="isEditing ? '编辑歌单' : '创建新歌单'" 
      :visible.sync="showCreateDialog" 
      width="500px"
      class="playlist-dialog"
      @closed="resetDialog"
    >
      <el-form :model="playlistForm" :rules="rules" ref="playlistForm">
        <el-form-item label="歌单名称" prop="title">
          <el-input v-model="playlistForm.title" placeholder="请输入歌单名称"></el-input>
        </el-form-item>
        <el-form-item label="歌单描述" prop="description">
          <el-input 
            type="textarea" 
            v-model="playlistForm.description" 
            placeholder="请输入歌单描述"
            :rows="3"
          ></el-input>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-actions">
        <button class="dialog-btn cancel-btn" @click="showCreateDialog = false">取消</button>
        <button class="dialog-btn confirm-btn" @click="savePlaylist" :disabled="saving">
          {{ saving ? '保存中...' : '确认' }}
        </button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'PlaylistMoreView',
  data() {
    return {
      searchQuery: '',
      sortBy: 'popular',
      currentCategory: 'all',
      showCreateDialog: false,
      isEditing: false,
      currentEditId: null,

      loading: false,
      saving: false,
      hasMoreData: false,
      currentPage: 0,
      pageSize: 10,
      
      playlistForm: {
        title: '',
        description: ''
      },
      rules: {
        title: [
          { required: true, message: '请输入歌单名称', trigger: 'blur' },
          { min: 1, max: 20, message: '长度在 1 到 20 个字符', trigger: 'blur' }
        ]
      },
      
      categories: [
        { id: 'all', name: '全部' },
        { id: 'personal', name: '我的歌单' },
        { id: 'popular', name: '热门推荐' },
        { id: 'new', name: '最新创建' }
      ],

      availableTags: [
        '流行', '摇滚', '电子', '嘻哈', 'R&B', '民谣', 
        '轻音乐', '治愈', '放松', '学习', '运动'
      ],
      coverTemplates: [
        'https://p11-doubao-search-sign.byteimg.com/labis/346e7f0fdf23d228ea735b34bd9df365~tplv-be4g95zd3a-image.jpeg',
        'https://p11-doubao-search-sign.byteimg.com/labis/c53da8e3c7a0dc4e5bc1985aa7da3bf8~tplv-be4g95zd3a-image.jpeg',
        'https://p11-doubao-search-sign.byteimg.com/labis/3ca63db6b4e17a77a3f203afd9bfaeeb~tplv-be4g95zd3a-image.jpeg',
        'https://p11-doubao-search-sign.byteimg.com/labis/d0c7beeb3d302889825f30d1c23aeaf7~tplv-be4g95zd3a-image.jpeg'
      ],
      
      // 初始化为空数组，从API加载
      myPlaylists: [],
      hotPlaylists: [],
      scenePlaylists: []
    };
  },
  computed: {
    filteredMyPlaylists() {
      return this.filterPlaylists(this.myPlaylists);
    },
    filteredHotPlaylists() {
      return this.filterPlaylists(this.hotPlaylists);
    },
    filteredScenePlaylists() {
      return this.filterPlaylists(this.scenePlaylists);
    }
  },
  created() {
    console.log('页面创建，获取当前用户ID:', this.getCurrentUserId());
    console.log('localStorage内容:', {
      user: localStorage.getItem('user'),
      currentUser: localStorage.getItem('currentUser'),
      token: localStorage.getItem('token')
    });
    this.loadPlaylists();
  },
  methods: {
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
          console.log('获取到的用户信息:', userData);
          
          // 尝试多种可能的ID字段名
          const userId = userData.id || userData.userId || userData.user_id || userData.uid || userData.userid;
          
          if (userId) {
            console.log('解析出的用户ID:', userId);
            return userId;
          }
        }
        
        console.warn('未找到用户信息，尝试从登录信息获取...');
        
        // 如果有token，可以尝试从token解码获取用户ID
        const token = localStorage.getItem('token');
        if (token) {
          // 这里可以添加从token解码用户ID的逻辑
          // 暂时先返回1，但应该正确处理
          console.warn('检测到token，但未找到用户信息，使用默认ID: 1');
          return 1;
        }
      } catch (e) {
        console.error('获取用户ID失败:', e);
      }
      
      console.warn('无法获取用户ID，使用默认值1');
      return 1; // 测试用默认用户ID
    },
    
    async loadPlaylists() {
      this.loading = true;
      const userId = this.getCurrentUserId();
      const randomParam = Math.floor(Math.random() * 1000);
      const displayLimit = 6;           // 最终显示的个数（可根据需要调整）
      const fetchLimit = 20;             // 从后端获取的个数（建议大于 displayLimit）

      try {
        const [myResponse, hotResponse, newResponse] = await Promise.all([
          axios.get('/api/playlists/my', {
            params: { userId, _t: randomParam }
          }),
          axios.get('/api/playlists/recommended', {
            params: { userId, limit: fetchLimit, _t: randomParam }
          }),
          axios.get('/api/playlists/new', {
            params: { userId, limit: fetchLimit, _t: randomParam }
          })
        ]);

        if (myResponse.data.success) {
          this.myPlaylists = myResponse.data.data.map(this.convertToFrontendFormat);
          console.log('我的歌单:', this.myPlaylists);
        } else {
          this.myPlaylists = [];
          console.warn('获取我的歌单失败:', myResponse.data.message);
        }

        if (hotResponse.data.success) {
          let hotList = hotResponse.data.data.map(this.convertToFrontendFormat);
          hotList = this.shuffleArray(hotList);                 // 随机打乱
          this.hotPlaylists = hotList.slice(0, displayLimit);   // 取前6个
          console.log('热门推荐:', this.hotPlaylists);
        } else {
          this.hotPlaylists = [];
          console.warn('获取热门推荐失败:', hotResponse.data.message);
        }

        if (newResponse.data.success) {
          let newList = newResponse.data.data.map(this.convertToFrontendFormat);
          newList = this.shuffleArray(newList);
          this.scenePlaylists = newList.slice(0, displayLimit);
          console.log('最新歌单:', this.scenePlaylists);
        } else {
          this.scenePlaylists = [];
          console.warn('获取最新歌单失败:', newResponse.data.message);
        }
      } catch (error) {
        console.error('加载歌单失败:', error);
        this.$message.error('加载歌单失败，请稍后重试');
        // 清空数据，不使用模拟数据
        this.myPlaylists = [];
        this.hotPlaylists = [];
        this.scenePlaylists = [];
      } finally {
        this.loading = false;
      }
    },
    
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
    

    
    formatPlayCount(count) {
      if (!count) return '0';
      if (count >= 1000000) {
        return (count / 1000000).toFixed(1) + 'M';
      } else if (count >= 1000) {
        return (count / 1000).toFixed(1) + 'K';
      }
      return count.toString();
    },
    
    filterPlaylists(playlists) {
      let filtered = [...playlists];
      
      // 搜索过滤
      if (this.searchQuery) {
        const query = this.searchQuery.toLowerCase();
        filtered = filtered.filter(playlist => 
          (playlist.title && playlist.title.toLowerCase().includes(query)) || 
          (playlist.name && playlist.name.toLowerCase().includes(query)) ||
          (playlist.description && playlist.description.toLowerCase().includes(query)) ||
          (playlist.desc && playlist.desc.toLowerCase().includes(query))
        );
      }
      

      
      // 排序
      if (this.sortBy === 'name') {
        filtered.sort((a, b) => (a.title || a.name).localeCompare(b.title || b.name));
      } else if (this.sortBy === 'new') {
        filtered.sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0));
      } else if (this.sortBy === 'popular') {
        filtered.sort((a, b) => (b.playCount || 0) - (a.playCount || 0));
      } else if (this.sortBy === 'update') {
        // 按更新时间排序，这里用创建时间模拟
        filtered.sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0));
      }
      
      return filtered;
    },
    
    async searchPlaylists() {
      if (this.searchQuery) {
        const userId = this.getCurrentUserId();
        try {
          const response = await axios.get('/api/playlists/search', {
            params: {
              keyword: this.searchQuery,
              userId,
              page: 0,
              size: 20
            }
          });
          
          if (response.data.success) {
            const searchResults = response.data.data.playlists.map(this.convertToFrontendFormat);
            
            // 根据当前分类显示搜索结果
            if (this.currentCategory === 'personal') {
              this.myPlaylists = searchResults;
            } else if (this.currentCategory === 'popular') {
              this.hotPlaylists = searchResults;
            } else if (this.currentCategory === 'new') {
              this.scenePlaylists = searchResults;
            } else {
              // 全部搜索，分配给各个分类
              this.myPlaylists = searchResults.filter(p => p.isPublic !== false);
              this.hotPlaylists = searchResults.filter(p => p.playCount > 100000);
              this.scenePlaylists = searchResults.filter((_, i) => i % 2 === 0);
            }
          }
        } catch (error) {
          console.error('搜索歌单失败:', error);
        }
      } else {
        // 如果搜索框为空，重新加载所有歌单
        this.loadPlaylists();
      }
    },
    
    switchCategory(categoryId) {
      this.currentCategory = categoryId;
      // 这里可以添加根据分类加载不同数据的逻辑
    },
    

    
    applySort() {
      // 排序已经在computed中处理，这里只需要触发重新计算
      this.$forceUpdate();
    },
    
    viewPlaylist(playlist) {
      this.$router.push(`/playlist/${playlist.id}`);
    },
    
    playAll(playlist) {
      this.$message.success(`正在播放${playlist.title || playlist.name}中的全部歌曲`);
      // 这里可以调用播放API
    },
    
    viewAll(type) {
      let message = '';
      if (type === 'my') message = '查看全部我的歌单';
      else if (type === 'hot') message = '查看全部热门歌单';
      else if (type === 'scene') message = '查看全部场景歌单';
      
      this.$message.info(message);
      // 这里可以跳转到专门的列表页
    },
    
    async toggleLike(playlist) {
      try {
        const userId = this.getCurrentUserId();
        const response = await axios.post('/api/playlists/like', null, {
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
    
    handleActionMenu(command) {
      const { action, playlist } = command;
      
      if (action === 'edit') {
        this.openCreateDialog(playlist);
      } else if (action === 'delete') {
        this.$confirm(`确定要删除歌单"${playlist.title || playlist.name}"吗？`, '删除确认', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          this.deletePlaylist(playlist.id);
        }).catch(() => {
          this.$message.info('已取消删除');
        });
      }
    },
    
    // 修复：添加userId参数到删除请求
    async deletePlaylist(playlistId) {
      try {
        const userId = this.getCurrentUserId();
        const response = await axios.delete(`/api/playlists/${playlistId}`, {
          params: { userId }
        });
        
        if (response.data.success) {
          this.$message.success('歌单删除成功');
          // 重新加载歌单数据
          this.loadPlaylists();
        } else {
          this.$message.error(response.data.message || '删除失败');
        }
      } catch (error) {
        console.error('删除歌单失败:', error);
        const errorMessage = error.response?.data?.message || error.message || '删除失败';
        this.$message.error(`删除失败: ${errorMessage}`);
      }
    },
    
    async addSongsToPlaylist(playlistId, songIds, userId) {
      try {
        const response = await axios.post(`/api/playlists/${playlistId}/songs/batch`, songIds, {
          params: { userId }
        });
        
        if (response.data.success) {
          this.$message.success('批量添加歌曲成功');
        } else {
          this.$message.error(response.data.message || '添加失败');
        }
      } catch (error) {
        console.error('批量添加歌曲失败:', error);
      }
    },
    
    loadMore() {
      this.$message.info('加载更多歌单');
      // 这里可以实现分页加载
    },
    
    openCreateDialog(playlist = null) {
      if (playlist) {
        // 编辑模式
        this.isEditing = true;
        this.currentEditId = playlist.id;
        this.playlistForm = {
          title: playlist.title || playlist.name,
          description: playlist.description || playlist.desc
        };
      } else {
        // 创建模式
        this.isEditing = false;
        this.currentEditId = null;
        this.playlistForm = {
          title: '',
          description: ''
        };
      }
      this.showCreateDialog = true;
    },
    
    resetDialog() {
      this.$refs.playlistForm && this.$refs.playlistForm.resetFields();
      this.playlistForm = {
        title: '',
        description: ''
      };
    },
    
    async savePlaylist() {
      this.$refs.playlistForm.validate(async (valid) => {
        if (valid) {
          this.saving = true;
          const userId = this.getCurrentUserId();
          
          console.log('创建歌单，用户ID:', userId);
          console.log('创建歌单，用户名:', this.getCurrentUsername());
          
          const requestData = {
            title: this.playlistForm.title,
            description: this.playlistForm.description,
            coverUrl: this.getDefaultCoverUrl()
          };

          try {
            if (this.isEditing && this.currentEditId) {
              // 编辑歌单
              const response = await axios.put(`/api/playlists/${this.currentEditId}`, requestData, {
                params: { userId }
              });
              
              if (response.data.success) {
                this.$message.success('歌单更新成功');
                this.showCreateDialog = false;
                this.loadPlaylists(); // 重新加载数据
              } else {
                this.$message.error(response.data.message || '更新失败');
              }
            } else {
              // 创建歌单
              const response = await axios.post('/api/playlists', requestData, {
                params: { userId }
              });
              
              if (response.data.success) {
                this.$message.success('新歌单创建成功');
                this.showCreateDialog = false;
                this.loadPlaylists(); // 重新加载数据
              } else {
                this.$message.error(response.data.message || '创建失败');
              }
            }
          } catch (error) {
            console.error('保存歌单失败:', error);
            const errorMessage = error.response?.data?.message || error.message || '保存失败';
            this.$message.error(`保存失败: ${errorMessage}`);
          } finally {
            this.saving = false;
          }
        }
      });
    },
    
    getDefaultCoverUrl() {
      const randomId = Math.floor(Math.random() * 100) + 11;
      return `https://picsum.photos/400/400?random=${randomId}`;
    },
    
    getCurrentUsername() {
      try {
        const userStr = localStorage.getItem('user') || 
                        localStorage.getItem('currentUser');
        
        if (userStr) {
          const user = JSON.parse(userStr);
          const username = user.username || user.name || user.nickname || user.realname || '用户';
          return username;
        }
      } catch (e) {
        console.error('获取用户名失败:', e);
      }
      return '用户';
    },
    
    // 随机打乱数组（Fisher-Yates 算法）
    shuffleArray(array) {
      for (let i = array.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [array[i], array[j]] = [array[j], array[i]];
      }
      return array;
    }
  }
};
</script>

<style scoped>
.music-library {
  min-height: 100%;
  background-color: var(--color-bg-primary);
  color: var(--color-white);
  font-family: 'Segoe UI', Roboto, Oxygen, Ubuntu, sans-serif;
  padding-bottom: 60px;
}

/* 页面标题区域 */
.page-header {
  padding: 24px 24px 16px;
  background-color: var(--color-bg-secondary);
  backdrop-filter: var(--glass-blur);
  color: var(--color-text-primary);
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  max-width: 1400px;
  margin: 0 auto;
}

.title-section .page-title {
  font-size: 36px;
  font-weight: 700;
  margin: 0 0 8px 0;
  color: var(--color-text-primary);
}

.title-section .page-subtitle {
  font-size: 16px;
  color: var(--color-text-secondary);
  margin: 0;
}

.create-playlist-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  background-color: var(--color-primary);
  color: var(--color-white);
  border: none;
  border-radius: 24px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
}

.create-playlist-btn:hover {
  background-color: var(--color-primary-dark);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(108, 92, 231, 0.4);
}

/* 加载状态 */
.loading-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 400px;
}

.loading-spinner {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  color: var(--color-primary);
}

.loading-spinner i {
  font-size: 48px;
  animation: spin 2s linear infinite;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

/* 无数据状态 */
.no-data {
  text-align: center;
  padding: 60px 20px;
  background-color: var(--color-bg-secondary);
  border-radius: 12px;
  margin: 20px 0;
}

.no-data-icon {
  font-size: 72px;
  color: var(--color-text-tertiary);
  margin-bottom: 24px;
}

.no-data-title {
  font-size: 20px;
  font-weight: 500;
  margin: 0 0 12px 0;
  color: var(--color-text-primary);
}

.no-data-desc {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0 0 24px 0;
  max-width: 300px;
  margin-left: auto;
  margin-right: auto;
}

.no-data-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  background-color: var(--color-primary);
  color: var(--color-white);
  border: none;
  padding: 10px 20px;
  border-radius: 24px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}

.no-data-btn:hover {
  background-color: var(--color-primary-dark);
}

/* 搜索和筛选区域 */
.search-filter-section {
  padding: 16px 24px;
  max-width: 1400px;
  margin: 0 auto;
}

.search-container {
  margin-bottom: 16px;
}

.search-box {
  position: relative;
  max-width: 400px;
}

.search-icon {
  position: absolute;
  left: 12px;
  top: 50%;
  transform: translateY(-50%);
  color: var(--color-text-secondary);
}

.search-input {
  width: 100%;
  padding: 12px 16px 12px 40px;
  background-color: var(--color-white);
  border: 1px solid var(--color-border);
  border-radius: 24px;
  color: var(--color-text-primary);
  font-size: 14px;
  transition: all 0.3s ease;
}

.search-input:focus {
  outline: none;
  box-shadow: 0 0 0 2px rgba(108, 92, 231, 0.2);
  border-color: var(--color-primary);
}

.filter-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}

.category-pills {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.category-pill {
  padding: 6px 16px;
  background-color: var(--color-white);
  border: 1px solid var(--color-border);
  border-radius: 16px;
  color: var(--color-text-secondary);
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.category-pill.active,
.category-pill:hover {
  background-color: var(--color-primary);
  color: var(--color-white);
  font-weight: 500;
  border-color: var(--color-primary);
}

.sort-options {
  display: flex;
  align-items: center;
  gap: 8px;
}

.sort-label {
  color: var(--color-text-secondary);
  font-size: 14px;
}

.sort-select {
  padding: 6px 12px;
  background-color: var(--color-white);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  color: var(--color-text-primary);
  font-size: 14px;
  cursor: pointer;
}

/* 歌单分类标签 */
.genre-tags-section {
  padding: 0 24px 16px;
  max-width: 1400px;
  margin: 0 auto;
  overflow-x: auto;
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.genre-tags-section::-webkit-scrollbar {
  display: none;
}

.genre-tags-scroll {
  display: flex;
  gap: 8px;
  padding-bottom: 4px;
}

.genre-tag {
  padding: 8px 16px;
  background: var(--gradient-secondary);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 20px;
  color: var(--color-text-secondary);
  font-size: 14px;
  white-space: nowrap;
  cursor: pointer;
  transition: all 0.3s ease;
}

.genre-tag.active,
.genre-tag:hover {
  background-color: var(--color-primary);
  color: var(--color-white);
  font-weight: 500;
  border-color: var(--color-primary);
}

/* 内容区域 */
.library-content {
  padding: 0 24px;
  max-width: 1400px;
  margin: 0 auto;
  overflow: visible;
}

.playlist-section {
  margin-bottom: 36px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.section-title {
  font-size: 24px;
  font-weight: 600;
  margin: 0;
  color: var(--color-text-primary);
}

.see-more {
  color: var(--color-primary);
  background: transparent;
  border: none;
  font-size: 14px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  transition: color 0.3s ease;
}

.see-more:hover {
  color: var(--color-primary-dark);
}

/* 歌单网格 */
.playlist-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
}

/* 水平滚动容器 */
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
  gap: 20px;
  padding-bottom: 8px;
  min-width: max-content;
}

.playlist-grid.horizontal-scroll .playlist-card {
  flex: 0 0 200px;
  width: 200px;
}

/* 歌单卡片 */
.playlist-card {
  background: var(--gradient-card);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: var(--glass-shadow);
}

.playlist-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.15);
}

.card-cover {
  position: relative;
  width: 100%;
  aspect-ratio: 1;
  overflow: hidden;
}

.card-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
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
  background-color: var(--color-primary);
  border: none;
  color: var(--color-white);
  font-weight: bold;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.play-button:hover {
  background-color: var(--color-primary-dark);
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
  padding: 16px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 6px 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: var(--color-text-primary);
}

.card-desc {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0 0 12px 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.play-count {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.action-buttons {
  display: flex;
  gap: 8px;
}

.action-btn {
  background: transparent;
  border: none;
  color: var(--color-text-disabled);
  cursor: pointer;
  font-size: 16px;
  transition: color 0.3s ease;
}

.action-btn:hover {
  color: var(--color-text-primary);
}

.action-btn .liked {
  color: var(--color-warning);
}

/* 创建歌单卡片 */
.create-card {
  width: 100%;
  aspect-ratio: 1;
  border-radius: 12px;
  border: 2px dashed var(--color-border);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s ease;
  background: var(--glass-bg-white-light);
  backdrop-filter: blur(var(--glass-blur));
}

.create-card:hover {
  border-color: var(--color-primary);
  background: var(--glass-bg-white);
}

.create-icon {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background-color: var(--color-white);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 12px;
  color: var(--color-text-secondary);
  font-size: 20px;
  transition: all 0.3s ease;
  border: 1px solid var(--color-border);
}

.create-card:hover .create-icon {
  background-color: var(--color-primary);
  color: var(--color-white);
  border-color: var(--color-primary);
}

.create-text {
  font-size: 16px;
  font-weight: 500;
  margin: 0 0 4px 0;
  color: var(--color-text-primary);
}

.create-subtext {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0;
}

/* 加载更多 */
.load-more-section {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}

.load-more-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 24px;
  background: var(--gradient-secondary);
  backdrop-filter: blur(var(--glass-blur));
  color: var(--color-primary);
  border: 1px solid var(--color-primary);
  border-radius: 20px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.load-more-btn:hover {
  background: linear-gradient(135deg, rgba(168, 216, 234, 0.4), rgba(170, 150, 218, 0.3));
  color: var(--color-primary-dark);
}

/* 对话框样式 */
.playlist-dialog .el-dialog {
  background-color: var(--color-background-secondary);
  border: 1px solid var(--color-border);
  border-radius: 12px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.5);
}

.playlist-dialog .el-dialog__header {
  padding: 20px 24px 0;
}

.playlist-dialog .el-dialog__title {
  color: var(--color-text-primary);
  font-size: 20px;
  font-weight: 600;
}

.playlist-dialog .el-dialog__body {
  padding: 20px 24px;
}

.playlist-dialog .el-form-item__label {
  color: var(--color-text-secondary);
  font-weight: 500;
}

.playlist-dialog .el-input__inner,
.playlist-dialog .el-textarea__inner {
  background-color: var(--color-background-tertiary);
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
  border-radius: 8px;
}

.playlist-dialog .el-input__inner:focus,
.playlist-dialog .el-textarea__inner:focus {
  border-color: var(--color-primary);
}

.cover-upload-container {
  display: flex;
  gap: 20px;
}

.cover-preview {
  width: 150px;
  height: 150px;
  border-radius: 8px;
  border: 2px dashed var(--color-border);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  overflow: hidden;
  transition: border-color 0.3s ease;
  position: relative;
}

.cover-preview:hover {
  border-color: var(--color-warning);
}

.uploaded-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.upload-placeholder {
  color: var(--color-text-tertiary);
  text-align: center;
}

.upload-placeholder i {
  font-size: 32px;
  margin-bottom: 8px;
  display: block;
}

.cover-input {
  position: absolute;
  opacity: 0;
  width: 100%;
  height: 100%;
  cursor: pointer;
}

.cover-templates {
  flex: 1;
}

.template-label {
  color: var(--color-text-secondary);
  font-size: 14px;
  margin-bottom: 8px;
}

.template-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
}

.template-item {
  width: 100%;
  aspect-ratio: 1;
  border-radius: 4px;
  overflow: hidden;
  cursor: pointer;
  border: 2px solid transparent;
  transition: border-color 0.3s ease;
}

.template-item:hover {
  border-color: var(--color-warning);
}

.template-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.tag-selector {
  margin-top: 8px;
}

.tag-options {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.tag-option {
  padding: 6px 12px;
  background-color: var(--color-background-tertiary);
  border: 1px solid var(--color-border);
  color: var(--color-text-secondary);
  border-radius: 16px;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.tag-option.selected {
  background-color: var(--color-primary);
  color: var(--color-text-on-primary);
  border-color: var(--color-primary);
  font-weight: 500;
}

.tag-option:hover:not(.selected) {
  background-color: var(--color-background-hover);
  color: var(--color-text-primary);
}

.selected-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.selected-tag {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  background-color: var(--color-primary);
  color: var(--color-text-on-primary);
  border-radius: 16px;
  font-size: 12px;
  font-weight: 500;
}

.selected-tag i {
  cursor: pointer;
  font-size: 12px;
}

.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 0 24px 20px;
}

.dialog-btn {
  padding: 10px 20px;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}

.cancel-btn {
  background-color: var(--color-background-tertiary);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
}

.cancel-btn:hover {
  background-color: #3A3A3A;
  color: white;
}

.confirm-btn {
  background-color: var(--color-primary);
  color: var(--color-white);
  border: none;
}

.confirm-btn:hover {
  background-color: var(--color-primary-dark);
  transform: translateY(-1px);
}

.confirm-btn:disabled {
  background-color: var(--color-text-disabled);
  cursor: not-allowed;
  transform: none;
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .playlist-grid {
    grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  }
  
  .cover-upload-container {
    flex-direction: column;
  }
  
  .cover-preview {
    width: 100%;
    max-width: 200px;
    margin: 0 auto;
  }
}

@media (max-width: 768px) {
  .page-header,
  .search-filter-section,
  .genre-tags-section,
  .library-content {
    padding-left: 16px;
    padding-right: 16px;
  }
  
  .header-content {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }
  
  .filter-options {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .playlist-grid {
    grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
    gap: 16px;
  }
  
  .section-title {
    font-size: 20px;
  }
}

@media (max-width: 480px) {
  .playlist-grid {
    grid-template-columns: repeat(auto-fill, minmax(130px, 1fr));
  }
  
  .page-title {
    font-size: 28px;
  }
  
  .card-title {
    font-size: 14px;
  }
  
  .card-desc {
    font-size: 12px;
  }
}
</style>