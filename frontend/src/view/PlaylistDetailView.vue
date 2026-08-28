<template>
  <div class="playlist-detail">
    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <div class="loading-spinner">
        <i class="el-icon-loading"></i>
        <span>加载中...</span>
      </div>
    </div>

    <template v-else>
      <!-- 歌单头部信息 -->
      <section class="playlist-header">
        <div class="playlist-cover">
          <img :src="playlist.coverUrl || playlist.cover" alt="歌单封面">
          <button class="play-all-btn" @click="playAllWithPlayer">
            <i class="el-icon-video-play"></i>
          </button>
        </div>
        
        <div class="playlist-info">
          <h1 class="playlist-title">{{ playlist.title || playlist.name }}</h1>
          
          <div class="playlist-meta">
            <span class="creator">
              <i class="el-icon-user"></i>
              {{ playlist.creatorName || playlist.creator || getCurrentUserUsername() }}
            </span>
            <span class="divider">•</span>
            <span class="create-time">
              <i class="el-icon-time"></i>
              {{ playlist.createdAt || playlist.createdTime || '未知时间' }}
            </span>
            <span class="divider">•</span>
            <span class="song-count">
              <i class="el-icon-music"></i>
              {{ playlist.songCount }}首歌曲
            </span>
            <span class="divider">•</span>
            <span class="play-count">
              <i class="el-icon-headphone"></i>
              {{ formatPlayCount(playlist.playCount) }}次播放
            </span>
            <span class="divider">•</span>
            <span class="playlist-status">
              <i class="el-icon-lock" v-if="!playlist.isPublic"></i>
              <i class="el-icon-unlock" v-else></i>
              {{ playlist.isPublic ? '公开' : '私有' }}
            </span>
          </div>
          
          <div class="playlist-description">
            <h3>简介</h3>
            <p>{{ playlist.description || playlist.desc || '该歌单暂无简介' }}</p>
          </div>
          
          <!-- 调试信息（开发时显示，上线可注释） -->
          <div class="debug-info" style="font-size: 12px; color: #999; margin-bottom: 10px;">
            <span>当前用户ID: {{ getCurrentUserId() }}</span>
            <span style="margin-left: 10px;">歌单用户ID: {{ playlist.userId }}</span>
            <span style="margin-left: 10px;">是否是自己的歌单: {{ isMyPlaylist }}</span>
          </div>
          
          <div class="playlist-actions">
            <button class="action-btn primary-btn" @click="playAllWithPlayer">
              <i class="el-icon-video-play"></i>
              <span>全部播放</span>
            </button>
            <button class="action-btn secondary-btn" @click="editPlaylist" v-if="isMyPlaylist">
              <i class="el-icon-edit"></i>
              <span>编辑歌单</span>
            </button>
            <button class="action-btn secondary-btn" @click="addSong" v-if="isMyPlaylist">
              <i class="el-icon-plus"></i>
              <span>添加歌曲</span>
            </button>
            <button class="action-btn secondary-btn" @click="sharePlaylist">
              <i class="el-icon-share"></i>
              <span>分享歌单</span>
            </button>
            <!-- 删除按钮已移除 -->
          </div>
        </div>
      </section>

      <!-- 歌曲列表 -->
      <section class="song-list-section">
        <div class="section-header">
          <h2 class="section-title">歌曲列表</h2>
          <p class="section-subtitle">{{ playlist.songCount }}首歌曲</p>
        </div>
        
        <div v-if="playlist.songs.length === 0" class="empty-songs">
          <div class="empty-icon">
            <i class="el-icon-music"></i>
          </div>
          <h3 class="empty-title">歌单是空的</h3>
          <p class="empty-desc">点击"添加歌曲"按钮，开始丰富你的歌单吧</p>
          <button class="empty-btn" @click="addSong" v-if="isMyPlaylist">
            <i class="el-icon-plus"></i>
            <span>添加歌曲</span>
          </button>
        </div>
        
        <div v-else class="song-list-container">
          <div class="song-list-header">
            <div class="header-item index-col">#</div>
            <div class="header-item song-col">歌曲信息</div>
            <div class="header-item album-col">专辑</div>
            <div class="header-item duration-col">时长</div>
            <div class="header-item action-col" v-if="isMyPlaylist">操作</div>
          </div>
          
          <div 
            class="song-item" 
            v-for="(song, index) in playlist.songs" 
            :key="song.id"
            @dblclick="playSongWithPlayer(song.id)"
          >
            <div class="song-cell index-col">
              <span class="song-index">{{ index + 1 }}</span>
              <button class="play-icon-btn" @click.stop="playSongWithPlayer(song.id)" title="播放">
                <i class="el-icon-video-play"></i>
              </button>
            </div>
            <div class="song-cell song-col">
              <div class="song-cover">
                <img :src="song.coverUrl || song.cover" alt="歌曲封面">
              </div>
              <div class="song-info">
                <div class="song-name">{{ song.songName || song.name }}</div>
                <div class="song-artist">{{ song.artist }}</div>
              </div>
            </div>
            <div class="song-cell album-col">{{ song.album || '未知专辑' }}</div>
            <div class="song-cell duration-col">{{ formatDuration(song.duration) }}</div>
            <div class="song-cell action-col" v-if="isMyPlaylist">
              <div class="song-actions">
                <button 
                  class="icon-btn like-btn" 
                  @click.stop="toggleLike(song.id)"
                  :title="song.isLiked ? '取消喜欢' : '喜欢'"
                >
                  <svg v-if="song.isLiked" class="w-4 h-4 text-red-500" fill="currentColor" viewBox="0 0 20 20">
                    <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
                  </svg>
                  <svg v-else class="w-4 h-4 text-gray-400 hover:text-gray-600" fill="currentColor" viewBox="0 0 20 20">
                    <path fill-rule="evenodd" d="M3.172 5.172a4 4 0 015.656 0L10 6.343l1.172-1.171a4 4 0 115.656 5.656L10 17.657l-6.828-6.829a4 4 0 010-5.656z" clip-rule="evenodd" />
                  </svg>
                </button>
                <button 
                  class="icon-btn remove-btn" 
                  @click.stop="removeSong(song.id)"
                  title="从歌单移除"
                >
                  <i class="el-icon-delete"></i>
                </button>
              </div>
            </div>
          </div>
        </div>
      </section>
    </template>

    <!-- 编辑歌单对话框 -->
    <el-dialog 
      title="编辑歌单" 
      :visible.sync="showEditDialog" 
      width="500px"
      class="edit-dialog"
    >
      <el-form :model="editForm" :rules="rules" ref="editForm">
        <el-form-item label="歌单名称" prop="title">
          <el-input v-model="editForm.title" placeholder="请输入歌单名称"></el-input>
        </el-form-item>
        <el-form-item label="歌单描述" prop="description">
          <el-input 
            type="textarea" 
            v-model="editForm.description" 
            placeholder="请输入歌单描述"
            :rows="3"
          ></el-input>
        </el-form-item>
        <el-form-item label="歌单封面" prop="coverUrl">
          <div class="cover-uploader">
            <div class="upload-area" @click="triggerFileUpload">
              <img 
                v-if="editForm.coverUrl" 
                :src="editForm.coverUrl" 
                alt="封面预览" 
                class="uploaded-image"
              >
              <div v-else class="upload-placeholder">
                <i class="el-icon-picture"></i>
                <p>点击上传封面</p>
              </div>
            </div>
            <input 
              type="file" 
              ref="fileInput" 
              style="display: none" 
              accept="image/*"
              @change="handleFileUpload"
            >
            <p class="upload-tip">建议尺寸：400x400像素，支持JPG、PNG格式</p>
          </div>
        </el-form-item>
        <el-form-item label="歌单隐私" prop="isPublic">
          <el-switch
            v-model="editForm.isPublic"
            active-text="公开"
            inactive-text="私有"
          ></el-switch>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-actions">
        <button class="dialog-btn cancel-btn" @click="showEditDialog = false">取消</button>
        <button class="dialog-btn confirm-btn" @click="saveEdit" :disabled="saving">
          {{ saving ? '保存中...' : '保存' }}
        </button>
      </div>
    </el-dialog>

    <!-- 添加歌曲对话框 -->
    <el-dialog 
      title="添加歌曲到歌单" 
      :visible.sync="showAddSongDialog" 
      width="800px"
      class="add-song-dialog"
    >
      <div class="dialog-header">
        <el-input 
          placeholder="搜索歌曲、歌手或专辑" 
          v-model="searchKeyword" 
          prefix-icon="el-icon-search"
          class="search-input"
          @keyup.enter="searchSongs"
        ></el-input>
        <button class="refresh-btn" @click="loadAllSongs">
          <i class="el-icon-refresh"></i>
          刷新
        </button>
      </div>
      
      <div class="search-results">
        <div v-if="loadingSongs" class="loading-songs">
          <i class="el-icon-loading"></i>
          <span>加载歌曲中...</span>
        </div>
        <div v-else-if="filteredSongs.length === 0" class="no-songs">
          <i class="el-icon-search"></i>
          <p>未找到相关歌曲</p>
          <button class="refresh-btn small" @click="loadAllSongs">
            重新加载歌曲
          </button>
        </div>
        <div 
          class="result-item" 
          v-for="song in filteredSongs" 
          :key="song.id"
          @dblclick="previewSong(song.id)"
        >
          <div class="result-info" @click.stop="previewSong(song.id)">
            <div class="result-cover">
              <img :src="song.coverUrl || song.cover" alt="歌曲封面">
              <div class="result-play-overlay">
                <i class="el-icon-video-play"></i>
              </div>
            </div>
            <div class="result-details">
              <div class="result-name">{{ song.songName || song.name }}</div>
              <div class="result-meta">{{ song.artist }} - {{ song.album || '未知专辑' }}</div>
              <div class="result-duration">{{ formatDuration(song.duration) }}</div>
            </div>
          </div>
          <div class="result-actions">
            <button 
              class="add-btn" 
              @click.stop="addToPlaylist(song)"
              :disabled="isSongInPlaylist(song.id)"
              :class="{ 'added': isSongInPlaylist(song.id) }"
            >
              {{ isSongInPlaylist(song.id) ? '已添加' : '添加' }}
            </button>
          </div>
        </div>
      </div>
      
      <div slot="footer" class="dialog-actions">
        <div class="selected-count" v-if="selectedSongs.length > 0">
          已选中 {{ selectedSongs.length }} 首歌曲
        </div>
        <button class="dialog-btn confirm-btn" @click="showAddSongDialog = false">完成</button>
      </div>
    </el-dialog>

    <!-- 好友选择对话框 -->
    <el-dialog
      title="选择好友"
      :visible.sync="showFriendDialog"
      width="400px"
      class="friend-dialog"
    >
      <div class="friend-list">
        <div
          v-for="friend in friendList"
          :key="friend.id"
          class="friend-item"
          @click="sendToFriend(friend)"
        >
          <div class="friend-avatar" :class="{ 'text-avatar': !friend.avatar }">
            <img v-if="friend.avatar" :src="friend.avatar" />
            <span v-else>{{ friend.name.charAt(0).toUpperCase() }}</span>
          </div>
          <div class="friend-info">
            <div class="friend-name">{{ friend.name }}</div>
            <div class="friend-bio">{{ getUserTypeLabel(friend.userType) }}</div>
          </div>
        </div>
        <div v-if="friendList.length === 0" class="empty-friends">
          暂无好友，去关注列表添加吧
        </div>
      </div>
      <div slot="footer" class="dialog-actions">
        <button class="dialog-btn cancel-btn" @click="showFriendDialog = false">取消</button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'PlaylistDetailView',
  data() {
    return {
      loading: false,
      loadingSongs: false,
      saving: false,
      playlist: {
        id: '',
        title: '',
        name: '',
        description: '',
        desc: '',
        coverUrl: '',
        cover: '',
        creatorName: '',
        creator: '',
        createdAt: '',
        createdTime: '',
        songCount: 0,
        playCount: 0,
        songs: [],
        userId: null,
        isPublic: true
      },
      
      allSongs: [],
      selectedSongs: [],
      
      editForm: {
        title: '',
        description: '',
        coverUrl: '',
        isPublic: true
      },
      
      rules: {
        title: [
          { required: true, message: '请输入歌单名称', trigger: 'blur' },
          { min: 1, max: 30, message: '长度在 1 到 30 个字符', trigger: 'blur' }
        ]
      },
      
      showEditDialog: false,
      showAddSongDialog: false,
      showFriendDialog: false,
      friendList: [],
      searchKeyword: ''
    };
  },
  
  computed: {
    filteredSongs() {
      if (!this.searchKeyword) return this.allSongs;
      
      const keyword = this.searchKeyword.toLowerCase();
      return this.allSongs.filter(song => 
        (song.songName && song.songName.toLowerCase().includes(keyword)) ||
        (song.name && song.name.toLowerCase().includes(keyword)) || 
        (song.artist && song.artist.toLowerCase().includes(keyword)) ||
        (song.album && song.album.toLowerCase().includes(keyword))
      );
    },
    
    isMyPlaylist() {
      const currentUserId = this.getCurrentUserId();
      console.log('判断是否是自己的歌单:', {
        currentUserId,
        playlistUserId: this.playlist.userId,
        typeCurrent: typeof currentUserId,
        typePlaylist: typeof this.playlist.userId,
        comparison: String(currentUserId) === String(this.playlist.userId)
      });
      return String(currentUserId) === String(this.playlist.userId);
    }
  },
  
  created() {
    const playlistId = this.$route.params.id;
    console.log('页面创建，歌单ID:', playlistId);
    console.log('当前路由参数:', this.$route.params);
    this.loadPlaylistDetail(playlistId);
  },
  
  methods: {
    // 获取用户类型显示文本
    getUserTypeLabel(userType) {
      const typeMap = {
        'user': '普通用户',
        'musician': '音乐人',
        'merchant': '商家',
        'official_merchant': '官方商家',
        'admin': '管理员'
      };
      return typeMap[userType] || '音乐爱好者';
    },
    
    getCurrentUserId() {
      console.log('=== 歌单详情页获取当前用户ID ===');
      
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
      
      console.warn('未找到用户信息，返回null');
      return null;
    },
    
    getCurrentUserUsername() {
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
    
    async loadPlaylistDetail(playlistId) {
      this.loading = true;
      const userId = this.getCurrentUserId();
      
      console.log('加载歌单详情，参数:', { playlistId, userId });
      
      try {
        // 准备请求参数
        const params = {};
        if (userId) {
          params.userId = userId;
        }
        
        // 首先尝试获取歌单基本信息
        const response = await axios.get(`/api/playlists/${playlistId}`, {
          params: params
        });
        
        console.log('歌单详情API响应:', response.data);
        
        if (response.data.success) {
          const data = response.data.data;
          
          // 获取当前登录用户的用户名
          const currentUsername = this.getCurrentUserUsername();
          
          // 检查是否有歌曲列表
          let songs = data.songs ? data.songs.map(song => ({
            id: song.songId || song.id,
            songName: song.songName,
            name: song.songName,
            artist: song.artist,
            album: song.album,
            coverUrl: song.coverUrl,
            cover: song.coverUrl,
            duration: song.duration,
            formattedDuration: song.formattedDuration,
            audioUrl: song.audioUrl,
            isLiked: song.isLiked || false
          })) : [];
          
          // 如果没有歌曲列表，尝试从推荐接口获取，像首页一样
          if (songs.length === 0) {
            console.log('歌单详情中没有歌曲列表，尝试从推荐接口获取');
            try {
              // 像首页一样从推荐接口获取数据
              const recommendResponse = await axios.get('/api/playlists/recommended', {
                params: { 
                  userId: userId,
                  limit: 10,
                  _t: Math.floor(Math.random() * 1000)
                }
              });
              
              if (recommendResponse.data.success && recommendResponse.data.data) {
                // 从推荐歌单中找到当前歌单
                const currentPlaylist = recommendResponse.data.data.find(p => p.id == playlistId);
                if (currentPlaylist && currentPlaylist.songs) {
                  songs = currentPlaylist.songs.map(song => ({
                    id: song.songId || song.id,
                    songName: song.songName,
                    name: song.songName,
                    artist: song.artist,
                    album: song.album,
                    coverUrl: song.coverUrl,
                    cover: song.coverUrl,
                    duration: song.duration,
                    formattedDuration: song.formattedDuration,
                    audioUrl: song.audioUrl,
                    isLiked: song.isLiked || false
                  }));
                  console.log('从推荐接口获取到歌曲列表:', songs.length);
                } else {
                  // 如果找不到当前歌单，使用热门推荐歌曲
                  const musicRecommendResponse = await axios.get('/api/music/recommend', {
                    params: { 
                      limit: 10,
                      userId: userId
                    }
                  });
                  
                  if (musicRecommendResponse.data.success && musicRecommendResponse.data.data.hotSongs) {
                    songs = musicRecommendResponse.data.data.hotSongs.map(song => ({
                      id: song.id,
                      songName: song.name,
                      name: song.name,
                      artist: song.artist,
                      album: song.album || '未知专辑',
                      coverUrl: song.coverUrl || song.cover,
                      cover: song.coverUrl || song.cover,
                      duration: song.duration,
                      formattedDuration: song.duration,
                      audioUrl: song.audioUrl,
                      isLiked: song.liked || false
                    }));
                    console.log('从音乐推荐接口获取到歌曲列表:', songs.length);
                  }
                }
              }
            } catch (error) {
              console.error('尝试获取推荐歌曲失败:', error);
            }
          }
          
          this.playlist = {
            id: data.id,
            title: data.title,
            name: data.title,
            description: data.description,
            desc: data.description,
            coverUrl: data.coverUrl,
            cover: data.coverUrl,
            creatorName: data.creatorName || currentUsername,
            creator: data.creatorName || currentUsername,
            createdAt: data.createdAt,
            createdTime: data.createdAt,
            songCount: songs.length,
            playCount: data.playCount || 0,
            songs: songs,
            userId: data.userId,
            isPublic: data.isPublic !== false
          };
          
          console.log('处理后的歌单数据:', this.playlist);
          console.log('是否是我的歌单:', this.isMyPlaylist);
        } else {
          this.$message.error(response.data.message || '加载歌单详情失败');
        }
      } catch (error) {
        console.error('加载歌单详情失败:', error);
        const errorMessage = error.response?.data?.message || error.message || '加载歌单详情失败';
        this.$message.error(`加载失败: ${errorMessage}`);
      } finally {
        this.loading = false;
      }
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
    
    async loadAllSongs() {
      this.loadingSongs = true;
      try {
        // 使用 /api/music/all 接口获取所有歌曲，这个接口使用的是 MusicService
        const userId = this.getCurrentUserId();
        console.log('加载所有歌曲，用户ID:', userId);
        
        const response = await axios.get('/api/music/all', {
          params: {
            page: 0,
            size: 100,
            userId: userId
          }
        });
        
        console.log('获取所有歌曲接口响应:', response.data);
        
        if (response.data.success) {
          const songs = response.data.data || [];
          
          console.log('获取到的歌曲数量:', songs.length);
          if (songs.length > 0) {
            console.log('第一首歌数据:', songs[0]);
          }
          
          // 处理歌曲数据，确保数据结构正确
          this.allSongs = songs.map(song => {
            // 调试输出原始数据
            console.log('原始歌曲数据:', song);
            
            // 构建标准化格式
            const songData = {
              id: song.id,
              songName: song.songName || song.name || '未知歌曲',
              name: song.songName || song.name || '未知歌曲',
              artist: song.artist || '未知歌手',
              album: song.album || '未知专辑',
              coverUrl: song.coverUrl || song.cover,
              cover: song.coverUrl || song.cover,
              duration: song.duration || 180,
              audioUrl: song.audioUrl,
              isLiked: song.isLiked || false
            };
            
            // 如果封面URL为空，设置一个默认封面
            if (!songData.coverUrl || songData.coverUrl.trim() === '') {
              const defaultCover = this.getDefaultCoverUrl(songData.id);
              songData.coverUrl = defaultCover;
              songData.cover = defaultCover;
            }
            
            return songData;
          });
          
          console.log('处理后的歌曲列表:', this.allSongs);
        } else {
          console.warn('API返回不成功，使用模拟数据');
          this.$message.warning('获取歌曲列表失败，使用演示数据');
          this.allSongs = this.getMockSongs();
        }
      } catch (error) {
        console.error('加载歌曲列表失败:', error);
        this.$message.error('加载歌曲列表失败，使用演示数据');
        // 使用模拟数据
        this.allSongs = this.getMockSongs();
      } finally {
        this.loadingSongs = false;
      }
    },
    
    getDefaultCoverUrl(songId) {
      if (!songId) songId = Math.floor(Math.random() * 1000);
      return `https://picsum.photos/100/100?random=${songId}`;
    },
    
    getMockSongs() {
      // 模拟歌曲数据
      return [
        { id: 101, songName: '流行歌曲1', name: '流行歌曲1', artist: '流行歌手1', album: '流行专辑1', coverUrl: 'https://picsum.photos/100/100?random=10', duration: 180, isLiked: false },
        { id: 102, songName: '摇滚歌曲1', name: '摇滚歌曲1', artist: '摇滚乐队1', album: '摇滚专辑1', coverUrl: 'https://picsum.photos/100/100?random=11', duration: 240, isLiked: false },
        { id: 103, songName: '电子音乐1', name: '电子音乐1', artist: '电子音乐人1', album: '电子专辑1', coverUrl: 'https://picsum.photos/100/100?random=12', duration: 200, isLiked: false },
        { id: 104, songName: '古典音乐1', name: '古典音乐1', artist: '古典音乐家1', album: '古典专辑1', coverUrl: 'https://picsum.photos/100/100?random=13', duration: 300, isLiked: false },
        { id: 105, songName: '爵士歌曲1', name: '爵士歌曲1', artist: '爵士歌手1', album: '爵士专辑1', coverUrl: 'https://picsum.photos/100/100?random=14', duration: 220, isLiked: false }
      ];
    },
    
    async playSongWithPlayer(songId) {
      const song = this.playlist.songs.find(s => s.id === songId);
      if (!song) return;
      
      const userId = this.getCurrentUserId();
      
      try {
        // 1. 记录播放
        await axios.post('/api/music/play', null, {
          params: { userId, songId }
        });
        
        this.$message.success(`正在播放: ${song.songName || song.name}`);
        
        // 2. 跳转到播放器页面
        const playData = {
          id: song.id,
          name: song.songName || song.name,
          artist: song.artist,
          cover: song.coverUrl || song.cover,
          audioUrl: song.audioUrl,
          duration: song.duration,
          liked: song.isLiked || false
        };
        
        this.$router.push({
          name: 'Player',
          query: {
            songData: JSON.stringify(playData),
            source: 'playlist',
            playlistId: this.playlist.id,
            timestamp: Date.now()
          }
        });
        
      } catch (error) {
        console.error('播放失败:', error);
        this.$message.error('播放失败，请稍后重试');
      }
    },
    
    async previewSong(songId) {
      const song = this.allSongs.find(s => s.id === songId);
      if (!song) return;
      
      this.$message.info(`正在预览: ${song.songName || song.name}`);
      
      // 暂时用播放代替预览
      const userId = this.getCurrentUserId();
      
      try {
        await axios.post('/api/music/play', null, {
          params: { userId, songId }
        });
        
        // 跳转到播放器页面
        const playData = {
          id: song.id,
          name: song.songName || song.name,
          artist: song.artist,
          cover: song.coverUrl || song.cover,
          audioUrl: song.audioUrl,
          duration: song.duration,
          liked: false
        };
        
        this.$router.push({
          name: 'Player',
          query: {
            songData: JSON.stringify(playData),
            source: 'playlist-preview',
            timestamp: Date.now()
          }
        });
        
      } catch (error) {
        console.error('预览失败:', error);
      }
    },
    
    async playAllWithPlayer() {
      if (this.playlist.songs.length === 0) {
        this.$message.warning('播放列表中没有歌曲');
        return;
      }
      
      try {
        const userId = this.getCurrentUserId();
        const firstSong = this.playlist.songs[0];
        
        // 记录第一首歌的播放
        await axios.post('/api/music/play', null, {
          params: { userId, songId: firstSong.id }
        });
        
        this.$message.success(`开始播放 ${this.playlist.songs.length} 首歌曲`);
        
        // 跳转到播放器页面，传递整个播放列表
        const playData = {
          id: firstSong.id,
          name: firstSong.songName || firstSong.name,
          artist: firstSong.artist,
          cover: firstSong.coverUrl || firstSong.cover,
          audioUrl: firstSong.audioUrl,
          duration: firstSong.duration,
          liked: firstSong.isLiked || false
        };
        
        this.$router.push({
          name: 'Player',
          query: {
            songData: JSON.stringify(playData),
            playlistData: JSON.stringify({
              playlistId: this.playlist.id,
              playlistName: this.playlist.title || this.playlist.name,
              songs: this.playlist.songs.map(song => ({
                id: song.id,
                name: song.songName || song.name || '未知歌曲',
                artist: song.artist || '未知歌手',
                cover: song.coverUrl || song.cover || 'https://picsum.photos/300/300?random=20',
                audioUrl: song.audioUrl,
                duration: song.duration,
                liked: song.isLiked || false
              }))
            }),
            source: 'playlist-all',
            timestamp: Date.now()
          }
        });
        
      } catch (error) {
        console.error('播放失败:', error);
        this.$message.error('播放失败，请稍后重试');
      }
    },
    
    async removeSong(songId) {
      if (!this.isMyPlaylist) {
        this.$message.warning('无权操作此歌单');
        return;
      }
      
      // 找到要删除的歌曲信息
      const songToDelete = this.playlist.songs.find(song => song.id === songId);
      if (!songToDelete) return;
      
      this.$confirm(`确定要从歌单中移除《${songToDelete.songName || songToDelete.name}》吗?`, '提示', {
        confirmButtonText: '确定移除',
        cancelButtonText: '取消',
        type: 'warning',
        iconClass: 'el-icon-delete'
      }).then(async () => {
        const userId = this.getCurrentUserId();
        
        try {
          // 调用删除接口
          const response = await axios.delete(
            `/api/playlists/${this.playlist.id}/songs/${songId}`, 
            { params: { userId } }
          );
          
          if (response.data.success) {
            // 从本地列表中移除歌曲
            const songIndex = this.playlist.songs.findIndex(song => song.id === songId);
            if (songIndex > -1) {
              const removedSong = this.playlist.songs.splice(songIndex, 1)[0];
              this.playlist.songCount = this.playlist.songs.length;
              
              this.$message.success(`已移除歌曲: ${removedSong.songName || removedSong.name}`);
              
              // 显示操作反馈
              this.$notify({
                title: '移除成功',
                message: `已从歌单移除《${removedSong.songName || removedSong.name}》`,
                type: 'success',
                duration: 2000
              });
            }
          } else {
            this.$message.error(response.data.message || '移除失败');
          }
        } catch (error) {
          console.error('移除歌曲失败:', error);
          const errorMessage = error.response?.data?.message || error.message || '移除歌曲失败';
          this.$message.error(`移除失败: ${errorMessage}`);
        }
      }).catch(() => {
        // 用户取消删除
      });
    },
    
    async toggleLike(songId) {
      const song = this.playlist.songs.find(s => s.id === songId);
      if (!song) return;
      
      const userId = this.getCurrentUserId();
      const liked = !song.isLiked;
      
      try {
        if (liked) {
          // 喜欢歌曲
          await axios.post('/api/music/like', null, {
            params: { userId, songId }
          });
          song.isLiked = true;
          this.$message.success('已添加到喜欢列表');
        } else {
          // 取消喜欢
          await axios.delete('/api/music/like', {
            params: { userId, songId }
          });
          song.isLiked = false;
          this.$message.success('已从喜欢列表移除');
        }
      } catch (error) {
        console.error('操作喜欢失败:', error);
        this.$message.error('操作失败，请稍后重试');
      }
    },
    
    editPlaylist() {
      if (!this.isMyPlaylist) {
        this.$message.warning('无权编辑此歌单');
        return;
      }
      
      this.editForm = {
        title: this.playlist.title,
        description: this.playlist.description,
        coverUrl: this.playlist.coverUrl,
        isPublic: this.playlist.isPublic
      };
      this.showEditDialog = true;
    },
    
    async saveEdit() {
      this.$refs.editForm.validate(async (valid) => {
        if (valid) {
          this.saving = true;
          const userId = this.getCurrentUserId();
          const requestData = {
            title: this.editForm.title,
            description: this.editForm.description,
            coverUrl: this.editForm.coverUrl,
            isPublic: this.editForm.isPublic
          };
          
          try {
            const response = await axios.put(`/api/playlists/${this.playlist.id}`, requestData, {
              params: { userId }
            });
            
            if (response.data.success) {
              // 更新本地数据
              this.playlist.title = this.editForm.title;
              this.playlist.name = this.editForm.title;
              this.playlist.description = this.editForm.description;
              this.playlist.desc = this.editForm.description;
              this.playlist.coverUrl = this.editForm.coverUrl;
              this.playlist.cover = this.editForm.coverUrl;
              this.playlist.isPublic = this.editForm.isPublic;
              
              this.showEditDialog = false;
              this.$message.success('歌单更新成功');
            } else {
              this.$message.error(response.data.message || '更新失败');
            }
          } catch (error) {
            console.error('更新歌单失败:', error);
            const errorMessage = error.response?.data?.message || error.message || '更新歌单失败';
            this.$message.error(`更新失败: ${errorMessage}`);
          } finally {
            this.saving = false;
          }
        }
      });
    },
    
    addSong() {
      if (!this.isMyPlaylist) {
        this.$message.warning('无权向此歌单添加歌曲');
        return;
      }
      
      this.searchKeyword = '';
      this.showAddSongDialog = true;
      
      // 只在对话框打开且歌曲列表为空时才加载歌曲
      if (this.allSongs.length === 0) {
        this.loadAllSongs();
      }
    },
    
    async addToPlaylist(song) {
      if (!this.isMyPlaylist) {
        this.$message.warning('无权向此歌单添加歌曲');
        return;
      }
      
      if (this.isSongInPlaylist(song.id)) {
        this.$message.warning('歌曲已在歌单中');
        return;
      }
      
      const userId = this.getCurrentUserId();
      try {
        const response = await axios.post(`/api/playlists/${this.playlist.id}/songs`, null, {
          params: { songId: song.id, userId }
        });
        
        if (response.data.success) {
          // 添加到本地列表
          this.playlist.songs.push({
            id: song.id,
            songName: song.songName || song.name,
            name: song.songName || song.name,
            artist: song.artist,
            album: song.album,
            coverUrl: song.coverUrl || song.cover,
            cover: song.coverUrl || song.cover,
            duration: song.duration,
            formattedDuration: this.formatDuration(song.duration),
            audioUrl: song.audioUrl,
            isLiked: false
          });
          this.playlist.songCount = this.playlist.songs.length;
          
          this.$message.success(`已添加《${song.songName || song.name}》到歌单`);
        } else {
          this.$message.error(response.data.message || '添加失败');
        }
      } catch (error) {
        console.error('添加歌曲到歌单失败:', error);
        const errorMessage = error.response?.data?.message || error.message || '添加歌曲到歌单失败';
        this.$message.error(`添加失败: ${errorMessage}`);
      }
    },
    
    isSongInPlaylist(songId) {
      return this.playlist.songs.some(song => song.id === songId);
    },
    
    formatDuration(seconds) {
      if (!seconds) return '0:00';
      const mins = Math.floor(seconds / 60);
      const secs = seconds % 60;
      return `${mins}:${secs.toString().padStart(2, '0')}`;
    },
    
    async loadFriends() {
      try {
        const userId = this.getCurrentUserId();
        const response = await axios.get('/api/follow/following', {
          params: { userId }
        });
        if (response.data.success) {
          this.friendList = response.data.followingList.map(user => ({
            id: user.id,
            name: user.username,
            avatar: user.avatarUrl || user.avatar || '',
            userType: user.userType,
            bio: user.bio
          }));
        }
      } catch (error) {
        console.error('加载好友列表失败', error);
      }
    },
    
    sharePlaylist() {
      this.loadFriends();
      this.showFriendDialog = true;
    },
    
    sendToFriend(friend) {
      this.showFriendDialog = false;
      const shareData = {
        shareType: 'playlist',
        shareId: this.playlist.id,
        shareTitle: this.playlist.title,
        shareContent: this.playlist.description || '分享一个歌单',
        shareImage: this.playlist.coverUrl || this.playlist.cover,
      };
      this.$router.push({
        name: 'Chat',   // 确保路由名称与您的聊天页面路由名一致
        query: {
          friend_id: friend.id,
          shareType: shareData.shareType,
          shareId: shareData.shareId,
          shareTitle: shareData.shareTitle,
          shareContent: shareData.shareContent,
          shareImage: shareData.shareImage
        }
      });
    },
    
    copyToClipboard(text) {
      const textarea = document.createElement('textarea');
      textarea.value = text;
      document.body.appendChild(textarea);
      textarea.select();
      
      try {
        const successful = document.execCommand('copy');
        if (successful) {
          this.$message.success('歌单链接已复制到剪贴板！');
        } else {
          this.$message.warning('复制失败，请手动复制链接');
        }
      } catch (err) {
        this.$message.warning('复制失败，请手动复制链接');
      }
      
      document.body.removeChild(textarea);
    },
    
    triggerFileUpload() {
      this.$refs.fileInput.click();
    },
    
    handleFileUpload(event) {
      const file = event.target.files[0];
      if (!file) return;
      
      // 检查文件类型
      if (!file.type.match('image.*')) {
        this.$message.error('请选择图片文件');
        return;
      }
      
      // 检查文件大小（限制为5MB）
      if (file.size > 5 * 1024 * 1024) {
        this.$message.error('图片大小不能超过5MB');
        return;
      }
      
      // 创建临时URL预览
      const reader = new FileReader();
      reader.onload = (e) => {
        this.editForm.coverUrl = e.target.result;
      };
      reader.readAsDataURL(file);
    },
    
    searchSongs() {
      // 如果有搜索关键词，在本地过滤已加载的歌曲
      if (!this.searchKeyword.trim()) {
        // 如果没有关键词，显示所有歌曲
        this.loadAllSongs();
      }
    }
  }
};
</script>

<style scoped>
.playlist-detail {
  background-color: var(--color-bg-primary);
  min-height: 100vh;
}

.friend-dialog .friend-list {
  max-height: 400px;
  overflow-y: auto;
}
.friend-item {
  display: flex;
  align-items: center;
  padding: 12px;
  cursor: pointer;
  border-bottom: 1px solid var(--color-border);
}
.friend-item:hover {
  background-color: var(--color-bg-tertiary);
}
.friend-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  margin-right: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: var(--color-bg-tertiary);
  overflow: hidden;
}

