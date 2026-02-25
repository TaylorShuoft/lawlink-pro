<template>
  <div class="page-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="page-header-content">
        <div class="page-header-left">
          <h1 class="page-title">
            <el-icon class="page-title-icon"><HomeFilled /></el-icon>
            仪表盘
          </h1>
          <p class="page-subtitle">数据概览与统计分析</p>
        </div>
        <div class="page-header-right">
          <div class="current-time">
            <el-icon class="time-icon"><Clock /></el-icon>
            <div class="time-content">
              <div class="time-label">北京时间</div>
              <div class="time-value">{{ currentTime }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 顶部统计卡片 -->
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6" v-for="stat in stats" :key="stat.key">
        <el-card shadow="hover" class="stat-card" :class="stat.color">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon :size="32"><component :is="stat.icon" /></el-icon>
            </div>
            <div class="stat-info">
              <h3>{{ stat.title }}</h3>
              <count-up
                :end-val="stat.value"
                :duration="2"
                :decimals="0"
                class="stat-number"
              />
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="20" class="charts-row">
      <!-- 左侧图表 -->
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-header">
              <span>案件状态分布</span>
              <el-button type="text" size="small" @click="refreshCharts">
                <el-icon><Refresh /></el-icon>
              </el-button>
            </div>
          </template>
          <div class="chart-container">
            <Doughnut :data="caseStatusChartData" :options="doughnutOptions" />
          </div>
        </el-card>
      </el-col>

      <!-- 右侧图表 -->
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-header">
              <span>咨询状态分布</span>
              <el-button type="text" size="small" @click="refreshCharts">
                <el-icon><Refresh /></el-icon>
              </el-button>
            </div>
          </template>
          <div class="chart-container">
            <Pie :data="consultationStatusChartData" :options="pieOptions" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 底部图表 -->
    <el-row :gutter="20" class="charts-row">
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-header">
              <span>每月案件统计</span>
            </div>
          </template>
          <div class="chart-container">
            <Line :data="monthlyCasesChartData" :options="lineOptions" />
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <div class="card-header">
              <span>律师案件分布</span>
            </div>
          </template>
          <div class="chart-container">
            <Bar :data="lawyerCasesChartData" :options="barOptions" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 最近活动 -->
    <el-row>
      <el-col :span="24">
        <el-card shadow="hover" class="activity-card">
          <template #header>
            <div class="card-header">
              <span>最近活动</span>
              <el-tag type="info">{{ recentActivities.length }}</el-tag>
            </div>
          </template>
          <div class="activity-timeline-wrap">
            <el-timeline>
              <el-timeline-item
                v-for="activity in recentActivities"
                :key="activity.id"
                :timestamp="formatDate(activity.time)"
              >
                <el-card size="small" shadow="never">
                  <template #header>
                    <span class="activity-type">{{ activity.type }}</span>
                  </template>
                  {{ activity.description }}
                </el-card>
              </el-timeline-item>
            </el-timeline>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useUserStore } from '../store'
import api from '../utils/api'
import { ElMessage } from 'element-plus'
import {
  Files,
  ChatDotRound,
  User,
  Management,
  Refresh,
  HomeFilled,
  Clock
} from '@element-plus/icons-vue'

// Chart.js
import {
  Chart as ChartJS,
  Title,
  Tooltip,
  Legend,
  ArcElement,
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  BarElement
} from 'chart.js'

// Vue Chart.js 组件
import { Doughnut, Pie, Line, Bar } from 'vue-chartjs'

import CountUp from 'vue-countup-v3'

// 注册 Chart.js 组件
ChartJS.register(
  Title,
  Tooltip,
  Legend,
  ArcElement,
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  BarElement
)

const userStore = useUserStore()

// 当前时间
const currentTime = ref('')
let timeInterval = null

