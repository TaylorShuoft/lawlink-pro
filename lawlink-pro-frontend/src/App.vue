<template>
  <div class="app-container">
    <!-- 登录/注册页不显示布局 -->
    <template v-if="$route.path === '/login' || $route.path === '/register'">
      <router-view />
    </template>
    <!-- 其他页面显示布局 -->
    <template v-else>
      <!-- 头部导航 -->
      <el-header class="header">
        <div class="logo">律联Pro</div>
        <div class="user-info">
          <el-avatar
            :size="32"
            :src="userAvatarUrl"
            :key="userStore.user?.avatar"
            style="margin-right: 8px; cursor: pointer;"
            @error="() => console.error('头像加载失败:', userAvatarUrl)"
            @click="$router.push('/profile')">
            {{ userStore.user?.realName?.charAt(0) || userStore.user?.username?.charAt(0) || 'U' }}
          </el-avatar>
          <span style="margin-right: 16px;">欢迎，{{ userStore.user?.realName || userStore.user?.username || '访客' }}</span>
          <el-button type="text" @click="logout">退出</el-button>
        </div>
      </el-header>

      <!-- 主体区域：左侧侧边栏 + 主内容 -->
      <el-container class="main-container">
        <el-aside width="200px">
          <el-menu
  default-active="$route.path"
  router
  background-color="#304156"
  text-color="#bfcbd9"
  active-text-color="#409EFF">
  <el-menu-item index="/">
    <el-icon><HomeFilled /></el-icon>
    <span>仪表盘</span>
  </el-menu-item>

  <!-- 客户管理：管理员和律师可见 -->
  <el-menu-item v-if="userStore.isAdmin() || userStore.isLawyer()" index="/clients">
    <el-icon><User /></el-icon>
    <span>客户管理</span>
  </el-menu-item>

  <!-- 案件管理：所有角色可见 -->
  <el-menu-item index="/cases">
    <el-icon><Files /></el-icon>
    <span>案件管理</span>
  </el-menu-item>

  <!-- 在线咨询：所有角色可见 -->
  <el-menu-item index="/consultation">
    <el-icon><ChatDotRound /></el-icon>
    <span class="menu-item-text">
      在线咨询
      <el-badge v-if="unreadCount > 0" :value="unreadCount" :max="99" class="nav-badge-inline" />
    </span>
  </el-menu-item>

  <!-- 文件管理：所有角色可见 -->
  <el-menu-item index="/files">
    <el-icon><Files /></el-icon>
    <span>文件管理</span>
  </el-menu-item>

  <!-- 用户管理：仅管理员可见 -->
  <el-menu-item v-if="userStore.isAdmin()" index="/users">
    <el-icon><Setting /></el-icon>
    <span>用户管理</span>
  </el-menu-item>

  <!-- 个人中心：所有角色可见 -->
  <el-menu-item index="/profile">
    <el-icon><User /></el-icon>
    <span>个人中心</span>
  </el-menu-item>
</el-menu>
        </el-aside>

        <el-main>
          <router-view />
        </el-main>
      </el-container>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from './store'
import { HomeFilled, User, Files, ChatDotRound, Setting } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from './utils/api'
import SockJS from 'sockjs-client'
import Stomp from 'stompjs'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

// 未读消息数量
const unreadCount = ref(0)
let unreadStompClient = null

// 用户头像URL
const userAvatarUrl = computed(() => {
  const avatar = userStore.user?.avatar
  if (avatar) {
    if (avatar.startsWith('http')) {
      return avatar
    }
    const fullUrl = `${api.defaults.baseURL}${avatar}`
    console.log('计算头像URL:', { avatar, fullUrl, baseURL: api.defaults.baseURL })
    return fullUrl
  }
  console.log('没有头像，使用默认显示')
  return ''
})

// 获取未读消息数量
const fetchUnreadCount = async () => {
  if (!userStore.user?.id) return

  try {
    const res = await api.get(`/api/consultation/unread-count/${userStore.user.id}`)
    unreadCount.value = res.data.unreadCount || 0
  } catch (err) {
    console.error('获取未读消息数量失败:', err)
  }
}