.friend-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.friend-avatar.text-avatar {
  background-color: var(--color-primary-light);
  color: var(--color-primary);
  font-size: 20px;
  font-weight: bold;
}
.friend-info {
  flex: 1;
}
.friend-name {
  font-weight: 600;
  margin-bottom: 4px;
}
.friend-bio {
  font-size: 13px;
  color: var(--color-text-secondary);
}
.empty-friends {
  text-align: center;
  padding: 40px;
  color: var(--color-text-tertiary);
  font-family: 'Segoe UI', Roboto, Oxygen, Ubuntu, sans-serif;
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

/* 歌单头部信息 */
.playlist-header {
  max-width: 1200px;
  margin: 0 auto;
  padding: 32px 24px;
  display: flex;
  gap: 24px;
}

.playlist-cover {
  width: 240px;
  height: 240px;
  border-radius: 12px;
  overflow: hidden;
  position: relative;
  box-shadow: 0 8px 24px rgba(108, 92, 231, 0.2);
  flex-shrink: 0;
}

.playlist-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.play-all-btn {
  position: absolute;
  right: 20px;
  bottom: 20px;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background-color: var(--color-primary);
  color: var(--color-white);
  font-weight: bold;
  border: none;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(108, 92, 231, 0.5);
  transition: all 0.3s;
  animation: pulse 2s infinite;
}

.play-all-btn:hover {
  transform: scale(1.05);
  background-color: var(--color-primary-dark);
}

@keyframes pulse {
  0% {
    box-shadow: 0 0 0 0 rgba(108, 92, 231, 0.7);
  }
  70% {
    box-shadow: 0 0 0 10px rgba(108, 92, 231, 0);
  }
  100% {
    box-shadow: 0 0 0 0 rgba(108, 92, 231, 0);
  }
}

.playlist-info {
  flex: 1;
  padding-top: 16px;
}

.playlist-title {
  font-size: 32px;
  font-weight: 600;
  margin: 0 0 20px 0;
  color: var(--color-text-primary);
  line-height: 1.3;
}

.playlist-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0 0 24px 0;
}

