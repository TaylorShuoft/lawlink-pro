<template>
  <div>
    <el-header>
      <div class="header-content">
        <h2>在线咨询</h2>
      </div>
    </el-header>

    <!-- 客户角色：律师选择卡片 或 聊天界面 -->
    <div v-if="userStore.isClient()">
      <!-- 有当前会话时显示聊天界面 -->
      <el-container v-if="currentSession" style="height: calc(100vh - 60px); position: relative;">
        <!-- 聊天头部 -->
        <div class="chat-header">
          <div style="display: flex; justify-content: space-between; align-items: center;">
            <h3>正在与 {{ currentSession?.lawyerName }} 律师咨询</h3>
            <div class="header-actions">
              <el-button type="info" size="small" @click="markAllSessionsAsRead" title="标记所有会话的未读消息为已读">
                全局已读
              </el-button>
              <el-button type="success" size="small" @click="markAllAsRead" :disabled="!hasUnreadMessages">
                一键已读
              </el-button>
              <el-button type="danger" size="small" @click="endConsultation"
                         :disabled="currentSession?.status === 'ENDED'">
                结束咨询
              </el-button>
            </div>
          </div>
        </div>

        <!-- 聊天消息区域 -->
        <div class="chat-messages">
          <el-scrollbar ref="chatScroll" style="height: 100%; padding: 20px;">
            <div v-for="msg in messages" :key="msg.id || msg.createdAt"
                 :class="getMessageClass(msg)"
                 v-show="msg.content && msg.content.trim()">
              <!-- 系统消息特殊显示 -->
              <div v-if="msg.senderId === 0" class="system-message-center">
                <div class="system-message-box">
                  <el-icon class="system-icon"><InfoFilled /></el-icon>
                  <span>{{ msg.content }}</span>
                </div>
              </div>
              <!-- 普通用户消息 -->
              <template v-else>
                <!-- 自己的消息：内容在左，头像在右 -->
                <div v-if="msg.senderId === userStore.user?.id" class="my-msg-wrapper">
                  <div class="msg-content-wrapper">
                    <p class="msg-sender">{{ msg.senderName }}</p>
                    <el-card :class="'my-card'">
                      {{ msg.content }}
                      <!-- 发送失败状态显示 -->
                      <div v-if="msg.sendStatus === 'failed'" class="send-status">
                        <el-text type="danger" size="small">发送失败</el-text>
                        <el-button type="danger" size="small" @click="resendMessage(msg)">重发</el-button>
                      </div>
                      <!-- 发送中状态显示 -->
                      <div v-else-if="msg.sendStatus === 'sending'" class="send-status">
                        <el-text type="info" size="small">发送中...</el-text>
                      </div>
                    </el-card>
                    <small class="msg-meta">
                      <span>{{ formatDate(msg.createdAt) }}</span>
                      <span :class="msg.isRead === 1 ? 'read-status' : 'unread-status'">
                        {{ msg.isRead === 1 ? '已读' : '未读' }}
                      </span>
                    </small>
                  </div>
                  <el-avatar
                    :size="40"
                    :src="getAvatarUrl(msg.senderAvatar)"
                    class="msg-avatar">
                    {{ msg.senderName?.charAt(0) || 'U' }}
                  </el-avatar>
                </div>
                <!-- 对方的消息：头像在左，内容在右 -->
                <div v-else class="other-msg-wrapper">
                  <el-avatar
                    :size="40"
                    :src="getAvatarUrl(msg.senderAvatar)"
                    class="msg-avatar">
                    {{ msg.senderName?.charAt(0) || 'U' }}
                  </el-avatar>
                  <div class="msg-content-wrapper">
                    <p class="msg-sender">{{ msg.senderName }}</p>
                    <el-card :class="'other-card'">
                      {{ msg.content }}
                    </el-card>
                    <small class="msg-meta">
                      <span>{{ formatDate(msg.createdAt) }}</span>
                      <span v-if="msg.isRead === 0" class="unread-status">
                        未读
                      </span>
                    </small>
                  </div>
                </div>
              </template>
            </div>
          </el-scrollbar>
        </div>

        <!-- 固定在底部的输入栏 -->
        <div v-if="currentSession.status === 'ONLINE'" class="chat-input-fixed">
          <el-input v-model="newMessage" placeholder="输入消息..." @keyup.enter="sendMessage" clearable>
            <template #append>
              <el-button type="primary" @click="sendMessage">发送</el-button>
            </template>
          </el-input>
        </div>
        <!-- 已结束会话的提示 -->
        <div v-else class="chat-ended-notice">
          <el-alert
            title="该咨询会话已结束"
            description="无法发送新消息，如需继续咨询请发起新的咨询会话"
            type="info"
            :closable="false"
            show-icon>
          </el-alert>
        </div>
      </el-container>

      <!-- 没有当前会话时显示选择界面 -->
      <div v-else>
        <!-- 活跃会话提示 -->
        <div class="active-session-notice">
          <el-alert
            v-if="activeSession"
            title="您有一个正在进行的咨询会话"
            :description="`与 ${activeSession.lawyerName} 律师的咨询正在进行中`"
            type="info"
            show-icon
            :closable="false">
            <template #title>
              <span>进行中的咨询</span>
              <el-button type="primary" size="small" style="margin-left: 10px;" @click="resumeConsultation">
                继续咨询
              </el-button>
            </template>
          </el-alert>

          <!-- 没有进行中的咨询时显示提示 -->
          <el-alert
            v-else
            title="暂无进行中的咨询"
            description="您当前没有正在进行的咨询会话，可以选择下方律师发起新的咨询"
            type="warning"
            show-icon
            :closable="false">
          </el-alert>
        </div>

        <!-- 律师选择界面 -->
        <div class="lawyer-selection">
          <h3>请选择咨询律师</h3>
          <el-row :gutter="20">
            <el-col :span="6" v-for="lawyer in lawyerList" :key="lawyer.id">
              <el-card class="lawyer-card" shadow="hover" @click="initiateConsultation(lawyer.id)">
                <div class="avatar-circle">
                  <el-avatar :size="100" :src="lawyer.avatar || 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'" />
                </div>
                <h4>{{ lawyer.realName }}</h4>
                <p class="intro">{{ lawyer.remark || '专业律师，经验丰富' }}</p>
                <el-tag type="warning">在手案件: {{ lawyer.caseCount || 0 }}</el-tag>
              </el-card>
            </el-col>
          </el-row>
        </div>

        <!-- 历史咨询记录 -->
        <div class="history-section" v-if="!activeSession">
          <el-divider />
          <div class="history-header">
            <h3>我的咨询历史</h3>
          </div>
          <div class="recent-history">
            <el-empty v-if="chatHistoryList.length === 0" description="暂无咨询记录" />
            <div v-else class="history-timeline">
              <el-timeline>
                  <el-timeline-item
                    v-for="session in chatHistoryList.slice(0, 20)"
                    :key="session.id"
                    :timestamp="formatDate(session.startedAt)">
                  <el-card shadow="hover" class="history-card" @click="selectHistorySession(session)">
                    <div class="history-card-content">
                      <div class="lawyer-info">
                        <span class="lawyer-name">{{ session.lawyerName }} 律师</span>
                        <el-tag size="small" :type="session.status === 'ONLINE' ? 'success' : 'info'">
                          {{ session.status === 'ONLINE' ? '进行中' : '已结束' }}
                        </el-tag>
                      </div>
                      <div class="consultation-info">
                        <div class="action-hint">
                          点击查看对话
                        </div>
                        <div class="duration-info">
                          咨询时长: {{ formatDuration(session.startedAt, session.endedAt) }}
                        </div>
                        <!-- 未读消息红点 -->
                    <div v-if="getSessionUnreadCount(session.id) > 0" class="unread-badge">
                      <el-badge :value="getSessionUnreadCount(session.id)" :max="99">
                        <span></span>
                      </el-badge>
                    </div>
                      </div>
                    </div>
                  </el-card>
                </el-timeline-item>
              </el-timeline>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 管理员/律师角色：显示会话列表 + 聊天窗口 -->
    <div v-else>
      <el-container style="height: calc(100vh - 60px);">
        <!-- 左侧会话列表 -->
        <el-aside width="300px" style="background: #f5f7fa; border-right: 1px solid #ebeef5;">
          <el-scrollbar style="height: 100%;">
            <el-card v-for="session in consultationList" :key="session.id"
                     :class="{ active: currentSession?.id === session.id }"
                     shadow="hover" @click="selectSession(session)">
              <div class="session-info">
                <div class="session-header">
                  <p><strong>{{ session.clientName }}</strong> → <strong>{{ session.lawyerName }}</strong></p>
                    <div v-if="getSessionUnreadCount(session.id) > 0" class="unread-badge">
                      <el-badge :value="getSessionUnreadCount(session.id)" :max="99" v-if="typeof getSessionUnreadCount(session.id) === 'number' && getSessionUnreadCount(session.id) > 0">
                        <span></span>
                      </el-badge>
                    </div>
                </div>
                <div class="session-status">
                  <el-tag :type="session.status === 'ONLINE' ? 'success' : 'danger'">
                    {{ session.status === 'ONLINE' ? '进行中' : '已结束' }}
                  </el-tag>
                  <el-tag v-if="session.hasActiveUser" type="warning" size="small" class="active-indicator">
                    <el-icon><VideoPlay /></el-icon> 在线
                  </el-tag>
                </div>
                <small>{{ formatDate(session.startedAt) }}</small>
              </div>
            </el-card>
          </el-scrollbar>
        </el-aside>

        <!-- 右侧聊天窗口 -->
        <el-main style="position: relative;">
          <!-- 聊天头部 -->
          <div v-if="currentSession" class="chat-header">
            <div class="header-actions">
              <h3>{{ currentSession?.clientName }} 与 {{ currentSession?.lawyerName }} 的咨询</h3>
              <div style="display: flex; gap: 8px;">
                <!-- 一键添加案件按钮（仅律师端显示） -->
                <el-button
                  v-if="userStore.isLawyer() || userStore.isAdmin()"
                  type="primary"
                  size="small"
                  @click="showAddCaseDialog"
                  :icon="DocumentAdd"
                >
                  一键添加案件
                </el-button>
                <el-button
                  v-if="currentSession?.status === 'ONLINE' && hasUnreadMessages"
                  type="success"
                  size="small"
                  @click="markAllAsRead"
                  :disabled="!hasUnreadMessages"
                >
                  一键已读
                </el-button>
                <el-button v-if="(userStore.isAdmin() || userStore.isLawyer())"
                           type="danger" size="small" @click="endConsultation"
                           :disabled="currentSession?.status === 'ENDED'">
                  结束会话
                </el-button>
              </div>
            </div>
          </div>

          <!-- 聊天消息区域 -->
          <div class="chat-messages">
            <el-scrollbar ref="chatScroll" style="height: 100%; padding: 20px;">
              <!-- 自己的消息：内容在左，头像在右 -->
              <div v-for="msg in messages" :key="msg.id || msg.createdAt"
                   v-show="msg.content && msg.content.trim() && msg.senderName">
                <div v-if="msg.senderId === userStore.user?.id" class="my-msg-wrapper">
                  <div class="msg-content-wrapper">
                    <p class="msg-sender">{{ msg.senderName }}</p>
                    <el-card :class="'my-card'">
                      {{ msg.content }}
                      <!-- 发送失败状态显示 -->
                      <div v-if="msg.sendStatus === 'failed'" class="send-status">
                        <el-text type="danger" size="small">发送失败</el-text>
                        <el-button type="danger" size="small" @click="resendMessage(msg)">重发</el-button>
                      </div>
                      <!-- 发送中状态显示 -->
                      <div v-else-if="msg.sendStatus === 'sending'" class="send-status">
                        <el-text type="info" size="small">发送中...</el-text>
                      </div>
                    </el-card>
                    <small class="msg-meta">
                      <span>{{ formatDate(msg.createdAt) }}</span>
                      <span :class="msg.isRead === 1 ? 'read-status' : 'unread-status'">
                        {{ msg.isRead === 1 ? '已读' : '未读' }}
                      </span>
                    </small>
                  </div>
                  <el-avatar
                    :size="40"
                    :src="getAvatarUrl(msg.senderAvatar)"
                    class="msg-avatar">
                    {{ msg.senderName?.charAt(0) || 'U' }}
                  </el-avatar>
                </div>
                <!-- 对方的消息：头像在左，内容在右 -->
                <div v-else class="other-msg-wrapper">
                  <el-avatar
                    :size="40"
                    :src="getAvatarUrl(msg.senderAvatar)"
                    class="msg-avatar">
                    {{ msg.senderName?.charAt(0) || 'U' }}
                  </el-avatar>
                  <div class="msg-content-wrapper">
                    <p class="msg-sender">{{ msg.senderName }}</p>
                    <el-card :class="'other-card'">
                      {{ msg.content }}
                    </el-card>
                    <small class="msg-meta">
                      <span>{{ formatDate(msg.createdAt) }}</span>
                      <span v-if="msg.isRead === 0" class="unread-status">
                        未读
                      </span>
                    </small>
                  </div>
                </div>
              </div>
            </el-scrollbar>
          </div>

          <!-- 固定在底部的输入栏 -->
          <div v-if="currentSession && currentSession.status === 'ONLINE'" class="chat-input-fixed">
            <el-input v-model="newMessage" placeholder="输入消息..." @keyup.enter="sendMessage" clearable>
              <template #append>
                <el-button type="primary" @click="sendMessage">发送</el-button>
              </template>
            </el-input>
          </div>
          <!-- 已结束会话的提示 -->
          <div v-else class="chat-ended-notice">
            <el-alert
              title="该咨询会话已结束"
              description="无法发送新消息，如需继续咨询请发起新的咨询会话"
              type="info"
              :closable="false"
              show-icon>
            </el-alert>
          </div>
        </el-main>
      </el-container>

      <!-- 聊天记录对话框 -->
      <el-dialog
        v-model="chatHistoryVisible"
        title="我的咨询记录"
        width="80%"
        :before-close="closeChatHistory">
        <div v-if="!selectedHistorySession" class="history-list">
          <el-empty v-if="chatHistoryList.length === 0" description="暂无咨询记录" />
          <el-card
            v-else
            v-for="session in chatHistoryList"
            :key="session.id"
            class="history-session-card"
            shadow="hover"
            @click="selectHistorySession(session)">
            <div class="session-header">
              <span class="lawyer-name">{{ session.lawyerName }} 律师</span>
              <el-tag size="small">{{ formatDate(session.startedAt) }}</el-tag>
            </div>
            <div class="session-info">
              咨询时长: {{ formatDuration(session.startedAt, session.endedAt) }}
            </div>
          </el-card>
        </div>

        <div v-else class="history-messages">
          <div class="history-header">
            <el-button type="text" @click="selectedHistorySession = null">← 返回列表</el-button>
            <span class="session-title">与 {{ selectedHistorySession.lawyerName }} 律师的咨询记录</span>
          </div>
          <div class="messages-container">
            <el-empty v-if="historyMessages.length === 0" description="暂无消息记录" />
            <div v-else class="message-item" v-for="msg in historyMessages" :key="msg.id">
              <div class="message-header">
                <span class="sender">{{ msg.senderName }}</span>
                <span class="time">{{ formatDate(msg.createdAt) }}</span>
              </div>
              <div class="message-content">{{ msg.content }}</div>
            </div>
          </div>
        </div>
      </el-dialog>

      <!-- 一键添加案件对话框 -->
      <el-dialog
        v-model="addCaseDialogVisible"
        title="一键添加案件"
        width="600px"
        @close="closeCaseDialog"
      >
        <el-form
          ref="caseFormRef"
          :model="caseForm"
          :rules="caseFormRules"
          label-width="100px"
        >
          <el-form-item label="案件编号" prop="caseNo">
            <el-input
              v-model="caseForm.caseNo"
              placeholder="留空将自动生成"
            />
          </el-form-item>
          <el-form-item label="案件标题" prop="title">
            <el-input
              v-model="caseForm.title"
              placeholder="请输入案件标题"
            />
          </el-form-item>
          <el-form-item label="案件类型" prop="type">
            <el-select
              v-model="caseForm.type"
              placeholder="请选择案件类型"
              style="width: 100%"
            >
              <el-option
                v-for="option in caseTypeOptions"
                :key="option.value"
                :label="option.label"
                :value="option.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="客户姓名">
            <el-input
              :value="currentSession?.clientName || ''"
              disabled
            />
          </el-form-item>
          <el-form-item label="负责律师">
            <el-input
              :value="currentSession?.lawyerName || ''"
              disabled
            />
          </el-form-item>
          <el-form-item label="案件状态" prop="status">
            <el-select
              v-model="caseForm.status"
              style="width: 100%"
            >
              <el-option label="待处理" value="PENDING" />
              <el-option label="处理中" value="PROCESSING" />
              <el-option label="已结案" value="CLOSED" />
              <el-option label="已归档" value="ARCHIVED" />
            </el-select>
          </el-form-item>
          <el-form-item label="案件金额" prop="amount">
            <el-input-number
              v-model="caseForm.amount"
              :min="0"
              :precision="2"
              placeholder="请输入案件金额（元）"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="案件描述" prop="description">
            <el-input
              v-model="caseForm.description"
              type="textarea"
              :rows="4"
              placeholder="请输入案件描述"
            />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="closeCaseDialog">取消</el-button>
          <el-button type="primary" @click="submitCase">创建案件</el-button>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../store'
