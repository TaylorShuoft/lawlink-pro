<template>
  <div class="page-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="page-header-content">
        <div class="page-header-left">
          <h1 class="page-title">
            <el-icon class="page-title-icon"><User /></el-icon>
            个人中心
          </h1>
          <p class="page-subtitle">管理您的个人信息和账户设置</p>
        </div>
      </div>
    </div>

    <el-row :gutter="24">
      <!-- 左侧：头像和基本信息 -->
      <el-col :span="8">
        <el-card class="unified-card profile-card">
          <div class="avatar-section">
            <el-upload
              class="avatar-uploader"
              :http-request="customUpload"
              :show-file-list="false"
              :before-upload="beforeAvatarUpload">
              <el-avatar
                :size="120"
                :src="avatarUrl"
                :key="userInfo?.avatar || userStore.user?.avatar"
                class="profile-avatar"
                @error="() => console.error('头像加载失败:', avatarUrl)">
                {{ userInfo?.realName?.charAt(0) || userInfo?.username?.charAt(0) || 'U' }}
              </el-avatar>
              <div class="avatar-overlay">
                <el-icon :size="24"><Camera /></el-icon>
                <span>更换头像</span>
              </div>
            </el-upload>
            <h3 class="profile-name">{{ userInfo?.realName || userInfo?.username || '用户' }}</h3>
            <el-tag :type="getRoleTagType(userInfo?.role)" size="large" class="role-tag">
              {{ getRoleName(userInfo?.role) }}
            </el-tag>
          </div>

          <el-divider />

          <div class="profile-stats">
            <div class="stat-item">
              <el-icon class="stat-icon"><User /></el-icon>
              <div class="stat-content">
                <div class="stat-label">用户名</div>
                <div class="stat-value">{{ userInfo?.username || '-' }}</div>
              </div>
            </div>
            <div class="stat-item">
              <el-icon class="stat-icon"><Phone /></el-icon>
              <div class="stat-content">
                <div class="stat-label">手机号</div>
                <div class="stat-value">{{ userInfo?.phone || '未设置' }}</div>
              </div>
            </div>
            <div class="stat-item">
              <el-icon class="stat-icon"><Message /></el-icon>
              <div class="stat-content">
                <div class="stat-label">邮箱</div>
                <div class="stat-value">{{ userInfo?.email || '未设置' }}</div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：编辑信息 -->
      <el-col :span="16">
        <el-card class="unified-card">
          <template #header>
            <div class="unified-card-header">
              <el-icon class="unified-card-icon"><Edit /></el-icon>
              <span class="unified-card-title">编辑个人信息</span>
            </div>
          </template>

          <el-form
            :model="form"
            :rules="rules"
            ref="profileForm"
            label-width="100px"
            class="profile-form">
            <el-form-item label="真实姓名" prop="realName">
              <el-input
                v-model="form.realName"
                placeholder="请输入真实姓名"
                maxlength="20"
                show-word-limit>
              </el-input>
            </el-form-item>

            <el-form-item label="手机号" prop="phone">
              <el-input
                v-model="form.phone"
                placeholder="请输入手机号"
                maxlength="11">
              </el-input>
            </el-form-item>

            <el-form-item label="邮箱" prop="email">
              <el-input
                v-model="form.email"
                placeholder="请输入邮箱地址"
                type="email">
              </el-input>
            </el-form-item>

            <el-form-item>
              <el-button
                type="primary"
                @click="updateProfile"
                :loading="saving"
                size="large">
                <el-icon><Check /></el-icon>
                保存修改
              </el-button>
              <el-button @click="resetForm" size="large">
                <el-icon><Refresh /></el-icon>
                重置
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <!-- 修改密码 -->
        <el-card class="unified-card" style="margin-top: 24px;">
          <template #header>
            <div class="unified-card-header">
              <el-icon class="unified-card-icon"><Lock /></el-icon>
              <span class="unified-card-title">修改密码</span>
            </div>
          </template>

          <el-form
            :model="passwordForm"
            :rules="passwordRules"
            ref="passwordForm"
            label-width="100px"
            class="profile-form">
            <el-form-item label="当前密码" prop="oldPassword">
              <el-input
                v-model="passwordForm.oldPassword"
                type="password"
                placeholder="请输入当前密码"
                show-password>
              </el-input>
            </el-form-item>

            <el-form-item label="新密码" prop="newPassword">
              <el-input
                v-model="passwordForm.newPassword"
                type="password"
                placeholder="请输入新密码（至少6位）"
                show-password>
              </el-input>
            </el-form-item>

            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input
                v-model="passwordForm.confirmPassword"
                type="password"
                placeholder="请再次输入新密码"
                show-password>
              </el-input>
            </el-form-item>

            <el-form-item>
              <el-button
                type="primary"
                @click="updatePassword"
                :loading="changingPassword"
                size="large">
                <el-icon><Lock /></el-icon>
                修改密码
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { useUserStore } from '../store'
import api from '../utils/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  User,
  Edit,
  Phone,
  Message,
  Camera,
  Check,
  Refresh,
  Lock
} from '@element-plus/icons-vue'

