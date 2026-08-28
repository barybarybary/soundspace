<template>
  <div class="payment-success-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <h1 class="page-title">支付成功</h1>
    </div>

    <!-- 主内容区 -->
    <main class="success-content">
      <div class="success-card">
        <div class="success-icon-container">
          <i class="el-icon-success success-icon"></i>
        </div>
        <h2 class="success-title">支付成功！</h2>
        <p class="success-message">您的订单已支付完成</p>
        <p class="success-order" v-if="orderNumber">订单号：{{ orderNumber }}</p>
        <p class="success-tip">系统将在 <span class="countdown">{{ redirectCountdown }}</span> 秒后自动跳转到订单页面</p>

        <div class="success-actions">
          <el-button type="primary" @click="goToOrders">立即查看订单</el-button>
          <el-button @click="goToHome">返回首页</el-button>
        </div>
      </div>
    </main>
  </div>
</template>

<script>
export default {
  name: 'PaymentSuccessView',
  data() {
    return {
      redirectCountdown: 5,
      orderNumber: ''
    };
  },
  mounted() {
    // 从路由参数中获取订单号（由支付宝同步回调携带）
    this.orderNumber = this.$route.query.orderNumber || this.$route.query.out_trade_no || '';
    
    this.startRedirectCountdown();
  },
  methods: {

    startRedirectCountdown() {
      const timer = setInterval(() => {
        this.redirectCountdown--;
        if (this.redirectCountdown <= 0) {
          clearInterval(timer);
          this.goToOrders();
        }
      }, 1000);
    },
    goToOrders() {
      // 避免重复导航错误
      if (this.$route.name !== 'Orders') {
        this.$router.push({ name: 'Orders' });
      }
    },
    goToHome() {
      this.$router.push({ name: 'Home' });
    }
  }
};
</script>

<style scoped>
.payment-success-page {
  min-height: 100vh;
  background-color: #f5f7fa;
  color: #333;
  font-size: 14px;
}

.page-header {
  text-align: center;
  padding: 32px 24px 20px;
  background-color: #fff;
  max-width: 1200px;
  margin: 0 auto;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  border-radius: 12px;
  margin-bottom: 24px;
  position: relative;
  overflow: hidden;
}

.page-header::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg, #1677ff, #36cfc9);
}

.page-title {
  font-size: 22px;
  font-weight: 600;
  margin: 0 0 10px 0;
  color: #333;
}

.success-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 60vh;
}

.success-card {
  background-color: #fff;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  padding: 40px;
  text-align: center;
  max-width: 500px;
  width: 100%;
}

.success-icon-container {
  margin-bottom: 24px;
}

.success-icon {
  font-size: 80px;
  color: #67c23a;
}

.success-title {
  font-size: 24px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 16px;
}

.success-message {
  font-size: 16px;
  color: #606266;
  margin-bottom: 20px;
}

.success-order {
  font-size: 14px;
  color: #606266;
  margin-bottom: 16px;
  word-break: break-all;
}

.success-tip {
  font-size: 14px;
  color: #909399;
  margin: 24px 0;
}

.success-tip .countdown {
  color: #409eff;
  font-weight: bold;
  margin: 0 5px;
}

.success-actions {
  margin-top: 32px;
  display: flex;
  justify-content: center;
  gap: 16px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .page-header {
    padding: 24px 16px 16px;
    margin: 0 16px 16px;
  }

  .page-title {
    font-size: 20px;
  }

  .success-content {
    padding: 0 16px;
  }

  .success-card {
    padding: 32px 24px;
  }

  .success-icon {
    font-size: 64px;
  }

  .success-title {
    font-size: 20px;
  }

  .success-message {
    font-size: 14px;
  }

  .success-actions {
    flex-direction: column;
    gap: 12px;
  }

  .success-actions button {
    width: 100%;
  }
}
</style>