// 连接WebSocket监听未读消息变化
const connectUnreadWebSocket = () => {
  if (unreadStompClient) unreadStompClient.disconnect()

  const socket = new SockJS('http://localhost:8080/ws')
  unreadStompClient = Stomp.over(socket)

  unreadStompClient.connect({}, () => {
    // 监听未读消息数量变化
    unreadStompClient.subscribe(`/topic/unread/${userStore.user.id}`, (msg) => {
      const unreadData = JSON.parse(msg.body)
      unreadCount.value = unreadData.unreadCount || 0
    })

    // 监听用户的咨询事件
    unreadStompClient.subscribe(`/topic/consultation/${userStore.user.id}`, (msg) => {
      const eventData = JSON.parse(msg.body)

      // 处理不同类型的咨询事件
      if (eventData.type === 'consultation_created') {
        // 新咨询创建
        if (userStore.isLawyer()) {
          console.log('App.vue收到新咨询创建:', eventData)
          ElMessage({
            message: eventData.message,
            type: 'success',
            duration: 5000,
            showClose: true,
            customClass: 'new-consultation-notification'
          })
        }
      } else if (eventData.type === 'consultation_ended') {
        // 咨询结束
        console.log('App.vue收到咨询结束通知:', eventData)
        ElMessage.warning(`咨询已结束！与 ${eventData.lawyerName || eventData.clientName} 的咨询会话已被结束`)

        // 通知ConsultationPage更新状态 - 所有用户都应该收到通知
        window.dispatchEvent(new CustomEvent('consultation-status-changed', {
          detail: {
            type: 'consultation_ended',
            consultationId: eventData.consultationId,
            clientName: eventData.clientName,
            lawyerName: eventData.lawyerName
          }
        }))
      } else if (eventData.type === 'consultation_status_update') {
        // 状态更新
        console.log('App.vue收到咨询状态更新:', eventData)
        if (eventData.status === 'ACTIVE') {
          ElMessage.info(`${eventData.clientName || eventData.lawyerName} 已进入咨询会话`)
        } else if (eventData.status === 'INACTIVE') {
          ElMessage.info(`${eventData.clientName || eventData.lawyerName} 已离开咨询会话`)
        }
      }
    })

    // 管理员额外监听所有咨询更新
    if (userStore.isAdmin()) {
      unreadStompClient.subscribe('/topic/admin/consultation-updates', (msg) => {
        const eventData = JSON.parse(msg.body)

        if (eventData.type === 'consultation_ended') {
          console.log('App.vue管理员收到咨询结束通知:', eventData)
          ElMessage.info(`咨询结束通知：${eventData.clientName} 与 ${eventData.lawyerName} 的咨询已结束`)
        }
      })
    }
  })
}

const logout = () => {
  userStore.logout()
  if (unreadStompClient) unreadStompClient.disconnect()
  router.push('/login')
}

// 监听聊天页面的已读事件
const handleUnreadUpdate = (event) => {
  console.log('App.vue收到未读更新事件:', event.detail)
  unreadCount.value = event.detail.unreadCount || 0
}

onMounted(() => {
  if (userStore.user?.id) {
    fetchUnreadCount()
    connectUnreadWebSocket()

    // 监听聊天页面的未读消息更新
    window.addEventListener('unread-count-updated', handleUnreadUpdate)
  }
})

onUnmounted(() => {
  // 移除事件监听器
  window.removeEventListener('unread-count-updated', handleUnreadUpdate)
  if (unreadStompClient) unreadStompClient.disconnect()
})
</script>

<style scoped>
.app-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.header {
  background-color: #304156;
  color: white;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
}

.logo {
  font-size: 20px;
  font-weight: bold;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 20px;
}

.main-container {
  flex: 1;
}

.el-aside {
  background-color: #304156;
}

.menu-item-text {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.nav-badge-inline {
  margin-left: 4px;
}

.nav-badge-inline :deep(.el-badge__content) {
  position: static;
  transform: none;
}
</style>