.playlist-meta i {
  margin-right: 6px;
  font-size: 16px;
  color: var(--color-primary);
}

.divider {
  color: var(--color-border);
}

.playlist-status i {
  color: var(--color-text-tertiary);
}

.playlist-description {
  background-color: var(--color-bg-secondary);
  padding: 16px;
  border-radius: 8px;
  margin: 0 0 24px 0;
  border-left: 3px solid var(--color-primary);
}

.playlist-description h3 {
  margin: 0 0 8px 0;
  font-size: 16px;
  font-weight: 500;
  color: var(--color-primary);
}

.playlist-description p {
  margin: 0;
  font-size: 14px;
  line-height: 1.6;
  color: var(--color-text-secondary);
  white-space: pre-wrap;
}

.playlist-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.action-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  border: none;
}

.primary-btn {
  background-color: var(--color-primary);
  color: var(--color-white);
  font-weight: bold;
}

.primary-btn:hover {
  background-color: var(--color-primary-dark);
}

.secondary-btn {
  background-color: var(--color-bg-tertiary);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
}

.secondary-btn:hover {
  background-color: var(--color-border);
  transform: translateY(-2px);
}

/* 歌曲列表区域 */
.song-list-section {
  max-width: 1200px;
  margin: 0 auto 40px;
  padding: 0 24px;
}