import api from '../utils/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { VideoPlay, InfoFilled, DocumentAdd } from '@element-plus/icons-vue'
import SockJS from 'sockjs-client'
import Stomp from 'stompjs'

const router = useRouter()
const userStore = useUserStore()

// 客户用：律师列表
const lawyerList = ref([])

// 管理员/律师用：会话列表 + 聊天
const consultationList = ref([])
const currentSession = ref(null)
const messages = ref([])
const newMessage = ref('')
const unreadCount = ref(0)

// 未读消息导航相关（已移除）
const unreadSessions = ref([])

// 客户用：活跃会话提示
const activeSession = ref(null)

// 聊天记录相关
const chatHistoryVisible = ref(false)
const chatHistoryList = ref([])
const selectedHistorySession = ref(null)
const historyMessages = ref([])

// 一键添加案件相关
const addCaseDialogVisible = ref(false)
const caseForm = ref({
  caseNo: '',
  title: '',
  type: '',
  clientId: null,
  lawyerId: null,
  status: 'PENDING',
  amount: null,
  description: ''
})
const caseFormRef = ref(null)
const caseTypeOptions = [
  { label: '合同纠纷', value: '合同纠纷' },
  { label: '劳动争议', value: '劳动争议' },
  { label: '婚姻家庭', value: '婚姻家庭' },
  { label: '房产纠纷', value: '房产纠纷' },
  { label: '交通事故', value: '交通事故' },
  { label: '刑事辩护', value: '刑事辩护' },
  { label: '知识产权', value: '知识产权' },
  { label: '其他', value: '其他' }
]

