<template>
  <div class="dashboard-container">
    <div class="page-header">
      <h2>数据看板</h2>
      <div class="header-actions">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          :clearable="false"
          @change="handleDateChange"
        ></el-date-picker>
        <el-button type="primary" @click="refreshData" :loading="loading">刷新数据</el-button>
        <el-button type="success" @click="exportAllData">
          <i class="el-icon-download"></i> 导出全部数据
        </el-button>
      </div>
    </div>

    <!-- 关键指标卡片 -->
    <div class="metrics-row">
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="metric-card">
            <div class="metric-icon user">
              <i class="el-icon-user"></i>
            </div>
            <div class="metric-info">
              <div class="metric-value">{{ metrics.totalUsers | number }}</div>
              <div class="metric-label">总用户数</div>
            </div>
            <!-- 趋势暂时隐藏，可根据实际数据展示 -->
            <!-- <div class="metric-trend up">+12%</div> -->
          </div>
        </el-col>
        <el-col :span="6">
          <div class="metric-card">
            <div class="metric-icon music">
              <i class="el-icon-headset"></i>
            </div>
            <div class="metric-info">
              <div class="metric-value">{{ metrics.totalSongs | number }}</div>
              <div class="metric-label">歌曲总数</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="metric-card">
            <div class="metric-icon order">
              <i class="el-icon-s-order"></i>
            </div>
            <div class="metric-info">
              <div class="metric-value">{{ metrics.totalOrders | number }}</div>
              <div class="metric-label">总订单数</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="metric-card">
            <div class="metric-icon revenue">
              <i class="el-icon-money"></i>
            </div>
            <div class="metric-info">
              <div class="metric-value">¥{{ metrics.totalRevenue | currency }}</div>
              <div class="metric-label">总收入</div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 图表区域 -->
    <div class="charts-row">
      <el-row :gutter="20">
        <el-col :span="12">
          <div class="chart-card">
            <div class="chart-header">
              <h3>用户增长趋势</h3>
            </div>
            <div class="chart-container">
              <div ref="userChart" style="height: 300px;"></div>
            </div>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="chart-card">
            <div class="chart-header">
              <h3>收入分布</h3>
            </div>
            <div class="chart-container">
              <div ref="revenueChart" style="height: 300px;"></div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 最近活动 -->
    <div class="activity-section">
      <div class="section-header">
        <h3>最近活动</h3>
        <el-button type="text">查看全部</el-button>
      </div>
      <div class="activity-table-wrapper">
        <el-table :data="recentActivities.slice(0,5)" style="width: 100%" v-loading="loading">
          <el-table-column prop="time" label="时间" width="180"></el-table-column>
          <el-table-column prop="user" label="用户" width="120"></el-table-column>
          <el-table-column prop="action" label="操作"></el-table-column>
          <el-table-column prop="details" label="详情"></el-table-column>
          <el-table-column label="状态" width="100">
            <template slot-scope="scope">
              <el-tag :type="getStatusType(scope.row.status)">
                {{ getStatusText(scope.row.status) }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script>
import * as echarts from 'echarts';
import { format, subDays } from 'date-fns';
import * as XLSX from 'xlsx';

export default {
  name: 'DashboardView',
  data() {
    return {
      loading: false,
      dateRange: [subDays(new Date(), 29), new Date()], // 默认最近30天
      metrics: {
        totalUsers: 0,
        totalSongs: 0,
        totalOrders: 0,
        totalRevenue: 0
      },
      userTrend: [],        // 后端返回的用户增长趋势
      revenueDistribution: [], // 后端返回的收入分布
      recentActivities: [],
      // 图表实例
      userChart: null,
      revenueChart: null
    };
  },
  mounted() {
    this.initCharts();
    this.fetchDashboardData();
  },
  beforeDestroy() {
    // 销毁图表实例，避免内存泄漏
    if (this.userChart) {
      this.userChart.dispose();
      this.userChart = null;
    }
    if (this.revenueChart) {
      this.revenueChart.dispose();
      this.revenueChart = null;
    }
    window.removeEventListener('resize', this.handleResize);
  },
  methods: {
    // 初始化图表（只创建实例，数据后续更新）
    initCharts() {
      this.userChart = echarts.init(this.$refs.userChart);
      this.revenueChart = echarts.init(this.$refs.revenueChart);

      // 注册窗口大小变化监听
      window.addEventListener('resize', this.handleResize);
    },
    handleResize() {
      this.userChart?.resize();
      this.revenueChart?.resize();
    },
    // 获取后端数据
    async fetchDashboardData() {
      this.loading = true;
      try {
        const [start, end] = this.dateRange;
        const params = {
          start: format(start, 'yyyy-MM-dd'),
          end: format(end, 'yyyy-MM-dd')
        };
        const response = await this.$axios.get('/api/dashboard/stats', { params });
        const data = response.data;

        // 更新指标
        this.metrics = {
          totalUsers: data.metrics.totalUsers,
          totalSongs: data.metrics.totalSongs,
          totalOrders: data.metrics.totalOrders,
          totalRevenue: data.metrics.totalRevenue
        };

        // 更新趋势数据
        this.userTrend = data.userTrend || [];
        this.revenueDistribution = data.revenueDistribution || [];

        // 更新最近活动，确保每个活动都有user字段
        this.recentActivities = (data.recentActivities || []).map(activity => ({
          ...activity,
          user: activity.user || activity.userName || activity.username || activity.name || '未知用户'
        }));

        // 刷新图表
        this.updateCharts();
      } catch (error) {
        console.error('获取仪表盘数据失败', error);
        this.$message.error('获取数据失败，请稍后重试');
      } finally {
        this.loading = false;
      }
    },
    // 刷新图表
    updateCharts() {
      // 更新用户增长趋势图
      if (this.userChart) {
        // 如果后端返回了数据，使用真实数据，否则显示模拟数据（或留空）
        const userData = this.userTrend.length > 0 ? this.userTrend : [
          { date: '01-15', value: 120 },
          { date: '01-16', value: 132 },
          { date: '01-17', value: 101 },
          { date: '01-18', value: 134 },
          { date: '01-19', value: 90 },
          { date: '01-20', value: 230 }
        ];
        const dates = userData.map(item => item.date || item.name);
        const values = userData.map(item => item.value);

        this.userChart.setOption({
          tooltip: { trigger: 'axis' },
          grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
          xAxis: {
            type: 'category',
            boundaryGap: false,
            data: dates
          },
          yAxis: { type: 'value' },
          series: [
            {
              name: '新增用户',
              type: 'line',
              data: values,
              smooth: true
            }
          ]
        });
      }

      // 更新收入分布饼图
      if (this.revenueChart) {
        const revenueData = this.revenueDistribution.length > 0 ? this.revenueDistribution : [
          { name: '数字音乐', value: 53420 },
          { name: '音乐周边', value: 45630 },
          { name: '虚拟礼物', value: 29406 }
        ];

        this.revenueChart.setOption({
          tooltip: { trigger: 'item' },
          legend: { orient: 'vertical', right: 10, top: 'center' },
          series: [
            {
              name: '收入来源',
              type: 'pie',
              radius: ['40%', '70%'],
              avoidLabelOverlap: false,
              itemStyle: { borderRadius: 10, borderColor: '#fff', borderWidth: 2 },
              label: { show: false },
              emphasis: { label: { show: true, fontSize: '18', fontWeight: 'bold' } },
              labelLine: { show: false },
              data: revenueData
            }
          ]
        });
      }
    },
    // 处理日期变化（可选自动刷新）
    handleDateChange() {
      this.fetchDashboardData();
    },
    // 刷新数据（点击按钮）
    refreshData() {
      this.fetchDashboardData();
    },
    // 根据状态获取标签类型
    getStatusType(status) {
      // 后端返回的状态可能是字符串，如 'PAID', 'COMPLETED', 'success' 等
      const successStatuses = ['PAID', 'COMPLETED', 'success', 'SUCCESS'];
      return successStatuses.includes(status) ? 'success' : 'info';
    },
    getStatusText(status) {
      const map = {
        'PAID': '已支付',
        'COMPLETED': '已完成',
        'SHIPPED': '已发货',
        'success': '成功',
        'pending': '进行中'
      };
      return map[status] || status;
    },
    // 导出全部数据
    exportAllData() {
      // 创建工作簿
      const workbook = XLSX.utils.book_new();
      
      // 导出关键指标
      const metricsData = [
        { 指标: '总用户数', 数值: this.metrics.totalUsers.toLocaleString() },
        { 指标: '歌曲总数', 数值: this.metrics.totalSongs.toLocaleString() },
        { 指标: '总订单数', 数值: this.metrics.totalOrders.toLocaleString() },
        { 指标: '总收入', 数值: `¥${this.metrics.totalRevenue.toFixed(2).replace(/\B(?=(\d{3})+(?!\d))/g, ',')}` }
      ];
      const metricsSheet = XLSX.utils.json_to_sheet(metricsData);
      XLSX.utils.book_append_sheet(workbook, metricsSheet, "关键指标");
      
      // 导出用户增长趋势
      if (this.userTrend.length > 0) {
        const userTrendData = this.userTrend.map(item => ({
          日期: item.date || item.name,
          新增用户: item.value
        }));
        const userTrendSheet = XLSX.utils.json_to_sheet(userTrendData);
        XLSX.utils.book_append_sheet(workbook, userTrendSheet, "用户增长趋势");
      }
      
      // 导出收入分布
      if (this.revenueDistribution.length > 0) {
        const revenueData = this.revenueDistribution.map(item => ({
          收入来源: item.name,
          金额: item.value.toLocaleString()
        }));
        const revenueSheet = XLSX.utils.json_to_sheet(revenueData);
        XLSX.utils.book_append_sheet(workbook, revenueSheet, "收入分布");
      }
      
      // 导出最近活动
      const activityData = this.recentActivities.map(item => ({
        时间: item.time,
        用户: item.user,
        操作: item.action,
        详情: item.details,
        状态: this.getStatusText(item.status)
      }));
      const activitySheet = XLSX.utils.json_to_sheet(activityData);
      XLSX.utils.book_append_sheet(workbook, activitySheet, "最近活动");
      
      // 生成Excel文件
      XLSX.writeFile(workbook, `数据看板_${format(new Date(), 'yyyyMMddHHmmss')}.xlsx`);
      
      this.$message.success('导出成功');
    }
  },
  filters: {
    // 数字格式化，例如 12542 -> 12,542
    number(value) {
      if (value === null || value === undefined) return '0';
      return value.toString().replace(/\B(?=(\d{3})+(?!\d))/g, ',');
    },
    // 货币格式化，保留两位小数
    currency(value) {
      if (value === null || value === undefined) return '0.00';
      return Number(value).toFixed(2).replace(/\B(?=(\d{3})+(?!\d))/g, ',');
    }
  }
};
</script>

<style scoped>
/* 原有样式保持不变，此处省略以节省篇幅，实际使用时请保留 */
.dashboard-container {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 64px);
}
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}
.page-header h2 {
  margin: 0;
  color: #303133;
  font-size: 24px;
  font-weight: 600;
}
.header-actions {
  display: flex;
  gap: 12px;
}
.metrics-row {
  margin-bottom: 24px;
}
.metric-card {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  display: flex;
  align-items: center;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}
