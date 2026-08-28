<template>
  <div class="chat-container">
    <div class="chat-wrapper">
      <!-- 左侧聊天列表 -->
      <div class="chat-list-sidebar">
        <div class="chat-list-header">
          <div class="header-content">
            <h1 class="main-title">消息</h1>
            <p class="subtitle">与好友畅聊音乐</p>
          </div>
          <button 
            @click="$router.push('/following')"
            class="follow-list-btn"
          >
            关注列表
          </button>
        </div>

        <div class="chat-list-container">
          <div class="chat-list-controls">
            <h3 class="section-title">最近聊天</h3>
            <button 
              @click="showSearch = true"
              class="search-btn"
            >
              <svg xmlns="http://www.w3.org/2000/svg" class="search-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
              </svg>
            </button>
          </div>
          
          <div 
            v-for="chat in conversations" 
            :key="chat.id"
            :class="['chat-list-item', { 'active': currentChat && currentChat.id === chat.id }]"
            @click="openChat(chat)"
          >
            <!-- 删除会话按钮 -->
            <div class="chat-actions">
              <button 
                class="delete-btn" 
                @click.stop="deleteConversation(chat)"
                title="删除会话"
              >
                <svg xmlns="http://www.w3.org/2000/svg" class="icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
                </svg>
              </button>
            </div>
            <div class="avatar-container">
              <div class="avatar-wrapper">
                <img 
                  v-if="getUserAvatar(getOtherUserId(chat))" 
                  :src="getUserAvatar(getOtherUserId(chat))" 
                  class="user-avatar"
                  alt="Avatar"
                  @error="handleAvatarError"
                >
                <div 
                  v-else 
                  class="text-avatar"
                >
                  {{ getAvatarText(getOtherUserId(chat)) }}
                </div>
              </div>
              <span 
                v-if="isUserOnline(getOtherUserId(chat))" 
                class="online-indicator"
              ></span>
            </div>
            <div class="chat-info">
              <div class="chat-header">
                <h4 class="username">{{ getUserName(getOtherUserId(chat)) }}</h4>
                <span class="timestamp">{{ formatLastTime(chat.lastMessageTime) }}</span>
              </div>
              <p class="last-message">{{ chat.lastMessage || '暂无消息' }}</p>
              <div class="chat-footer">
                <span class="status-text" :class="{ 'online': isUserOnline(getOtherUserId(chat)) }">
                  {{ isUserOnline(getOtherUserId(chat)) ? '在线' : '离线' }}
                </span>
                <span 
                  v-if="getUnreadCount(chat) > 0" 
                  class="unread-badge"
                >
                  {{ getUnreadCount(chat) }}
                </span>
              </div>
            </div>
          </div>

          <!-- 空状态 -->
          <div v-if="conversations.length === 0 && !loading" class="empty-state">
            <div class="empty-icon">
              <svg xmlns="http://www.w3.org/2000/svg" class="icon-large" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" d="M8 12h.01M12 12h.01M16 12h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z" />
              </svg>
            </div>
            <h3 class="empty-title">暂无聊天记录</h3>
            <p class="empty-description">去好友列表开始聊天吧</p>
            <button 
              @click="$router.push('/following')"
              class="empty-action-btn"
            >
              去关注列表
            </button>
          </div>

          <!-- 加载状态 -->
          <div v-if="loading" class="loading-state">
            <div class="spinner"></div>
            <p class="loading-text">加载中...</p>
          </div>
        </div>
      </div>

      <!-- 右侧聊天区域 -->
      <div class="chat-main">
        <template v-if="currentChat">
          <div class="chat-main-wrapper">
            <!-- 聊天头部 -->
            <div class="chat-header-bar">
              <div class="friend-info">
                <div class="avatar-wrapper">
                  <img 
                    v-if="getCurrentFriendAvatar()" 
                    :src="getCurrentFriendAvatar()" 
                    class="friend-avatar"
                    alt="Avatar"
                    @error="handleAvatarError"
                  >
                  <div 
                    v-else 
                    class="text-avatar"
                  >
                    {{ getAvatarText(getOtherUserId(currentChat)) }}
                  </div>
                </div>
                <div class="friend-details">
                  <h3 class="friend-name">{{ getCurrentFriendName() }}</h3>
                  <div class="status-container">
                    <span 
                      class="status-indicator" 
                      :class="{ 'online': isCurrentFriendOnline() }"
                    >
                      {{ isCurrentFriendOnline() ? '在线' : getLastSeenText() }}
                    </span>
                    <span v-if="relationshipInfo" class="relationship-badge">
                      <span 
                        v-if="relationshipInfo.isMutual" 
                        class="mutual-badge"
                      >
                        互相关注
                      </span>
                      <span 
                        v-else-if="relationshipInfo.isFollowing" 
                        class="following-badge"
                      >
                        单向关注
                      </span>
                      <span 
                        v-else 
                        class="not-following-badge"
                      >
                        未关注
                      </span>
                    </span>
                  </div>
                  <!-- 消息限制提示 -->
                  <div 
                    v-if="relationshipInfo && !relationshipInfo.isMutual" 
                    class="message-limit-warning"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" class="warning-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                      <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M13 16h-1v-4h-1m1-4h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z" />
                    </svg>
                    <span>单向关注只能发送 {{ maxOneWayMessages }} 条消息，已发送 {{ relationshipInfo.sentCount || 0 }} 条</span>
                    <div class="limit-progress-track">
                      <div 
                        class="limit-progress-bar"
                        :style="{ width: `${getMessageLimitPercentage()}%`, backgroundColor: getMessageLimitColor() }"
                      ></div>
                    </div>
                  </div>
                </div>
              </div>
              <div class="header-actions">
                <div class="dropdown-container" @click="showDropdown = !showDropdown">
                  <button class="action-btn">
                    <svg xmlns="http://www.w3.org/2000/svg" class="action-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                      <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 5v.01M12 12v.01M12 19v.01M12 6a1 1 0 110-2 1 1 0 010 2zm0 7a1 1 0 110-2 1 1 0 010 2zm0 7a1 1 0 110-2 1 1 0 010 2z" />
                    </svg>
                  </button>
                  <div v-if="showDropdown" class="dropdown-menu">
                    <button @click="clearChatHistory" class="dropdown-item">清空聊天记录</button>
                    <button @click="openReportDialog" class="dropdown-item">举报用户</button>
                  </div>
                </div>
              </div>
            </div>

            <!-- 消息区域 -->
            <div class="messages-container" ref="messagesContainer">
              <div class="messages-content">
                <div v-if="loadingMessages" class="messages-loading">
                  <div class="loading-spinner"></div>
                  <span class="loading-message">加载消息中...</span>
                </div>
                
                <div v-else-if="messages.length === 0" class="no-messages">
                  <div class="no-messages-icon">
                    <svg xmlns="http://www.w3.org/2000/svg" class="icon-medium" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                      <path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" d="M8 12h.01M12 12h.01M16 12h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z" />
                    </svg>
                  </div>
                  <p class="no-messages-text">开始聊天吧</p>
                </div>
                
                <div v-else class="messages-list">
                  <div 
                    v-for="message in messages" 
                    :key="message.id"
                    :class="['message-wrapper', message.senderId === currentUser.id ? 'own-message' : 'friend-message']"
                  >
                    <div v-if="message.senderId !== currentUser.id" class="message-avatar">
                      <img 
                        :src="getCurrentFriendAvatar()" 
                        class="avatar-small"
                        alt="Avatar"
                      >
                    </div>
                    <div class="message-content-wrapper" :class="message.senderId === currentUser.id ? 'own-content' : 'friend-content'">
                      <div 
                        :class="[
                          'message-bubble',
                          message.senderId === currentUser.id 
                            ? 'own-bubble' 
                            : 'friend-bubble'
                        ]"
                      >
                        <p class="message-text">{{ message.content }}</p>
                        
                        <!-- 分享内容预览 -->
                        <div 
                          v-if="message.shareType" 
                          @click="$event => handleShareClick(message, $event)"
                          :class="[
                            'share-preview',
                            message.senderId === currentUser.id ? 'own-share' : 'friend-share'
                          ]"
                        >
                          <!-- 动态分享 -->
                          <div v-if="message.shareType === 'POST'" class="post-share">
                            <div class="share-header">
                              <span class="share-label">分享的动态</span>
                            </div>
                            <p class="share-text">
                              {{ message.shareContent || '动态分享' }}
                            </p>
                            <img v-if="message.shareImage" :src="message.shareImage" class="share-image" alt="Post image">
                          </div>
                          
                          <!-- 商品分享 -->
                          <div v-else-if="message.shareType === 'PRODUCT'" class="product-share">
                            <img 
                              :src="message.shareImage || 'https://via.placeholder.com/150?text=Product'" 
                              class="product-image"
                              alt="Product"
                            >
                            <div class="product-details">
                              <div class="product-title">
                                {{ message.shareTitle || '商品分享' }}
                              </div>
                              <div v-if="message.shareContent" class="product-price">¥{{ message.shareContent }}</div>
                            </div>
                          </div>
                          
                          <!-- 歌曲分享 -->
                          <div v-else-if="message.shareType === 'MUSIC' || message.shareType === 'song'" class="music-share">
                            <div class="music-cover-container">
                              <img 
                                :src="message.shareImage || 'https://via.placeholder.com/150?text=Music'" 
                                class="music-image"
                                alt="Music"
                              >
                              <button 
                                class="music-play-button"
                                @click.stop="playSharedMusic(message)"
                                title="播放歌曲"
                              >
                                <svg xmlns="http://www.w3.org/2000/svg" class="play-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M14.752 11.168l-3.197-2.132A1 1 0 0010 9.87v4.263a1 1 0 001.555.832l3.197-2.132a1 1 0 000-1.664z" />
                                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
                                </svg>
                              </button>
                            </div>
                            <div class="music-details">
                              <div class="music-title">
                                {{ message.shareTitle || '歌曲分享' }}
                              </div>
                              <div class="music-artist">
                                {{ message.shareContent || '分享的歌曲' }}
                              </div>
                            </div>
                          </div>
                          
                          <!-- 活动分享 -->
                          <div v-else-if="message.shareType === 'EVENT' || message.shareType === 'event'" class="event-share">
                            <img 
                              :src="message.shareImage || 'https://via.placeholder.com/150?text=Event'" 
                              class="event-image"
                              alt="Event"
                            >
                            <div class="event-details">
                              <div class="event-title">{{ message.shareTitle || '活动分享' }}</div>
                              <div class="event-artist">{{ message.shareContent || '分享的活动' }}</div>
                            </div>
                          </div>

                          <!-- ========== 新增：歌单分享 ========== -->
                          <div v-else-if="message.shareType === 'playlist'" class="playlist-share">
                            <img 
                              :src="message.shareImage || 'https://via.placeholder.com/150?text=Playlist'" 
                              class="playlist-image"
                              alt="Playlist"
                            >
                            <div class="playlist-details">
                              <div class="playlist-title">{{ message.shareTitle || '歌单分享' }}</div>
                              <div class="playlist-desc">{{ message.shareContent || '分享的歌单' }}</div>
                            </div>
                          </div>
                        </div>
                        
                        <span class="message-time">
                          {{ formatMessageTime(message.sendTime) }}
                        </span>
                      </div>
                      <div v-if="message.senderId === currentUser.id" class="message-status">
                        <svg 
                          v-if="message.isRead" 
                          xmlns="http://www.w3.org/2000/svg" 
                          class="status-icon read" 
                          fill="none" 
                          viewBox="0 0 24 24" 
                          stroke="currentColor"
                        >
                          <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M5 13l4 4L19 7" />
                        </svg>
                        <svg 
                          v-else 
                          xmlns="http://www.w3.org/2000/svg" 
                          class="status-icon" 
                          :class="message.isDelivered ? 'delivered' : 'sent'" 
                          fill="none" 
                          viewBox="0 0 24 24" 
                          stroke="currentColor"
                        >
                          <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M5 13l4 4L19 7" />
                        </svg>
                        <span class="status-text">
                          {{ getStatusText(message) }}
                        </span>
                      </div>
                    </div>
                  </div>
                  
                  <!-- 加载更多 -->
                  <div v-if="hasMoreMessages && !loadingMore" class="load-more-container">
                    <button 
                      @click="loadMoreMessages"
                      class="load-more-btn"
                    >
                      加载更多消息
                    </button>
                  </div>
                </div>
              </div>
            </div>

            <!-- 分享预览 -->
            <div v-if="showSharePreview && shareData" class="share-preview-modal">
              <div class="share-preview-content">
                <div class="preview-header">
                  <span class="preview-title">分享内容</span>
                  <button 
                    @click="closeSharePreview"
                    class="close-preview-btn"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" class="close-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                      <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12" />
                    </svg>
                  </button>
                </div>
                
                <div class="preview-content">
                  <div v-if="shareData.shareType === 'POST'" class="preview-post">
                    <div class="preview-header">
                      <img 
                        :src="shareData.shareImage || 'https://via.placeholder.com/150?text=Post'" 
                        class="preview-icon"
                        alt="Post"
                      >
                      <span class="preview-label">分享的动态</span>
                    </div>
                    <p class="preview-text">{{ shareData.shareContent || '动态分享' }}</p>
                    <img v-if="shareData.shareImage" :src="shareData.shareImage" class="preview-image" alt="Post image">
                  </div>
                  
                  <div v-else-if="shareData.shareType === 'PRODUCT'" class="preview-product">
                    <img 
                      :src="shareData.shareImage || 'https://via.placeholder.com/150?text=Product'" 
                      class="product-preview-image"
                      alt="Product"
                    >
                    <div class="product-preview-details">
                      <div class="product-preview-title">{{ shareData.shareTitle || '商品分享' }}</div>
                      <div v-if="shareData.shareContent" class="product-preview-price">¥{{ shareData.shareContent }}</div>
                    </div>
                  </div>
                  
                  <!-- 活动分享 -->
                  <div v-else-if="shareData.shareType === 'EVENT' || shareData.shareType === 'event'" class="preview-event">
                    <img 
                      :src="shareData.shareImage || 'https://via.placeholder.com/150?text=Event'" 
                      class="event-preview-image"
                      alt="Event"
                    >
                    <div class="event-preview-details">
                      <div class="event-preview-title">{{ shareData.shareTitle || '活动分享' }}</div>
                      <div class="event-preview-artist">{{ shareData.shareContent || '分享的活动' }}</div>
                    </div>
                  </div>
                  
                  <div v-else-if="shareData.shareType === 'MUSIC' || shareData.shareType === 'song'" class="preview-music">
                    <img 
                      :src="shareData.shareImage || 'https://via.placeholder.com/150?text=Music'" 
                      class="music-preview-image"
                      alt="Music"
                    >
                    <div class="music-preview-details">
                      <div class="music-preview-title">{{ shareData.shareTitle || '歌曲分享' }}</div>
                      <div class="music-preview-artist">{{ shareData.shareContent || '分享的歌曲' }}</div>
                    </div>
                  </div>

                  <!-- ========== 新增：歌单分享预览 ========== -->
                  <div v-else-if="shareData.shareType === 'playlist'" class="preview-playlist">
                    <img 
                      :src="shareData.shareImage || 'https://via.placeholder.com/150?text=Playlist'" 
                      class="playlist-preview-image"
                      alt="Playlist"
                    >
                    <div class="playlist-preview-details">
                      <div class="playlist-preview-title">{{ shareData.shareTitle || '歌单分享' }}</div>
                      <div class="playlist-preview-desc">{{ shareData.shareContent || '分享的歌单' }}</div>
                    </div>
                  </div>
                </div>
                
                <!-- 发送按钮 -->
                <div class="preview-actions">
                  <button 
                    @click="sendShareMessage"
                    class="preview-send-btn"
                  >
                    发送
                  </button>
                </div>
              </div>
            </div>

            <!-- 输入区域 -->
            <div class="input-container">
              <div class="input-wrapper">
                <div class="input-field-container">
                  <textarea
                    v-model="newMessage"
                    placeholder="输入消息..."
                    rows="2"
                    @keydown.enter="handleKeydown"
                    ref="messageInput"
                    :disabled="!currentChat || isMessageLimitReached()"
                    class="message-input"
                  ></textarea>
                  
                  <div class="input-actions">
                    <button 
                      @click="toggleEmoji"
                      :class="['emoji-btn', { 'active': showEmoji }]"
                      :disabled="isMessageLimitReached()"
                    >
                      <svg xmlns="http://www.w3.org/2000/svg" class="emoji-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M14.828 14.828a4 4 0 01-5.656 0M9 10h.01M15 10h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
                      </svg>
                    </button>
                    <button 
                      @click="sendMessage"
                      :disabled="(!newMessage.trim() && !shareData) || !currentChat || sending || isMessageLimitReached()"
                      :class="[
                        'send-btn',
                        (!newMessage.trim() && !shareData) || !currentChat || sending || isMessageLimitReached() 
                          ? 'disabled' 
                          : 'active'
                      ]"
                    >
                      <svg xmlns="http://www.w3.org/2000/svg" class="send-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 19l9 2-9-18-9 18 9-2zm0 0v-8" />
                      </svg>
                    </button>
                  </div>
                </div>
              </div>

              <!-- 消息限制提示 -->
              <div v-if="isMessageLimitReached()" class="message-limit-alert">
                <svg xmlns="http://www.w3.org/2000/svg" class="alert-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-.77-1.964-.77-2.732 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
                </svg>
                <span class="alert-text">单向关注只能发送 {{ maxOneWayMessages }} 条消息，请互相关注后继续聊天</span>
                <button 
                  v-if="relationshipInfo && !relationshipInfo.isMutual && relationshipInfo.isFollower && !relationshipInfo.isFollowing"
                  @click="followBack"
                  class="follow-back-btn"
                >
                  回关
                </button>
              </div>

              <!-- 表情选择器 -->
              <div v-if="showEmoji" class="emoji-picker-container">
                <div class="emoji-grid">
                  <span 
                    v-for="(emoji, index) in emojis" 
                    :key="index"
                    @click="addEmoji(emoji)"
                    class="emoji-item"
                  >
                    {{ emoji }}
                  </span>
                </div>
              </div>
            </div>
          </div>
        </template>
        <template v-else>
          <!-- 空状态 -->
          <div class="empty-chat-state">
            <div class="empty-chat-icon">
              <svg xmlns="http://www.w3.org/2000/svg" class="empty-chat-icon-large" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" d="M8 12h.01M12 12h.01M16 12h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z" />
              </svg>
            </div>
            <h3 class="empty-chat-title">选择好友开始聊天</h3>
            <p class="empty-chat-description">与好友分享音乐和生活</p>
            <button 
              @click="$router.push('/following')"
              class="empty-chat-action-btn"
            >
              去好友列表
            </button>
          </div>
        </template>
      </div>
    </div>

    <!-- 搜索对话框 -->
    <div v-if="showSearch" class="search-modal">
      <div class="search-dialog">
        <h2 class="search-title">搜索聊天</h2>
        <div class="search-content">
          <input
            v-model="searchKeyword"
            placeholder="搜索好友或聊天记录..."
            @input="handleSearch"
            class="search-input"
          >
          
          <div v-if="searchResults.length > 0" class="search-results">
            <div 
              v-for="result in searchResults" 
              :key="result.id"
              @click="openChatFromSearch(result)"
              class="search-result-item"
            >
              <img :src="result.avatar" class="result-avatar" alt="Avatar">
              <div class="result-info">
                <h4 class="result-name">{{ result.name }}</h4>
                <p v-if="result.lastMessage" class="result-message">{{ result.lastMessage }}</p>
              </div>
            </div>
          </div>
          
          <div v-else-if="searchKeyword" class="no-results">
            <div class="no-results-icon">
              <svg xmlns="http://www.w3.org/2000/svg" class="no-results-icon-large" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
              </svg>
            </div>
            <p class="no-results-text">未找到相关聊天记录</p>
          </div>
        </div>
        <div class="search-actions">
          <button 
            @click="showSearch = false"
            class="close-search-btn"
          >
            关闭
          </button>
        </div>
      </div>
    </div>

    <!-- 好友资料对话框 -->
    <div v-if="showProfileDialog" class="profile-modal">
      <div class="profile-dialog">
        <h2 class="profile-title">好友资料</h2>
        <div v-if="currentProfile" class="profile-content">
          <div class="profile-header">
            <img :src="currentProfile.avatar" class="profile-avatar" alt="Avatar">
            <div class="profile-info">
              <h3 class="profile-name">{{ currentProfile.name }}</h3>
              <p class="profile-bio">{{ currentProfile.bio || '这个用户很懒，什么都没有写' }}</p>
              <span :class="currentProfile.isOnline ? 'online-status' : 'offline-status'" class="status-badge">
                <svg xmlns="http://www.w3.org/2000/svg" class="status-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" />
                </svg>
                {{ currentProfile.isOnline ? '在线' : '离线' }}
              </span>
            </div>
          </div>

          <div class="profile-stats">
            <div class="stat-item">
              <div class="stat-value">{{ currentProfile.musicCompatibility || 0 }}%</div>
              <div class="stat-label">音乐匹配度</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ currentProfile.commonLikes || 0 }}</div>
              <div class="stat-label">共同喜好</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ currentProfile.interactionStats?.chatCount || 0 }}</div>
              <div class="stat-label">聊天次数</div>
            </div>
          </div>

          <div class="music-preferences">
            <h4 class="preferences-title">音乐偏好</h4>
            <div class="preferences-list">
              <span 
                v-for="(preference, index) in currentProfile.musicPreferences" 
                :key="index"
                class="preference-tag"
              >
                {{ preference }}
              </span>
              <div v-if="!currentProfile.musicPreferences || currentProfile.musicPreferences.length === 0" class="no-preferences">
                暂无音乐偏好信息
              </div>
            </div>
          </div>

          <div class="interaction-stats">
            <h4 class="stats-title">互动统计</h4>
            <div class="stats-list">
              <div class="stat-row">
                <svg xmlns="http://www.w3.org/2000/svg" class="stat-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 12h.01M12 12h.01M16 12h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z" />
                </svg>
                <span>聊天消息：{{ currentProfile.interactionStats?.chatCount || 0 }} 条</span>
              </div>
              <div class="stat-row">
                <svg xmlns="http://www.w3.org/2000/svg" class="stat-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8.684 13.342C8.886 12.938 9 12.482 9 12c0-.482-.114-.938-.316-1.342m0 2.684a3 3 0 110-2.684m0 2.684l6.632 3.316m-6.632-6l6.632-3.316m0 0a3 3 0 105.367-2.684 3 3 0 00-5.367 2.684zm0 9.316a3 3 0 105.368 2.684 3 3 0 00-5.368-2.684z" />
                </svg>
                <span>音乐分享：{{ currentProfile.interactionStats?.musicShared || 0 }} 次</span>
              </div>
              <div class="stat-row">
                <svg xmlns="http://www.w3.org/2000/svg" class="stat-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M7 21a4 4 0 01-4-4V5a2 2 0 012-2h4a2 2 0 012 2v12a4 4 0 01-4 4zm0 0h12a2 2 0 002-2v-4a2 2 0 00-2-2h-2.343M11 7.343l1.657-1.657a2 2 0 012.828 0l2.829 2.829a2 2 0 010 2.828l-8.486 8.485M7 17h.01" />
                </svg>
                <span>共同歌单：{{ currentProfile.interactionStats?.commonPlaylists || 0 }} 个</span>
              </div>
            </div>
          </div>

          <div class="last-active">
            <svg xmlns="http://www.w3.org/2000/svg" class="time-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
            </svg>
            <span>最后活跃：{{ formatLastTime(currentProfile.lastActive || currentProfile.lastSeen) }}</span>
          </div>
        </div>
        <div class="profile-actions">
          <button 
            @click="showProfileDialog = false"
            class="close-profile-btn"
          >
            关闭
          </button>
        </div>
      </div>
    </div>
    
    <!-- 动态详情对话框 -->
    <div v-if="showPostDetailDialog" class="post-detail-modal">
      <div class="post-detail-dialog">
        <div class="post-detail-header">
          <h2 class="post-detail-title">动态详情</h2>
          <button 
            @click="closePostDetailDialog"
            class="close-post-detail-btn"
          >
            <svg xmlns="http://www.w3.org/2000/svg" class="close-icon" fill="none" viewBox="0 0 24 24" stroke="currentColor">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>
        
        <div v-if="postDetailData" class="post-detail-content">
          <div class="post-detail-user">
            <div class="user-avatar">
              <img 
                :src="postDetailData.avatar || postDetailData.userAvatar || 'https://via.placeholder.com/150?text=User'" 
                class="avatar-medium"
                alt="User"
              >
            </div>
            <div class="user-info">
              <h3 class="user-name">{{ postDetailData.username || postDetailData.userName || postDetailData.name || '音乐爱好者' }}</h3>
              <p class="post-time">{{ postDetailData.createTime || postDetailData.postTime || new Date().toLocaleString('zh-CN') }}</p>
            </div>
          </div>
          
          <div class="post-content">
            <p class="post-text">{{ postDetailData.shareContent || '这是从聊天分享的动态内容，这里可以展示完整的动态信息...' }}</p>
            
            <div v-if="postDetailData.shareImage" class="post-images">
              <img :src="postDetailData.shareImage" class="post-image" alt="Post image">
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import SockJS from 'sockjs-client';
import * as Stomp from 'stompjs';
import axios from 'axios';

