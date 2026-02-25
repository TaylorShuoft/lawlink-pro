<template>
  <div class="auth-container">
    <div class="auth-background"></div>
    <el-card class="auth-card">
      <div class="auth-header">
        <el-icon class="auth-icon" :size="48"><UserFilled /></el-icon>
        <h2 class="auth-title">注册账号</h2>
        <p class="auth-subtitle">加入律联Pro，开启专业法律服务</p>
      </div>
      
      <el-form :model="form" @submit.prevent="register" class="auth-form">
        <el-form-item>
          <el-input 
            v-model="form.username" 
            placeholder="请输入用户名"
            size="large"
            :prefix-icon="User">
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-input 
            v-model="form.password" 
            type="password" 
            placeholder="请输入密码"
            size="large"
            :prefix-icon="Lock">
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-input 
            v-model="form.confirmPassword" 
            type="password" 
            placeholder="请确认密码"
            size="large"
            :prefix-icon="Lock"
            @keyup.enter="register">
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-input 
            v-model="form.realName" 
            placeholder="请输入真实姓名"
            size="large"
            :prefix-icon="UserFilled">
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-input 
            v-model="form.phone" 
            placeholder="请输入手机号"
            size="large"
            :prefix-icon="Phone">
          </el-input>
        </el-form-item>
        <el-button 
          type="primary" 
          native-type="submit" 
          class="auth-submit-btn"
          size="large"
          :loading="loading">
          注册
        </el-button>
      </el-form>

      <div class="auth-footer">
        <span class="auth-link-text">已有账号？</span>
        <el-link type="primary" @click="toLogin" class="auth-link">立即登录</el-link>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import api from '../utils/api'
import { ElMessage } from 'element-plus'
import { User, Lock, UserFilled, Phone } from '@element-plus/icons-vue'

const router = useRouter()
const loading = ref(false)

const form = ref({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  phone: ''
})

const register = async () => {
  if (!form.value.username || !form.value.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  
  if (form.value.password !== form.value.confirmPassword) {
    ElMessage.error('两次密码不一致')
    return
  }

  if (form.value.password.length < 6) {
    ElMessage.warning('密码长度至少6位')
    return
  }

  loading.value = true
  try {
    await api.post('/api/auth/register', {
      username: form.value.username,
      password: form.value.password,
      realName: form.value.realName,
      phone: form.value.phone
    })
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (err) {
    const data = err.response?.data
    const message = (data && typeof data === 'object' && data.message) ? data.message : (typeof data === 'string' ? data : '注册失败，请重试')
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}

const toLogin = () => {
  router.push('/login')
}
</script>

<style scoped>
.auth-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  padding: var(--spacing-lg);
}

.auth-background {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  opacity: 1;
}

.auth-card {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 480px;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-xl);
  border: 1px solid var(--border-color);
  background: var(--bg-primary);
}

.auth-header {
  text-align: center;
  margin-bottom: var(--spacing-lg);
  padding-top: var(--spacing-lg);
}

.auth-icon {
  color: #304156;
  margin-bottom: var(--spacing-md);
}

.auth-title {
  margin: 0 0 var(--spacing-sm) 0;
  font-size: 28px;
  font-weight: 600;
  color: #304156;
}

.auth-subtitle {
  margin: 0;
  color: var(--text-secondary);
  font-size: 14px;
}

.auth-form {
  margin-top: var(--spacing-lg);
}

.auth-form :deep(.el-form-item) {
  margin-bottom: var(--spacing-md);
}

.auth-form :deep(.el-input__wrapper) {
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
  border: 1px solid var(--border-color);
}

.auth-form :deep(.el-input__wrapper:hover) {
  border-color: #409EFF;
}

.auth-form :deep(.el-input__wrapper.is-focus) {
  border-color: #409EFF;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.1);
}

.auth-submit-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 500;
  background: #304156;
  border: none;
  border-radius: var(--radius-md);
  margin-top: var(--spacing-md);
  transition: all 0.3s ease;
}

.auth-submit-btn:hover {
  background: #1f2937;
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.auth-submit-btn:active {
  transform: translateY(0);
}

.auth-footer {
  text-align: center;
  margin-top: var(--spacing-lg);
  padding-bottom: var(--spacing-lg);
  color: var(--text-secondary);
  font-size: 14px;
}

.auth-link-text {
  margin-right: var(--spacing-sm);
}

.auth-link {
  font-weight: 500;
  color: #304156;
}

.auth-link:hover {
  color: #409EFF;
}
</style>