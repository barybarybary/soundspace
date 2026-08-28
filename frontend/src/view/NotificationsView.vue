<template>
  <div class="notifications-container">
    <div class="notifications-header">
      <h1 class="page-title">消息通知</h1>
      <div class="header-actions">

        <button
          v-if="unreadCount > 0"
          @click="handleMarkAllAsRead"
          class="btn-mark-all-read"
        >
          全部标记为已读
        </button>
        <button
          v-if="notifications.length > 0"
          @click="handleClearAll"
          class="btn-clear-all"
        >
          清空所有通知
        </button>
      </div>
    </div>

    <!-- 通知分类标签 -->
    <div class="notification-tabs">
      <div
        v-for="tab in tabs"
        :key="tab.key"
        :class="['tab', { active: activeTab === tab.key }]"
        @click="switchTab(tab.key)"
      >
        {{ tab.label }}
        <span v-if="unreadCounts[tab.key] > 0" class="badge">{{ unreadCounts[tab.key] }}</span>
      </div>
    </div>

    <!-- 通知列表 -->
    <div class="notifications-list">
      <div v-if="loading && notifications.length === 0" class="empty-state">
        <i class="el-icon-loading"></i>
        <p>加载中...</p>
      </div>

      <div v-else-if="notifications.length === 0" class="empty-state">
        <i class="el-icon-bell"></i>
        <p>{{ activeTab === 'all' ? '暂无通知' : '暂无相关通知' }}</p>
      </div>

      <div
        v-for="notification in paginatedNotifications"
        :key="notification.id"
        :class="['notification-item', { unread: !notification.read }]"
        @click="handleNotificationClick(notification)"
      >
        <div class="notification-icon">
          <i :class="getNotificationIcon(notification.type)"></i>
        </div>
        <div class="notification-content">
          <div class="notification-header">
            <h3 class="notification-title">{{ notification.title }}</h3>
            <span class="notification-time">{{ formatTime(notification.createdAt) }}</span>
          </div>
          <p class="notification-text">{{ notification.content }}</p>
        </div>
        <div class="notification-actions">
          <button
            @click.stop="handleMarkAsRead(notification.id)"
            v-if="!notification.read"
            class="action-btn"
            title="标记为已读"
          >
            <i class="el-icon-check"></i>
          </button>
          <button
            @click.stop="handleDelete(notification.id)"
            class="action-btn delete"
            title="删除通知"
          >
            <i class="el-icon-close"></i>
          </button>
        </div>
      </div>
    </div>

    <!-- 分页 -->
    <div v-if="totalPages > 1" class="pagination">
      <button
        @click="changePage(currentPage - 1)"
        :disabled="currentPage === 1"
        class="page-btn"
      >
        <i class="el-icon-arrow-left"></i>
      </button>
      <span class="page-info">
        第 {{ currentPage }} 页，共 {{ totalPages }} 页
      </span>
      <button
        @click="changePage(currentPage + 1)"
        :disabled="currentPage === totalPages"
        class="page-btn"
      >
        <i class="el-icon-arrow-right"></i>
      </button>
    </div>
  </div>
</template>

<script>
import { mapState } from 'vuex';
import axios from 'axios';
import SockJS from 'sockjs-client';
import Stomp from 'stompjs';