export default {
  name: 'ChatView',
  data() {
    return {
      currentUser: {
        id: null,
        username: '当前用户',
        token: null,
        name: '',
        avatar: ''
      },
      
      currentChat: null,
      newMessage: '',
      showSearch: false,
      searchKeyword: '',
      showEmoji: false,
      showProfileDialog: false,
      showDropdown: false,
      searchResults: [],
      currentProfile: null,
      followedUsers: [], // 关注的用户列表

      
      shareData: null,
      showSharePreview: false,
      
      // 动态详情对话框
      showPostDetailDialog: false,
      postDetailData: null,
      comments: [],
      newComment: '',
      loadingComments: false,
      

      
      // 关系信息
      relationshipInfo: null,
      maxOneWayMessages: 5,
      
      // WebSocket相关
      stompClient: null,
      connected: false,
      reconnectAttempts: 0,
      maxReconnectAttempts: 5,
      
      // 数据相关
      conversations: [],
      messages: [],
      onlineUsers: new Set(),

      userTyping: null,
      
      // 用户缓存
      userCache: {},
      
      // 加载状态
      loading: false,
      loadingMessages: false,
      loadingMore: false,
      sending: false,
      
      // 分页相关
      currentPage: 0,
      pageSize: 20,
      hasMoreMessages: true,
      
      // 在线状态轮询
      onlineStatusInterval: null,
      
      emojis: [
        '😀', '😃', '😄', '😁', '😆', '😅', '😂', '🤣', '😊', '😇',
        '🙂', '🙃', '😉', '😌', '😍', '🥰', '😘', '😗', '😙', '😚',
        '😋', '😛', '😝', '😜', '🤪', '🤨', '🧐', '🤓', '😎', '🤩',
        '🥳', '😏', '😒', '😞', '😔', '😟', '😕', '🙁', '☹️', '😣',
        '😖', '😫', '😩', '🥺', '😢', '😭', '😤', '😠', '😡', '🤬',
        '🤯', '😳', '🥵', '🥶', '😱', '😨', '😰', '😥', '😓', '🤗',
        '🤔', '🤭', '🤫', '🤥', '😶', '😐', '😑', '😬', '🙄', '😯',
        '😦', '😧', '😮', '😲', '🥱', '😴', '🤤', '😪', '😵', '🤐',
        '🥴', '🤢', '🤮', '🤧', '😷', '🤒', '🤕', '🤑', '🤠', '😈',
        '👿', '👹', '👺', '🤡', '💩', '👻', '💀', '☠️', '👽', '👾',
        '🤖', '🎃', '😺', '😸', '😹', '😻', '😼', '😽', '🙀', '😿',
        '😾', '🤲', '👐', '🙌', '👏', '🤝', '👍', '👎', '👊', '✊',
        '🤛', '🤜', '🤞', '✌️', '🤟', '🤘', '👌', '👈', '👉', '👆',
        '👇', '☝️', '✋', '🤚', '🖐', '🖖', '👋', '🤙', '💪', '🖕',
        '✍️', '🙏', '💍', '💄', '💋', '👄', '👅', '👂', '👃', '👣',
        '👁', '👀', '🧠', '🗣', '👤', '👥', '👶', '👧', '🧒', '👦',
        '👩', '🧑', '👨', '👱', '🧔', '👵', '🧓', '👴', '👲', '👳',
        '🧕', '👮', '👷', '💂', '🕵️', '👩', '💼', '👨', '💼', '👩',
        '🎵', '🎶', '🎸', '🎹', '🎺', '🎻', '🥁', '🎧', '🎤', '🎼'
      ]
    };
  },
  
  computed: {
    apiBaseUrl() {
      return process.env.VUE_APP_API_BASE_URL || 'http://localhost:8081';
    },
    
    wsBaseUrl() {
      return process.env.VUE_APP_WS_URL || 'http://localhost:8081';
    }
  },
  
  methods: {
    // ==================== 新增：分享计数相关方法 ====================
    
    /**
     * 更新分享计数（在发送分享消息前调用）
     */
    async updateShareCount(shareType, shareId) {
      if (!shareType || !shareId || !this.currentUser.id) {
        console.warn('无法更新分享计数：缺少参数', { shareType, shareId, userId: this.currentUser.id });
        return false;
      }
      
      try {
        console.log('开始更新分享计数:', { shareType, shareId, userId: this.currentUser.id });
        
        // 使用新的统一分享API
        const apiEndpoint = `${this.apiBaseUrl}/api/share`;
        const requestData = {
          resourceId: shareId,
          resourceType: shareType,
          timestamp: Date.now()
        };
        
        // 如果是聊天分享，需要添加目标用户ID
        if (this.currentChat) {
          const targetUserId = this.getOtherUserId(this.currentChat);
          if (targetUserId) {
            requestData.targetUserId = targetUserId.toString();
          }
        }
        
        const response = await axios.post(apiEndpoint, requestData, {
          headers: {
            'Content-Type': 'application/json',
            'userid': this.currentUser.id
          }
        });
        
        if (response.data.success) {
          console.log('分享计数更新成功:', response.data);
          
          // 如果是从社区页面分享，可以在这里触发社区页面的更新
          if (this.$route.query.from === 'community') {
            this.$emit('shareCountUpdated', {
              id: shareId,
              count: response.data.data.shareCount
            });
          }
          
          return true;
        } else {
          console.warn('分享计数更新失败:', response.data);
          return false;
        }
      } catch (error) {
        console.error('更新分享计数时出错:', error);
        // 不要因为分享计数更新失败而阻止消息发送
        return false;
      }
    },
    
    /**
     * 发送分享消息（集成分享计数更新）
     */
    async sendShareMessage() {
      if (this.isMessageLimitReached()) {
        this.$message.warning(`单向关注只能发送 ${this.maxOneWayMessages} 条消息，请互相关注后继续聊天`);
        return;
      }

      if (!this.shareData || !this.currentChat || this.sending) {
        return;
      }

      try {
        this.sending = true;
        const otherUserId = this.getOtherUserId(this.currentChat);

        // 生成客户端唯一ID
        const clientMessageId = Date.now() + '-' + Math.random().toString(36).substr(2, 9);

        // 1. 先更新分享计数
        if (this.shareData.shareType && this.shareData.shareId) {
          await this.updateShareCount(this.shareData.shareType, this.shareData.shareId);
        }

        // 2. 发送消息
        const messageData = {
          senderId: this.currentUser.id,
          receiverId: otherUserId,
          messageType: this.shareData.shareType || 'SHARE',
          content: this.newMessage.trim() || '',   // 确保 content 不为 undefined
          clientMessageId: clientMessageId          // 新增
        };

        // 添加分享数据
        Object.assign(messageData, {
          shareType: this.shareData.shareType,
          shareId: this.shareData.shareId,
          shareTitle: this.shareData.shareTitle,
          shareContent: this.shareData.shareContent,
          shareImage: this.shareData.shareImage,
          shareUrl: this.shareData.shareUrl,
          shareAudioUrl: this.shareData.audioUrl || '',
          userAvatar: this.shareData.avatar || this.shareData.userAvatar || this.currentUser.avatar || this.currentUser.userAvatar
        });

        if (this.stompClient && this.connected) {
          this.stompClient.send('/app/chat.sendMessage', {}, JSON.stringify(messageData));

          const tempMessage = {
            id: Date.now(),
            ...messageData,
            sendTime: new Date().toISOString(),
            isRead: false,
            isDelivered: false,
            status: 'SENDING',
            clientMessageId: clientMessageId
          };

          this.messages.push(tempMessage);

          // 更新已发送消息计数
          if (this.relationshipInfo && !this.relationshipInfo.isMutual) {
            this.relationshipInfo.sentCount = (this.relationshipInfo.sentCount || 0) + 1;
          }

          // 清空输入和分享数据
          this.clearShareData();

          this.$nextTick(() => {
            this.scrollToBottom();
          });

          this.sendTypingStatus(false);
        } else {
            // 使用HTTP API发送
            const response = await axios.post(`${this.apiBaseUrl}/api/chat/send`, messageData);

            if (response.data.success) {
              // 更新已发送消息计数
              if (this.relationshipInfo && !this.relationshipInfo.isMutual) {
                this.relationshipInfo.sentCount = (this.relationshipInfo.sentCount || 0) + 1;
              }
              this.clearShareData();
              this.loadChatHistory();
            } else {
              this.$message.error('消息发送失败');
            }
          }
      } catch (error) {
        console.error('发送分享消息失败:', error);
        this.$message.error('消息发送失败');
      } finally {
        this.sending = false;
      }
    },
    
    /**
     * 清空分享相关数据
     */
    clearShareData() {
      this.newMessage = '';
      this.shareData = null;
      this.showSharePreview = false;
    },
    
    // ==================== 修改的发送消息方法 ====================
    async sendMessage() {
      // 如果是分享消息，使用专门的发送方法
      if (this.shareData) {
        await this.sendShareMessage();
        return;
      }

      if (this.isMessageLimitReached()) {
        this.$message.warning(`单向关注只能发送 ${this.maxOneWayMessages} 条消息，请互相关注后继续聊天`);
        return;
      }

      if (!this.newMessage.trim() || !this.currentChat || this.sending) {
        return;
      }

      try {
        this.sending = true;
        const otherUserId = this.getOtherUserId(this.currentChat);
        
        // 生成客户端唯一ID
        const clientMessageId = Date.now() + '-' + Math.random().toString(36).substr(2, 9);

        const messageData = {
          senderId: this.currentUser.id,
          receiverId: otherUserId,
          messageType: 'TEXT',
          content: this.newMessage.trim(),
          clientMessageId: clientMessageId   // 新增
        };

        if (this.stompClient && this.connected) {
          this.stompClient.send('/app/chat.sendMessage', {}, JSON.stringify(messageData));

          const tempMessage = {
            id: Date.now(),
            ...messageData,
            sendTime: new Date().toISOString(),
            isRead: false,
            isDelivered: false,
            status: 'SENDING',
            clientMessageId: clientMessageId   // 保存到临时消息
          };

          this.messages.push(tempMessage);
          this.newMessage = '';

          // 更新已发送消息计数
          if (this.relationshipInfo && !this.relationshipInfo.isMutual) {
            this.relationshipInfo.sentCount = (this.relationshipInfo.sentCount || 0) + 1;
          }

          this.$nextTick(() => {
            this.scrollToBottom();
          });

          this.sendTypingStatus(false);
        } else {
          const response = await axios.post(`${this.apiBaseUrl}/api/chat/send`, messageData);

          if (response.data.success) {
            // 更新已发送消息计数
            if (this.relationshipInfo && !this.relationshipInfo.isMutual) {
              this.relationshipInfo.sentCount = (this.relationshipInfo.sentCount || 0) + 1;
            }
            this.newMessage = '';
            this.loadChatHistory();
          } else {
            this.$message.error('消息发送失败');
          }
        }
      } catch (error) {
        console.error('发送消息失败:', error);
        this.$message.error('消息发送失败');
      } finally {
        this.sending = false;
      }
    },
    
    // ==================== 修改的处理分享内容方法 ====================
    handleShareContent() {
      const query = this.$route.query;
      
      if (query.shareType && query.shareId) {
        console.log('从URL参数处理分享内容:', query);
        
        // 构建分享数据
        this.shareData = {
          shareType: query.shareType,
          shareId: query.shareId,
          shareContent: query.shareContent || query.postContent || '',
          shareTitle: query.shareTitle || query.postTitle || '',
          shareImage: query.shareImage || query.postImage || '',
          shareUrl: query.shareUrl || '',
          audioUrl: query.audioUrl || '',
          avatar: query.avatar || query.userAvatar || '',
          userAvatar: query.avatar || query.userAvatar || ''
        };
        
        // 设置默认消息（只有当输入框为空时）
        if (!this.newMessage.trim()) {
          let defaultMessage = '';
          switch (query.shareType) {
            case 'POST':
              defaultMessage = `分享一个动态：${this.shareData.shareContent ? 
                this.shareData.shareContent.substring(0, 50) + '...' : '看看这个动态'}`;
              break;
            case 'PRODUCT':
              defaultMessage = `分享一个商品：${this.shareData.shareTitle || '商品'}`;
              if (this.shareData.shareContent) {
                defaultMessage += `，${this.shareData.shareContent}`;
              }
              break;
            case 'MUSIC':
            case 'song':
              defaultMessage = `分享一首歌曲：${this.shareData.shareTitle || '歌曲'} - ${this.shareData.shareContent || '未知艺术家'}`;
              break;
            case 'EVENT':
            case 'event':
              defaultMessage = `分享一个活动：${this.shareData.shareTitle || '活动'}`;
              if (this.shareData.shareContent) {
                defaultMessage += `，${this.shareData.shareContent}`;
              }
              break;
            // ========== 新增：歌单分享 ==========
            case 'playlist':
              defaultMessage = `分享一个歌单：${this.shareData.shareTitle || '歌单'}`;
              if (this.shareData.shareContent) {
                defaultMessage += `，${this.shareData.shareContent}`;
              }
              break;
          }
          this.newMessage = defaultMessage;
        }
        
        // 检查是否有指定的好友ID
        const friendId = query.friend_id || query.friendId;
        if (friendId) {
          const parsedFriendId = parseInt(friendId);
          if (parsedFriendId) {
            console.log('从URL参数打开聊天并分享内容:', parsedFriendId);
            
            // 延迟处理，确保组件已初始化
            this.$nextTick(async () => {
              // 预加载该用户信息
              await this.preloadUserInfo([parsedFriendId]);
              
              let chat = this.conversations.find(c => 
                c.user1Id == parsedFriendId || c.user2Id == parsedFriendId
              );
              
              if (chat) {
                // 打开已有会话
                await this.openChat(chat);
              } else {
                // 创建新会话
                await this.createNewChatWithFriend(parsedFriendId);
              }
              
              // 关系信息加载完成后，显示分享预览
              if (this.shareData) {
                this.showSharePreview = true;
              }
              
              // 滚动到底部
              this.$nextTick(() => {
                this.scrollToBottom();
              });
            });
          }
        } else {
          // 如果没有指定好友ID，直接显示分享预览
          if (this.shareData) {
            this.showSharePreview = true;
          }
        }
        
        // 清除URL参数，避免重复处理
        setTimeout(() => {
          this.$router.replace({ path: '/chat', query: {} });
        }, 100);
      }
    },
    
    // ==================== 原有的其他方法保持不变 ====================
    // 加载用户信息
    loadUserInfo() {
      try {
        // 从localStorage获取用户信息
        const userStr = localStorage.getItem('user');
        if (userStr) {
          const user = JSON.parse(userStr);
          this.currentUser.id = user.id || user.userId || user.user_id;
          this.currentUser.username = user.username || user.nickname || user.name || '当前用户';
          this.currentUser.name = user.name || user.username || '当前用户';
          this.currentUser.avatar = user.avatar || user.avatarUrl || '';
          console.log('从localStorage加载用户信息:', this.currentUser);
        }
        
        // 从Vuex获取用户信息（如果有）
        if (this.$store && this.$store.state.currentUser) {
          const storeUser = this.$store.state.currentUser;
          this.currentUser.id = this.currentUser.id || storeUser.id;
          this.currentUser.username = this.currentUser.username || storeUser.username;
          this.currentUser.name = this.currentUser.name || storeUser.name || storeUser.username;
          this.currentUser.avatar = this.currentUser.avatar || storeUser.avatar;
          console.log('从Vuex加载用户信息:', storeUser);
        }
        
        // 如果没有用户ID，尝试从sessionStorage获取
        if (!this.currentUser.id) {
          const sessionUserId = sessionStorage.getItem('userId');
          if (sessionUserId) {
            this.currentUser.id = parseInt(sessionUserId);
            console.log('从sessionStorage加载用户ID:', this.currentUser.id);
          }
        }
        
        const token = localStorage.getItem('token') || sessionStorage.getItem('token');
        if (token) {
          this.currentUser.token = token;
        }
        
        console.log('最终用户信息:', this.currentUser);
      } catch (error) {
        console.error('加载用户信息失败:', error);
      }
    },
    
    // 获取关系信息
    async loadRelationshipInfo(friendId) {
      try {
        if (!this.currentUser.id || !friendId) {
          console.warn('无法加载关系信息：用户ID或好友ID为空');
          this.relationshipInfo = {
            isMutual: false,
            isFollowing: false,
            isFollower: false,
            sentCount: 0,
            canSendMessage: false
          };
          return;
        }
        
        console.log(`加载关系信息: userId=${this.currentUser.id}, friendId=${friendId}`);
        
        const res = await axios.get(`${this.apiBaseUrl}/api/chat/relationship/info`, {
          params: {
            userId: this.currentUser.id,
            friendId: friendId
          }
        });
        
        if (res.data.success) {
          this.relationshipInfo = res.data.data;
          console.log('关系信息加载成功:', this.relationshipInfo);
        } else {
          console.error('关系信息API返回失败:', res.data);
          // 默认值 - 假设是互相关注以允许聊天
          this.relationshipInfo = {
            isMutual: true,
            isFollowing: true,
            isFollower: true,
            sentCount: 0,
            canSendMessage: true
          };
        }
      } catch (error) {
        console.error('加载关系信息失败:', error);
        // 默认值 - 假设是互相关注以允许聊天
        this.relationshipInfo = {
          isMutual: true,
          isFollowing: true,
          isFollower: true,
          sentCount: 0,
          canSendMessage: true
        };
      } finally {
        // 强制更新UI，确保关系信息变化后界面能够及时更新
        this.$forceUpdate();
        console.log('关系信息更新后强制刷新UI');
      }
    },
    
    // 检查消息限制
    isMessageLimitReached() {
      if (!this.relationshipInfo) return false;
      
      // 互相关注无限制
      if (this.relationshipInfo.isMutual) return false;
      
      // 单向关注检查是否达到限制
      if (this.relationshipInfo.isFollowing) {
        const sentCount = this.relationshipInfo.sentCount || 0;
        return sentCount >= this.maxOneWayMessages;
      }
      
      // 未关注不能发送消息
      return true;
    },
    
    // 获取消息限制百分比
    getMessageLimitPercentage() {
      if (!this.relationshipInfo || this.relationshipInfo.isMutual) return 0;
      
      const sentCount = this.relationshipInfo.sentCount || 0;
      return Math.min((sentCount / this.maxOneWayMessages) * 100, 100);
    },
    
    // 获取消息限制颜色
    getMessageLimitColor() {
      const percentage = this.getMessageLimitPercentage();
      if (percentage < 60) return '#67c23a';
      if (percentage < 80) return '#e6a23c';
      return '#f56c6c';
    },
    
    // 回关
    async followBack() {
      if (!this.currentChat || !this.relationshipInfo) return;
      
      try {
        const otherUserId = this.getOtherUserId(this.currentChat);
        
        const res = await axios.post(`${this.apiBaseUrl}/api/follow/follow`, null, {
          params: {
            followerId: this.currentUser.id,
            followingId: otherUserId
          }
        });
        
        if (res.data.success) {
          this.$message.success('已关注对方');
          // 重新加载关系信息
          await this.loadRelationshipInfo(otherUserId);
        } else {
          this.$message.error(res.data.message || '关注失败');
        }
      } catch (error) {
        console.error('关注失败:', error);
        this.$message.error('关注失败');
      }
    },
    
    // ==================== 在线状态管理 ====================
    // 批量检查在线状态
    async batchCheckOnlineStatus(userIds) {
      try {
        if (!userIds || userIds.length === 0) return;
        
        console.log('批量检查在线状态:', userIds);
        
        const response = await axios.post(`${this.apiBaseUrl}/api/chat/users/online-status`, userIds);
        
        if (response.data.success && response.data.data) {
          const statusMap = response.data.data;
          
          // 更新在线用户集合
          for (const [userId, status] of Object.entries(statusMap)) {
            const numericUserId = parseInt(userId);
            if (status.isOnline) {
              this.onlineUsers.add(numericUserId);
            } else {
              this.onlineUsers.delete(numericUserId);
            }
          }
          
          console.log('在线状态更新完成:', this.onlineUsers);
          this.$forceUpdate();
        }
      } catch (error) {
        console.error('批量检查在线状态失败:', error);
      }
    },
    
    // 检查单个用户在线状态
    async checkSingleUserOnline(userId) {
      try {
        const response = await axios.get(`${this.apiBaseUrl}/api/chat/check-online/${userId}`);
        
        if (response.data.success) {
          if (response.data.isOnline) {
            this.onlineUsers.add(userId);
          } else {
            this.onlineUsers.delete(userId);
          }
          this.$forceUpdate();
        }
      } catch (error) {
        console.error(`检查用户${userId}在线状态失败:`, error);
      }
    },
    
    // 开始在线状态轮询
    startOnlineStatusPolling() {
      // 清除之前的轮询
      if (this.onlineStatusInterval) {
        clearInterval(this.onlineStatusInterval);
      }
      
      // 每30秒检查一次在线状态
      this.onlineStatusInterval = setInterval(() => {
        this.pollOnlineStatus();
      }, 30000);
      
      console.log('在线状态轮询已启动');
    },
    
    // 轮询在线状态
    async pollOnlineStatus() {
      if (!this.currentUser.id) return;
      
      try {
        // 获取所有需要检查的用户ID
        const userIds = [];
        
        // 检查对话列表中的用户
        for (const conversation of this.conversations) {
          const otherUserId = this.getOtherUserId(conversation);
          if (otherUserId) {
            userIds.push(otherUserId);
          }
        }
        
        // 检查当前聊天用户
        if (this.currentChat) {
          const otherUserId = this.getOtherUserId(this.currentChat);
          if (otherUserId && !userIds.includes(otherUserId)) {
            userIds.push(otherUserId);
          }
        }
        
        if (userIds.length > 0) {
          await this.batchCheckOnlineStatus(userIds);
        }
      } catch (error) {
        console.error('轮询在线状态失败:', error);
      }
    },
    
    // 停止在线状态轮询
    stopOnlineStatusPolling() {
      if (this.onlineStatusInterval) {
        clearInterval(this.onlineStatusInterval);
        this.onlineStatusInterval = null;
        console.log('在线状态轮询已停止');
      }
    },
    
    // ==================== WebSocket 连接 ====================
    initWebSocket() {
      if (this.stompClient && this.connected) {
        return;
      }
      
      if (!this.currentUser.id) {
        console.error('无法建立WebSocket连接：用户ID为空');
        this.$message.warning('请先登录');
        return;
      }
      
      try {
        // 构建WebSocket连接URL
        const wsUrl = `${this.wsBaseUrl}/ws-chat?userId=${this.currentUser.id}&token=${this.currentUser.token || 'test'}`;
        const socket = new SockJS(wsUrl);
        this.stompClient = Stomp.over(socket);
        
        this.stompClient.debug = null;
        
        this.stompClient.connect(
          {},
          (frame) => {
            console.log('WebSocket连接成功:', frame);
            this.connected = true;
            this.reconnectAttempts = 0;
            
            this.subscribeToTopics();
            this.sendOnlineStatus();
            
            // 启动在线状态轮询
            this.startOnlineStatusPolling();
          },
          (error) => {
            console.error('WebSocket连接失败:', error);
            this.connected = false;
            
            if (error.toString().includes('403')) {
              this.$message.error('连接被拒绝，请重新登录');
              this.$router.push('/login');
            } else {
              this.handleReconnect();
            }
          }
        );
      } catch (error) {
        console.error('初始化WebSocket失败:', error);
        this.$message.error('WebSocket初始化失败');
      }
    },
    
    subscribeToTopics() {
      if (!this.stompClient || !this.connected) return;
      
      // 订阅消息
      const messageDestination = `/user/${this.currentUser.id}/queue/messages`;
      this.stompClient.subscribe(messageDestination, (message) => {
        this.handleIncomingMessage(JSON.parse(message.body));
      });
      
      // 订阅通知
      const notificationDestination = `/user/${this.currentUser.id}/queue/notifications`;
      this.stompClient.subscribe(notificationDestination, (notification) => {
        this.handleNotification(JSON.parse(notification.body));
      });
      
      // 订阅错误
      const errorDestination = `/user/${this.currentUser.id}/queue/errors`;
      this.stompClient.subscribe(errorDestination, (error) => {
        this.handleError(JSON.parse(error.body));
      });
      
      // 订阅更新
      const updateDestination = `/user/${this.currentUser.id}/queue/updates`;
      this.stompClient.subscribe(updateDestination, (update) => {
        this.handleUpdate(JSON.parse(update.body));
      });
      
      // 订阅在线用户广播
      const onlineDestination = `/topic/online.users`;
      this.stompClient.subscribe(onlineDestination, (data) => {
        this.handleOnlineUsers(JSON.parse(data.body));
      });
      
      console.log('WebSocket订阅成功');
    },
    
    handleReconnect() {
      if (this.reconnectAttempts < this.maxReconnectAttempts) {
        this.reconnectAttempts++;
        const delay = Math.min(1000 * Math.pow(2, this.reconnectAttempts), 10000);
        
        console.log(`尝试重新连接... 第${this.reconnectAttempts}次, 延迟${delay}ms`);
        
        setTimeout(() => {
          if (!this.connected) {
            this.initWebSocket();
          }
        }, delay);
      } else {
        console.error('WebSocket重连失败，已达到最大重试次数');
        this.$message.error('连接服务器失败，请刷新页面重试');
      }
    },
    
    sendOnlineStatus() {
      if (this.stompClient && this.connected) {
        this.stompClient.send('/app/chat.userOnline', {}, JSON.stringify({
          userId: this.currentUser.id,
          username: this.currentUser.username
        }));
      }
    },
    
    disconnectWebSocket() {
      if (this.stompClient && this.connected) {
        this.stompClient.send('/app/chat.userOffline', {}, JSON.stringify({
          userId: this.currentUser.id,
          username: this.currentUser.username
        }));
        
        this.stompClient.disconnect(() => {
          console.log('WebSocket已断开');
        });
        this.connected = false;
      }
    },
    
    // ==================== 消息处理 ====================
    handleIncomingMessage(message) {
      console.log('收到消息:', message);

      if (this.currentChat && 
          ((message.senderId === this.getOtherUserId(this.currentChat) && message.receiverId === this.currentUser.id) || 
           (message.receiverId === this.getOtherUserId(this.currentChat) && message.senderId === this.currentUser.id))) {

        // 优先使用 clientMessageId 匹配临时消息
        if (message.clientMessageId) {
          const tempIndex = this.messages.findIndex(m => m.clientMessageId === message.clientMessageId);
          if (tempIndex !== -1) {
            // 替换临时消息
            this.messages.splice(tempIndex, 1, message);
            this.scrollToBottom();
            // 如果是自己收到的消息，标记已读
            if (message.receiverId === this.currentUser.id && !message.isRead) {
              this.markMessagesAsRead();
            }
            this.updateConversationList(message);
            return;
          }
        }

        // 如果没有 clientMessageId 或未找到，再尝试用内容匹配（降级方案）
        const existingIndex = this.messages.findIndex(m => m.id === message.id);
        if (existingIndex === -1) {
          // 降级匹配：尝试根据内容匹配发送中的消息
          const tempIndex = this.messages.findIndex(m => 
            m.senderId === message.senderId && 
            m.receiverId === message.receiverId && 
            m.content === (message.content || '') &&   // 处理 null/undefined
            m.status === 'SENDING'
          );
          if (tempIndex !== -1) {
            this.messages.splice(tempIndex, 1, message);
          } else {
            // 按时间顺序插入新消息
            const messageDate = new Date(message.sendTime);
            let insertIndex = this.messages.length;
            for (let i = this.messages.length - 1; i >= 0; i--) {
              if (new Date(this.messages[i].sendTime) <= messageDate) {
                insertIndex = i + 1;
                break;
              }
            }
            this.messages.splice(insertIndex, 0, message);
          }
        }

        this.scrollToBottom();

        if (message.receiverId === this.currentUser.id && !message.isRead) {
          this.markMessagesAsRead();
        }
      }

      this.updateConversationList(message);
    },
    
    handleNotification(notification) {
      console.log('收到通知:', notification);
      
      switch (notification.type) {
        case 'MESSAGES_READ':
          this.handleMessagesRead(notification);
          break;
          
        case 'MESSAGES_DELIVERED':
          this.handleMessagesDelivered(notification);
          break;
          
        case 'TYPING':
          this.handleTypingStatus(notification);
          break;
          
        case 'USER_ONLINE_STATUS':
          if (notification.targetUserId && notification.isOnline !== undefined) {
            if (notification.isOnline) {
              this.onlineUsers.add(notification.targetUserId);
            } else {
              this.onlineUsers.delete(notification.targetUserId);
            }
            this.$forceUpdate();
          }
          break;
          
        default:
          console.log('未知通知类型:', notification.type);
      }
    },
    
    handleError(error) {
      console.error('收到错误:', error);
      this.$message.error(error.message || '消息发送失败');
    },
    
    handleUpdate(update) {
      console.log('收到更新:', update);
      this.loadConversations();
    },
    
    handleOnlineUsers(data) {
      console.log('在线用户更新:', data);
      
      switch (data.type) {
        case 'USER_ONLINE':
          this.onlineUsers.add(data.userId);
          this.$forceUpdate();
          break;
          
        case 'USER_OFFLINE':
          this.onlineUsers.delete(data.userId);
          this.$forceUpdate();
          break;
      }
    },
    
    // ==================== API 调用 ====================
    async loadConversations() {
      try {
        this.loading = true;
        
        if (!this.currentUser.id) {
          console.error('无法加载对话列表：用户ID为空');
          this.conversations = [];
          return;
        }
        
        console.log('加载对话列表，用户ID:', this.currentUser.id);
        
        const response = await axios.get(`${this.apiBaseUrl}/api/chat/conversations`, {
          params: {
            userId: this.currentUser.id
          }
        });
        
        if (response.data.success) {
          this.conversations = response.data.conversations || [];
          console.log('对话列表加载成功:', this.conversations.length, '个对话');
          
          // 收集所有需要预加载的用户ID
          const userIds = [];
          for (const conversation of this.conversations) {
            const otherUserId = this.getOtherUserId(conversation);
            if (otherUserId && !this.userCache[otherUserId]) {
              userIds.push(otherUserId);
            }
          }
          
          // 预加载所有用户信息
          if (userIds.length > 0) {
            await this.preloadUserInfo(userIds);
          }
          
          // 批量检查在线状态
          if (userIds.length > 0) {
            await this.batchCheckOnlineStatus(userIds);
          }
          
        } else {
          console.warn('加载对话列表失败：API返回失败', response.data);
          this.conversations = [];
        }
      } catch (error) {
        console.error('加载对话列表失败:', error);
        this.$message.error('加载对话列表失败');
        this.conversations = [];
      } finally {
        this.loading = false;
      }
    },
    
    async loadChatHistory() {
      if (!this.currentChat) return;
      
      try {
        this.loadingMessages = true;
        const otherUserId = this.getOtherUserId(this.currentChat);
        
        console.log(`加载聊天历史: user1Id=${this.currentUser.id}, user2Id=${otherUserId}`);
        
        const response = await axios.get(`${this.apiBaseUrl}/api/chat/history`, {
          params: {
            user1Id: this.currentUser.id,
            user2Id: otherUserId,
            currentUserId: this.currentUser.id
          }
        });
        
        if (response.data.success) {
          let messages = response.data.messages || [];
          // 按时间排序消息（旧消息在前，新消息在后）
          messages = messages.sort((a, b) => {
            return new Date(a.sendTime) - new Date(b.sendTime);
          });
          this.messages = messages;
          this.currentPage = 0;
          this.hasMoreMessages = this.messages.length >= this.pageSize;
          
          if (this.messages.some(msg => msg.receiverId === this.currentUser.id && !msg.isRead)) {
            this.markMessagesAsRead();
          }
          
          this.$nextTick(() => {
            this.scrollToBottom();
          });
          
          console.log('聊天历史加载成功:', this.messages.length, '条消息');
        }
      } catch (error) {
        console.error('加载聊天历史失败:', error);
        this.$message.error('加载聊天历史失败');
        this.messages = [];
      } finally {
        this.loadingMessages = false;
      }
    },
    
    async loadMoreMessages() {
      if (!this.currentChat || this.loadingMore || !this.hasMoreMessages) return;
      
      try {
        this.loadingMore = true;
        const otherUserId = this.getOtherUserId(this.currentChat);
        const lastMessageTime = this.messages.length > 0 
          ? this.messages[this.messages.length - 1].sendTime 
          : new Date().toISOString();
        
        const response = await axios.get(`${this.apiBaseUrl}/api/chat/recent`, {
          params: {
            userId: this.currentUser.id,
            afterTime: lastMessageTime
          }
        });
        
        if (response.data.success && response.data.messages.length > 0) {
          const relatedMessages = response.data.messages.filter(msg => 
            (msg.senderId === otherUserId && msg.receiverId === this.currentUser.id) ||
            (msg.receiverId === otherUserId && msg.senderId === this.currentUser.id)
          );
          
          this.messages = [...this.messages, ...relatedMessages];
          this.hasMoreMessages = relatedMessages.length >= this.pageSize;
        } else {
          this.hasMoreMessages = false;
        }
      } catch (error) {
        console.error('加载更多消息失败:', error);
        this.hasMoreMessages = false;
      } finally {
        this.loadingMore = false;
      }
    },
    
    async markMessagesAsRead() {
      if (!this.currentChat) return;
      
      try {
        const otherUserId = this.getOtherUserId(this.currentChat);
        
        if (this.stompClient && this.connected) {
          this.stompClient.send('/app/chat.markAsRead', {}, JSON.stringify({
            receiverId: this.currentUser.id,
            senderId: otherUserId
          }));
        }
        
        await axios.post(`${this.apiBaseUrl}/api/chat/mark-read`, null, {
          params: {
            receiverId: this.currentUser.id,
            senderId: otherUserId
          }
        });
        
        this.messages.forEach(msg => {
          if (msg.receiverId === this.currentUser.id && msg.senderId === otherUserId) {
            msg.isRead = true;
          }
        });
        
        const conversation = this.conversations.find(c => c.id === this.currentChat.id);
        if (conversation) {
          conversation.unreadCount = 0;
        }
      } catch (error) {
        console.error('标记消息为已读失败:', error);
      }
    },
    
    sendTypingStatus(isTyping) {
      if (!this.currentChat || !this.stompClient || !this.connected) return;
      
      const otherUserId = this.getOtherUserId(this.currentChat);
      
      this.stompClient.send('/app/chat.typing', {}, JSON.stringify({
        senderId: this.currentUser.id,
        receiverId: otherUserId,
        isTyping: isTyping
      }));
    },
    
    async clearChatHistory() {
      if (!this.currentChat) return;
      
      if (confirm('确定要清空与' + this.getCurrentFriendName() + '的聊天记录吗？')) {
        try {
          const otherUserId = this.getOtherUserId(this.currentChat);
          
          await axios.delete(`${this.apiBaseUrl}/api/chat/clear`, {
            params: {
              user1Id: this.currentUser.id,
              user2Id: otherUserId,
              currentUserId: this.currentUser.id
            }
          });
          
          this.messages = [];
          this.$message.success('聊天记录已清空');
        } catch (error) {
          console.error('清空聊天记录失败:', error);
          this.$message.error('清空聊天记录失败');
        }
      }
    },
    
    async openReportDialog() {
      if (!this.currentChat) {
        this.$message.warning('请先选择一个聊天对象');
        return;
      }

      const targetUserId = this.getOtherUserId(this.currentChat);
      if (!targetUserId) {
        this.$message.error('无法获取用户信息');
        return;
      }

      try {
        // 弹出输入框，要求填写举报理由（至少5个字）
        const { value: reason } = await this.$prompt('请输入举报理由（至少5个字）', '举报用户', {
          confirmButtonText: '提交',
          cancelButtonText: '取消',
          inputPattern: /\S{5,}/,
          inputErrorMessage: '理由至少5个非空字符',
          inputType: 'textarea',
          rows: 4,
          closeOnClickModal: false
        });

        if (!reason) return;

        // 发送举报请求
        const response = await axios.post(
          `${this.apiBaseUrl}/api/reports`,
          {
            targetType: 'user',
            targetId: targetUserId,
            category: 'other',          // 固定为其他原因
            reason: reason.trim()
          },
          {
            headers: { 'userid': this.currentUser.id }
          }
        );

        if (response.data.success) {
          this.$message.success('举报已提交，我们会尽快处理');
        } else {
          this.$message.error(response.data.message || '举报失败');
        }
      } catch (error) {
        // 用户点击取消时，error 为 'cancel'，不显示错误
        if (error !== 'cancel') {
          console.error('举报失败:', error);
          this.$message.error('举报失败，请稍后重试');
        }
      }
    },
    
    // 删除会话
    async deleteConversation(chat) {
      try {
        // 确认删除
        if (!confirm('确定要删除这个会话吗？删除后将不再显示，聊天记录仍保留。')) {
          return;
        }
        
        // 调试信息
        console.log('删除会话，chat对象:', chat);
        console.log('当前用户ID:', this.currentUser.id);
        
        // 获取对方用户ID
        const friendId = this.getOtherUserId(chat);
        console.log('获取到的friendId:', friendId);
        
        if (!friendId) {
          this.$message.error('无法获取对方用户信息');
          return;
        }
        
        // 调试信息：打印完整的URL
        const url = `${this.apiBaseUrl}/api/chat/conversation/${friendId}`;
        console.log('删除会话的URL:', url);
        
        // 调用后端删除会话接口（DELETE 请求，参数通过 URL 路径和 query 传递）
        const response = await axios.delete(
          url,
          {
            params: { userId: this.currentUser.id }
          }
        );
        
        if (response.data.success) {
          // 从本地对话列表中移除该会话
          this.conversations = this.conversations.filter(c => c.id !== chat.id);
          
          // 如果删除的正是当前打开的会话，清空右侧聊天区域
          if (this.currentChat && this.currentChat.id === chat.id) {
            this.currentChat = null;
            this.messages = [];
          }
          
          this.$message.success(response.data.message || '会话已删除');
          console.log('会话删除成功:', chat.id);
        } else {
          this.$message.error(response.data.message || '会话删除失败');
        }
      } catch (error) {
        console.error('删除会话失败:', error);
        this.$message.error(error.response?.data?.message || error.message || '删除会话失败');
      }
    },
    
    // 创建与目标用户的新对话
    async createNewChatWithFriend(friendId) {
      try {
        // 预加载好友信息
        await this.preloadUserInfo([friendId]);
        
        // 检查在线状态
        await this.checkSingleUserOnline(friendId);
        
        // 创建新的对话对象
        const newChat = {
          id: Date.now(), // 临时ID
          user1Id: Math.min(this.currentUser.id, friendId),
          user2Id: Math.max(this.currentUser.id, friendId),
          lastMessage: '',
          lastMessageTime: new Date().toISOString(),
          lastMessageType: 'TEXT',
          unreadCount: 0,
          isNew: true // 标记为新创建的对话
        };
        
        // 将新对话添加到对话列表
        this.conversations.unshift(newChat);
        
        // 打开这个新对话
        this.openChat(newChat);
        
        console.log('创建新对话成功:', newChat);
      } catch (error) {
        console.error('创建新对话失败:', error);
        this.$message.error('创建对话失败');
      }
    },
    
    // ==================== 事件处理 ====================
    async openChat(chat) {
      this.currentChat = chat;
      this.messages = [];
      this.currentPage = 0;
      this.hasMoreMessages = true;
      
      // 加载关系信息
      const otherUserId = this.getOtherUserId(chat);
      await this.loadRelationshipInfo(otherUserId);
      
      // 检查在线状态
      await this.checkSingleUserOnline(otherUserId);
      
      // 加载聊天历史
      this.loadChatHistory();
      
      // 标记消息为已读
      this.markMessagesAsRead();
      
      this.$nextTick(() => {
        this.scrollToBottom();
      });
    },
    
    handleMessagesRead(notification) {
      const { senderId } = notification;
      
      if (this.currentChat && senderId === this.getOtherUserId(this.currentChat)) {
        this.messages.forEach(msg => {
          if (msg.senderId === this.currentUser.id && msg.receiverId === senderId) {
            msg.isRead = true;
          }
        });
      }
    },
    
    handleMessagesDelivered(notification) {
      const { senderId } = notification;
      
      if (this.currentChat && senderId === this.getOtherUserId(this.currentChat)) {
        this.messages.forEach(msg => {
          if (msg.senderId === this.currentUser.id && msg.receiverId === senderId && !msg.isRead) {
            msg.isDelivered = true;
          }
        });
      }
    },
    
    handleTypingStatus(notification) {
      if (this.currentChat && notification.senderId === this.getOtherUserId(this.currentChat)) {
        this.userTyping = notification.isTyping ? notification.senderId : null;
        
        if (notification.isTyping) {
          clearTimeout(this.typingTimeout);
          this.typingTimeout = setTimeout(() => {
            this.userTyping = null;
          }, 3000);
        }
      }
    },
    
    handleShareClick(message, event) {
      if (!message.shareType) return;
      
      console.log('点击分享内容:', message);
      
      switch (message.shareType) {
        case 'POST':
          this.viewSharedPost(message);
          break;
        case 'PRODUCT':
          this.viewSharedProduct(message);
          break;
        case 'MUSIC':
        case 'song':
          // 点击播放按钮时直接播放，否则跳转到播放器页面
          if (event && event.target.closest('.music-play-button')) {
            this.playSharedMusic(message);
          } else {
            this.viewSharedMusic(message);
          }
          break;
        case 'EVENT':
        case 'event':
          // 跳转到活动页面并传递活动ID
          this.$router.push({
            path: '/events',
            query: { eventId: message.shareId }
          });
          break;
        // ========== 新增：歌单分享 ==========
        case 'playlist':
          this.viewSharedPlaylist(message);
          break;
      }
    },
    
    // 处理目标用户参数
    async handleTargetUser(friendId) {
      if (!friendId || !this.currentUser.id) return;
      
      try {
        const targetUserId = parseInt(friendId);
        if (isNaN(targetUserId)) return;
        
        console.log('处理目标用户:', targetUserId);
        
        // 检查是否已经存在与该用户的对话
        const existingChat = this.conversations.find(chat => {
          const otherUserId = this.getOtherUserId(chat);
          return otherUserId === targetUserId;
        });
        
        if (existingChat) {
          // 如果存在对话，直接打开
          console.log('找到现有对话，打开聊天:', existingChat);
          this.openChat(existingChat);
        } else {
          // 如果不存在对话，创建新对话
          console.log('创建新对话:', targetUserId);
          await this.createNewChatWithFriend(targetUserId);
        }
      } catch (error) {
        console.error('处理目标用户失败:', error);
      }
    },
    
    // 初始化时检查路由参数
    checkRouteParams() {
      const friendId = this.$route.query.friend_id;
      if (friendId) {
        this.handleTargetUser(friendId);
      }
    },
    
    /**
     * 播放分享的歌曲
     */
    playSharedMusic(shareData) {
      console.log('播放分享的歌曲:', shareData);
      
      // 兼容新旧字段：优先使用 shareAudioUrl，其次 audioUrl
      const audioUrl = shareData.shareAudioUrl || shareData.audioUrl || shareData.audio;
      if (!audioUrl) {
        this.$message.error('无法获取歌曲音频文件');
        return;
      }
      
      const playData = {
        id: shareData.shareId,
        name: shareData.shareTitle || '未知歌曲',
        artist: shareData.shareContent || '未知歌手',
        cover: shareData.shareImage || 'https://picsum.photos/300/300?random=20',
        audioUrl: audioUrl,
        duration: shareData.duration || 180,
        liked: false
      };
      
      this.$router.push({
        name: 'Player',
        query: {
          songData: JSON.stringify(playData),
          source: 'chat',
          timestamp: Date.now()
        }
      });
    },
    
    async viewSharedPost(shareData) {
      console.log('查看分享的动态:', shareData);
      
      if (shareData.shareId) {
        try {
          // 获取完整的帖子信息
          const response = await axios.get(`${this.apiBaseUrl}/api/posts/${shareData.shareId}`);
          
          if (response.data.success && response.data.data) {
            // 合并分享数据和完整的帖子数据
            this.postDetailData = {
              ...shareData,
              ...response.data.data
            };
            // 获取评论
            await this.loadComments(shareData.shareId);
            this.showPostDetailDialog = true;
            // 订阅评论更新
            this.subscribeToPostComments(shareData.shareId);
          } else {
            // 如果获取失败，使用原有的分享数据
            this.postDetailData = shareData;
            this.showPostDetailDialog = true;
          }
        } catch (error) {
          console.error('获取帖子详情失败:', error);
          // 出错时使用原有的分享数据
          this.postDetailData = shareData;
          this.showPostDetailDialog = true;
        }
      } else {
        this.$message.info('动态详情功能开发中');
      }
    },
    
    async loadComments(postId) {
      try {
        this.loadingComments = true;
        const response = await axios.get(`${this.apiBaseUrl}/api/posts/${postId}/comments`);
        if (response.data.success) {
          this.comments = response.data.data || [];
        }
      } catch (error) {
        console.error('获取评论失败:', error);
      } finally {
        this.loadingComments = false;
      }
    },
    
    async submitComment() {
      if (!this.newComment.trim() || !this.postDetailData?.shareId) return;
      
      try {
        const response = await axios.post(`${this.apiBaseUrl}/api/posts/${this.postDetailData.shareId}/comments`, {
          content: this.newComment.trim(),
          userId: this.currentUser.id
        });
        
        if (response.data.success) {
          this.newComment = '';
          // 重新加载评论
          await this.loadComments(this.postDetailData.shareId);
        }
      } catch (error) {
        console.error('提交评论失败:', error);
        this.$message.error('评论失败');
      }
    },
    
    subscribeToPostComments(postId) {
      if (this.stompClient && this.connected) {
        // 订阅评论更新
        this.stompClient.subscribe(`/topic/posts/${postId}/comments`, (message) => {
          try {
            const comment = JSON.parse(message.body);
            this.comments.unshift(comment);
          } catch (error) {
            console.error('处理评论更新失败:', error);
          }
        });
      }
    },
    
    closePostDetailDialog() {
      this.showPostDetailDialog = false;
      this.postDetailData = null;
      this.comments = [];
      this.newComment = '';
    },
    
    viewSharedProduct(shareData) {
      if (shareData.shareId) {
        this.$router.push({
          path: `/product/${shareData.shareId}`
        });
      } else {
        this.$message.info(`查看商品: ${shareData.shareTitle || '商品详情'}`);
      }
    },
    
    viewSharedMusic(shareData) {
      if (shareData.shareId) {
        // 构建播放数据
        const playData = {
          id: shareData.shareId,
          name: shareData.shareTitle || '未知歌曲',
          artist: shareData.shareContent || '未知歌手',
          cover: shareData.shareImage || 'https://picsum.photos/300/300?random=20',
          audioUrl: shareData.audioUrl || shareData.audio || '',
          duration: shareData.duration || 180,
          liked: false
        };

        // 跳转到播放器页面并传递完整的歌曲信息
        this.$router.push({
          name: 'Player',
          query: {
            songData: JSON.stringify(playData),
            source: 'chat',
            timestamp: Date.now()
          }
        });
      } else {
        this.$message.info(`播放歌曲: ${shareData.shareTitle || '歌曲'} - ${shareData.shareContent || '未知艺术家'}`);
      }
    },

    // ========== 新增：查看分享的歌单 ==========
    viewSharedPlaylist(shareData) {
      if (shareData.shareId) {
        this.$router.push(`/playlist/${shareData.shareId}`);
      } else {
        this.$message.info('查看歌单详情');
      }
    },
    
    updateConversationList(message) {
      const conversation = this.conversations.find(c => 
        (c.user1Id === message.senderId && c.user2Id === message.receiverId) ||
        (c.user1Id === message.receiverId && c.user2Id === message.senderId)
      );
      
      if (conversation) {
        conversation.lastMessage = message.content;
        conversation.lastMessageTime = message.sendTime;
        conversation.lastMessageType = message.messageType;
        
        if (message.receiverId === this.currentUser.id) {
          conversation.unreadCount = (conversation.unreadCount || 0) + 1;
        }
        
        this.conversations = this.conversations.filter(c => c.id !== conversation.id);
        this.conversations.unshift(conversation);
      } else {
        const newConversation = {
          id: Date.now(),
          user1Id: Math.min(message.senderId, message.receiverId),
          user2Id: Math.max(message.senderId, message.receiverId),
          lastMessage: message.content,
          lastMessageTime: message.sendTime,
          lastMessageType: message.messageType,
          unreadCount: message.receiverId === this.currentUser.id ? 1 : 0
        };
        
        this.conversations.unshift(newConversation);
      }
    },
    
    // ==================== 工具方法 ====================
    getOtherUserId(conversation) {
      if (!conversation) return null;
      return conversation.user1Id === this.currentUser.id ? conversation.user2Id : conversation.user1Id;
    },
    
    // 预加载用户信息
    async preloadUserInfo(userIds) {
      const uniqueIds = [...new Set(userIds.filter(id => id && !this.userCache[id]))];
      
      if (uniqueIds.length === 0) return;
      
      console.log('预加载用户信息:', uniqueIds);
      
      try {
        // 批量获取用户信息
        const response = await axios.post(`${this.apiBaseUrl}/api/chat/users/batch`, uniqueIds);
        
        if (response.data.success && response.data.data) {
          response.data.data.forEach(user => {
            if (user && user.id) {
              // 处理用户头像，将占位符或无效头像设置为空字符串
              if (user.avatar && (user.avatar.includes('placeholder') || user.avatar === 'https://via.placeholder.com/150?text=User')) {
                user.avatar = '';
              }
              this.userCache[user.id] = user;
            }
          });
          console.log('批量用户信息加载成功:', response.data.data);
        } else {
          // 批量获取失败，尝试逐个获取
          for (const userId of uniqueIds) {
            await this.loadSingleUserInfo(userId);
          }
        }
      } catch (error) {
        console.error('批量获取用户信息失败:', error);
        // 批量获取失败，尝试逐个获取
        for (const userId of uniqueIds) {
          await this.loadSingleUserInfo(userId);
        }
      }
    },
    
    // 加载单个用户信息
    async loadSingleUserInfo(userId) {
      try {
        const response = await axios.get(`${this.apiBaseUrl}/api/chat/user/${userId}`);
        if (response.data.success) {
          this.userCache[userId] = response.data.data;
          console.log(`用户${userId}信息加载成功:`, response.data.data);
        } else {
          console.warn(`获取用户${userId}信息失败:`, response.data.message);
          this.userCache[userId] = {
            id: userId,
            name: `用户${userId}`,
            username: `用户${userId}`,
            avatar: ''
          };
        }
      } catch (error) {
        console.error(`获取用户${userId}信息失败:`, error);
        this.userCache[userId] = {
          id: userId,
          name: `用户${userId}`,
          username: `用户${userId}`,
          avatar: ''
        };
      }
    },
    
    // 加载关注的用户列表
    async loadFollowedUsers() {
      try {
        if (!this.currentUser.id) return;
        
        console.log('加载关注的用户列表');
        
        const response = await axios.get(`${this.apiBaseUrl}/api/follow/following`, {
          params: {
            userId: this.currentUser.id
          }
        });
        
        if (response.data.success) {
          this.followedUsers = response.data.followingList || [];
          console.log('关注的用户列表加载成功:', this.followedUsers.length, '个用户');
          
          // 预加载用户信息
          const userIds = this.followedUsers.map(user => user.id);
          if (userIds.length > 0) {
            await this.preloadUserInfo(userIds);
          }
        } else {
          console.warn('加载关注的用户列表失败:', response.data.message);
          this.followedUsers = [];
        }
      } catch (error) {
        console.error('加载关注的用户列表失败:', error);
        this.followedUsers = [];
      }
    },
    
    // 获取用户头像（同步方法）
    getUserAvatar(userId) {
      const avatar = this.userCache[userId]?.avatar;
      // 检查是否为占位符头像
      if (avatar && (avatar.includes('placeholder') || avatar === 'https://via.placeholder.com/150?text=User')) {
        return '';
      }
      return avatar || '';
    },
    
    // 获取头像文本（用户名首字母）
    getAvatarText(userId) {
      const userName = this.getUserName(userId);
      return userName.charAt(0).toUpperCase();
    },
    
    // 处理头像加载错误
    handleAvatarError(event) {
      // 清空src以显示文本头像
      event.target.src = '';
    },
    
    // 获取用户名称（同步方法）
    getUserName(userId) {
      return this.userCache[userId]?.name || this.userCache[userId]?.username || `用户${userId}`;
    },
    
    // 获取当前聊天对象头像（同步方法）
    getCurrentFriendAvatar() {
      if (!this.currentChat) return '';
      const otherUserId = this.getOtherUserId(this.currentChat);
      return this.getUserAvatar(otherUserId);
    },
    
    // 获取当前聊天对象名称（同步方法）
    getCurrentFriendName() {
      if (!this.currentChat) return '';
      const otherUserId = this.getOtherUserId(this.currentChat);
      return this.userCache[otherUserId]?.name || this.userCache[otherUserId]?.username || `用户${otherUserId}`;
    },
    
    // 检查用户是否在线
    isUserOnline(userId) {
      return this.onlineUsers.has(userId);
    },
    
    isCurrentFriendOnline() {
      if (!this.currentChat) return false;
      const otherUserId = this.getOtherUserId(this.currentChat);
      return this.isUserOnline(otherUserId);
    },
    
    getLastSeenText() {
      if (!this.currentChat) return '离线';
      const otherUserId = this.getOtherUserId(this.currentChat);
      const user = this.userCache[otherUserId];
      
      if (user && user.lastActive) {
        return `最后在线 ${this.formatLastTime(user.lastActive)}`;
      }
      
      return '离线';
    },
    
    getUnreadCount(conversation) {
      if (!conversation) return 0;
      
      if (conversation.unreadCount !== undefined) {
        return conversation.unreadCount;
      }
      
      if (conversation.user1Id === this.currentUser.id) {
        return conversation.user1Unread || 0;
      } else {
        return conversation.user2Unread || 0;
      }
    },
    
    getStatusText(message) {
      if (message.isRead) return '已读';
      if (message.isDelivered) return '已送达';
      if (message.status === 'SENDING') return '发送中';
      return '已发送';
    },
    
    formatLastTime(timestamp) {
      if (!timestamp) return '从未';
      
      let date;
      if (typeof timestamp === 'string') {
        date = new Date(timestamp);
      } else if (typeof timestamp === 'number') {
        date = new Date(timestamp);
      } else if (timestamp instanceof Date) {
        date = timestamp;
      } else {
        return '未知';
      }
      
      const now = new Date();
      const diff = now - date;
      
      if (diff < 60 * 1000) return '刚刚';
      if (diff < 60 * 60 * 1000) return `${Math.floor(diff / (60 * 1000))}分钟前`;
      if (diff < 24 * 60 * 60 * 1000) return `${Math.floor(diff / (60 * 60 * 1000))}小时前`;
      if (diff < 30 * 24 * 60 * 60 * 1000) return `${Math.floor(diff / (24 * 60 * 60 * 1000))}天前`;
      
      return date.toLocaleDateString();
    },
    
    formatMessageTime(timestamp) {
      if (!timestamp) return '';
      const date = new Date(timestamp);
      return `${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`;
    },
    
    scrollToBottom() {
      this.$nextTick(() => {
        const container = this.$refs.messagesContainer;
        if (container) {
          container.scrollTop = container.scrollHeight;
        }
      });
    },
    
    handleKeydown(event) {
      if (event.key === 'Enter') {
        if (event.ctrlKey || event.metaKey) {
          this.newMessage += '\n';
        } else {
          event.preventDefault();
          event.stopPropagation();
          this.sendMessage();
        }
      }
    },
    
    toggleEmoji() {
      this.showEmoji = !this.showEmoji;
    },
    
    addEmoji(emoji) {
      this.newMessage += emoji;
      this.$refs.messageInput.focus();
    },
    
    handleCommentKeydown(event) {
      if (event.key === 'Enter') {
        if (event.ctrlKey || event.metaKey) {
          // Ctrl+Enter 换行
          this.newComment += '\n';
        } else {
          // Enter 提交评论
          event.preventDefault();
          event.stopPropagation();
          this.submitComment();
        }
      }
    },
    
    viewFriendProfile() {
      if (this.currentChat) {
        const otherUserId = this.getOtherUserId(this.currentChat);
        this.currentProfile = this.userCache[otherUserId] || {
          id: otherUserId,
          name: `用户${otherUserId}`,
          avatar: `https://via.placeholder.com/150?text=User${otherUserId}`,
          bio: '这是一个音乐爱好者',
          isOnline: this.isUserOnline(otherUserId)
        };
        this.showProfileDialog = true;
      }
    },
    

    
    handleSearch() {
      if (!this.searchKeyword.trim()) {
        this.searchResults = [];
        return;
      }
      
      const keyword = this.searchKeyword.toLowerCase();
      
      // 搜索现有对话
      const conversationResults = this.conversations.filter(chat => 
        this.getUserName(this.getOtherUserId(chat)).toLowerCase().includes(keyword) ||
        (chat.lastMessage && chat.lastMessage.toLowerCase().includes(keyword))
      ).map(chat => ({
        ...chat,
        name: this.getUserName(this.getOtherUserId(chat)),
        avatar: this.getUserAvatar(chat.user1Id, chat.user2Id),
        lastMessage: chat.lastMessage
      }));
      
      // 搜索关注的用户（排除已经在对话列表中的用户）
      const existingUserIds = new Set(
        this.conversations.map(chat => this.getOtherUserId(chat))
      );
      
      const followedUserResults = this.followedUsers
        .filter(user => {
          const userName = user.username || user.name || `用户${user.id}`;
          return !existingUserIds.has(user.id) && 
                 userName.toLowerCase().includes(keyword);
        })
        .map(user => ({
          id: user.id,
          user1Id: Math.min(this.currentUser.id, user.id),
          user2Id: Math.max(this.currentUser.id, user.id),
          lastMessageTime: new Date().toISOString(),
          lastMessageType: 'TEXT',
          unreadCount: 0,
          isNew: true,
          name: user.username || user.name || `用户${user.id}`,
          avatar: user.avatarUrl || this.getUserAvatar(user.id),
          lastMessage: '暂无消息'
        }));
      
      // 合并结果
      this.searchResults = [...conversationResults, ...followedUserResults];
    },
    
    openChatFromSearch(chat) {
      this.openChat(chat);
      this.showSearch = false;
      this.searchKeyword = '';
      this.searchResults = [];
    },
    
    closeEmojiPicker(event) {
      if (!this.$el.contains(event.target)) {
        this.showEmoji = false;
      }
    },
    
    closeSharePreview() {
      this.showSharePreview = false;
      this.shareData = null;
    }
  },
  
  async mounted() {
    try {
      console.log('ChatView 组件挂载');
      
      // 1. 先加载用户信息
      this.loadUserInfo();
      
      // 确保currentUser.id已加载
      await new Promise(resolve => {
        if (this.currentUser.id) {
          resolve();
        } else {
          const checkInterval = setInterval(() => {
            if (this.currentUser.id) {
              clearInterval(checkInterval);
              resolve();
            }
            
            // 5秒后超时
            setTimeout(() => {
              clearInterval(checkInterval);
              console.warn('用户ID加载超时');
              resolve();
            }, 5000);
          }, 100);
        }
      });
      
      console.log('用户ID加载完成:', this.currentUser.id);
      
      // 2. 加载会话列表
      await this.loadConversations();
      
      // 3. 加载关注的用户列表
      await this.loadFollowedUsers();
      
      // 4. 初始化WebSocket
      this.initWebSocket();
      
      // 5. 处理URL参数中的分享内容（延迟处理，确保DOM已渲染）
      setTimeout(() => {
        this.handleShareContent();
        // 6. 检查路由参数中的目标用户
        this.checkRouteParams();
      }, 300);
      
      console.log('ChatView 初始化完成');
    } catch (error) {
      console.error('页面初始化失败:', error);
      this.$message.error('页面加载失败');
    }
  },
  
  beforeDestroy() {
    this.disconnectWebSocket();
    this.stopOnlineStatusPolling();
    
    document.removeEventListener('click', this.closeEmojiPicker);
    clearTimeout(this.typingTimeout);
  },
  
  watch: {
    showEmoji(val) {
      if (val) {
        this.$nextTick(() => {
          document.addEventListener('click', this.closeEmojiPicker);
        });
      } else {
        document.removeEventListener('click', this.closeEmojiPicker);
      }
    },
    
    newMessage(val) {
      if (val && this.currentChat) {
        this.sendTypingStatus(true);
        
        clearTimeout(this.typingDebounce);
        this.typingDebounce = setTimeout(() => {
          this.sendTypingStatus(false);
        }, 1000);
      }
    },
    
    // 监听路由变化，处理分享内容和目标用户
    '$route.query'(newQuery, oldQuery) {
      if (newQuery.shareType && newQuery.shareId && 
          (!oldQuery.shareType || oldQuery.shareType !== newQuery.shareType)) {
        console.log('路由参数变化，处理分享内容');
        this.handleShareContent();
      }
      
      if (newQuery.friend_id) {
        console.log('路由参数变化，处理目标用户:', newQuery.friend_id);
        this.handleTargetUser(newQuery.friend_id);
      }
    }
  }
};
</script>