// 表单验证规则
const caseFormRules = {
  title: [
    { required: true, message: '请输入案件标题', trigger: 'blur' }
  ],
  type: [
    { required: true, message: '请选择案件类型', trigger: 'change' }
  ]
}

// 计算属性：是否有未读消息
const hasUnreadMessages = computed(() => {
  return messages.value.some(msg =>
    msg.senderId !== userStore.user?.id && msg.senderId !== 0 && msg.isRead === 0
  )
})

// 会话未读消息数量映射
const sessionUnreadCounts = ref(new Map())

// 获取会话的未读消息数量
const getSessionUnreadCount = (sessionId) => {
  if (!sessionId) return 0
  const count = sessionUnreadCounts.value.get(sessionId)
  return typeof count === 'number' && count > 0 ? count : 0
}

// WebSocket相关
let stompClient = null
let unreadStompClient = null
let isComponentDestroyed = false

// 等待结束的消息ID（用于检测对方是否已读结束消息）
let pendingEndMessageId = null
const chatScroll = ref(null)

// 定期刷新未读消息数量
let unreadInterval = null
// 律师/管理员端：每 5 秒刷新咨询列表，以便新客户发起的对话实时显示
let consultationListRefreshInterval = null
// 选择会话后 3 秒自动标记已读的定时器
let autoReadTimer = null

// 获取消息的CSS类名
const getMessageClass = (msg) => {
  if (msg.senderId === 0) {
    return 'system-msg' // 系统消息
  }
  return msg.senderId === userStore.user?.id ? 'my-msg' : 'other-msg'
}

// 获取头像URL
const getAvatarUrl = (avatar) => {
  if (!avatar) return ''
  if (avatar.startsWith('http')) {
    return avatar
  }
  return `${api.defaults.baseURL}${avatar}`
}

// 监听来自App.vue的咨询状态变更事件
const handleConsultationStatusChange = (event) => {
  const { type, consultationId, clientName, lawyerName, status } = event.detail

  if (type === 'consultation_ended') {
    console.log('ConsultationPage收到来自App.vue的咨询结束通知:', event.detail)

    // 立即更新consultationList中的状态，不等待fetchConsultations
    if (consultationList.value && consultationList.value.length > 0) {
      const sessionIndex = consultationList.value.findIndex(s => s.id === consultationId)
      if (sessionIndex !== -1) {
        console.log('更新会话状态为ENDED:', consultationId)
        // 直接修改对象属性，Vue会检测到变化
        consultationList.value[sessionIndex].status = 'ENDED'
        consultationList.value[sessionIndex].hasActiveUser = false
        // 强制触发响应式更新
        consultationList.value = [...consultationList.value]
      } else {
        console.log('未找到要更新的会话:', consultationId)
      }
    }

    // 同时调用fetchConsultations确保数据同步
    if (userStore.isLawyer() || userStore.isAdmin()) {
      console.log('刷新咨询列表')
      fetchConsultations()
    }

    // 如果当前正在这个会话中，更新状态但不退出界面
    if (currentSession.value && currentSession.value.id === consultationId) {
      currentSession.value.status = 'ENDED'
      currentSession.value.hasActiveUser = false

      // 断开WebSocket连接
      if (stompClient) stompClient.disconnect()

      // 清理所有临时消息的超时定时器
      messages.value.forEach(msg => {
        if (msg._timeoutId) {
          clearTimeout(msg._timeoutId)
        }
      })

      // 不重置状态，保持在聊天界面
      console.log('会话已结束，保持在聊天界面')
    }
  } else if (type === 'consultation_created') {
    console.log('ConsultationPage收到来自App.vue的咨询创建通知:', event.detail)
    if (userStore.isLawyer() || userStore.isAdmin()) {
      fetchConsultations()
    }
    // 如果是客户，并且是自己创建的咨询，更新activeSession
    if (userStore.isClient() && event.detail.clientName === userStore.user.realName) {
      checkActiveConsultation()
    }
  }
}

// 加载律师列表（客户用）
const fetchLawyers = async () => {
  try {
    const res = await api.get('/api/user/lawyers')
    lawyerList.value = res.data
  } catch (err) {
    console.error('加载律师失败:', err)

    // 如果是权限错误，静默处理
    if (err.response && (err.response.status === 401 || err.response.status === 403)) {
      return
    }

    ElMessage.error('加载律师失败')
  }
}

// 检查客户的活跃会话（客户用）
const checkActiveConsultation = async () => {
  try {
    const res = await api.get('/api/consultation/active')
    const foundActiveSession = res.data
    activeSession.value = foundActiveSession || null
  } catch (err) {
    // 忽略错误
    activeSession.value = null
  }
}

