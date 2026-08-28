<!-- CommunityView.vue -->
<template>
  <div class="community-container">
    <div class="community-content">
      <!-- 左侧：动态流 -->
      <div class="left-column">
        <!-- 分类标签栏 -->
        <div class="feed-category-tabs">
          <div class="tabs-container">
            <div 
              v-for="category in Object.keys(categoryFilters)" 
              :key="category"
              :class="['tab-item', { active: currentCategory === category }]"
              @click="switchCategory(category)"
            >
              <i :class="getCategoryIcon(category)"></i>
              <span>{{ categoryFilters[category].name }}</span>
              <span class="tab-badge" v-if="getCategoryCount(category) > 0">
                {{ getCategoryCount(category) }}
              </span>
            </div>
          </div>
          
          <!-- 发布动态按钮和刷新按钮 -->
          <div class="action-buttons">
            <el-button 
              type="primary" 
              icon="el-icon-edit" 
              @click="showPostDialog = true"
              class="post-btn"
            >
              发布动态
            </el-button>
            
            <!-- 添加刷新按钮 -->
            <el-button 
              icon="el-icon-refresh" 
              @click="refreshPosts"
              :loading="refreshing"
              class="refresh-btn"
            >
              刷新
            </el-button>
          </div>
        </div>

        <!-- 动态列表 - 根据分类筛选 -->
        <div class="posts-container">
          <!-- 加载状态 -->
          <div v-if="loadingPosts && posts.length === 0" class="loading-state">
            <div class="loading-spinner">
              <i class="el-icon-loading"></i>
              <span>加载动态中...</span>
            </div>
          </div>
          
          <!-- 动态卡片 -->
          <div 
            v-for="post in getFilteredPosts()" 
            :key="post.id" 
            class="post-card"
            :class="[getPostCardClass(post)]"
          >

            <!-- 举报标记 -->
            <div class="report-badge" v-if="post.reported">
              <i class="el-icon-warning"></i>
              <span>{{ getReportStatusText(post.reportStatus) }}</span>
            </div>
            
            <!-- 用户信息 -->
            <div class="post-header">
              <div class="user-info">
                <el-avatar :size="42" :src="getUserAvatar(post.user)" class="user-avatar" @click="showUserInfo(post.user)"></el-avatar>
                <div class="user-details">
                  <div class="username-container">
                      <h4 class="username" @click="showUserInfo(post.user)">{{ post.user.name || '用户' }}</h4>
                      <!-- 用户类型标记 -->
                      <div class="user-type-badge" :class="post.user.type">
                        {{ getUserTypeText(post.user.type) }}
                      </div>
                      <!-- 已关注状态标记 -->
                      <div v-if="post.user.followed" class="followed-badge">
                        已关注
                      </div>
                    </div>
                  <div class="user-tags">
                    <span class="user-tag" v-for="tag in (post.user.tags || [])" :key="tag">{{ tag }}</span>
                  </div>
                  <span class="post-time">{{ formatTime(post.createdAt) }}</span>
                </div>
              </div>
              <el-dropdown trigger="click" class="post-actions">
                <i class="el-icon-more"></i>
                <el-dropdown-menu slot="dropdown">
                  <el-dropdown-item @click.native="followUser(post.user)" v-if="getCurrentUserId() !== post.user.id">
                    关注用户
                  </el-dropdown-item>
                  <!-- 添加删除动态选项，仅对当前用户自己的帖子显示 -->
                  <el-dropdown-item 
                    @click.native="deletePost(post)" 
                    v-if="getCurrentUserId() === post.user.id"
                    class="delete-option"
                  >
                    删除动态
                  </el-dropdown-item>
                  <!-- 修复：添加 .native 修饰符 -->
                  <el-dropdown-item @click.native="reportPost(post)" v-if="getCurrentUserId() !== post.user.id && !post.reported">
                    举报动态
                  </el-dropdown-item>
                  <el-dropdown-item @click.native="hidePost(post)" v-if="getCurrentUserId() !== post.user.id">
                    不感兴趣
                  </el-dropdown-item>
                </el-dropdown-menu>
              </el-dropdown>
            </div>

            <!-- 动态内容 -->
            <div class="post-content">
              <p class="post-text">{{ post.content || '暂无内容' }}</p>
              
              <!-- 根据内容类型显示不同内容 -->
              <!-- 商品分享卡片 -->
              <div v-if="post.sharedProductId || post.type === 'product'" class="shared-product-preview">
                <div class="product-preview-card">
                  <!-- 使用后端返回的商品字段 -->
                  <img :src="post.sharedProductCover || post.productCover || 'https://picsum.photos/200/200'" class="preview-image">
                  <div class="preview-info">
                    <div class="preview-name">{{ post.sharedProductName || post.productName || '商品' }}</div>
                    <div class="preview-price">¥{{ post.sharedProductPrice || post.productPrice || 0 }}</div>
                    <div class="preview-actions">
                      <el-button size="mini" @click.stop="goToProduct(post.sharedProductId || post.productId)">
                        查看详情
                      </el-button>
                      <el-button size="mini" type="success" @click.stop="shareProductToChat({id: post.sharedProductId || post.productId, name: post.sharedProductName || post.productName, price: post.sharedProductPrice || post.productPrice, cover: post.sharedProductCover || post.productCover})">
                        分享到聊天
                      </el-button>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 话题标签 -->
              <div v-if="(post.topics || []).length > 0" class="post-topics">
                <el-tag 
                  v-for="topic in (post.topics || [])" 
                  :key="topic"
                  size="mini"
                  type="info"
                  class="topic-tag"
                  @click="searchTopic(topic)"
                >
                  #{{ topic }}
                </el-tag>
              </div>
              
              <!-- 图片内容 -->
              <div v-if="(post.images || []).length > 0" class="post-images">
                <div 
                  v-for="(image, imgIndex) in (post.images || [])" 
                  :key="imgIndex"
                  :class="['image-item', getImageLayoutClass((post.images || []).length)]"
                >
                  <img :src="image" :alt="'动态图片' + (imgIndex + 1)" @click="previewImage(post.images || [], imgIndex)">
                  <div class="image-overlay" @click="previewImage(post.images || [], imgIndex)">
                    <i class="el-icon-zoom-in"></i>
                  </div>
                </div>
              </div>

              <!-- 歌曲内容 -->
              <div v-if="post.songId" class="shared-song-preview">
                <div class="song-preview-card">
                  <img :src="post.songCover || 'https://picsum.photos/60/60'" class="preview-image">
                  <div class="preview-info">
                    <div class="preview-name">{{ post.songName }}</div>
                    <div class="preview-artist">{{ post.songArtist }}</div>
                    <div class="preview-actions">
                      <el-button size="mini" type="primary" @click.stop="playSong(post)">
                        播放
                      </el-button>
                      <el-button size="mini" type="success" @click.stop="shareSongToChat({id: post.songId, name: post.songName, artist: post.songArtist, cover: post.songCover})">
                        分享到聊天
                      </el-button>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 位置信息 -->
              <div v-if="post.location" class="post-location">
                <i class="el-icon-location"></i>
                <span>{{ post.location }}</span>
              </div>
            </div>

            <!-- 合并后的互动操作栏 -->
            <div class="post-actions-bar">

              
              <!-- 评论 -->
              <div class="action-item" @click="focusComment(post)">
                <svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 12h.01M12 12h.01M16 12h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z"></path>
                </svg>
              </div>
              
              <!-- 喜欢 -->
              <div 
                class="action-item" 
                :class="{ active: post.liked }"
                @click="toggleLike(post)"
              >
                <svg v-if="!post.liked" class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4.318 6.318a4.5 4.5 0 000 6.364L12 20.364l7.682-7.682a4.5 4.5 0 00-6.364-6.364L12 7.636l-1.318-1.318a4.5 4.5 0 00-6.364 0z"></path>
                </svg>
                <svg v-else class="w-5 h-5 text-red-500 fill-red-500" viewBox="0 0 24 24">
                  <path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"></path>
                </svg>
              </div>
              
              <!-- 分享 -->
              <div class="action-item" @click="shareToChat(post)">
                <svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8.684 13.342C8.886 12.938 9 12.482 9 12c0-.482-.114-.938-.316-1.342m0 2.684a3 3 0 110-2.684m0 2.684l6.632 3.316m-6.632-6l6.632-3.316m0 0a3 3 0 105.367-2.684 3 3 0 00-5.367 2.684zm0 9.316a3 3 0 105.368 2.684 3 3 0 00-5.368-2.684z"></path>
                </svg>
              </div>
            </div>

            <!-- 评论区域 -->
            <div class="comments-section" v-if="post.showComments || (post.comments || []).length > 0">
              <!-- 无评论时的提示 -->
              <div v-if="(post.comments || []).length === 0" class="no-comments">
                <p>暂无评论，快来抢沙发吧！</p>
              </div>
              
              <div v-for="comment in (post.comments || []).slice(0, post.showAllComments ? (post.comments || []).length : 2)" :key="comment.id" class="comment-item">
                <el-avatar :size="32" :src="getUserAvatar(comment.user)" class="comment-avatar" @click="showUserInfo(comment.user)"></el-avatar>
                <div class="comment-content">
                  <div class="comment-header">
                    <span class="comment-user" @click="showUserInfo(comment.user)">{{ comment.user.name }}</span>
                    <span class="comment-time">{{ formatTime(comment.createdAt) }}</span>
                    <div class="comment-actions">
                      <div 
                        class="comment-delete" 
                        @click="deleteComment(comment, post)"
                        v-if="comment.canDelete"
                      >
                        <i class="el-icon-delete"></i>
                      </div>
                    </div>
                  </div>
                  <p class="comment-text">{{ comment.content }}</p>
                  <!-- 显示图片评论 -->
                  <div v-if="(comment.images || []).length > 0" class="comment-images">
                    <img 
                      v-for="(image, index) in (comment.images || [])" 
                      :key="index"
                      :src="image" 
                      :alt="'评论图片' + (index + 1)"
                      class="comment-image"
                      @click="previewImage(comment.images || [], index)"
                    >
                  </div>
                  <div class="comment-actions">
                    <span class="reply-btn" @click="replyComment(comment, post)">回复</span>
                  </div>
                  
                  <!-- 回复列表 -->
                  <div v-if="(comment.replies || []).length > 0" class="replies-list">
                    <div v-for="reply in (comment.replies || [])" :key="reply.id" class="reply-item">
                        <el-avatar :size="24" :src="getUserAvatar(reply.user)" class="reply-avatar" @click="showUserInfo(reply.user)"></el-avatar>
                        <div class="reply-content">
                          <span class="reply-user" @click="showUserInfo(reply.user)">{{ reply.user.name }}</span>
                        <span class="reply-text">{{ reply.content }}</span>
                        <span class="reply-time">{{ formatTime(reply.createdAt) }}</span>
                        <span 
                          class="reply-delete" 
                          @click="deleteComment(reply, post)"
                          v-if="reply.canDelete"
                        >
                          <i class="el-icon-delete"></i>
                        </span>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
              
              <!-- 查看更多评论 -->
              <div v-if="(post.comments || []).length > 2 && !post.showAllComments" class="view-more-comments">
                <div class="view-more-btn" @click="post.showAllComments = true">
                  查看全部 {{ (post.comments || []).length }} 条评论
                </div>
              </div>

              <!-- 发表评论 -->
              <div class="add-comment">
                <div class="comment-input-wrapper" :data-post-id="post.id">
                  <div v-if="replyingTo && replyingPost.id === post.id" class="reply-hint">
                    <span>回复 @{{ replyingTo.user.name }}:</span>
                    <span class="cancel-reply" @click="cancelReply">取消回复</span>
                  </div>
                  <input
                    v-model="post.newComment"
                    :placeholder="replyingTo && replyingPost.id === post.id ? '' : '写下你的评论...'"
                    class="comment-input"
                    @keyup.enter="addComment(post)"
                  />
                  <div class="send-btn" @click="addComment(post)">发送</div>
                </div>
              </div>
            </div>
          </div>

          <!-- 空状态提示 -->
          <div v-if="getFilteredPosts().length === 0 && !loadingPosts" class="empty-state">
            <i class="el-icon-search empty-icon"></i>
            <h3>暂无{{ categoryFilters[currentCategory].name }}内容</h3>
            <p>{{ getEmptyStateMessage(currentCategory) }}</p>
            <el-button 
              type="primary" 
              @click="showPostDialog = true"
            >
              发布动态
            </el-button>
          </div>

          <!-- 分页组件 -->
          <div v-if="getFilteredPosts().length > 0" class="pagination-container">
            <div class="pagination">
              <button 
                class="page-btn" 
                :disabled="!hasPrevPage" 
                @click="prevPage"
              >
                上一页
              </button>
              <span class="page-info">
                第 {{ currentPage }} / {{ totalPages }} 页
              </span>
              <button 
                class="page-btn" 
                :disabled="!hasNextPage" 
                @click="nextPage"
              >
                下一页
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧：固定侧边栏内容 -->
      <div class="right-column">
        <!-- 用户信息 -->
        <div class="sidebar-section user-profile">
          <div class="user-profile-header">
            <el-avatar :size="60" :src="getUserAvatar(safeCurrentUser)" class="profile-avatar" @click="goToUserProfile(safeCurrentUser)"></el-avatar>
            <div class="profile-info">
              <h3 class="profile-name" @click="goToUserProfile(safeCurrentUser)">{{ safeCurrentUser.name }}</h3>
              <p class="profile-bio">{{ safeCurrentUser.bio }}</p>
            </div>
          </div>
          <div class="user-stats">
            <div class="stat-item" @click="showMyPosts">
              <span class="stat-value">{{ userPostCount }}</span>
              <span class="stat-label">动态</span>
            </div>
            <div class="stat-item" @click="showMyFollowers">
              <span class="stat-value">{{ followStats.followers }}</span>
              <span class="stat-label">粉丝</span>
            </div>
            <div class="stat-item" @click="showMyFollowing">
              <span class="stat-value">{{ followStats.following }}</span>
              <span class="stat-label">关注</span>
            </div>
          </div>
          
          <!-- 添加关注按钮（如果需要关注当前用户的话） -->
          <div class="user-actions" v-if="!isFollowingCurrentUser && currentUser && currentUser.id !== safeCurrentUser.id">
            <div 
              class="follow-btn" 
              @click="followUser(safeCurrentUser)"
              :class="{ followed: isFollowingCurrentUser }"
            >
              {{ isFollowingCurrentUser ? '已关注' : '关注' }}
            </div>
          </div>
        </div>

        <!-- 快速入口 -->
        <div class="sidebar-section quick-actions">
          <div class="section-header">
            <h3 class="section-title">快速入口</h3>
          </div>
          <div class="action-buttons">
            <div class="action-btn" @click="$router.push('/tickets')">
              <i class="el-icon-tickets"></i>
              演唱会票务
            </div>
            <div class="action-btn" @click="$router.push('/events')">
              <i class="el-icon-video-camera"></i>
              音乐活动
            </div>
            <div class="action-btn" @click="$router.push('/shop')">
              <i class="el-icon-goods"></i>
              音乐商城
            </div>

          </div>
        </div>

        <!-- 推荐关注 -->
        <div class="sidebar-section recommended-users">
          <div class="section-header">
            <h3 class="section-title">推荐关注</h3>
            <div class="more-btn" @click="refreshRecommendations">查看更多</div>
          </div>
          <div class="users-list">
            <div v-for="user in recommendedUsers.slice(0, 3)" :key="user.id" class="user-item">
              <el-avatar :size="40" :src="getUserAvatar(user)" class="user-avatar" @click="goToUserProfile(user)"></el-avatar>
              <div class="user-info">
                <h4 class="user-name" @click="goToUserProfile(user)">{{ user.name }}</h4>
              </div>
              <div 
                class="follow-btn" 
                :class="{ followed: user.followed }"
                @click="followUser(user)"
              >
                {{ user.followed ? '已关注' : '关注' }}
              </div>
            </div>
          </div>
        </div>

        <!-- 音乐活动 -->
        <div class="sidebar-section music-festivals">
          <div class="section-header">
            <h3 class="section-title">音乐活动</h3>
            <div class="section-actions">
              <el-button 
                size="mini" 
                icon="el-icon-refresh" 
                @click="refreshRandomEvents"
                :loading="refreshingEvents"
                class="refresh-btn"
              >
                刷新
              </el-button>
              <div class="more-btn" @click="$router.push('/events')">查看全部</div>
            </div>
          </div>
          
          <!-- 加载状态 -->
          <div v-if="loading.events" class="loading-spinner">
            <i class="el-icon-loading"></i> 加载中...
          </div>
          
          <div v-else class="festivals-list">
            <div 
              v-for="event in (upcomingEvents || [])" 
              :key="event.id"
              class="festival-item"
              @click="viewEventDetail(event)"
            >
              <div class="event-date">
                <span class="month">{{ formatMonth(event.date) }}</span>
                <span class="day">{{ formatDay(event.date) }}</span>
              </div>
              <div class="event-info">
                <h4 class="event-name">{{ event.title || event.name || '未命名活动' }}</h4>
                <p class="event-artist" v-if="event.artist">{{ event.artist }}</p>
                <p class="event-location">{{ event.venue || event.location || '未知地点' }}</p>
                <p class="event-price" v-if="event.isFree">免费活动</p>
                <p class="event-price" v-else>¥{{ event.minPrice || 0 }}起</p>
              </div>
              <div 
                class="ticket-btn"
                @click.stop="viewEventDetail(event)"
              >
                详情
              </div>
            </div>
            
            <!-- 空状态 -->
            <div v-if="!(upcomingEvents && upcomingEvents.length > 0)" class="empty-events">
              <i class="el-icon-date empty-icon"></i>
              <p>暂无即将到来的活动</p>
              <el-button 
                type="primary" 
                size="small" 
                @click="$router.push('/events')"
                style="margin-top: 12px"
              >
                查看全部活动
              </el-button>
            </div>
          </div>
        </div>

        <!-- 热门话题 -->
        <div class="sidebar-section hot-topics">
          <div class="section-header">
            <h3 class="section-title">热门话题</h3>
            <div class="section-actions">
              <el-button 
                size="mini" 
                icon="el-icon-refresh" 
                @click="refreshHotTopics"
                :loading="refreshingTopics"
                class="refresh-btn"
              >
                刷新
              </el-button>
              <div class="more-btn" @click="$router.push('/hot-topics')">更多话题</div>
            </div>
          </div>
          
          <!-- 加载状态 -->
          <div v-if="loading.topics" class="loading-spinner">
            <i class="el-icon-loading"></i> 加载中...
          </div>
          
          <div v-else class="topics-list">
            <div 
              v-for="(topic, index) in hotTopics" 
              :key="topic.id"
              class="topic-item"
              @click="searchTopic(topic.title)"
            >
              <div class="topic-rank" :class="getRankClass(index)">{{ index + 1 }}</div>
              <div class="topic-info">
                <span class="topic-name">#{{ topic.title }}</span>
              </div>
              <i class="el-icon-arrow-right topic-arrow"></i>
            </div>
            
            <!-- 空状态 -->
            <div v-if="!(hotTopics && hotTopics.length > 0)" class="empty-topics">
              <i class="el-icon-chat-line-square empty-icon"></i>
              <p>暂无热门话题</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 发布动态对话框 -->
    <el-dialog 
      title="发布动态" 
      :visible.sync="showPostDialog" 
      width="600px"
      class="post-dialog"
      :before-close="handlePostDialogClose"
    >
      <div class="dialog-content">
        <el-input
          v-model="newPost.content"
          type="textarea"
          :rows="4"
          placeholder="分享你的音乐心情..."
          resize="none"
          class="post-textarea"
          maxlength="500"
          show-word-limit
        ></el-input>
        
        <!-- 商品分享卡片 -->
        <div v-if="sharedProduct" class="shared-product-card">
          <div class="shared-product-header">
            <span>分享的商品</span>
            <i class="el-icon-close remove-btn" @click="removeSharedProduct"></i>
          </div>
          <div class="shared-product-content">
            <img :src="sharedProduct.cover" alt="商品图片" class="product-image">
            <div class="product-info">
              <div class="product-name">{{ sharedProduct.name }}</div>
              <div class="product-price">¥{{ sharedProduct.price }}</div>
            </div>
          </div>
        </div>
        
        <div class="post-options">
          <el-upload
            action="#"
            list-type="picture-card"
            :auto-upload="false"
            :on-change="handleImageChange"
            :file-list="newPost.images"
            :on-remove="handleImageRemove"
            :multiple="true"
          >
            <i class="el-icon-plus"></i>
          </el-upload>
          
          <!-- 添加关联商品按钮 -->
          <div 
            class="option-btn" 
            @click="showProductSelector = true"
            :class="{ disabled: !!sharedProduct }"
          >
            <i class="el-icon-goods"></i>
            {{ sharedProduct ? '已关联商品' : '关联商品' }}
          </div>
          <div class="option-btn" @click="showTopicSelector = true">
            <i class="el-icon-price-tag"></i>
            添加话题
          </div>
          <div class="option-btn" @click="showSongSelector = true" :class="{ disabled: selectedSong }">
            <i class="el-icon-headset"></i>
            {{ selectedSong ? '已关联歌曲' : '关联歌曲' }}
          </div>
        </div>

        <!-- 话题选择器 -->
        <div v-if="showTopicSelector" class="topic-selector">
          <el-input
            v-model="topicSearch"
            placeholder="搜索话题..."
            size="small"
            class="topic-search"
          ></el-input>
          <div class="suggested-topics">
            <div
              v-for="topic in suggestedTopics"
              :key="topic"
              class="suggested-topic"
              @click="addTopic(topic)"
            >
              #{{ topic }}
            </div>
          </div>
        </div>
      </div>
      <span slot="footer" class="dialog-footer">
        <div class="dialog-btn cancel" @click="cancelPost">取消</div>
        <div class="dialog-btn publish" @click="publishPost" :class="{ loading: publishing }">
          {{ publishing ? '发布中...' : '发布' }}
        </div>
      </span>
    </el-dialog>

    <!-- 歌曲选择器对话框 -->
    <el-dialog
      title="选择关联歌曲"
      :visible.sync="showSongSelector"
      width="600px"
      class="song-selector-dialog"
      append-to-body
    >
      <div class="song-selector">
        <el-input
          v-model="songSearch"
          placeholder="搜索歌曲名、歌手..."
          prefix-icon="el-icon-search"
          clearable
          @input="searchSongs"
          class="search-input"
        ></el-input>
        <div v-loading="loadingSongs" class="song-list">
          <div
            v-for="song in songs"
            :key="song.id"
            class="song-item"
            @click="selectSong(song)"
          >
            <img :src="song.coverUrl || 'https://picsum.photos/40/40'" class="song-cover">
            <div class="song-info">
              <div class="song-name">{{ song.songName }}</div>
              <div class="song-artist">{{ song.artist }}</div>
            </div>
            <i class="el-icon-check" v-if="selectedSong?.id === song.id"></i>
          </div>
          <div v-if="songs.length === 0 && !loadingSongs" class="empty-songs">
            <i class="el-icon-headset"></i> 暂无歌曲
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 商品选择器对话框 -->
    <el-dialog
      title="选择关联商品"
      :visible.sync="showProductSelector"
      width="800px"
      class="product-selector-dialog"
      append-to-body
    >
      <div class="product-selector">
        <el-input
          v-model="productSearch"
          placeholder="搜索商品..."
          prefix-icon="el-icon-search"
          class="search-input"
          clearable
          @input="searchProducts"
        ></el-input>
        
        <div v-loading="searchingProducts" class="product-list">
          <div 
            v-for="product in allProducts" 
            :key="product.id"
            class="product-item"
            @click="selectProduct(product)"
          >
            <img :src="product.cover" alt="商品图片" class="product-img">
            <div class="product-details">
              <div class="product-name">{{ product.name }}</div>
              <div class="product-price">¥{{ product.price }}</div>
              <div class="product-sales" v-if="product.sales">已售 {{ product.sales }}</div>
              <div class="product-tags">
                <span v-if="product.isHot" class="hot-tag">热卖</span>
                <span v-if="product.discount && product.discount !== 100" class="discount-tag">{{ product.discount }}折</span>
              </div>
            </div>
          </div>
        </div>

        <div v-if="allProducts.length === 0 && !searchingProducts" class="empty-products">
          <i class="el-icon-search empty-icon"></i>
          <p>暂无相关商品</p>
        </div>
      </div>
    </el-dialog>

    <!-- 收藏选择对话框 -->
    <el-dialog
      title="选择收藏分类"
      :visible.sync="showCollectionDialog"
      width="400px"
      class="collection-dialog"
      append-to-body
    >
      <div class="collection-selector">
        <div class="collection-options">
          <div 
            v-for="option in collectionOptions" 
            :key="option.type"
            class="collection-option"
            @click="selectCollectionType(option.type)"
          >
            <i :class="option.icon"></i>
            <span>{{ option.name }}</span>
          </div>
        </div>
      </div>
    </el-dialog>

    <!-- 举报对话框 -->
    <el-dialog
      title="举报内容"
      :visible.sync="showReportDialog"
      width="500px"
      class="report-dialog"
      :before-close="handleReportDialogClose"
    >
      <div class="dialog-content">
        <!-- 举报对象信息 -->
        <div class="report-target-info" v-if="reportData.targetType === 'post'">
          <div class="target-header">
            <el-avatar :size="32" :src="getReportTargetAvatar()" class="target-avatar"></el-avatar>
            <div class="target-details">
              <div class="target-name">{{ getReportTargetName() }}</div>
              <div class="target-type">{{ getReportTargetTypeText() }}</div>
            </div>
          </div>
          
          <div v-if="getReportTargetContent()" class="target-preview">
            <p class="preview-text">{{ getReportTargetContent() }}</p>
          </div>
        </div>
        
        <!-- 举报原因选择 -->
        <div class="report-reason-section">
          <div class="section-title">举报原因</div>
          <div class="reason-options">
            <div 
              v-for="option in reportData.categoryOptions" 
              :key="option.value"
              :class="['reason-option', { active: reportData.category === option.value }]"
              @click="selectCategory(option.value)"
            >
              {{ option.label }}
            </div>
          </div>
          
          <!-- 自定义原因 -->
          <div v-if="reportData.category === 'other'" class="custom-reason">
            <el-input
              v-model="reportData.customReason"
              type="textarea"
              :rows="3"
              placeholder="请详细描述举报原因..."
              resize="none"
              maxlength="500"
              show-word-limit
            ></el-input>
            <div class="validation-tip" v-if="showValidation && reportData.customReason.length < 5">
              详细理由至少需要5个字
            </div>
          </div>
          
          <!-- 非other类型时，可选填写补充说明 -->
          <div v-if="reportData.category && reportData.category !== 'other'" class="additional-reason">
            <el-input
              v-model="reportData.additionalReason"
              type="textarea"
              :rows="2"
              placeholder="可填写补充说明（选填）..."
              resize="none"
              maxlength="500"
              show-word-limit
            ></el-input>
            <div class="validation-tip" v-if="showValidation && reportData.additionalReason.length > 500">
              补充说明最多500个字
            </div>
          </div>
          
          <!-- 举报检查结果 -->
          <div v-if="reportCheckResult.reported" class="report-status">
            <div v-if="reportCheckResult.userReported" class="already-reported">
              <i class="el-icon-warning-outline"></i>
              <span>您已经举报过此内容</span>
            </div>
            <div v-else class="others-reported">
              <i class="el-icon-info"></i>
              <span>此内容已被其他用户举报（{{ reportCheckResult.reportCount }}次）</span>
            </div>
          </div>
        </div>
        
        <!-- 举报提示 -->
        <div class="report-tips">
          <p>• 举报后，管理员会尽快处理</p>
          <p>• 恶意举报会影响您的信誉</p>
          <p>• 我们会保护举报者的隐私</p>
          <p v-if="reportCheckResult.reportCount > 0">• 此内容已被举报 {{ reportCheckResult.reportCount }} 次</p>
        </div>
      </div>
      
      <span slot="footer" class="dialog-footer">
        <el-button @click="cancelReport" :disabled="reportLoading">取消</el-button>
        <el-button 
          type="primary" 
          @click="submitReport"
          :loading="reportLoading"
          :disabled="!isReportFormValid"
        >
          提交举报
        </el-button>
      </span>
    </el-dialog>
    
    <!-- 话题详情对话框 -->
    <el-dialog
      :title="currentTopic ? '话题：#' + currentTopic.title : '话题详情'"
      :visible.sync="showTopicDialog"
      width="600px"
      class="topic-dialog"
    >
      <div class="topic-dialog-content">
        <div v-if="currentTopic" class="topic-info">
          <h3>#{{ currentTopic.title }}</h3>
          <div class="topic-stats">
            <span>相关动态：{{ Array.isArray(currentTopic.posts) ? currentTopic.posts.length : (currentTopic.posts || 0) }} 条</span>
            <span>浏览量：{{ currentTopic.views || 0 }}</span>
          </div>
          <div class="topic-description">
            <p>此话题的详细信息将在这里显示，包括相关的动态内容、讨论和参与人数等。</p>
            <p>您可以通过此对话框查看话题的完整内容，而不需要跳转到其他页面。</p>
          </div>
        </div>
        <div v-else class="loading-state">
          <i class="el-icon-loading"></i> 加载中...
        </div>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="showTopicDialog = false">关闭</el-button>
        <el-button type="primary" @click="goToTopicDetail(currentTopic)">查看完整详情</el-button>
      </span>
    </el-dialog>

    <!-- 活动详情对话框 -->
    <el-dialog
      :title="selectedEvent?.title"
      :visible.sync="showEventDialog"
      width="900px"
      class="event-dialog"
    >
      <div v-if="selectedEvent" class="event-detail">
        <div class="detail-header">
          <div class="detail-image">
            <img :src="selectedEvent.coverImage || 'https://picsum.photos/400/300?random=' + selectedEvent.id" :alt="selectedEvent.title" class="detail-img">
          </div>
          <div class="detail-info">
            <h2 class="detail-title">{{ selectedEvent.title }}</h2>
            <p class="detail-artist">
              <i class="el-icon-user"></i>
              {{ selectedEvent.artist }}
            </p>
            
            <div class="detail-meta">
              <div class="meta-item">
                <i class="el-icon-time"></i>
                <div>
                  <div class="meta-label">时间</div>
                  <div class="meta-value">{{ formatFullDate(selectedEvent.date) }}</div>
                </div>
              </div>
              <div class="meta-item">
                <i class="el-icon-location"></i>
                <div>
                  <div class="meta-label">地点</div>
                  <div class="meta-value">{{ selectedEvent.venue }}</div>
                  <div class="meta-subvalue">{{ selectedEvent.address }}</div>
                </div>
              </div>
              <div class="meta-item">
                <i class="el-icon-price-tag"></i>
                <div>
                  <div class="meta-label">费用</div>
                  <div class="meta-value" v-if="selectedEvent.isFree">免费入场</div>
                  <div class="meta-value" v-else>¥{{ selectedEvent.minPrice }} - ¥{{ selectedEvent.maxPrice }}</div>
                </div>
              </div>
            </div>

            <div class="detail-actions">
              <el-button 
                :type="selectedEvent.isInterested ? 'primary' : 'default'"
                @click="toggleInterest(selectedEvent)"
                class="interest-btn"
                :loading="selectedEvent.loading"
              >
                <i class="el-icon-star-off"></i>
                {{ selectedEvent.isInterested ? '已关注' : '关注活动' }}
              </el-button>
              <el-button icon="el-icon-share" @click="shareEvent(selectedEvent)">分享</el-button>
              <el-button 
                type="primary" 
                icon="el-icon-tickets"
                @click="goToTickets"
                v-if="selectedEvent.type === 'concert'"
              >
                购买演唱会门票
              </el-button>
            </div>
          </div>
        </div>

        <div class="detail-content">
          <el-tabs v-model="activeTab">
            <el-tab-pane label="活动详情" name="details">
              <div class="tab-content">
                <h3>活动介绍</h3>
                <p class="event-description">{{ selectedEvent.description }}</p>
                
                <h3>注意事项</h3>
                <ul class="notice-list">
                  <li v-for="(notice, index) in selectedEvent.notices" :key="index">{{ notice }}</li>
                </ul>
              </div>
            </el-tab-pane>
          </el-tabs>
        </div>
      </div>
    </el-dialog>
    
    <!-- 用户信息对话框 -->
    <el-dialog
      :title="selectedUser?.name + '的个人信息'"
      :visible.sync="showUserInfoDialog"
      width="400px"
      class="user-info-dialog"
    >
      <div v-if="selectedUser" class="user-info-content">
        <div class="user-info-header">
          <el-avatar :size="80" :src="getUserAvatar(selectedUser)" class="user-avatar-large"></el-avatar>
          <div class="user-basic-info">
            <h3 class="user-name">{{ selectedUser.name }}</h3>
            <div class="user-type-badge" :class="selectedUser.type">
              {{ getUserTypeText(selectedUser.type) }}
            </div>
          </div>
        </div>
        
        <div class="user-stats">
          <div class="stat-item">
            <span class="stat-value">{{ selectedUser.stats?.posts || 0 }}</span>
            <span class="stat-label">动态</span>
          </div>
          <div class="stat-item">
            <span class="stat-value">{{ selectedUser.stats?.followers || 0 }}</span>
            <span class="stat-label">粉丝</span>
          </div>
          <div class="stat-item">
            <span class="stat-value">{{ selectedUser.stats?.following || 0 }}</span>
            <span class="stat-label">关注</span>
          </div>
        </div>
        
        <div class="user-bio" v-if="selectedUser.bio">
          <h4>个人简介</h4>
          <p>{{ selectedUser.bio }}</p>
        </div>
        
        <div class="user-tags" v-if="selectedUser.tags && selectedUser.tags.length > 0">
          <h4>标签</h4>
          <div class="tags-container">
            <span class="user-tag" v-for="tag in selectedUser.tags" :key="tag">{{ tag }}</span>
          </div>
        </div>
        
        <div class="user-actions">
          <el-button 
            type="primary" 
            @click="followUser(selectedUser)"
            v-if="getCurrentUserId() !== selectedUser.id"
          >
            {{ selectedUser.followed ? '已关注' : '关注' }}
          </el-button>
          <el-button @click="goToUserProfile(selectedUser)">
            查看个人主页
          </el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import axios from 'axios';
