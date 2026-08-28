<!-- HotTopicsView.vue -->
<template>
  <div class="hot-topics-wrapper">
    <!-- 顶部导航 -->
    <div class="page-header">
      <h1 class="page-title">热门话题</h1>
      <p class="page-subtitle">探索当下最热门的音乐话题，参与讨论，发现更多同好。</p>
    </div>

    <!-- 主内容区域 -->
    <main class="main-content">
      <!-- 搜索和排序控件 -->
      <div class="controls-section">
        <div class="controls">
          <el-select 
            v-model="sortBy" 
            placeholder="排序方式"
            class="sort-select"
            @change="sortTopics"
          >
            <el-option label="热门程度" value="trending"></el-option>
            <el-option label="最新发布" value="newest"></el-option>
            <el-option label="讨论最多" value="most_discussed"></el-option>
          </el-select>
          <div class="search-container">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索话题..."
              prefix-icon="el-icon-search"
              clearable
              class="search-input"
              @input="searchTopics"
            ></el-input>
          </div>
        </div>
      </div>
      
      <!-- 正在热聊部分 -->
      <section class="trending-section">
        <h2 class="section-title">
          <i class="el-icon-fire"></i> 正在热聊
        </h2>
        <div v-if="loading.trending" class="loading-spinner">
          <i class="el-icon-loading"></i> 加载中...
        </div>
        <div v-else-if="trendingTopics.length === 0" class="empty-state">
          <i class="el-icon-fire"></i>
          <p>暂无热门话题</p>
        </div>
        <div v-else class="trending-topics grid-layout">
          <div 
            v-for="topic in trendingTopics" 
            :key="topic.id"
            class="trending-topic-card card"
            @click="viewTopicDetail(topic)"
          >
            <div class="topic-image-container">
                <img 
                  :src="topic.image" 
                  :alt="topic.title" 
                  class="topic-image"
                  @error="handleImageError($event, topic)"
                >
                <div class="image-overlay"></div>
                <div class="topic-header">
                  <span class="trending-badge">#热门</span>
                  <h3 class="topic-title">{{ topic.title }}</h3>
                </div>
              </div>
            <div class="topic-content">
              <p class="topic-description">{{ topic.description }}</p>
              <div class="topic-actions">
                <el-button 
                  size="small" 
                  class="topic-tag"
                  @click.stop="toggleFollow(topic)"
                >
                  {{ topic.followed ? '已关注' : '关注' }}
                </el-button>
              </div>
              <div class="topic-stats stats-grid">
                  <!-- 暂时不显示帖子数 -->
                  <!-- 暂时不显示评论数和点赞数 -->
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 全部话题部分 -->
      <section class="all-topics-section">
        <div class="section-header">
          <h2 class="section-title">全部话题</h2>
        </div>
        
        <!-- 加载状态 -->
        <div v-if="loading.topics" class="loading-spinner">
          <i class="el-icon-loading"></i> 加载中...
        </div>
        
        <div v-else>
          <div class="all-topics grid-layout">
            <div 
              v-for="topic in filteredTopics" 
              :key="topic.id"
              class="topic-card card"
              @click="viewTopicDetail(topic)"
            >
              <div class="topic-image-container">
                <img 
                  :src="topic.image" 
                  :alt="topic.title" 
                  class="topic-image"
                  @error="handleImageError($event, topic)"
                >
                <div class="image-overlay"></div>
                <div class="topic-title-overlay">
                  <h3 class="topic-title">{{ topic.title }}</h3>
                </div>
              </div>
              <div class="topic-content">
                <p class="topic-description">{{ topic.description }}</p>
                <div class="topic-meta">
                  <div class="topic-stats-small">
                  <!-- 暂时不显示帖子数和评论数 -->
                </div>
                </div>
                <div class="topic-actions">
                  <el-button 
                    size="mini" 
                    :type="topic.followed ? 'default' : 'primary'" 
                    @click.stop="toggleFollow(topic)"
                    :loading="topic.loading"
                    class="topic-tag"
                  >
                    {{ topic.followed ? '已关注' : '关注' }}
                  </el-button>
                </div>
              </div>
            </div>
          </div>
          
          <!-- 空状态 -->
          <div v-if="filteredTopics.length === 0" class="empty-state">
            <i class="el-icon-chat-line-square"></i>
            <p>没有找到相关话题</p>
          </div>
          
          <!-- 分页 -->
          <div v-if="filteredTopics.length > 0" class="pagination-container">
            <el-pagination
              background
              layout="total, sizes, prev, pager, next, jumper"
              :total="totalTopics"
              :current-page="currentPage"
              :page-sizes="[6, 12, 18, 24]"
              :page-size="pageSize"
              @size-change="handleSizeChange"
              @current-change="handlePageChange"
            />
          </div>
        </div>
      </section>
    </main>

    <!-- 话题详情对话框 -->
    <el-dialog
      :title="`话题：#${selectedTopic?.title}`"
      :visible.sync="showTopicDialog"
      width="800px"
      custom-class="topic-detail-dialog"
    >
      <div v-if="selectedTopic" class="topic-detail">
        <div class="topic-header card">
          <h2 class="topic-title">#{{ selectedTopic.title }}</h2>
          <p class="topic-description">{{ selectedTopic.description }}</p>
          <div class="topic-stats-detailed">
              <!-- 暂时不显示帖子数 -->
              <!-- 暂时不显示评论数和点赞数 -->
            <div v-if="(selectedTopic.participants || 0) > 0" class="stat-item">
              <span class="stat-number">{{ selectedTopic.participants || 0 }}</span>
              <span class="stat-label">参与</span>
            </div>
          </div>
          <div class="topic-actions" style="margin-top: 12px;">
            <el-button 
              :type="selectedTopic.followed ? 'default' : 'primary'" 
              @click="toggleFollow(selectedTopic)"
              :loading="selectedTopic.loading"
              :class="selectedTopic.followed ? 'btn-secondary' : 'btn-primary'"
              style="color: black; font-size: 16px; font-weight: bold;"
            >
              {{ selectedTopic.followed ? '已关注' : '关注话题' }}
            </el-button>
            <el-button 
              type="default" 
              @click="goToCommunityWithTopic"
              class="btn-secondary"
              style="color: black; font-size: 16px; font-weight: bold;"
            >
              <i class="el-icon-edit"></i> 参与讨论
            </el-button>
          </div>
        </div>
        
        <!-- 帖子列表 -->
        <div class="posts-section">
          <h3 class="section-title">最新讨论</h3>
          <div class="posts-list">
            <div 
              v-for="post in topicPosts" 
              :key="post.id"
              class="post-card card"
            >
              <div class="post-author">
                <img 
                  :src="post.user?.avatar || 'https://picsum.photos/200/200?random=' + post.id" 
                  :alt="post.user?.username || '用户'"
                  class="author-avatar"
                >
                <div class="author-info">
                  <span class="author-name">{{ post.user?.username || post.user?.name || '匿名用户' }}</span>
                  <span class="post-time">{{ formatTime(post.createdAt) }}</span>
                </div>
              </div>
              <p class="post-content">{{ post.content }}</p>
              <div class="post-actions">
                <div class="post-stats">
                  <span class="stat share-btn" @click="sharePost(post)">
                    <i class="el-icon-share"></i>
                  </span>
                </div>
              </div>
              
              <!-- 评论区域 -->
              <div v-if="post.showComments" class="comments-section">
                <div class="comment-input-section">
                  <el-input
                    v-model="post.newComment"
                    type="textarea"
                    :rows="2"
                    placeholder="写下你的评论..."
                    resize="none"
                    class="comment-input"
                    @keyup.enter.native="submitComment(post)"
                  ></el-input>
                  <el-button 
                    type="text" 
                    icon="el-icon-s-promotion" 
                    @click="submitComment(post)"
                    :disabled="!post.newComment || post.newComment.trim() === ''"
                  ></el-button>
                </div>
                
                <div class="comments-list" v-if="post.commentsList && post.commentsList.length > 0">
                  <div 
                    v-for="comment in post.commentsList" 
                    :key="comment.id"
                    class="comment-item"
                  >
                    <div class="comment-content">
                      <p class="comment-text">{{ comment.content }}</p>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
          
          <!-- 发布新帖子 -->
          <div class="new-post-section card">
            <h3 class="section-title">发表你的看法</h3>
            <div class="post-editor">
              <el-input
                v-model="newPostContent"
                type="textarea"
                :rows="3"
                placeholder="分享你对这个话题的想法..."
                resize="none"
                class="post-input"
              ></el-input>
            </div>
            <div class="post-actions">
              <el-button @click="newPostContent = ''" class="btn-secondary">取消</el-button>
              <el-button 
                type="primary" 
                @click="submitNewPost"
                :loading="submittingPost"
                :disabled="!newPostContent || newPostContent.trim() === ''"
                class="btn-primary"
                :style="{ backgroundColor: newPostContent && newPostContent.trim() !== '' ? '#6366f1' : '#ffffff', color: newPostContent && newPostContent.trim() !== '' ? '#ffffff' : '#6366f1' }"
              >
                发布
              </el-button>
            </div>
          </div>
        </div>
      </div>
      
      <span slot="footer" class="dialog-footer">
        <el-button @click="showTopicDialog = false">关闭</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import axios from 'axios';