export default {
  name: 'NotificationsView',
  data() {
    return {
      activeTab: 'all',
      currentPage: 1,
      pageSize: 20,
      tabs: [
        { key: 'all', label: '全部' },
        { key: 'interaction', label: '互动通知' },
        { key: 'transaction', label: '交易通知' },
        { key: 'system', label: '系统通知' }
      ],
      notifications: [],           // 当前标签页的所有通知（不分页，用于计算分页）
      unreadCounts: {
        all: 0,
        interaction: 0,
        transaction: 0,
        system: 0
      },
      loading: false,
      stompClient: null,
    
    };
  },
  computed: {
    ...mapState(['currentUser']),          // 从Vuex中获取当前用户信息
    userId() {
      const id = this.currentUser?.id;
      console.log('当前 userId 计算值:', id);  // 新增日志
      return id;
    },
    // 根据当前页和 pageSize 计算当前页显示的通知
    paginatedNotifications() {
      const start = (this.currentPage - 1) * this.pageSize;
      return this.notifications.slice(start, start + this.pageSize);
    },
    totalPages() {
      return Math.ceil(this.notifications.length / this.pageSize);
    },
    unreadCount() {
      return this.unreadCounts[this.activeTab] || 0;
    }
  },
  watch: {
    userId: {
      immediate: true,
      handler(newVal, oldVal) {
        console.log('userId 变化:', oldVal, '->', newVal);
        if (newVal) {
          this.fetchNotifications();
          this.fetchUnreadCounts();
          this.connectWebSocket();
        } else {
          console.warn('userId 为空，跳过数据加载');
        }
      }
    },
    activeTab() {
      console.log('activeTab 切换为:', this.activeTab);
      this.currentPage = 1;          // 切换标签重置页码
      this.fetchNotifications();
    }
  },
  mounted() {
    console.log('NotificationsView 组件已挂载，初始 userId:', this.userId);
  },
  beforeDestroy() {
    if (this.stompClient && this.stompClient.connected) {
      this.stompClient.disconnect();
      console.log('WebSocket 已断开');
    }
  },
  methods: {
    // 获取通知列表（不分页，全部拉取，前端分页）
    async fetchNotifications() {
      if (!this.userId) {
        console.warn('fetchNotifications: userId 为空，跳过请求');
        return;
      }
      this.loading = true;
      console.log('正在获取通知列表，参数:', { userId: this.userId, type: this.activeTab });
      try {
        const response = await axios.get('/api/notifications', {
          params: {
            userId: this.userId,
            type: this.activeTab === 'all' ? '' : this.activeTab,
            page: 0,
            size: 1000
          }
        });
        console.log('获取通知列表响应 (完整):', response.data);
        // 假设返回的是 Page 对象，内容在 data.content 中；也可能是直接数组
        this.notifications = response.data.content || response.data || [];
        console.log('处理后 notifications 数组:', this.notifications);
      } catch (error) {
        console.error('获取通知失败，错误详情:', error);
        this.$message.error('获取通知失败');
      } finally {
        this.loading = false;
      }
    },

    // 获取各类型未读数量
    async fetchUnreadCounts() {
      if (!this.userId) return;
      try {
        const response = await axios.get('/api/notifications/unread/counts', {
          params: { userId: this.userId }
        });
        console.log('未读计数响应:', response.data);
        this.unreadCounts = response.data;
      } catch (error) {
        console.error('获取未读计数失败', error);
      }
    },

    // 切换标签
    switchTab(tabKey) {
      this.activeTab = tabKey;
    },

    // 分页切换
    changePage(page) {
      if (page < 1 || page > this.totalPages) return;
      this.currentPage = page;
    },

    // 连接 WebSocket 并订阅个人通知频道
    connectWebSocket() {
      if (!this.userId) {
        console.warn('WebSocket: userId 为空，跳过连接');
        return;
      }
      console.log('正在连接 WebSocket，userId:', this.userId);
      const socket = new SockJS(`${window.location.origin}/ws-chat`); // 根据实际后端地址调整
      this.stompClient = Stomp.over(socket);
      this.stompClient.connect(
        { userId: this.userId },
        () => {
          console.log('WebSocket 连接成功');
          this.stompClient.subscribe(`/user/${this.userId}/queue/notifications`, (message) => {
            const newNotification = JSON.parse(message.body);
            console.log('收到实时通知 (原始):', message.body);
            console.log('解析后通知:', newNotification);
            this.handleIncomingNotification(newNotification);
          });
        },
        (error) => {
          console.error('WebSocket连接失败', error);
        }
      );
    },

    // 处理实时推送的新通知
    handleIncomingNotification(notification) {
      console.log('处理新通知:', notification);
      // 添加到列表头部
      this.notifications.unshift(notification);
      // 更新未读计数
      if (!notification.read) {
        this.unreadCounts.all++;
        if (Object.prototype.hasOwnProperty.call(this.unreadCounts, notification.type)) {
          this.unreadCounts[notification.type]++;
        }
        // 如果当前标签是该类型或全部，并且通知在可视范围内，可触发提示（可选）
      }
    },

    // 点击通知项
    handleNotificationClick(notification) {
      console.log('点击通知:', notification);
      if (!notification.read) {
        this.handleMarkAsRead(notification.id);
      }
      // 移除跳转逻辑，只标记已读
    },

    // 标记单条为已读
    async handleMarkAsRead(id) {
      console.log('标记已读，通知ID:', id);
      try {
        await axios.put(`/api/notifications/${id}/read?userId=${this.userId}`);
        // 更新本地数据
        const target = this.notifications.find(n => n.id === id);
        if (target && !target.read) {
          target.read = true;
          // 更新未读计数
          this.unreadCounts.all--;
          this.unreadCounts[target.type]--;
        }
      } catch (error) {
        console.error('标记已读失败', error);
        this.$message.error('操作失败');
      }
    },

    // 标记全部为已读
    async handleMarkAllAsRead() {
      console.log('标记全部已读');
      try {
        await axios.put(`/api/notifications/read-all?userId=${this.userId}`);
        // 更新本地所有通知为已读
        this.notifications.forEach(n => n.read = true);
        // 重置未读计数
        this.unreadCounts.all = 0;
        this.unreadCounts.interaction = 0;
        this.unreadCounts.transaction = 0;
        this.unreadCounts.system = 0;
      } catch (error) {
        console.error('标记全部已读失败', error);
        this.$message.error('操作失败');
      }
    },

    // 删除单条
    async handleDelete(id) {
      console.log('删除通知，ID:', id);
      if (!confirm('确定删除此通知吗？')) return;
      try {
        await axios.delete(`/api/notifications/${id}?userId=${this.userId}`);
        // 从列表中移除
        const index = this.notifications.findIndex(n => n.id === id);
        if (index !== -1) {
          const removed = this.notifications[index];
          this.notifications.splice(index, 1);
          // 如果删除的是未读，需更新未读计数
          if (!removed.read) {
            this.unreadCounts.all--;
            if (Object.prototype.hasOwnProperty.call(this.unreadCounts, removed.type)) {
              this.unreadCounts[removed.type]--;
            }
          }
        }
      } catch (error) {
        console.error('删除失败', error);
        this.$message.error('删除失败');
      }
    },

    // 清空所有
    async handleClearAll() {
      console.log('清空所有通知');
      if (!confirm('确定清空所有通知吗？')) return;
      try {
        await axios.delete(`/api/notifications/clear-all?userId=${this.userId}`);
        this.notifications = [];
        this.unreadCounts = {
          all: 0,
          interaction: 0,
          transaction: 0,
          system: 0
        };
      } catch (error) {
        console.error('清空失败', error);
        this.$message.error('清空失败');
      }
    },



    // 根据类型返回图标类名
    getNotificationIcon(type) {
      const icons = {
        interaction: 'el-icon-chat-dot-round',
        transaction: 'el-icon-shopping-cart-2',
        system: 'el-icon-warning-outline'
      };
      return icons[type] || 'el-icon-bell';
    },

    // 格式化时间（复用原有逻辑）
    formatTime(timestamp) {
      const date = new Date(timestamp);
      const now = new Date();
      const diff = now - date;
      const minutes = Math.floor(diff / 60000);
      const hours = Math.floor(diff / 3600000);
      const days = Math.floor(diff / 86400000);

      if (minutes < 1) return '刚刚';
      if (minutes < 60) return `${minutes}分钟前`;
      if (hours < 24) return `${hours}小时前`;
      if (days < 7) return `${days}天前`;
      return date.toLocaleDateString('zh-CN');
    }
  }
};
</script>