const userStore = useUserStore()

// 用户信息
const userInfo = ref(null)
const loading = ref(false)
const saving = ref(false)
const changingPassword = ref(false)

// 表单数据
const form = ref({
  realName: '',
  phone: '',
  email: ''
})

const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

// 表单验证规则
const rules = {
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' }
  ],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ]
}

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== passwordForm.value.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const passwordRules = {
  oldPassword: [
    { required: true, message: '请输入当前密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

// 注意：头像上传现在使用customUpload方法，不再需要这些配置

// 头像URL
const avatarUrl = computed(() => {
  const avatar = userInfo.value?.avatar || userStore.user?.avatar
  if (avatar) {
    if (avatar.startsWith('http')) {
      return avatar
    }
    const fullUrl = `${api.defaults.baseURL}${avatar}`
    console.log('ProfilePage计算头像URL:', { avatar, fullUrl, userInfoAvatar: userInfo.value?.avatar, storeAvatar: userStore.user?.avatar })
    return fullUrl
  }
  console.log('ProfilePage没有头像，使用默认显示')
  return ''
})

// 自定义上传方法
const customUpload = async (options) => {
  const { file } = options
  console.log('开始上传头像:', {
    fileName: file.name,
    fileSize: file.size,
    fileType: file.type
  })
  
  try {
    const formData = new FormData()
    formData.append('file', file)
    
    const token = userStore.token || localStorage.getItem('token')
    if (!token) {
      ElMessage.error('请先登录')
      return Promise.reject(new Error('未登录'))
    }
    
    // 使用api实例，它会自动添加Authorization header
    // 不要手动设置Content-Type，让axios自动设置（包括boundary）
    const response = await api.post('/api/user/avatar', formData, {
      headers: {
        // 不设置Content-Type，让axios自动处理multipart/form-data
        // 'Content-Type': 'multipart/form-data'  // 注释掉，让axios自动设置
      },
      timeout: 30000 // 增加超时时间，因为文件上传可能需要更长时间
    })
    
    console.log('头像上传响应:', response)
    
    if (response.data && response.data.avatar) {
      const newAvatarPath = response.data.avatar
      
      // 更新页面本地的用户信息
      userInfo.value.avatar = newAvatarPath
      
      // 更新store中的用户信息（确保响应式更新）
      if (userStore.user) {
        const updatedUser = {
          ...userStore.user,
          avatar: newAvatarPath
        }
        userStore.setUser(updatedUser)
        console.log('已更新store中的头像:', updatedUser.avatar)
      }
      
      ElMessage.success(response.data.message || '头像上传成功')
      
      // 重新加载用户信息以确保同步（延迟执行，确保store更新完成）
      setTimeout(() => {
        loadProfile()
      }, 300)
    } else {
      console.warn('响应数据格式异常:', response.data)
      ElMessage.warning('头像上传成功，但未返回头像路径')
    }
  } catch (error) {
    console.error('头像上传失败:', error)
    console.error('错误详情:', {
      status: error.response?.status,
      statusText: error.response?.statusText,
      data: error.response?.data,
      headers: error.response?.headers
    })
    
    let errorMsg = '头像上传失败'
    
    if (error.response) {
      if (error.response.status === 403) {
        errorMsg = '权限不足，请检查登录状态或重新登录'
        // 如果是403，可能是token过期，建议重新登录
        ElMessageBox.confirm('登录可能已过期，是否重新登录？', '权限不足', {
          confirmButtonText: '重新登录',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          userStore.logout()
          window.location.href = '/login'
        })
        return Promise.reject(error)
      } else if (error.response.status === 401) {
        errorMsg = '登录已过期，请重新登录'
        userStore.logout()
        window.location.href = '/login'
        return Promise.reject(error)
      }
      
      const data = error.response.data
      if (typeof data === 'string') {
        errorMsg = data
      } else if (data && typeof data === 'object') {
        errorMsg = data.message || JSON.stringify(data)
      }
    } else if (error.message) {
      errorMsg = error.message
    }
    
    ElMessage.error(errorMsg)
    return Promise.reject(error)
  }
}

// 上传前验证
const beforeAvatarUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt2M) {
    ElMessage.error('头像大小不能超过2MB!')
    return false
  }
  
  // 确保token存在
  if (!userStore.token && !localStorage.getItem('token')) {
    ElMessage.error('请先登录')
    return false
  }
  
  return true
}

// 加载用户资料
const loadProfile = async () => {
  loading.value = true
  try {
    const response = await api.get('/api/user/profile')
    userInfo.value = response.data
    form.value = {
      realName: response.data.realName || '',
      phone: response.data.phone || '',
      email: response.data.email || ''
    }
    
    // 同步更新store中的用户信息（包括头像）
    if (response.data) {
      const updatedUser = {
        ...userStore.user,
        ...response.data,
        // 确保头像路径正确更新
        avatar: response.data.avatar || userStore.user?.avatar
      }
      userStore.setUser(updatedUser)
      console.log('loadProfile: 已同步更新store中的用户信息，头像:', updatedUser.avatar)
    }
  } catch (error) {
    console.error('加载个人信息失败:', error)
    ElMessage.error('加载个人信息失败')
  } finally {
    loading.value = false
  }
}

// 获取角色名称
const getRoleName = (role) => {
  const roleMap = {
    'ADMIN': '管理员',
    'LAWYER': '律师',
    'CLIENT': '客户'
  }
  return roleMap[role] || '未知'
}

// 获取角色标签类型
const getRoleTagType = (role) => {
  const typeMap = {
    'ADMIN': 'danger',
    'LAWYER': 'primary',
    'CLIENT': 'success'
  }
  return typeMap[role] || 'info'
}

// 更新个人信息
const updateProfile = async () => {
  try {
    await profileForm.value.validate()
    saving.value = true
    
    const response = await api.put('/api/user/profile', form.value)
    userInfo.value = { ...userInfo.value, ...response.data }
    // 更新store中的用户信息
    userStore.setUser({ ...userStore.user, ...response.data })
    
    ElMessage.success('个人信息更新成功')
  } catch (error) {
    if (error !== false) { // 表单验证失败时不显示错误
      const errorMsg = error.response?.data || '更新失败'
      ElMessage.error(typeof errorMsg === 'string' ? errorMsg : '更新失败')
    }
  } finally {
    saving.value = false
  }
}

// 修改密码
const updatePassword = async () => {
  try {
    await passwordForm.value.validate()
    
    await ElMessageBox.confirm(
      '确定要修改密码吗？',
      '确认修改密码',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    changingPassword.value = true
    
    await api.put('/api/user/password', {
      oldPassword: passwordForm.value.oldPassword,
      newPassword: passwordForm.value.newPassword
    })
    
    ElMessage.success('密码修改成功，请重新登录')
    
    // 清空表单
    passwordForm.value = {
      oldPassword: '',
      newPassword: '',
      confirmPassword: ''
    }
    
    // 可以选择是否自动退出登录
    setTimeout(() => {
      userStore.logout()
      window.location.href = '/login'
    }, 1500)
  } catch (error) {
    if (error !== 'cancel' && error !== false) {
      const errorMsg = error.response?.data || '密码修改失败'
      ElMessage.error(typeof errorMsg === 'string' ? errorMsg : '密码修改失败')
    }
  } finally {
    changingPassword.value = false
  }
}

// 重置表单
const resetForm = () => {
  if (userInfo.value) {
    form.value = {
      realName: userInfo.value.realName || '',
      phone: userInfo.value.phone || '',
      email: userInfo.value.email || ''
    }
  }
}

const profileForm = ref(null)
const passwordFormRef = ref(null)

onMounted(() => {
  loadProfile()
})
</script>

<style scoped>
.profile-card {
  text-align: center;
}

.avatar-section {
  padding: var(--spacing-lg);
}

.avatar-uploader {
  position: relative;
  display: inline-block;
  margin-bottom: var(--spacing-md);
}

.profile-avatar {
  border: 4px solid var(--primary-color);
  box-shadow: var(--shadow-md);
  transition: all 0.3s ease;
}

.avatar-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  opacity: 0;
  transition: opacity 0.3s ease;
  cursor: pointer;
}

.avatar-uploader:hover .avatar-overlay {
  opacity: 1;
}

.avatar-overlay span {
  font-size: 12px;
  margin-top: 4px;
}

.profile-name {
  margin: var(--spacing-md) 0 var(--spacing-sm) 0;
  font-size: 24px;
  font-weight: 600;
  color: var(--text-primary);
}

.role-tag {
  margin-top: var(--spacing-sm);
}

.profile-stats {
  padding: var(--spacing-md) 0;
}

.stat-item {
  display: flex;
  align-items: center;
  padding: var(--spacing-md);
  margin-bottom: var(--spacing-sm);
  border-radius: var(--radius-md);
  transition: background 0.2s ease;
}

.stat-item:hover {
  background: var(--bg-secondary);
}

.stat-icon {
  font-size: 24px;
  color: var(--primary-color);
  margin-right: var(--spacing-md);
}

.stat-content {
  flex: 1;
  text-align: left;
}

.stat-label {
  font-size: 12px;
  color: var(--text-secondary);
  margin-bottom: 4px;
}

.stat-value {
  font-size: 16px;
  font-weight: 500;
  color: var(--text-primary);
}

.profile-form {
  max-width: 600px;
}

.profile-form :deep(.el-form-item) {
  margin-bottom: var(--spacing-lg);
}

.profile-form :deep(.el-input__wrapper) {
  border-radius: var(--radius-md);
}
</style>