export default {
  name: 'HotTopicsView',
  computed: {
    currentUser() {
      return this.$store.state.currentUser;
    }
  },
  data() {
    return {
      // 搜索和筛选
      searchKeyword: '',
      sortBy: 'trending',
      
      // 分页
      currentPage: 1,
      pageSize: 6,
      totalTopics: 0,
      
      // 数据
      trendingTopics: [],
      allTopics: [],
      filteredTopics: [],
      
      // 对话框相关
      showTopicDialog: false,
      selectedTopic: null,
      topicPosts: [],
      newPostContent: '',
      submittingPost: false,
      
      // 加载状态
      loading: {
        topics: false,
        trending: false
      }
    };
  },
  async created() {
    // 加载数据
    this.loadTrendingTopics();
    this.loadAllTopics();
  },
  methods: {
    // 处理图片加载错误
    handleImageError(event, topic) {
      // 使用可靠的图片服务作为备用
      const fallbackImage = `https://picsum.photos/600/400?random=${topic.id}`;
      event.target.src = fallbackImage;
      // 更新topic的image属性，下次不再出错
      topic.image = fallbackImage;
    },

    // 加载热门话题（正在热聊）
    async loadTrendingTopics() {
      try {
        this.loading.trending = true;
        // 将 /api/topic/trending 改为 /api/topic/hot
        console.log('开始请求热门话题接口...');
        const response = await axios.get('/api/topic/hot');
        console.log('热门话题接口响应:', response.data);
        
        // 更健壮的条件判断，处理不同的数据格式
        if (response.data && (response.data.success || response.data.topics || response.data.data)) {
          let topics = [];
          
          // 尝试从不同的字段获取数据
          if (response.data.topics && Array.isArray(response.data.topics)) {
            topics = response.data.topics;
            console.log('从 response.data.topics 获取数据');
          } else if (response.data.data && response.data.data.topics && Array.isArray(response.data.data.topics)) {
            topics = response.data.data.topics;
            console.log('从 response.data.data.topics 获取数据');
          } else if (response.data.data && Array.isArray(response.data.data)) {
            topics = response.data.data;
            console.log('从 response.data.data 获取数据');
          }
          
          if (topics.length > 0) {
            // 🔥 关键修复：过滤掉 null 或 undefined
            topics = topics.filter(topic => topic != null);
            
            // 处理数据
            topics = topics.map(topic => ({
              ...topic,
              id: topic.id || Math.random(), // 确保有ID
              title: topic.title || '未知话题', // 确保有标题
              description: topic.description || '暂无描述', // 确保有描述
              followed: false,
              loading: false,
              posts: topic.discussionCount || topic.posts || 0,    // 使用后端字段
              comments: topic.participantCount || topic.comments || 0, // 暂时用 participantCount 表示评论数
              likes: topic.viewCount || topic.likes || 0,           // 用 viewCount 作为点赞数
              image: topic.coverImage || topic.image || `https://picsum.photos/600/400?random=${topic.id || Math.random()}`
            }));
            
            // 随机排序话题
            this.trendingTopics = this.shuffleArray(topics);
            console.log('热门话题加载成功，共', this.trendingTopics.length, '个话题');
          } else {
            // 接口返回无数据时，使用模拟数据
            console.log('接口返回无数据，使用模拟数据');
            this.trendingTopics = this.getMockTrendingTopics();
          }
        } else {
          // 接口返回失败时，使用模拟数据
          console.log('接口返回失败，使用模拟数据');
          this.trendingTopics = this.getMockTrendingTopics();
        }
      } catch (error) {
        console.error('加载热门话题失败:', error);
        // 接口调用失败时，使用模拟数据
        this.trendingTopics = this.getMockTrendingTopics();
      } finally {
        this.loading.trending = false;
        console.log('热门话题加载完成，最终数据:', this.trendingTopics);
      }
    },
    
    // 模拟热门话题数据
    getMockTrendingTopics() {
      console.log('生成模拟热门话题数据');
      return [
        {
          id: 1,
          title: 'Taylor Swift新专辑讨论',
          description: 'Taylor Swift的新专辑《The Tortured Poets Department》引发了广泛讨论，你最喜欢哪首歌？',
          image: 'https://picsum.photos/600/400?random=1',
          followed: false,
          loading: false,
          posts: 156,
          comments: 89,
          likes: 234
        },
        {
          id: 2,
          title: '2024年格莱美奖预测',
          description: '谁会成为2024年格莱美奖的最大赢家？分享你的预测和期待。',
          image: 'https://picsum.photos/600/400?random=2',
          followed: false,
          loading: false,
          posts: 98,
          comments: 56,
          likes: 178
        },
        {
          id: 3,
          title: '独立音乐推荐',
          description: '分享你最近发现的独立音乐人或乐队，让更多人发现好音乐。',
          image: 'https://picsum.photos/600/400?random=3',
          followed: false,
          loading: false,
          posts: 76,
          comments: 43,
          likes: 145
        },
        {
          id: 4,
          title: '音乐节攻略',
          description: '分享你的音乐节经历和攻略，让大家更好地享受音乐盛宴。',
          image: 'https://picsum.photos/600/400?random=4',
          followed: false,
          loading: false,
          posts: 120,
          comments: 78,
          likes: 205
        },
        {
          id: 5,
          title: '音乐制作技巧',
          description: '交流音乐制作的经验和技巧，共同提高创作水平。',
          image: 'https://picsum.photos/600/400?random=5',
          followed: false,
          loading: false,
          posts: 89,
          comments: 67,
          likes: 168
        }
      ];
    },
    
    // 加载所有话题
    async loadAllTopics() {
      try {
        this.loading.topics = true;
        const response = await axios.get('/api/topic/list', {
          params: {
            page: this.currentPage,
            pageSize: this.pageSize,
            filter: this.sortBy,        // 参数名由 sort 改为 filter（与后端一致）
            keyword: this.searchKeyword
          }
        });
        
        if (response.data.success) {
          let topics = response.data.topics || [];
          // 🔥 过滤无效元素
          topics = topics.filter(topic => topic != null);
          
          topics = topics.map(topic => ({
            ...topic,
            title: topic.title,
            description: topic.description || '快来参与讨论吧！',
            posts: topic.discussionCount || 0,        // 用 discussionCount 表示帖子数
            comments: topic.participantCount || 0,    // 用 participantCount 表示评论数（或暂设为0）
            likes: topic.viewCount || 0,               // 用 viewCount 表示点赞数
            image: topic.coverImage || `https://picsum.photos/600/400?random=${topic.id}`,
            followed: false,
            loading: false
          }));
          
          // 随机排序话题
          this.allTopics = this.shuffleArray(topics);
          this.totalTopics = response.data.total;
          this.filteredTopics = [...this.allTopics];
        } else {
          // 接口返回失败时，设置为空数组
          this.allTopics = [];
          this.totalTopics = 0;
          this.filteredTopics = [];
        }
      } catch (error) {
        console.error('加载话题失败:', error);
        // 接口调用失败时，设置为空数组
        this.allTopics = [];
        this.totalTopics = 0;
        this.filteredTopics = [];
      } finally {
        this.loading.topics = false;
      }
    },
    
    // 加载模拟数据方法已移除，现在直接使用真实接口数据

    
    // 过滤和排序话题
    filterAndSortTopics() {
      let filtered = [...this.allTopics];
      
      // 搜索过滤
      if (this.searchKeyword) {
        const keyword = this.searchKeyword.toLowerCase();
        filtered = filtered.filter(topic => 
          topic.title.toLowerCase().includes(keyword) || 
          topic.description.toLowerCase().includes(keyword)
        );
      }
      
      // 排序
      switch (this.sortBy) {
        case 'newest':
          filtered.sort((a, b) => b.id - a.id);
          break;
        case 'most_discussed':
          filtered.sort((a, b) => b.comments - a.comments);
          break;
        case 'trending':
        default:
          filtered.sort((a, b) => b.likes - a.likes);
          break;
      }
      
      // 分页
      const start = (this.currentPage - 1) * this.pageSize;
      const end = start + this.pageSize;
      this.filteredTopics = filtered.slice(start, end);
    },
    
    // 搜索话题
    searchTopics() {
      this.currentPage = 1;
      this.loadAllTopics();
    },
    
    // 排序话题
    sortTopics() {
      this.currentPage = 1;
      this.loadAllTopics();
    },
    
    // 分页变化
    handlePageChange(val) {
      this.currentPage = val;
      this.loadAllTopics();
    },
    
    // 每页大小变化
    handleSizeChange(val) {
      this.pageSize = val;
      this.currentPage = 1;
      this.loadAllTopics();
    },
    
    // 查看话题详情
    async viewTopicDetail(topic) {
      try {
        if (topic && topic.id) {
          this.selectedTopic = { ...topic };
          this.showTopicDialog = true;
          await this.loadTopicPosts(topic.id);
        }
      } catch (error) {
        console.error('查看话题详情失败:', error);
        this.$message.error('查看话题详情失败，请稍后重试');
      }
    },
    
    // 加载话题相关帖子
    async loadTopicPosts(topicId) {
      try {
        if (!topicId) {
          console.error('加载帖子失败：topicId 为空');
          this.topicPosts = [];
          return;
        }
        
        const response = await axios.get('/api/topic/posts', {
          params: {
            topicId: topicId,
            page: 1,
            pageSize: 10
          }
        });
        
        if (response.data.success) {
          this.topicPosts = (response.data.posts || []).map(post => ({
            ...post,
            showComments: false,
            newComment: '',
            commentsList: [],
            liked: false,
            user: {
              ...(post.user || {}),
              username: post.user?.username || post.user?.name || this.currentUser?.username || this.currentUser?.name || '匿名用户',
              avatar: post.user?.avatar || post.user?.avatarUrl || this.currentUser?.avatar || ''
            }
          }));
        } else {
          // 模拟数据
          this.topicPosts = [
            {
              id: 1,
              content: '这张专辑真的太棒了！我最喜欢的是《Fortnight》这首歌，旋律超级抓耳！',
              createdAt: Date.now() - 3600000, // 1小时前
              likes: 245,
              comments: 32,
              liked: false,
              showComments: false,
              newComment: '',
              commentsList: [],
              user: {
                username: '音乐爱好者',
                avatar: 'https://picsum.photos/200/200?random=1'
              }
            },
            {
              id: 2,
              content: 'Taylor这次的创作又达到了新的高度，歌词充满了诗意，编曲也很精致。',
              createdAt: Date.now() - 7200000, // 2小时前
              likes: 189,
              comments: 24,
              liked: true,
              showComments: false,
              newComment: '',
              commentsList: [],
              user: {
                username: '创作达人',
                avatar: 'https://picsum.photos/200/200?random=2'
              }
            }
          ];
        }
      } catch (error) {
        console.error('加载帖子失败:', error);
        this.topicPosts = [];
      }
    },
    
    // 格式化时间
    formatTime(timestamp) {
      const now = Date.now();
      const diff = now - timestamp;
      const minute = 60 * 1000;
      const hour = 60 * minute;
      const day = 24 * hour;
      
      if (diff < minute) {
        return '刚刚';
      } else if (diff < hour) {
        return `${Math.floor(diff / minute)}分钟前`;
      } else if (diff < day) {
        return `${Math.floor(diff / hour)}小时前`;
      } else {
        return new Date(timestamp).toLocaleDateString();
      }
    },

    // 切换关注状态
    async toggleFollow(topic) {
      try {
        // 1. 检查登录状态
        if (!this.currentUser || !this.currentUser.id) {
          this.$message.warning('请先登录后再关注话题');
          // 可选：跳转到登录页
          // this.$router.push('/login');
          return;
        }
        
        if (!topic || !topic.id) {
          this.$message.error('话题信息异常');
          return;
        }
        
        if (topic.loading) return;
        
        topic.loading = true;
        if (topic.followed) {
          // 取消关注
          const response = await axios.post('/api/follow/topic/unfollow', null, {
            params: {
              userId: this.currentUser.id,  // 添加 userId
              topicId: topic.id
            }
          });
          
          if (response.data.success) {
            topic.followed = false;
            this.$message.success(`已取消关注话题 #${topic.title}`);
          } else {
            this.$message.error('取消关注失败: ' + (response.data.message || '未知错误'));
          }
        } else {
          // 关注
          const response = await axios.post('/api/follow/topic/follow', null, {
            params: {
              userId: this.currentUser.id,  // 添加 userId
              topicId: topic.id
            }
          });
          
          if (response.data.success) {
            topic.followed = true;
            this.$message.success(`已关注话题 #${topic.title}`);
          } else {
            this.$message.error('关注失败: ' + (response.data.message || '未知错误'));
          }
        }
      } catch (error) {
        console.error('操作失败:', error);
        this.$message.error('网络错误，请稍后重试');
      } finally {
        topic.loading = false;
      }
    },
    
    // 切换帖子点赞状态
    async togglePostLike(post) {
      try {
        if (!post || !post.id) {
          this.$message.error('帖子信息异常');
          return;
        }
        
        if (post.liked) {
          // 取消点赞
          const response = await axios.post('/api/like/unlike', null, {
            params: {
              targetId: post.id,
              targetType: 'post'
            }
          });
          
          if (response.data.success) {
            post.likes = (post.likes || 0) - 1;
            post.liked = false;
            this.$message.success('已取消点赞');
          } else {
            this.$message.error('取消点赞失败: ' + (response.data.message || '未知错误'));
          }
        } else {
          // 点赞
          const response = await axios.post('/api/like/like', null, {
            params: {
              targetId: post.id,
              targetType: 'post'
            }
          });
          
          if (response.data.success) {
            post.likes = (post.likes || 0) + 1;
            post.liked = true;
            this.$message.success('点赞成功');
          } else {
            this.$message.error('点赞失败: ' + (response.data.message || '未知错误'));
          }
        }
      } catch (error) {
        console.error('操作失败:', error);
        this.$message.error('操作失败: ' + (error.message || '网络错误'));
      }
    },
    
    // 切换评论显示
    toggleComments(post) {
      try {
        if (!post || !post.id) {
          this.$message.error('帖子信息异常');
          return;
        }
        
        post.showComments = !post.showComments;
        if (post.showComments && (!post.commentsList || post.commentsList.length === 0)) {
          this.loadPostComments(post);
        }
      } catch (error) {
        console.error('切换评论显示失败:', error);
        this.$message.error('切换评论显示失败，请稍后重试');
      }
    },
    
    // 加载帖子评论
    async loadPostComments(post) {
      try {
        if (!post || !post.id) {
          console.error('加载评论失败：postId 为空');
          post.commentsList = [];
          return;
        }
        
        const response = await axios.get('/api/comments/post/' + post.id, {
          params: {
            page: 0,
            pageSize: 10
          }
        });
        
        if (response.data.success) {
          post.commentsList = (response.data.data || []).map(comment => ({
            ...comment,
            content: comment.content || '',
            isLiked: false,
            username: comment.username || comment.userName || '用户',
            avatar: comment.avatar || comment.avatarUrl || `https://picsum.photos/40/40?random=${comment.id || Date.now()}`
          }));
        }
      } catch (error) {
        console.error('加载评论失败:', error);
        post.commentsList = [];
      }
    },
    
    // 提交评论
    async submitComment(post) {
      try {
        if (!post || !post.id) {
          this.$message.error('帖子信息异常');
          return;
        }
        
        if (!post.newComment || post.newComment.trim() === '') {
          this.$message.warning('评论内容不能为空');
          return;
        }
        
        const requestData = {
          targetId: post.id,
          targetType: 'post',
          content: post.newComment.trim()
        };
        
        const response = await axios.post('/api/comments', requestData, {
          headers: {
            'Content-Type': 'application/json'
          }
        });
        
        if (response.data.success) {
          const newComment = {
            id: response.data.data.id,
            content: post.newComment.trim(),
            createdAt: Date.now(),
            likeCount: 0,
            username: this.currentUser?.username || '用户',
            avatar: this.currentUser?.avatar || `https://picsum.photos/40/40?random=${Date.now()}`
          };
          
          if (!post.commentsList) {
            post.commentsList = [];
          }
          
          post.commentsList.unshift(newComment);
          post.comments = (post.comments || 0) + 1;
          post.newComment = '';
          this.$message.success('评论成功');
        } else {
          this.$message.error('评论失败: ' + (response.data.message || '未知错误'));
        }
      } catch (error) {
        console.error('评论失败:', error);
        this.$message.error('评论失败: ' + (error.message || '网络错误'));
      }
    },
    
    // 发布新帖子
    async submitNewPost() {
      try {
        if (!this.currentUser || !this.currentUser.id) {
          this.$message.warning('请先登录后再发布帖子');
          return;
        }
        
        if (!this.newPostContent || this.newPostContent.trim() === '') {
          this.$message.warning('帖子内容不能为空');
          return;
        }
        
        if (!this.selectedTopic) {
          this.$message.error('话题信息异常，请重新选择话题');
          return;
        }
        
        if (!this.selectedTopic.id) {
          this.$message.error('话题信息异常，请重新选择话题');
          return;
        }
        
        this.submittingPost = true;
        const requestData = {
          topicId: this.selectedTopic.id,
          content: this.newPostContent.trim(),
          userId: this.currentUser.id
        };
        
        const response = await axios.post('/api/topic/posts/create', requestData, {
          headers: {
            'Content-Type': 'application/json'
          }
        });
        
        if (response.data.success) {
          const postData = response.data.data;
          if (!postData || !postData.id) {
            this.$message.error('发布失败：服务器返回数据异常');
            return;
          }
          const newPost = {
            id: postData.id,
            content: this.newPostContent.trim(),
            createdAt: Date.now(),
            likes: 0,
            comments: 0,
            liked: false,
            showComments: false,
            newComment: '',
            commentsList: [],
            user: this.currentUser || { username: '匿名用户', avatar: '' }
          };
          
          this.topicPosts.unshift(newPost);
          this.selectedTopic.posts += 1;
          this.newPostContent = '';
          this.$message.success('发布成功');
          
          // 滚动到顶部
          this.$nextTick(() => {
            const postsList = document.querySelector('.posts-list');
            if (postsList) {
              postsList.scrollTop = 0;
            }
          });
        } else {
          this.$message.error('发布失败: ' + (response.data.message || '未知错误'));
        }
      } catch (error) {
        console.error('发布失败:', error);
        this.$message.error('发布失败: ' + (error.message || '网络错误'));
      } finally {
        this.submittingPost = false;
      }
    },
    
    // 分享帖子
    async sharePost(post) {
      try {
        if (!post || !post.id) {
          this.$message.error('帖子信息异常');
          return;
        }
        
        // 使用新的统一分享API
        const response = await axios.post('/api/share', {
          resourceId: post.id,
          resourceType: 'POST',
          shareTitle: '帖子分享',
          shareContent: post.content
        }, {
          headers: {
            'Content-Type': 'application/json'
          }
        });
        
        if (response.data.success) {
          const shareUrl = `${window.location.origin}/post/${post.id}`;
          const shareText = `我在SoundScape上看到了一个有趣的帖子，快来看看吧！${shareUrl}`;
          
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
              shareType: 'POST',
              shareId: post.id,
              shareTitle: '帖子分享',
              shareContent: post.content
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
    
    // 跳转到社区
    goToCommunityWithTopic() {
      try {
        if (this.selectedTopic && this.selectedTopic.id) {
          this.$router.push({
            path: '/community',
            query: { topic: this.selectedTopic.title }
          });
          this.showTopicDialog = false;
        }
      } catch (error) {
        console.error('跳转到社区失败:', error);
        this.$message.error('跳转到社区失败，请稍后重试');
      }
    },
    
    // 随机排序数组
    shuffleArray(array) {
      if (!Array.isArray(array)) {
        console.warn('shuffleArray: 输入不是数组');
        return [];
      }
      // 先过滤掉 null 或 undefined
      const validArray = array.filter(item => item != null);
      // 随机排序
      for (let i = validArray.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [validArray[i], validArray[j]] = [validArray[j], validArray[i]];
      }
      return validArray;
    }
  }
};
</script>

<style scoped>
/* ===== CSS 变量 ===== */
:root {
  --primary: #6366f1;
  --primary-dark: #4f46e5;
  --secondary: #ec4899;
  --bg: #f9fafb;
  --surface: rgba(255, 255, 255, 0.8);
  --surface-solid: #ffffff;
  --text-primary: #111827;
  --text-secondary: #4b5563;
  --text-muted: #9ca3af;
  --text-light: #ffffff;
  --border: rgba(229, 231, 235, 0.5);
  --shadow-sm: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -1px rgba(0, 0, 0, 0.06);
  --shadow-md: 0 10px 15px -3px rgba(0, 0, 0, 0.1), 0 4px 6px -2px rgba(0, 0, 0, 0.05);
  --shadow-lg: 0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 10px 10px -5px rgba(0, 0, 0, 0.04);
  --gradient: linear-gradient(135deg, var(--primary), var(--secondary));
  --transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

/* ===== 基础布局 ===== */
.hot-topics-wrapper {
  background-color: var(--bg);
  min-height: 100vh;
  font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  color: var(--text-primary);
}

.main-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 40px;
}

/* ===== 页眉 ===== */
.page-header {
  text-align: center;
  margin-bottom: 48px;
  padding: 40px 20px;
  background: transparent; /* 移除背景色 */
  margin: 0 auto 48px;
  max-width: 1200px;
}

.page-title {
  font-size: 3.5rem;
  font-weight: 900;
  color: #6366f1 !important; /* 使用具体的主题色值，确保清晰可见 */
  margin-bottom: 16px;
  letter-spacing: -0.02em;
  line-height: 1.2;
  position: relative;
  z-index: 1;
  text-align: center;
  font-weight: bold;
}

.page-subtitle {
  font-size: 1.125rem;
  color: var(--text-secondary);
  max-width: 600px;
  margin: 0 auto;
  line-height: 1.6;
}

/* ===== 控制栏 ===== */
.controls-section {
  background: var(--surface);
  backdrop-filter: blur(10px);
  border: 1px solid var(--border);
  border-radius: 20px;
  padding: 20px;
  margin-bottom: 40px;
  box-shadow: var(--shadow-sm);
}

.controls {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  align-items: center;
}

.sort-select {
  width: 160px;
}

.sort-select >>> .el-input__inner {
  background: var(--surface-solid);
  border: 1px solid var(--border);
  border-radius: 30px;
  height: 46px;
  color: var(--text-primary);
  transition: var(--transition);
}

.sort-select >>> .el-input__inner:focus {
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.2);
}

.search-container {
  flex: 1;
  min-width: 240px;
}

.search-input >>> .el-input__inner {
  background: var(--surface-solid);
  border: 1px solid var(--border);
  border-radius: 30px;
  height: 46px;
  padding-left: 46px;
  color: var(--text-primary);
  transition: var(--transition);
}

.search-input >>> .el-input__prefix {
  left: 16px;
  color: var(--text-muted);
}

.search-input >>> .el-input__inner:focus {
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.2);
}

/* ===== 章节标题 ===== */
.section-title {
  font-size: 1.75rem;
  font-weight: 700;
  margin-bottom: 28px;
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--text-primary);
  position: relative;
}