<style scoped>
/* 样式与原来完全一致，无需修改 */
.notifications-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 40px 20px;
}

.notifications-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--glass-border);
}

.page-title {
  font-size: 28px;
  font-weight: bold;
  color: var(--color-text-primary);
  margin: 0;
}

.header-actions {
  display: flex;
  gap: 12px;
}

.btn-test {
  padding: 8px 16px;
  border: 1px solid #909399;
  border-radius: 8px;
  background: transparent;
  color: #606266;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.btn-test:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.btn-mark-all-read,
.btn-clear-all {
  padding: 8px 16px;
  border: 1px solid var(--color-primary);
  border-radius: 8px;
  background: transparent;
  color: var(--color-primary);
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.btn-mark-all-read:hover,
.btn-clear-all:hover {
  background: var(--color-primary);
  color: white;
}

.notification-tabs {
  display: flex;
  gap: 20px;
  margin-bottom: 30px;
  border-bottom: 1px solid var(--glass-border);
  padding-bottom: 10px;
}

.tab {
  padding: 10px 20px;
  font-size: 16px;
  font-weight: 500;
  color: var(--color-text-secondary);
  cursor: pointer;
  position: relative;
  transition: all 0.3s ease;
  border-bottom: 2px solid transparent;
}

.tab:hover {
  color: var(--color-primary);
}

.tab.active {
  color: var(--color-primary);
  border-bottom-color: var(--color-primary);
}

.tab .badge {
  position: absolute;
  top: -8px;
  right: -8px;
  background: var(--color-warning);
  color: white;
  border-radius: 50%;
  width: 20px;
  height: 20px;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
}

.notifications-list {
  margin-bottom: 30px;
  max-height: 600px;
  overflow-y: auto;
}

/* 自定义滚动条样式 */
.notifications-list::-webkit-scrollbar {
  width: 8px;
}

.notifications-list::-webkit-scrollbar-track {
  background: var(--color-bg-secondary);
  border-radius: 4px;
}

.notifications-list::-webkit-scrollbar-thumb {
  background: var(--color-text-secondary);
  border-radius: 4px;
}

.notifications-list::-webkit-scrollbar-thumb:hover {
  background: var(--color-primary);
}

.empty-state {
  text-align: center;
  padding: 80px 20px;
  color: var(--color-text-secondary);
}

.empty-state i {
  font-size: 48px;
  margin-bottom: 16px;
  opacity: 0.5;
}

.empty-state p {
  font-size: 16px;
  margin: 0;
}

.notification-item {
  display: flex;
  align-items: flex-start;
  padding: 20px;
  margin-bottom: 12px;
  background: var(--glass-bg-white);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.notification-item:hover {
  box-shadow: var(--glass-shadow);
  transform: translateY(-2px);
}

.notification-item.unread {
  border-left: 4px solid var(--color-primary);
  background: rgba(108, 92, 231, 0.05);
}

.notification-icon {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: var(--color-bg-secondary);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
  flex-shrink: 0;
}

.notification-icon i {
  font-size: 24px;
  color: var(--color-primary);
}

.notification-content {
  flex: 1;
  min-width: 0;
}

.notification-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 8px;
}

.notification-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
  flex: 1;
  margin-right: 12px;
}

.notification-time {
  font-size: 14px;
  color: var(--color-text-secondary);
  white-space: nowrap;
}

.notification-text {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0;
  line-height: 1.5;
}

.notification-actions {
  display: flex;
  gap: 8px;
  margin-left: 16px;
  flex-shrink: 0;
}

.action-btn {
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 6px;
  background: var(--color-bg-secondary);
  color: var(--color-text-secondary);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s ease;
}

.action-btn:hover {
  background: var(--color-primary);
  color: white;
}

.action-btn.delete:hover {
  background: #ff4d4f;
}

.pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 16px;
  margin-top: 40px;
}

.page-btn {
  width: 40px;
  height: 40px;
  border: 1px solid var(--glass-border);
  border-radius: 6px;
  background: transparent;
  color: var(--color-text-primary);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s ease;
}

.page-btn:hover:not(:disabled) {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.page-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.page-info {
  font-size: 14px;
  color: var(--color-text-secondary);
}

@media (max-width: 768px) {
  .notifications-container {
    padding: 20px 16px;
  }

  .notifications-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .header-actions {
    width: 100%;
    justify-content: space-between;
  }

  .notification-tabs {
    overflow-x: auto;
    white-space: nowrap;
    padding-bottom: 10px;
  }

  .tab {
    display: inline-block;
    margin-right: 16px;
  }

  .notification-item {
    padding: 16px;
  }

  .notification-icon {
    width: 40px;
    height: 40px;
  }

  .notification-icon i {
    font-size: 20px;
  }
}
</style>