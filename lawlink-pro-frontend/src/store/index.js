import { defineStore } from 'pinia'

export const useUserStore = defineStore('user', {
  state: () => {
    // 安全地从localStorage恢复数据
    let user = null
    try {
      const userStr = localStorage.getItem('user')
      if (userStr) {
        user = JSON.parse(userStr)
      }
    } catch (e) {
      console.warn('恢复用户信息失败:', e)
      localStorage.removeItem('user')
    }
    
    return {
      token: localStorage.getItem('token') || '',
      user: user
    }
  },
  actions: {
    setToken(token) {
      this.token = token
      localStorage.setItem('token', token)
    },
    setUser(user) {
      this.user = user
      localStorage.setItem('user', JSON.stringify(user))
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    },
    // 角色判断方法
    isAdmin() {
      return this.user?.role === 'ADMIN'
    },
    isLawyer() {
      return this.user?.role === 'LAWYER'
    },
    isClient() {
      return this.user?.role === 'CLIENT'
    }
  }
})