<style scoped>
/* ==================== 基础布局样式 ==================== */
.chat-container {
  display: flex;
  min-height: 100vh;
  background: var(--color-bg-primary);
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.chat-wrapper {
  display: flex;
  width: 100%;
  max-width: 900px;
  height: 800px;
  background: var(--glass-bg-white);
  border-radius: 16px;
  box-shadow: var(--glass-shadow);
  overflow: hidden;
}

/* ==================== 左侧聊天列表 ==================== */
.chat-list-sidebar {
  width: 280px;
  border-right: 1px solid var(--glass-border);
  display: flex;
  flex-direction: column;
  background: var(--glass-bg-light);
}

.chat-list-header {
  padding: 14px 16px;
  background: var(--glass-bg-white);
  border-bottom: 1px solid var(--glass-border);
  color: var(--color-text-primary);
}

.header-content {
  margin-bottom: 16px;
}

.main-title {
  font-size: 16px;
  font-weight: 700;
  margin: 0 0 4px 0;
  color: var(--color-text-primary);
}

.subtitle {
  font-size: 11px;
  color: var(--color-text-secondary);
  margin: 0;
}

.follow-list-btn {
  background: var(--color-bg-light);
  border: 1px solid var(--glass-border);
  color: var(--color-primary);
  padding: 4px 12px;
  border-radius: 14px;
  cursor: pointer;
  font-size: 11px;
  transition: all 0.2s;
}

.follow-list-btn:hover {
  background: rgba(255, 255, 255, 0.3);
}

.chat-list-container {
  flex: 1;
  overflow-y: auto;
}

.chat-list-controls {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: var(--glass-bg-white);
  border-bottom: 1px solid var(--glass-border);
}

.section-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.search-btn {
  background: var(--color-bg-light);
  border: none;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s;
}

.search-btn:hover {
  background: var(--glass-border);
}

.search-icon {
  width: 18px;
  height: 18px;
  color: var(--color-text-secondary);
}

.chat-list-item {
  display: flex;
  padding: 8px 16px;
  cursor: pointer;
  transition: all 0.3s;
  border-bottom: 1px solid var(--glass-border);
  background: var(--glass-bg-white);
  position: relative;
}

.chat-actions {
  position: absolute;
  right: 16px;
  top: 50%;
  transform: translateY(-50%);
  opacity: 0;
  transition: opacity 0.3s;
}

.chat-list-item:hover .chat-actions {
  opacity: 1;
}

.delete-btn {
  background: none;
  border: none;
  color: var(--color-error);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: background-color 0.3s;
}

.delete-btn:hover {
  background-color: rgba(239, 68, 68, 0.1);
}

.delete-btn .icon {
  width: 16px;
  height: 16px;
}

.chat-list-item:hover {
  background: var(--color-bg-light);
}

.chat-list-item.active {
  background: rgba(var(--color-primary-rgb), 0.1);
  border-left: 3px solid var(--color-primary);
  border-radius: 8px;
}

.avatar-container {
  position: relative;
  margin-right: 10px;
}

.user-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid var(--color-white);
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.friend-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid var(--color-white);
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.avatar-wrapper {
  position: relative;
  display: inline-block;
}

.text-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: var(--gradient-primary);
  color: var(--color-text-on-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: bold;
  border: 2px solid var(--color-white);
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.friend-info .text-avatar {
  width: 36px;
  height: 36px;
  font-size: 14px;
}

.online-indicator {
  position: absolute;
  bottom: 0px;
  right: 0px;
  width: 9px;
  height: 9px;
  background: var(--color-success);
  border: 2px solid var(--color-white);
  border-radius: 50%;
}

.chat-info {
  flex: 1;
  min-width: 0;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.username {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 2px 0;
}

.timestamp {
  font-size: 10px;
  color: var(--color-text-tertiary);
}

.last-message {
  font-size: 11px;
  color: var(--color-text-secondary);
  margin: 2px 0 4px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.status-text {
  font-size: 12px;
  color: var(--color-text-tertiary);
}

.status-text.online {
  color: var(--color-success);
}

.unread-badge {
  background: var(--color-error);
  color: var(--color-text-on-primary);
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
  font-weight: 600;
}

/* 空状态 */
.empty-state {
  text-align: center;
  padding: 40px 20px;
}

.empty-icon {
  margin-bottom: 16px;
}

.icon-large {
  width: 48px;
  height: 48px;
  color: var(--color-text-disabled);
}

.empty-title {
  font-size: 15px;
  color: var(--color-text-secondary);
  margin: 0 0 6px 0;
}

.empty-description {
  font-size: 12px;
  color: var(--color-text-tertiary);
  margin: 0 0 16px 0;
}

.empty-action-btn {
  background: var(--color-primary);
  color: var(--color-text-on-primary);
  border: none;
  padding: 6px 20px;
  border-radius: 16px;
  cursor: pointer;
  font-size: 12px;
  transition: all 0.3s;
}

.empty-action-btn:hover {
  background: var(--color-primary-dark);
}

/* 加载状态 */
.loading-state {
  text-align: center;
  padding: 40px 20px;
}

.spinner {
  width: 40px;
  height: 40px;
  border: 3px solid var(--glass-border);
  border-top-color: var(--color-primary);
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin: 0 auto 16px;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.loading-text {
  font-size: 14px;
  color: var(--color-text-secondary);
}

/* ==================== 右侧聊天区域 ==================== */
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: var(--glass-bg-white);
  min-height: 0;
}

.chat-main-wrapper {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}

.chat-header-bar {
  padding: 12px 20px;
  background: var(--glass-bg-white);
  border-bottom: 1px solid var(--glass-border);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
  border-radius: 16px 16px 0 0;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  flex-shrink: 0;
}

.friend-info {
  display: flex;
  align-items: center;
  gap: 16px;
}

.friend-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
}

.friend-details {
  display: flex;
  flex-direction: column;
}

.friend-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 4px 0;
}

.status-container {
  display: flex;
  align-items: center;
  gap: 12px;
}

.status-indicator {
  font-size: 13px;
  color: var(--color-success);
}

.relationship-badge {
  display: flex;
  gap: 8px;
}

.mutual-badge {
  background: var(--gradient-primary);
  color: var(--color-text-on-primary);
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 600;
}

.following-badge {
  background: #fef3c7;
  color: #92400e;
  font-size: 11px;
  padding: 2px 10px;
  border-radius: 12px;
}

.not-following-badge {
  background: var(--color-bg-light);
  color: var(--color-text-secondary);
  font-size: 11px;
  padding: 2px 10px;
  border-radius: 12px;
}

.message-limit-warning {
  margin-top: 8px;
  padding: 12px;
  background: #fef3c7;
  border-radius: 8px;
  border-left: 3px solid var(--color-warning);
}

.warning-icon {
  width: 20px;
  height: 20px;
  color: var(--color-warning);
  margin-right: 8px;
}

.limit-progress-track {
  height: 4px;
  background: rgba(0, 0, 0, 0.1);
  border-radius: 2px;
  margin-top: 8px;
  overflow: hidden;
}

.limit-progress-bar {
  height: 100%;
  transition: width 0.3s;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.dropdown-container {
  position: relative;
}

.action-btn {
  background: var(--color-bg-light);
  border: none;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s;
}

.action-btn:hover {
  background: var(--glass-border);
}

.action-icon {
  width: 20px;
  height: 20px;
  color: var(--color-text-secondary);
}

.dropdown-menu {
  position: absolute;
  top: 100%;
  right: 0;
  margin-top: 8px;
  background: var(--glass-bg-white);
  border-radius: 8px;
  box-shadow: var(--glass-shadow);
  min-width: 160px;
  z-index: 1000;
  transform: translateX(0);
}

.dropdown-item {
  width: 100%;
  padding: 12px 16px;
  border: none;
  background: transparent;
  text-align: left;
  cursor: pointer;
  font-size: 14px;
  color: var(--color-text-primary);
  transition: background 0.3s;
}

.dropdown-item:hover {
  background: var(--color-bg-light);
}

/* 消息区域 */
.messages-container {
  flex: 1;
  overflow-y: auto;
  background: var(--color-bg-primary);
  padding: 12px;
}

.messages-content {
  max-width: 700px;
  margin: 0 auto;
}

.messages-loading {
  text-align: center;
  padding: 40px 20px;
}

.loading-spinner {
  width: 32px;
  height: 32px;
  border: 3px solid var(--glass-border);
  border-top-color: var(--color-primary);
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin: 0 auto 12px;
}

.loading-message {
  font-size: 14px;
  color: var(--color-text-secondary);
}

.no-messages {
  text-align: center;
  padding: 60px 20px;
}

.no-messages-icon {
  margin-bottom: 16px;
}

.icon-medium {
  width: 48px;
  height: 48px;
  color: var(--color-text-disabled);
}

.no-messages-text {
  font-size: 14px;
  color: var(--color-text-tertiary);
}

.messages-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.message-wrapper {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.message-wrapper.own-message {
  flex-direction: row-reverse;
}

.message-avatar {
  flex-shrink: 0;
}

.avatar-small {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
}

.message-content-wrapper {
  max-width: 60%;
}

.message-bubble {
  padding: 8px 12px;
  border-radius: 12px;
  position: relative;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.08);
}

.own-bubble {
  background: var(--gradient-primary);
  color: var(--color-text-on-primary);
  border-bottom-right-radius: 4px;
}

.friend-bubble {
  background: var(--glass-bg-white);
  color: var(--color-text-primary);
  border-bottom-left-radius: 4px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.1);
}

.message-text {
  margin: 0 0 4px 0;
  font-size: 12px;
  line-height: 1.4;
  word-wrap: break-word;
}

.message-time {
  font-size: 9px;
  opacity: 0.7;
}

.message-status {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 6px;
  justify-content: flex-end;
}

.status-icon {
  width: 16px;
  height: 16px;
}

.status-icon.read {
  color: var(--color-success);
}

.status-icon.delivered {
  color: var(--color-primary);
}

.status-icon.sent {
  color: var(--color-text-tertiary);
}

.status-text {
  font-size: 12px;
  color: var(--color-text-tertiary);
}

/* 分享预览样式 */
.share-preview {
  margin-top: 12px;
  padding: 12px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  cursor: pointer;
}

.own-share {
  background: rgba(255, 255, 255, 0.15);
}

.friend-share {
  background: rgba(0, 0, 0, 0.05);
}

.share-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.share-icon {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  object-fit: cover;
}

.share-label {
  font-size: 12px;
  font-weight: 600;
  color: inherit;
}

.share-text {
  font-size: 13px;
  margin: 0 0 8px 0;
  color: inherit;
}

.share-image {
  max-width: 200px;
  border-radius: 8px;
  margin-top: 8px;
}

/* 商品分享 */
.product-share {
  display: flex;
  gap: 12px;
  align-items: center;
}

.product-image {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  object-fit: cover;
}

.product-details {
  flex: 1;
}

.product-title {
  font-size: 14px;
  font-weight: 500;
  color: inherit;
}

.product-price {
  font-size: 13px;
  color: var(--color-error);
  margin-top: 4px;
}

/* 音乐分享 */
.music-share {
  display: flex;
  gap: 12px;
  align-items: center;
}

.music-cover-container {
  position: relative;
}

.music-image {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  object-fit: cover;
}

.music-play-button {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  background: rgba(0, 0, 0, 0.6);
  border: none;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s;
}

.music-play-button:hover {
  background: rgba(0, 0, 0, 0.8);
  transform: translate(-50%, -50%) scale(1.1);
}

.play-icon {
  width: 16px;
  height: 16px;
  color: var(--color-text-on-primary);
  margin-left: 2px;
}

.music-details {
  flex: 1;
}

.music-title {
  font-size: 14px;
  font-weight: 500;
  color: inherit;
}

.music-artist {
  font-size: 13px;
  color: inherit;
  opacity: 0.8;
  margin-top: 2px;
}

/* 活动分享 */
.event-share {
  display: flex;
  gap: 12px;
  align-items: center;
}

.event-image {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  object-fit: cover;
}

.event-details {
  flex: 1;
}

.event-title {
  font-size: 14px;
  font-weight: 500;
  color: inherit;
}

.event-artist {
  font-size: 13px;
  color: inherit;
  opacity: 0.8;
  margin-top: 2px;
}

/* 加载更多 */
.load-more-container {
  text-align: center;
  padding: 16px 0;
}

.load-more-btn {
  background: var(--color-bg-light);
  border: none;
  padding: 8px 24px;
  border-radius: 20px;
  cursor: pointer;
  font-size: 13px;
  color: var(--color-text-secondary);
  transition: all 0.3s;
}

.load-more-btn:hover {
  background: var(--glass-border);
}

/* 输入区域 */
.input-container {
  padding: 10px 20px;
  background: var(--glass-bg-white);
  border-top: 1px solid var(--glass-border);
  box-shadow: 0 -1px 3px rgba(0, 0, 0, 0.05);
  position: relative;
  border-radius: 0 0 16px 16px;
}

.input-wrapper {
  max-width: 700px;
  margin: 0 auto;
}

.input-field-container {
  display: flex;
  gap: 12px;
  align-items: flex-end;
}

.message-input {
  flex: 1;
  border: 1px solid var(--glass-border);
  border-radius: 18px;
  padding: 6px 14px;
  font-size: 12px;
  resize: none;
  font-family: inherit;
  transition: all 0.3s;
}

.message-input:focus {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 0 2px rgba(var(--color-primary-rgb), 0.1);
}

.message-input:disabled {
  background: var(--color-bg-light);
  cursor: not-allowed;
}

.input-actions {
  display: flex;
  gap: 8px;
}

.emoji-btn {
  background: var(--color-bg-light);
  border: none;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s;
}

.emoji-btn:hover:not(:disabled) {
  background: var(--glass-border);
}

.emoji-btn.active {
  background: var(--color-primary);
}

.emoji-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.emoji-icon {
  width: 16px;
  height: 16px;
  color: var(--color-text-secondary);
}

.send-btn {
  background: var(--color-primary);
  border: none;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s;
}

.send-btn.active {
  background: var(--gradient-primary);
}

.send-btn.active:hover {
  transform: scale(1.05);
  box-shadow: 0 2px 6px rgba(var(--color-primary-rgb), 0.3);
}

.send-btn.disabled {
  background: var(--glass-border);
  cursor: not-allowed;
}

.send-icon {
  width: 20px;
  height: 20px;
  color: var(--color-text-on-primary);
}

/* 消息限制提示 */
.message-limit-alert {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: #fef3c7;
  border-radius: 8px;
  margin-top: 12px;
  border-left: 3px solid var(--color-warning);
}

.alert-icon {
  width: 20px;
  height: 20px;
  color: var(--color-warning);
}

.alert-text {
  flex: 1;
  font-size: 13px;
  color: #92400e;
}

.follow-back-btn {
  background: var(--color-warning);
  border: none;
  padding: 6px 16px;
  border-radius: 16px;
  color: var(--color-text-on-primary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.3s;
}

.follow-back-btn:hover {
  background: #d97706;
}

/* 表情选择器 */
.emoji-picker-container {
  position: absolute;
  bottom: 100%;
  left: 24px;
  margin-bottom: 12px;
  background: var(--glass-bg-white);
  border-radius: 12px;
  box-shadow: var(--glass-shadow);
  padding: 16px;
  z-index: 1000;
}

.emoji-grid {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 8px;
  max-width: 400px;
  max-height: 300px;
  overflow-y: auto;
}

.emoji-item {
  font-size: 24px;
  cursor: pointer;
  transition: transform 0.2s;
}

.emoji-item:hover {
  transform: scale(1.2);
}

/* 空聊天状态 */
.empty-chat-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  background: var(--color-bg-primary);
}

.empty-chat-icon {
  margin-bottom: 16px;
}

.empty-chat-icon-large {
  width: 60px;
  height: 60px;
  color: var(--color-text-disabled);
}

.empty-chat-title {
  font-size: 16px;
  color: var(--color-text-secondary);
  margin: 0 0 6px 0;
}

.empty-chat-description {
  font-size: 12px;
  color: var(--color-text-tertiary);
  margin: 0 0 16px 0;
}

.empty-chat-action-btn {
  background: var(--color-primary);
  color: var(--color-text-on-primary);
  border: none;
  padding: 8px 24px;
  border-radius: 20px;
  cursor: pointer;
  font-size: 13px;
  transition: all 0.3s;
}

.empty-chat-action-btn:hover {
  background: var(--color-primary-dark);
}

/* ==================== 搜索对话框 ==================== */
.search-modal {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}

.search-dialog {
  background: white;
  border-radius: 16px;
  width: 90%;
  max-width: 500px;
  max-height: 80vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.search-title {
  font-size: 20px;
  font-weight: 600;
  padding: 20px 24px;
  margin: 0;
  border-bottom: 1px solid #e5e7eb;
}

.search-content {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
}

.search-input {
  width: 100%;
  padding: 12px 16px;
  border: 2px solid #e5e7eb;
  border-radius: 12px;
  font-size: 15px;
  margin-bottom: 20px;
}

.search-input:focus {
  outline: none;
  border-color: #667eea;
}

.search-result-item {
  display: flex;
  gap: 12px;
  padding: 12px;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.3s;
  margin-bottom: 8px;
}

.search-result-item:hover {
  background: var(--color-bg-light);
}

.result-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  object-fit: cover;
}

.result-info {
  flex: 1;
}

.result-name {
  font-size: 15px;
  font-weight: 600;
  margin: 0 0 4px 0;
  color: #1f2937;
}

.result-message {
  font-size: 13px;
  color: #6b7280;
  margin: 0;
}

.no-results {
  text-align: center;
  padding: 40px 20px;
}

.no-results-icon-large {
  width: 48px;
  height: 48px;
  color: #d1d5db;
  margin-bottom: 16px;
}

.no-results-text {
  font-size: 14px;
  color: #9ca3af;
}

.search-actions {
  padding: 16px 24px;
  border-top: 1px solid #e5e7eb;
  display: flex;
  justify-content: flex-end;
}

.close-search-btn {
  background: #f3f4f6;
  border: none;
  padding: 8px 24px;
  border-radius: 8px;
  color: #6b7280;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.close-search-btn:hover {
  background: #e5e7eb;
}

/* ==================== 资料对话框 ==================== */
.profile-modal {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}

.profile-dialog {
  background: white;
  border-radius: 16px;
  width: 90%;
  max-width: 500px;
  max-height: 80vh;
  overflow-y: auto;
}

.profile-title {
  font-size: 20px;
  font-weight: 600;
  padding: 20px 24px;
  margin: 0;
  border-bottom: 1px solid #e5e7eb;
}

.profile-content {
  padding: 24px;
}

.profile-header {
  display: flex;
  gap: 20px;
  margin-bottom: 24px;
}

.profile-avatar {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  object-fit: cover;
}

.profile-info {
  flex: 1;
}

.profile-name {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 8px 0;
  color: #1f2937;
}

.profile-bio {
  font-size: 14px;
  color: #6b7280;
  margin: 0 0 12px 0;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  padding: 4px 12px;
  border-radius: 16px;
}

.online-status {
  background: #d1fae5;
  color: #065f46;
}

.offline-status {
  background: #f3f4f6;
  color: #6b7280;
}

.profile-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

.stat-item {
  text-align: center;
  padding: 16px;
  background: var(--color-bg-light);
  border-radius: 12px;
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  color: #667eea;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 12px;
  color: #6b7280;
}

.music-preferences {
  margin-bottom: 24px;
}

.preferences-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 12px 0;
  color: #1f2937;
}

.preferences-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.preference-tag {
  background: #eef2ff;
  color: #667eea;
  padding: 6px 14px;
  border-radius: 16px;
  font-size: 13px;
}

.no-preferences {
  color: #9ca3af;
  font-size: 14px;
}

.interaction-stats {
  margin-bottom: 24px;
}

.stats-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 12px 0;
  color: #1f2937;
}