import { mapState } from 'vuex';

export default {
  name: 'CommunityView',
  data() {
    return {
      currentCategory: 'all',
      categoryFilters: {
        all: { name: '全部', filter: this.filterAll },
        popular: { name: '热门', filter: this.filterPopular },
        recent: { name: '最新', filter: this.filterRecent },
        product: { name: '商品', filter: this.filterProduct }   // 新增
      },
      categoryBadgeCounts: {}, // 记录各分类的徽章显示状态
      showPostDialog: false,
    showProductSelector: false,
      showTopicSelector: false,
      showCollectionDialog: false,
      showReportDialog: false,
      showTopicDialog: false,
      currentTopic: null,
      topicSearch: '',
      productSearch: '',
      publishing: false,
      reportLoading: false,
      refreshing: false,
      loadingPosts: false,
      currentCollectionPost: null,
      collectionOptions: [
        { type: 'product', name: '收藏商品', icon: 'el-icon-goods' },
        { type: 'music', name: '收藏到歌单', icon: 'el-icon-headset' },
        { type: 'post', name: '收藏动态', icon: 'el-icon-document' },
        { type: 'inspiration', name: '收藏灵感', icon: 'el-icon-lightbulb' }
      ],
      newPost: {
        content: '',
        images: [],
        topics: []
      },
      sharedProduct: null,
      
      // 歌曲选择相关
      showSongSelector: false,
      songSearch: '',
      songs: [],                // 搜索结果
      loadingSongs: false,
      selectedSong: null,       // 当前选中的歌曲

      // 商品搜索相关（替换原有本地数据）
      allProducts: [],          // 后端返回的商品列表
      searchingProducts: false, // 搜索中状态

      posts: [],
      allPosts: [],
      currentPage: 1,
      pageSize: 5,
      suggestedTopics: ['今日推荐', '音乐分享', '演出信息', '乐器交流', '创作心得', '音乐教学', '乐队招募', '音乐节'],
      recommendedUsers: [],

      // 活动相关数据
      upcomingEvents: [],
      loading: {
        events: false,
        topics: false
      },
      refreshingEvents: false,
      refreshingTopics: false,
      
      // 话题相关数据
      hotTopics: [],
      
      
      // 举报相关数据
      reportData: {
        targetType: 'post',
        targetId: null,
        category: '',
        additionalReason: '',
        customReason: '',
        categoryOptions: [
          { value: 'spam', label: '垃圾广告' },
          { value: 'violence', label: '暴力内容' },
          { value: 'pornography', label: '色情低俗' },
          { value: 'harassment', label: '骚扰谩骂' },
          { value: 'illegal', label: '违法信息' },
          { value: 'other', label: '其他原因' }
        ]
      },
      // 活动详情相关
      showEventDialog: false,
      selectedEvent: null,
      activeTab: 'details',
      reportCheckResult: {
        reported: false,
        userReported: false,
        reportCount: 0
      },
      currentReportPost: null,
      showValidation: false,
      
      // 关注相关数据
    followStats: {
      followers: 0,
      following: 0
    },
    isFollowingCurrentUser: false,
    followedUserIds: [], // 存储关注的用户ID列表
    
    // 新增：用户动态数量
    userPostCount: 0,
    
    // 回复评论相关
    replyingTo: null,
    replyingPost: null,
    
    // 用户信息对话框
    showUserInfoDialog: false,
    selectedUser: null,
    
    };
  },
  computed: {
    ...mapState(['currentUser']),
    
    totalPages() {
      return Math.ceil(this.allPosts.length / this.pageSize);
    },
    
    hasNextPage() {
      return this.currentPage < this.totalPages;
    },
    
    hasPrevPage() {
      return this.currentPage > 1;
    },
    
    safeCurrentUser() {
      // 优先使用 Vuex 中的 currentUser
      if (this.currentUser && this.currentUser.id) {
        const vuexUser = this.currentUser;
        let avatarUrl = vuexUser.avatarUrl || vuexUser.avatar;
        
        // 如果 Vuex 中没有头像信息，尝试从 localStorage 中获取
        if (!avatarUrl || avatarUrl.trim() === '') {
          try {
            const userStr = localStorage.getItem('user');
            if (userStr) {
              const userData = JSON.parse(userStr);
              if (userData.id === vuexUser.id) {
                avatarUrl = userData.avatarUrl || userData.avatar;
              }
            }
          } catch (error) {
            console.error('从 localStorage 获取头像信息失败:', error);
          }
        }
        
        // 如果还是没有，使用默认头像
        if (!avatarUrl || avatarUrl.trim() === '') {
          avatarUrl = `https://picsum.photos/seed/${vuexUser.id}/200/200`;
        }
        
        return {
          id: vuexUser.id,
          name: vuexUser.name || vuexUser.username || `用户${vuexUser.id}`,
          avatar: avatarUrl,
          avatarUrl: avatarUrl, // 同时设置 avatarUrl 字段，与 Layout 保持一致
          bio: vuexUser.bio || '热爱音乐，喜欢分享',
          stats: {
            posts: this.userPostCount || vuexUser.stats?.posts || 0, // 使用动态获取的数量
            followers: this.followStats.followers || vuexUser.stats?.followers || 0,
            following: this.followStats.following || vuexUser.stats?.following || 0
          }
        };
      }
      
      // 如果 Vuex 中没有用户数据，尝试从 localStorage 中获取
      try {
        const userStr = localStorage.getItem('user');
        if (userStr) {
          const userData = JSON.parse(userStr);
          if (userData.id) {
            const avatarUrl = userData.avatarUrl || userData.avatar || `https://picsum.photos/seed/${userData.id}/200/200`;
            return {
              id: userData.id,
              name: userData.username || userData.name || `用户${userData.id}`,
              avatar: avatarUrl,
              avatarUrl: avatarUrl,
              bio: userData.bio || '热爱音乐，喜欢分享',
              stats: {
                posts: this.userPostCount || 0,
                followers: this.followStats.followers || 0,
                following: this.followStats.following || 0
              }
            };
          }
        }
      } catch (error) {
        console.error('从 localStorage 获取用户信息失败:', error);
      }
      
      // 如果都没有，返回默认用户
      return {
        id: 1,
        name: '音乐爱好者',
        avatar: '',
        bio: '热爱音乐，喜欢分享',
        stats: { 
          posts: this.userPostCount || 0,
          followers: this.followStats.followers || 0,
          following: this.followStats.following || 0
        }
      };
    },
    

    
    isReportFormValid() {
      if (!this.reportData.category) {
        return false;
      }
      
      if (this.reportData.category === 'other') {
        return this.reportData.customReason.trim().length >= 5;
      } else {
        if (this.reportData.additionalReason) {
          return this.reportData.additionalReason.length <= 500;
        }
        return true;
      }
    }
  },
  created() {
    this.refreshUserInfo();
    
    if (this.$route.query.shareProduct && this.$route.query.productId) {
      const productId = parseInt(this.$route.query.productId);
      const product = this.allProducts.find(p => p.id === productId);
      if (product) {
        this.showPostDialog = true;
        this.sharedProduct = { ...product };
        this.newPost.content = `分享这个${product.name}，真的很不错！`;
      }
    }
    
    this.cleanupCorruptedData();
    
    // 立即获取帖子数据
    this.fetchPosts();
    
    // 获取用户动态数量
    this.fetchUserPostCount();
    
    // 检查网络状态和同步未提交的举报
    this.checkNetworkAndSyncReports();
    
    // 获取关注统计和推荐用户
    this.fetchFollowStats();
    this.fetchRecommendedUsers();
    this.fetchFollowedUserIds(); // 获取关注的用户ID列表
    
    // 加载即将到来的活动
    this.loadUpcomingEvents();
    
    // 加载热门话题
    this.loadHotTopics();
    

  },
  mounted() {
    this.$watch('$route', () => {
      this.refreshUserInfo();
    });
    
    if (this.$EventBus) {
      this.$EventBus.$on('userInfoUpdated', () => {
        this.refreshUserInfo();
      });
      
      this.$EventBus.$on('loginSuccess', () => {
        this.refreshUserInfo();
      });
      
      this.$EventBus.$on('userFollowUpdated', () => {
        this.refreshUserInfo();
      });
      
      // 监听动态发布和删除事件
      this.$EventBus.$on('postPublished', () => {
        this.fetchPosts();
        this.fetchUserPostCount();
      });
      
      this.$EventBus.$on('postDeleted', () => {
        this.fetchPosts();
        this.fetchUserPostCount();
      });
    }
  },

  beforeDestroy() {
    if (this.$EventBus) {
      this.$EventBus.$off('userInfoUpdated');
      this.$EventBus.$off('loginSuccess');
      this.$EventBus.$off('userFollowUpdated');
      this.$EventBus.$off('postPublished');
      this.$EventBus.$off('postDeleted');
    }
  },
  methods: {
    // 刷新帖子列表
    refreshPosts() {
      this.refreshing = true;
      this.fetchPosts();
      this.loadUpcomingEvents(); // 同时刷新活动数据
      
      // 延迟停止加载状态
      setTimeout(() => {
        this.refreshing = false;
        this.$message.success('已刷新动态和活动');
      }, 1000);
    },
    
    // 获取关注统计
    async fetchFollowStats() {
      try {
        const currentUserId = this.getCurrentUserId() || 1;
      
      const res = await axios.get('/api/follow/stats', {
        params: { userId: currentUserId }
      });
      
      if (res.data.success) {
        this.followStats = {
          followers: res.data.followerUserCount || 0,
          following: res.data.followingUserCount || 0
        };
      }
      } catch (error) {
        console.error('加载统计信息失败:', error);
      }
    },
    
    // 新增：获取用户动态数量
    fetchUserPostCount() {
      const userId = this.getCurrentUserId();
      
      if (!userId) {
        this.userPostCount = 0;
        return;
      }
      
      axios.get(`/api/posts/user/${userId}/count`, {
        headers: { 'userid': userId.toString() }
      })
        .then(response => {
          if (response.data) {
            this.userPostCount = response.data.count || 
                               response.data.totalPosts || 
                               response.data.postCount || 
                               response.data.posts || 
                               0;
          } else {
            this.userPostCount = 0;
          }
        })
        .catch(() => {
          this.userPostCount = 0;
        });
    },
    
    // 加载即将到来的活动
    async loadUpcomingEvents() {
      this.loading.events = true;
      try {
        const response = await axios.get('/api/event/upcoming');
        
        if (response.data && response.data.success) {
          this.upcomingEvents = (response.data.events || []).map(event => ({
            ...event,
            id: event.id || Math.random().toString(36).substr(2, 9),
            isInterested: false,
            loading: false,
            interestedCount: event.interestedCount || 0,
            commentCount: event.commentCount || 0,
            comments: event.comments || [],
            notices: event.notices || [],
            isFree: event.isFree || false,
            minPrice: event.minPrice || 0,
            maxPrice: event.maxPrice || 0,
            title: event.title || event.name || '未命名活动',
            venue: event.venue || event.location || '未知地点',
            artist: event.artist || '未知艺人',
            date: event.date || new Date().toISOString()
          })).slice(0, 3);
        } else {
          // 即使API失败，也添加一些模拟数据以便测试显示
          this.upcomingEvents = this.generateRandomEvents();
        }
      } catch (error) {
        console.error('加载即将开始活动失败:', error);
        // 网络错误时使用模拟数据
        this.upcomingEvents = this.generateRandomEvents();
      } finally {
        this.loading.events = false;
      }
    },
    
    // 随机刷新活动
    async refreshRandomEvents() {
      this.refreshingEvents = true;
      try {
        const response = await axios.get('/api/event/random', {
          params: {
            count: 3, // 只获取3个活动
            type: 'music' // 音乐类型活动
          }
        });
        
        if (response.data && response.data.success) {
          this.upcomingEvents = (response.data.events || []).map(event => ({
            ...event,
            id: event.id || Math.random().toString(36).substr(2, 9),
            isInterested: false,
            loading: false,
            interestedCount: event.interestedCount || 0,
            commentCount: event.commentCount || 0,
            comments: event.comments || [],
            notices: event.notices || [],
            isFree: event.isFree || false,
            minPrice: event.minPrice || 0,
            maxPrice: event.maxPrice || 0,
            title: event.title || event.name || '未命名活动',
            venue: event.venue || event.location || '未知地点',
            artist: event.artist || '未知艺人',
            date: event.date || new Date().toISOString()
          }));
        } else {
          // 即使API失败，也添加一些模拟数据以便测试显示
          this.upcomingEvents = this.generateRandomEvents();
        }
      } catch (error) {
        console.error('随机刷新活动失败:', error);
        // 网络错误时使用模拟数据
        this.upcomingEvents = this.generateRandomEvents();
      } finally {
        this.refreshingEvents = false;
      }
    },
    
    // 生成随机活动数据
    generateRandomEvents() {
      const eventTitles = [
        '春季电子音乐节',
        '民谣诗人演唱会',
        '爵士音乐工作坊',
        '摇滚乐队现场',
        '古典音乐之夜',
        '嘻哈音乐派对',
        '民族音乐展示',
        '音乐制作讲座',
        'DJ混音表演',
        ' acoustics音乐会'
      ];
      
      const artists = [
        'Martin Garrix, Armin van Buuren',
        '李志、周云蓬',
        'Jazz Masters Quartet',
        'The Rolling Stones Tribute Band',
        '北京交响乐团',
        'Eminem Tribute Artist',
        '蒙古族传统乐队',
        'Grammy Award Winner Producer',
        'DJ Tiesto Tribute',
        'Taylor Swift Tribute Artist'
      ];
      
      const venues = [
        '阳光音乐公园',
        '工人体育馆',
        'JZ Club',
        'MAO Livehouse',
        '国家大剧院',
        '糖果TANGO',
        '民族文化宫大剧院',
        '中央音乐学院音乐厅',
        '三里屯SOHO',
        '798艺术区'
      ];
      
      const events = [];
      // 随机选择3个不同的活动
      const usedIndices = new Set();
      
      while (events.length < 3) {
        const randomIndex = Math.floor(Math.random() * eventTitles.length);
        if (!usedIndices.has(randomIndex)) {
          usedIndices.add(randomIndex);
          const isFree = Math.random() > 0.7; // 30%的概率是免费活动
          events.push({
            id: Math.random().toString(36).substr(2, 9),
            title: eventTitles[randomIndex],
            artist: artists[randomIndex],
            venue: venues[randomIndex],
            date: new Date(Date.now() + Math.random() * 30 * 24 * 60 * 60 * 1000).toISOString(),
            isFree: isFree,
            minPrice: isFree ? 0 : Math.floor(Math.random() * 300) + 50,
            maxPrice: isFree ? 0 : Math.floor(Math.random() * 500) + 300,
            coverImage: `https://picsum.photos/400/300?random=${Math.floor(Math.random() * 1000)}`,
            isInterested: false,
            loading: false,
            interestedCount: Math.floor(Math.random() * 1000),
            commentCount: Math.floor(Math.random() * 200)
          });
        }
      }
      
      return events;
    },

    
    // 加载热门话题
    async loadHotTopics() {
      this.loading.topics = true;
      try {
        const response = await axios.get('/api/topic/hot');
        if (response.data.success && response.data.topics) {
          // 只显示前3个热门话题
          this.hotTopics = response.data.topics.slice(0, 3).map(topic => {
            return {
              id: topic.id,
              title: topic.title || topic.name,
              followed: false,
              loading: false
            };
          });
        } else {
          // 接口返回失败，使用模拟数据（保持界面可用）
          this.hotTopics = [
            { id: 1, title: '今日推荐歌单' },
            { id: 2, title: '摇滚乐迷聚集地' },
            { id: 3, title: '2026年度音乐盘点' }
          ];
        }
      } catch (error) {
        console.error('加载热门话题失败:', error);
        // 网络错误时使用模拟数据
        this.hotTopics = [
          { id: 1, title: '今日推荐歌单' },
          { id: 2, title: '摇滚乐迷聚集地' },
          { id: 3, title: '2026年度音乐盘点' }
        ];
      } finally {
        this.loading.topics = false;
      }
    },

    // 获取话题相关的帖子总数
    async fetchTopicPostCount(topicTitle) {
      try {
        // 假设后端支持按话题搜索，调用帖子搜索接口获取总数
        const response = await axios.get('/api/posts/search', {
          params: {
            keyword: topicTitle,  // 按话题名称搜索
            page: 0,
            size: 1  // 只获取总数，不返回具体帖子
          }
        });
        // 根据后端实际返回格式获取总数（常见字段：totalElements、total、data.totalElements）
        if (response.data && response.data.totalElements !== undefined) {
          return response.data.totalElements;
        } else if (response.data && response.data.total) {
          return response.data.total;
        } else if (response.data && response.data.data && response.data.data.totalElements) {
          return response.data.data.totalElements;
        }
        return 0;
      } catch (error) {
        console.error('获取话题帖子数失败:', error);
        return 0; // 失败返回0
      }
    },

    // 随机刷新热门话题
    async refreshHotTopics() {
      this.refreshingTopics = true;
      try {
        const response = await axios.get('/api/topic/random', {
          params: {
            count: 3 // 只获取3个话题
          }
        });
        if (response.data.success && response.data.topics) {
          this.hotTopics = response.data.topics.map(topic => ({
            id: topic.id,
            title: topic.title || topic.name,
            followed: false,
            loading: false
          }));
        } else {
          // 接口失败时使用新的模拟数据
          const topicOptions = [
            '今日推荐歌单',
            '摇滚乐迷聚集地',
            '2026年度音乐盘点',
            '独立音乐新发现',
            '古典音乐欣赏',
            '电子音乐派对',
            '民谣歌曲分享',
            '音乐制作技巧',
            '乐器学习交流',
            '演唱会攻略'
          ];
          
          // 随机选择3个不同的话题
          const shuffled = topicOptions.sort(() => 0.5 - Math.random());
          this.hotTopics = shuffled.slice(0, 3).map((title, index) => ({
            id: Date.now() + index,
            title: title,
            followed: false,
            loading: false
          }));
        }
      } catch (error) {
        console.error('随机刷新热门话题失败:', error);
        // 网络错误时使用新的模拟数据
        const topicOptions = [
          '今日推荐歌单',
          '摇滚乐迷聚集地',
          '2026年度音乐盘点',
          '独立音乐新发现',
          '古典音乐欣赏',
          '电子音乐派对',
          '民谣歌曲分享',
          '音乐制作技巧',
          '乐器学习交流',
          '演唱会攻略'
        ];
        
        const shuffled = topicOptions.sort(() => 0.5 - Math.random());
        this.hotTopics = shuffled.slice(0, 3).map((title, index) => ({
          id: Date.now() + index,
          title: title,
          followed: false,
          loading: false
        }));
      } finally {
        this.refreshingTopics = false;
      }
    },
    
    // 获取排名样式类
    getRankClass(index) {
      if (index === 0) return 'rank-1';
      if (index === 1) return 'rank-2';
      if (index === 2) return 'rank-3';
      return '';
    },

    

    

    
    // 查看活动详情
    async viewEventDetail(event) {
      this.selectedEvent = null;
      
      try {
        // 加载活动详情
        const response = await this.$axios.get('/api/event/detail', {
          params: {
            eventId: event.id
          }
        });
        
        if (response.data.success) {
          this.selectedEvent = {
            ...response.data.event,
            isInterested: false,
            loading: false,
            comments: response.data.event.comments || []
          };
          
          // 检查关注状态
          const currentUserId = this.getCurrentUserId() || 1;
          const checkResponse = await this.$axios.get('/api/follow/event/check', {
            params: {
              userId: currentUserId,
              eventId: event.id
            }
          });
          
          if (checkResponse.data.success) {
            this.selectedEvent.isInterested = checkResponse.data.isFollowing;
          }
          
          this.showEventDialog = true;
        } else {
          this.$message.error('加载活动详情失败');
        }
      } catch (error) {
        console.error('加载活动详情失败:', error);
        this.$message.error('加载活动详情失败');
      }
    },
    
    // 格式化月份
    formatMonth(dateStr) {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      return `${date.getMonth() + 1}月`;
    },
    
    // 格式化日期
    formatDay(dateStr) {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      return `${date.getDate()}`;
    },
    
    // 格式化完整日期
    formatFullDate(dateStr) {
      if (!dateStr) return '';
      const date = new Date(dateStr);
      const options = { 
        year: 'numeric', 
        month: 'long', 
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
      };
      return date.toLocaleDateString('zh-CN', options);
    },
    
    // 关注/取消关注活动
    async toggleInterest(event) {
      if (event.loading) return; // 防重复点击
      
      event.loading = true;
      try {
        const currentUserId = this.getCurrentUserId() || 1;
        if (event.isInterested) {
          // 取消关注
          const response = await this.$axios.post('/api/follow/event/unfollow', null, {
            params: {
              userId: currentUserId,
              eventId: event.id
            }
          });
          
          if (response.data.success) {
            event.isInterested = false;
            event.interestedCount = Math.max(0, event.interestedCount - 1);
            this.$message.success('已取消关注');
          } else {
            this.$message.error(response.data.message || '取消关注失败');
          }
        } else {
          // 关注
          const response = await this.$axios.post('/api/follow/event/follow', null, {
            params: {
              userId: currentUserId,
              eventId: event.id
            }
          });
          
          if (response.data.success) {
            event.isInterested = true;
            event.interestedCount = (event.interestedCount || 0) + 1;
            this.$message.success('已关注活动');
          } else {
            this.$message.error(response.data.message || '关注失败');
          }
        }
      } catch (error) {
        console.error('操作失败:', error);
        this.$message.error('网络错误，请稍后重试');
      } finally {
        event.loading = false;
      }
    },
    
    // 分享活动
    // 检查登录状态
    checkLogin(action = '') {
      if (!this.getCurrentUserId()) {
        this.$confirm(`请先登录${action ? '才能' + action : ''}`, '提示', {
          confirmButtonText: '去登录',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          this.$router.push('/login');
        }).catch(() => {
          // 取消
        });
        return false;
      }
      return true;
    },
    
    async shareEvent(event) {
      if (!this.checkLogin('分享活动')) {
        return;
      }
      
      try {
        // 使用新的统一分享API
        const response = await axios.post('/api/share', {
          resourceId: event.id,
          resourceType: 'event',
          shareTitle: event.title,
          shareContent: event.artist,
          shareImage: event.coverImage
        }, {
          headers: {
            'userid': this.getCurrentUserId().toString(),
            'Content-Type': 'application/json'
          }
        });
        
        if (response.data.success) {
          const shareUrl = `${window.location.origin}/event/${event.id}`;
          const shareText = `我在SoundScape上发现了一个有趣的活动: ${event.title}，快来看看吧！${shareUrl}`;
          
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
              shareType: 'event',
              shareId: event.id,
              shareTitle: event.title,
              shareContent: event.artist,
              shareImage: event.coverImage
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
        document.execCommand('copy');
      } catch (err) {
        console.error('Fallback: Oops, unable to copy', err);
      }
      
      document.body.removeChild(textArea);
    },
    
    // 跳转到票务页面
    goToTickets() {
      this.$router.push('/tickets');
    },
    
    // 发表活动评论

    

    
    // 关注用户方法
    followUser(user) {
      const currentUserId = this.getCurrentUserId();
      if (!currentUserId) {
        this.$message.warning('请先登录');
        return;
      }
      
      if (currentUserId === user.id) {
        this.$message.warning('不能关注自己');
        return;
      }
      
      const followerId = currentUserId;
      const followingId = user.id;
      
      // 如果已经关注，则取消关注
      if (user.followed) {
        this.unfollowUser(followerId, followingId, user);
      } else {
        this.doFollowUser(followerId, followingId, user);
      }
    },
    
    // 执行关注操作
    doFollowUser(followerId, followingId, user) {
      // 立即更新本地状态，提供即时反馈
      user.followed = true;
      this.$message.success('关注成功');
      
      // 更新推荐用户的关注状态
      this.updateRecommendedUserFollowStatus(followingId, true);
      
      // 保存关注状态到本地存储
      this.saveFollowStatusToLocalStorage(followingId, true);
      
      // 手动添加到关注用户ID列表，确保关注标签页立即更新
      const followingIdNum = Number(followingId);
      if (!this.followedUserIds.includes(followingIdNum)) {
        this.followedUserIds.push(followingIdNum);
      }
      
      // 触发重新渲染
      this.$forceUpdate();
      
      // 异步调用API
      axios.post('/api/follow/follow', null, {
        params: {
          followerId: followerId,
          followingId: followingId
        },
        headers: { 'userid': followerId.toString() }
      })
      .then(response => {
        if (response.data && response.data.success) {
          // 更新关注统计
          this.fetchFollowStats();
          
          // 更新关注的用户ID列表
          this.fetchFollowedUserIds();
          
          // 触发事件通知其他组件
          if (this.$EventBus) {
            this.$EventBus.$emit('userFollowUpdated');
          }
        } else {
          this.$message.error(response.data.message || '关注失败');
          // 回滚本地状态
          user.followed = false;
          this.saveFollowStatusToLocalStorage(followingId, false);
          const index = this.followedUserIds.indexOf(followingIdNum);
          if (index > -1) {
            this.followedUserIds.splice(index, 1);
          }
          this.$forceUpdate();
        }
      })
      .catch(error => {
        console.error('关注失败:', error);
        this.$message.warning('网络错误，请重试');
        // 回滚本地状态
        user.followed = false;
        this.saveFollowStatusToLocalStorage(followingId, false);
        const index = this.followedUserIds.indexOf(followingIdNum);
        if (index > -1) {
          this.followedUserIds.splice(index, 1);
        }
        this.$forceUpdate();
      });
    },

    
    // 保存关注状态到本地存储
    saveFollowStatusToLocalStorage(userId, isFollowing) {
      try {
        let followedUsers = [];
        const followedUsersStr = localStorage.getItem('followedUsers');
        if (followedUsersStr) {
          try {
            followedUsers = JSON.parse(followedUsersStr);
          } catch (parseError) {
            console.error('解析本地存储的关注用户数据失败:', parseError);
            followedUsers = [];
          }
        }
        
        // 确保userId是数字类型
        const userIdNum = Number(userId);
        
        if (isFollowing) {
          // 添加关注用户
          if (!followedUsers.some(user => Number(user.id) === userIdNum)) {
            followedUsers.push({ id: userIdNum });
          }
        } else {
          // 移除关注用户
          followedUsers = followedUsers.filter(user => Number(user.id) !== userIdNum);
        }
        
        localStorage.setItem('followedUsers', JSON.stringify(followedUsers));
      } catch (error) {
        console.error('保存关注状态到本地存储失败:', error);
      }
    },

    
    // 执行取消关注操作
    unfollowUser(followerId, followingId, user) {
      // 立即更新本地状态，提供即时反馈
      user.followed = false;
      this.$message.info('已取消关注');
      
      // 更新推荐用户的关注状态
      this.updateRecommendedUserFollowStatus(followingId, false);
      
      // 保存关注状态到本地存储
      this.saveFollowStatusToLocalStorage(followingId, false);
      
      // 手动从关注用户ID列表中移除，确保关注标签页立即更新
      const followingIdNum = Number(followingId);
      const index = this.followedUserIds.indexOf(followingIdNum);
      if (index > -1) {
        this.followedUserIds.splice(index, 1);
      }
      
      // 触发重新渲染
      this.$forceUpdate();
      
      // 异步调用API
      axios.post('/api/follow/unfollow', null, {
        params: {
          followerId: followerId,
          followingId: followingId
        },
        headers: { 'userid': followerId.toString() }
      })
        .then(response => {
          if (response.data && response.data.success) {
            // 更新关注统计
            this.fetchFollowStats();
            
            // 更新关注的用户ID列表
            this.fetchFollowedUserIds();
            
            // 触发事件通知其他组件
            if (this.$EventBus) {
              this.$EventBus.$emit('userFollowUpdated');
            }
          } else {
            this.$message.error(response.data.message || '取消关注失败');
            // 回滚本地状态
            user.followed = true;
            this.saveFollowStatusToLocalStorage(followingId, true);
            if (!this.followedUserIds.includes(followingIdNum)) {
              this.followedUserIds.push(followingIdNum);
            }
            this.$forceUpdate();
          }
        })
        .catch(error => {
          console.error('取消关注失败:', error);
          this.$message.warning('网络错误，请重试');
          // 回滚本地状态
          user.followed = true;
          this.saveFollowStatusToLocalStorage(followingId, true);
          if (!this.followedUserIds.includes(followingIdNum)) {
            this.followedUserIds.push(followingIdNum);
          }
          this.$forceUpdate();
        });
    },

    
    // 更新推荐用户的关注状态
    updateRecommendedUserFollowStatus(userId, isFollowed) {
      const recommendedUser = this.recommendedUsers.find(u => u.id === userId);
      if (recommendedUser) {
        recommendedUser.followed = isFollowed;
      }
    },
    
    // 获取推荐关注列表
    async fetchRecommendedUsers() {
      const currentUserId = this.getCurrentUserId();
      if (!currentUserId) {
        console.log('未登录，无法获取推荐用户');
        return;
      }

      try {
        console.log('开始获取推荐用户，当前用户ID:', currentUserId);
        
        let users = [];
        let attempts = 0;
        const maxAttempts = 5;
        
        // 尝试获取推荐用户，最多尝试maxAttempts次
        while (attempts < maxAttempts && users.length === 0) {
          attempts++;
          // 固定使用第一页，确保能获取到用户
          const page = 1;
          
          try {
            console.log(`第${attempts}次尝试获取推荐用户，页码:`, page);
            const response = await axios.get('/api/users/discover', {
              params: {
                excludeUserId: currentUserId, // 排除当前用户自己
                page: page,
                size: 20 // 增加每页数量，确保能获取到足够的用户
              }
            });

            console.log('获取推荐用户响应:', response.data);
            
            // 根据后端实际返回结构解析用户列表
            if (response.data && response.data.content) {
              users = response.data.content;
            } else if (response.data && response.data.data && response.data.data.content) {
              users = response.data.data.content;
            } else if (Array.isArray(response.data)) {
              users = response.data;
            }
            
            console.log('解析到的用户数量:', users.length);
          } catch (innerError) {
            console.warn(`第${attempts}次获取推荐用户失败:`, innerError);
            // 继续尝试下一次
          }
        }

        if (users.length > 0) {
          console.log('获取到推荐用户，数量:', users.length);
          // 过滤掉无效用户（确保用户有id和name）
          const validUsers = users.filter(user => {
            const isValid = user && user.id && (user.name || user.username);
            if (!isValid) {
              console.log('过滤掉无效用户:', user);
            }
            return isValid;
          });
          
          console.log('过滤后有效用户数量:', validUsers.length);
          
          if (validUsers.length > 0) {
            // 随机打乱，增加多样性
            const shuffledUsers = [...validUsers].sort(() => Math.random() - 0.5);
            const recommendedUsers = shuffledUsers.slice(0, 3).map(user => ({
              id: user.id,
              name: user.username || user.name,
              avatar: user.avatarUrl || user.avatar,
              fans: '0 粉丝', // 粉丝数暂无法获取，可后续优化
              followed: false
            }));
            
            console.log('最终推荐用户:', recommendedUsers);
            this.recommendedUsers = recommendedUsers;
            // 保存到缓存，用于请求失败时使用
            localStorage.setItem('cachedRecommendedUsers', JSON.stringify(recommendedUsers));
            // 批量检查关注状态（原有方法）
            this.batchCheckFollowingStatus();
          } else {
            console.log('无有效用户，尝试使用缓存');
            // 无有效用户时尝试使用缓存
            this.useCachedRecommendedUsers();
          }
        } else {
          console.log('无推荐用户数据，尝试使用缓存');
          // 无数据时尝试使用缓存
          this.useCachedRecommendedUsers();
        }
      } catch (error) {
        console.error('获取推荐用户失败:', error);
        // 失败时尝试使用缓存
        this.useCachedRecommendedUsers();
      }
    },
    
    // 使用缓存的推荐用户
    useCachedRecommendedUsers() {
      try {
        const cachedUsers = localStorage.getItem('cachedRecommendedUsers');
        if (cachedUsers) {
          this.recommendedUsers = JSON.parse(cachedUsers);
          console.log('使用缓存的推荐用户');
        } else {
          // 无缓存时清空推荐用户列表
          this.recommendedUsers = [];
          console.log('无缓存推荐用户');
        }
      } catch (error) {
        console.error('使用缓存推荐用户失败:', error);
        // 缓存使用失败时清空推荐用户列表
        this.recommendedUsers = [];
      }
    },
    
    // 批量检查关注状态（推荐用户）
    batchCheckFollowingStatus() {
      const currentUserId = this.getCurrentUserId();
      if (!currentUserId || this.recommendedUsers.length === 0) return;
      
      this.recommendedUsers.forEach(user => {
        this.checkSingleFollowingStatus(currentUserId, user.id, user);
      });
    },
    
    // 检查单个用户的关注状态
    checkSingleFollowingStatus(followerId, followingId, user) {
      axios.get('/api/follow/check', {
        params: {
          followerId: followerId,
          followingId: followingId
        },
        headers: { 'userid': followerId.toString() }
      })
        .then(response => {
          if (response.data && response.data.success) {
            user.followed = response.data.isFollowing;
          }
        })
        .catch(error => {
          console.error('检查关注状态失败:', error);
        });
    },
    
    // 数字格式化
    formatNumber(num) {
      if (num >= 10000) {
        return (num / 10000).toFixed(1) + '万';
      }
      return num.toString();
    },
    
    // 加载默认推荐用户
    loadDefaultRecommendedUsers() {
      // 清空推荐用户列表，不再使用模拟数据
      this.recommendedUsers = [];
    },
    
    // 删除帖子方法
    deletePost(post) {
      this.$confirm('确定要删除这条动态吗？删除后无法恢复', '确认删除', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const userId = this.getCurrentUserId();
        
        if (!userId || userId <= 0) {
          this.$message.warning('请先登录');
          return;
        }
        
        const headers = { 
          'userid': userId.toString(),
          'Content-Type': 'application/json'
        };
        
        axios.delete(`/api/posts/${post.id}`, { 
          headers,
          timeout: 10000
        })
          .then(response => {
            if (response.data && response.data.success) {
              this.$message.success('动态删除成功');
              this.allPosts = this.allPosts.filter(p => p.id !== post.id);
              this.updatePostsPage();
              this.fetchUserPostCount(); // 更新用户动态数量
              
              // 触发事件通知其他组件
              if (this.$EventBus) {
                this.$EventBus.$emit('postDeleted');
              }
            } else {
              this.$message.error(response.data?.message || '删除失败');
            }
          })
          .catch(error => {
            console.error('删除动态失败:', error);
            
            if (error.response) {
              const status = error.response.status;
              const data = error.response.data;
              
              if (status === 400) {
                this.$message.warning(data.message || '请求参数错误');
              } else if (status === 401) {
                this.$message.warning(data.message || '用户未登录或会话已过期');
                this.$router.push('/login');
              } else if (status === 403) {
                this.$message.warning('没有权限删除此动态');
              } else if (status === 404) {
                this.$message.warning('动态不存在');
              } else if (status === 500) {
                this.$message.warning('服务器错误，请稍后重试');
              } else {
                this.$message.warning(`删除失败 (${status})`);
              }
            } else if (error.request) {
              this.$message.warning('网络错误，请检查服务器连接');
            } else {
              this.$message.warning('请求配置错误: ' + error.message);
            }
          });
      }).catch(() => {
        this.$message.info('已取消删除');
      });
    },

    
    refreshUserInfo() {
      this.$forceUpdate();
      this.fetchUserPostCount(); // 刷新用户动态数量
      this.fetchFollowStats(); // 刷新关注统计
    },
    
    getUserFromStorage() {
      try {
        const userStr = localStorage.getItem('user');
        if (!userStr) return null;
        
        let userData;
        try {
          userData = JSON.parse(userStr);
        } catch (e) {
          console.warn('JSON解析失败，使用默认用户');
          userData = { username: '音乐爱好者' };
        }
        
        const userId = userData.id || this.extractUserId(userStr) || 1;
        return {
          id: userId,
          name: userData.username || userData.name || `用户${userId}`,
          avatar: userData.avatarUrl || userData.avatar || '',
          bio: userData.bio || '热爱音乐，喜欢分享',
          stats: userData.stats || { posts: 0, followers: 0, following: 0 }
        };
      } catch (error) {
        console.error('获取用户信息失败:', error);
        return null;
      }
    },
    
    extractUserId(userStr) {
      if (!userStr) return null;
      
      try {
        const userObj = JSON.parse(userStr);
        if (userObj && userObj.id) {
          return parseInt(userObj.id, 10);
        }
      } catch (e) {
        const numMatch = userStr.match(/\d+/);
        if (numMatch) {
          return parseInt(numMatch[0], 10);
        }
      }
      return null;
    },

    filterAll(posts) {
      return posts;
    },
    
    filterFollowing(posts) {
      // 确保使用数字类型进行比较，避免类型不匹配问题
      return posts.filter(post => {
        if (!post || !post.user || !post.user.id) {
          return false;
        }
        
        const postUserId = Number(post.user.id);
        return this.followedUserIds.includes(postUserId);
      });
    },

    

    
    filterPopular(posts) {
      // 以后台设置的热度值(hotScore)作为主要热度指标，并按热度值降序排序
      return [...posts]
        .filter(post => post.hotScore > 0 || post.stats?.views > 0)
        .sort((a, b) => (b.hotScore || b.stats?.views || 0) - (a.hotScore || a.stats?.views || 0));
    },
    
    filterRecent(posts) {
      return [...posts].sort((a, b) => b.createdAt - a.createdAt);
    },
    
    filterProduct(posts) {
      console.log('filterProduct called with posts:', posts);
      // 根据后端返回的 type 字段过滤
      // 如果后端返回的数据中还没有 type 字段，可以先用 post.sharedProductId 临时判断
      const filtered = posts.filter(post => {
        const isProduct = post.type === 'product';
        const hasSharedProduct = !!post.sharedProductId;
        console.log('Post:', post.id, 'type:', post.type, 'isProduct:', isProduct, 'hasSharedProduct:', hasSharedProduct);
        return isProduct || hasSharedProduct;
      });
      console.log('filterProduct returned:', filtered.length, 'posts');
      return filtered;
    },
    
    getUserTypeText(type) {
      const typeMap = {
        'user': '普通用户',
        'musician': '音乐人',
        'business': '商家',
        'merchant': '商家',
        'official_merchant': '官方商家',
        'admin': '管理员'
      };
      return typeMap[type] || '普通用户';
    },
    
    updatePostsPage() {
      const start = (this.currentPage - 1) * this.pageSize;
      const end = start + this.pageSize;
      this.posts = this.allPosts.slice(start, end);
    },
    
    nextPage() {
      if (this.currentPage < this.totalPages) {
        this.currentPage++;
        this.updatePostsPage();
      }
    },
    
    prevPage() {
      if (this.currentPage > 1) {
        this.currentPage--;
        this.updatePostsPage();
      }
    },
    
    getReportStatusText(status) {
      const statusMap = {
        'pending': '审核中',
        'approved': '已处理',
        'rejected': '已驳回'
      };
      return statusMap[status] || '已举报';
    },
    
    smartCollect(post) {
      if (post.collected) {
        post.collected = false;
        post.collectionType = null;
        post.stats.collections--;
        this.$message.info('已取消收藏');
      } else {
        if (post.sharedProduct) {
          this.collectProduct(post);
        } else if (post.audio) {
          this.collectMusic(post);
        } else {
          this.currentCollectionPost = post;
          this.showCollectionDialog = true;
        }
      }
    },
    
    collectProduct(post) {
      post.collected = true;
      post.collectionType = 'product';
      post.stats.collections++;
      
      this.addToWishlist(post.sharedProduct);
      this.$message.success(`已收藏商品：${post.sharedProduct.name}`);
    },
    
    collectMusic(post) {
      post.collected = true;
      post.collectionType = 'music';
      post.stats.collections++;
      
      this.addToPlaylist(post);
      this.$message.success(`已收藏音乐：${post.audioTitle || '音频内容'}`);
    },
    
    collectPost(post, type = 'post') {
      post.collected = true;
      post.collectionType = type;
      post.stats.collections++;
      
      const typeNames = {
        'post': '动态',
        'inspiration': '灵感'
      };
      
      this.$message.success(`已收藏${typeNames[type]}`);
    },
    
    selectCollectionType(type) {
      if (this.currentCollectionPost) {
        this.collectPost(this.currentCollectionPost, type);
        this.showCollectionDialog = false;
        this.currentCollectionPost = null;
      }
    },
    
    addToWishlist(product) {
      let wishlist = JSON.parse(localStorage.getItem('wishlist') || '[]');
      const existingItem = wishlist.find(item => item.id === product.id);
      
      if (!existingItem) {
        wishlist.push({ ...product, collectedAt: new Date().getTime() });
        localStorage.setItem('wishlist', JSON.stringify(wishlist));
      }
    },
    
    addToPlaylist(post) {
      let playlists = JSON.parse(localStorage.getItem('playlists') || '[]');
      
      if (playlists.length === 0) {
        playlists.push({
          id: 1,
          name: '我的歌单',
          songs: []
        });
      }
      
      if (playlists.length > 0) {
        const playlist = playlists[0];
        const existingSong = playlist.songs.find(song => song.id === post.id);
        
        if (!existingSong) {
          playlist.songs.push({
            id: post.id,
            title: post.audioTitle || '未知歌曲',
            audio: post.audio,
            duration: post.audioDuration,
            addedAt: new Date().getTime()
          });
          
          localStorage.setItem('playlists', JSON.stringify(playlists));
        }
      }
    },

    async shareToChat(post) {
      try {
        const userId = this.getCurrentUserId();
        if (!userId) {
          this.$message.warning('请先登录');
          return;
        }
        
        // 检查帖子是否包含商品
        if (post.sharedProductId || post.type === 'product') {
          // 构建商品对象
          const product = {
            id: post.sharedProductId || post.productId,
            name: post.sharedProductName || post.productName,
            price: post.sharedProductPrice || post.productPrice,
            cover: post.sharedProductCover || post.productCover
          };
          // 调用商品分享方法
          return this.shareProductToChat(product);
        }
        
        // 检查帖子是否包含歌曲
        if (post.songId) {
          // 构建歌曲对象
          const song = {
            id: post.songId,
            name: post.songName,
            artist: post.songArtist,
            cover: post.songCover,
            audioUrl: post.songAudioUrl
          };
          // 调用歌曲分享方法
          return this.shareSongToChat(song);
        }
        
        // 如果帖子中既没有商品也没有歌曲，则分享整个帖子
        // 使用新的分享到聊天API
        const response = await axios.post('/api/share/post/chat', {
          postId: post.id,
          shareContent: post.content,
          shareTitle: post.user.name,
          shareImage: post.images ? post.images[0] : null
        }, {
          headers: {
            'userid': userId.toString(),
            'Content-Type': 'application/json'
          }
        });
        
        if (response.data.success) {
          this.$message.success('分享成功！');
          this.$router.push({
            path: '/chat',
            query: {
              shareType: 'POST',
              shareId: post.id,
              shareContent: post.content,
              shareTitle: post.user.name,
              shareImage: post.images ? post.images[0] : null
              // 移除默认的friend_id，让用户在聊天页面中选择要分享给哪个好友
            }
          });
        } else {
          this.$message.error('分享失败: ' + (response.data.message || '网络错误'));
        }
      } catch (error) {
        console.error('分享失败:', error);
        this.$message.error('分享失败: ' + (error.message || '网络错误'));
      }
    },

    async shareProductToChat(product) {
      const userId = this.getCurrentUserId();
      if (!userId) {
        this.$message.warning('请先登录');
        return;
      }
      
      axios.post('/api/share', {
        resourceId: product.id,
        resourceType: 'product',   // 关键修改：改为小写
        shareContent: product.price.toString(),
        shareTitle: product.name,
        shareImage: product.cover
      }, {
        headers: {
          'userid': userId.toString(),
          'Content-Type': 'application/json'
        }
      })
      .then(response => {
        if (response.data && response.data.success) {
          this.$message.success('分享成功！');
          // 跳转到聊天页面，并带上分享参数
          this.$router.push({
            path: '/chat',
            query: {
              shareType: 'PRODUCT',        // 这里保持大写或小写？取决于 ChatView 的解析逻辑
              shareId: product.id,
              shareTitle: product.name,
              shareContent: product.price,
              shareImage: product.cover,
              friend_id: response.data.data?.targetUserId || ''  // 如果有指定好友ID
            }
          });
        } else {
          this.$message.error('分享失败：' + (response.data?.message || '未知错误'));
        }
      })
      .catch(error => {
        console.error('分享失败', error);
        this.$message.error('分享失败，请重试');
      });
    },

    async shareSongToChat(song) {
      const userId = this.getCurrentUserId();
      if (!userId) {
        this.$message.warning('请先登录');
        return;
      }

      // 如果音频URL为空，尝试从后端获取完整歌曲信息
      let audioUrl = song.audioUrl || song.audio || song.songAudioUrl;
      if (!audioUrl && song.id) {
        try {
          // 假设后端有获取歌曲详情的接口
          const res = await axios.get(`/api/songs/${song.id}`);
          if (res.data.success && res.data.data) {
            const fullSong = res.data.data;
            audioUrl = fullSong.audioUrl || fullSong.audio || fullSong.songAudioUrl;
            // 同时更新其他字段，确保显示正确
            song.audioUrl = audioUrl;
            song.cover = song.cover || fullSong.coverUrl;
            song.artist = song.artist || fullSong.artist;
            song.name = song.name || fullSong.songName;
          }
        } catch (err) {
          console.error('获取歌曲详情失败', err);
          // 即使获取失败，也继续分享，但音频URL为空
        }
      }

      axios.post('/api/share', {
        resourceId: song.id,
        resourceType: 'song',
        shareContent: song.artist,
        shareTitle: song.name,
        shareImage: song.cover,
        audioUrl: audioUrl   // 确保传递有效的音频URL
      }, {
        headers: {
          'userid': userId.toString(),
          'Content-Type': 'application/json'
        }
      })
      .then(response => {
        if (response.data && response.data.success) {
          this.$message.success('分享成功！');
          this.$router.push({
            path: '/chat',
            query: {
              shareType: 'song',
              shareId: song.id,
              shareTitle: song.name,
              shareContent: song.artist,
              shareImage: song.cover,
              audioUrl: audioUrl,   // 传递有效URL
              friend_id: response.data.data?.targetUserId || ''
            }
          });
        } else {
          this.$message.error('分享失败：' + (response.data?.message || '未知错误'));
        }
      })
      .catch(error => {
        console.error('分享失败', error);
        this.$message.error('分享失败，请重试');
      });
    },

    getCategoryIcon(category) {
      const icons = {
        all: 'el-icon-star-on',
        following: 'el-icon-user-solid',
        musicEvents: 'el-icon-video-camera',
        popular: 'el-icon-top',
        recent: 'el-icon-time',
        product: 'el-icon-goods' // 商品分类图标
      };
      return icons[category] || 'el-icon-star-on';
    },

    getCategoryCount(category) {
      // 如果该分类的徽章计数已被清除，则返回0
      if (this.categoryBadgeCounts[category] === 0) {
        return 0;
      }
      const filtered = this.categoryFilters[category].filter(this.allPosts);
      // 热门分类只显示前3个帖子的数量
      if (category === 'popular') {
        return Math.min(filtered.length, 3);
      }
      return filtered.length;
    },

    getEmptyStateMessage(category) {
      const messages = {
        following: '暂无关注用户的动态，去关注更多用户吧！',
        musicEvents: '暂无音乐活动相关动态，关注音乐活动获取最新资讯！',
        popular: '暂无热门动态',
        recent: '暂无最新动态',
        product: '暂无商品动态，去分享你的第一个商品吧！',
        all: '暂无内容'
      };
      return messages[category] || '暂无内容';
    },

    getFilteredPosts() {
      let filtered = [];
      
      try {
          // 其他分类保持原有逻辑
          const filterFunction = this.categoryFilters[this.currentCategory]?.filter;
          if (filterFunction) {
            // 对所有帖子进行过滤和排序，而不是只对当前页的帖子
            const allFiltered = filterFunction(this.allPosts) || [];
            
            // 热门分类只显示前3个帖子
            if (this.currentCategory === 'popular') {
              filtered = allFiltered.slice(0, 3);
            } else {
              // 其他分类根据当前页码和每页大小获取对应的数据
              const start = (this.currentPage - 1) * this.pageSize;
              const end = start + this.pageSize;
              filtered = allFiltered.slice(start, end);
            }
            
            console.log('After filter function, all filtered posts:', allFiltered.length);
            console.log('Current page posts:', filtered.length);
            console.log('Filtered posts:', filtered);
          }
        
        // 临时注释掉举报过滤，测试商品是否显示
        /*
        filtered = filtered.filter(post => {
          if (!post.reported) return true;
          if (post.reportStatus === 'rejected') return true;
          if (post.reportStatus === 'pending') return true;
          return post.reportStatus !== 'approved';
        });
        */
        console.log('Final filtered posts:', filtered.length);
      } catch (error) {
        console.error('获取过滤帖子失败:', error);
        filtered = [];
      }
      
      return filtered;
    },


    getPostCardClass(post) {
      const classes = [];
      
      if (post.user.type === 'business') {
        classes.push('business-post');
      } else if (post.user.type === 'musician') {
        classes.push('musician-post');
      } else if (post.user.type === 'band') {
        classes.push('band-post');
      }
      
      if (post.reported) {
        classes.push('reported-post');
      }
      
      return classes;
    },

    switchCategory(category) {
      this.currentCategory = category;
      
      // 点击分类后清除该分类的徽章
      this.categoryBadgeCounts[category] = 0;
      
      // 当切换到关注分类时，确保关注用户列表已更新
      if (category === 'following') {
        this.fetchFollowedUserIds().then(() => {
          // 延迟一点时间确保数据完全更新
          setTimeout(() => {
            this.$forceUpdate();
          }, 300);
        });
      }
      
      this.$nextTick(() => {
        window.scrollTo({ top: 0, behavior: 'smooth' });
      });
    },

    
    // 获取关注的用户ID列表（修改为返回Promise）
    fetchFollowedUserIds() {
      return new Promise((resolve) => {
        const currentUserId = this.getCurrentUserId();
        if (!currentUserId) {
          this.followedUserIds = [];
          resolve([]);
          return;
        }
        
        try {
          // 直接从本地存储获取关注用户ID列表作为备用
          const localFollowedIds = this.getFollowedUserIdsFromLocalStorage();
          
          // 先使用本地存储的关注用户ID列表，确保有数据可用
          this.followedUserIds = localFollowedIds;
          
          // 检查帖子中的已关注用户，确保他们被添加到关注用户ID列表中
          this.checkPostsForFollowedUsers();
          
          axios.get('/api/follow/following', {
            params: { userId: currentUserId },
            headers: { 'userid': currentUserId.toString() }
          })
          .then(response => {
            if (response.data && response.data.success) {
              const followedUsers = response.data.users || response.data.followingUsers || [];
              this.followedUserIds = followedUsers.map(user => {
                // 确保返回的是数字类型的ID，避免类型不匹配问题
                return Number(user.id || user.userId);
              });
              
              // 保存到本地存储作为备份
              this.saveFollowedUsersToLocalStorage(followedUsers);
              
              // 再次检查帖子中的已关注用户，确保他们被添加到关注用户ID列表中
              this.checkPostsForFollowedUsers();
            } else {
              // 如果后端返回失败，使用本地存储的关注状态
              this.followedUserIds = localFollowedIds;
              
              // 检查帖子中的已关注用户，确保他们被添加到关注用户ID列表中
              this.checkPostsForFollowedUsers();
            }
            resolve(this.followedUserIds);
          })
          .catch(error => {
            console.error('获取关注用户列表失败:', error);
            // 网络错误时，使用本地存储的关注状态
            this.followedUserIds = localFollowedIds;
            
            // 检查帖子中的已关注用户，确保他们被添加到关注用户ID列表中
            this.checkPostsForFollowedUsers();
            
            resolve(this.followedUserIds);
          });
        } catch (error) {
          console.error('获取关注用户列表失败:', error);
          this.followedUserIds = [];
          
          // 检查帖子中的已关注用户，确保他们被添加到关注用户ID列表中
          this.checkPostsForFollowedUsers();
          
          resolve(this.followedUserIds);
        }
      });
    },

    
    // 检查帖子中的已关注用户，确保他们被添加到关注用户ID列表中
    checkPostsForFollowedUsers() {
      this.posts.forEach(post => {
        if (post && post.user && post.user.followed) {
          const postUserIdNum = Number(post.user.id);
          if (!this.followedUserIds.includes(postUserIdNum)) {
            this.followedUserIds.push(postUserIdNum);
          }
        }
      });
    },

    
    goToUserProfile(user) {
      this.$router.push({
        path: '/personal',
        query: { userId: user.id }
      });
    },
    
    // 显示用户信息对话框
    showUserInfo(user) {
      this.selectedUser = user;
      this.showUserInfoDialog = true;
    },
    
    // ==================== 新增：分享历史相关方法 ====================
    

    



    formatTime(timestamp) {
      if (!timestamp) return '刚刚';
      
      if (timestamp instanceof Date) {
        timestamp = timestamp.getTime();
      } else if (typeof timestamp === 'string') {
        const date = new Date(timestamp);
        if (isNaN(date.getTime())) {
          return '刚刚';
        }
        timestamp = date.getTime();
      } else if (timestamp && typeof timestamp === 'object' && timestamp.year) {
        const date = new Date(
          timestamp.year,
          timestamp.monthValue - 1,
          timestamp.dayOfMonth,
          timestamp.hour,
          timestamp.minute,
          timestamp.second
        );
        timestamp = date.getTime();
      }
      
      const now = new Date().getTime();
      const diff = now - timestamp;
      
      if (diff < 60 * 1000) return '刚刚';
      if (diff < 60 * 60 * 1000) return `${Math.floor(diff / (60 * 1000))}分钟前`;
      if (diff < 24 * 60 * 60 * 1000) return `${Math.floor(diff / (60 * 60 * 1000))}小时前`;
      if (diff < 30 * 24 * 60 * 60 * 1000) return `${Math.floor(diff / (24 * 60 * 60 * 1000))}天前`;
      if (diff < 12 * 30 * 24 * 60 * 60 * 1000) return `${Math.floor(diff / (30 * 24 * 60 * 60 * 1000))}月前`;
      return `${Math.floor(diff / (365 * 24 * 60 * 60 * 1000))}年前`;
    },



    playAudio(audioUrl) {
      this.$message.info(`播放音频: ${audioUrl}`);
    },
    
    // 获取用户头像
    getUserAvatar(user) {
      if (!user) return ''; // 返回空字符串，显示用户名首字母
      
      // 优先使用 avatarUrl，如果没有则使用 avatar
      let avatarUrl = user.avatarUrl || user.avatar;
      
      // 如果还是没有，尝试从 localStorage 中获取用户的头像信息
      if (!avatarUrl || avatarUrl.trim() === '') {
        try {
          const userStr = localStorage.getItem('user');
          if (userStr) {
            const userData = JSON.parse(userStr);
            if (userData.id === user.id) {
              avatarUrl = userData.avatarUrl || userData.avatar;
            }
          }
        } catch (error) {
          console.error('从 localStorage 获取头像信息失败:', error);
        }
      }
      
      // 如果还是没有，返回空字符串，显示用户名首字母
      if (!avatarUrl || avatarUrl.trim() === '') {
        return '';
      }
      
      return avatarUrl;
    },
    
    // 播放歌曲
    async playSong(post) {
      try {
        const audioUrl = post.songAudioUrl;
        if (!audioUrl) {
          this.$message.error('歌曲音频地址不存在');
          return;
        }

        // 构建播放数据
        const playData = {
          id: post.songId,
          name: post.songName || '未知歌曲',
          artist: post.songArtist || '未知歌手',
          album: post.songAlbum || '',
          cover: post.songCover || 'https://picsum.photos/300/300?random=20',
          audioUrl: audioUrl,
          duration: post.songDuration || 180,
          liked: false
        };

        // 跳转到播放器页面
        this.$router.push({
          name: 'Player',
          query: {
            songData: JSON.stringify(playData),
            source: 'community',
            timestamp: Date.now()
          }
        });

        // 记录播放历史
        const userId = this.getCurrentUserId();
        if (userId) {
          try {
            await axios.post('/api/music/play', null, {
              params: { userId, songId: post.songId }
            });
          } catch (playError) {
            console.warn('记录播放历史失败，但不影响播放:', playError);
          }
        }
      } catch (error) {
        console.error('播放歌曲失败:', error);
        this.$message.error('播放失败，请稍后重试');
      }
    },



    // 点赞帖子
    toggleLike(post) {
      const userId = this.getCurrentUserId();
      
      if (!userId || userId <= 0) {
        this.$message.warning('请先登录');
        return;
      }
      
      const headers = { 
        'userid': userId.toString(),
        'Content-Type': 'application/json'
      };
      
      const url = post.liked ? `/api/posts/${post.id}/unlike` : `/api/posts/${post.id}/like`;
      
      axios.post(url, {}, { headers })
        .then(response => {
          if (response.data && response.data.success) {
            post.liked = !post.liked;
            if (post.liked) {
              post.stats.likes = (post.stats.likes || 0) + 1;
              this.$message.success('已喜欢');
            } else {
              post.stats.likes = Math.max(0, (post.stats.likes || 0) - 1);
              this.$message.info('已取消喜欢');
            }
            // 保存点赞状态到本地存储
            this.saveLikeStatusToLocalStorage(post.id, post.liked);
          } else {
            this.$message.warning(response.data.message || '操作失败');
          }
        })
        .catch(error => {
          console.error('点赞操作失败:', error);
          post.liked = !post.liked;
          if (post.liked) {
            post.stats.likes = (post.stats.likes || 0) + 1;
            this.$message.info('已喜欢（模拟）');
          } else {
            post.stats.likes = Math.max(0, (post.stats.likes || 0) - 1);
            this.$message.info('已取消喜欢（模拟）');
          }
          // 保存点赞状态到本地存储
          this.saveLikeStatusToLocalStorage(post.id, post.liked);
        });
    },
    
    // 保存点赞状态到本地存储
    saveLikeStatusToLocalStorage(postId, liked) {
      try {
        const likedPosts = JSON.parse(localStorage.getItem('likedPosts') || '{}');
        likedPosts[postId] = liked;
        localStorage.setItem('likedPosts', JSON.stringify(likedPosts));
      } catch (error) {
        console.error('保存点赞状态失败:', error);
      }
    },
    
    // 从本地存储加载点赞状态
    loadLikeStatusFromLocalStorage() {
      try {
        const likedPosts = JSON.parse(localStorage.getItem('likedPosts') || '{}');
        this.posts.forEach(post => {
          if (likedPosts[post.id] !== undefined) {
            post.liked = likedPosts[post.id];
          }
        });
      } catch (error) {
        console.error('加载点赞状态失败:', error);
      }
    },
    
    focusComment(post) {
      // 切换评论框的显示/隐藏状态
      if (post.showComments) {
        post.showComments = false;
      } else {
        post.showComments = true;
        
        if (post.comments.length === 0 && post.stats.comments > 0) {
          this.fetchPostComments(post);
        }
        
        this.$nextTick(() => {
          const input = this.$el.querySelector(`[data-post-id="${post.id}"] .comment-input`);
          if (input) input.focus();
        });
      }
    },
    
    fetchPostComments(post) {
      const userId = this.getCurrentUserId();
      const headers = userId && userId > 0 ? { 'userid': userId.toString() } : {};
      
      axios.get(`/api/comments/post/${post.id}`, {
        params: { page: 0, size: 20 },
        headers
      }).then(response => {
        if (response.data && response.data.success) {
          const backendComments = response.data.data || [];
          post.comments = backendComments.map(comment => 
            this.convertBackendCommentToFrontend(comment)
          );
        }
      }).catch(error => {
        console.error('获取评论失败:', error);
      });
    },
    
    addComment(post) {
      if (!post.newComment.trim()) {
        this.$message.warning('请输入评论内容');
        return;
      }
      
      const userId = this.getCurrentUserId();
      
      if (!userId || userId <= 0) {
        this.$message.warning('用户信息无效，请重新登录');
        return;
      }
      
      const commentData = {
        content: post.newComment.trim(),
        targetType: 'post',
        targetId: post.id,
        parentId: this.replyingTo ? this.replyingTo.id : null
      };
      
      const headers = { 
        'userid': userId.toString(),
        'Content-Type': 'application/json'
      };
      
      axios.post('/api/comments', commentData, { 
        headers,
        timeout: 10000
      })
        .then(response => {
          if (response.data && response.data.success) {
            const newComment = response.data.data;
            
            if (this.replyingTo) {
              // 是回复评论
              if (!this.replyingTo.replies) {
                this.replyingTo.replies = [];
              }
              this.replyingTo.replies.push(this.convertBackendCommentToFrontend(newComment));
              this.replyingTo.commentCount = this.replyingTo.commentCount ? this.replyingTo.commentCount + 1 : 1;
              this.$message.success('回复成功');
              this.cancelReply();
            } else {
              // 是新评论
              if (!post.comments) {
                post.comments = [];
              }
              post.comments.unshift(this.convertBackendCommentToFrontend(newComment));
              post.stats.comments = (post.stats.comments || 0) + 1;
              this.$message.success('评论发布成功');
            }
            
            post.newComment = '';
          } else {
            const errorMsg = response.data?.message || '评论发布失败';
            this.$message.warning(errorMsg);
          }
        })
        .catch(error => {
          console.error('评论失败详情:', error);
          
          if (error.response) {
            const status = error.response.status;
            const data = error.response.data;
            
            if (status === 400) {
              this.$message.warning(data.message || '请求参数错误');
            } else if (status === 401) {
              this.$message.warning(data.message || '用户未登录或会话已过期');
              this.$router.push('/login');
            } else if (status === 404) {
              this.$message.warning('接口不存在，请联系管理员');
            } else if (status === 500) {
              this.$message.warning('服务器错误，请稍后重试');
            } else {
              this.$message.warning(`服务器错误 (${status})`);
            }
          } else if (error.request) {
            this.$message.warning('网络错误，请检查服务器是否运行');
          } else {
            this.$message.warning('请求配置错误: ' + error.message);
          }
        });
    },
    
    replyComment(comment, post) {
      const userId = this.getCurrentUserId();
      
      if (!userId || userId <= 0) {
        this.$message.warning('请先登录');
        return;
      }
      
      // 设置当前正在回复的评论和帖子
      this.replyingTo = comment;
      this.replyingPost = post;
      
      // 自动填充回复提示
      post.newComment = `@${comment.user.name} `;
      
      // 滚动到评论输入框
      this.$nextTick(() => {
        const input = this.$el.querySelector(`[data-post-id="${post.id}"] .comment-input`);
        if (input) {
          input.focus();
          // 将光标移动到输入框末尾
          input.setSelectionRange(input.value.length, input.value.length);
        }
      });
    },
    
    cancelReply() {
      if (this.replyingPost) {
        this.replyingPost.newComment = '';
      }
      this.replyingTo = null;
      this.replyingPost = null;
    },
    
    toggleCommentLike(comment) {
      const userId = this.getCurrentUserId();
      
      if (!userId || userId <= 0) {
        this.$message.warning('请先登录');
        return;
      }
      
      const headers = { 
        'userid': userId.toString(),
        'Content-Type': 'application/json'
      };
      const url = `/api/comments/${comment.id}/${comment.liked ? 'unlike' : 'like'}`;
      
      axios.post(url, {}, { headers })
        .then(response => {
          if (response.data && response.data.success) {
            comment.liked = !comment.liked;
            if (comment.liked) {
              comment.likes++;
            } else {
              comment.likes = Math.max(0, comment.likes - 1);
            }
          } else {
            this.$message.warning(response.data.message || '操作失败');
            comment.liked = !comment.liked;
            if (comment.liked) {
              comment.likes++;
            } else {
              comment.likes = Math.max(0, comment.likes - 1);
            }
          }
        })
        .catch(error => {
          console.error('评论点赞操作失败:', error);
          comment.liked = !comment.liked;
          if (comment.liked) {
            comment.likes++;
          } else {
            comment.likes = Math.max(0, comment.likes - 1);
          }
        });
    },
    
    // 删除评论
    deleteComment(comment, post) {
      this.$confirm('确定要删除这条评论吗？删除后无法恢复', '确认删除', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        const userId = this.getCurrentUserId();
        
        if (!userId || userId <= 0) {
          this.$message.warning('请先登录');
          return;
        }
        
        const headers = { 
          'userid': userId.toString(),
          'Content-Type': 'application/json'
        };
        
        axios.delete(`/api/comments/${comment.id}`, { 
          headers,
          timeout: 10000
        })
          .then(response => {
            if (response.data && response.data.success) {
              this.$message.success('评论删除成功');
              // 从评论列表中移除
              if (comment.parentId) {
                // 是回复
                const parentComment = post.comments.find(c => c.id === comment.parentId);
                if (parentComment && parentComment.replies) {
                  parentComment.replies = parentComment.replies.filter(r => r.id !== comment.id);
                  parentComment.commentCount--;
                }
              } else {
                // 是主评论
                post.comments = post.comments.filter(c => c.id !== comment.id);
              }
              post.stats.comments--;
            } else {
              this.$message.error(response.data?.message || '删除失败');
            }
          })
          .catch(error => {
            console.error('删除评论失败:', error);
            
            if (error.response) {
              const status = error.response.status;
              const data = error.response.data;
              
              console.error('错误响应数据:', data);
              
              if (status === 400) {
                this.$message.warning(data.message || '请求参数错误');
              } else if (status === 401) {
                this.$message.warning(data.message || '用户未登录或会话已过期');
                this.$router.push('/login');
              } else if (status === 403) {
                this.$message.warning('没有权限删除此评论');
              } else if (status === 404) {
                this.$message.warning('评论不存在');
              } else if (status === 500) {
                this.$message.warning('服务器错误，请稍后重试');
              } else {
                this.$message.warning(`删除失败 (${status})`);
              }
            } else if (error.request) {
              this.$message.warning('网络错误，请检查服务器连接');
              console.error('请求未收到响应:', error.request);
            } else {
              this.$message.warning('请求配置错误: ' + error.message);
            }
          });
      }).catch(() => {
        this.$message.info('已取消删除');
      });
    },
    
    // 刷新推荐用户
    async refreshRecommendations() {
      await this.fetchRecommendedUsers();
      this.$message.success('推荐用户已更新');
    },
    

    
    handleImageChange(file, fileList) {
      this.newPost.images = fileList.map(fileItem => {
        if (fileItem.raw) {
          return {
            name: fileItem.name,
            url: URL.createObjectURL(fileItem.raw),
            raw: fileItem.raw
          };
        }
        return fileItem;
      });
    },
    
    handleImageRemove(file, fileList) {
      this.newPost.images = fileList;
    },
    
    addTopic(topic) {
      if (!this.newPost.topics.includes(topic)) {
        this.newPost.topics.push(topic);
      }
      this.showTopicSelector = false;
      this.topicSearch = '';
    },
    
    // 点击话题标签时显示话题详情
    async searchTopic(topic) {
      // 立即显示对话框，并设置加载状态
      this.showTopicDialog = true;
      this.currentTopic = {
        title: topic,
        loading: true,
        posts: 0,
        views: 0
      };

      // 从后端获取该话题的帖子总数
      const postCount = await this.fetchTopicPostCount(topic);
      // 估算浏览量（可根据实际需要调整）
      const viewEstimate = postCount * 10;

      this.currentTopic = {
        title: topic,
        loading: false,
        posts: postCount,
        views: viewEstimate
      };
    },

    // 跳转到话题详情页面
    goToTopicDetail(topic) {
      if (topic) {
        this.showTopicDialog = false;
        this.$router.push({
          path: '/hot-topics',
          query: { topic: topic.title }
        });
      }
    },
    
    searchProducts() {
      this.searchProductsFromBackend();
    },
    
    // 从后端搜索商品
    async searchProductsFromBackend() {
      if (!this.productSearch.trim()) {
        this.allProducts = [];
        return;
      }
      this.searchingProducts = true;
      try {
        const res = await axios.get('/api/products/search', {
          params: {
            keyword: this.productSearch,
            page: 0,
            size: 20
          }
        });
        // 后端返回的是 PagedModel，内容在 data.content 中
        if (res.data && Array.isArray(res.data.content)) {
          this.allProducts = res.data.content;
        } else {
          this.allProducts = [];
        }
      } catch (error) {
        console.error('搜索商品失败', error);
        this.$message.error('网络错误');
      } finally {
        this.searchingProducts = false;
      }
    },
    
    selectProduct(product) {
      this.sharedProduct = { ...product };
      this.showProductSelector = false;
      this.productSearch = '';
    },
    
    // 搜索歌曲
    async searchSongs() {
      if (!this.songSearch.trim()) {
        this.songs = [];
        return;
      }
      this.loadingSongs = true;
      try {
        const res = await axios.get('/api/songs/search', {
          params: {
            keyword: this.songSearch,
            page: 0,
            size: 10
          }
        });
        // 后端返回格式：{ success: true, data: [...] }
        if (res.data.success) {
          this.songs = res.data.data || [];
        } else {
          this.$message.warning('搜索失败');
        }
      } catch (error) {
        console.error('搜索歌曲失败', error);
        this.$message.error('网络错误');
      } finally {
        this.loadingSongs = false;
      }
    },
    
    // 选择歌曲
    selectSong(song) {
      this.selectedSong = song;
      this.showSongSelector = false;
      this.$message.success(`已关联歌曲：${song.songName}`);
    },
    
    removeSharedProduct() {
      this.sharedProduct = null;
    },
    
    goToProduct(productId) {
      this.$router.push({
        name: 'Product',
        params: { id: productId }
      });
    },
    
    addToCartFromPost(product) {
      let cartItems = JSON.parse(localStorage.getItem('cartItems') || '[]');
      const existingItem = cartItems.find(item => item.id === product.id);
      
      if (existingItem) {
        existingItem.quantity += 1;
      } else {
        cartItems.push({ ...product, quantity: 1 });
      }
      
      localStorage.setItem('cartItems', JSON.stringify(cartItems));
      this.$message.success(`已将 ${product.name} 添加到购物车`);
    },
    
    getImageLayoutClass(imageCount) {
      if (imageCount === 1) return 'single';
      if (imageCount === 2) return 'double';
      if (imageCount === 3) return 'triple';
      return 'multiple';
    },
    
    previewImage(images, imgIndex) {
      this.$message.info(`预览图片 ${imgIndex + 1}`);
    },
    

    
    // 显示我的动态
    showMyPosts() {
      const userId = this.getCurrentUserId();
      if (userId) {
        const currentPath = this.$route.path;
        const currentUserId = this.$route.query.userId;
        
        if (currentPath !== '/personal' || currentUserId !== userId) {
          this.$router.push({
            path: '/personal',
            query: { userId: userId }
          });
        }
      } else {
        this.$message.warning('请先登录');
      }
    },
    
    // 显示我的粉丝
    showMyFollowers() {
      const userId = this.getCurrentUserId();
      if (userId) {
        const currentPath = this.$route.path;
        const currentTab = this.$route.query.tab;
        const currentUserId = this.$route.query.userId;
        
        if (currentPath !== '/following' || currentTab !== 'followers' || currentUserId !== userId) {
          this.$router.push({
            path: '/following',
            query: { userId: userId, tab: 'followers' }
          });
        }
      } else {
        this.$message.warning('请先登录');
      }
    },
    
    // 显示我的关注
    showMyFollowing() {
      const userId = this.getCurrentUserId();
      if (userId) {
        const currentPath = this.$route.path;
        const currentTab = this.$route.query.tab;
        const currentUserId = this.$route.query.userId;
        
        if (currentPath !== '/following' || currentTab === 'followers' || currentUserId !== userId) {
          this.$router.push({
            path: '/following',
            query: { userId: userId }
          });
        }
      } else {
        this.$message.warning('请先登录');
      }
    },
    
    // 举报帖子方法
    reportPost(post) {
      const userId = this.getCurrentUserId();
      
      if (!userId || userId <= 0) {
        this.$message.warning('请先登录才能举报');
        this.$router.push('/login');
        return;
      }
      
      if (userId === post.user.id) {
        this.$message.warning('不能举报自己的内容');
        return;
      }
      
      this.resetReportData();
      
      this.reportData.targetType = 'post';
      this.reportData.targetId = post.id;
      this.currentReportPost = post;
      
      this.showReportDialog = true;
      this.showValidation = false;
      
      this.checkReportStatus('post', post.id, userId);
    },
    
    getReportTargetAvatar() {
      if (this.reportData.targetType === 'post' && this.currentReportPost) {
        return this.currentReportPost.user.avatar;
      }
      return '';
    },
    
    getReportTargetName() {
      if (this.reportData.targetType === 'post' && this.currentReportPost) {
        return this.currentReportPost.user.name;
      }
      return '未知用户';
    },
    
    getReportTargetTypeText() {
      const typeMap = {
        'post': '动态',
        'comment': '评论',
        'user': '用户'
      };
      return typeMap[this.reportData.targetType] || '内容';
    },
    
    getReportTargetContent() {
      if (this.reportData.targetType === 'post' && this.currentReportPost) {
        const content = this.currentReportPost.content;
        return content.length > 100 ? content.substring(0, 100) + '...' : content;
      }
      return '';
    },
    
    selectCategory(category) {
      this.reportData.category = category;
      if (category !== 'other') {
        this.reportData.customReason = '';
      }
      if (category !== 'other') {
        this.reportData.additionalReason = '';
      }
      console.log('选择的举报分类:', category);
    },
    
    // 检查举报状态
    async checkReportStatus(targetType, targetId, userId) {
      try {
        const headers = { 'userid': userId.toString() };
        
        const response = await axios.get('/api/reports/check', {
          headers,
          params: {
            targetType: targetType,
            targetId: targetId
          },
          timeout: 3000
        }).catch(error => {
          console.log('后端接口调用失败:', error.message);
          return null;
        });
        
        if (response && response.data && response.data.success) {
          this.reportCheckResult = {
            reported: response.data.data.reported || false,
            userReported: response.data.data.userReported || false,
            reportCount: response.data.data.reportCount || 0
          };
        } else {
          this.reportCheckResult = {
            reported: false,
            userReported: false,
            reportCount: 0
          };
        }
      } catch (error) {
        console.error('检查举报状态失败:', error);
        this.reportCheckResult = {
          reported: false,
          userReported: false,
          reportCount: 0
        };
      }
    },
    
    // 提交举报
    async submitReport() {
      const userId = this.getCurrentUserId();
      
      if (!userId || userId <= 0) {
        this.$message.warning('请先登录');
        this.$router.push('/login');
        return;
      }
      
      if (this.reportCheckResult.userReported) {
        this.$message.warning('您已经举报过此内容');
        return;
      }
      
      this.showValidation = true;
      
      if (!this.reportData.category) {
        this.$message.warning('请选择举报原因');
        return;
      }
      
      if (this.reportData.category === 'other') {
        if (!this.reportData.customReason.trim()) {
          this.$message.warning('选择"其他原因"时，请填写详细理由');
          return;
        }
        if (this.reportData.customReason.trim().length < 5) {
          this.$message.warning('详细理由至少需要5个字');
          return;
        }
        if (this.reportData.customReason.trim().length > 500) {
          this.$message.warning('详细理由最多500个字');
          return;
        }
      } else {
        if (this.reportData.additionalReason && this.reportData.additionalReason.length > 500) {
          this.$message.warning('补充说明最多500个字');
          return;
        }
      }
      
      const reportRequest = {
        targetType: this.reportData.targetType,
        targetId: this.reportData.targetId,
        category: this.reportData.category,
        reason: this.reportData.category === 'other' 
          ? this.reportData.customReason.trim()
          : (this.reportData.additionalReason ? this.reportData.additionalReason.trim() : '')
      };
      
      this.reportLoading = true;
      
      try {
        const headers = { 
          'userid': userId.toString(),
          'Content-Type': 'application/json'
        };
        
        const response = await axios.post('/api/reports', reportRequest, { 
          headers,
          timeout: 10000
        });
        
        if (response.data && response.data.success) {
          this.$message.success('举报已提交，我们会尽快处理');
          this.showReportDialog = false;
          this.showValidation = false;
          
          this.markPostAsReported(this.reportData.targetId);
          
          this.resetReportData();
          
          this.reportCheckResult.userReported = true;
          this.reportCheckResult.reported = true;
          this.reportCheckResult.reportCount += 1;
          
          this.saveReportToDatabase(reportRequest, userId);
        } else {
          this.$message.error(response.data?.message || '举报提交失败');
        }
      } catch (error) {
        console.error('举报请求失败详情:', error);
        
        if (error.response) {
          const status = error.response.status;
          const data = error.response.data;
          
          if (status === 400) {
            this.$message.warning(data.message || '举报参数错误');
          } else if (status === 401) {
            this.$message.warning('用户未登录或会话已过期');
            this.$router.push('/login');
          } else if (status === 409) {
            this.$message.warning('您已经举报过此内容');
            this.reportCheckResult.userReported = true;
          } else if (status === 429) {
            this.$message.warning('今日举报次数已达上限，请明天再试');
          } else if (status === 500) {
            this.$message.warning('服务器处理举报时出错，已记录您的举报');
            this.markPostAsReported(this.reportData.targetId);
            this.saveReportToLocalStorage(reportRequest, userId);
          } else {
            this.$message.warning('举报失败，请稍后重试');
          }
        } else if (error.request) {
          this.$message.warning('网络连接失败，请检查网络后重试');
          
          this.saveReportToLocalStorage(reportRequest, userId);
          this.markPostAsReported(this.reportData.targetId);
          this.showReportDialog = false;
          this.resetReportData();
        } else {
          this.$message.warning('请求配置错误: ' + error.message);
        }
      } finally {
        this.reportLoading = false;
      }
    },
    
    // 保存举报到数据库的辅助方法
    async saveReportToDatabase(reportData, userId) {
      try {
        const reportLog = {
          userId,
          targetType: reportData.targetType,
          targetId: reportData.targetId,
          category: reportData.category,
          reason: reportData.reason,
          timestamp: new Date().toISOString(),
          status: 'submitted'
        };
        
        let reportLogs = JSON.parse(localStorage.getItem('reportLogs') || '[]');
        reportLogs.push(reportLog);
        localStorage.setItem('reportLogs', JSON.stringify(reportLogs));
      } catch (error) {
        console.error('数据库保存确认失败:', error);
      }
    },
    
    // 保存到本地存储的辅助方法
    saveReportToLocalStorage(reportData, userId) {
      try {
        let pendingReports = JSON.parse(localStorage.getItem('pendingReports') || '[]');
        pendingReports.push({
          ...reportData,
          userId,
          createdAt: new Date().toISOString(),
          status: 'pending'
        });
        localStorage.setItem('pendingReports', JSON.stringify(pendingReports));
        
        this.$message.info('举报已保存到本地，网络恢复后将自动同步');
      } catch (error) {
        console.error('保存到本地存储失败:', error);
      }
    },
    
    // 取消举报
    cancelReport() {
      if (this.reportData.category || this.reportData.customReason || this.reportData.additionalReason) {
        this.$confirm('确定要取消举报吗？已填写的内容将丢失', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '继续填写',
          type: 'warning'
        }).then(() => {
          this.showReportDialog = false;
          this.showValidation = false;
          this.resetReportData();
        }).catch(() => {
          // 取消关闭
        });
      } else {
        this.showReportDialog = false;
        this.showValidation = false;
        this.resetReportData();
      }
    },
    
    // 处理举报对话框关闭
    handleReportDialogClose(done) {
      this.cancelReport();
      done();
    },
    
    // 重置举报数据
    resetReportData() {
      const categoryOptions = this.reportData.categoryOptions;
      this.reportData = {
        targetType: 'post',
        targetId: null,
        category: '',
        additionalReason: '',
        customReason: '',
        categoryOptions: categoryOptions
      };
      this.reportCheckResult = {
        reported: false,
        userReported: false,
        reportCount: 0
      };
      this.currentReportPost = null;
    },
    
    hidePost(post) {
      this.allPosts = this.allPosts.filter(p => p.id !== post.id);
      this.updatePostsPage();
      this.$message.info('已隐藏该动态');
    },
    
    showPostLikes(post) {
      this.$message.info(`查看 ${post.user.name} 动态的点赞用户`);
    },
    
    handlePostDialogClose(done) {
      if (this.newPost.content || this.newPost.images.length > 0 || this.sharedProduct) {
        this.$confirm('确定要取消发布吗？已编辑的内容将丢失', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '继续编辑',
          type: 'warning'
        }).then(() => {
          this.resetPostDialog();
          done();
        }).catch(() => {
          // 取消关闭
        });
      } else {
        this.resetPostDialog();
        done();
      }
    },
    
    cancelPost() {
      this.handlePostDialogClose(() => {
        this.showPostDialog = false;
      });
    },
    
    // 发布动态
    async publishPost() {
      if (!this.newPost.content && !this.sharedProduct && !this.selectedSong) {
        this.$message.warning('请输入动态内容或选择要分享的商品/歌曲');
        return;
      }

      this.publishing = true;

      // 上传图片，获取真实URL
      const uploadTasks = this.newPost.images.map(async (file) => {
        // 如果已经是http链接（例如之前上传过的），直接返回
        if (file.url && file.url.startsWith('http')) {
          return file.url;
        }
        // 否则上传 raw 文件
        if (file.raw) {
          const formData = new FormData();
          formData.append('file', file.raw);
          try {
            const res = await axios.post('/api/upload/image', formData, {
              headers: { 'Content-Type': 'multipart/form-data' }
            });
            if (res.data.success) {
              return res.data.url;
            } else {
              throw new Error(res.data.message || '上传失败');
            }
          } catch (err) {
            console.error('图片上传失败', err);
            this.$message.error(`图片 ${file.name} 上传失败`);
            throw err; // 中断发布
          }
        }
        return null;
      });

      try {
        const imageUrls = (await Promise.all(uploadTasks)).filter(url => url);

        const postData = {
          content: this.newPost.content,
          topics: this.newPost.topics,
          sharedProductId: this.sharedProduct?.id || null,
          type: this.sharedProduct ? 'product' : (this.selectedSong ? 'audio' : 'post'),
          images: imageUrls,
          songId: this.selectedSong?.id || null,
          songName: this.selectedSong?.songName || null,
          songArtist: this.selectedSong?.artist || null,
          songCover: this.selectedSong?.coverUrl || null,
          songAudioUrl: this.selectedSong?.audioUrl || null
        };

        const userId = this.getCurrentUserId();
        if (!userId) {
          this.$message.warning('请先登录');
          this.publishing = false;
          return;
        }

        const headers = { 'userid': userId.toString() };
        const response = await axios.post('/api/posts', postData, { headers });

        if (response.data && response.data.success) {
          this.$message.success('动态发布成功');
          this.showPostDialog = false;
          this.resetPostDialog();
          this.fetchPosts();
          this.fetchUserPostCount();
          if (this.$EventBus) {
            this.$EventBus.$emit('postPublished');
          }
        } else {
          this.$message.error(response.data?.message || '发布失败');
        }
      } catch (error) {
        console.error('发布动态失败', error);
        this.$message.error('发布失败，请重试');
      } finally {
        this.publishing = false;
      }
    },
    
    resetPostDialog() {
      this.newPost = {
        content: '',
        images: [],
        topics: []
      };
      this.sharedProduct = null;
      this.selectedSong = null;
      this.topicSearch = '';
      this.productSearch = '';
      this.songSearch = '';
      this.showTopicSelector = false;
      this.showSongSelector = false;
    },
    
    getCurrentUserId() {
      if (this.currentUser && this.currentUser.id) {
        return this.currentUser.id;
      }
      
      const userStr = localStorage.getItem('user');
      if (!userStr) return null;
      
      try {
        const userData = JSON.parse(userStr);
        return userData.id || userData.userId || null;
      } catch (e) {
        console.error('解析用户数据失败:', e);
        return null;
      }
    },
    
    // 获取帖子列表
    fetchPosts() {
      console.log('=== 开始获取帖子列表 ===');
      console.log('Current category:', this.currentCategory);
      this.loadingPosts = true;
      const userId = this.getCurrentUserId();
      const headers = userId && userId > 0 ? { 'userid': userId.toString() } : {};
      
      const params = {
        page: 0,
        size: 20
      };

      // 如果当前分类是 product，且后端支持 type 参数，则添加 type=product
      if (this.currentCategory === 'product') {
        params.type = 'product';
        console.log('Adding type=product to params');
      }

      console.log('Request params:', params);
      axios.get('/api/posts', { 
        headers,
        params,
        timeout: 10000
      })
        .then(response => {
          if (response.data && response.data.success) {
            const backendPosts = response.data.data || [];
            
            if (backendPosts.length > 0) {
              console.log('获取到后端帖子数据:', backendPosts.length);
              this.allPosts = backendPosts.map(post => 
                this.convertBackendPostToFrontend(post)
              ).filter(post => post !== null);
              this.currentPage = 1;
              this.updatePostsPage();
              
              console.log('转换后帖子数据:', this.posts.length);
              
              // 统计当前用户的动态数量
              const currentUserId = this.getCurrentUserId();
              
              if (currentUserId) {
                // 转换为统一类型进行比较，避免字符串和数字类型不匹配的问题
                const userIdNum = Number(currentUserId);
                const myPostCount = this.posts.filter(post => {
                  const postUserIdNum = Number(post.user.id);
                  return postUserIdNum === userIdNum;
                }).length;
                
                this.userPostCount = myPostCount;
              }
              
              this.loadReportedPostsFromLocalStorage();
              this.checkAllPostUsersFollowStatus();
              this.loadLikeStatusFromLocalStorage();
              
              // 获取关注的用户ID列表
              this.fetchFollowedUserIds().then(() => {
                console.log('帖子列表获取完成，关注用户ID列表已更新');
                console.log('当前帖子数量:', this.posts.length);
                console.log('关注用户ID列表:', this.followedUserIds);
              });
              
              this.$forceUpdate();
              this.$message.success('动态加载成功');
            } else {
              console.log('后端返回空数据，加载示例帖子');
              this.loadExamplePosts();
            }
          } else {
            console.log('后端返回失败，加载示例帖子');
            this.loadExamplePosts();
          }
        })
        .catch(error => {
          console.error('获取帖子列表失败:', error);
          this.$message.warning('获取动态失败，显示示例内容');
          this.loadExamplePosts();
          this.checkAllPostUsersFollowStatus();
          
          // 获取关注的用户ID列表
          this.fetchFollowedUserIds().then(() => {
            console.log('帖子列表获取失败，关注用户ID列表已更新');
          });
        })
        .finally(() => {
          this.loadingPosts = false;
          this.refreshing = false;
          console.log('帖子列表获取完成，当前帖子数量:', this.posts.length);
          console.log('=== 帖子列表获取完成 ===');
        });
    },
    
    // 加载示例帖子
    loadExamplePosts() {
      // 从本地存储加载点赞状态
      let likedPosts = {};
      try {
        likedPosts = JSON.parse(localStorage.getItem('likedPosts') || '{}');
      } catch (error) {
        console.error('加载点赞状态失败:', error);
      }
      
      this.allPosts = [
        {
          id: 1001,
          user: {
            id: 1,
            name: '示例用户',
            avatar: 'https://picsum.photos/200/200?random=user1',
            tags: ['示例'],
            type: 'user',
            followed: false
          },
          content: '欢迎来到音乐社区！这里可以分享你的音乐心情、喜爱的歌曲或乐器演奏。发布你的第一条动态，开始分享吧！',
          sharedProduct: null,
          topics: ['社区指南', '音乐分享'],
          images: [],
          location: '示例位置',
          hotScore: 100, // 新增：热度值
          stats: {
            views: 123,
            comments: 8,
            likes: 45,
            shares: 3,
            collections: 2
          },
          liked: likedPosts[1001] || false,
          collected: false,
          collectionType: null,
          showComments: false,
          showAllComments: false,
          comments: [],
          newComment: '',
          replyingTo: null,
          replyingPost: null,
          createdAt: new Date().getTime() - 1800000,
          reported: false,
          reportStatus: null
        },
        {
          id: 1002,
          user: {
            id: 2,
            name: '音乐达人',
            avatar: 'https://picsum.photos/200/200?random=user2',
            tags: ['音乐人'],
            type: 'musician',
            followed: false
          },
          content: '今日推荐：经典摇滚专辑《The Dark Side of the Moon》。这张专辑融合了前卫摇滚和实验音乐元素，绝对是音乐史上的瑰宝！',
          sharedProduct: {
            id: 1,
            name: '经典音乐专辑',
            price: 99,
            cover: 'https://picsum.photos/200/200?random=album1'
          },
          topics: ['专辑推荐', '摇滚音乐'],
          images: [],
          location: '音乐工作室',
          hotScore: 200, // 新增：热度值
          stats: {
            views: 256,
            comments: 15,
            likes: 89,
            shares: 12,
            collections: 7
          },
          liked: likedPosts[1002] || false,
          collected: false,
          collectionType: null,
          showComments: false,
          showAllComments: false,
          comments: [],
          newComment: '',
          createdAt: new Date().getTime() - 3600000,
          reported: false,
          reportStatus: null
        }
      ];
      
      this.loadReportedPostsFromLocalStorage();
      this.checkAllPostUsersFollowStatus();
    },
    
    // 批量检查所有帖子用户的关注状态
    checkAllPostUsersFollowStatus() {
      const currentUserId = this.getCurrentUserId();
      if (!currentUserId || this.posts.length === 0) return;
      
      // 使用单个检查接口替代批量检查
      const uniqueUserIds = [...new Set(this.posts.map(post => post.user.id))];
      
      uniqueUserIds.forEach(userId => {
        this.checkSingleFollowingStatusForAllPosts(currentUserId, userId);
      });
    },
    

    
    // 保存关注用户列表到本地存储
    saveFollowedUsersToLocalStorage(followedUsers) {
      try {
        localStorage.setItem('followedUsers', JSON.stringify(followedUsers));
        console.log('关注用户列表已保存到本地存储');
      } catch (error) {
        console.error('保存关注用户列表到本地存储失败:', error);
      }
    },
    
    // 从本地存储获取关注的用户ID列表
    getFollowedUserIdsFromLocalStorage() {
      try {
        console.log('=== 从本地存储获取关注用户ID列表 ===');
        const followedUsersStr = localStorage.getItem('followedUsers');
        console.log('本地存储的关注用户数据:', followedUsersStr);
        
        let followedUsers = [];
        if (followedUsersStr) {
          try {
            followedUsers = JSON.parse(followedUsersStr);
          } catch (parseError) {
            console.error('解析本地存储的关注用户数据失败:', parseError);
            followedUsers = [];
          }
        }
        
        console.log('解析后的关注用户数据:', followedUsers);
        
        const userIds = followedUsers.map(user => {
          const userId = Number(user.id || user.userId);
          console.log('解析本地存储的用户ID:', userId);
          return userId;
        }).filter(id => !isNaN(id)); // 过滤掉无效的ID
        
        console.log('从本地存储获取关注用户列表:', userIds);
        console.log('=== 从本地存储获取关注用户ID列表结束 ===');
        return userIds;
      } catch (error) {
        console.error('从本地存储获取关注用户列表失败:', error);
        return [];
      }
    },
    
    // 检查单个用户的关注状态并更新所有相关帖子
    checkSingleFollowingStatusForAllPosts(followerId, followingId) {
      axios.get('/api/follow/check', {
        params: {
          followerId: followerId,
          followingId: followingId
        },
        headers: { 'userid': followerId.toString() }
      })
        .then(response => {
          if (response.data && response.data.success) {
            const isFollowing = response.data.isFollowing;
            console.log(`检查用户 ${followingId} 的关注状态: ${isFollowing}`);
            // 更新所有包含该用户的帖子的关注状态
            // 同时更新allPosts和posts中的帖子，确保切换分类时关注状态不会丢失
            this.allPosts.forEach(post => {
              if (post.user && (Number(post.user.id) === Number(followingId))) {
                console.log(`更新allPosts中用户 ${post.user.id} 的关注状态为: ${isFollowing}`);
                this.$set(post.user, 'followed', isFollowing);
              }
            });
            this.posts.forEach(post => {
              if (post.user && (Number(post.user.id) === Number(followingId))) {
                console.log(`更新posts中用户 ${post.user.id} 的关注状态为: ${isFollowing}`);
                this.$set(post.user, 'followed', isFollowing);
              }
            });
          }
        })
        .catch(error => {
          console.error('检查关注状态失败:', error);
        });
    },
    
    // 检查网络状态和同步未提交的举报
    async checkNetworkAndSyncReports() {
      try {
        const pendingReports = JSON.parse(localStorage.getItem('pendingReports') || '[]');
        
        if (pendingReports.length > 0) {
          for (const report of pendingReports) {
            await this.retrySubmitReport(report);
          }
        }
      } catch (error) {
        console.error('同步举报失败:', error);
      }
    },
    
    // 重试提交举报
    async retrySubmitReport(reportData) {
      try {
        const headers = { 
          'userid': reportData.userId.toString(),
          'Content-Type': 'application/json'
        };
        
        const response = await axios.post('/api/reports', {
          targetType: reportData.targetType,
          targetId: reportData.targetId,
          category: reportData.category,
          reason: reportData.reason
        }, { headers, timeout: 5000 });
        
        if (response.data && response.data.success) {
          this.removeFromPendingReports(reportData);
        }
      } catch (error) {
        console.error('重试提交举报失败:', error);
      }
    },
    
    // 从本地存储中移除已同步的举报
    removeFromPendingReports(reportData) {
      try {
        let pendingReports = JSON.parse(localStorage.getItem('pendingReports') || '[]');
        pendingReports = pendingReports.filter(report => 
          !(report.targetId === reportData.targetId && 
            report.targetType === reportData.targetType && 
            report.userId === reportData.userId)
        );
        localStorage.setItem('pendingReports', JSON.stringify(pendingReports));
      } catch (error) {
        console.error('移除已同步举报失败:', error);
      }
    },
    
    // 标记帖子为已举报
    markPostAsReported(postId) {
      const post = this.posts.find(p => p.id === postId);
      if (post) {
        post.reported = true;
        post.reportStatus = 'pending';
        
        this.saveReportedPostsToLocalStorage(postId);
      }
    },
    
    // 保存举报状态到本地存储
    saveReportedPostsToLocalStorage(postId) {
      try {
        let reportedPosts = JSON.parse(localStorage.getItem('reportedPosts') || '{}');
        
        reportedPosts[postId] = {
          reported: true,
          reportStatus: 'pending',
          reportedAt: new Date().toISOString()
        };
        
        localStorage.setItem('reportedPosts', JSON.stringify(reportedPosts));
      } catch (error) {
        console.error('保存举报记录到本地存储失败:', error);
      }
    },
    
    // 从本地存储加载举报状态
    loadReportedPostsFromLocalStorage() {
      try {
        const reportedPosts = JSON.parse(localStorage.getItem('reportedPosts') || '{}');
        
        this.posts.forEach(post => {
          if (reportedPosts[post.id]) {
            post.reported = reportedPosts[post.id].reported;
            post.reportStatus = reportedPosts[post.id].reportStatus;
          }
        });
      } catch (error) {
        console.error('从本地存储加载举报状态失败:', error);
      }
    },
    
    // 转换后端帖子数据为前端格式
    convertBackendPostToFrontend(backendPost) {
      if (!backendPost || !backendPost.id) {
        console.error('无效的后端帖子数据:', backendPost);
        return null;
      }
      
      const userId = backendPost.userId || backendPost.user?.id || 0;
      let avatarUrl = backendPost.userAvatar || 
                      backendPost.user?.avatar || 
                      backendPost.user?.avatarUrl ||    // 新增
                      backendPost.avatarUrl || 
                      `https://picsum.photos/seed/${userId}/200/200`;
      
      if (!avatarUrl || avatarUrl.trim() === '' || avatarUrl === 'null') {
        avatarUrl = `https://picsum.photos/seed/${userId}/200/200`;
      }
      
      let userType = 'user';
      if (backendPost.userType) {
        const typeMap = {
          'merchant': 'business',
          'musician': 'musician',
          'band': 'band',
          'user': 'user',
          'official_merchant': 'official_merchant'  // 新增官方商家映射
        };
        userType = typeMap[backendPost.userType] || 'user';
      }
      
      let createdAt;
      if (backendPost.createdAt) {
        if (typeof backendPost.createdAt === 'string') {
          const date = new Date(backendPost.createdAt);
          if (!isNaN(date.getTime())) {
            createdAt = date.getTime();
          } else {
            createdAt = new Date().getTime();
          }
        } else if (backendPost.createdAt.year) {
          const date = new Date(
            backendPost.createdAt.year,
            backendPost.createdAt.monthValue - 1,
            backendPost.createdAt.dayOfMonth,
            backendPost.createdAt.hour || 0,
            backendPost.createdAt.minute || 0,
            backendPost.createdAt.second || 0
          );
          createdAt = date.getTime();
        } else {
          createdAt = backendPost.createdAt;
        }
      } else {
        createdAt = new Date().getTime();
      }
      
      let images = [];
      if (backendPost.images) {
        if (Array.isArray(backendPost.images)) {
          images = backendPost.images.map(img => {
            // 确保图片URL有效，为空时使用默认图片
            return img && img.trim() ? img.trim() : 'https://picsum.photos/200/200?random=post';
          });
        } else if (typeof backendPost.images === 'string') {
          images = backendPost.images.split(',').map(img => {
            // 确保图片URL有效，为空时使用默认图片
            return img && img.trim() ? img.trim() : 'https://picsum.photos/200/200?random=post';
          }).filter(img => img);
        }
      }
      
      let topics = [];
      if (backendPost.topics) {
        if (Array.isArray(backendPost.topics)) {
          topics = backendPost.topics;
        } else if (typeof backendPost.topics === 'string') {
          topics = backendPost.topics.split(',').map(topic => topic.trim()).filter(topic => topic);
        }
      }
      
      let reported = false;
      let reportStatus = null;
      
      try {
        const reportedPosts = JSON.parse(localStorage.getItem('reportedPosts') || '{}');
        if (reportedPosts[backendPost.id]) {
          reported = reportedPosts[backendPost.id].reported;
          reportStatus = reportedPosts[backendPost.id].reportStatus;
        }
      } catch (error) {
        console.error('检查本地举报状态失败:', error);
      }
      
      let collected = false;
      let collectionType = null;
      try {
        const collectedPosts = JSON.parse(localStorage.getItem('collectedPosts') || '{}');
        if (collectedPosts[backendPost.id]) {
          collected = collectedPosts[backendPost.id].collected;
          collectionType = collectedPosts[backendPost.id].collectionType;
        }
      } catch (error) {
        console.error('检查收藏状态失败:', error);
      }
      
      const frontendPost = {
        id: backendPost.id,
        user: {
          id: backendPost.userId || backendPost.user?.id || 0,
          name: backendPost.userName || backendPost.user?.name || backendPost.user?.username || '未知用户',
          avatar: avatarUrl,
          avatarUrl: avatarUrl, // 新增：同时设置 avatarUrl 字段，与 Layout 保持一致
          tags: backendPost.user?.tags || [],
          type: userType,
          followed: false
        },
        content: backendPost.content || '',
        type: backendPost.type, // 保留后端返回的类型字段
        sharedProduct: null,
        topics: topics,
        images: images,
        location: backendPost.location || '',
        songId: backendPost.songId,
        songName: backendPost.songName,
        songArtist: backendPost.songArtist,
        songCover: backendPost.songCover,
        songAudioUrl: backendPost.songAudioUrl,
        hotScore: backendPost.hotScore || 0, // 新增：处理热度值
        stats: {
          views: backendPost.viewCount || backendPost.views || 0,
          comments: backendPost.commentCount || backendPost.comments || 0,
          likes: backendPost.likeCount || backendPost.likes || 0,
          shares: backendPost.shareCount || backendPost.shares || 0,
          collections: backendPost.collectionCount || 0
        },
        liked: backendPost.isLiked || backendPost.liked || false,
        collected: collected,
        collectionType: collectionType,
        showComments: false,
        showAllComments: false,
        comments: [],
        newComment: '',
        createdAt: createdAt,
        reported: reported,
        reportStatus: reportStatus
      };
      
      // 商品信息直接使用后端返回的字段
      if (backendPost.sharedProductId || backendPost.productId || backendPost.type === 'product') {
        frontendPost.sharedProductId = backendPost.sharedProductId || backendPost.productId;
        frontendPost.sharedProductName = backendPost.sharedProductName || backendPost.productName;
        frontendPost.sharedProductPrice = backendPost.sharedProductPrice || backendPost.productPrice;
        frontendPost.sharedProductCover = backendPost.sharedProductCover || backendPost.productCover;
        
        frontendPost.sharedProduct = {
          id: frontendPost.sharedProductId,
          name: frontendPost.sharedProductName || '商品',
          price: frontendPost.sharedProductPrice || 0,
          cover: frontendPost.sharedProductCover || ''
        };
        
        console.log('商品信息:', {
          id: frontendPost.sharedProductId,
          name: frontendPost.sharedProductName,
          price: frontendPost.sharedProductPrice,
          cover: frontendPost.sharedProductCover
        });
      }
      
      return frontendPost;
    },
    
    convertBackendCommentToFrontend(backendComment) {
      let avatarUrl = backendComment.userAvatar || backendComment.user?.avatar;
      if (!avatarUrl || avatarUrl.trim() === '') {
        avatarUrl = '';
      }
      
      let createdAt;
      if (backendComment.createdAt) {
        if (typeof backendComment.createdAt === 'string') {
          createdAt = new Date(backendComment.createdAt).getTime();
        } else if (backendComment.createdAt.year) {
          const date = new Date(
            backendComment.createdAt.year,
            backendComment.createdAt.monthValue - 1,
            backendComment.createdAt.dayOfMonth,
            backendComment.createdAt.hour,
            backendComment.createdAt.minute,
            backendComment.createdAt.second
          );
          createdAt = date.getTime();
        } else {
          createdAt = backendComment.createdAt;
        }
      } else {
        createdAt = new Date().getTime();
      }
      
      let replies = [];
      if (backendComment.replies && Array.isArray(backendComment.replies)) {
        replies = backendComment.replies.map(reply => 
          this.convertBackendCommentToFrontend(reply)
        );
      }
      
      const currentUserId = this.getCurrentUserId();
      
      // 处理图片评论
      let images = [];
      if (backendComment.images) {
        if (Array.isArray(backendComment.images)) {
          images = backendComment.images;
        } else if (typeof backendComment.images === 'string') {
          images = backendComment.images.split(',').map(img => img.trim()).filter(img => img);
        }
      }
      
      return {
        id: backendComment.id,
        user: {
          id: backendComment.userId,
          name: backendComment.userName || '未知用户',
          avatar: avatarUrl
        },
        content: backendComment.content || '',
        images: images,
        likes: backendComment.likeCount || 0,
        liked: backendComment.isLiked || false,
        createdAt: createdAt,
        replies: replies,
        commentCount: backendComment.commentCount || 0,
        canDelete: backendComment.userId === currentUserId
      };
    },
    
    generateDefaultAvatar() {
      // 返回空字符串，这样会显示用户名首字母
      return '';
    },
    
    // 查看我的举报记录
    viewMyReports() {
      const userId = this.getCurrentUserId();
      
      if (!userId || userId <= 0) {
        this.$message.warning('请先登录');
        this.$router.push('/login');
        return;
      }
      
      this.$router.push('/reports/my');
    },
    
    cleanupCorruptedData() {
      setTimeout(() => {
        try {
          const items = ['currentUser', 'cleanUser'];
          items.forEach(key => {
            const value = localStorage.getItem(key);
            if (value && (value.includes('@') || value.includes('--/') || value.includes('TheAsync'))) {
              console.warn(`清理损坏的${key}数据`);
              localStorage.removeItem(key);
            }
          });
        } catch (error) {
          console.error('清理数据失败:', error);
        }
      }, 500);
    }
  }
};
</script>