.section-title::after {
  content: '';
  position: absolute;
  left: 0;
  bottom: -8px;
  width: 60px;
  height: 4px;
  background: var(--gradient);
  border-radius: 2px;
}

.section-title i {
  color: var(--primary);
  font-size: 1.5rem;
}

/* ===== 卡片通用样式 ===== */
.card {
  background: var(--surface);
  backdrop-filter: blur(10px);
  border: 1px solid var(--border);
  border-radius: 24px;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
  transition: var(--transition);
  cursor: pointer;
}

.card:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-lg);
  border-color: var(--primary);
}

/* 图片容器 */
.topic-image-container {
  position: relative;
  height: 220px;
  overflow: hidden;
  border-radius: 24px 24px 0 0;
}

.topic-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.6s cubic-bezier(0.4, 0, 0.2, 1);
}

.card:hover .topic-image {
  transform: scale(1.08);
}

/* 图片遮罩 - 确保文字可读 */
.image-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(0, 0, 0, 0.8), transparent 60%);
  z-index: 1;
}

/* 图片上的标题区域 */
.topic-header,
.topic-title-overlay {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 20px;
  z-index: 2;
}

/* 强制图片上的标题为白色 */
.topic-header .topic-title,
.topic-title-overlay .topic-title {
  color: white !important;
  text-shadow: 0 2px 6px rgba(0, 0, 0, 0.7);
  font-size: 1.35rem;
  font-weight: 700;
  margin: 0;
  line-height: 1.4;
}