.stats-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.stat-row {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  color: #6b7280;
}

.stat-icon {
  width: 20px;
  height: 20px;
  color: #667eea;
}

.last-active {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #9ca3af;
}

.time-icon {
  width: 16px;
  height: 16px;
}

.profile-actions {
  padding: 16px 24px;
  border-top: 1px solid #e5e7eb;
  display: flex;
  justify-content: flex-end;
}

.close-profile-btn {
  background: #f3f4f6;
  border: none;
  padding: 8px 24px;
  border-radius: 8px;
  color: #6b7280;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.close-profile-btn:hover {
  background: #e5e7eb;
}

/* ==================== 分享预览模态框 ==================== */
.share-preview-modal {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}

.share-preview-content {
  background: white;
  border-radius: 16px;
  width: 90%;
  max-width: 500px;
  max-height: 80vh;
  overflow-y: auto;
}

.preview-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #e5e7eb;
}

.preview-title {
  font-size: 18px;
  font-weight: 600;
  margin: 0;
}

.close-preview-btn {
  background: transparent;
  border: none;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  border-radius: 50%;
  transition: background 0.3s;
}

.close-preview-btn:hover {
  background: #f3f4f6;
}

.close-icon {
  width: 20px;
  height: 20px;
  color: #6b7280;
}

