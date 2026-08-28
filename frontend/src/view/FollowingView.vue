<template>
  <div class="following-container">
    <!-- 顶部导航 -->
    <div class="following-navbar">
      <div class="nav-left">
        <h1 class="page-title">我的关注</h1>
        <span class="page-subtitle">管理您关注的所有内容</span>
      </div>
      <div class="nav-right">
      </div>
    </div>

    <div class="following-content">
      <!-- 左侧边栏 -->
      <div class="left-sidebar">
        <!-- 关注统计 -->
        <div class="following-stats">
          <div class="stat-item" @click="activeTab = 'users'">
            <div class="stat-icon user-following">
              <i class="el-icon-user"></i>
            </div>
            <div class="stat-info">
              <span class="stat-value">{{ stats.followingUserCount || 0 }}</span>
              <span class="stat-label">关注用户</span>
            </div>
          </div>
          <div class="stat-item" @click="activeTab = 'topics'">
            <div class="stat-icon topic-following">
              <i class="el-icon-chat-dot-round"></i>
            </div>
            <div class="stat-info">
              <span class="stat-value">{{ stats.followingTopicCount || 0 }}</span>
              <span class="stat-label">关注话题</span>
            </div>
          </div>
          <div class="stat-item" @click="activeTab = 'events'">
            <div class="stat-icon event-following">
              <i class="el-icon-date"></i>
            </div>
            <div class="stat-info">
              <span class="stat-value">{{ stats.followingEventCount || 0 }}</span>
              <span class="stat-label">关注活动</span>
            </div>
          </div>
          <div class="stat-item" @click="activeTab = 'followers'">
            <div class="stat-icon follower-following">
              <i class="el-icon-user-solid"></i>
            </div>
            <div class="stat-info">
              <span class="stat-value">{{ stats.followerUserCount || 0 }}</span>
              <span class="stat-label">我的粉丝</span>
            </div>
          </div>
        </div>

        <!-- 快速导航 -->
        <div class="quick-nav">
          <h3 class="section-title">快速导航</h3>
          <div class="nav-buttons">
            <el-button 
              icon="el-icon-s-promotion" 
              @click="$router.push('/community')"
              class="nav-btn"
            >
              社区首页
            </el-button>
            <el-button 
              icon="el-icon-search" 
              @click="openDiscoverDialog"
              class="nav-btn"
            >
              发现用户
            </el-button>
            <el-button 
              icon="el-icon-s-shop" 
              @click="$router.push('/mall')"
              class="nav-btn"
            >
              商家广场
            </el-button>
          </div>
        </div>
      </div>

      <!-- 主要内容区 -->
      <div class="main-content">
        <el-tabs v-model="activeTab" @tab-click="handleTabClick">
          <!-- 关注的用户 -->
          <el-tab-pane label="我的关注" name="users">
            <div class="tab-content">
              <div class="content-header">
                <h2>我的关注 <span class="count-badge">{{ followedUsers.length }}</span></h2>
                <div class="header-actions">
                  <el-input
                    v-model="userSearch"
                    placeholder="搜索用户名、邮箱..."
                    prefix-icon="el-icon-search"
                    class="search-input"
                    clearable
                    @keyup.enter="searchUsers"
                    @clear="handleSearchClear"
                  ></el-input>
                  <el-button 
                    size="small" 
                    icon="el-icon-search"
                    @click="searchUsers"
                    class="search-btn"
                    :loading="searching"
                  >
                    搜索
                  </el-button>
                  <el-button 
                    size="small" 
                    icon="el-icon-refresh"
                    @click="resetSearch"
                    class="search-btn"
                    v-if="showResetSearch"
                  >
                    重置
                  </el-button>
                </div>
              </div>
              
              <div v-if="loading && activeTab === 'users'" class="loading-state">
                <i class="el-icon-loading"></i>
                <span>加载中...</span>
              </div>
              
              <div v-else>
                <!-- 搜索结果提示 -->
                <div v-if="isSearchMode" class="search-tips">
                  <div class="search-results-info">
                    <i class="el-icon-search"></i>
                    <span>全局搜索 "{{ userSearch }}" 的结果 ({{ filteredUsers.length }} 个)</span>
                    <el-button 
                      size="mini" 
                      type="text" 
                      @click="resetSearch"
                      class="clear-search-btn"
                    >
                      返回关注列表
                    </el-button>
                  </div>
                </div>
                
                <div class="users-grid">
                  <div 
                    v-for="user in filteredUsers" 
                    :key="user.id"
                    class="user-card"
                  >
                    <div class="user-header">
                      <el-avatar :size="60" :src="user.avatarUrl" class="user-avatar"></el-avatar>
                      <div class="user-info">
                        <h3 class="user-name">{{ user.username }}</h3>
                        <p class="user-type">{{ getUserTypeText(user.userType) }}</p>
                        <p class="user-email">{{ user.email }}</p>
                        <div class="user-tags">
                          <el-tag 
                            v-if="user.isMutual"
                            size="mini"
                            type="success"
                          >
                            <i class="el-icon-check"></i> 互相关注
                          </el-tag>
                          <el-tag 
                            v-else
                            size="mini"
                            type="info"
                          >
                            <i class="el-icon-user"></i> 已关注
                          </el-tag>
                          <!-- 消息限制提示 -->
                          <el-tag 
                            v-if="!user.isMutual"
                            size="mini"
                            type="warning"
                            class="message-limit-tag"
                          >
                            <i class="el-icon-chat-dot-round"></i> 限5条消息
                          </el-tag>
                        </div>
                      </div>
                    </div>
                    
                    <div class="user-stats">
                      <div class="stat">
                        <i class="el-icon-time"></i>
                        <span class="stat-label">关注于</span>
                        <span class="stat-value">{{ formatDate(user.followTime) }}</span>
                      </div>
                      <!-- 消息统计 -->
                      <div class="stat" v-if="user.messageStats">
                        <i class="el-icon-chat-dot-round"></i>
                        <span class="stat-label">已发消息</span>
                        <span class="stat-value">{{ user.messageStats.sentCount || 0 }} / 5</span>
                      </div>
                    </div>

                    <div class="user-actions">
                      <el-button 
                        size="small" 
                        type="primary" 
                        icon="el-icon-chat-dot-round"
                        @click="openChat(user)"
                        class="action-btn"
                        :disabled="!user.isMutual && (user.messageStats?.sentCount || 0) >= 5"
                        :title="getChatButtonTitle(user)"
                      >
                        {{ getChatButtonText(user) }}
                      </el-button>

                      <template v-if="user.followTime">
                        <el-button 
                          size="small" 
                          type="danger" 
                          plain
                          @click="unfollowUser(user)"
                          class="unfollow-btn"
                          :loading="user.unfollowing"
                        >
                          取消关注
                        </el-button>
                      </template>
                      <template v-else>
                        <el-button 
                          size="small" 
                          type="success" 
                          plain
                          @click="followUser(user)"
                          class="follow-btn"
                          :loading="user.following"
                        >
                          关注
                        </el-button>
                      </template>
                    </div>
                  </div>
                </div>

                <div v-if="filteredUsers.length === 0" class="empty-state">
                  <div class="empty-content">
                    <template v-if="isSearchMode">
                      <i class="el-icon-search empty-icon"></i>
                      <h3>未找到匹配的用户</h3>
                      <p>没有找到与 "{{ userSearch }}" 匹配的用户</p>
                      <el-button 
                        type="primary" 
                        icon="el-icon-refresh" 
                        @click="resetSearch"
                        class="empty-btn"
                      >
                        返回关注列表
                      </el-button>
                    </template>
                    <template v-else>
                      <i class="el-icon-user-solid empty-icon"></i>
                      <h3>暂无我的关注</h3>
                      <p>去社区发现更多有趣的音乐爱好者</p>
                      <el-button 
                        type="primary" 
                        icon="el-icon-s-promotion" 
                        @click="$router.push('/community')"
                        class="empty-btn"
                      >
                        去社区看看
                      </el-button>
                    </template>
                  </div>
                </div>
              </div>
            </div>
          </el-tab-pane>

          <!-- 关注的话题 -->
          <el-tab-pane label="关注的话题" name="topics">
            <div class="tab-content">
              <div class="content-header">
                <h2>关注的话题 <span class="count-badge">{{ followedTopics.length }}</span></h2>
                <div class="header-actions">
                  <el-input
                    v-model="topicSearch"
                    placeholder="搜索话题..."
                    prefix-icon="el-icon-search"
                    class="search-input"
                    clearable
                    @keyup.enter="handleTopicSearch"
                    @clear="handleTopicSearchClear"
                  ></el-input>
                  <el-button 
                    size="small" 
                    icon="el-icon-search"
                    @click="handleTopicSearch"
                    class="search-btn"
                  >
                    搜索
                  </el-button>
                </div>
              </div>
              
              <div v-if="loading && activeTab === 'topics'" class="loading-state">
                <i class="el-icon-loading"></i>
                <span>加载中...</span>
              </div>
              
              <div v-else>
                <div class="topics-grid">
                  <div 
                    v-for="topic in filteredTopics" 
                    :key="topic.id"
                    class="topic-card"
                  >
                    <div class="topic-header">
                      <div class="topic-image" v-if="topic.coverImage">
                        <img :src="topic.coverImage" :alt="topic.title" class="topic-img">
                      </div>
                      <div class="topic-info">
                        <h3 class="topic-title">#{{ topic.title }}</h3>
                        <p class="topic-description">{{ topic.description }}</p>
                        <div class="topic-tags">
                          <el-tag 
                            v-for="tag in topic.tags" 
                            :key="tag"
                            size="mini"
                            class="topic-tag"
                          >
                            {{ tag }}
                          </el-tag>
                        </div>
                      </div>
                    </div>
                    
                    <div class="topic-stats">
                      <div class="stat">
                        <i class="el-icon-time"></i>
                        <span class="stat-label">关注于</span>
                        <span class="stat-value">{{ formatDate(topic.followTime) }}</span>
                      </div>
                    </div>

                    <div class="topic-actions">
                      <el-tag 
                        v-if="topic.isHot"
                        size="mini"
                        type="danger"
                        class="hot-tag"
                      >
                        热门
                      </el-tag>
                      <el-tag 
                        v-if="topic.isNew"
                        size="mini"
                        type="success"
                        class="new-tag"
                      >
                        最新
                      </el-tag>
                      <el-button 
                        size="small" 
                        type="primary"
                        @click="viewTopic(topic)"
                        class="action-btn"
                      >
                        查看详情
                      </el-button>
                      <el-button 
                        size="small" 
                        type="danger" 
                        plain
                        @click="unfollowTopic(topic)"
                        class="unfollow-btn"
                        :loading="topic.unfollowing"
                      >
                        取消关注
                      </el-button>
                    </div>
                  </div>
                </div>

                <div v-if="filteredTopics.length === 0" class="empty-state">
                  <div class="empty-content">
                    <i class="el-icon-chat-dot-round empty-icon"></i>
                    <h3>暂无关注的话题</h3>
                    <p>去热门话题页面发现更多有趣的话题</p>
                    <el-button 
                      type="primary" 
                      icon="el-icon-s-promotion" 
                      @click="$router.push('/hot-topics')"
                      class="empty-btn"
                    >
                      去热门话题页面
                    </el-button>
                  </div>
                </div>
              </div>
            </div>
          </el-tab-pane>

          <!-- 关注的活动 -->
          <el-tab-pane label="关注的活动" name="events">
            <div class="tab-content">
              <div class="content-header">
                <h2>关注的活动 <span class="count-badge">{{ followedEvents.length }}</span></h2>
                <div class="header-actions">
                  <el-input
                    v-model="eventSearch"
                    placeholder="搜索活动名称..."
                    prefix-icon="el-icon-search"
                    class="search-input"
                    clearable
                    @keyup.enter="handleEventSearch"
                    @clear="handleEventSearchClear"
                  ></el-input>
                  <el-button 
                    size="small" 
                    icon="el-icon-search"
                    @click="handleEventSearch"
                    class="search-btn"
                  >
                    搜索
                  </el-button>
                </div>
              </div>
              
              <div v-if="loading && activeTab === 'events'" class="loading-state">
                <i class="el-icon-loading"></i>
                <span>加载中...</span>
              </div>
              
              <div v-else>
                <div class="events-grid">
                  <div 
                    v-for="event in filteredEvents" 
                    :key="event.id"
                    class="event-card"
                  >
                    <div class="event-header">
                      <div class="event-image" v-if="event.coverImage">
                        <img :src="event.coverImage" :alt="event.title" class="event-img">
                      </div>
                      <div class="event-info">
                        <h3 class="event-title">{{ event.title }}</h3>
                        <p class="event-artist"><i class="el-icon-user"></i> {{ event.artist }}</p>
                        <p class="event-time"><i class="el-icon-time"></i> {{ formatDateTime(event.date) }}</p>
                        <p class="event-location"><i class="el-icon-location"></i> {{ event.venue }}{{ event.city ? ` · ${event.city}` : '' }}</p>
                        <div class="event-tags">
                          <el-tag 
                            size="mini"
                            type="info"
                          >
                            {{ getEventTypeText(event.type) }}
                          </el-tag>
                          <el-tag 
                            v-if="event.isFree"
                            size="mini"
                            type="success"
                          >
                            免费
                          </el-tag>
                          <el-tag 
                            v-else
                            size="mini"
                            type="warning"
                          >
                            ¥{{ event.minPrice }} - ¥{{ event.maxPrice }}
                          </el-tag>
                          <el-tag 
                            :type="getEventStatusType(event.status)"
                            size="mini"
                          >
                            {{ getEventStatusText(event.status) }}
                          </el-tag>
                        </div>
                      </div>
                    </div>
                    
                    <div class="event-stats">
                      <div class="stat">
                        <i class="el-icon-time"></i>
                        <span class="stat-label">关注于</span>
                        <span class="stat-value">{{ formatDate(event.followTime) }}</span>
                      </div>
                    </div>

                    <div class="event-actions">
                      <el-button 
                        size="small" 
                        type="primary"
                        @click="viewEvent(event)"
                        class="action-btn"
                      >
                        查看详情
                      </el-button>
                      <el-button 
                        size="small" 
                        type="danger" 
                        plain
                        @click="unfollowEvent(event)"
                        class="unfollow-btn"
                        :loading="event.unfollowing"
                      >
                        取消关注
                      </el-button>
                    </div>
                  </div>
                </div>

                <div v-if="filteredEvents.length === 0" class="empty-state">
                  <div class="empty-content">
                    <i class="el-icon-date empty-icon"></i>
                    <h3>暂无关注的活动</h3>
                    <p>去活动页面发现更多精彩活动</p>
                    <el-button 
                      type="primary" 
                      icon="el-icon-date" 
                      @click="$router.push('/events')"
                      class="empty-btn"
                    >
                      去活动页面
                    </el-button>
                  </div>
                </div>
              </div>
            </div>
          </el-tab-pane>
          
          <!-- 关注我的用户 -->
          <el-tab-pane label="关注我的" name="followers">
            <div class="tab-content">
              <div class="content-header">
                <h2>关注我的用户 <span class="count-badge">{{ followers.length }}</span></h2>
                <div class="header-actions">
                  <el-input
                    v-model="followerSearch"
                    placeholder="搜索粉丝..."
                    prefix-icon="el-icon-search"
                    class="search-input"
                    clearable
                    @keyup.enter="handleFollowerSearch"
                    @clear="handleFollowerSearchClear"
                  ></el-input>
                  <el-button 
                    size="small" 
                    icon="el-icon-search"
                    @click="handleFollowerSearch"
                    class="search-btn"
                  >
                    搜索
                  </el-button>
                </div>
              </div>
              
              <div v-if="loading && activeTab === 'followers'" class="loading-state">
                <i class="el-icon-loading"></i>
                <span>加载中...</span>
              </div>
              
              <div v-else>
                <div class="users-grid">
                  <div 
                    v-for="user in filteredFollowers" 
                    :key="user.id"
                    class="user-card"
                  >
                    <div class="user-header">
                      <el-avatar :size="60" :src="user.avatarUrl" class="user-avatar"></el-avatar>
                      <div class="user-info">
                        <h3 class="user-name">{{ user.username }}</h3>
                        <p class="user-type">{{ getUserTypeText(user.userType) }}</p>
                        <p class="user-email">{{ user.email }}</p>
                        <div class="user-tags">
                          <el-tag 
                            v-if="user.isMutual"
                            size="mini"
                            type="success"
                          >
                            <i class="el-icon-check"></i> 互相关注
                          </el-tag>
                          <el-tag 
                            v-else
                            size="mini"
                            type="info"
                          >
                            <i class="el-icon-user"></i> 关注了你
                          </el-tag>
                        </div>
                      </div>
                    </div>
                    
                    <div class="user-stats">
                      <div class="stat">
                        <i class="el-icon-time"></i>
                        <span class="stat-label">关注于</span>
                        <span class="stat-value">{{ formatDate(user.followTime) }}</span>
                      </div>
                    </div>

                    <div class="user-actions">
                      <el-button 
                        size="small" 
                        type="primary" 
                        icon="el-icon-chat-dot-round"
                        @click="openChat(user)"
                        class="action-btn"
                        :disabled="!user.isMutual"
                        :title="user.isMutual ? '发送消息' : '需要互相关注才能发送消息'"
                      >
                        发消息
                      </el-button>

                      <el-button 
                        size="small" 
                        type="success" 
                        plain
                        @click="followBack(user)"
                        class="action-btn"
                        :loading="user.following"
                        v-if="!user.isMutual"
                      >
                        <i class="el-icon-plus"></i> 回关
                      </el-button>
                      <el-button 
                        size="small" 
                        type="info"
                        plain
                        disabled
                        v-else
                      >
                        <i class="el-icon-check"></i> 已互关
                      </el-button>
                    </div>
                  </div>
                </div>

                <div v-if="filteredFollowers.length === 0" class="empty-state">
                  <div class="empty-content">
                    <i class="el-icon-user-solid empty-icon"></i>
                    <h3>暂无粉丝关注您</h3>
                    <p>去社区互动，吸引更多粉丝关注</p>
                    <el-button 
                      type="primary" 
                      icon="el-icon-s-promotion" 
                      @click="$router.push('/community')"
                      class="empty-btn"
                    >
                      去社区互动
                    </el-button>
                  </div>
                </div>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>
    
    <!-- 话题详情对话框 -->
    <el-dialog
      :title="selectedTopic?.title"
      :visible.sync="showTopicDialog"
      width="800px"
      class="topic-dialog"
    >
      <div v-if="topicLoading" class="loading-spinner">
        <i class="el-icon-loading"></i> 加载中...
      </div>
      <div v-else-if="selectedTopic" class="topic-detail">
        <div class="topic-info">
          <div class="topic-header">
            <h2 class="topic-title">#{{ selectedTopic.title }}</h2>
            <div class="topic-actions">
              <el-button 
                type="danger" 
                plain
                @click="unfollowTopic(selectedTopic)"
              >
                取消关注
              </el-button>
            </div>
          </div>
          <p class="topic-description">{{ selectedTopic.description }}</p>
          <div class="topic-stats-detailed">
          </div>
          <div class="topic-tags">
            <el-tag
              v-for="(tag, index) in selectedTopic.tags"
              :key="`${tag}-${index}`"
              size="mini"
              class="topic-tag"
            >
              {{ tag }}
            </el-tag>
          </div>
        </div>
      </div>
      <div v-else class="empty-detail">
        <p>暂无话题详情</p>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="showTopicDialog = false">关闭</el-button>
      </span>
    </el-dialog>
    
    <!-- 活动详情对话框 -->
    <el-dialog
      :title="selectedEvent?.title"
      :visible.sync="showEventDialog"
      width="800px"
      class="event-dialog"
    >
      <div v-if="eventLoading" class="loading-spinner">
        <i class="el-icon-loading"></i> 加载中...
      </div>
      <div v-else-if="selectedEvent" class="event-detail">
        <div class="event-info">
          <div class="event-header">
            <h2 class="event-title">{{ selectedEvent.title }}</h2>
            <div class="event-actions">
              <el-button 
                type="danger" 
                plain
                @click="unfollowEvent(selectedEvent)"
              >
                取消关注
              </el-button>
            </div>
          </div>
          <p class="event-artist">
            <i class="el-icon-user"></i>
            {{ selectedEvent.artist }}
          </p>
          <div class="event-meta">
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
          <div class="event-description">
            <h3>活动介绍</h3>
            <p>{{ selectedEvent.description }}</p>
          </div>
          <div class="event-stats">
            <div class="stat-item">
              <i class="el-icon-star-off"></i>
              <span>{{ selectedEvent.interestedCount }} 人感兴趣</span>
            </div>
            <div class="stat-item">
              <i class="el-icon-chat-dot-round"></i>
              <span>{{ selectedEvent.commentCount }} 条评论</span>
            </div>
          </div>
        </div>
      </div>
      <div v-else class="empty-detail">
        <p>暂无活动详情</p>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="showEventDialog = false">关闭</el-button>
      </span>
    </el-dialog>
    
    <!-- 发现用户对话框 -->
    <el-dialog
      title="发现用户"
      :visible.sync="showDiscoverDialog"
      width="900px"
      class="discover-dialog"
      :close-on-click-modal="false"
    >
      <div class="discover-content">
        <!-- 搜索区域 -->
        <div class="discover-search">
          <el-input
            v-model="discoverSearchKeyword"
            placeholder="输入用户名、邮箱或用户类型进行搜索..."
            prefix-icon="el-icon-search"
            clearable
            @keyup.enter="searchDiscoverUsers"
            @clear="handleDiscoverSearchClear"
          >
            <template #append>
              <el-button 
                icon="el-icon-search" 
                @click="searchDiscoverUsers"
                :loading="discoverLoading"
              >
                搜索
              </el-button>
            </template>
          </el-input>
          
          <div class="search-filters">
            <el-select
              v-model="discoverUserType"
              placeholder="用户类型"
              clearable
              size="small"
              @change="searchDiscoverUsers"
            >
              <el-option label="全部类型" value=""></el-option>
              <el-option label="普通用户" value="user"></el-option>
              <el-option label="音乐人" value="musician"></el-option>
              <el-option label="商家" value="merchant"></el-option>
            </el-select>
            
            <el-button
              type="text"
              @click="resetDiscoverFilters"
              class="reset-filters-btn"
            >
              重置筛选
            </el-button>
          </div>
        </div>
        
        <!-- 用户列表 -->
        <div class="discover-users-list">
          <div v-if="discoverLoading" class="loading-state">
            <i class="el-icon-loading"></i>
            <span>加载中...</span>
          </div>
          
          <div v-else-if="discoverUsers.length === 0" class="empty-state">
            <i class="el-icon-user-empty"></i>
            <p>未找到匹配的用户</p>
            <p class="empty-tip">尝试修改搜索条件或发现更多用户</p>
          </div>
          
          <div v-else class="users-grid">
            <div 
              v-for="user in discoverUsers" 
              :key="user.id"
              class="discover-user-card"
            >
              <div class="user-header">
                <el-avatar 
                  :size="50" 
                  :src="user.avatarUrl" 
                  class="user-avatar"
                >{{ (user.username || 'U').charAt(0).toUpperCase() }}</el-avatar>
                <div class="user-info">
                  <h3 class="user-name">{{ user.username }}</h3>
                  <p class="user-type">
                    <el-tag size="mini" :type="getUserTypeTag(user.userType)">
                      {{ getUserTypeText(user.userType) }}
                    </el-tag>
                  </p>
                  <p class="user-email" v-if="user.email">
                    <i class="el-icon-message"></i> {{ user.email }}
                  </p>
                  <p class="user-phone" v-if="user.phoneNumber">
                    <i class="el-icon-phone"></i> {{ user.phoneNumber }}
                  </p>
                  <div class="user-stats">
                    <span class="stat">
                      <i class="el-icon-user"></i>
                      粉丝: {{ user.followerCount || 0 }}
                    </span>
                    <span class="stat">
                      <i class="el-icon-user-solid"></i>
                      关注: {{ user.followingCount || 0 }}
                    </span>
                  </div>
                </div>
              </div>
              
              <div class="user-actions">
                <!-- 已关注状态 -->
                <div v-if="user.isFollowing" class="follow-status">
                  <el-tag type="success" size="small">
                    <i class="el-icon-check"></i> 已关注
                  </el-tag>
                  <el-button 
                    size="mini" 
                    type="danger" 
                    plain
                    @click="unfollowInDiscover(user)"
                    :loading="user.unfollowing"
                    class="action-btn"
                  >
                    取消关注
                  </el-button>
                </div>
                
                <!-- 未关注状态 -->
                <div v-else>
                  <!-- 互相关注 -->
                  <div v-if="user.isFollowedBy" class="mutual-hint">
                    <el-tag type="info" size="small">
                      <i class="el-icon-user"></i> 关注了你
                    </el-tag>
                  </div>
                  <el-button 
                    size="small" 
                    type="primary" 
                    @click="followInDiscover(user)"
                    :loading="user.following"
                    class="action-btn follow-btn"
                  >
                    <i class="el-icon-plus"></i>
                    关注{{ user.isFollowedBy ? '回关' : '' }}
                  </el-button>
                </div>
              </div>
            </div>
          </div>
          
          <!-- 分页 -->
          <div v-if="discoverUsers.length > 0" class="discover-pagination">
            <el-pagination
              small
              :current-page="discoverPagination.page"
              :page-size="discoverPagination.size"
              :total="discoverPagination.total"
              layout="prev, pager, next, jumper"
              @current-change="handleDiscoverPageChange"
              :hide-on-single-page="true"
            >
            </el-pagination>
          </div>
        </div>
      </div>
      
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="showDiscoverDialog = false">关闭</el-button>
          <el-button 
            type="primary" 
            @click="loadRandomUsers"
            :loading="discoverLoading"
          >
            <i class="el-icon-refresh"></i> 换一批
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import axios from 'axios'