// 客户发起咨询
const initiateConsultation = async (lawyerId) => {
  try {
    console.log('发起咨询 - userStore.user:', userStore.user)
    console.log('发起咨询 - userStore.token:', userStore.token ? '已设置' : '未设置')

    // 检查用户是否已登录
    if (!userStore.user || !userStore.token) {
      ElMessage.error('请先登录')
      router.push('/login')
      return
    }

    // 调用API创建咨询
    const consultationData = {
      lawyerId: lawyerId,
      clientUserId: userStore.user.id
    }

    const res = await api.post('/api/consultation/start', consultationData)
    const newConsultation = res.data

    // 设置当前会话
    currentSession.value = newConsultation

    // 先连接WebSocket
    connectWebSocket(newConsultation.id)

    // 等待WebSocket连接完成（给一点时间）
    await new Promise(resolve => setTimeout(resolve, 500))

    // 自动发送咨询消息
    const initMessage = {
      consultationId: newConsultation.id,
      senderId: userStore.user.id,
      receiverId: lawyerId,
      content: '您好，我现在要发起咨询'
    }

    // 立即在本地显示临时消息
    const tempMessage = {
      ...initMessage,
      senderName: userStore.user.realName || userStore.user.username,
      createdAt: new Date().toISOString(),
      id: null, // 临时消息没有id
      sendStatus: 'sending' // 标记为发送中状态
    }
    messages.value.push(tempMessage)
    scrollToBottom()

    // 通过WebSocket发送到服务器
    if (stompClient && stompClient.connected) {
      stompClient.send(`/app/chat.send/${newConsultation.id}`, {}, JSON.stringify(initMessage))
    }

      // 更新活跃会话状态和历史记录
    await checkActiveConsultation()
    await fetchChatHistory() // 刷新历史记录列表

    ElMessage.success('咨询已发起')
  } catch (err) {
    console.error('发起咨询失败:', err)

    // 根据错误类型显示不同提示
    if (err.response && err.response.status === 403) {
      ElMessage.error('权限不足，请重新登录')
      userStore.logout()
      router.push('/login')
    } else if (err.response && err.response.status === 401) {
      ElMessage.error('登录已过期，请重新登录')
      userStore.logout()
      router.push('/login')
    } else {
      ElMessage.error('发起咨询失败，请重试')
    }
  }
}

// 继续进行中的咨询会话
const resumeConsultation = async () => {
  if (!activeSession.value) return

  currentSession.value = activeSession.value
  messages.value = []
  await fetchMessages(activeSession.value.id)
  connectWebSocket(activeSession.value.id)
  scrollToBottom()

  ElMessage.success(`继续与 ${activeSession.value.lawyerName} 律师的咨询`)
}

// 获取会话未读消息数量
const fetchSessionUnreadCounts = async (sessions) => {
  const counts = new Map()
  for (const session of sessions) {
    try {
      const res = await api.get(`/api/chat/unread-count/${session.id}`)
      counts.set(session.id, res.data.unreadCount || 0)
    } catch (err) {
      console.error(`获取会话${session.id}未读消息数量失败:`, err)
      counts.set(session.id, 0)
    }
  }
  sessionUnreadCounts.value = counts
}

// 加载咨询列表（管理员/律师用）
const fetchConsultations = async () => {
  try {
    const res = await api.get('/api/consultation/list')

    // 对咨询列表进行排序：进行中的会话优先，按最新到最老排序
    const sortedList = res.data.sort((a, b) => {
      // 首先按状态排序：ONLINE 状态的优先
      if (a.status === 'ONLINE' && b.status !== 'ONLINE') return -1
      if (a.status !== 'ONLINE' && b.status === 'ONLINE') return 1

      // 同状态下按时间倒序（最新的在前）
      const timeA = new Date(a.startedAt).getTime()
      const timeB = new Date(b.startedAt).getTime()
      return timeB - timeA
    })

    consultationList.value = sortedList

    // 获取每个会话的未读消息数量（仅律师/管理员）
    if (userStore.isLawyer() || userStore.isAdmin()) {
      await fetchSessionUnreadCounts(sortedList)
    }
  } catch (err) {
    console.error('加载咨询列表失败:', err)

    // 如果是权限错误，静默处理
    if (err.response && (err.response.status === 401 || err.response.status === 403)) {
      return
    }

    ElMessage.error('加载咨询列表失败')
  }
}

// 选择会话（管理员/律师用）
const selectSession = async (session) => {
  if (autoReadTimer) {
    clearTimeout(autoReadTimer)
    autoReadTimer = null
  }
  currentSession.value = session
  messages.value = []
  await fetchMessages(session.id)
  connectWebSocket(session.id)

  // 设置3秒后自动标记消息为已读
  autoReadTimer = setTimeout(async () => {
    if (currentSession.value?.id === session.id && !isComponentDestroyed) {
      console.log('自动标记消息为已读（3秒停留）')
      await markMessagesAsRead(session.id)
    }
  }, 3000)

    // 律师进入会话时立即清除未读计数，然后异步同步到后端
    if ((userStore.isLawyer() || userStore.isAdmin()) && session.id) {
      // 立即更新本地未读计数
      const currentCounts = new Map(sessionUnreadCounts.value)
      currentCounts.set(session.id, 0)
      sessionUnreadCounts.value = currentCounts

      // 异步同步到后端
      markMessagesAsRead(session.id).catch(err => {
        console.error('同步已读状态失败:', err)
        // 如果同步失败，可以选择恢复计数或者重试
      })
    }

  scrollToBottom()
}

// 获取消息列表
const fetchMessages = async (consultationId) => {
  try {
    const res = await api.get(`/api/consultation/messages/${consultationId}`)
    messages.value = res.data.filter(msg => msg.content && msg.content.trim() && msg.senderName)
  } catch (err) {
    ElMessage.error('获取消息记录失败')
  }
}

// 连接WebSocket
const connectWebSocket = (consultationId) => {
  if (stompClient) stompClient.disconnect()

  console.log('正在连接WebSocket...')
  const socket = new SockJS('http://localhost:8080/ws')
  stompClient = Stomp.over(socket)

  stompClient.connect({}, () => {
    console.log('WebSocket连接成功')

    // 广播用户进入聊天事件
    stompClient.send(`/app/chat.user-joined/${consultationId}`, {}, JSON.stringify({
      userId: userStore.user.id,
      userName: userStore.user.realName || userStore.user.username,
      timestamp: new Date().toISOString()
    }))

    // 订阅聊天消息和事件
    stompClient.subscribe(`/topic/chat/${consultationId}`, (msg) => {
      const receivedData = JSON.parse(msg.body)

      // 检查消息类型
      if (receivedData.type === 'message_read') {
        // 消息已读事件 - 更新对应消息的已读状态
        const readMessageIds = receivedData.readMessageIds || []
        readMessageIds.forEach(messageId => {
          const message = messages.value.find(msg => msg.id === messageId)
          if (message) {
            message.isRead = 1
          }
        })
        return
      } else if (receivedData.type === 'user_joined') {
        // 用户加入事件
        console.log('用户加入:', receivedData)
        if (receivedData.userId != userStore.user.id) {
          // 显示用户加入通知
          const joinMessage = {
            id: null,
            senderId: 0, // 系统消息
            senderName: '系统',
            content: `${receivedData.userName} 加入了对话`,
            createdAt: receivedData.timestamp || new Date().toISOString(),
            isRead: 1
          }
          messages.value.push(joinMessage)
          scrollToBottom()

          // 标记消息为已读
          markMessagesAsRead(consultationId)
        }
      } else if (receivedData.type === 'user_left') {
        // 用户离开事件
        console.log('用户离开:', receivedData)
        if (receivedData.userId != userStore.user.id) {
          // 显示用户离开通知
          const leaveMessage = {
            id: null,
            senderId: 0, // 系统消息
            senderName: '系统',
            content: `${receivedData.userName} 离开了对话`,
            createdAt: receivedData.timestamp || new Date().toISOString(),
            isRead: 1
          }
          messages.value.push(leaveMessage)
          scrollToBottom()
        }
      } else {
        // 普通聊天消息
        const receivedMessage = receivedData

          // 查找是否是临时消息的回复
          const tempMessageIndex = messages.value.findIndex(msg =>
            !msg.id && msg.content === receivedMessage.content &&
            msg.senderId === receivedMessage.senderId &&
            msg.consultationId === receivedMessage.consultationId &&
            msg.sendStatus === 'sending' // 只匹配正在发送的临时消息
          )


          if (tempMessageIndex !== -1) {
            // 替换临时消息为真实消息
            const oldMessage = messages.value[tempMessageIndex]
            receivedMessage.sendStatus = 'success' // 直接设置发送状态

            // 使用splice确保Vue能检测到变化
            messages.value.splice(tempMessageIndex, 1, receivedMessage)

            // 清理超时定时器
            if (oldMessage._timeoutId) {
              clearTimeout(oldMessage._timeoutId)
            }
          } else {
            // 检查是否已存在相同消息（防止重复）
            const existingIndex = messages.value.findIndex(msg =>
              msg.id === receivedMessage.id ||
              (msg.content === receivedMessage.content &&
               msg.senderId === receivedMessage.senderId &&
               Math.abs(new Date(msg.createdAt) - new Date(receivedMessage.createdAt)) < 1000) // 1秒内的相同消息
            )

            if (existingIndex === -1) {
              // 添加新消息
              messages.value.push(receivedMessage)
            }
          }

          // 如果是系统消息（senderId为0），显示弹窗提示
          if (receivedMessage.senderId === 0) {
            ElMessage({
              message: receivedMessage.content,
              type: 'info',
              duration: 0, // 永久显示，直到用户关闭
              showClose: true,
              customClass: 'system-message-popup'
            })
          }
        }

        // 如果是接收到的消息且当前用户是接收者，立即标记为已读
        if (receivedMessage.receiverId === userStore.user.id && !isComponentDestroyed) {
          // 同步标记已读，确保实时同步
          markMessagesAsRead(consultationId).catch(err => {
            console.error('标记消息已读失败:', err)
          })
        }

        // 立即滚动到底部，确保实时显示新消息
        scrollToBottom()
    })
  }, (error) => {
    console.error('WebSocket连接失败:', error)
    ElMessage.error('聊天连接失败，请刷新页面重试')

    // 连接失败时，如果是客户且组件未销毁，立即重新检查活跃会话状态
    if (userStore.isClient() && !isComponentDestroyed) {
      // 立即检查，提高响应速度
      checkActiveConsultation().catch(err => {
        console.error('重新检查活跃会话失败:', err)
      })
    }
  })

  // 添加断开连接处理
  stompClient.onclose = () => {
    console.log('WebSocket连接已断开')

    // 断开连接时，如果是客户且组件未销毁，重新检查活跃会话状态
    if (userStore.isClient() && !isComponentDestroyed) {
      // 使用requestAnimationFrame确保在下一帧执行，避免DOM操作冲突
      requestAnimationFrame(() => {
        if (!isComponentDestroyed) {
          checkActiveConsultation().catch(err => {
            console.error('重新检查活跃会话失败:', err)
          })
        }
      })
    }
  }

  stompClient.debug = (str) => {
    console.log('STOMP:', str)
  }
}