.preview-content {
  padding: 24px;
}

.preview-post {
  text-align: center;
}

.preview-post .preview-header {
  justify-content: center;
  gap: 8px;
  margin-bottom: 16px;
  padding: 0;
}

.preview-icon {
  width: 40px;
  height: 40px;
  border-radius: 8px;
}

.preview-label {
  font-size: 14px;
  font-weight: 600;
  color: #6b7280;
}

.preview-text {
  font-size: 15px;
  color: #1f2937;
  margin: 0 0 16px 0;
}

.preview-image {
  max-width: 100%;
  border-radius: 12px;
  margin-top: 12px;
}

.preview-product {
  display: flex;
  gap: 16px;
  align-items: center;
}

.product-preview-image {
  width: 80px;
  height: 80px;
  border-radius: 12px;
  object-fit: cover;
}

.product-preview-details {
  flex: 1;
}

.product-preview-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 8px;
}

.product-preview-price {
  font-size: 18px;
  font-weight: 700;
  color: #ef4444;
}

.preview-event {
  display: flex;
  gap: 16px;
  align-items: center;
}

.event-preview-image {
  width: 80px;
  height: 80px;
  border-radius: 12px;
  object-fit: cover;
}

.event-preview-details {
  flex: 1;
}

.event-preview-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 4px;
}