export default {
  name: 'FollowingView',
  data() {
    return {
      activeTab: 'users',
      userSearch: '',
      topicSearch: '',
      eventSearch: '',
      followerSearch: '',
      loading: false,
      searching: false,
      stats: {},
      followedUsers: [],
      originalFollowedUsers: [], // 保存原始关注列表
      followedTopics: [],
      followedEvents: [],
      followers: [],
      currentUserId: (() => {
        const uid = localStorage.getItem('userId');
        return uid ? parseInt(uid) : null; // 如果没登录，设为 null
      })(),
      
      // 搜索状态
      isSearchMode: false,
      showResetSearch: false,
      
      // 详情对话框
      showTopicDialog: false,
      showEventDialog: false,
      selectedTopic: null,
      selectedEvent: null,
      topicLoading: false,
      eventLoading: false,
      maxOneWayMessages: 5, // 单向关注最大消息数
      
      // 发现用户对话框相关
      showDiscoverDialog: false,
      discoverSearchKeyword: '',
      discoverUserType: '',
      discoverUsers: [],
      discoverLoading: false,
      discoverPagination: {
        page: 1,
        size: 10,
        total: 0
      }
    };
  },
  created() {
    // 检查登录状态
    this.checkLoginStatus();
    // 处理路由参数中的 tab 值
    if (this.$route.query.tab) {
      this.activeTab = this.$route.query.tab;
    }
  },

  computed: {
    filteredUsers() {
      // 如果是搜索模式，直接返回搜索结果的用户
      if (this.isSearchMode && this.userSearch) {
        return this.followedUsers;
      }
      
      // 否则，在关注列表中本地搜索
      if (!this.userSearch) return this.followedUsers;
      const search = this.userSearch.toLowerCase();
      return this.followedUsers.filter(user => 
        user.username.toLowerCase().includes(search) ||
        (user.email && user.email.toLowerCase().includes(search)) ||
        this.getUserTypeText(user.userType).toLowerCase().includes(search)
      );
    },
    filteredFollowers() {
      if (!this.followerSearch) return this.followers;
      const search = this.followerSearch.toLowerCase();
      return this.followers.filter(user => 
        user.username.toLowerCase().includes(search) ||
        (user.email && user.email.toLowerCase().includes(search)) ||
        this.getUserTypeText(user.userType).toLowerCase().includes(search)
      );
    },
    filteredTopics() {
      if (!this.topicSearch) return this.followedTopics;
      const search = this.topicSearch.toLowerCase();
      return this.followedTopics.filter(topic => 
        topic.title.toLowerCase().includes(search) ||
        (topic.description && topic.description.toLowerCase().includes(search)) ||
        (topic.tags && topic.tags.some(tag => tag.toLowerCase().includes(search)))
      );
    },
    filteredEvents() {
      if (!this.eventSearch) return this.followedEvents;
      const search = this.eventSearch.toLowerCase();
      return this.followedEvents.filter(event => 
        event.title.toLowerCase().includes(search) ||
        (event.artist && event.artist.toLowerCase().includes(search)) ||
        (event.venue && event.venue.toLowerCase().includes(search)) ||
        (event.city && event.city.toLowerCase().includes(search))
      );
    }
  },
  methods: {
    // 检查登录状态
    checkLoginStatus() {
      const uid = localStorage.getItem('userId');
      this.currentUserId = uid ? parseInt(uid) : null;
      if (!this.currentUserId) {
        this.$message.warning('请先登录');
        this.$router.push('/login');
        return;
      }
    },
    
    // 初始化数据
    async initData() {
      try {
        // 重新获取 userId 并确保格式正确
        const uid = localStorage.getItem('userId');
        this.currentUserId = uid ? parseInt(uid) : null;
        
        // 检查登录状态
        if (!this.currentUserId) {
          this.$message.warning('请先登录');
          this.$router.push('/login');
          return;
        }
        
        await this.loadStats();
        await this.loadCurrentTabData();
        
      } catch (error) {
        this.$message.error('数据加载失败');
        console.error('初始化数据失败:', error);
      }
    },
    
    // 加载统计信息
    async loadStats() {
      if (!this.currentUserId) {
        console.error('用户未登录，无法加载统计信息');
        return;
      }
      try {
        const res = await this.fetchWithUserId('/api/follow/stats');

        if (res.data.success) {
          this.stats = res.data;
        }
      } catch (error) {
        console.error('加载统计信息失败:', error);
      }
    },
    
    // 加载当前标签页数据
    async loadCurrentTabData() {
      this.loading = true;
      try {
        switch (this.activeTab) {
          case 'users':
            await this.loadFollowingUsers();
            break;
          case 'topics':
            await this.loadFollowingTopics();
            break;
          case 'events':
            await this.loadFollowingEvents();
            break;
          case 'followers':
            await this.loadFollowers();
            break;
        }
      } finally {
        this.loading = false;
      }
    },
    
    // 加载关注的用户
    async loadFollowingUsers() {
      if (!this.currentUserId) {
        console.error('用户未登录，无法加载关注用户');
        this.$message.error('请先登录');
        return;
      }
      try {
        console.log('=== 开始加载关注用户 ===');
        console.log('用户ID:', this.currentUserId);
        
        const res = await this.fetchWithUserId('/api/follow/following');

        
        console.log('关注用户API响应:', res.data);
        
        if (res.data.success) {
          const userList = res.data.followingList || [];
          console.log('获取到的关注用户:', userList);
          
          // 保存原始关注列表
          this.originalFollowedUsers = [...userList];
          
          // 处理用户数据
          this.followedUsers = userList.map(user => {
            const processedUser = {
              ...user,
              unfollowing: false
            };
            
            // 确保isMutual属性有正确的值
            if (processedUser.isMutual === undefined) {
              processedUser.isMutual = false;
            }
            
            return processedUser;
          });
          
          console.log('处理后的关注用户:', this.followedUsers);
          this.isSearchMode = false;
          this.showResetSearch = false;
          
        } else {
          this.$message.error(res.data.message || '加载失败');
          // 使用模拟数据作为后备
          this.followedUsers = this.getMockFollowedUsers();
          this.originalFollowedUsers = [...this.followedUsers];
        }
      } catch (error) {
        console.error('加载关注用户失败:', error);
        this.$message.error('加载关注用户失败');
        // 使用模拟数据作为后备
        this.followedUsers = this.getMockFollowedUsers();
        this.originalFollowedUsers = [...this.followedUsers];
      }
    },
    
    // 搜索用户
    async searchUsers() {
      console.log('搜索按钮点击，userSearch 值:', this.userSearch);
      
      try {
        this.searching = true;
        console.log('=== 开始搜索用户 ===');
        console.log('搜索关键词:', this.userSearch);
        
        if (!this.userSearch || this.userSearch.trim() === '') {
          console.log('搜索框为空，执行本地搜索');
          this.followedUsers = [];
          this.isSearchMode = true;
          this.showResetSearch = true;
          this.$message.info('请输入搜索关键词');
          return;
        }
        
        const res = await axios.get('/api/users/page', {
          params: {
            searchKeyword: this.userSearch,
            page: 1,
            pageSize: 50
          }
        });
        
        console.log('用户搜索API响应:', res.data);
        
        if (res.data && res.data.users) {
          const searchResults = res.data.users;
          console.log('搜索结果:', searchResults);
          
          if (searchResults.length === 0) {
            this.$message.info(`未找到与 "${this.userSearch}" 匹配的用户`);
            this.followedUsers = [];
            this.isSearchMode = true;
            this.showResetSearch = true;
            return;
          }
          
          const processedUsers = await Promise.all(
            searchResults.map(async (user) => {
              const processedUser = {
                id: user.id,
                username: user.username,
                email: user.email,
                userType: user.userType,
                avatarUrl: user.avatarUrl,
                unfollowing: false
              };
              
              const isFollowed = this.originalFollowedUsers.some(
                followedUser => followedUser.id === user.id
              );
              
              if (isFollowed) {
                const followedUser = this.originalFollowedUsers.find(
                  u => u.id === user.id
                );
                processedUser.isMutual = followedUser?.isMutual || false;
                processedUser.followTime = followedUser?.followTime;
                
                if (!processedUser.isMutual) {
                  await this.loadUserMessageStats(processedUser);
                }
              } else {
                processedUser.isMutual = false;
                processedUser.followTime = null;
              }
              
              return processedUser;
            })
          );
          
          this.followedUsers = processedUsers;
          this.isSearchMode = true;
          this.showResetSearch = true;
          
          this.$message.success(`找到 ${searchResults.length} 个用户`);
          
        } else {
          this.$message.warning('未找到匹配的用户');
          this.followedUsers = [];
          this.isSearchMode = true;
          this.showResetSearch = true;
        }
      } catch (error) {
        console.error('搜索用户失败:', error);
        console.error('错误详情:', error.response ? error.response.data : error.message);
        
        let errorMsg = '搜索用户失败';
        if (error.response) {
          errorMsg += `: ${error.response.data.message || error.response.statusText}`;
        }
        
        this.$message.error(errorMsg);
        
        await this.fallbackToLocalSearch();
      } finally {
        this.searching = false;
      }
    },
    
    // 回退到本地搜索
    async fallbackToLocalSearch() {
      console.log('回退到本地搜索');
      const search = this.userSearch.toLowerCase();
      const localResults = this.originalFollowedUsers.filter(user => 
        user.username.toLowerCase().includes(search) ||
        (user.email && user.email.toLowerCase().includes(search))
      );
      
      if (localResults.length > 0) {
        this.followedUsers = localResults;
        this.isSearchMode = true;
        this.showResetSearch = true;
        this.$message.info(`在关注列表中找到了 ${localResults.length} 个匹配的用户`);
      } else {
        this.followedUsers = [];
        this.isSearchMode = true;
        this.showResetSearch = true;
      }
    },
    
    // 重置搜索
    resetSearch() {
      this.userSearch = '';
      this.isSearchMode = false;
      this.showResetSearch = false;
      this.loadFollowingUsers();
    },
    
    // 关注用户
    async followUser(user) {
      if (!this.currentUserId) {
        console.error('用户未登录，无法关注用户');
        this.$message.error('请先登录');
        return;
      }
      try {
        user.following = true;
        const res = await axios.post('/api/follow', {
          userId: this.currentUserId,
          targetUserId: user.id
        });
        if (res.data.success) {
          this.$message.success('关注成功');
          user.isMutual = false;
          user.followTime = new Date().getTime();
          user.unfollowing = false;
          user.following = false;
          this.loadFollowingUsers();
        } else {
          this.$message.error(res.data.message || '关注失败');
          user.following = false;
        }
      } catch (error) {
        console.error('关注用户失败:', error);
        this.$message.error('关注用户失败');
        user.following = false;
      }
    },
    
    // 处理搜索框清空
    handleSearchClear() {
      if (this.isSearchMode) {
        this.resetSearch();
      }
    },
    
    // 模拟关注用户数据
    getMockFollowedUsers() {
      return [
        {
          id: 2,
          username: '音乐爱好者',
          name: '音乐爱好者',
          email: 'music@example.com',
          userType: 'user',
          avatarUrl: 'https://via.placeholder.com/150?text=Music',
          isMutual: true,
          followTime: Date.now() - 86400000 * 3
        },
        {
          id: 3,
          username: '摇滚青年',
          name: '摇滚青年',
          email: 'rock@example.com',
          userType: 'user',
          avatarUrl: 'https://via.placeholder.com/150?text=Rock',
          isMutual: false,
          followTime: Date.now() - 86400000 * 7
        },
        {
          id: 4,
          username: '古典乐迷',
          name: '古典乐迷',
          email: 'classic@example.com',
          userType: 'user',
          avatarUrl: 'https://via.placeholder.com/150?text=Classic',
          isMutual: true,
          followTime: Date.now() - 86400000 * 14
        }
      ];
    },
    
    // 加载用户消息统计
    async loadUserMessageStats(user) {
      if (!this.currentUserId) {
        console.error('用户未登录，无法加载消息统计');
        return;
      }
      try {
        const res = await axios.get('/api/chat/message-stats', {
          params: {
            userId: this.currentUserId,
            friendId: user.id
          }
        });
        
        if (res.data.success) {
          user.messageStats = res.data.data;
        } else {
          user.messageStats = {
            sentCount: Math.floor(Math.random() * 6),
            canSendMore: true
          };
        }
      } catch (error) {
        console.error('加载消息统计失败:', error);
        user.messageStats = {
          sentCount: Math.floor(Math.random() * 6),
          canSendMore: true
        };
      }
    },
    
    // 获取聊天按钮标题
    getChatButtonTitle(user) {
      if (user.isMutual) {
        return '发送消息';
      } else {
        const sentCount = user.messageStats?.sentCount || 0;
        if (sentCount >= this.maxOneWayMessages) {
          return `单向关注只能发送 ${this.maxOneWayMessages} 条消息，已达上限`;
        } else {
          return `单向关注只能发送 ${this.maxOneWayMessages} 条消息，已发送 ${sentCount} 条`;
        }
      }
    },
    
    // 获取聊天按钮文本
    getChatButtonText(user) {
      if (user.isMutual) {
        return '发消息';
      } else {
        const sentCount = user.messageStats?.sentCount || 0;
        if (sentCount >= this.maxOneWayMessages) {
          return '已达上限';
        } else {
          return `发消息 (${sentCount}/5)`;
        }
      }
    },
    
    // 打开聊天
    openChat(user) {
      if (!this.currentUserId) {
        this.$message.warning('请先登录');
        this.$router.push('/login');
        return;
      }
      
      if (!user.isMutual) {
        const sentCount = user.messageStats?.sentCount || 0;
        if (sentCount >= this.maxOneWayMessages) {
          this.$message.warning(`单向关注只能发送 ${this.maxOneWayMessages} 条消息，已达上限`);
          return;
        }
      }
      
      this.$store.dispatch('setTargetChatUser', user);
      
      this.$router.push({
        path: '/chat',
        query: { friend_id: user.id }
      });
    },
    
    // 通用请求方法
    async fetchWithUserId(url, params = {}) {
      if (!this.currentUserId) {
        throw new Error('用户未登录');
      }
      return axios.get(url, { params: { ...params, userId: this.currentUserId } });
    },

    // 加载粉丝
    async loadFollowers() {
      try {
        const res = await this.fetchWithUserId('/api/follow/followers');

        if (res.data.success) {
          this.followers = res.data.followerList || [];
          this.followers.forEach(user => {
            this.$set(user, 'following', false);
          });
        } else {
          this.$message.error(res.data.message || '加载失败');
        }
      } catch (error) {
        console.error('加载粉丝失败:', error);
        this.$message.error('加载粉丝失败');
      }
    },
    
    // 话题搜索处理
    handleTopicSearch() {
      if (!this.topicSearch || this.topicSearch.trim() === '') {
        this.loadFollowingTopics();
      } else {
        this.$message.info('正在使用本地搜索话题...');
      }
    },
    
    handleTopicSearchClear() {
      this.loadFollowingTopics();
    },
    
    // 加载关注的话题
    async loadFollowingTopics() {
      if (!this.currentUserId) {
        console.error('用户未登录，无法加载关注话题');
        this.$message.error('请先登录');
        return;
      }
      try {
        console.log('=== 开始加载关注话题 ===');
        console.log('用户ID:', this.currentUserId);
        
        const res = await this.fetchWithUserId('/api/follow/topic/following');

        
        console.log('API响应状态:', res.status);
        console.log('API响应数据:', res.data);
        
        if (res.data.success) {
          let topicList = [];
          
          if (res.data.topicList) {
            console.log('找到直接topicList字段:', res.data.topicList);
            topicList = res.data.topicList;
          } 
          else if (res.data.data && res.data.data.topicList) {
            console.log('找到data.topicList字段:', res.data.data.topicList);
            topicList = res.data.data.topicList;
          }
          else if (res.data.data && Array.isArray(res.data.data)) {
            console.log('data字段是数组:', res.data.data);
            topicList = res.data.data;
          }
          else if (Array.isArray(res.data)) {
            console.log('响应本身就是数组:', res.data);
            topicList = res.data;
          }
          else if (res.data.followingList) {
            console.log('找到followingList字段:', res.data.followingList);
            topicList = res.data.followingList;
          }
          
          console.log('获取到的话题数据:', topicList);
          
          if (!Array.isArray(topicList)) {
            console.warn('话题数据不是数组:', topicList);
            topicList = [];
          }
          
          this.followedTopics = topicList.map(topic => {
            let tags = [];
            if (topic.tags) {
              if (Array.isArray(topic.tags)) {
                tags = topic.tags;
              } else if (typeof topic.tags === 'string') {
                tags = topic.tags.split(',').map(tag => tag.trim()).filter(tag => tag);
              }
            }
            
            const mappedTopic = {
              id: topic.topicId || topic.id || Date.now() + Math.random(),
              title: topic.title || '未命名话题',
              description: topic.description || '',
              coverImage: topic.coverImage,
              tags: tags,
              viewCount: topic.viewCount || 0,
              discussionCount: topic.discussionCount || 0,
              participantCount: topic.participantCount || 0,
              isHot: topic.isHot || false,
              isNew: topic.isNew || false,
              followTime: topic.followTime || topic.created || Date.now()
            };
            
            console.log('映射后的话题:', mappedTopic);
            return mappedTopic;
          });
          
          console.log('处理后的关注话题数据:', this.followedTopics);
          
          this.followedTopics.forEach(topic => {
            this.$set(topic, 'unfollowing', false);
          });
          
          if (this.followedTopics.length === 0) {
            console.log('没有获取到关注话题数据');
          }
        } else {
          console.log('API返回失败:', res.data.message);
          this.$message.error(res.data.message || '加载失败');
        }
      } catch (error) {
        console.error('加载关注话题失败:', error);
        console.error('错误详情:', error.response ? error.response.data : error.message);
        this.$message.error('加载关注话题失败');
      }
    },
    
    // 活动搜索处理
    handleEventSearch() {
      if (!this.eventSearch || this.eventSearch.trim() === '') {
        this.loadFollowingEvents();
      } else {
        this.$message.info('正在使用本地搜索活动...');
      }
    },
    
    handleEventSearchClear() {
      this.loadFollowingEvents();
    },
    
    // 加载关注的活动
    async loadFollowingEvents() {
      if (!this.currentUserId) {
        console.error('用户未登录，无法加载关注活动');
        this.$message.error('请先登录');
        return;
      }
      try {
        console.log('=== 开始加载关注活动 ===');
        console.log('用户ID:', this.currentUserId);
        
        const res = await this.fetchWithUserId('/api/follow/event/following');

        
        console.log('API响应状态:', res.status);
        console.log('API响应数据:', res.data);
        
        if (res.data.success) {
          let eventList = [];
          
          if (res.data.eventList) {
            console.log('找到直接eventList字段:', res.data.eventList);
            eventList = res.data.eventList;
          } 
          else if (res.data.data && res.data.data.eventList) {
            console.log('找到data.eventList字段:', res.data.data.eventList);
            eventList = res.data.data.eventList;
          }
          else if (res.data.data && Array.isArray(res.data.data)) {
            console.log('data字段是数组:', res.data.data);
            eventList = res.data.data;
          }
          else if (Array.isArray(res.data)) {
            console.log('响应本身就是数组:', res.data);
            eventList = res.data;
          }
          else if (res.data.followingList) {
            console.log('找到followingList字段:', res.data.followingList);
            eventList = res.data.followingList;
          }
          
          console.log('获取到的活动数据:', eventList);
          
          if (!Array.isArray(eventList)) {
            console.warn('活动数据不是数组:', eventList);
            eventList = [];
          }
          
          this.followedEvents = eventList.map(event => {
            console.log('原始活动数据:', event);
            let dateTime = null;
            if (event.date) {
              if (typeof event.date === 'string') {
                dateTime = new Date(event.date).getTime();
              } else if (typeof event.date === 'number') {
                dateTime = event.date;
              } else if (event.date instanceof Date) {
                dateTime = event.date.getTime();
              }
            }
            
            const mappedEvent = {
              id: event.eventId || event.id || Date.now() + Math.random(),
              title: event.title || '未命名活动',
              artist: event.artist || event.organizer || '',
              type: event.type || 'event',
              description: event.description || '',
              coverImage: event.coverImage || event.image,
              date: dateTime,
              venue: event.venue || '',
              address: event.address || '',
              city: event.city || '',
              status: event.status || 'available',
              minPrice: event.minPrice || 0,
              maxPrice: event.maxPrice || 0,
              isFree: event.isFree || false,
              interestedCount: event.interestedCount || 0,
              commentCount: event.commentCount || 0,
              followTime: event.followTime || event.created || Date.now()
            };
            
            console.log('映射后的活动:', mappedEvent);
            return mappedEvent;
          });
          
          console.log('处理后的关注活动数据:', this.followedEvents);
          
          this.followedEvents.forEach(event => {
            this.$set(event, 'unfollowing', false);
          });
          
          if (this.followedEvents.length === 0) {
            console.log('没有获取到关注活动数据');
          }
        } else {
          console.log('API返回失败:', res.data.message);
          this.$message.error(res.data.message || '加载失败');
        }
      } catch (error) {
        console.error('加载关注活动失败:', error);
        console.error('错误详情:', error.response ? error.response.data : error.message);
        this.$message.error('加载关注活动失败');
      }
    },
    
    // 粉丝搜索处理
    handleFollowerSearch() {
      if (!this.followerSearch || this.followerSearch.trim() === '') {
        this.loadFollowers();
      } else {
        this.$message.info('正在使用本地搜索粉丝...');
      }
    },
    
    handleFollowerSearchClear() {
      this.loadFollowers();
    },
    
    handleTabClick() {
      if (!this.loading) {
        this.loadCurrentTabData();
      }
    },
    
    // 取消关注用户
    async unfollowUser(user) {
      if (!this.currentUserId) {
        console.error('用户未登录，无法取消关注用户');
        this.$message.error('请先登录');
        return;
      }
      this.$confirm(`确定要取消关注 ${user.username} 吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        this.$set(user, 'unfollowing', true);
        try {
          const res = await axios.post('/api/follow/unfollow', null, {
            params: { 
              followerId: this.currentUserId, 
              followingId: user.id 
            }
          });
          if (res.data.success) {
            this.followedUsers = this.followedUsers.filter(u => u.id !== user.id);
            this.originalFollowedUsers = this.originalFollowedUsers.filter(u => u.id !== user.id);
            this.$message.success(`已取消关注 ${user.username}`);
            await this.loadStats();
          } else {
            this.$message.error(res.data.message || '取消关注失败');
          }
        } catch (error) {
          this.$message.error('取消关注失败');
          console.error('取消关注失败:', error);
        } finally {
          this.$set(user, 'unfollowing', false);
        }
      }).catch(() => {});
    },
    
    // 回关粉丝
    async followBack(user) {
      if (!this.currentUserId) {
        console.error('用户未登录，无法回关粉丝');
        this.$message.error('请先登录');
        return;
      }
      this.$set(user, 'following', true);
      try {
        const res = await axios.post('/api/follow/follow', null, {
          params: { 
            followerId: this.currentUserId, 
            followingId: user.id 
          }
        });
        if (res.data.success) {
          this.$message.success(`已关注 ${user.username}`);
          this.$set(user, 'isMutual', true);
          await this.loadFollowers();
          await this.loadStats();
        } else {
          this.$message.error(res.data.message || '关注失败');
        }
      } catch (error) {
        this.$message.error('关注失败');
        console.error('关注失败:', error);
      } finally {
        this.$set(user, 'following', false);
      }
    },
    
    // 查看话题
    async viewTopic(topic) {
      this.selectedTopic = topic;
      this.topicLoading = true;
      this.showTopicDialog = true;
      
      try {
        const response = await axios.get('/api/topic/detail', {
          params: {
            topicId: topic.id
          }
        });
        if (response.data.success) {
          this.selectedTopic = {
            ...this.selectedTopic,
            ...response.data.topic
          };
        }
      } catch (error) {
        console.error('加载话题详情失败:', error);
      } finally {
        this.topicLoading = false;
      }
    },
    
    // 取消关注话题
    async unfollowTopic(topic) {
      if (!this.currentUserId) {
        console.error('用户未登录，无法取消关注话题');
        this.$message.error('请先登录');
        return;
      }
      this.$confirm(`确定要取消关注话题 #${topic.title} 吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        this.$set(topic, 'unfollowing', true);
        try {
          const res = await axios.post('/api/follow/topic/unfollow', null, {
            params: { 
              userId: this.currentUserId, 
              topicId: topic.id 
            }
          });
          if (res.data.success) {
            this.followedTopics = this.followedTopics.filter(t => t.id !== topic.id);
            this.$message.success(`已取消关注话题 #${topic.title}`);
            await this.loadStats();
          } else {
            this.$message.error(res.data.message || '取消关注失败');
          }
        } catch (error) {
          this.$message.error('取消关注失败');
          console.error('取消关注话题失败:', error);
        } finally {
          this.$set(topic, 'unfollowing', false);
        }
      }).catch(() => {});
    },
    
    // 查看活动
    async viewEvent(event) {
      this.selectedEvent = event;
      this.eventLoading = true;
      this.showEventDialog = true;
      
      try {
        const response = await axios.get('/api/event/detail', {
          params: {
            eventId: event.id
          }
        });
        if (response.data.success) {
          this.selectedEvent = {
            ...this.selectedEvent,
            ...response.data.event
          };
        }
      } catch (error) {
        console.error('加载活动详情失败:', error);
      } finally {
        this.eventLoading = false;
      }
    },
    
    // 取消关注活动
    async unfollowEvent(event) {
      if (!this.currentUserId) {
        console.error('用户未登录，无法取消关注活动');
        this.$message.error('请先登录');
        return;
      }
      this.$confirm(`确定要取消关注活动 ${event.title} 吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        this.$set(event, 'unfollowing', true);
        try {
          const res = await axios.post('/api/follow/event/unfollow', null, {
            params: { 
              userId: this.currentUserId, 
              eventId: event.id 
            }
          });
          if (res.data.success) {
            this.followedEvents = this.followedEvents.filter(e => e.id !== event.id);
            this.$message.success(`已取消关注活动 ${event.title}`);
            await this.loadStats();
          } else {
            this.$message.error(res.data.message || '取消关注失败');
          }
        } catch (error) {
          this.$message.error('取消关注失败');
          console.error('取消关注活动失败:', error);
        } finally {
          this.$set(event, 'unfollowing', false);
        }
      }).catch(() => {});
    },
    
    // 获取用户类型文本
    getUserTypeText(userType) {
      const typeMap = {
        'user': '普通用户',
        'musician': '音乐人',
        'business': '商家'
      };
      return typeMap[userType] || userType;
    },
    
    // 获取用户类型标签颜色
    getUserTypeTag(userType) {
      const typeMap = {
        'user': '',
        'musician': 'success',
        'merchant': 'warning'
      };
      return typeMap[userType] || '';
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
    
    // 获取活动类型文本
    getEventTypeText(type) {
      const typeMap = {
        'festival': '音乐节',
        'livehouse': 'Livehouse',
        'salon': '沙龙',
        'concert': '演唱会',
        'competition': '比赛',
        'sharing': '分享会',
        'free': '免费活动'
      };
      return typeMap[type] || type;
    },
    
    // 获取活动状态文本
    getEventStatusText(status) {
      const statusMap = {
        'selling': '售票中',
        'soldout': '已售罄',
        'cancelled': '已取消'
      };
      return statusMap[status] || status;
    },
    
    // 获取活动状态类型（用于标签颜色）
    getEventStatusType(status) {
      const typeMap = {
        'selling': 'success',
        'soldout': 'warning',
        'cancelled': 'danger'
      };
      return typeMap[status] || 'info';
    },
    
    formatDate(timestamp) {
      if (!timestamp) return '未知';
      const date = new Date(timestamp);
      const year = date.getFullYear();
      const month = String(date.getMonth() + 1).padStart(2, '0');
      const day = String(date.getDate()).padStart(2, '0');
      const hour = String(date.getHours()).padStart(2, '0');
      const minute = String(date.getMinutes()).padStart(2, '0');
      return `${year}-${month}-${day} ${hour}:${minute}`;
    },
    
    formatDateTime(timestamp) {
      if (!timestamp) return '未知';
      const date = new Date(timestamp);
      return date.toLocaleString('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
      });
    },
    
    // 打开发现用户对话框
    openDiscoverDialog() {
      this.showDiscoverDialog = true;
      this.discoverSearchKeyword = '';
      this.discoverUserType = '';
      this.discoverPagination.page = 1;
      this.loadDiscoverUsers();
    },
    
    // 加载发现用户
    async loadDiscoverUsers() {
      try {
        this.discoverLoading = true;

        const params = {
          excludeUserId: this.currentUserId,
          page: this.discoverPagination.page,
          size: this.discoverPagination.size,
          searchKeyword: this.discoverSearchKeyword || undefined,
          userType: this.discoverUserType || undefined
        };

        const res = await axios.get('/api/users/discover', { params });

        // 兼容两种返回格式：新格式 PageResult 或旧格式 { success, data }
        let users = [];
        let total = 0;

        if (res.data.success !== undefined) {
          // 可能是统一返回结构 { success, data }
          if (res.data.data) {
            // data 可能是 PageResult 或直接是数组
            if (res.data.data.content) {
              users = res.data.data.content;
              total = res.data.data.totalElements || 0;
            } else if (Array.isArray(res.data.data)) {
              users = res.data.data;
              total = users.length;
            }
          }
        } else {
          // 直接是 PageResult
          if (res.data.content) {
            users = res.data.content;
            total = res.data.totalElements || 0;
          } else if (Array.isArray(res.data)) {
            users = res.data;
            total = users.length;
          }
        }

        // 如果还没获取到数据，尝试兼容旧格式的 users 字段
        if (users.length === 0 && res.data.users) {
          users = res.data.users;
          total = res.data.total || users.length;
        }

        // 获取每个用户的关注状态
        const usersWithStatus = await Promise.all(
          users.map(async (user) => {
            const isFollowingRes = await axios.get('/api/follow/check', {
              params: {
                followerId: this.currentUserId,
                followingId: user.id
              }
            }).catch(() => ({ data: { isFollowing: false } }));

            const isFollowedByRes = await axios.get('/api/follow/check', {
              params: {
                followerId: user.id,
                followingId: this.currentUserId
              }
            }).catch(() => ({ data: { isFollowing: false } }));

            return {
              ...user,
              isFollowing: isFollowingRes.data.isFollowing || false,
              isFollowedBy: isFollowedByRes.data.isFollowing || false,
              following: false,
              unfollowing: false
            };
          })
        );

        this.discoverUsers = usersWithStatus;
        this.discoverPagination.total = total;

      } catch (error) {
        console.error('加载发现用户失败:', error);
        this.$message.error('加载用户失败，尝试备用接口');
        await this.loadFallbackDiscoverUsers();
      } finally {
        this.discoverLoading = false;
      }
    },
    
    // 备用发现用户数据（使用 /api/users/page）
    async loadFallbackDiscoverUsers() {
      try {
        const res = await axios.get('/api/users/page', {
          params: {
            page: this.discoverPagination.page,
            size: this.discoverPagination.size,
            searchKeyword: this.discoverSearchKeyword
          }
        });

        if (res.data.content) {
          let users = res.data.content;

          users = users.filter(user => user.id !== this.currentUserId);

          if (this.discoverUserType) {
            users = users.filter(user => user.userType === this.discoverUserType);
          }

          const usersWithStatus = await Promise.all(
            users.map(async (user) => {
              const isFollowingRes = await axios.get('/api/follow/check', {
                params: { followerId: this.currentUserId, followingId: user.id }
              }).catch(() => ({ data: { isFollowing: false } }));

              const isFollowedByRes = await axios.get('/api/follow/check', {
                params: { followerId: user.id, followingId: this.currentUserId }
              }).catch(() => ({ data: { isFollowing: false } }));

              return {
                ...user,
                isFollowing: isFollowingRes.data.isFollowing || false,
                isFollowedBy: isFollowedByRes.data.isFollowing || false,
                following: false,
                unfollowing: false
              };
            })
          );

          this.discoverUsers = usersWithStatus;
          this.discoverPagination.total = res.data.totalElements || users.length;
        } else {
          this.discoverUsers = [];
          this.discoverPagination.total = 0;
        }
      } catch (error) {
        console.error('备用加载失败:', error);
        this.$message.error('加载用户失败');
        this.discoverUsers = [];
        this.discoverPagination.total = 0;
      }
    },
    
    // 搜索发现用户
    async searchDiscoverUsers() {
      this.discoverPagination.page = 1;
      await this.loadDiscoverUsers();
    },
    
    // 清空搜索
    handleDiscoverSearchClear() {
      this.discoverPagination.page = 1;
      this.loadDiscoverUsers();
    },
    
    // 重置筛选
    resetDiscoverFilters() {
      this.discoverSearchKeyword = '';
      this.discoverUserType = '';
      this.discoverPagination.page = 1;
      this.loadDiscoverUsers();
    },
    
    // 换一批用户（随机推荐）
    async loadRandomUsers() {
      try {
        this.discoverLoading = true;
        this.discoverPagination.page++;
        await this.loadDiscoverUsers();
      } catch (error) {
        console.error('换一批用户失败:', error);
        this.$message.error('加载失败');
      } finally {
        this.discoverLoading = false;
      }
    },
    
    // 分页改变
    handleDiscoverPageChange(page) {
      this.discoverPagination.page = page;
      this.loadDiscoverUsers();
    },
    
    // 在发现对话框中关注用户
    async followInDiscover(user) {
      try {
        user.following = true;
        
        const res = await axios.post('/api/follow/follow', null, {
          params: {
            followerId: this.currentUserId,
            followingId: user.id
          }
        });
        
        if (res.data.success) {
          this.$message.success('关注成功');
          user.isFollowing = true;
          user.following = false;
          
          await this.loadFollowingUsers();
          await this.loadStats();
        } else {
          this.$message.error(res.data.message || '关注失败');
          user.following = false;
        }
      } catch (error) {
        console.error('关注用户失败:', error);
        this.$message.error('关注失败');
        user.following = false;
      }
    },
    
    // 在发现对话框中取消关注
    async unfollowInDiscover(user) {
      try {
        user.unfollowing = true;
        
        const res = await axios.post('/api/follow/unfollow', null, {
          params: {
            followerId: this.currentUserId,
            followingId: user.id
          }
        });
        
        if (res.data.success) {
          this.$message.success('已取消关注');
          user.isFollowing = false;
          user.unfollowing = false;
          
          await this.loadFollowingUsers();
          await this.loadStats();
        } else {
          this.$message.error(res.data.message || '取消关注失败');
          user.unfollowing = false;
        }
      } catch (error) {
        console.error('取消关注失败:', error);
        this.$message.error('取消关注失败');
        user.unfollowing = false;
      }
    },
    
    // 模拟发现用户数据
    getMockDiscoverUsers() {
      return [
        {
          id: 1001,
          username: '音乐达人',
          email: 'music@example.com',
          phoneNumber: '13800138001',
          userType: 'musician',
          avatarUrl: 'https://via.placeholder.com/150?text=Music',
          followerCount: 125,
          followingCount: 89
        },
        {
          id: 1002,
          username: '乐器商家',
          email: 'shop@example.com',
          phoneNumber: '13800138002',
          userType: 'merchant',
          avatarUrl: 'https://via.placeholder.com/150?text=Shop',
          followerCount: 89,
          followingCount: 45
        },
        {
          id: 1003,
          username: '古典乐迷',
          email: 'classical@example.com',
          phoneNumber: '13800138003',
          userType: 'user',
          avatarUrl: 'https://via.placeholder.com/150?text=Classical',
          followerCount: 34,
          followingCount: 56
        },
        {
          id: 1004,
          username: '摇滚青年',
          email: 'rock@example.com',
          phoneNumber: '13800138004',
          userType: 'musician',
          avatarUrl: 'https://via.placeholder.com/150?text=Rock',
          followerCount: 156,
          followingCount: 78
        },
        {
          id: 1005,
          username: '录音室',
          email: 'studio@example.com',
          phoneNumber: '13800138005',
          userType: 'merchant',
          avatarUrl: 'https://via.placeholder.com/150?text=Studio',
          followerCount: 67,
          followingCount: 23
        }
      ].map(user => ({
        ...user,
        isFollowing: false,
        isFollowedBy: Math.random() > 0.7,
        following: false,
        unfollowing: false
      }));
    }
  },
  mounted() {
    // 监听路由变化，重新检查登录状态
    this.$watch('$route', () => {
      this.checkLoginStatus();
    });
    
    // 初始化数据
    this.initData();
  },
  watch: {
    activeTab(newTab) {
      if (this.$route.query.tab !== newTab) {
        this.$router.replace({
          query: { ...this.$route.query, tab: newTab }
        });
      }
    }
  }
};
</script>

<style scoped>
.following-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
  background-color: var(--color-bg-primary);
  min-height: 100vh;
}

/* 顶部导航 */
.following-navbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  background: var(--glass-bg-white);
  padding: 20px 24px;
  border-radius: 16px;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
}

.nav-left h1 {
  margin: 0 0 4px 0;
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.page-subtitle {
  color: var(--color-text-secondary);
  font-size: 14px;
}

/* 主要内容布局 */
.following-content {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}

.left-sidebar {
  flex: 0 0 280px;
}

.main-content {
  flex: 1;
  min-width: 0;
}

/* 关注统计 */
.following-stats {
  background: var(--glass-bg-white);
  border-radius: 16px;
  padding: 20px;
  margin-bottom: 24px;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
}

.following-stats .stat-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 0;
  border-bottom: 1px solid var(--glass-border);
  transition: all 0.3s ease;
  cursor: pointer;
}

.following-stats .stat-item:last-child {
  border-bottom: none;
}

.following-stats .stat-item:hover {
  background: rgba(108, 92, 231, 0.05);
  transform: translateX(8px);
}

.following-stats .stat-icon {
  width: 56px;
  height: 56px;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  color: var(--color-primary);
  transition: all 0.3s ease;
  flex-shrink: 0;
}

.following-stats .user-following {
  background: linear-gradient(135deg, rgba(108, 92, 231, 0.15), rgba(108, 92, 231, 0.05));
}

.following-stats .topic-following {
  background: linear-gradient(135deg, rgba(108, 92, 231, 0.15), rgba(108, 92, 231, 0.05));
}

.following-stats .event-following {
  background: linear-gradient(135deg, rgba(233, 30, 99, 0.15), rgba(233, 30, 99, 0.05));
}

.following-stats .follower-following {
  background: linear-gradient(135deg, rgba(0, 184, 148, 0.15), rgba(0, 184, 148, 0.05));
}

.following-stats .stat-info {
  flex: 1;
}

.following-stats .stat-value {
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text-primary);
  display: block;
  line-height: 1.2;
}

.following-stats .stat-label {
  font-size: 14px;
  color: var(--color-text-secondary);
  display: block;
  margin-top: 4px;
  font-weight: 500;
}

/* 快速导航 */
.quick-nav {
  background: var(--glass-bg-white);
  border-radius: 16px;
  padding: 20px;
  margin-bottom: 24px;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
}

.quick-nav .section-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 16px;
}

.nav-buttons {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.nav-btn {
  width: 100%;
  justify-content: flex-start;
}

/* 标签页内容 */
.tab-content {
  padding: 24px;
  background: var(--glass-bg-white);
  border-radius: 16px;
  box-shadow: var(--glass-shadow);
  border: 1px solid var(--glass-border);
}

.content-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 16px;
}

.content-header h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  display: flex;
  align-items: center;
  gap: 8px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.count-badge {
  background: var(--color-primary);
  color: var(--color-white);
  border-radius: 12px;
  padding: 4px 8px;
  font-size: 14px;
  font-weight: bold;
}

.search-input {
  width: 250px;
}

.search-btn {
  margin-left: 8px;
}

/* 加载状态 */
.loading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 0;
  color: var(--color-text-secondary);
}

.loading-state i {
  font-size: 32px;
  margin-bottom: 16px;
  color: var(--color-primary);
  animation: rotating 2s linear infinite;
}

@keyframes rotating {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

/* 用户网格 */
.users-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

/* 用户卡片 */
.user-card {
  background: var(--color-bg-primary);
  border-radius: 12px;
  padding: 20px;
  transition: all 0.3s;
  border: 1px solid var(--glass-border);
  position: relative;
}

.user-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.1);
}

.user-header {
  display: flex;
  gap: 16px;
  margin-bottom: 16px;
}

.user-avatar {
  border: 3px solid var(--color-primary);
}

.user-info {
  flex: 1;
}

.user-name {
  margin: 0 0 6px 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.user-type {
  margin: 0 0 4px 0;
  font-size: 14px;
  color: var(--color-text-secondary);
}

.user-email {
  margin: 0 0 10px 0;
  font-size: 12px;
  color: var(--color-text-disabled);
}

.user-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.message-limit-tag {
  background-color: #fff7e6;
  border-color: #ffd591;
  color: #fa8c16;
}

.user-stats {
  margin-bottom: 16px;
  padding: 12px;
  background: var(--color-border);
  border-radius: 8px;
}

.user-stats .stat {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--color-text-secondary);
  font-size: 14px;
  margin-bottom: 4px;
}

.user-stats .stat:last-child {
  margin-bottom: 0;
}

.user-stats .stat i {
  color: var(--color-primary);
}

.user-stats .stat-label {
  color: var(--color-text-secondary);
}

.user-stats .stat-value {
  font-weight: 500;
  color: var(--color-text-primary);
}

.user-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.action-btn, .unfollow-btn {
  flex: 1;
}

/* 话题网格 */
.topics-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

/* 话题卡片 */
.topic-card {
  background: var(--color-bg-primary);
  border-radius: 12px;
  padding: 20px;
  transition: all 0.3s;
  border: 1px solid var(--glass-border);
  position: relative;
}

.topic-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.1);
}

.topic-header {
  margin-bottom: 16px;
}

.topic-image {
  margin-bottom: 12px;
  border-radius: 8px;
  overflow: hidden;
}

.topic-img {
  width: 100%;
  height: 150px;
  object-fit: cover;
}

.topic-title {
  margin: 0 0 8px 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.topic-description {
  margin: 0 0 12px 0;
  font-size: 14px;
  color: var(--color-text-secondary);
  line-height: 1.4;
}

.topic-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.topic-tag {
  background-color: #f0f0f0;
  border-color: #e0e0e0;
  color: #666;
}

.topic-stats {
  margin-bottom: 16px;
  padding: 12px;
  background: var(--color-border);
  border-radius: 8px;
}

.topic-stats .stat {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--color-text-secondary);
  font-size: 14px;
  margin-bottom: 4px;
}

.topic-stats .stat:last-child {
  margin-bottom: 0;
}

.topic-stats .stat i {
  color: var(--color-primary);
}

.topic-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  align-items: center;
}

.hot-tag, .new-tag {
  margin-right: 8px;
}

/* 活动网格 */
.events-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

/* 活动卡片 */
.event-card {
  background: var(--color-bg-primary);
  border-radius: 12px;
  padding: 20px;
  transition: all 0.3s;
  border: 1px solid var(--glass-border);
  position: relative;
}

.event-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.1);
}

.event-header {
  margin-bottom: 16px;
}

.event-image {
  margin-bottom: 12px;
  border-radius: 8px;
  overflow: hidden;
}

.event-img {
  width: 100%;
  height: 150px;
  object-fit: cover;
}

.event-title {
  margin: 0 0 8px 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.event-artist {
  margin: 0 0 4px 0;
  font-size: 14px;
  color: var(--color-text-secondary);
}

.event-time {
  margin: 0 0 4px 0;
  font-size: 14px;
  color: var(--color-text-secondary);
}

.event-location {
  margin: 0 0 12px 0;
  font-size: 14px;
  color: var(--color-text-secondary);
}

.event-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.event-stats {
  margin-bottom: 16px;
  padding: 12px;
  background: var(--color-border);
  border-radius: 8px;
}

.event-stats .stat {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--color-text-secondary);
  font-size: 14px;
  margin-bottom: 4px;
}

.event-stats .stat:last-child {
  margin-bottom: 0;
}

.event-stats .stat i {
  color: var(--color-primary);
}

.event-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

/* 空状态 */
.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 300px;
}

.empty-content {
  text-align: center;
  color: var(--color-text-secondary);
}

.empty-icon {
  font-size: 64px;
  margin-bottom: 16px;
  opacity: 0.5;
  color: var(--color-text-disabled);
}

.empty-content h3 {
  margin: 0 0 8px 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.empty-content p {
  margin: 0 0 20px 0;
  font-size: 14px;
  color: var(--color-text-secondary);
}

.empty-btn {
  padding: 12px 24px;
}

/* 对话框样式 */
.topic-dialog,
.event-dialog {
  .el-dialog__header {
    border-bottom: 1px solid var(--color-border);
    padding: 20px;
  }
  
  .el-dialog__body {
    padding: 24px;
  }
  
  .el-dialog__footer {
    border-top: 1px solid var(--color-border);
    padding: 16px 20px;
  }
}

.topic-detail,
.event-detail {
  max-height: 60vh;
  overflow-y: auto;
}

.loading-spinner {
  text-align: center;
  padding: 60px;
  color: var(--color-text-secondary);
  font-size: 16px;
}

.loading-spinner i {
  margin-right: 8px;
}

.empty-detail {
  text-align: center;
  padding: 60px;
  color: var(--color-text-secondary);
}

/* 话题详情样式 */
.topic-info {
  .topic-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    margin-bottom: 16px;
  }
  
  .topic-title {
    margin: 0;
    font-size: 24px;
    font-weight: 700;
    color: var(--color-text-primary);
  }
  
  .topic-description {
    margin: 0 0 20px 0;
    color: var(--color-text-secondary);
    line-height: 1.5;
  }
  
  .topic-stats-detailed {
    display: flex;
    gap: 32px;
    margin-bottom: 20px;
    padding: 16px;
    background: var(--color-background-secondary);
    border-radius: 8px;
  }
  
  .stat-item {
    text-align: center;
  }
  
  .stat-number {
    display: block;
    font-size: 20px;
    font-weight: 700;
    color: var(--color-text-primary);
  }
  
  .stat-label {
    display: block;
    font-size: 14px;
    color: var(--color-text-secondary);
    margin-top: 4px;
  }
  
  .topic-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
  
  .topic-tag {
    font-size: 12px;
  }
}

/* 活动详情样式 */
.event-info {
  .event-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    margin-bottom: 16px;
  }
  
  .event-title {
    margin: 0;
    font-size: 24px;
    font-weight: 700;
    color: var(--color-text-primary);
  }
  
  .event-artist {
    margin: 0 0 20px 0;
    color: var(--color-text-secondary);
    display: flex;
    align-items: center;
    gap: 8px;
  }
  
  .event-meta {
    display: flex;
    flex-direction: column;
    gap: 16px;
    margin-bottom: 24px;
  }
  
  .meta-item {
    display: flex;
    align-items: flex-start;
    gap: 12px;
  }
  
  .meta-label {
    font-size: 14px;
    color: var(--color-text-secondary);
    margin-bottom: 4px;
  }
  
  .meta-value {
    font-size: 16px;
    color: var(--color-text-primary);
    font-weight: 500;
  }
  
  .meta-subvalue {
    font-size: 14px;
    color: var(--color-text-secondary);
  }
  
  .event-description {
    margin-bottom: 24px;
  }
  
  .event-description h3 {
    margin: 0 0 12px 0;
    font-size: 18px;
    font-weight: 600;
    color: var(--color-text-primary);
  }
  
  .event-description p {
    margin: 0;
    color: var(--color-text-secondary);
    line-height: 1.5;
  }
  
  .event-stats {
    display: flex;
    gap: 32px;
    padding: 16px;
    background: var(--color-background-secondary);
    border-radius: 8px;
  }
  
  .stat-item {
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--color-text-secondary);
  }
}

/* 搜索提示 */
.search-tips {
  background-color: #f0f9ff;
  border: 1px solid #d1e9ff;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.search-results-info {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #409eff;
  font-size: 14px;
}

.clear-search-btn {
  margin-left: 16px;
}

/* 发现用户对话框样式 */
.discover-dialog .el-dialog__body {
  padding: 20px;
}

.discover-content {
  max-height: 60vh;
  overflow-y: auto;
}

.discover-search {
  margin-bottom: 20px;
}

.discover-search .el-input {
  margin-bottom: 15px;
}

.search-filters {
  display: flex;
  align-items: center;
  gap: 10px;
}

.reset-filters-btn {
  margin-left: auto;
}

.discover-users-list .users-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(350px, 1fr));
  gap: 16px;
}

.discover-user-card {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 16px;
  transition: all 0.3s;
}

.discover-user-card:hover {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.discover-user-card .user-header {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
}

.discover-user-card .user-info {
  flex: 1;
}

.discover-user-card .user-name {
  margin: 0 0 6px 0;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.discover-user-card .user-type {
  margin: 0 0 8px 0;
}

.discover-user-card .user-email,
.discover-user-card .user-phone {
  margin: 0 0 4px 0;
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 4px;
}

.discover-user-card .user-stats {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

.discover-user-card .stat {
  font-size: 12px;
  color: #606266;
  display: flex;
  align-items: center;
  gap: 4px;
}

.discover-user-card .user-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
  border-top: 1px solid #f0f0f0;
  padding-top: 12px;
}

.discover-user-card .follow-status {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
}

.discover-user-card .mutual-hint {
  margin-bottom: 8px;
}

.discover-user-card .action-btn {
  flex: 1;
}

.discover-user-card .follow-btn {
  flex: 2;
}

.discover-pagination {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}

.discover-users-list .empty-state {
  text-align: center;
  padding: 60px 0;
  color: #909399;
}

.discover-users-list .empty-state i {
  font-size: 48px;
  margin-bottom: 16px;
}

.discover-users-list .empty-state p {
  margin: 0 0 8px 0;
  font-size: 16px;
}

.discover-users-list .empty-state .empty-tip {
  font-size: 14px;
  color: #c0c4cc;
}

.discover-users-list .loading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 0;
  color: #909399;
}

.discover-users-list .loading-state i {
  font-size: 32px;
  margin-bottom: 16px;
  color: #409eff;
  animation: rotating 2s linear infinite;
}

.dialog-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

@media (max-width: 1024px) {
  .following-content {
    flex-direction: column;
  }
  
  .left-sidebar {
    flex: none;
    width: 100%;
  }
  
  .users-grid {
    grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  }
  
  .topics-grid, .events-grid {
    grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  }
  
  .discover-users-list .users-grid {
    grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  }
}

@media (max-width: 768px) {
  .following-container {
    padding: 16px;
  }
  
  .following-navbar {
    flex-direction: column;
    gap: 16px;
    align-items: flex-start;
  }
  
  .content-header {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .header-actions {
    width: 100%;
  }
  
  .search-input {
    flex: 1;
    min-width: 0;
  }
  
  .users-grid, .topics-grid, .events-grid {
    grid-template-columns: 1fr;
  }
  
  .discover-users-list .users-grid {
    grid-template-columns: 1fr;
  }
  
  .discover-user-card .user-header {
    flex-direction: column;
    text-align: center;
  }
  
  .discover-user-card .user-actions {
    flex-direction: column;
  }
  
  .discover-user-card .action-btn {
    width: 100%;
  }
}

@media (max-width: 480px) {
  .user-header {
    flex-direction: column;
    text-align: center;
  }
  
  .user-actions, .topic-actions, .event-actions {
    flex-direction: column;
  }
  
  .action-btn, .unfollow-btn {
    width: 100%;
  }
}
</style>