// 发送消息
const sendMessage = () => {
  if (!newMessage.value.trim()) return
  if (!currentSession.value) return

  // 检查咨询是否已结束
  if (currentSession.value.status === 'ENDED') {
    ElMessage.warning('该咨询已结束，无法发送新消息')
    return
  }

  const message = {
    consultationId: currentSession.value.id,
    senderId: userStore.user.id,
    receiverId: userStore.isClient() ? currentSession.value.lawyerId : currentSession.value.clientUserId,
    content: newMessage.value
  }

  // 立即在本地显示临时消息（不设置id，避免与服务器消息重复）
  const tempMessage = {
    ...message,
    senderName: userStore.user.realName || userStore.user.username,
    createdAt: new Date().toISOString(),
    id: null, // 临时消息没有id
    sendStatus: 'sending' // 发送状态
  }
  messages.value.push(tempMessage)
  scrollToBottom()

  // 通过WebSocket发送到服务器
  try {
    stompClient.send(`/app/chat.send/${currentSession.value.id}`, {}, JSON.stringify(message))

    // 设置超时，如果15秒内没有收到服务器响应，则标记为发送失败
    const timeoutId = setTimeout(() => {
      const tempMessageIndex = messages.value.findIndex(msg =>
        msg.id === null &&
        msg.senderId === tempMessage.senderId &&
        msg.content === tempMessage.content &&
        msg.createdAt === tempMessage.createdAt
      )
      if (tempMessageIndex !== -1) {
        // 标记消息为发送失败状态
        messages.value[tempMessageIndex].sendStatus = 'failed'
        console.log('消息发送超时，标记为失败状态')

        // 显示重发选项
        ElMessage({
          message: '消息发送失败，是否重发？',
          type: 'warning',
          duration: 0,
          showClose: true,
          customClass: 'message-send-failed'
        })
      }
    }, 15000) // 增加到15秒

    // 存储超时ID，用于后续清理
    tempMessage._timeoutId = timeoutId

  } catch (error) {
    console.error('WebSocket发送失败:', error)
    // 立即移除临时消息
    const tempMessageIndex = messages.value.findIndex(msg =>
      msg.id === null &&
      msg.senderId === tempMessage.senderId &&
      msg.content === tempMessage.content
    )
    if (tempMessageIndex !== -1) {
      messages.value.splice(tempMessageIndex, 1)
    }
    ElMessage.error('消息发送失败，请检查网络连接')
  }

  newMessage.value = ''
}

// 重发消息
const resendMessage = async (failedMessage) => {
  try {
    // 重置消息状态
    failedMessage.sendStatus = 'sending'

    // 重新发送消息
    const message = {
      consultationId: failedMessage.consultationId,
      senderId: failedMessage.senderId,
      receiverId: failedMessage.receiverId,
      content: failedMessage.content
    }

    // 通过WebSocket发送到服务器
    if (stompClient && stompClient.connected) {
      stompClient.send(`/app/chat.send/${currentSession.value.id}`, {}, JSON.stringify(message))

      // 设置新的超时
      const timeoutId = setTimeout(() => {
        const tempMessageIndex = messages.value.findIndex(msg =>
          msg.content === failedMessage.content &&
          msg.senderId === failedMessage.senderId &&
          msg.sendStatus === 'sending'
        )
        if (tempMessageIndex !== -1) {
          messages.value[tempMessageIndex].sendStatus = 'failed'
          ElMessage.warning('消息重发失败，请检查网络连接')
        }
      }, 15000)

      // 存储超时ID
      failedMessage._timeoutId = timeoutId
    } else {
      ElMessage.error('连接已断开，无法重发消息')
      failedMessage.sendStatus = 'failed'
    }
  } catch (error) {
    console.error('重发消息失败:', error)
    ElMessage.error('重发消息失败，请重试')
    failedMessage.sendStatus = 'failed'
  }
}

// 结束会话
const endConsultation = async () => {
  if (currentSession.value?.status === 'ENDED') {
    return
  }
  // 显示确认弹窗
  try {
    await ElMessageBox.confirm(
      '确定要结束当前咨询会话吗？结束后将无法继续发送消息。',
      '结束咨询确认',
      {
        confirmButtonText: '确定结束',
        cancelButtonText: '取消',
        type: 'warning',
        customClass: 'consultation-end-dialog'
      }
    )
  } catch {
    // 用户点击了取消
    return
  }

  try {
    // 先发送结束咨询的消息
    const endMessage = {
      consultationId: currentSession.value.id,
      senderId: userStore.user.id,
      receiverId: userStore.isClient() ? currentSession.value.lawyerId : currentSession.value.clientUserId,
      content: '本人已明确，结束本次咨询'
    }

    // 立即在本地显示临时消息（senderName由后端统一设置）
    const tempEndMessage = {
      ...endMessage,
      senderName: userStore.user.realName || userStore.user.username, // 临时显示用
      createdAt: new Date().toISOString(),
      id: null, // 临时消息没有id
      sendStatus: 'sending' // 标记为发送中状态，与普通消息保持一致
    }
    messages.value.push(tempEndMessage)
    scrollToBottom()

    // 通过WebSocket发送到服务器
    if (stompClient && stompClient.connected) {
      stompClient.send(`/app/chat.send/${currentSession.value.id}`, {}, JSON.stringify(endMessage))
    }

    // 等待10秒，确保对方客户端有足够时间收到并显示消息
    ElMessage.info('正在发送结束消息，请稍候...')
    await new Promise(resolve => setTimeout(resolve, 10000))

    // 现在结束咨询
    await api.post(`/api/consultation/end/${currentSession.value.id}`)

    // 更新会话状态为已结束
    currentSession.value.status = 'ENDED'
    currentSession.value.hasActiveUser = false

    // 断开WebSocket连接（会话已结束）
    if (stompClient && stompClient.connected) {
      stompClient.send(`/app/chat.user-left/${currentSession.value.id}`, {}, JSON.stringify({
        userId: userStore.user.id,
        userName: userStore.user.realName || userStore.user.username,
        timestamp: new Date().toISOString()
      }))
      stompClient.disconnect()
    }

    // 清理所有临时消息的超时定时器
    messages.value.forEach(msg => {
      if (msg._timeoutId) {
        clearTimeout(msg._timeoutId)
      }
    })

    ElMessage.success('咨询已结束')

    // 如果是客户，清除活跃会话状态并刷新历史记录
    if (userStore.isClient()) {
      activeSession.value = null
      await fetchChatHistory() // 刷新历史记录
    } else {
      // 如果是管理员/律师，刷新会话列表
      fetchConsultations()
    }
  } catch (err) {
    ElMessage.error('结束咨询失败，请重试')
  }
}

