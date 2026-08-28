<template>
  <div class="merchant-data-statistics">
    <div class="page-header">
      <h2>数据统计</h2>
      <el-button type="primary" @click="exportToExcel" icon="el-icon-download">
        导出Excel
      </el-button>
    </div>

    <!-- 数据概览卡片：3列布局（总收入、总订单数、商品总数） -->
    <div class="stats-cards">
      <el-row :gutter="20">
        <el-col :span="8">
          <div class="stat-card">
            <div class="card-icon income">
              <i class="el-icon-money"></i>
            </div>
            <div class="card-content">
              <div class="card-title">总收入</div>
              <div class="card-value">¥{{ formatNumber(summaryData.totalIncome) }}</div>
              <div class="card-change" :class="summaryData.incomeGrowth >= 0 ? 'positive' : 'negative'">
                <i :class="summaryData.incomeGrowth >= 0 ? 'el-icon-top' : 'el-icon-bottom'"></i>
                <span>较昨日 {{ summaryData.incomeGrowth >= 0 ? '+' : '' }}{{ summaryData.incomeGrowth.toFixed(1) }}%</span>
              </div>
            </div>
          </div>
        </el-col>

        <el-col :span="8">
          <div class="stat-card">
            <div class="card-icon orders">
              <i class="el-icon-shopping-cart-2"></i>
            </div>
            <div class="card-content">
              <div class="card-title">总订单数</div>
              <div class="card-value">{{ formatNumber(summaryData.totalOrders) }}</div>
              <div class="card-change" :class="summaryData.ordersGrowth >= 0 ? 'positive' : 'negative'">
                <i :class="summaryData.ordersGrowth >= 0 ? 'el-icon-top' : 'el-icon-bottom'"></i>
                <span>较昨日 {{ summaryData.ordersGrowth >= 0 ? '+' : '' }}{{ summaryData.ordersGrowth.toFixed(1) }}%</span>
              </div>
            </div>
          </div>
        </el-col>

        <el-col :span="8">
          <div class="stat-card">
            <div class="card-icon products">
              <i class="el-icon-goods"></i>
            </div>
            <div class="card-content">
              <div class="card-title">商品总数</div>
              <div class="card-value">{{ formatNumber(summaryData.totalProducts) }}</div>
              <div class="card-change">
                <span>在售 {{ summaryData.activeProducts }} 件</span>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 图表区域 -->
    <div class="charts-container">
      <el-row :gutter="20">
        <!-- 收入趋势图 -->
        <el-col :span="12">
          <div class="chart-card">
            <div class="chart-header">
              <h3>收入趋势</h3>
              <div class="chart-actions">
                <el-radio-group v-model="incomePeriod" size="small" @change="loadIncomeChart">
                  <el-radio-button label="7天"></el-radio-button>
                  <el-radio-button label="30天"></el-radio-button>
                  <el-radio-button label="90天"></el-radio-button>
                </el-radio-group>
              </div>
            </div>
            <div class="chart-wrapper" v-loading="incomeLoading">
              <div ref="incomeChart" class="chart-container"></div>
            </div>
          </div>
        </el-col>

        <!-- 订单趋势图 -->
        <el-col :span="12">
          <div class="chart-card">
            <div class="chart-header">
              <h3>订单趋势</h3>
              <div class="chart-actions">
                <el-radio-group v-model="ordersPeriod" size="small" @change="loadOrdersChart">
                  <el-radio-button label="7天"></el-radio-button>
                  <el-radio-button label="30天"></el-radio-button>
                  <el-radio-button label="90天"></el-radio-button>
                </el-radio-group>
              </div>
            </div>
            <div class="chart-wrapper" v-loading="ordersLoading">
              <div ref="ordersChart" class="chart-container"></div>
            </div>
          </div>
        </el-col>
      </el-row>

      <el-row :gutter="20" style="margin-top: 20px;">
        <!-- 热门商品排行 -->
        <el-col :span="12">
          <div class="chart-card">
            <div class="chart-header">
              <h3>热门商品排行</h3>
              <div class="chart-actions">
                <el-radio-group v-model="rankingPeriod" size="small" @change="loadRankingChart">
                  <el-radio-button label="周榜"></el-radio-button>
                  <el-radio-button label="月榜"></el-radio-button>
                </el-radio-group>
              </div>
            </div>
            <div class="chart-wrapper" v-loading="rankingLoading">
              <div ref="rankingChart" class="chart-container"></div>
            </div>
          </div>
        </el-col>

        <!-- 商品类别分布 -->
        <el-col :span="12">
          <div class="chart-card">
            <div class="chart-header">
              <h3>商品类别分布</h3>
              <div class="chart-actions">
                <el-radio-group v-model="categoryBy" size="small" @change="loadCategoryChart">
                  <el-radio-button label="按数量"></el-radio-button>
                  <el-radio-button label="按销售额"></el-radio-button>
                </el-radio-group>
              </div>
            </div>
            <div class="chart-wrapper" v-loading="categoryLoading">
              <div ref="categoryChart" class="chart-container"></div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import axios from 'axios'