.event-preview-artist {
  font-size: 14px;
  color: #6b7280;
}

.preview-music {
  display: flex;
  gap: 16px;
  align-items: center;
}

.music-preview-image {
  width: 80px;
  height: 80px;
  border-radius: 12px;
  object-fit: cover;
}

.music-preview-details {
  flex: 1;
}

.music-preview-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 4px;
}

.music-preview-artist {
  font-size: 14px;
  color: #6b7280;
}

.preview-actions {
  padding: 16px 24px;
  border-top: 1px solid #e5e7eb;
  display: flex;
  justify-content: flex-end;
}

.preview-send-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
  padding: 10px 32px;
  border-radius: 24px;
  color: white;
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.preview-send-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

/* ==================== 动态详情对话框 ==================== */
.post-detail-modal {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}

.post-detail-dialog {
  background: white;
  border-radius: 16px;
  width: 90%;
  max-width: 600px;
  max-height: 90vh;
  overflow-y: auto;
}

.post-detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #e5e7eb;
}

.post-detail-title {
  font-size: 18px;
  font-weight: 600;
  margin: 0;
}

.close-post-detail-btn {
  background: transparent;
  border: none;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  border-radius: 50%;
  transition: background 0.3s;
}

.close-post-detail-btn:hover {
  background: #f3f4f6;
}