<style scoped>
/* 社区页面样式 */
.community-container {
  max-width: 1200px;
}

/* 用户信息对话框样式 */
.user-info-dialog {
  .user-info-content {
    padding: 20px 0;
  }
  
  .user-info-header {
    display: flex;
    align-items: center;
    margin-bottom: 30px;
    padding-bottom: 20px;
    border-bottom: 1px solid var(--color-border);
    
    .user-avatar-large {
      margin-right: 20px;
    }
    
    .user-basic-info {
      flex: 1;
      
      .user-name {
        margin: 0 0 10px 0;
        font-size: 20px;
        font-weight: bold;
      }
    }
  }
  
  .user-stats {
    display: flex;
    justify-content: space-around;
    margin-bottom: 20px;
    padding: 20px;
    background-color: var(--color-bg-light);
    border-radius: 8px;
    
    .stat-item {
      text-align: center;
      
      .stat-value {
        display: block;
        font-size: 18px;
        font-weight: bold;
        color: var(--color-text-primary);
      }
      
      .stat-label {
        display: block;
        font-size: 14px;
        color: var(--color-text-secondary);
        margin-top: 5px;
      }
    }
  }
  
  .user-bio {
    margin-bottom: 20px;
    
    h4 {
        margin: 0 0 10px 0;
        font-size: 16px;
        font-weight: bold;
        color: var(--color-text-primary);
      }
      
      p {
        margin: 0;
        color: var(--color-text-secondary);
      line-height: 1.5;
    }
  }
  
  .user-tags {
    margin-bottom: 20px;
    
    h4 {
      margin: 0 0 10px 0;
      font-size: 16px;
      font-weight: bold;
      color: var(--color-text-primary);
    }
    
    .tags-container {
      display: flex;
      flex-wrap: wrap;
      
      .user-tag {
        display: inline-block;
        padding: 4px 12px;
        margin: 4px;
        background-color: var(--color-bg-light);
        border-radius: 12px;
        font-size: 12px;
        color: var(--color-text-secondary);
      }
    }
  }
  
  .user-actions {
    display: flex;
    gap: 10px;
    margin-top: 20px;
  }
}