// 格式化时间
const formatDate = (date) => {
  if (!date) return ''
  return new Date(date).toLocaleString()
}

// 格式化咨询时长
const formatDuration = (startTime, endTime) => {
  if (!startTime) return ''
  if (!endTime) return '进行中'
  
  const start = new Date(startTime)
  const end = new Date(endTime)
  const duration = end - start

  if (duration <= 0) return '0分钟'

  const minutes = Math.floor(duration / (1000 * 60))
  const hours = Math.floor(minutes / 60)
  const remainingMinutes = minutes % 60

  if (hours > 0) {
    return `${hours}小时${remainingMinutes}分钟`
  } else {
    return `${remainingMinutes}分钟`
  }
}

// 滚动到底部
const scrollToBottom = () => {
  nextTick(() => {
    if (chatScroll.value) {
      chatScroll.value.wrap.scrollTop = chatScroll.value.wrap.scrollHeight
    }
  })
}

// 获取聊天历史记录（用于客户主页显示）
const fetchChatHistory = async () => {
  try {
    const res = await api.get('/api/consultation/list')
    let consultations = res.data || []

    // 对咨询历史记录进行排序：按最新到最老排序
    consultations = consultations.sort((a, b) => {
      const timeA = new Date(a.startedAt).getTime()
      const timeB = new Date(b.startedAt).getTime()
      return timeB - timeA // 最新的在前
    })

    chatHistoryList.value = consultations
    console.log('获取到客户历史记录:', consultations.length, '条')

    // 为客户的历史记录获取未读消息数量
    if (userStore.isClient() && consultations.length > 0) {
      await fetchSessionUnreadCounts(consultations)
    }
  } catch (err) {
    console.error('获取历史记录失败:', err)
    // 不显示错误提示，避免干扰用户体验
  }
}

// 查看详细聊天记录
const showChatHistory = async () => {
  try {
    console.log('开始获取聊天记录...')
    // 如果还没有数据，重新获取
    if (chatHistoryList.value.length === 0) {
      await fetchChatHistory()
    }
    chatHistoryVisible.value = true
    console.log('聊天记录对话框已打开')
  } catch (err) {
    console.error('获取聊天记录失败:', err)
    ElMessage.error('获取聊天记录失败，请稍后重试')
  }
}

// 选择历史会话
const selectHistorySession = async (session) => {
  console.log('点击历史会话:', session)
  console.log('会话状态:', session.status)

  // 无论会话状态如何，都进入聊天界面查看消息
  console.log('进入会话聊天界面')

  // 立即设置状态，让界面切换
  currentSession.value = session
  if (session.status === 'ONLINE') {
    activeSession.value = session // 只对进行中的会话更新活跃状态
  }
  console.log('设置currentSession后:', !!currentSession.value)

  // 关闭历史记录对话框
  chatHistoryVisible.value = false

  // 异步加载数据
  try {
    messages.value = []
    await fetchMessages(session.id)
    console.log('获取消息成功，消息数量:', messages.value.length)

    // 只对进行中的会话连接WebSocket
    if (session.status === 'ONLINE') {
      connectWebSocket(session.id)
    }

    // 滚动到底部
    await nextTick()
    scrollToBottom()

  } catch (error) {
    console.error('加载聊天数据失败:', error)
    ElMessage.error('进入聊天界面失败，请重试')

    // 失败时重置状态
    currentSession.value = null
    if (session.status === 'ONLINE') {
      activeSession.value = null
    }
  }
}

// 关闭聊天记录对话框
const closeChatHistory = () => {
  chatHistoryVisible.value = false
  selectedHistorySession.value = null
  historyMessages.value = []
}

// 获取未读消息数量
const fetchUnreadCount = async () => {
  if (!userStore.user?.id) return

  try {
    const res = await api.get(`/api/consultation/unread-count/${userStore.user.id}`)
    unreadCount.value = res.data.unreadCount || 0
  } catch (err) {
    console.error('获取未读消息数量失败:', err)

    // 如果是权限错误，静默处理（因为响应拦截器会处理跳转）
    if (err.response && (err.response.status === 401 || err.response.status === 403)) {
      // 不显示错误消息，由响应拦截器处理
      return
    }

    // 其他错误才显示
    ElMessage.error('获取未读消息数量失败')
  }
}

// 获取未读消息会话列表
const fetchUnreadSessions = async () => {
  try {
    const userId = userStore.user.id
    const res = await api.get(`/api/consultation/unread-sessions/${userId}`)
    unreadSessions.value = res.data || []
  } catch (err) {
    console.error('获取未读消息会话列表失败:', err)

    // 如果是权限错误，静默处理
    if (err.response && (err.response.status === 401 || err.response.status === 403)) {
      return
    }

    ElMessage.error('获取未读消息会话列表失败')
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

    // 监听咨询状态更新事件
    unreadStompClient.subscribe(`/topic/consultation/${userStore.user.id}`, (msg) => {
      const eventData = JSON.parse(msg.body)

      if (eventData.type === 'consultation_status_update') {
        // 咨询状态更新
        console.log('ConsultationPage收到咨询状态更新:', eventData)

        // 不显示全局状态变化通知，只在对话框内显示
      } else if (eventData.type === 'new_consultation_request') {
        // 新的咨询请求（仅律师收到）
        if (userStore.isLawyer()) {
          console.log('ConsultationPage收到新的咨询请求:', eventData)

          // 显示弹窗通知
          ElMessage({
            message: eventData.message,
            type: 'success',
            duration: 5000, // 显示5秒
            showClose: true,
            customClass: 'new-consultation-notification'
          })
        }
      } else if (eventData.type === 'consultation_ended') {
        // 咨询已结束：更新当前会话状态，使另一方的「结束咨询」按钮立即禁用
        console.log('ConsultationPage收到咨询结束通知:', eventData)
        const consultationId = eventData.consultationId
        if (consultationList.value?.length > 0 && consultationId != null) {
          const sessionIndex = consultationList.value.findIndex(s => s.id === consultationId)
          if (sessionIndex !== -1) {
            consultationList.value[sessionIndex].status = 'ENDED'
            consultationList.value[sessionIndex].hasActiveUser = false
            consultationList.value = [...consultationList.value]
          }
        }
        if (currentSession.value?.id === consultationId) {
          currentSession.value.status = 'ENDED'
          currentSession.value.hasActiveUser = false
          if (stompClient?.connected) stompClient.disconnect()
          messages.value.forEach(msg => {
            if (msg._timeoutId) clearTimeout(msg._timeoutId)
          })
        }
        ElMessage.warning(`咨询已结束！与 ${eventData.lawyerName || eventData.clientName || '对方'} 的咨询会话已被结束`)
      } else if (eventData.type === 'consultation_created') {
        // 新的咨询创建事件
        console.log('ConsultationPage收到咨询创建通知:', eventData)
      }
    })

    // 管理员额外监听所有咨询更新
    if (userStore.isAdmin()) {
      unreadStompClient.subscribe('/topic/admin/consultation-updates', (msg) => {
        const eventData = JSON.parse(msg.body)

        if (eventData.type === 'consultation_ended') {
          console.log('ConsultationPage管理员收到咨询结束通知:', eventData)
          const consultationId = eventData.consultationId
          if (consultationList.value?.length > 0 && consultationId != null) {
            const sessionIndex = consultationList.value.findIndex(s => s.id === consultationId)
            if (sessionIndex !== -1) {
              consultationList.value[sessionIndex].status = 'ENDED'
              consultationList.value[sessionIndex].hasActiveUser = false
              consultationList.value = [...consultationList.value]
            }
          }
          if (currentSession.value?.id === consultationId) {
            currentSession.value.status = 'ENDED'
            currentSession.value.hasActiveUser = false
            if (stompClient?.connected) stompClient.disconnect()
            messages.value.forEach(msg => {
              if (msg._timeoutId) clearTimeout(msg._timeoutId)
            })
          }
          ElMessage.info(`咨询结束通知：${eventData.clientName} 与 ${eventData.lawyerName} 的咨询已结束`)
        } else if (eventData.type === 'consultation_created') {
          console.log('ConsultationPage管理员收到咨询创建通知:', eventData)
          ElMessage.info(`新咨询通知：客户 ${eventData.clientName} 向律师 ${eventData.lawyerName} 发起了咨询`)
        }
      })
    }
  })
}