.post-detail-content {
  padding: 24px;
}

.post-detail-user {
  display: flex;
  gap: 16px;
  align-items: center;
  margin-bottom: 20px;
}

.post-detail-user .user-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  overflow: hidden;
}

.post-detail-user .user-avatar img.avatar-medium {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  object-fit: cover;
}

.post-detail-user .user-info {
  flex: 1;
}

.post-detail-user .user-name {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 4px 0;
}

.post-detail-user .post-time {
  font-size: 13px;
  color: #9ca3af;
  margin: 0;
}

.post-content {
  margin-bottom: 24px;
}

.post-text {
  font-size: 15px;
  line-height: 1.6;
  color: #1f2937;
  margin: 0 0 16px 0;
}

.post-images {
  margin-top: 16px;
}

.post-image {
  max-width: 100%;
  border-radius: 12px;
}

.post-actions {
  display: flex;
  gap: 24px;
  padding: 16px 0;
  border-top: 1px solid #e5e7eb;
  border-bottom: 1px solid #e5e7eb;
  margin-bottom: 24px;
}

.action-item {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #6b7280;
  cursor: pointer;
  transition: color 0.3s;
}

.action-item:hover {
  color: #667eea;
}

.action-count {
  font-size: 14px;
}

.comments-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 16px 0;
  color: #1f2937;
}