/* 分页组件样式 */
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: center;
  padding: 20px 0;
  border-top: 1px solid var(--glass-border);
}

.pagination {
  display: flex;
  align-items: center;
  gap: 16px;
}

.page-btn {
  padding: 8px 16px;
  border: 1px solid var(--color-border);
  border-radius: 4px;
  background-color: var(--glass-bg-white);
  color: var(--color-primary);
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.page-btn:hover:not(:disabled) {
  background-color: var(--color-bg-light);
  border-color: var(--color-primary);
}

.page-btn:disabled {
  color: var(--color-text-disabled);
  cursor: not-allowed;
  background-color: var(--color-bg-light);
  border-color: var(--glass-border);
}

.page-info {
  font-size: 14px;
  color: var(--color-text-secondary);
  min-width: 100px;
  text-align: center;
}

.community-container {
  margin: 0 auto;
  padding: 20px;
  background: var(--color-bg-primary);
  min-height: 100vh;
  color: var(--color-text-primary);
}

/* 主要内容布局 */
.community-content {
  display: flex;
  gap: 20px;
  align-items: flex-start;
}

.left-column {
  flex: 1;
  min-width: 0;
}

.right-column {
  flex: 0 0 300px;
  position: sticky;
  top: 20px;
}

/* 分类标签样式 */
.feed-category-tabs {
  background: var(--glass-bg-white);
  border-radius: 12px;
  padding: 16px 20px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(var(--color-primary-rgb), 0.1);
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: var(--color-text-primary);
}

.tabs-container {
  display: flex;
  gap: 4px;
}

.tab-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  cursor: pointer;
  transition: all 0.3s;
  border-radius: 6px;
  position: relative;
  font-size: 14px;
  color: var(--color-text-primary);
}