import * as XLSX from 'xlsx'

export default {
  name: 'MerchantDataStatistics',
  data() {
    return {
      // 商家ID获取
      merchantId: null, // 从登录态获取（支持 Vuex 和 localStorage）

      // 概览数据（与后端DTO字段完全对应）
      summaryData: {
        totalIncome: 0,
        incomeGrowth: 0,
        totalOrders: 0,
        ordersGrowth: 0,
        totalProducts: 0,
        activeProducts: 0
      },

      // 图表实例
      incomeChartInstance: null,
      ordersChartInstance: null,
      rankingChartInstance: null,
      categoryChartInstance: null,

      // 周期选择
      incomePeriod: '7天',
      ordersPeriod: '7天',
      rankingPeriod: '周榜',
      categoryBy: '按数量',

      // 加载状态
      incomeLoading: false,
      ordersLoading: false,
      rankingLoading: false,
      categoryLoading: false,
      
      // 导出数据
      exportData: {
        incomeTrend: [],
        ordersTrend: [],
        topProducts: [],
        categoryDistribution: []
      }
    }
  },

  computed: {
    // 将前端周期文本转换为后端需要的天数
    periodDays() {
      return {
        '7天': 7,
        '30天': 30,
        '90天': 90
      }
    },
    // 排行榜周期参数
    rankPeriodParam() {
      return this.rankingPeriod === '周榜' ? 'week' : 'month'
    },
    // 类别分布统计维度
    categoryByParam() {
      return this.categoryBy === '按数量' ? 'count' : 'amount'
    }
  },

  methods: {
    // 数字格式化（万单位）
    formatNumber(num) {
      if (num === null || num === undefined) return '0'
      if (num >= 10000) {
        return (num / 10000).toFixed(2) + '万'
      }
      return num.toLocaleString()
    },

    // 初始化所有图表
    initCharts() {
      this.incomeChartInstance = echarts.init(this.$refs.incomeChart)
      this.ordersChartInstance = echarts.init(this.$refs.ordersChart)
      this.rankingChartInstance = echarts.init(this.$refs.rankingChart)
      this.categoryChartInstance = echarts.init(this.$refs.categoryChart)

      // 加载全部数据
      this.loadAllData()

      // 监听窗口大小变化
      window.addEventListener('resize', this.handleResize)
    },

    // 初始化商家ID
    initMerchantId() {
      // 优先从 Vuex 获取
      this.merchantId = this.$store?.state?.currentUser?.id || null
      
      // 如果 Vuex 中不存在，尝试从 localStorage 恢复
      if (!this.merchantId) {
        try {
          const userStr = localStorage.getItem('user')
          if (userStr) {
            const user = JSON.parse(userStr)
            if (user && user.id) {
              this.merchantId = user.id
              console.log('从 localStorage 恢复商家ID:', this.merchantId)
            }
          }
        } catch (e) {
          console.error('解析 localStorage user 失败', e)
        }
      }
      
      // 检查登录状态
      if (!this.merchantId) {
        this.$message.warning('未获取到商家信息，请先登录')
      }
    },

    // 统一加载所有数据
    async loadAllData() {
      if (!this.merchantId) {
        this.$message.error('请先登录')
        this.$router.push('/login')
        return
      }
      
      await this.loadSummaryData()
      await this.loadIncomeChart()
      await this.loadOrdersChart()
      await this.loadRankingChart()
      await this.loadCategoryChart()
    },

    // 窗口大小变化处理
    handleResize() {
      if (this.incomeChartInstance) this.incomeChartInstance.resize()
      if (this.ordersChartInstance) this.ordersChartInstance.resize()
      if (this.rankingChartInstance) this.rankingChartInstance.resize()
      if (this.categoryChartInstance) this.categoryChartInstance.resize()
    },

    // ---------- 加载概览数据 ----------
    async loadSummaryData() {
      try {
        const res = await axios.get('/api/merchant/statistics/summary', {
          params: { merchantId: this.merchantId }
        })
        this.summaryData = res.data
      } catch (error) {
        console.error('加载概览数据失败:', error)
        this.$message.error('加载概览数据失败，请稍后重试')
      }
    },

    // ---------- 加载收入趋势图 ----------
    async loadIncomeChart() {
      if (!this.incomeChartInstance) return
      this.incomeLoading = true
      try {
        const days = this.periodDays[this.incomePeriod]
        const res = await axios.get('/api/merchant/statistics/trend', {
          params: {
            merchantId: this.merchantId,
            type: 'income',
            days
          }
        })
        const { dates, incomeValues } = res.data
        
        // 保存导出数据
        this.exportData.incomeTrend = dates.map((date, index) => ({
          date,
          income: incomeValues[index]
        }))
        
        const option = {
          tooltip: {
            trigger: 'axis',
            formatter: (params) => {
              const date = params[0].name
              const value = params[0].value
              return `${date}<br/>收入: ¥${value}`
            }
          },
          xAxis: {
            type: 'category',
            data: dates
          },
          yAxis: {
            type: 'value',
            axisLabel: {
              formatter: (value) => `¥${value}`
            }
          },
          series: [
            {
              data: incomeValues,
              type: 'line',
              smooth: true,
              areaStyle: { color: '#409EFF' },
              lineStyle: { color: '#409EFF' },
              itemStyle: { color: '#409EFF' }
            }
          ]
        }
        this.incomeChartInstance.setOption(option)
      } catch (error) {
        console.error('加载收入趋势失败:', error)
        this.$message.error('加载收入趋势失败')
      } finally {
        this.incomeLoading = false
      }
    },

    // ---------- 加载订单趋势图 ----------
    async loadOrdersChart() {
      if (!this.ordersChartInstance) return
      this.ordersLoading = true
      try {
        const days = this.periodDays[this.ordersPeriod]
        console.log('加载订单趋势参数:', { merchantId: this.merchantId, type: 'order', days })
        const res = await axios.get('/api/merchant/statistics/trend', {
          params: {
            merchantId: this.merchantId,
            type: 'order',
            days
          }
        })
        console.log('订单接口返回:', res.data)
        const { dates, orderValues } = res.data || { dates: [], orderValues: [] }
        
        // 保存导出数据
        this.exportData.ordersTrend = dates.map((date, index) => ({
          date,
          orders: orderValues[index] || 0
        }))
        
        // 处理空数据情况
        if (!dates || !orderValues || dates.length === 0 || orderValues.length === 0) {
          // 显示空数据提示
          const option = {
            tooltip: { trigger: 'axis' },
            xAxis: { type: 'category', data: [] },
            yAxis: { type: 'value' },
            series: [{ data: [], type: 'bar' }],
            graphic: {
              elements: [{
                type: 'text',
                left: 'center',
                top: 'center',
                style: {
                  text: '暂无订单数据',
                  fontSize: 16,
                  fill: '#999'
                }
              }]
            }
          }
          this.ordersChartInstance.setOption(option)
          return
        }
        
        const option = {
          tooltip: { trigger: 'axis' },
          xAxis: {
            type: 'category',
            data: dates
          },
          yAxis: {
            type: 'value'
          },
          series: [
            {
              data: orderValues,
              type: 'bar',
              itemStyle: { color: '#67C23A' }
            }
          ]
        }
        this.ordersChartInstance.setOption(option)
      } catch (error) {
        console.error('加载订单趋势失败:', error)
        this.$message.error('加载订单趋势失败，请检查网络连接或稍后重试')
      } finally {
        this.ordersLoading = false
      }
    },

    // ---------- 加载热门商品排行 ----------
    async loadRankingChart() {
      if (!this.rankingChartInstance) return
      this.rankingLoading = true
      try {
        const res = await axios.get('/api/merchant/statistics/top-products', {
          params: {
            merchantId: this.merchantId,
            period: this.rankPeriodParam,
            limit: 5
          }
        })
        const products = res.data
        
        // 保存导出数据
        this.exportData.topProducts = products.map((p, index) => ({
          rank: index + 1,
          productName: p.productName || '--',
          salesCount: p.salesCount || 0
        }))
        
        const productNames = products.map((p) => p.productName || '--')
        const salesCounts = products.map((p) => p.salesCount || 0)

        const option = {
          tooltip: {
            trigger: 'axis',
            axisPointer: { type: 'shadow' }
          },
          xAxis: {
            type: 'value'
          },
          yAxis: {
            type: 'category',
            data: productNames
          },
          series: [
            {
              data: salesCounts,
              type: 'bar',
              itemStyle: {
                color: {
                  type: 'linear',
                  x: 0,
                  y: 0,
                  x2: 1,
                  y2: 0,
                  colorStops: [
                    { offset: 0, color: '#409EFF' },
                    { offset: 1, color: '#64B5F6' }
                  ]
                }
              }
            }
          ]
        }
        this.rankingChartInstance.setOption(option)
      } catch (error) {
        console.error('加载热门排行失败:', error)
        this.$message.error('加载热门商品排行失败')
      } finally {
        this.rankingLoading = false
      }
    },

    // ---------- 加载商品类别分布 ----------
    async loadCategoryChart() {
      if (!this.categoryChartInstance) return
      this.categoryLoading = true
      try {
        const res = await axios.get('/api/merchant/statistics/category-distribution', {
          params: {
            merchantId: this.merchantId,
            by: this.categoryByParam
          }
        })
        const categories = res.data
        
        // 保存导出数据
        this.exportData.categoryDistribution = categories.map((c) => ({
          categoryName: c.categoryName || '未知分类',
          value: c.value || 0,
          type: this.categoryBy
        }))
        
        const option = {
          tooltip: {
            trigger: 'item',
            formatter: '{a} <br/>{b}: {c} ({d}%)'
          },
          legend: {
            orient: 'vertical',
            left: 'left'
          },
          series: [
            {
              name: this.categoryBy === '按数量' ? '商品数量' : '销售额',
              type: 'pie',
              radius: ['40%', '70%'],
              avoidLabelOverlap: false,
              itemStyle: {
                borderRadius: 10,
                borderColor: '#fff',
                borderWidth: 2
              },
              label: {
                show: false,
                position: 'center'
              },
              emphasis: {
                label: {
                  show: true,
                  fontSize: '14',
                  fontWeight: 'bold'
                }
              },
              labelLine: {
                show: false
              },
              data: categories.map((c) => ({
                name: c.categoryName || '未知分类',
                value: c.value || 0
              }))
            }
          ]
        }
        this.categoryChartInstance.setOption(option)
      } catch (error) {
        console.error('加载类别分布失败:', error)
        this.$message.error('加载商品类别分布失败')
      } finally {
        this.categoryLoading = false
      }
    },
    
    // ---------- 导出Excel功能 ----------
    async exportToExcel() {
      try {
        // 显示加载提示
        const loading = this.$loading({
          lock: true,
          text: '正在导出数据，请稍候...',
          spinner: 'el-icon-loading',
          background: 'rgba(0, 0, 0, 0.7)'
        })
        
        // 确保所有数据都已加载
        await this.loadAllData()
        
        // 创建工作簿
        const wb = XLSX.utils.book_new()
        
        // 1. 概览数据
        const summarySheetData = [
          ['指标', '数值', '环比'],
          ['总收入', `¥${this.summaryData.totalIncome}`, `${this.summaryData.incomeGrowth >= 0 ? '+' : ''}${this.summaryData.incomeGrowth.toFixed(1)}%`],
          ['总订单数', this.summaryData.totalOrders, `${this.summaryData.ordersGrowth >= 0 ? '+' : ''}${this.summaryData.ordersGrowth.toFixed(1)}%`],
          ['商品总数', this.summaryData.totalProducts, `在售 ${this.summaryData.activeProducts} 件`]
        ]
        const summarySheet = XLSX.utils.aoa_to_sheet(summarySheetData)
        XLSX.utils.book_append_sheet(wb, summarySheet, '数据概览')
        
        // 2. 收入趋势
        if (this.exportData.incomeTrend.length > 0) {
          const incomeSheetData = [['日期', '收入']]
          this.exportData.incomeTrend.forEach(item => {
            incomeSheetData.push([item.date, `¥${item.income}`])
          })
          const incomeSheet = XLSX.utils.aoa_to_sheet(incomeSheetData)
          XLSX.utils.book_append_sheet(wb, incomeSheet, '收入趋势')
        }
        
        // 3. 订单趋势
        if (this.exportData.ordersTrend.length > 0) {
          const ordersSheetData = [['日期', '订单数']]
          this.exportData.ordersTrend.forEach(item => {
            ordersSheetData.push([item.date, item.orders])
          })
          const ordersSheet = XLSX.utils.aoa_to_sheet(ordersSheetData)
          XLSX.utils.book_append_sheet(wb, ordersSheet, '订单趋势')
        }
        
        // 4. 热门商品
        if (this.exportData.topProducts.length > 0) {
          const topProductsSheetData = [['排名', '商品名称', '销量']]
          this.exportData.topProducts.forEach(item => {
            topProductsSheetData.push([item.rank, item.productName, item.salesCount])
          })
          const topProductsSheet = XLSX.utils.aoa_to_sheet(topProductsSheetData)
          XLSX.utils.book_append_sheet(wb, topProductsSheet, '热门商品')
        }
        
        // 5. 类别分布
        if (this.exportData.categoryDistribution.length > 0) {
          const categorySheetData = [['分类名称', '数值', '统计类型']]
          this.exportData.categoryDistribution.forEach(item => {
            categorySheetData.push([item.categoryName, item.value, item.type])
          })
          const categorySheet = XLSX.utils.aoa_to_sheet(categorySheetData)
          XLSX.utils.book_append_sheet(wb, categorySheet, '类别分布')
        }
        
        // 生成文件名
        const fileName = `商家数据统计_${new Date().toISOString().split('T')[0]}.xlsx`
        
        // 导出文件
        XLSX.writeFile(wb, fileName)
        
        // 关闭加载提示
        loading.close()
        
        this.$message.success('数据导出成功！')
      } catch (error) {
        console.error('导出Excel失败:', error)
        this.$message.error('导出数据失败，请稍后重试')
      }
    }
  },

  created() {
    // 初始化商家ID
    this.initMerchantId()
  },

  mounted() {
    this.$nextTick(() => {
      this.initCharts()
    })
  },

  beforeDestroy() {
    // 销毁图表实例
    if (this.incomeChartInstance) {
      this.incomeChartInstance.dispose()
      this.incomeChartInstance = null
    }
    if (this.ordersChartInstance) {
      this.ordersChartInstance.dispose()
      this.ordersChartInstance = null
    }
    if (this.rankingChartInstance) {
      this.rankingChartInstance.dispose()
      this.rankingChartInstance = null
    }
    if (this.categoryChartInstance) {
      this.categoryChartInstance.dispose()
      this.categoryChartInstance = null
    }
    // 移除窗口监听
    window.removeEventListener('resize', this.handleResize)
  }
}
</script>