// 标记消息为已读
const markMessagesAsRead = async (consultationId) => {
  try {
    const res = await api.post(`/api/consultation/mark-read/${consultationId}`)
    // 更新本地消息状态
    messages.value.forEach(msg => {
      if (msg.senderId !== userStore.user.id) {
        msg.isRead = 1
      }
    })

    // 获取最新的未读消息总数并通知App.vue更新
    if (userStore.user?.id) {
      try {
        const unreadRes = await api.get(`/api/consultation/unread-count/${userStore.user.id}`)
        const newUnreadCount = unreadRes.data.unreadCount || 0

        // 触发事件通知App.vue更新未读消息数量
        window.dispatchEvent(new CustomEvent('unread-count-updated', {
          detail: { unreadCount: newUnreadCount }
        }))
      } catch (unreadErr) {
        console.error('获取最新未读消息数量失败:', unreadErr)
      }
    }
  } catch (err) {
    console.error('标记消息已读失败:', err)
  }
}

// 一键已读当前会话
const markAllAsRead = async () => {
  if (!currentSession.value) return

  try {
    await markMessagesAsRead(currentSession.value.id)
    ElMessage.success('已标记所有消息为已读')
  } catch (err) {
    ElMessage.error('标记已读失败')
  }
}

// 全局已读所有会话
const markAllSessionsAsRead = async () => {
  try {
    const res = await api.post('/api/consultation/mark-all-read')
    unreadCount.value = 0
    unreadSessions.value = []
    ElMessage.success('已标记所有会话消息为已读')
  } catch (err) {
    ElMessage.error('全局标记已读失败')
  }
}

// 显示添加案件对话框
const showAddCaseDialog = async () => {
  if (!currentSession.value) {
    ElMessage.warning('请先选择一个咨询会话')
    return
  }

  // 如果currentSession没有clientId，需要从后端获取完整的会话信息
  let clientId = currentSession.value.clientId
  if (!clientId && currentSession.value.id) {
    try {
      const res = await api.get(`/api/consultation/${currentSession.value.id}`)
      if (res.data && res.data.clientId) {
        clientId = res.data.clientId
      }
    } catch (err) {
      console.error('获取会话详情失败:', err)
      ElMessage.error('获取会话信息失败，无法创建案件')
      return
    }
  }

  // 自动填充客户和律师信息
  caseForm.value = {
    caseNo: '', // 可以留空，后端可以自动生成
    title: '',
    type: '',
    clientId: clientId, // 从会话获取客户ID
    lawyerId: currentSession.value.lawyerId, // 从会话获取律师ID
    status: 'PENDING',
    amount: null,
    description: ''
  }

  addCaseDialogVisible.value = true
}

// 提交案件创建
const submitCase = async () => {
  if (!caseFormRef.value) return

  try {
    await caseFormRef.value.validate()
  } catch (err) {
    return
  }

  try {
    // 生成案件编号（如果为空）
    if (!caseForm.value.caseNo) {
      const now = new Date()
      const year = now.getFullYear()
      const month = String(now.getMonth() + 1).padStart(2, '0')
      const day = String(now.getDate()).padStart(2, '0')
      const random = Math.floor(Math.random() * 1000).toString().padStart(3, '0')
      caseForm.value.caseNo = `CASE${year}${month}${day}${random}`
    }

    const response = await api.post('/api/cases', caseForm.value)
    
    if (response.data === 'success') {
      ElMessage.success('案件创建成功！')
      addCaseDialogVisible.value = false
      
      // 重置表单
      caseForm.value = {
        caseNo: '',
        title: '',
        type: '',
        clientId: null,
        lawyerId: null,
        status: 'PENDING',
        amount: null,
        description: ''
      }
    } else {
      ElMessage.error('案件创建失败，请重试')
    }
  } catch (error) {
    console.error('创建案件失败:', error)
    const errorMsg = error.response?.data?.message || error.message || '创建案件失败，请重试'
    ElMessage.error(errorMsg)
  }
}

// 关闭案件对话框
const closeCaseDialog = () => {
  addCaseDialogVisible.value = false
  // 重置表单
  caseForm.value = {
    caseNo: '',
    title: '',
    type: '',
    clientId: null,
    lawyerId: null,
    status: 'PENDING',
    amount: null,
    description: ''
  }
  if (caseFormRef.value) {
    caseFormRef.value.resetFields()
  }
}

// 跳转到下一个未读会话
const navigateToNextUnread = async () => {
  if (unreadSessions.value.length === 0) {
    ElMessage.info('没有未读消息')
    return
  }

  navigatingUnread.value = true

  try {
    // 找到第一个未读会话
    const nextSession = unreadSessions.value[0]

    if (userStore.isClient()) {
      // 客户：如果是活跃会话，直接跳转；否则显示提示
      if (activeSession.value && activeSession.value.id === nextSession.id) {
        await resumeConsultation()
        // 跳转后自动标记为已读
        await new Promise(resolve => setTimeout(resolve, 1000)) // 等待界面切换完成
        await markAllAsRead()
      } else {
        ElMessage.info('未读消息来自已结束的咨询会话')
      }
    } else {
      // 管理员/律师：直接选择会话
      await selectSession(nextSession)
      // 跳转后自动标记为已读
      await new Promise(resolve => setTimeout(resolve, 1000)) // 等待界面切换完成
      await markAllAsRead()
    }
  } catch (err) {
    ElMessage.error('跳转失败')
  } finally {
    navigatingUnread.value = false
  }
}

// 点击页面标记已读的事件处理函数
const handlePageClick = async (event) => {
  // 只有在有当前会话且有未读消息时才触发
  if (currentSession.value && hasUnreadMessages.value && !isComponentDestroyed) {
    console.log('页面点击，标记消息为已读')
    await markMessagesAsRead(currentSession.value.id)
  }
}

onMounted(async () => {
  // 监听来自App.vue的咨询状态变更事件
  window.addEventListener('consultation-status-changed', handleConsultationStatusChange)

  // 连接未读消息监听WebSocket（所有用户类型）
  connectUnreadWebSocket()

  if (userStore.isClient()) {
    // 客户显示律师选择界面，并检查是否有活跃会话用于提示
    await checkActiveConsultation()
    fetchLawyers()
    // 获取历史咨询记录
    await fetchChatHistory()
    // 客户也需要获取未读消息数量
    fetchUnreadCount()
    fetchUnreadSessions()

    // 每30秒刷新一次未读消息数量和会话列表
    unreadInterval = setInterval(() => {
      fetchUnreadCount()
      fetchUnreadSessions()
    }, 30000)
  } else {
    fetchConsultations()
    fetchUnreadCount()  // 获取未读消息数量
    fetchUnreadSessions()  // 获取未读消息会话列表

    // 每 5 秒刷新咨询列表，客户发起新咨询后律师端无需手动刷新即可看到
    consultationListRefreshInterval = setInterval(() => {
      fetchConsultations()
    }, 5000)

    // 每30秒刷新一次未读消息数量和会话列表
    unreadInterval = setInterval(() => {
      fetchUnreadCount()
      fetchUnreadSessions()
    }, 30000)
  }

  // 添加页面点击事件监听器
  document.addEventListener('click', handlePageClick)
})

onUnmounted(() => {
  // 标记组件已销毁
  isComponentDestroyed = true

  // 移除事件监听器
  window.removeEventListener('consultation-status-changed', handleConsultationStatusChange)
  document.removeEventListener('click', handlePageClick)

  // 清理所有响应式数据，防止内存泄漏
  currentSession.value = null
  messages.value = []
  newMessage.value = ''
  activeSession.value = null
  chatHistoryList.value = []
  historyMessages.value = []
  sessionUnreadCounts.value = new Map()

  // 在页面卸载前发送用户离开事件
  if (stompClient && stompClient.connected && currentSession.value) {
    stompClient.send(`/app/chat.user-left/${currentSession.value.id}`, {}, JSON.stringify({
      userId: userStore.user.id,
      userName: userStore.user.realName || userStore.user.username,
      timestamp: new Date().toISOString()
    }))
  }
  if (stompClient) stompClient.disconnect()
  if (unreadStompClient) unreadStompClient.disconnect()
  if (unreadInterval) clearInterval(unreadInterval)
  if (consultationListRefreshInterval) clearInterval(consultationListRefreshInterval)
  if (autoReadTimer) clearTimeout(autoReadTimer)
})
</script>