.tab-item:hover {
  background: rgba(var(--color-primary-rgb), 0.1);
}

.tab-item.active {
  color: var(--color-primary);
  background: rgba(var(--color-primary-rgb), 0.2);
}

.tab-badge {
  background: var(--color-accent);
  color: var(--color-text-on-primary);
  border-radius: 8px;
  padding: 2px 6px;
  font-size: 11px;
  min-width: 16px;
  text-align: center;
}

/* 用户名容器 - 用于放置用户名和用户类型标记 */
.username-container {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

/* 用户类型标记 */
.user-type-badge {
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 500;
  color: white;
}

.followed-badge {
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 500;
  color: var(--color-primary);
  background-color: rgba(var(--color-primary-rgb), 0.1);
  border: 1px solid rgba(var(--color-primary-rgb), 0.2);
  margin-left: 4px;
}

.user-type-badge.business {
  background-color: var(--color-warning);
}

.user-type-badge.musician {
  background-color: var(--color-error);
}

.user-type-badge.user {
  background-color: var(--color-success);
}

.user-type-badge.band {
  background-color: var(--color-accent);
}

.user-type-badge.official_merchant {
  background-color: var(--color-success);
}

/* 帖子类型标签 */
.post-type-badge {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 500;
  margin: 0 0 8px 0;
}

.post-type-badge.product {
  background-color: var(--color-warning);
  color: var(--color-text-on-primary);
}

.post-type-badge.audio {
  background-color: var(--color-primary);
  color: var(--color-text-on-primary);
}

/* 官方账号标识 */
.official-badge {
  padding: 2px 8px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 500;
  color: var(--color-text-on-primary);
  background-color: var(--color-success);
  margin-left: 8px;
}

/* 已关注状态标记样式 */
.followed-badge {
  padding: 2px 8px;
  background-color: var(--color-success);
  color: var(--color-text-on-primary);
  border-radius: 12px;
  font-size: 11px;
  font-weight: 500;
  margin-left: 8px;
}

/* 加载状态 */
.loading-state {
  text-align: center;
  padding: 40px 20px;
  color: var(--color-text-tertiary);
  background: var(--color-bg-light);
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  margin-bottom: 16px;
}

.loading-spinner {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.loading-spinner i {
  font-size: 32px;
  color: var(--color-primary);
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

/* 空状态提示 */
.empty-state {
  text-align: center;
  padding: 40px 20px;
  color: var(--color-text-tertiary);
  background: var(--color-bg-light);
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 16px;
  opacity: 0.5;
}

.empty-state h3 {
  margin: 0 0 8px 0;
  font-weight: normal;
}

.empty-state p {
  margin: 0 0 16px 0;
}

/* 右侧边栏样式 */
.sidebar-section {
  background: var(--glass-bg-white);
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(var(--color-primary-rgb), 0.1);
  transition: all 0.3s;
  color: var(--color-text-primary);
}

.sidebar-section:hover {
  box-shadow: 0 4px 12px rgba(var(--color-primary-rgb), 0.2);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.section-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.section-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.refresh-btn {
  font-size: 12px;
  padding: 4px 8px;
}

.more-btn {
  color: var(--color-primary);
  font-size: 12px;
  cursor: pointer;
  transition: color 0.2s;
}

.more-btn:hover {
  color: var(--color-warning);
}

/* 用户信息卡片样式 */
.user-profile {
  padding: 20px;
}

.user-profile-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.profile-avatar {
  flex-shrink: 0;
}

.profile-info {
  flex: 1;
  text-align: left;
}

.profile-name {
  margin: 0 0 6px 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.profile-bio {
  margin: 0;
  font-size: 13px;
  color: var(--color-text-secondary);
  line-height: 1.4;
}

.user-stats {
  display: flex;
  justify-content: space-around;
  border-top: 1px solid var(--color-border);
  padding-top: 16px;
  margin-bottom: 16px;
}

.user-stats .stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  cursor: pointer;
  transition: color 0.2s;
}

.user-stats .stat-item:hover {
  color: var(--color-primary);
}

.user-stats .stat-value {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 4px;
  color: var(--color-text-primary);
}

.user-stats .stat-label {
  font-size: 12px;
  color: var(--color-text-secondary);
}

/* 用户操作按钮样式 */
.user-actions {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--glass-border);
}

/* 关注按钮样式 */
.follow-btn {
  padding: 8px 16px;
  background: var(--color-primary);
  color: var(--color-text-on-primary);
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  text-align: center;
  transition: all 0.3s ease;
  border: none;
  width: 100%;
  margin-top: 12px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.follow-btn:hover {
  background: var(--color-primary-dark);
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(var(--color-primary-rgb), 0.3);
}

.follow-btn.followed {
  background: var(--glass-bg-white);
  color: var(--color-text-secondary);
  border: 1px solid var(--color-border);
}

.follow-btn.followed:hover {
  background: var(--glass-bg-white-light);
  color: var(--color-primary);
  border-color: var(--color-primary);
  box-shadow: 0 2px 8px rgba(var(--color-primary-rgb), 0.2);
}

/* 推荐关注中的关注按钮特殊样式 */
.user-item .follow-btn {
  width: auto;
  min-width: 72px;
  margin-top: 0;
  height: 32px;
  font-size: 12px;
  padding: 0 12px;
}

/* 推荐关注样式 */
.users-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.user-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 12px;
  transition: all 0.3s ease;
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.user-item:hover {
  background: rgba(var(--color-primary-rgb), 0.05);
  border-color: rgba(var(--color-primary-rgb), 0.2);
  box-shadow: 0 4px 12px rgba(var(--color-primary-rgb), 0.1);
  transform: translateY(-1px);
}

.user-avatar {
  transition: transform 0.2s ease;
  cursor: pointer;
}

.user-avatar:hover {
  transform: scale(1.05);
}

.user-info {
  flex: 1;
  text-align: left;
  min-width: 0;
}

.user-name {
  margin: 0 0 4px 0;
  font-weight: 600;
  font-size: 14px;
  color: var(--color-text-primary);
  cursor: pointer;
  transition: color 0.2s ease;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-name:hover {
  color: var(--color-primary);
}

.user-fans {
  margin: 0;
  font-size: 12px;
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  gap: 4px;
}

.user-fans::before {
  content: '';
  display: inline-block;
  width: 8px;
  height: 8px;
  background: var(--color-text-secondary);
  border-radius: 50%;
  opacity: 0.5;
}

/* 音乐节样式 */
.festivals-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.festival-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.festival-item:hover {
  background: rgba(var(--color-primary-rgb), 0.1);
  transform: translateX(4px);
}

.event-date {
  display: flex;
  flex-direction: column;
  align-items: center;
  background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-warning) 100%);
  color: var(--color-text-on-primary);
  padding: 8px;
  border-radius: 6px;
  min-width: 50px;
  flex-shrink: 0;
}

.event-date .month {
  font-size: 11px;
  font-weight: 500;
}

.event-date .day {
  font-size: 16px;
  font-weight: 700;
}

.event-info {
  flex: 1;
  text-align: left;
}

.event-name {
  margin: 0 0 4px 0;
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.event-artist {
  margin: 0 0 4px 0;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.event-price {
  margin: 0;
  font-size: 12px;
  color: var(--color-primary);
  font-weight: 500;
}

.empty-events {
  text-align: center;
  padding: 30px 0;
  color: var(--color-text-secondary);
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 16px;
  opacity: 0.5;
}

.loading-spinner {
  text-align: center;
  padding: 20px 0;
  color: var(--color-text-secondary);
}

.event-location {
  margin: 0;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.ticket-btn {
  white-space: nowrap;
  font-size: 12px;
  padding: 6px 10px;
  height: 30px;
  background: var(--color-primary);
  color: var(--color-text-on-primary);
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 40px;
}

.ticket-btn.soldout {
  background: var(--glass-bg-white);
  color: var(--color-text-secondary);
  border: 1px solid var(--color-border);
}

.ticket-btn:hover:not(.soldout) {
  background: var(--color-primary-dark);
  color: var(--color-text-on-primary);
}

/* 热门话题样式 */
.topics-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.topic-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  gap: 12px;
}

.topic-item:hover {
  background: rgba(var(--color-primary-rgb), 0.1);
}

/* 排名数字样式 */
.topic-rank {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-on-primary);
  flex-shrink: 0;
  background-color: var(--color-text-secondary);
}

/* 前三名特殊颜色 */
.topic-rank.rank-1 {
  background-color: var(--color-error);
  /* 红色 - 第1名 */
}

.topic-rank.rank-2 {
  background-color: var(--color-warning);
  /* 橙色 - 第2名 */
}

.topic-rank.rank-3 {
  background-color: var(--color-accent);
  /* 黄色 - 第3名 */
  color: var(--color-text-primary);
}

.topic-info {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  flex: 1;
}

.topic-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-primary);
  margin-bottom: 4px;
}

.topic-stats {
  font-size: 11px;
  color: var(--color-text-secondary);
}

.topic-arrow {
  color: var(--color-text-tertiary);
  font-size: 14px;
}

.topic-item:hover .topic-arrow {
  color: var(--color-primary);
  transform: translateX(2px);
}

/* 快速入口样式 */
.action-buttons {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.action-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 8px;
  transition: all 0.2s;
  cursor: pointer;
  background: var(--glass-bg-white);
  color: var(--color-text-primary);
  font-size: 13px;
}

.action-btn:hover {
  background: rgba(var(--color-primary-rgb), 0.1);
  color: var(--color-primary);
  transform: translateY(-2px);
}

/* 动态卡片样式 */
.posts-container {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.post-card {
  background: var(--glass-bg-white);
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(var(--color-primary-rgb), 0.1);
  transition: all 0.3s;
  cursor: pointer;
  position: relative;
  text-align: left;
}

.post-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 25px rgba(var(--color-primary-rgb), 0.2);
}

/* 举报标记样式 */
.report-badge {
  position: absolute;
  top: 10px;
  left: 10px;
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.2);
  color: var(--color-error);
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  display: flex;
  align-items: center;
  gap: 4px;
  z-index: 10;
}

.report-badge i {
  font-size: 14px;
}

/* 被举报帖子的特殊样式 */
.reported-post {
  opacity: 0.8;
  border-left: 4px solid var(--color-error);
}

.reported-post:hover {
  opacity: 1;
}

.business-post {
  border-left: 4px solid var(--color-warning);
}

.musician-post {
  border-left: 4px solid var(--color-primary);
}

.band-post {
  border-left: 4px solid var(--color-accent);
}

/* 音频播放器样式 */
.post-audio {
  margin: 10px 0;
}

.audio-player {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: var(--glass-bg-white-light);
  border-radius: 8px;
}

.audio-icon {
  font-size: 24px;
  color: var(--color-primary);
}

.audio-info {
  flex: 1;
}

.audio-title {
  font-weight: 500;
  margin-bottom: 6px;
  font-size: 14px;
  color: var(--color-text-primary);
}

.audio-controls {
  display: flex;
  align-items: center;
  gap: 12px;
}

.audio-duration {
  color: var(--color-text-secondary);
  font-size: 12px;
}

/* 原有的样式保持不变 */
.post-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 14px;
}