.section-header {
  margin: 0 0 24px 0;
}

.section-title {
  font-size: 22px;
  font-weight: 600;
  margin: 0 0 8px 0;
  color: var(--color-text-primary);
}

.section-subtitle {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0;
}

.song-list-container {
  background-color: var(--color-bg-secondary);
  border-radius: 12px;
  box-shadow: 0 2px 10px rgba(108, 92, 231, 0.1);
  overflow: hidden;
  max-height: 400px; /* 限制高度，大约显示4首歌曲 */
  overflow-y: auto; /* 添加垂直滚动条 */
}

/* 滚动条样式 */
.song-list-container::-webkit-scrollbar {
  width: 6px;
}

.song-list-container::-webkit-scrollbar-track {
  background: var(--color-bg-tertiary);
  border-radius: 3px;
}

.song-list-container::-webkit-scrollbar-thumb {
  background: var(--color-border);
  border-radius: 3px;
}

.song-list-container::-webkit-scrollbar-thumb:hover {
  background: var(--color-text-secondary);
}

.song-list-header {
  display: flex;
  background-color: var(--color-bg-secondary); /* 使用CSS变量，支持深色模式 */
  padding: 14px 24px;
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-secondary);
  border-bottom: 1px solid var(--color-border);
  position: sticky;
  top: 0;
  z-index: 10;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05); /* 添加轻微阴影，增强视觉层次感 */
}

