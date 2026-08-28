<!-- TestWebSocket.vue -->
<template>
  <div class="test-websocket">
    <h1>WebSocket连接测试</h1>
    
    <div class="test-form">
      <el-form :model="form" label-width="100px">
        <el-form-item label="用户ID">
          <el-input v-model="form.userId" placeholder="请输入用户ID"></el-input>
        </el-form-item>
        
        <el-form-item label="Token">
          <el-input v-model="form.token" placeholder="请输入Token"></el-input>
          <div class="token-tips">
            测试Token: test, valid_token_placeholder, development_token
          </div>
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="connectWebSocket">连接WebSocket</el-button>
          <el-button @click="disconnectWebSocket" :disabled="!connected">断开连接</el-button>
          <el-button @click="sendTestMessage" :disabled="!connected">发送测试消息</el-button>
        </el-form-item>
      </el-form>
    </div>
    
    <div class="connection-status">
      <h3>连接状态</h3>
      <p>连接状态: <span :class="statusClass">{{ connectionStatus }}</span></p>
      <p>用户ID: {{ currentUser.id || '未设置' }}</p>
      <p>Token: {{ currentUser.token ? '已设置' : '未设置' }}</p>
    </div>
    
    <div class="messages">
      <h3>收到的消息</h3>
      <div v-for="(msg, index) in messages" :key="index" class="message-item">
        {{ msg }}
      </div>
      <div v-if="messages.length === 0" class="no-messages">
        暂无消息
      </div>
    </div>
    
    <div class="logs">
      <h3>日志</h3>
      <div v-for="(log, index) in logs" :key="index" class="log-item">
        {{ log }}
      </div>
    </div>
  </div>
</template>

<script>
import SockJS from 'sockjs-client';
import * as Stomp from 'stompjs';

export default {
  name: 'TestWebSocket',
  data() {
    return {
      form: {
        userId: '',
        token: ''
      },
      currentUser: {
        id: null,
        token: null
      },
      stompClient: null,
      connected: false,
      messages: [],
      logs: [],
      testMessageCount: 0
    };
  },
  computed: {
    connectionStatus() {
      return this.connected ? '已连接' : '未连接';
    },
    statusClass() {
      return this.connected ? 'status-connected' : 'status-disconnected';
    }
  },
  mounted() {
    // 尝试从localStorage加载默认值
    const userStr = localStorage.getItem('user');
    if (userStr) {
      try {
        const user = JSON.parse(userStr);
        this.form.userId = user.id || user.userId || '';
      } catch (e) {
        console.error('解析用户信息失败:', e);
      }
    }
    
    const token = localStorage.getItem('token');
    if (token) {
      this.form.token = token;
    }
    
    // 如果没有设置，使用默认测试值
    if (!this.form.userId) {
      this.form.userId = '1';
    }
    if (!this.form.token) {
      this.form.token = 'test';
    }
  },
  methods: {
    logMessage(message) {
      const timestamp = new Date().toLocaleTimeString();
      this.logs.unshift(`[${timestamp}] ${message}`);
      if (this.logs.length > 20) {
        this.logs.pop();
      }
    },
    
    connectWebSocket() {
      if (!this.form.userId || !this.form.token) {
        this.$message.warning('请输入用户ID和Token');
        return;
      }
      
      this.currentUser.id = this.form.userId;
      this.currentUser.token = this.form.token;
      
      this.logMessage('开始连接WebSocket...');
      
      // 构建WebSocket URL
      const wsUrl = `http://localhost:8081/ws-chat?userId=${encodeURIComponent(this.currentUser.id)}&token=${encodeURIComponent(this.currentUser.token)}`;
      
      try {
        const socket = new SockJS(wsUrl);
        this.stompClient = Stomp.over(socket);
        this.stompClient.debug = null;
        
        this.stompClient.connect(
          {},
          (frame) => {
            this.connected = true;
            this.logMessage(`连接成功: ${frame}`);
            
            // 订阅测试频道
            this.stompClient.subscribe('/user/test/queue/messages', (message) => {
              const msg = JSON.parse(message.body);
              this.messages.unshift(`收到消息: ${JSON.stringify(msg)}`);
              this.logMessage(`收到消息: ${msg.content}`);
            });
            
            this.$message.success('WebSocket连接成功');
          },
          (error) => {
            this.connected = false;
            this.logMessage(`连接失败: ${error}`);
            this.$message.error(`连接失败: ${error}`);
          }
        );
      } catch (error) {
        this.logMessage(`连接异常: ${error}`);
        this.$message.error(`连接异常: ${error}`);
      }
    },
    
    disconnectWebSocket() {
      if (this.stompClient) {
        this.stompClient.disconnect(() => {
          this.connected = false;
          this.logMessage('已断开连接');
          this.$message.success('已断开WebSocket连接');
        });
      }
    },
    
    sendTestMessage() {
      if (!this.stompClient || !this.connected) {
        this.$message.warning('请先连接WebSocket');
        return;
      }
      
      this.testMessageCount++;
      const message = {
        senderId: this.currentUser.id,
        receiverId: 2, // 测试接收者ID
        content: `测试消息 ${this.testMessageCount}`,
        messageType: 'TEXT'
      };
      
      this.stompClient.send('/app/chat.sendMessage', {}, JSON.stringify(message));
      this.logMessage(`发送消息: ${message.content}`);
      this.$message.success('测试消息已发送');
    }
  },
  beforeDestroy() {
    if (this.stompClient && this.connected) {
      this.stompClient.disconnect();
    }
  }
};
</script>

<style scoped>
.test-websocket {
  padding: 20px;
  max-width: 800px;
  margin: 0 auto;
}

.test-form {
  margin-bottom: 30px;
  background: #f5f5f5;
  padding: 20px;
  border-radius: 8px;
}

.token-tips {
  font-size: 12px;
  color: #666;
  margin-top: 5px;
}

.connection-status {
  margin-bottom: 30px;
  padding: 15px;
  background: #e8f4fd;
  border-radius: 8px;
}

.connection-status h3 {
  margin-top: 0;
}

.status-connected {
  color: #67c23a;
  font-weight: bold;
}

.status-disconnected {
  color: #f56c6c;
  font-weight: bold;
}

.messages, .logs {
  margin-bottom: 30px;
  padding: 15px;
  background: #f9f9f9;
  border-radius: 8px;
  max-height: 300px;
  overflow-y: auto;
}

.messages h3, .logs h3 {
  margin-top: 0;
}

.message-item, .log-item {
  padding: 8px 12px;
  margin-bottom: 8px;
  background: white;
  border-radius: 4px;
  border-left: 4px solid #409eff;
  font-size: 13px;
}

.log-item {
  border-left-color: #909399;
  font-family: monospace;
}

.no-messages {
  color: #909399;
  font-style: italic;
  text-align: center;
  padding: 20px;
}
</style>