.user-info {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.user-avatar {
  flex-shrink: 0;
}

.user-details {
  text-align: left;
}

.username {
  margin: 0 0 4px 0;
  font-weight: 600;
  font-size: 15px;
  color: var(--color-text-primary);
}

.user-tags {
  display: flex;
  gap: 4px;
  margin-bottom: 4px;
}

.user-tag {
  background: var(--glass-bg-white-light);
  color: var(--color-text-secondary);
  font-size: 11px;
  padding: 2px 6px;
  border-radius: 10px;
}

.post-time {
  color: var(--color-text-secondary);
  font-size: 11px;
}

.post-actions {
  color: var(--color-text-secondary);
  cursor: pointer;
}

/* 删除选项样式 */
.delete-option {
  color: var(--color-error) !important;
}

.delete-option:hover {
  background-color: rgba(239, 68, 68, 0.1) !important;
}

.post-content {
  margin-bottom: 14px;
}

.post-text {
  margin: 0 0 14px 0;
  line-height: 1.6;
  text-align: left;
  color: var(--color-text-primary);
  font-size: 14px;
}

.shared-product-preview {
  margin: 10px 0;
}

.product-preview-card {
  display: flex;
  padding: 12px;
  background: var(--glass-bg-white);
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  cursor: pointer;
  transition: all 0.3s ease;
}

.product-preview-card:hover {
  box-shadow: 0 4px 12px rgba(var(--color-primary-rgb), 0.15);
  transform: translateY(-2px);
}

.preview-image {
  width: 100px;
  height: 100px;
  object-fit: cover;
  border-radius: 4px;
  margin-right: 12px;
  transition: transform 0.3s ease;
}

.product-preview-card:hover .preview-image {
  transform: scale(1.05);
}

.preview-info {
  flex: 1;
  padding: 10px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  text-align: left;
}

.preview-name {
  font-weight: 500;
  margin-bottom: 6px;
  color: var(--color-text-primary);
  font-size: 14px;
}

.preview-price {
  color: var(--color-warning);
  font-weight: 600;
  margin-bottom: 10px;
  font-size: 14px;
}

.preview-actions {
  display: flex;
  gap: 6px;
}

.post-topics {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 10px 0;
}

.topic-tag {
  cursor: pointer;
  font-size: 12px;
}

.post-images {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 10px 0;
}

.image-item {
  position: relative;
  border-radius: 6px;
  overflow: hidden;
  background: var(--color-bg-light);
}

.image-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.image-item.single {
  width: 100%;
  max-height: 350px;
}

.image-item.double {
  width: calc(50% - 3px);
  height: 180px;
}

.image-item.triple {
  width: calc(33.333% - 4px);
  height: 140px;
}

.image-item.multiple {
  width: calc(25% - 4.5px);
  height: 110px;
}

.image-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-on-primary);
  opacity: 0;
  transition: opacity 0.3s;
  cursor: pointer;
}

