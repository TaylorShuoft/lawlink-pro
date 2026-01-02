import axios from 'axios'
import { useUserStore } from '../store'

const api = axios.create({
  baseURL: 'http://localhost:8080',  // 后端端口
  timeout: 5000
})

// 请求拦截：加token
api.interceptors.request.use(config => {
  const store = useUserStore()
  const token = store.token || localStorage.getItem('token')
  
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
    console.log('发送请求:', config.url, 'Token:', token ? '已设置' : '未设置')
  } else {
    console.log('发送请求:', config.url, '无token')
  }
  
  // 对于FormData，不要手动设置Content-Type，让浏览器自动设置（包括boundary）
  if (config.data instanceof FormData) {
    delete config.headers['Content-Type']
  }
  
  return config
}, error => {
  return Promise.reject(error)
})

// 响应拦截：401/403跳转登录
api.interceptors.response.use(
  response => response,
  error => {
    if (error.response) {
      const status = error.response.status
      const data = error.response.data
      const url = error.config?.url || ''
      
      // 解析错误消息
      let message = ''
      if (typeof data === 'string') {
        try {
          // 尝试解析JSON字符串
          const parsed = JSON.parse(data)
          message = parsed.message || data
        } catch {
          message = data || '请求失败'
        }
      } else if (data && typeof data === 'object') {
        message = data.message || JSON.stringify(data)
      } else {
        message = '请求失败'
      }
      
      // 对于咨询相关的API，不要自动跳转登录，让页面自己处理
      const isConsultationApi = url.includes('/api/consultation') || url.includes('/api/chat')
      
      if (status === 401) {
        // 未授权，清除token并跳转登录
        console.warn('Token已过期或无效，需要重新登录:', message, 'URL:', url)
        
        // 咨询相关API不自动跳转，让页面组件自己处理
        if (!isConsultationApi) {
          useUserStore().logout()
          // 避免重复跳转
          if (window.location.pathname !== '/login') {
            window.location.href = '/login'
          }
        }
      } else if (status === 403) {
        // 权限不足，检查是否是token问题
        console.error('权限不足:', message, 'URL:', url)
        
        // 403也可能是token问题，如果提示重新登录则清除token
        // 但咨询相关API不自动跳转
        if (message && (message.includes('重新登录') || message.includes('Token') || message.includes('token') || message.includes('登录'))) {
          console.warn('检测到token相关问题，清除登录状态')
          if (!isConsultationApi) {
            useUserStore().logout()
            // 延迟跳转，避免重复跳转
            if (window.location.pathname !== '/login') {
              setTimeout(() => {
                window.location.href = '/login'
              }, 1000)
            }
          }
        }
      }
    } else {
      // 网络错误或其他错误
      console.error('请求失败:', error.message)
    }
    return Promise.reject(error)
  }
)

export default api