<style scoped>
.merchant-data-statistics {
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

/* 统计卡片样式 */
.stats-cards {
  margin-bottom: 24px;
}

.stat-card {
  display: flex;
  align-items: center;
  padding: 20px;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  height: 120px;
}

.card-icon {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 20px;
  font-size: 24px;
  color: #ffffff;
}

.card-icon.income {
  background: linear-gradient(135deg, #409eff, #64b5f6);
}

.card-icon.orders {
  background: linear-gradient(135deg, #67c23a, #95d475);
}

.card-icon.products {
  background: linear-gradient(135deg, #e6a23c, #f3d19e);
}

.card-content {
  flex: 1;
}

.card-title {
  font-size: 14px;
  color: #909399;
  margin-bottom: 8px;
}

.card-value {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
}

.card-change {
  font-size: 12px;
  color: #909399;
}

.card-change.positive {
  color: #67c23a;
}

.card-change.negative {
  color: #f56c6c;
}

.card-change i {
  margin-right: 4px;
}

/* 图表卡片样式 */
.charts-container {
  margin-top: 20px;
}

.chart-card {
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  padding: 20px;
}

.chart-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.chart-header h3 {
  margin: 0;
  color: #303133;
  font-size: 18px;
  font-weight: 600;
}

.chart-wrapper {
  height: 300px;
  position: relative;
}

.chart-container {
  width: 100%;
  height: 100%;
}
</style>