.header-item {
  display: flex;
  align-items: center;
}

.index-col {
  width: 80px;
}

.song-col {
  flex: 1;
}

.album-col {
  width: 250px;
}

.duration-col {
  width: 100px;
}

.action-col {
  width: 120px;
}

.song-item {
  display: flex;
  align-items: center;
  padding: 12px 24px;
  border-bottom: 1px solid var(--color-border);
  transition: background-color 0.2s;
  cursor: pointer;
}

.song-item:hover {
  background-color: var(--color-bg-tertiary);
}

.song-cell {
  display: flex;
  align-items: center;
}

.song-cell.index-col {
  width: 80px;
}

.song-cell.song-col {
  flex: 1;
}

.song-cell.album-col {
  width: 250px;
}

.song-cell.duration-col {
  width: 100px;
}

.song-cell.action-col {
  width: 120px;
}

.song-cell.index-col {
  gap: 12px;
}

.play-icon-btn {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background-color: transparent;
  border: 1px solid var(--color-border);
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
  opacity: 0;
}

.song-item:hover .play-icon-btn {
  opacity: 1;
}

.play-icon-btn:hover {
  background-color: var(--color-primary);
  color: white;
  border-color: var(--color-primary);
}

.song-index {
  color: var(--color-text-secondary);
  font-size: 14px;
  width: 24px;
  text-align: center;
}