.metric-icon {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
  font-size: 24px;
  color: #fff;
}
.metric-icon.user { background: #409EFF; }
.metric-icon.music { background: #67C23A; }
.metric-icon.order { background: #E6A23C; }
.metric-icon.revenue { background: #F56C6C; }
.metric-info { flex: 1; }
.metric-value {
  font-size: 28px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
}
.metric-label {
  font-size: 14px;
  color: #909399;
}
.charts-row { margin-bottom: 24px; }
.chart-card {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}
.chart-header {
  padding: 16px 20px;
  border-bottom: 1px solid #f0f0f0;
}
.chart-header h3 {
  margin: 0;
  font-size: 16px;
  color: #303133;
}
.chart-container { padding: 20px; }
.activity-section {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  padding: 20px;
}
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.activity-table-wrapper {
  max-height: 250px;
  overflow-y: auto;
}

.activity-table-wrapper::-webkit-scrollbar {
  width: 6px;
}

.activity-table-wrapper::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 3px;
}

.activity-table-wrapper::-webkit-scrollbar-thumb {
  background: #888;
  border-radius: 3px;
}

.activity-table-wrapper::-webkit-scrollbar-thumb:hover {
  background: #555;
}
.section-header h3 {
  margin: 0;
  font-size: 16px;
  color: #303133;
}
</style>