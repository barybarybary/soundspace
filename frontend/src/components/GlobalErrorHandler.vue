<template>
  <div v-if="visible" class="global-error-overlay">
    <div class="global-error-container">
      <div class="global-error-header">
        <h3>系统错误</h3>
        <button class="global-error-close" @click="closeError">×</button>
      </div>
      <div class="global-error-content">
        <div class="error-icon">⚠️</div>
        <div class="error-info">
          <div class="error-message">{{ errorMessage }}</div>
          <div v-if="errorDetail" class="error-detail">
            <details>
              <summary>详细信息</summary>
              <pre>{{ errorDetail }}</pre>
            </details>
          </div>
        </div>
      </div>
      <div class="global-error-actions">
        <el-button @click="closeError">关闭</el-button>
        <el-button type="primary" @click="reloadPage">刷新页面</el-button>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'GlobalErrorHandler',
  data() {
    return {
      visible: false,
      errorMessage: '',
      errorDetail: ''
    }
  },
  mounted() {
    // 监听 Promise 未捕获的错误
    window.addEventListener('unhandledrejection', (event) => {
      this.handleError(event.reason, 'Promise rejection')
    })

    // 监听窗口错误
    window.addEventListener('error', (event) => {
      this.handleError(event.error || event.message, 'Window error')
    })
  },
  methods: {
    handleError(error, info = '') {
      console.error('Global Error:', error, info)
      
      // 格式化错误信息
      let message = '发生未知错误，请稍后重试'
      let detail = ''

      if (typeof error === 'string') {
        message = error
      } else if (error.message) {
        message = error.message
        detail = error.stack || JSON.stringify(error, null, 2)
      } else if (typeof error === 'object') {
        try {
          message = JSON.stringify(error)
        } catch (e) {
          message = '无法序列化的错误对象'
        }
      }

      // 添加上下文信息
      if (info) {
        detail = `${info}\n${detail}`
      }

      // 显示错误
      this.errorMessage = message
      this.errorDetail = detail
      this.visible = true

      // 这里可以添加错误日志上报功能
      this.reportError(error, info)
    },
    closeError() {
      this.visible = false
      this.errorMessage = ''
      this.errorDetail = ''
    },
    reloadPage() {
      location.reload()
    },
    reportError(error, info) {
      // 实际应用中可以将错误发送到服务器日志系统
      console.log('上报错误:', { error, info, url: window.location.href, timestamp: new Date().toISOString() })
      // 示例：axios.post('/api/logs/error', { error: String(error), info, url: window.location.href })
    }
  },
  beforeDestroy() {
    // 移除事件监听器
    window.removeEventListener('unhandledrejection', this.handleError)
    window.removeEventListener('error', this.handleError)
  }
}
</script>

<style scoped>
.global-error-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
  padding: 20px;
}

.global-error-container {
  background-color: #ffffff;
  border-radius: 8px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.2);
  max-width: 600px;
  width: 100%;
  max-height: 80vh;
  display: flex;
  flex-direction: column;
}

.global-error-header {
  padding: 16px 20px;
  border-bottom: 1px solid #eaeaea;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.global-error-header h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.global-error-close {
  background: none;
  border: none;
  font-size: 24px;
  cursor: pointer;
  color: #909399;
  padding: 0;
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.global-error-close:hover {
  color: #303133;
}

.global-error-content {
  padding: 20px;
  flex: 1;
  overflow-y: auto;
  display: flex;
  gap: 16px;
}

.error-icon {
  font-size: 48px;
  flex-shrink: 0;
  align-self: flex-start;
}

.error-info {
  flex: 1;
}

.error-message {
  font-size: 16px;
  color: #606266;
  line-height: 1.5;
  margin-bottom: 12px;
}

.error-detail {
  font-size: 14px;
}

.error-detail details {
  background-color: #f5f7fa;
  border-radius: 4px;
  padding: 12px;
}

.error-detail summary {
  cursor: pointer;
  color: #409EFF;
  font-weight: 500;
}

.error-detail pre {
  margin: 12px 0 0;
  white-space: pre-wrap;
  word-break: break-word;
  color: #606266;
  font-size: 13px;
  line-height: 1.5;
  max-height: 300px;
  overflow-y: auto;
}

.global-error-actions {
  padding: 16px 20px;
  border-top: 1px solid #eaeaea;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .global-error-content {
    flex-direction: column;
    align-items: center;
    text-align: center;
  }
  
  .error-icon {
    align-self: center;
  }
  
  .global-error-actions {
    flex-direction: column;
  }
  
  .global-error-actions .el-button {
    width: 100%;
  }
}
</style>