.song-cover {
  width: 48px;
  height: 48px;
  border-radius: 6px;
  overflow: hidden;
  margin-right: 16px;
  position: relative;
  flex-shrink: 0;
}

.song-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.song-info {
  min-width: 0;
  flex: 1;
}

.song-name {
  font-size: 16px;
  color: var(--color-text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-bottom: 4px;
}

.song-artist {
  font-size: 13px;
  color: var(--color-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.album-col {
  font-size: 14px;
  color: var(--color-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.duration-col {
  font-size: 14px;
  color: var(--color-text-secondary);
}

.song-actions {
  display: flex;
  gap: 8px;
  opacity: 1;
  transition: opacity 0.2s;
}

.icon-btn {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background-color: transparent;
  border: 1px solid var(--color-border);
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 16px;
}

.like-btn:hover {
  background-color: rgba(255, 193, 7, 0.1);
  color: var(--color-warning);
  border-color: var(--color-warning);
}

.like-btn .liked {
  color: var(--color-warning);
}

.remove-btn:hover {
  background-color: rgba(231, 76, 60, 0.1);
  color: var(--color-error);
  border-color: var(--color-error);
}

/* 空状态 */
.empty-songs {
  background-color: var(--color-bg-secondary);
  border-radius: 12px;
  padding: 60px 20px;
  text-align: center;
  box-shadow: 0 2px 10px rgba(108, 92, 231, 0.1);
}

.empty-icon {
  font-size: 72px;
  color: var(--color-text-tertiary);
  margin-bottom: 24px;
}

.empty-title {
  font-size: 20px;
  font-weight: 500;
  margin: 0 0 12px 0;
  color: var(--color-text-primary);
}

.empty-desc {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0 0 24px 0;
  max-width: 300px;
  margin-left: auto;
  margin-right: auto;
}

.empty-btn {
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
  transition: all 0.3s;
}

.empty-btn:hover {
  background-color: var(--color-primary-dark);
  transform: translateY(-2px);
}

/* 编辑歌单对话框 */
.edit-dialog .el-dialog__header,
.add-song-dialog .el-dialog__header {
  padding: 24px 24px 16px;
  border-bottom: 1px solid var(--color-border);
  background-color: var(--color-bg-secondary);
  color: var(--color-text-primary);
}

.edit-dialog .el-dialog__title,
.add-song-dialog .el-dialog__title {
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.edit-dialog .el-dialog__body,
.add-song-dialog .el-dialog__body {
  padding: 24px;
  background-color: var(--color-bg-secondary);
  color: var(--color-text-primary);
}

.edit-dialog .el-form-item {
  margin-bottom: 20px;
}

.cover-uploader {
  width: 100%;
  cursor: pointer;
}

.upload-area {
  width: 100%;
  height: 180px;
  border-radius: 8px;
  overflow: hidden;
  border: 2px dashed var(--color-border);
  position: relative;
  margin-bottom: 12px;
  background-color: var(--color-bg-tertiary);
}

.upload-area:hover {
  border-color: var(--color-primary);
}

.uploaded-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.upload-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: var(--color-text-secondary);
  transition: all 0.2s;
}

.upload-placeholder i {
  font-size: 32px;
  margin-bottom: 8px;
}

.upload-placeholder p {
  margin: 0;
  font-size: 14px;
}

.upload-tip {
  font-size: 12px;
  color: var(--color-text-secondary);
  text-align: center;
}

/* 添加歌曲对话框 */
.add-song-dialog .dialog-header {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
  padding: 16px;
  background-color: var(--color-bg-tertiary);
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.search-input {
  flex: 1;
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
  border-radius: 6px;
  padding: 12px 16px;
  transition: all 0.3s ease;
  font-size: 14px;
}

.search-input:focus {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 2px rgba(66, 153, 225, 0.1);
  outline: none;
}

.refresh-btn {
  padding: 12px 20px;
  background-color: var(--color-bg);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
  border-radius: 6px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.3s ease;
  font-size: 14px;
  font-weight: 500;
}

.refresh-btn:hover {
  background-color: var(--color-primary);
  color: white;
  border-color: var(--color-primary);
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(66, 153, 225, 0.3);
}

.refresh-btn:active {
  transform: translateY(0);
}

.refresh-btn.small {
  padding: 8px 16px;
  font-size: 13px;
}

.search-results {
  max-height: 450px;
  overflow-y: auto;
  scrollbar-width: thin;
  background-color: var(--color-bg);
  border-radius: 8px;
  border: 1px solid var(--color-border);
  box-shadow: inset 0 1px 3px rgba(0, 0, 0, 0.05);
}

.search-results::-webkit-scrollbar {
  width: 8px;
}

.search-results::-webkit-scrollbar-track {
  background-color: var(--color-bg-tertiary);
  border-radius: 4px;
}

.search-results::-webkit-scrollbar-thumb {
  background-color: var(--color-border);
  border-radius: 4px;
  transition: background-color 0.2s;
}

.search-results::-webkit-scrollbar-thumb:hover {
  background-color: var(--color-text-tertiary);
}

.loading-songs {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  color: var(--color-primary);
  text-align: center;
}

.loading-songs i {
  font-size: 36px;
  margin-bottom: 16px;
  animation: spin 2s linear infinite;
}

.loading-songs span {
  font-size: 16px;
  font-weight: 500;
}

.no-songs {
  text-align: center;
  padding: 60px 20px;
  color: var(--color-text-secondary);
}

.no-songs i {
  font-size: 48px;
  margin-bottom: 16px;
  color: var(--color-text-tertiary);
  opacity: 0.5;
}

.no-songs h3 {
  font-size: 18px;
  font-weight: 500;
  margin-bottom: 8px;
  color: var(--color-text-primary);
}

.no-songs p {
  font-size: 14px;
  margin-bottom: 24px;
}

.result-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid var(--color-border);
  cursor: pointer;
  transition: all 0.3s ease;
  background-color: var(--color-bg);
}

.result-item:first-child {
  border-radius: 8px 8px 0 0;
}

.result-item:last-child {
  border-bottom: none;
  border-radius: 0 0 8px 8px;
}

.result-item:hover {
  background-color: var(--color-bg-tertiary);
  transform: translateX(4px);
}

.result-info {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
  gap: 16px;
}

.result-cover {
  width: 56px;
  height: 56px;
  border-radius: 8px;
  overflow: hidden;
  position: relative;
  flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  transition: transform 0.3s ease;
  background-color: #f0f0f0;
}

.result-item:hover .result-cover {
  transform: scale(1.05);
}

.result-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.result-play-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, rgba(0, 0, 0, 0.7) 0%, rgba(0, 0, 0, 0.4) 100%);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 1;
  transition: all 0.3s ease;
  border-radius: 8px;
  z-index: 10;
  pointer-events: none;
}

.result-item:hover .result-play-overlay {
  backdrop-filter: blur(2px);
  transform: scale(1.05);
}

.result-play-overlay i {
  font-size: 24px;
  transform: scale(0.8);
  transition: transform 0.3s ease;
}

.result-item:hover .result-play-overlay i {
  transform: scale(1);
}

.result-details {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.result-name {
  font-size: 16px;
  color: var(--color-text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  font-weight: 500;
  transition: color 0.3s ease;
}

.result-item:hover .result-name {
  color: var(--color-primary);
}

.result-meta {
  font-size: 14px;
  color: var(--color-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  display: flex;
  align-items: center;
  gap: 8px;
}

.result-meta::before {
  content: '🎵';
  font-size: 12px;
  opacity: 0.7;
}

.result-duration {
  font-size: 13px;
  color: var(--color-text-tertiary);
  font-family: monospace;
  background-color: var(--color-bg-tertiary);
  padding: 2px 6px;
  border-radius: 3px;
  display: inline-block;
}

.result-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  opacity: 0.8;
  transition: opacity 0.3s ease;
}

.result-item:hover .result-actions {
  opacity: 1;
}

.preview-btn {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.preview-btn:hover {
  background-color: var(--color-primary);
  color: white;
  border-color: var(--color-primary);
  transform: scale(1.1);
  box-shadow: 0 4px 12px rgba(66, 153, 225, 0.4);
}

.add-btn {
  padding: 8px 20px;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
  background-color: var(--color-bg);
  color: var(--color-text-secondary);
  border: 1px solid var(--color-border);
  min-width: 70px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.add-btn:hover:not(:disabled) {
  background-color: var(--color-primary);
  color: white;
  border-color: var(--color-primary);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(66, 153, 225, 0.3);
}

.add-btn:disabled {
  background-color: var(--color-bg-tertiary);
  color: var(--color-text-tertiary);
  cursor: not-allowed;
  opacity: 0.6;
}

.add-btn.added {
  background-color: rgba(39, 174, 96, 0.15);
  color: var(--color-success);
  border-color: var(--color-success);
  box-shadow: 0 2px 8px rgba(39, 174, 96, 0.2);
}

.add-btn.added:hover:not(:disabled) {
  background-color: var(--color-success);
  color: white;
  border-color: var(--color-success);
}

/* 对话框按钮 */
.dialog-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  border-top: 1px solid var(--color-border);
}

.selected-count {
  font-size: 14px;
  color: var(--color-text-secondary);
}

.dialog-btn {
  padding: 8px 20px;
  border-radius: 4px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.cancel-btn {
  background-color: var(--color-bg-tertiary);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
}

.cancel-btn:hover {
  background-color: var(--color-border);
}

.confirm-btn {
  background-color: var(--color-primary);
  color: var(--color-white);
  border: none;
}

.confirm-btn:hover {
  background-color: var(--color-primary-dark);
}

.confirm-btn:disabled {
  background-color: var(--color-text-disabled);
  cursor: not-allowed;
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .album-col {
    width: 200px;
  }
}

@media (max-width: 768px) {
  .playlist-header {
    flex-direction: column;
    padding: 24px 16px;
  }
  
  .playlist-cover {
    width: 200px;
    height: 200px;
    margin: 0 auto;
  }
  
  .playlist-info {
    width: 100%;
    text-align: center;
  }
  
  .playlist-title {
    font-size: 26px;
  }
  
  .playlist-meta {
    justify-content: center;
  }
  
  .playlist-description {
    text-align: left;
  }
  
  .playlist-actions {
    justify-content: center;
  }
  
  .album-col {
    display: none;
  }
  
  .song-list-section {
    padding: 0 16px;
  }
  
  .song-list-header,
  .song-item {
    padding: 12px 16px;
  }
  
  .action-col {
    width: 80px;
  }
}

@media (max-width: 480px) {
  .playlist-cover {
    width: 160px;
    height: 160px;
  }
  
  .play-all-btn {
    width: 48px;
    height: 48px;
    font-size: 20px;
  }
  
  .playlist-title {
    font-size: 22px;
  }
  
  .playlist-meta {
    font-size: 12px;
    gap: 8px;
  }
  
  .playlist-meta .divider {
    display: none;
  }
  
  .playlist-meta > span {
    margin-right: 8px;
  }
  
  .action-btn {
    padding: 8px 14px;
    font-size: 13px;
  }
  
  .action-btn span {
    display: none;
  }
  
  .action-btn {
    width: 40px;
    height: 40px;
    padding: 0;
    justify-content: center;
  }
  
  .index-col {
    width: 50px;
  }
  
  .duration-col {
    width: 60px;
  }
  
  .action-col {
    width: 60px;
  }
  
  .song-name {
    font-size: 14px;
  }
  
  .song-actions {
    opacity: 1;
  }
  
  .add-song-dialog {
    width: 90% !important;
  }
}
</style>