.image-item:hover .image-overlay {
  opacity: 1;
}

.post-location {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--color-text-secondary);
  font-size: 13px;
  margin-top: 10px;
}

/* 合并后的互动操作栏样式 */
.post-actions-bar {
  display: flex;
  justify-content: space-around;
  padding: 12px 0;
  border-top: 1px solid var(--glass-border);
  border-bottom: 1px solid var(--color-border-light);
  margin-top: 10px;
}

.action-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px;
  font-size: 13px;
  color: var(--color-text-tertiary);
  cursor: pointer;
  border-radius: 6px;
  transition: all 0.2s;
  flex: 1;
  justify-content: center;
}

.action-item:hover {
  background: var(--color-bg-light);
  color: var(--color-primary);
}

.action-item.active {
  color: var(--color-accent);
}

.action-item.active svg.text-red-500 {
  color: var(--color-error) !important;
  fill: var(--color-error) !important;
}

.action-count {
  font-size: 13px;
  font-weight: 500;
}

/* 评论区域样式更新 */
.comments-section {
  margin-top: 14px;
  border-top: 1px solid var(--color-border);
  padding-top: 14px;
  text-align: left;
}

/* 无评论提示 */
.no-comments {
  text-align: center;
  padding: 20px;
  color: var(--color-text-secondary);
  font-size: 13px;
  border-bottom: 1px solid var(--color-border-light);
  margin-bottom: 14px;
}

