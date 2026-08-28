<template>
  <div class="post-detail-container">
    <!-- 顶部导航 -->
    <div class="post-navbar">
      <el-button icon="el-icon-arrow-left" @click="$router.back()">返回</el-button>
      <h1>动态详情</h1>
      <div></div> <!-- 占位 -->
    </div>

    <!-- 动态内容 -->
    <div class="post-content" v-if="post">
      <!-- 用户信息 -->
      <div class="post-header">
        <el-avatar :size="50" :src="post.user.avatar"></el-avatar>
        <div class="user-info">
          <h3>{{ post.user.name }}</h3>
          <span class="post-time">{{ formatTime(post.createdAt) }}</span>
        </div>
      </div>

      <!-- 动态文本 -->
      <div class="post-text">
        {{ post.content }}
      </div>

      <!-- 图片内容 -->
      <div v-if="post.images && post.images.length > 0" class="post-images">
        <el-image
          v-for="(image, index) in post.images"
          :key="index"
          :src="image"
          :preview-src-list="post.images"
          class="post-image"
          fit="cover"
        ></el-image>
      </div>

      <!-- 音频内容 -->
      <div v-if="post.audio" class="post-audio">
        <audio controls class="audio-player">
          <source :src="post.audio" type="audio/mpeg">
          您的浏览器不支持音频播放
        </audio>
      </div>

      <!-- 统计信息 -->
      <div class="post-stats">
        <span><i class="el-icon-view"></i> {{ post.stats.views }}</span>
        <span><i class="el-icon-chat-dot-round"></i> {{ post.stats.comments }}</span>
        <span><i class="el-icon-star-off"></i> {{ post.stats.likes }}</span>
      </div>

      <!-- 评论区域 -->
      <div class="comments-section">
        <h3>评论 ({{ post.stats.comments }})</h3>
        <div class="comment-list">
          <div v-for="comment in post.comments" :key="comment.id" class="comment-item">
            <el-avatar :size="40" :src="comment.user.avatar"></el-avatar>
            <div class="comment-content">
              <div class="comment-header">
                <span class="username">{{ comment.user.name }}</span>
                <span class="comment-time">{{ formatTime(comment.createdAt) }}</span>
              </div>
              <p class="comment-text">{{ comment.content }}</p>
            </div>
          </div>
        </div>

        <!-- 发表评论 -->
        <div class="add-comment">
          <el-input
            v-model="newComment"
            type="textarea"
            :rows="3"
            placeholder="写下你的评论..."
            resize="none"
          ></el-input>
          <el-button type="primary" @click="submitComment" style="margin-top: 10px;">
            发表评论
          </el-button>
        </div>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-else class="loading">
      <el-skeleton :rows="5" animated />
    </div>
  </div>
</template>

<script>
export default {
  name: 'PostDetailView',
  props: ['id'],
  data() {
    return {
      post: null,
      newComment: ''
    };
  },
  mounted() {
    this.loadPost();
  },
  methods: {
    async loadPost() {
      // 模拟加载动态数据
      setTimeout(() => {
        this.post = {
          id: this.id,
          user: {
            name: '音乐爱好者',
            avatar: 'https://via.placeholder.com/150?text=User'
          },
          content: '这是从聊天分享的动态内容，这里可以展示完整的动态信息...',
          images: [
            'https://via.placeholder.com/400x300?text=Post+Image+1',
            'https://via.placeholder.com/400x300?text=Post+Image+2'
          ],
          audio: null,
          stats: {
            views: 156,
            comments: 23,
            likes: 89
          },
          comments: [
            {
              id: 1,
              user: {
                name: '用户A',
                avatar: 'https://via.placeholder.com/150?text=UserA'
              },
              content: '这个动态很有意思！',
              createdAt: new Date().getTime() - 3600000
            },
            {
              id: 2,
              user: {
                name: '用户B',
                avatar: 'https://via.placeholder.com/150?text=UserB'
              },
              content: '感谢分享！',
              createdAt: new Date().getTime() - 7200000
            }
          ],
          createdAt: new Date().getTime() - 86400000
        };
      }, 1000);
    },
    formatTime(timestamp) {
      const date = new Date(timestamp);
      return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')} ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`;
    },
    submitComment() {
      if (!this.newComment.trim()) return;
      
      const newComment = {
        id: Date.now(),
        user: {
          name: '当前用户',
          avatar: 'https://via.placeholder.com/150?text=CurrentUser'
        },
        content: this.newComment,
        createdAt: new Date().getTime()
      };
      
      this.post.comments.unshift(newComment);
      this.post.stats.comments++;
      this.newComment = '';
      this.$message.success('评论发表成功');
    }
  }
};
</script>

<style scoped>
.post-detail-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
  background: #1a1a1a;
  min-height: 100vh;
}

.post-navbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #444444;
}

.post-content {
  background: #2a2a2a;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 255, 0, 0.1);
  border: 1px solid #444444;
}

.post-header {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 20px;
}

.user-info h3 {
  margin: 0 0 5px 0;
  font-size: 18px;
  color: #FFFFFF;
}

.post-time {
  color: #F5F5F5;
  font-size: 14px;
}

.post-text {
  font-size: 16px;
  line-height: 1.6;
  margin-bottom: 20px;
  color: #FFFFFF;
}

.post-images {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.post-image {
  width: 200px;
  height: 150px;
  border-radius: 8px;
  border: 1px solid #555555;
}

.audio-player {
  width: 100%;
  margin-bottom: 20px;
}

.post-stats {
  display: flex;
  gap: 20px;
  padding: 15px 0;
  border-top: 1px solid #444444;
  border-bottom: 1px solid #444444;
  margin-bottom: 20px;
  color: #F5F5F5;
}

.post-stats span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.comments-section h3 {
  margin-bottom: 15px;
  font-size: 18px;
  color: #FFFFFF;
}

.comment-item {
  display: flex;
  gap: 15px;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #555555;
}

.comment-content {
  flex: 1;
  background: #2a2a2a;
  padding: 15px;
  border-radius: 8px;
  border: 1px solid #444444;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.username {
  font-weight: bold;
  color: #FFFFFF;
}

.comment-time {
  color: #F5F5F5;
  font-size: 12px;
}

.comment-text {
  margin: 0;
  line-height: 1.5;
  color: #FFFFFF;
}

.add-comment {
  margin-top: 30px;
}

.loading {
  padding: 20px;
  color: #FFFFFF;
}
</style>