/* 热门标签 */
.trending-badge {
  background: var(--primary);
  color: white;
  padding: 4px 14px;
  border-radius: 30px;
  font-size: 0.75rem;
  font-weight: 600;
  letter-spacing: 0.5px;
  display: inline-block;
  margin-bottom: 8px;
  box-shadow: 0 4px 10px rgba(99, 102, 241, 0.4);
}

/* 卡片内容区域 */
.topic-content {
  padding: 24px;
  background: var(--surface-solid);
  border-radius: 0 0 24px 24px;
  min-height: 180px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.topic-description {
  color: var(--text-secondary);
  font-size: 0.95rem;
  line-height: 1.6;
  margin-bottom: 20px;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  flex: 1;
}

/* 卡片内操作按钮 */
.topic-actions {
  display: flex;
  justify-content: flex-end;
}

.topic-tag {
  background: rgba(99, 102, 241, 0.1);
  color: var(--primary);
  border: 1px solid rgba(99, 102, 241, 0.3);
  border-radius: 30px;
  padding: 8px 22px;
  font-weight: 600;
  font-size: 0.9rem;
  transition: var(--transition);
}

.topic-tag:hover {
  background: var(--primary);
  color: white;
  border-color: var(--primary);
  transform: translateY(-2px);
  box-shadow: 0 6px 14px rgba(99, 102, 241, 0.3);
}

/* 统计信息（隐藏但保留结构） */
.topic-stats,
.topic-stats-small {
  display: none;
}

/* ===== 网格布局 ===== */
.grid-layout {
  display: grid;
  gap: 28px;
}

.trending-topics {
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  margin-bottom: 60px;
}

.all-topics {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 28px;
  max-width: 1200px;
  margin: 0 auto;
}

/* ===== 加载 & 空状态 ===== */
.loading-spinner,
.empty-state {
  text-align: center;
  padding: 60px 20px;
  background: var(--surface-solid);
  border-radius: 24px;
  box-shadow: var(--shadow-sm);
  margin: 30px 0;
}

.loading-spinner i {
  font-size: 2rem;
  color: var(--primary);
  animation: spin 1.2s linear infinite;
  margin-right: 12px;
}

.empty-state i {
  font-size: 4rem;
  color: var(--primary);
  opacity: 0.5;
  margin-bottom: 20px;
}

.empty-state p {
  font-size: 1.1rem;
  color: var(--text-secondary);
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* ===== 分页 ===== */
.pagination-container {
  margin-top: 50px;
  display: flex;
  justify-content: center;
  background: var(--surface-solid);
  padding: 20px;
  border-radius: 30px;
  box-shadow: var(--shadow-sm);
}

.pagination-container >>> .el-pagination {
  font-weight: 500;
}

.pagination-container >>> .el-pager li {
  background: transparent;
  border: 1px solid var(--border);
  border-radius: 30px;
  margin: 0 4px;
  color: var(--text-primary);
  transition: var(--transition);
}

.pagination-container >>> .el-pager li:hover {
  border-color: var(--primary);
  color: var(--primary);
}

.pagination-container >>> .el-pager li.active {
  background: var(--primary);
  color: white;
  border-color: var(--primary);
}

/* ===== 话题详情对话框 ===== */
.topic-detail-dialog {
  border-radius: 28px !important;
  overflow: hidden;
  background: transparent;
  box-shadow: var(--shadow-lg);
}

.topic-detail-dialog >>> .el-dialog__header {
  background: var(--gradient);
  padding: 24px 28px;
  border-bottom: none;
}

.topic-detail-dialog >>> .el-dialog__title {
  color: white;
  font-size: 1.5rem;
  font-weight: 700;
  letter-spacing: -0.5px;
}

.topic-detail-dialog >>> .el-dialog__body {
  background: var(--bg);
  padding: 0;
  max-height: 70vh;
  overflow-y: auto;
}

.topic-detail-dialog >>> .el-dialog__footer {
  background: var(--surface-solid);
  border-top: 1px solid var(--border);
  padding: 20px 28px;
}

/* 详情内容 */
.topic-detail {
  padding: 28px;
}

.topic-detail .topic-header {
  position: static;
  background: var(--surface-solid);
  border-radius: 20px;
  padding: 28px;
  margin-bottom: 28px;
  box-shadow: var(--shadow-sm);
}

.topic-detail .topic-title {
  color: var(--text-primary) !important;  /* 覆盖图片上的白色规则 */
  text-shadow: none;
  font-size: 2rem;
  margin-bottom: 16px;
}

.topic-detail .topic-description {
  -webkit-line-clamp: unset;
  line-clamp: unset;
  margin-bottom: 24px;
}

.topic-stats-detailed {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
  background: rgba(99, 102, 241, 0.05);
  padding: 20px;
  border-radius: 16px;
  margin-bottom: 32px;
}

.topic-stats-detailed .stat-item {
  background: var(--surface-solid);
  padding: 16px 20px;
  border-radius: 16px;
  box-shadow: var(--shadow-sm);
  min-width: 100px;
  text-align: center;
}

.stat-number {
  font-size: 1.8rem;
  font-weight: 700;
  color: var(--primary);
  line-height: 1.2;
}

.stat-label {
  font-size: 0.9rem;
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.topic-detail .topic-actions {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  justify-content: flex-start;
  margin-top: 20px;
  position: relative;
  z-index: 1;
}

/* 按钮统一样式 */
.btn-primary,
.btn-secondary {
  border-radius: 40px;
  padding: 12px 30px;
  font-weight: 600;
  font-size: 1rem;
  transition: var(--transition);
  border: none;
  height: auto;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 120px;
  text-align: center;
  overflow: visible;
  z-index: 1;
}

.btn-primary {
  background: var(--primary);
  color: white;
  box-shadow: 0 8px 18px rgba(99, 102, 241, 0.3);
  min-width: 120px;
  text-align: center;
  position: relative;
}

.btn-primary:hover {
  background: var(--primary-dark);
  transform: translateY(-2px);
  box-shadow: 0 12px 24px rgba(99, 102, 241, 0.4);
}

.btn-primary:disabled {
  background: #a5b4fc;
  box-shadow: none;
  transform: none;
}

.btn-secondary {
  background: var(--surface-solid);
  color: var(--text-primary);
  border: 1px solid var(--border);
  min-width: 120px;
  text-align: center;
  position: relative;
}

.btn-secondary:hover {
  border-color: var(--primary);
  color: var(--primary);
  transform: translateY(-2px);
  box-shadow: var(--shadow-sm);
}

/* 帖子列表 */
.posts-section {
  margin-top: 32px;
}

.posts-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
  margin-bottom: 32px;
}

.post-card {
  background: var(--surface-solid);
  padding: 24px;
  border-radius: 20px;
  box-shadow: var(--shadow-sm);
  transition: var(--transition);
}

.post-author {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.author-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid var(--border);
}

.author-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.author-name {
  font-weight: 600;
  color: var(--text-primary);
  font-size: 1rem;
}

.post-time {
  font-size: 0.85rem;
  color: var(--text-muted);
}

.post-card:hover {
  box-shadow: var(--shadow-md);
  transform: translateY(-2px);
}

.post-content {
  color: var(--text-primary);
  line-height: 1.7;
  margin-bottom: 20px;
  font-size: 1rem;
}

.post-actions {
  display: flex;
  gap: 20px;
  padding-top: 16px;
  border-top: 1px solid var(--border);
}

.post-stats {
  display: flex;
  gap: 20px;
}

.post-stats .stat {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--text-muted);
  font-size: 0.9rem;
  font-weight: 500;
  cursor: pointer;
  padding: 6px 12px;
  border-radius: 30px;
  transition: var(--transition);
}

.post-stats .stat:hover {
  background: rgba(99, 102, 241, 0.1);
  color: var(--primary);
}

.post-stats .stat.liked {
  color: var(--primary);
  background: rgba(99, 102, 241, 0.1);
}

.post-stats .stat i {
  font-size: 1.2rem;
}

/* 评论区域 */
.comments-section {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid var(--border);
}

.comment-input-section {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.comment-input >>> .el-textarea__inner {
  background: var(--surface-solid);
  border: 1px solid var(--border);
  border-radius: 20px;
  padding: 14px 18px;
  resize: none;
  transition: var(--transition);
}

.comment-input >>> .el-textarea__inner:focus {
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.2);
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.comment-item {
  background: rgba(0, 0, 0, 0.02);
  padding: 16px;
  border-radius: 16px;
}

.comment-text {
  color: var(--text-primary);
  line-height: 1.5;
  margin: 0;
}

/* 新帖子编辑器 */
.new-post-section {
  background: var(--surface-solid);
  padding: 28px;
  border-radius: 24px;
  box-shadow: var(--shadow-sm);
  margin-top: 28px;
}

.post-editor {
  margin-bottom: 20px;
}

.post-input >>> .el-textarea__inner {
  background: var(--surface-solid);
  border: 1px solid var(--border);
  border-radius: 20px;
  padding: 16px;
  resize: none;
  font-size: 1rem;
  transition: var(--transition);
}

.post-input >>> .el-textarea__inner:focus {
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.2);
}

.new-post-section .post-actions {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  border-top: none;
  padding-top: 0;
  position: relative;
  z-index: 10;
}

/* ===== 响应式 ===== */
@media (max-width: 768px) {
  .main-content {
    padding: 20px;
  }

  .page-title {
    font-size: 2.2rem;
  }

  .page-subtitle {
    font-size: 1rem;
  }

  .controls {
    flex-direction: column;
    align-items: stretch;
  }

  .sort-select {
    width: 100%;
  }

  .trending-topics,
  .all-topics {
    grid-template-columns: 1fr;
    gap: 20px;
  }

  .topic-detail-dialog {
    width: 95% !important;
    margin: 20px auto;
  }

  .topic-stats-detailed {
    flex-direction: column;
    gap: 12px;
  }

  .topic-detail .topic-actions {
    flex-direction: column;
  }

  .post-actions {
    flex-wrap: wrap;
  }

  .comment-input-section {
    flex-direction: column;
  }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .trending-topics {
    grid-template-columns: repeat(2, 1fr);
  }

  .all-topics {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>