// 更新时间
const updateTime = () => {
  const now = new Date()
  const year = now.getFullYear()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  const hours = String(now.getHours()).padStart(2, '0')
  const minutes = String(now.getMinutes()).padStart(2, '0')
  const seconds = String(now.getSeconds()).padStart(2, '0')
  
  currentTime.value = `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}

// 响应式数据
const stats = ref([
  {
    key: 'totalCases',
    title: '案件总数',
    value: 0,
    icon: Files,
    color: 'cases'
  },
  {
    key: 'activeConsultations',
    title: '在线咨询',
    value: 0,
    icon: ChatDotRound,
    color: 'consultations'
  },
  {
    key: 'totalClients',
    title: '客户数量',
    value: 0,
    icon: User,
    color: 'clients'
  },
  {
    key: 'totalLawyers',
    title: '律师数量',
    value: 0,
    icon: Management,
    color: 'lawyers'
  }
])

const recentActivities = ref([])

// 图表数据
const caseStatusChartData = ref({
  labels: [],
  datasets: [{
    data: [],
    backgroundColor: [
      '#409EFF',
      '#67C23A',
      '#E6A23C',
      '#F56C6C',
      '#909399'
    ],
    borderWidth: 2,
    borderColor: '#fff',
    hoverBorderWidth: 3
  }]
})

const consultationStatusChartData = ref({
  labels: [],
  datasets: [{
    data: [],
    backgroundColor: [
      '#67C23A',
      '#E6A23C',
      '#F56C6C'
    ],
    borderWidth: 2,
    borderColor: '#fff'
  }]
})

const monthlyCasesChartData = ref({
  labels: [],
  datasets: [{
    label: '案件数量',
    data: [],
    borderColor: '#409EFF',
    backgroundColor: 'rgba(64, 158, 255, 0.1)',
    borderWidth: 3,
    fill: true,
    tension: 0.4,
    pointBackgroundColor: '#409EFF',
    pointBorderColor: '#fff',
    pointBorderWidth: 2,
    pointRadius: 6,
    pointHoverRadius: 8
  }]
})

const lawyerCasesChartData = ref({
  labels: [],
  datasets: [{
    label: '案件数量',
    data: [],
    backgroundColor: '#67C23A',
    borderColor: '#52B545',
    borderWidth: 1,
    borderRadius: 4,
    borderSkipped: false
  }]
})

// 图表配置
const doughnutOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: {
      position: 'bottom',
      labels: {
        padding: 20,
        usePointStyle: true
      }
    },
    tooltip: {
      callbacks: {
        label: function(context) {
          const total = context.dataset.data.reduce((a, b) => a + b, 0)
          const percentage = ((context.parsed / total) * 100).toFixed(1)
          return `${context.label}: ${context.parsed} (${percentage}%)`
        }
      }
    }
  },
  animation: {
    animateScale: true,
    animateRotate: true,
    duration: 2000,
    easing: 'easeOutBounce'
  }
}

const pieOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: {
      position: 'right',
      labels: {
        padding: 20,
        usePointStyle: true
      }
    }
  },
  animation: {
    duration: 2000,
    easing: 'easeOutCubic'
  }
}

const lineOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: {
      display: false
    }
  },
  scales: {
    y: {
      beginAtZero: true,
      grid: {
        color: 'rgba(0,0,0,0.05)'
      }
    },
    x: {
      grid: {
        display: false
      }
    }
  },
  animation: {
    duration: 2000,
    easing: 'easeOutQuart'
  },
  interaction: {
    intersect: false,
    mode: 'index'
  }
}

const barOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: {
      display: false
    }
  },
  scales: {
    y: {
      beginAtZero: true,
      grid: {
        color: 'rgba(0,0,0,0.05)'
      }
    },
    x: {
      grid: {
        display: false
      }
    }
  },
  animation: {
    duration: 1500,
    easing: 'easeOutBounce',
    delay: function(context) {
      return context.dataIndex * 200
    }
  }
}

// 获取统计数据
const fetchStats = async () => {
  try {
    const response = await api.get('/api/dashboard/stats')
    const data = response.data
    console.log('获取到统计数据:', data)

    stats.value.forEach(stat => {
      stat.value = data[stat.key] || 0
    })
  } catch (error) {
    console.error('获取统计数据失败:', error)
    ElMessage.error('获取统计数据失败，请检查后端服务是否启动')
    // 重置为0
    stats.value.forEach(stat => {
      stat.value = 0
    })
  }
}

// 从后端项中取键（兼容小写键名，如 lawyername / casecount）
const getKey = (item, ...keys) => {
  for (const k of keys) {
    if (k == null) continue
    let v = item[k]
    if (v !== undefined && v !== null) return v
    if (typeof k === 'string') {
      v = item[k.toLowerCase()]
      if (v !== undefined && v !== null) return v
    }
  }
  return null
}

// 获取图表数据
const fetchChartsData = async () => {
  try {
    const response = await api.get('/api/dashboard/charts')
    const data = response.data
    const colors = {
      case: ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399'],
      consultation: ['#67C23A', '#E6A23C', '#F56C6C']
    }

    // 案件状态分布：整对象替换以触发图表重绘
    if (data.caseStatus && Array.isArray(data.caseStatus) && data.caseStatus.length > 0) {
      const statusMap = { PENDING: '待处理', PROCESSING: '处理中', CLOSED: '已结案', ARCHIVED: '已归档' }
      const labels = data.caseStatus.map(item => statusMap[getKey(item, 'status')] || getKey(item, 'status') || '未知')
      const values = data.caseStatus.map(item => {
        const c = getKey(item, 'count')
        return typeof c === 'number' ? c : parseInt(c, 10) || 0
      })
      caseStatusChartData.value = {
        labels,
        datasets: [{
          data: values,
          backgroundColor: colors.case.slice(0, values.length),
          borderWidth: 2,
          borderColor: '#fff',
          hoverBorderWidth: 3
        }]
      }
    } else {
      caseStatusChartData.value = {
        labels: ['暂无数据'],
        datasets: [{ data: [1], backgroundColor: ['#E4E7ED'], borderWidth: 2, borderColor: '#fff' }]
      }
    }

    // 咨询状态分布
    if (data.consultationStatus && Array.isArray(data.consultationStatus) && data.consultationStatus.length > 0) {
      const statusMap = { ONLINE: '在线', ENDED: '已结束' }
      const labels = data.consultationStatus.map(item => statusMap[getKey(item, 'status')] || getKey(item, 'status') || '未知')
      const values = data.consultationStatus.map(item => {
        const c = getKey(item, 'count')
        return typeof c === 'number' ? c : parseInt(c, 10) || 0
      })
      consultationStatusChartData.value = {
        labels,
        datasets: [{
          data: values,
          backgroundColor: colors.consultation.slice(0, values.length),
          borderWidth: 2,
          borderColor: '#fff'
        }]
      }
    } else {
      consultationStatusChartData.value = {
        labels: ['暂无数据'],
        datasets: [{ data: [1], backgroundColor: ['#E4E7ED'], borderWidth: 2, borderColor: '#fff' }]
      }
    }

    // 每月案件统计
    if (data.monthlyCases && Array.isArray(data.monthlyCases) && data.monthlyCases.length > 0) {
      const labels = data.monthlyCases.map(item => getKey(item, 'month') || '')
      const values = data.monthlyCases.map(item => {
        const c = getKey(item, 'count')
        return typeof c === 'number' ? c : parseInt(c, 10) || 0
      })
      monthlyCasesChartData.value = {
        labels,
        datasets: [{
          label: '案件数量',
          data: values,
          borderColor: '#409EFF',
          backgroundColor: 'rgba(64, 158, 255, 0.1)',
          borderWidth: 3,
          fill: true,
          tension: 0.4,
          pointBackgroundColor: '#409EFF',
          pointBorderColor: '#fff',
          pointBorderWidth: 2,
          pointRadius: 6,
          pointHoverRadius: 8
        }]
      }
    } else {
      const now = new Date()
      const months = []
      const counts = []
      for (let i = 11; i >= 0; i--) {
        const d = new Date(now.getFullYear(), now.getMonth() - i, 1)
        months.push(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`)
        counts.push(0)
      }
      monthlyCasesChartData.value = {
        labels: months,
        datasets: [{
          label: '案件数量',
          data: counts,
          borderColor: '#409EFF',
          backgroundColor: 'rgba(64, 158, 255, 0.1)',
          borderWidth: 3,
          fill: true,
          tension: 0.4,
          pointBackgroundColor: '#409EFF',
          pointBorderColor: '#fff',
          pointBorderWidth: 2,
          pointRadius: 6,
          pointHoverRadius: 8
        }]
      }
    }

    // 律师案件分布
    if (data.lawyerCases && Array.isArray(data.lawyerCases) && data.lawyerCases.length > 0) {
      const labels = data.lawyerCases.map(item => getKey(item, 'lawyerName') || '未知律师')
      const values = data.lawyerCases.map(item => {
        const c = getKey(item, 'caseCount')
        return typeof c === 'number' ? c : parseInt(c, 10) || 0
      })
      lawyerCasesChartData.value = {
        labels,
        datasets: [{
          label: '案件数量',
          data: values,
          backgroundColor: '#67C23A',
          borderColor: '#52B545',
          borderWidth: 1,
          borderRadius: 4,
          borderSkipped: false
        }]
      }
    } else {
      lawyerCasesChartData.value = {
        labels: ['暂无数据'],
        datasets: [{
          label: '案件数量',
          data: [0],
          backgroundColor: '#E4E7ED',
          borderColor: '#D3D7DE',
          borderWidth: 1,
          borderRadius: 4,
          borderSkipped: false
        }]
      }
    }
  } catch (error) {
    console.error('获取图表数据失败:', error)
    ElMessage.error('获取图表数据失败，请确认已登录且后端已启动')
    caseStatusChartData.value = {
      labels: ['暂无数据'],
      datasets: [{ data: [1], backgroundColor: ['#E4E7ED'], borderWidth: 2, borderColor: '#fff' }]
    }
    consultationStatusChartData.value = {
      labels: ['暂无数据'],
      datasets: [{ data: [1], backgroundColor: ['#E4E7ED'], borderWidth: 2, borderColor: '#fff' }]
    }
    const now = new Date()
    const months = []
    for (let i = 5; i >= 0; i--) {
      const d = new Date(now.getFullYear(), now.getMonth() - i, 1)
      months.push(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`)
    }
    monthlyCasesChartData.value = {
      labels: months,
      datasets: [{ label: '案件数量', data: months.map(() => 0), borderColor: '#409EFF', backgroundColor: 'rgba(64, 158, 255, 0.1)', borderWidth: 3, fill: true, tension: 0.4, pointRadius: 6 }]
    }
    lawyerCasesChartData.value = {
      labels: ['暂无数据'],
      datasets: [{ label: '案件数量', data: [0], backgroundColor: '#E4E7ED', borderColor: '#D3D7DE', borderWidth: 1, borderRadius: 4, borderSkipped: false }]
    }
  }
}

// 获取最近活动
const fetchRecentActivities = async () => {
  try {
    const response = await api.get('/api/dashboard/recent-activity')
    recentActivities.value = response.data || []
    console.log('获取到最近活动:', recentActivities.value)
  } catch (error) {
    console.error('获取最近活动失败:', error)
    ElMessage.error('获取最近活动失败，请检查后端服务')
    recentActivities.value = []
  }
}

// 刷新图表
const refreshCharts = async () => {
  await Promise.all([
    fetchStats(),
    fetchChartsData(),
    fetchRecentActivities()
  ])
  ElMessage.success('数据已刷新')
}

// 格式化日期
const formatDate = (dateString) => {
  if (!dateString) return ''
  return new Date(dateString).toLocaleString('zh-CN')
}

// 组件挂载时获取数据
onMounted(async () => {
  // 初始化时间并开始定时更新
  updateTime()
  timeInterval = setInterval(updateTime, 1000)
  
  await refreshCharts()
})

// 组件卸载时清除定时器
onUnmounted(() => {
  if (timeInterval) {
    clearInterval(timeInterval)
  }
})
</script>

<style scoped>
/* 使用统一设计系统 */
.dashboard {
  padding: 0;
}

.stats-row {
  margin-bottom: 30px;
}

.stat-card {
  border-radius: 12px;
  transition: all 0.3s ease;
  overflow: hidden;
  position: relative;
}

.stat-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 15px 35px rgba(0, 0, 0, 0.1);
}

.stat-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg, #409EFF, #67C23A);
}

.stat-card.cases::before {
  background: linear-gradient(90deg, #409EFF, #66b1ff);
}

.stat-card.consultations::before {
  background: linear-gradient(90deg, #67C23A, #85ce61);
}

.stat-card.clients::before {
  background: linear-gradient(90deg, #E6A23C, #ebb563);
}

.stat-card.lawyers::before {
  background: linear-gradient(90deg, #F56C6C, #f78989);
}

.stat-content {
  display: flex;
  align-items: center;
  padding: 20px;
}

.stat-icon {
  margin-right: 20px;
  opacity: 0.8;
}

.stat-info h3 {
  margin: 0 0 8px 0;
  font-size: 14px;
  color: #666;
  font-weight: 500;
}

.stat-number {
  font-size: 32px;
  font-weight: bold;
  color: #333;
  margin: 0;
}

.charts-row {
  margin-bottom: 30px;
}

.chart-card {
  border-radius: 12px;
  height: 400px;
}

.chart-card:hover {
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chart-container {
  height: 320px;
  position: relative;
}

.activity-card {
  border-radius: 12px;
}

/* 最近活动：最多显示 4 条高度，超出显示滚动条 */
.activity-timeline-wrap {
  max-height: 360px;
  overflow-y: auto;
  padding-right: 8px;
}
.activity-timeline-wrap::-webkit-scrollbar {
  width: 6px;
}
.activity-timeline-wrap::-webkit-scrollbar-thumb {
  background: #c0c4cc;
  border-radius: 3px;
}
.activity-timeline-wrap::-webkit-scrollbar-track {
  background: #f5f7fa;
  border-radius: 3px;
}

.activity-type {
  font-weight: bold;
  color: #409EFF;
}

/* 当前时间显示 */
.current-time {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 24px;
  background: transparent;
}

.time-icon {
  font-size: 32px;
  color: var(--primary-color);
}

.time-content {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.time-label {
  font-size: 13px;
  color: var(--text-secondary);
  font-weight: 500;
  letter-spacing: 0.5px;
}

.time-value {
  font-size: 24px;
  font-weight: 600;
  color: var(--text-primary);
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  letter-spacing: 0.5px;
  line-height: 1.2;
}

/* 动画效果 */
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.stat-card {
  animation: fadeInUp 0.6s ease-out forwards;
}

.stat-card:nth-child(1) { animation-delay: 0.1s; }
.stat-card:nth-child(2) { animation-delay: 0.2s; }
.stat-card:nth-child(3) { animation-delay: 0.3s; }
.stat-card:nth-child(4) { animation-delay: 0.4s; }

.chart-card {
  animation: fadeInUp 0.8s ease-out forwards;
}

.chart-card:nth-child(1) { animation-delay: 0.5s; }
.chart-card:nth-child(2) { animation-delay: 0.6s; }
.chart-card:nth-child(3) { animation-delay: 0.7s; }
.chart-card:nth-child(4) { animation-delay: 0.8s; }

/* 响应式设计 */
@media (max-width: 768px) {
  .dashboard {
    padding: 0;
  }

  .stat-content {
    padding: 15px;
  }

  .stat-info h3 {
    font-size: 12px;
  }

  .stat-number {
    font-size: 24px;
  }

  .chart-container {
    height: 250px;
  }
}
</style>