.no-comments {
  text-align: center;
  padding: 32px 20px;
  color: #9ca3af;
  font-size: 14px;
}

.loading-comments {
  text-align: center;
  padding: 32px 20px;
}

.loading-comments .spinner {
  margin: 0 auto 12px;
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-bottom: 24px;
}

.comment-item {
  display: flex;
  gap: 12px;
}

.comment-avatar {
  flex-shrink: 0;
}

.comment-avatar .avatar-small {
  width: 40px;
  height: 40px;
}

.comment-content {
  flex: 1;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.comment-user {
  font-size: 14px;
  font-weight: 600;
  color: #1f2937;
}

.comment-time {
  font-size: 12px;
  color: #9ca3af;
}

.comment-actions {
  display: flex;
  gap: 12px;
}

.comment-like {
  display: flex;
  align-items: center;
  gap: 4px;
  color: #9ca3af;
  cursor: pointer;
  font-size: 13px;
}

.comment-like.liked {
  color: #ef4444;
}

.comment-delete {
  color: #9ca3af;
  cursor: pointer;
  font-size: 13px;
}

.comment-delete:hover {
  color: #ef4444;
}

.comment-text {
  font-size: 14px;
  line-height: 1.5;
  color: #1f2937;
  margin: 0 0 8px 0;
}

.comment-images {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
}

.comment-image {
  width: 80px;
  height: 80px;
  border-radius: 8px;
  object-fit: cover;
}

.reply-btn {
  font-size: 13px;
  color: #667eea;
  cursor: pointer;
  transition: color 0.3s;
}

.reply-btn:hover {
  color: #5568d3;
}

.replies-list {
  margin-top: 12px;
  padding-left: 12px;
  border-left: 2px solid #e5e7eb;
}

.reply-item {
  display: flex;
  gap: 12px;
  margin-top: 12px;
}

.reply-avatar .avatar-tiny {
  width: 32px;
  height: 32px;
  border-radius: 50%;
}

.reply-content {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.reply-user {
  font-size: 13px;
  font-weight: 600;
  color: #1f2937;
}

.reply-text {
  font-size: 13px;
  color: #1f2937;
}

.reply-time {
  font-size: 12px;
  color: #9ca3af;
}

.reply-delete {
  color: #9ca3af;
  cursor: pointer;
  font-size: 12px;
}

.reply-delete:hover {
  color: #ef4444;
}

.comment-input-section {
  margin-top: 24px;
}

.reply-hint {
  background: #f3f4f6;
  padding: 8px 16px;
  border-radius: 8px;
  margin-bottom: 12px;
  font-size: 14px;
  color: #6b7280;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.cancel-reply {
  color: #667eea;
  cursor: pointer;
  font-size: 13px;
}

.comment-input-container {
  display: flex;
  gap: 12px;
}

.comment-input {
  flex: 1;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 12px 16px;
  font-size: 14px;
  resize: none;
  font-family: inherit;
}

.comment-input:focus {
  outline: none;
  border-color: #667eea;
}

.submit-comment-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
  padding: 12px 24px;
  border-radius: 12px;
  color: white;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.submit-comment-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.submit-comment-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

/* ==================== 响应式设计 ==================== */
@media (max-width: 768px) {
  .chat-list-sidebar {
    width: 100%;
    position: absolute;
    z-index: 100;
    height: 100%;
  }

  .chat-main {
    width: 100%;
  }

  .message-content-wrapper {
    max-width: 80%;
  }

  .chat-header-content {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    width: 100%;
    flex-wrap: wrap;
  }

  .friend-details {
    flex: 1;
  }

  .emoji-grid {
    grid-template-columns: repeat(6, 1fr);
  }
}
</style>