<style scoped>
.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.unread-badge {
  margin-left: auto;
}

.active-session-notice {
  padding: 20px;
  padding-bottom: 0;
}

.lawyer-selection {
  padding: 20px;
}

.lawyer-card {
  text-align: center;
  margin-bottom: 20px;
  cursor: pointer;
  transition: transform 0.2s;
}

.lawyer-card:hover {
  transform: translateY(-5px);
}

.avatar-circle {
  margin-bottom: 15px;
}

.lawyer-card h4 {
  margin: 10px 0 5px 0;
  color: #409EFF;
}

.lawyer-card .intro {
  color: #666;
  font-size: 14px;
  margin-bottom: 10px;
}

.chat-history-section {
  margin-top: 30px;
  text-align: center;
}

.chat-history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.chat-header {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 60px;
  border-bottom: 1px solid #ebeef5;
  background: #fff;
  z-index: 10;
  padding: 0 20px;
  display: flex;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.chat-messages {
  position: absolute;
  top: 60px;
  bottom: 140px; /* 留出更多空间给输入框，避免遮挡消息 */
  left: 0;
  right: 0;
  overflow: hidden;
  padding-bottom: 20px; /* 额外padding确保最后的消息不被遮挡 */
}

.chat-input-fixed {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 120px; /* 增加输入框高度 */
  border-top: 1px solid #ebeef5;
  background: #fff;
  padding: 15px; /* 增加内边距 */
  z-index: 10;
}

.chat-ended-notice {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  border-top: 1px solid #ebeef5;
  background: #fff;
  padding: 15px;
  z-index: 10;
}

.my-msg, .other-msg, .system-msg {
  margin-bottom: 20px;
  padding: 0 15px;
}

.my-msg-wrapper {
  display: flex;
  align-items: flex-start;
  justify-content: flex-end;
  margin-bottom: 20px;
  padding: 0 15px;
  gap: 12px;
}

.other-msg-wrapper {
  display: flex;
  align-items: flex-start;
  justify-content: flex-start;
  margin-bottom: 20px;
  padding: 0 15px;
  gap: 12px;
}

.msg-avatar {
  flex-shrink: 0;
  border: 2px solid var(--border-color);
  box-shadow: var(--shadow-sm);
  align-self: flex-start; /* 头像始终顶部对齐 */
}

.msg-content-wrapper {
  display: flex;
  flex-direction: column;
  max-width: 70%;
  min-width: 0; /* 允许内容收缩 */
  word-wrap: break-word;
  word-break: break-word;
}

.my-msg-wrapper .msg-content-wrapper {
  align-items: flex-end;
}

.other-msg-wrapper .msg-content-wrapper {
  align-items: flex-start;
}

.my-msg {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.other-msg {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.system-msg {
  display: flex;
  justify-content: center;
}

.msg-sender {
  font-size: 12px;
  color: #666;
  margin-bottom: 4px;
  font-weight: 500;
}

.my-card {
  background: #67C23A;
  color: white;
  max-width: 100%;
  border: none;
  border-radius: 18px 18px 4px 18px;
  padding: 10px 14px;
  word-wrap: break-word;
  word-break: break-word;
  white-space: normal;
  overflow-wrap: break-word;
  overflow: visible;
}

.my-card :deep(.el-card__body) {
  padding: 0;
  word-wrap: break-word;
  word-break: break-word;
  white-space: normal;
  overflow-wrap: break-word;
  overflow: visible;
}

.other-card {
  background: white;
  color: #333;
  max-width: 100%;
  border: 1px solid #e4e7ed;
  border-radius: 18px 18px 18px 4px;
  padding: 10px 14px;
  word-wrap: break-word;
  word-break: break-word;
  white-space: normal;
  overflow-wrap: break-word;
  overflow: visible;
}

.other-card :deep(.el-card__body) {
  padding: 0;
  word-wrap: break-word;
  word-break: break-word;
  white-space: normal;
  overflow-wrap: break-word;
  overflow: visible;
}

.msg-meta {
  display: flex;
  align-items: center;
  margin-top: 6px;
  font-size: 11px;
  color: #999;
  gap: 8px;
}

.my-msg .msg-meta {
  justify-content: flex-end;
}

.other-msg .msg-meta {
  justify-content: flex-start;
}

.read-status {
  color: #67c23a;
  font-size: 11px;
  font-weight: 500;
}

.unread-status {
  color: #f56c6c;
  font-size: 11px;
  font-weight: 500;
}

.session-info p {
  margin: 0 0 8px 0;
  font-size: 14px;
}

.session-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.unread-badge {
  flex-shrink: 0;
}

.unread-badge .el-badge {
  --el-badge-size: 16px;
}

.unread-badge .el-badge__content {
  font-size: 10px;
  padding: 2px 4px;
}

.session-status {
  display: flex;
  align-items: center;
  gap: 8px;
}

.active-indicator {
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0% { opacity: 1; }
  50% { opacity: 0.5; }
  100% { opacity: 1; }
}

/* 新咨询通知样式 */
.new-consultation-notification {
  background: linear-gradient(135deg, #67C23A, #85ce61) !important;
  border-color: #67C23A !important;
  color: white !important;
}

.new-consultation-notification .el-message__content {
  font-weight: bold;
  font-size: 16px;
}

/* 确认弹窗样式 */
.consultation-confirm-dialog .el-messagebox__message {
  font-size: 16px;
  color: #409EFF;
}

.consultation-end-dialog .el-messagebox__message {
  font-size: 16px;
  color: #F56C6C;
}

/* 聊天记录样式 */
.history-list {
  max-height: 400px;
  overflow-y: auto;
}

.history-session-card {
  margin-bottom: 10px;
  cursor: pointer;
  transition: all 0.3s;
}

.history-session-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.history-messages {
  height: 500px;
  display: flex;
  flex-direction: column;
}

.history-header {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 10px;
  border-bottom: 1px solid #ebeef5;
}

.session-title {
  margin-left: 20px;
  font-weight: bold;
  color: #409EFF;
}

.message-item {
  margin-bottom: 15px;
  padding: 10px;
  background: #f8f9fa;
  border-radius: 6px;
}

.message-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 5px;
}

.sender {
  font-weight: bold;
  color: #409EFF;
  font-size: 14px;
}

.time {
  color: #999;
  font-size: 12px;
}

.message-content {
  color: #333;
  line-height: 1.5;
}

/* 历史记录样式 */
.history-section {
  margin-top: 30px;
}

.history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.history-header h3 {
  margin: 0;
  color: #409EFF;
}

.recent-history {
  max-height: 400px;
  overflow-y: auto;
}

.history-timeline .el-timeline-item__content {
  padding-bottom: 20px;
}

.history-card {
  cursor: pointer;
  transition: all 0.3s;
}

.history-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.history-card-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.lawyer-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.lawyer-name {
  font-weight: 500;
  color: #409EFF;
}

.consultation-info {
  color: #666;
  font-size: 14px;
}

.action-hint {
  color: #409EFF;
  font-weight: 500;
  font-size: 13px;
}

.duration-info {
  color: #666;
  font-size: 12px;
  margin-top: 4px;
}

/* 消息发送状态样式 */
.send-status {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid #f0f0f0;
}

  .send-status .el-text {
    flex: 1;
  }

  /* 系统消息样式 */
  .system-message-center {
    display: flex;
    justify-content: center;
    margin: 10px 0;
  }

  .system-message-box {
    display: flex;
    align-items: center;
    gap: 8px;
    background: #f5f5f5;
    border: 1px solid #e0e0e0;
    border-radius: 6px;
    padding: 8px 12px;
    color: #666;
    font-size: 14px;
    max-width: 400px;
  }

  .system-icon {
    color: #909399;
    font-size: 16px;
  }

</style>