.comment-item {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
}

.comment-avatar {
  flex-shrink: 0;
}

.comment-content {
  flex: 1;
  background: var(--glass-bg-white-light);
  padding: 10px;
    border-radius: 10px;
    border: 1px solid var(--color-border);
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.comment-actions {
  display: flex;
  gap: 10px;
}

.comment-delete {
  color: var(--color-text-secondary);
  cursor: pointer;
  font-size: 14px;
  transition: color 0.2s;
}

.comment-delete:hover {
  color: var(--color-error);
}

.comment-actions {
  display: flex;
  gap: 10px;
}

.comment-delete {
  color: var(--color-text-secondary);
  cursor: pointer;
  font-size: 14px;
  transition: color 0.2s;
}

.comment-delete:hover {
  color: var(--color-error);
}

.comment-user {
  font-weight: 500;
  font-size: 13px;
  color: var(--color-text-primary);
}

.comment-time {
  color: var(--color-text-secondary);
  font-size: 11px;
}

.comment-like {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--color-text-secondary);
  font-size: 11px;
  cursor: pointer;
  transition: color 0.2s;
  padding: 4px;
  border-radius: 4px;
}

.comment-like:hover {
  color: var(--color-primary);
  background: rgba(var(--color-primary-rgb), 0.1);
}

.comment-like .liked {
  color: var(--color-primary);
}

.comment-text {
  margin: 0 0 6px 0;
  font-size: 13px;
  line-height: 1.5;
  color: var(--color-text-primary);
}

.comment-actions {
  font-size: 11px;
}

.reply-btn {
  color: var(--color-primary);
  cursor: pointer;
  transition: color 0.2s;
}

.reply-btn:hover {
  color: var(--color-primary-hover);
}

/* 图片评论样式 */
.comment-images {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.comment-image {
  width: 80px;
  height: 80px;
  object-fit: cover;
  border-radius: 4px;
  cursor: pointer;
  transition: transform 0.2s;
}

.comment-image:hover {
  transform: scale(1.05);
}

.replies-list {
  margin-top: 10px;
  padding-left: 20px;
}

.reply-item {
  display: flex;
  gap: 6px;
  margin-bottom: 6px;
}

.reply-avatar {
  flex-shrink: 0;
}

.reply-content {
  flex: 1;
  background: var(--glass-bg-white);
  padding: 6px 10px;
  border-radius: 6px;
  font-size: 12px;
  border: 1px solid var(--color-border);
}

.reply-user {
  font-weight: 500;
  margin-right: 4px;
  color: var(--color-text-primary);
}

.reply-text {
  color: var(--color-text-secondary);
}

.reply-time {
  display: block;
  margin-top: 2px;
  color: var(--color-text-secondary);
  font-size: 10px;
}

.reply-delete {
  color: var(--color-text-secondary);
  cursor: pointer;
  font-size: 12px;
  margin-left: 8px;
  transition: color 0.2s;
}

.reply-delete:hover {
  color: var(--color-error);
}

.reply-delete {
  color: var(--color-text-secondary);
  cursor: pointer;
  font-size: 12px;
  margin-left: 8px;
  transition: color 0.2s;
}

.reply-delete:hover {
  color: var(--color-error);
}

.view-more-comments {
  margin: 6px 0 14px 0;
  text-align: left;
}

.view-more-btn {
  color: var(--color-primary);
  font-size: 12px;
  cursor: pointer;
  transition: color 0.2s;
}

.view-more-btn:hover {
  color: var(--color-primary-hover);
}

.add-comment {
  margin-top: 14px;
}

.comment-input-wrapper {
  display: flex;
  gap: 8px;
  align-items: center;
}

.comment-input {
  flex: 1;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  padding: 8px 12px;
  font-size: 13px;
  outline: none;
  transition: border-color 0.2s;
  background: var(--glass-bg-white);
  color: var(--color-text-primary);
}

.comment-input:focus {
  border-color: var(--color-primary);
}

.comment-input::placeholder {
  color: var(--color-text-tertiary);
}

.send-btn {
  background: var(--color-primary);
  color: var(--color-text-on-primary);
  padding: 8px 16px;
  border-radius: 6px;
  font-size: 13px;
  cursor: pointer;
  transition: background 0.2s;
  border: none;
  font-weight: 600;
}

.reply-hint {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.cancel-reply {
  color: var(--color-primary);
  cursor: pointer;
  transition: color 0.2s;
}

.cancel-reply:hover {
  color: var(--color-primary-dark);
}

.send-btn:hover {
  background: var(--color-primary-dark);
}

/* 发布动态对话框样式更新 */
.post-dialog .dialog-content {
  text-align: left;
}

.post-textarea {
  margin-bottom: 14px;
}

.shared-product-card {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  margin-bottom: 14px;
  overflow: hidden;
}

.shared-product-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 10px;
  background: var(--color-bg-light);
  border-bottom: 1px solid var(--color-border-light);
  font-size: 13px;
}

.remove-btn {
  cursor: pointer;
  color: var(--color-text-tertiary);
  transition: color 0.2s;
}

.remove-btn:hover {
  color: var(--color-primary);
}

.shared-product-content {
  display: flex;
  gap: 10px;
  padding: 10px;
}

.product-image {
  width: 70px;
  height: 70px;
  object-fit: cover;
  border-radius: 4px;
}

.product-info {
  flex: 1;
}

.product-name {
  font-weight: 500;
  margin-bottom: 6px;
  color: var(--color-text-primary);
  font-size: 14px;
}

.product-price {
  color: var(--color-primary);
  font-weight: 600;
  margin-bottom: 10px;
  font-size: 14px;
}

.post-options {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
}

.option-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
  font-size: 12px;
  padding: 6px 10px;
  background: var(--color-bg-light);
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
}

.option-btn:hover:not(.disabled) {
  background: var(--color-primary);
  color: var(--color-text-on-primary);
}

.option-btn.disabled {
  background: var(--glass-bg-white-light);
  color: var(--color-text-disabled);
  cursor: not-allowed;
}

.topic-selector {
  margin-top: 14px;
}

.topic-search {
  margin-bottom: 10px;
}

.suggested-topics {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.suggested-topic {
  background: var(--color-bg-light);
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.suggested-topic:hover {
  background: var(--color-primary);
  color: var(--color-text-on-primary);
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.dialog-btn {
  padding: 8px 16px;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 14px;
}

.dialog-btn.cancel {
  background: var(--color-bg-light);
  color: var(--color-text-tertiary);
}

.dialog-btn.cancel:hover {
  background: var(--glass-bg-white-light);
}

.dialog-btn.publish {
  background: var(--color-primary);
  color: var(--color-text-on-primary);
}

.dialog-btn.publish:hover:not(.loading) {
  background: var(--color-primary-dark);
}

.dialog-btn.publish.loading {
  background: var(--glass-bg-white-light);
  cursor: not-allowed;
}

/* 商品选择器对话框样式更新 */
.product-selector-dialog .product-selector {
  height: 450px;
  display: flex;
  flex-direction: column;
}

.search-input {
  margin-bottom: 14px;
}

.product-selector .product-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.product-selector .product-item {
  width: calc(50% - 6px);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  overflow: hidden;
  padding: 10px;
  box-sizing: border-box;
  cursor: pointer;
  transition: all 0.2s;
}

.product-selector .product-item:hover {
  border-color: var(--color-primary);
  box-shadow: 0 2px 6px rgba(var(--color-primary-rgb), 0.2);
}

.product-selector .product-img {
  width: 100%;
  height: 100px;
  margin-bottom: 6px;
  object-fit: cover;
}

.product-details {
  text-align: left;
}

.product-details .product-name {
  font-size: 13px;
  margin-bottom: 4px;
}

.product-details .product-price {
  font-size: 14px;
  margin-bottom: 4px;
}

.product-sales {
  font-size: 11px;
  color: var(--color-text-tertiary);
  margin: 4px 0;
}

.product-tags {
  display: flex;
  gap: 4px;
  margin-top: 6px;
}

.hot-tag {
  background: var(--color-primary);
  color: white;
  padding: 2px 4px;
  border-radius: 2px;
  font-size: 10px;
}

.discount-tag {
  background: var(--color-warning);
  color: white;
  padding: 2px 4px;
  border-radius: 2px;
  font-size: 10px;
}

.empty-products {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: var(--color-text-tertiary);
}

.empty-icon {
  font-size: 40px;
  margin-bottom: 12px;
  opacity: 0.5;
}

/* 收藏选择对话框样式 */
.collection-dialog .collection-selector {
  padding: 10px 0;
}

.collection-options {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.collection-option {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid var(--color-border-light);
}

.collection-option:hover {
  background: var(--color-primary-light);
  border-color: var(--color-primary);
}

.collection-option i {
  font-size: 18px;
  color: var(--color-primary);
}

.collection-option span {
  font-size: 14px;
  font-weight: 500;
}

/* 举报对话框样式 */
.report-dialog .dialog-content {
  text-align: left;
}

.report-target-info {
  padding: 15px;
  background: var(--color-bg-light);
  border-radius: 8px;
  margin-bottom: 20px;
  border: 1px solid var(--color-border-light);
}

.target-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.target-avatar {
  flex-shrink: 0;
}

.target-details {
  flex: 1;
}

.target-name {
  font-weight: 600;
  font-size: 14px;
  color: var(--color-text-primary);
  margin-bottom: 2px;
}

.target-type {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.target-preview {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--glass-border);
}

.preview-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.5;
  color: var(--color-text-secondary);
  max-height: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.report-reason-section {
  margin-bottom: 20px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--color-text-primary);
}

.reason-options {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.reason-option {
  padding: 8px 16px;
  border: 1px solid var(--color-border);
  border-radius: 20px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
  background: var(--glass-bg-white);
}

.reason-option:hover {
  border-color: var(--color-primary);
  background: var(--color-primary-light);
}

.reason-option.active {
  border-color: var(--color-primary);
  background: var(--color-primary);
  color: var(--color-text-on-primary);
}

.custom-reason {
  margin-top: 15px;
}

.additional-reason {
  margin-top: 15px;
}

.validation-tip {
  font-size: 12px;
  color: var(--color-error);
  margin-top: 4px;
}

.report-status {
  margin-top: 15px;
  padding: 10px;
  border-radius: 6px;
  font-size: 13px;
}

.already-reported {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--color-warning);
  background: rgba(255, 152, 0, 0.1);
  padding: 8px 12px;
  border-radius: 4px;
}

.others-reported {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--color-info);
  background: rgba(var(--color-primary-rgb), 0.1);
  padding: 8px 12px;
  border-radius: 4px;
}

.report-tips {
  padding: 15px;
  background: var(--color-bg-light);
  border-radius: 8px;
  font-size: 12px;
  color: var(--color-text-secondary);
  border-left: 4px solid var(--color-info);
}

.report-tips p {
  margin: 4px 0;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .community-content {
    flex-direction: column;
  }
  
  .right-column {
    flex: none;
    width: 100%;
    position: static;
  }
}

@media (max-width: 768px) {
  .community-container {
    padding: 16px;
  }
  
  .feed-category-tabs {
    flex-direction: column;
    gap: 12px;
  }
  
  .tabs-container {
    flex-wrap: wrap;
  }
  
  .tab-item {
    flex: 1 0 33%;
    min-width: 120px;
  }
  
  .post-card {
    padding: 16px;
  }
  
  .post-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }
  
  .post-actions-bar {
    flex-wrap: wrap;
    gap: 8px;
  }
  
  .action-item {
    flex: 1;
    min-width: 80px;
    justify-content: center;
  }
  
  .sidebar-section {
    padding: 14px;
  }
  
  .user-item, .festival-item, .topic-item {
    padding: 8px;
  }
  
  .event-date {
    min-width: 45px;
    padding: 6px;
  }
  
  .event-date .day {
    font-size: 14px;
  }
  
  /* 举报对话框响应式 */
  .report-dialog {
    width: 90% !important;
    max-width: 500px;
  }
  
  .reason-options {
    flex-direction: column;
  }
  
  .reason-option {
    width: 100%;
    text-align: center;
  }
}

@media (max-width: 480px) {
  .community-container {
    padding: 12px;
  }
  
  .tabs-container {
    flex-direction: column;
  }
  
  .tab-item {
    flex: none;
    justify-content: flex-start;
    padding: 12px 16px;
  }
  
  .user-info {
    flex-direction: column;
    align-items: flex-start;
    text-align: left;
  }
  
  .post-images .image-item.double,
  .post-images .image-item.triple,
  .post-images .image-item.multiple {
    width: 100%;
    height: 200px;
  }
  
  .post-actions-bar {
    flex-wrap: wrap;
    gap: 12px;
  }
  
  /* 举报对话框响应式 */
  .target-header {
    flex-direction: column;
    text-align: center;
  }
  
  .target-avatar {
    margin-bottom: 10px;
  }
}

/* 新增：操作按钮容器样式 */
.action-buttons {
  display: flex;
  gap: 8px;
}

.refresh-btn {
  background: var(--glass-bg-white);
  border-color: var(--color-border);
}

.refresh-btn:hover {
  background: var(--glass-bg-white-light);
  border-color: var(--color-primary);
  color: var(--color-primary);
}

/* 话题详情对话框样式 */
.topic-dialog .el-dialog__header {
  background: var(--gradient-primary);
  padding: 24px;
  border-radius: 12px 12px 0 0;
}

.topic-dialog .el-dialog__title {
  color: white;
  font-size: 18px;
  font-weight: 600;
}

.topic-dialog .el-dialog__headerbtn .el-dialog__close {
  color: white;
  font-size: 20px;
}

.topic-dialog .el-dialog__headerbtn .el-dialog__close:hover {
  color: rgba(255, 255, 255, 0.8);
}

.topic-dialog .el-dialog__body {
  padding: 32px;
  text-align: left;
}

.topic-dialog-content {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.topic-info h3 {
  margin: 0 0 8px 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.topic-stats {
  display: flex;
  gap: 20px;
  padding: 12px 16px;
  background: var(--glass-bg-white);
  border-radius: 8px;
  border: 1px solid var(--color-border-light);
  font-size: 14px;
  color: var(--color-text-secondary);
}

.topic-stats span {
  position: relative;
}

.topic-stats span + span:before {
  content: '';
  position: absolute;
  left: -10px;
  top: 50%;
  transform: translateY(-50%);
  width: 1px;
  height: 14px;
  background-color: var(--color-border-light);
}

.topic-description {
  padding: 20px;
  background: var(--glass-bg-white-light);
  border-radius: 10px;
  border-left: 4px solid var(--color-primary);
  line-height: 1.7;
  color: var(--color-text-primary);
  font-size: 14px;
}

.topic-description p {
  margin: 0 0 12px 0;
}

.topic-description p:last-child {
  margin-bottom: 0;
}

.loading-state {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
  color: var(--color-text-secondary);
}

.loading-state i {
  margin-right: 8px;
  font-size: 16px;
}

.post-preview-section {
  margin-bottom: 20px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--color-text-primary);
}

.post-preview-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.post-preview-item {
  padding: 12px;
  background: var(--glass-bg-white);
  border-radius: 8px;
  border: 1px solid var(--color-border-light);
  cursor: pointer;
  transition: all 0.2s;
}

.post-preview-item:hover {
  border-color: var(--color-primary);
  box-shadow: 0 2px 8px rgba(var(--color-primary-rgb), 0.1);
  transform: translateY(-1px);
}

.post-preview-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.post-preview-avatar {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  overflow: hidden;
}

.post-preview-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.post-preview-username {
  font-size: 12px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.post-preview-time {
  font-size: 10px;
  color: var(--color-text-secondary);
}

.post-preview-content {
  font-size: 13px;
  line-height: 1.4;
  color: var(--color-text-primary);
  margin-bottom: 8px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.post-preview-topics {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.post-preview-topic {
  font-size: 11px;
  color: var(--color-primary);
  background: rgba(var(--color-primary-rgb), 0.1);
  padding: 2px 6px;
  border-radius: 10px;
}

.post-preview-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 11px;
  color: var(--color-text-tertiary);
  margin-top: 8px;
}

.action-count {
  display: flex;
  align-items: center;
  gap: 4px;
}

/* 活动详情弹窗样式 */
.event-dialog .el-dialog {
  border-radius: 16px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.15);
  overflow: hidden;
}

.event-dialog .el-dialog__header {
  background: var(--gradient-primary);
  color: var(--color-text-on-primary);
  padding: 20px 24px;
  margin: 0;
}

.event-dialog .el-dialog__title {
  color: var(--color-text-on-primary);
  font-size: 18px;
  font-weight: 600;
}

.event-dialog .el-dialog__headerbtn {
  top: 20px;
  right: 24px;
}

.event-dialog .el-dialog__headerbtn .el-dialog__close {
  color: white;
  font-size: 18px;
}

.event-dialog .el-dialog__body {
  padding: 0;
  max-height: 70vh;
  overflow-y: auto;
}

.event-detail {
  padding: 24px;
}

/* 详情头部布局 */
.detail-header {
  display: flex;
  gap: 24px;
  margin-bottom: 24px;
}

.detail-image {
  flex: 0 0 300px;
}

.detail-img {
  width: 100%;
  height: 200px;
  border-radius: 12px;
  object-fit: cover;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transition: transform 0.3s ease;
}

.detail-img:hover {
  transform: scale(1.02);
}

.detail-info {
  flex: 1;
  min-width: 0;
}

.detail-title {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text-primary);
  line-height: 1.3;
}

.detail-artist {
  margin: 0 0 20px 0;
  font-size: 16px;
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-artist i {
  color: var(--color-primary);
  font-size: 18px;
}

/* 详情元数据 */
.detail-meta {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-bottom: 24px;
}

.meta-item {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.meta-item i {
  color: var(--color-primary);
  font-size: 18px;
  margin-top: 2px;
  flex-shrink: 0;
}

.meta-label {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-bottom: 4px;
  font-weight: 500;
}

.meta-value {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.meta-subvalue {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-top: 2px;
}

/* 操作按钮区域 */
.detail-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.detail-actions .el-button {
  border-radius: 8px;
  padding: 10px 20px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.detail-actions .el-button i {
  margin-right: 6px;
}

.interest-btn {
  min-width: 120px;
}

/* 标签页内容 */
.detail-content {
  border-top: 1px solid var(--glass-border);
  padding-top: 24px;
}

.tab-content {
  padding: 16px 0;
}

.tab-content h3 {
  margin: 0 0 12px 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
  padding-bottom: 8px;
  border-bottom: 1px solid var(--color-border-light);
}

.event-description {
  line-height: 1.6;
  color: var(--color-text-secondary);
  margin-bottom: 20px;
  font-size: 14px;
}

.notice-list {
  padding-left: 20px;
  color: var(--color-text-secondary);
  font-size: 14px;
}

.notice-list li {
  margin-bottom: 8px;
  line-height: 1.5;
}

/* 讨论区样式 */


/* 响应式设计 */
@media (max-width: 768px) {
  .topic-dialog {
    width: 90% !important;
  }
  
  .topic-stats-section {
    flex-direction: column;
    gap: 12px;
  }
  
  .stat-item {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 8px 0;
    border-bottom: 1px solid var(--color-border-light);
  }
  
  .stat-item:last-child {
    border-bottom: none;
  }
  
  /* 活动详情弹窗响应式 */
  .event-dialog .el-dialog {
    width: 95% !important;
    margin: 20px auto;
  }
  
  .detail-header {
    flex-direction: column;
    gap: 16px;
  }
  
  .detail-image {
    flex: none;
    width: 100%;
  }
  
  .detail-img {
    height: 180px;
  }
  
  .detail-actions {
    flex-direction: column;
  }
  
  .detail-actions .el-button {
    width: 100%;
    justify-content: center;
  }
  
  .comment-input-wrapper {
    flex-direction: column;
    gap: 8px;
  }
  
  .send-btn {
    width: 100%;
    text-align: center;
  }
}

/* 歌曲选择器样式 */
.song-selector-dialog .song-list {
  max-height: 400px;
  overflow-y: auto;
  margin-top: 10px;
}
.song-item {
  display: flex;
  align-items: center;
  padding: 10px;
  border-bottom: 1px solid var(--color-border-light);
  cursor: pointer;
  transition: background 0.2s;
}
.song-item:hover {
  background: rgba(108, 92, 231, 0.05);
}
.song-cover {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  object-fit: cover;
  margin-right: 12px;
}
.song-info {
  flex: 1;
}
.song-name {
  font-weight: 500;
  font-size: 14px;
  color: var(--color-text-primary);
}
.song-artist {
  font-size: 12px;
  color: var(--color-text-secondary);
}
.empty-songs {
  text-align: center;
  padding: 40px 0;
  color: var(--color-text-secondary);
}
.empty-songs i {
  font-size: 48px;
  margin-bottom: 10px;
  opacity: 0.5;
}

/* 歌曲卡片样式 */
.shared-song-preview {
  margin: 10px 0;
}
.song-preview-card {
  display: flex;
  padding: 12px;
  background: var(--glass-bg-white);
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}
.preview-image {
  width: 60px;
  height: 60px;
  border-radius: 4px;
  object-fit: cover;
  margin-right: 12px;
}
.preview-info {
  flex: 1;
}
.preview-name {
  font-weight: 500;
  font-size: 14px;
  color: var(--color-text-primary);
  margin-bottom: 4px;
}
.preview-artist {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-bottom: 8px;
}
.preview-actions {
  display: flex;
  gap: 8px;
}
</style>