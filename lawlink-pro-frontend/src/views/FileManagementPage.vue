<template>
  <div class="file-management">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-content">
        <div class="header-left">
          <h1 class="page-title">
            <el-icon class="title-icon"><Files /></el-icon>
            文件管理中心
          </h1>
          <p class="page-subtitle">安全、便捷的文件上传与管理</p>
        </div>
        <div class="header-right">
          <el-button type="primary" @click="loadFiles" :loading="loadingFiles" circle>
            <el-icon><RefreshRight /></el-icon>
          </el-button>
        </div>
      </div>
    </div>

    <div class="page-content">
      <el-row :gutter="24">
        <!-- 左侧：文件上传区域 -->
        <el-col :span="12">
          <el-card class="upload-section" shadow="never">
            <template #header>
              <div class="section-header">
                <el-icon class="section-icon"><Upload /></el-icon>
                <span class="section-title">文件上传</span>
              </div>
            </template>

            <!-- 文件选择区域 -->
            <div class="upload-zone">
              <el-upload
                ref="uploadRef"
                class="file-uploader"
                :action="uploadAction"
                :headers="uploadHeaders"
                :data="uploadForm"
                :before-upload="beforeUpload"
                :file-list="[]"
                :auto-upload="false"
                :show-file-list="false"
                multiple
                @dragover="handleDragOver"
                @drop="handleDrop">
                <div
                  :class="['upload-area', { 'drag-over': isDragOver }]"
                  @dragover.prevent="handleDragOver"
                  @drop.prevent="handleDrop"
                  @dragenter="handleDragEnter"
                  @dragleave="handleDragLeave">
                  <div class="upload-icon">
                    <el-icon size="48" color="#409EFF"><DocumentAdd /></el-icon>
                  </div>
                  <div class="upload-text">
                    <p class="primary-text">拖拽文件到此处或点击选择</p>
                    <p class="secondary-text">支持图片、PDF、Word文档，单个文件不超过10MB</p>
                  </div>
                </div>
              </el-upload>
            </div>

            <!-- 已选择文件预览 -->
            <div v-if="uploadFileList.length > 0" class="file-preview">
              <div class="preview-header">
                <span class="preview-title">已选择文件 ({{ uploadFileList.length }})</span>
                <el-button size="small" @click="clearFiles">清空</el-button>
              </div>
              <div class="file-list">
                <div v-for="(file, index) in uploadFileList" :key="index" class="file-item-preview">
                  <div class="file-info">
                    <el-icon class="file-type-icon" :size="20">
                      <Picture v-if="isImageFile(file.raw?.type || file.type)" />
                      <Document v-else-if="(file.raw?.type || file.type) === 'application/pdf'" />
                      <Files v-else />
                    </el-icon>
                    <div class="file-details">
                      <span class="file-name">{{ file.name }}</span>
                      <span class="file-size">{{ formatFileSize(file.raw?.size || file.size || 0) }}</span>
                    </div>
                  </div>
                  <el-button size="small" @click="removeFile(index)" class="remove-btn">
                    <el-icon><Close /></el-icon>
                  </el-button>
                </div>
              </div>
            </div>

            <!-- 上传配置 -->
            <div class="upload-config">
              <div class="config-section">
                <label class="config-label">文件描述（可选）</label>
                <el-input
                  v-model="uploadForm.description"
                  type="textarea"
                  :rows="3"
                  placeholder="为您的文件添加描述，帮助更好地管理..."
                  maxlength="200"
                  show-word-limit>
                </el-input>
              </div>

              <div v-if="userStore.isClient()" class="config-section">
                <label class="config-label">指定律师</label>
                <el-select
                  v-model="uploadForm.lawyerId"
                  placeholder="选择要指定的律师"
                  style="width: 100%;"
                  filterable>
                  <el-option
                    v-for="lawyer in lawyerList"
                    :key="lawyer.id"
                    :label="lawyer.realName"
                    :value="lawyer.id">
                    <div class="lawyer-option">
                      <el-avatar :size="24" :src="lawyer.avatar" style="margin-right: 8px;">
                        {{ lawyer.realName.charAt(0) }}
                      </el-avatar>
                      <span>{{ lawyer.realName }}</span>
                    </div>
                  </el-option>
                </el-select>
              </div>
            </div>

            <!-- 操作按钮 -->
            <div class="action-buttons">
              <el-button
                type="primary"
                size="large"
                @click="submitUpload"
                :loading="uploading"
                :disabled="uploadFileList.length === 0"
                class="submit-btn">
                <el-icon><Upload /></el-icon>
                提交文件
              </el-button>
              <el-button @click="resetUpload" size="large">
                <el-icon><Refresh /></el-icon>
                重置
              </el-button>
            </div>
          </el-card>
        </el-col>

        <!-- 右侧：文件列表 -->
        <el-col :span="12">
          <el-card class="file-list-section" shadow="never">
            <template #header>
              <div class="section-header">
                <el-icon class="section-icon"><FolderOpened /></el-icon>
                <span class="section-title">我的文件</span>
                <el-tag type="info" size="small">{{ fileList.length }} 个文件</el-tag>
              </div>
            </template>

            <!-- 文件列表 -->
            <div v-if="fileList.length === 0" class="empty-files">
              <el-empty description="暂无文件" :image-size="80">
                <template #description>
                  <p>您还没有上传任何文件</p>
                  <p class="empty-tip">选择左侧区域开始上传</p>
                </template>
              </el-empty>
            </div>

            <div v-else class="file-items">
              <div
                v-for="file in fileList"
                :key="file.id"
                class="file-item-card">

                <div class="file-card-content">
                  <!-- 文件图标和基本信息 -->
                  <div class="file-main-info">
                    <div class="file-icon-wrapper">
                      <el-icon class="file-type-icon" size="24">
                        <Picture v-if="isImageFile(file.contentType)" />
                        <Document v-else-if="file.contentType === 'application/pdf'" />
                        <Files v-else />
                      </el-icon>
                    </div>
                    <div class="file-text-info">
                      <h4 class="file-title">{{ file.originalFilename }}</h4>
                      <div class="file-meta">
                        <span class="file-size">{{ formatFileSize(file.fileSize) }}</span>
                        <span class="file-date">{{ formatDate(file.uploadTime) }}</span>
                      </div>
                      <div v-if="file.description" class="file-description">
                        {{ file.description }}
                      </div>
                    </div>
                  </div>

                  <!-- 文件标签 -->
                  <div class="file-tags">
                    <el-tag
                      :type="file.uploaderRole === 'CLIENT' ? 'success' : file.uploaderRole === 'LAWYER' ? 'primary' : 'warning'"
                      size="small">
                      {{ file.uploaderRole === 'CLIENT' ? '客户上传' : file.uploaderRole === 'LAWYER' ? '律师上传' : '管理员上传' }}
                    </el-tag>
                    <el-tag v-if="file.assignedLawyerId" type="info" size="small">
                      指定律师
                    </el-tag>
                  </div>

                  <!-- 操作按钮 -->
                  <div class="file-actions">
                    <el-button
                      type="primary"
                      size="small"
                      @click="downloadFile(file)"
                      :loading="downloadingFiles.includes(file.id)">
                      <el-icon><Download /></el-icon>
                      下载
                    </el-button>
                    <el-button
                      v-if="canDeleteFile(file)"
                      type="danger"
                      size="small"
                      @click="deleteFile(file)"
                      :loading="deletingFiles.includes(file.id)">
                      <el-icon><Delete /></el-icon>
                      删除
                    </el-button>
                  </div>
                </div>
              </div>
            </div>

            <!-- 分页 -->
            <div v-if="fileList.length > 0" class="pagination-wrapper">
              <el-pagination
                v-model:current-page="currentPage"
                v-model:page-size="pageSize"
                :total="totalFiles"
                :page-sizes="[10, 20, 50]"
                layout="total, sizes, prev, pager, next"
                @size-change="handleSizeChange"
                @current-change="handleCurrentChange"
              />
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useUserStore } from '../store'
import api from '../utils/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  UploadFilled,
  Picture,
  Document,
  Files,
  Refresh,
  Upload,
  DocumentAdd,
  Close,
  RefreshRight,
  Download,
  Delete,
  FolderOpened
} from '@element-plus/icons-vue'

const userStore = useUserStore()

// 上传相关
const uploadRef = ref(null)
const uploading = ref(false)
const uploadForm = ref({
  lawyerId: null,
  description: ''
})
const uploadFileList = ref([])  // 上传组件的文件列表
const isDragOver = ref(false)   // 拖拽状态

// 文件列表相关
const fileList = ref([])  // 已上传的文件列表
const loadingFiles = ref(false)
const downloadingFiles = ref([])  // 正在下载的文件ID列表
const deletingFiles = ref([])  // 正在删除的文件ID列表

// 分页相关
const currentPage = ref(1)
const pageSize = ref(10)
const totalFiles = ref(0)

// 律师列表（客户选择用）
const lawyerList = ref([])

// 获取上传URL（用于el-upload组件，但实际不使用自动上传）
const uploadAction = `${api.defaults.baseURL}/api/files/upload`
const uploadHeaders = {
  Authorization: `Bearer ${localStorage.getItem('token')}`
}

// 格式化文件大小
const formatFileSize = (bytes) => {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

// 格式化日期
const formatDate = (date) => {
  if (!date) return ''
  return new Date(date).toLocaleString()
}

// 判断是否为图片文件
const isImageFile = (contentType) => {
  return contentType && contentType.startsWith('image/')
}

// 上传前验证
const beforeUpload = (file) => {
  console.log('beforeUpload 被调用:', {
    name: file.name,
    size: file.size,
    type: file.type,
    isFile: file instanceof File
  })
  
  // 检查文件大小
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    ElMessage.error('文件大小不能超过10MB!')
    return false
  }

  // 检查文件类型
  const isImage = file.type && file.type.startsWith('image/')
  const isPdf = file.type === 'application/pdf'
  const isWord = file.type === 'application/msword' || 
                 file.type === 'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
  const isAllowed = isImage || isPdf || isWord
  
  if (!isAllowed) {
    ElMessage.error('只允许上传图片、PDF和Word文档!')
    return false
  }

  // 验证文件对象
  if (!(file instanceof File)) {
    ElMessage.error(`文件 "${file.name}" 对象无效`)
    return false
  }
  
  if (file.size === 0) {
    ElMessage.error(`文件 "${file.name}" 大小为0，无法上传`)
    return false
  }

  // 检查是否已存在相同文件
  const exists = uploadFileList.value.some(f => {
    const fSize = f.raw?.size || f.size
    return f.name === file.name && fSize === file.size
  })
  
  if (exists) {
    ElMessage.warning(`文件 "${file.name}" 已存在`)
    return false
  }

  // 将文件添加到上传列表（确保保存原始 File 对象）
  const fileItem = {
    name: file.name,
    size: file.size,
    type: file.type,
    raw: file, // 保存原始 File 对象，这是关键！
    uid: Date.now() + Math.random()
  }
  
  uploadFileList.value.push(fileItem)
  console.log('文件已添加到列表:', {
    name: fileItem.name,
    size: fileItem.size,
    hasRaw: !!fileItem.raw,
    rawIsFile: fileItem.raw instanceof File
  })
  
  ElMessage.success(`文件 "${file.name}" 已添加，可以上传`)

  // 阻止自动上传，因为我们使用手动上传
  return false
}

// 提交上传
const submitUpload = async () => {
  // 检查绑定的文件列表
  if (!uploadFileList.value || uploadFileList.value.length === 0) {
    ElMessage.warning('请选择要上传的文件')
    return
  }

  // 验证文件列表中是否有有效的文件对象
  const validFiles = uploadFileList.value.filter(fileItem => {
    if (!fileItem) {
      console.warn('文件项为空:', fileItem)
      return false
    }
    if (!fileItem.raw) {
      console.warn('文件对象不存在:', fileItem.name)
      return false
    }
    if (!(fileItem.raw instanceof File)) {
      console.warn('文件对象类型错误:', fileItem.name, typeof fileItem.raw)
      return false
    }
    if (fileItem.raw.size === 0) {
      console.warn('文件大小为0:', fileItem.name)
      return false
    }
    return true
  })
  
  console.log('文件验证结果:', {
    total: uploadFileList.value.length,
    valid: validFiles.length,
    files: uploadFileList.value.map(f => ({
      name: f.name,
      hasRaw: !!f.raw,
      isFile: f.raw instanceof File,
      size: f.raw?.size
    }))
  })
  
  if (validFiles.length === 0) {
    ElMessage.error('没有有效的文件可以上传。请确保文件已正确选择且文件大小不为0')
    return
  }
  
  if (validFiles.length < uploadFileList.value.length) {
    ElMessage.warning(`检测到 ${uploadFileList.value.length - validFiles.length} 个无效文件，将跳过`)
  }

  // 如果是客户，必须选择律师
  if (userStore.isClient() && !uploadForm.value.lawyerId) {
    ElMessage.warning('请先选择要指定的律师')
    return
  }

  uploading.value = true
  
  // 只上传有效的文件
  const filesToUpload = validFiles
  
  try {
    // 手动上传所有有效文件
    const uploadPromises = filesToUpload.map(async (fileItem) => {
      try {
        // 验证文件是否存在
        if (!fileItem || !fileItem.raw) {
          console.error('文件对象无效:', fileItem)
          return { status: 'failed', file: fileItem?.name || '未知文件', error: '文件对象不存在，请重新选择文件' }
        }
        
        if (!(fileItem.raw instanceof File)) {
          console.error('文件对象类型错误:', fileItem)
          return { status: 'failed', file: fileItem.name, error: '文件对象类型错误，请重新选择文件' }
        }
        
        if (fileItem.raw.size === 0) {
          return { status: 'failed', file: fileItem.name, error: '文件大小为0，无法上传' }
        }
        
        const formData = new FormData()
        formData.append('file', fileItem.raw)
        
        if (uploadForm.value.lawyerId) {
          formData.append('lawyerId', uploadForm.value.lawyerId)
        }
        
        if (uploadForm.value.description) {
          formData.append('description', uploadForm.value.description)
        }
        
        const response = await api.post('/api/files/upload', formData, {
          headers: {
            'Content-Type': 'multipart/form-data'
          }
        })
        
        if (response.status === 200 && response.data) {
          return { status: 'success', file: fileItem.name, response }
        } else {
          return { status: 'failed', file: fileItem.name, error: '服务器返回异常状态' }
        }
      } catch (error) {
        // 提取错误消息
        let errorMessage = '上传失败'
        
        if (error.response) {
          // 有响应但状态码不是 2xx
          const data = error.response.data
          if (typeof data === 'string') {
            errorMessage = data.trim()
          } else if (data && typeof data === 'object') {
            errorMessage = data.message || data.error || JSON.stringify(data)
          }
        } else if (error.request) {
          // 请求已发出但没有收到响应
          errorMessage = '网络错误，请检查网络连接'
        } else {
          // 其他错误
          errorMessage = error.message || '上传失败'
        }
        
        console.error(`文件 "${fileItem.name}" 上传失败:`, {
          error,
          response: error.response,
          status: error.response?.status,
          data: error.response?.data
        })
        
        return { status: 'failed', file: fileItem.name, error: errorMessage }
      }
    })
    
    // 使用 allSettled 等待所有文件上传完成（无论成功或失败）
    const results = await Promise.allSettled(uploadPromises)
    
    // 处理结果
    const successFiles = []
    const failedFiles = []
    
    results.forEach((result, index) => {
      if (result.status === 'fulfilled') {
        const uploadResult = result.value
        if (uploadResult.status === 'success') {
          successFiles.push(uploadResult.file)
        } else {
          failedFiles.push({ file: uploadResult.file, error: uploadResult.error })
        }
      } else {
        // Promise 本身被 reject（不应该发生，因为我们已经在内部处理了错误）
        failedFiles.push({ file: uploadFileList.value[index]?.name || '未知文件', error: result.reason?.message || '上传失败' })
      }
    })
    
    // 显示结果
    if (failedFiles.length === 0) {
      ElMessage.success(`所有文件上传成功 (${successFiles.length}个文件)`)
      resetUpload()
      loadFiles() // 重新加载文件列表
    } else if (successFiles.length === 0) {
      // 全部失败，只显示第一个错误（避免消息过多）
      const firstError = failedFiles[0]?.error || '文件上传失败'
      ElMessage.error(firstError)
      // 如果有多个文件失败，在控制台输出详细信息
      if (failedFiles.length > 1) {
        console.warn('多个文件上传失败:', failedFiles)
      }
    } else {
      // 部分成功
      ElMessage.warning(`部分文件上传失败: 成功 ${successFiles.length} 个，失败 ${failedFiles.length} 个`)
      // 只显示第一个失败文件的错误（避免消息过多）
      if (failedFiles.length > 0) {
        ElMessage.error(`文件 "${failedFiles[0].file}" 上传失败: ${failedFiles[0].error}`)
      }
      // 其他失败信息输出到控制台
      if (failedFiles.length > 1) {
        console.warn('其他失败文件:', failedFiles.slice(1))
      }
      loadFiles() // 重新加载文件列表（显示成功上传的文件）
    }
  } catch (error) {
    console.error('上传过程发生未预期的错误:', error)
    let errorMessage = '文件上传失败，请重试'
    
    if (error.response?.data) {
      const data = error.response.data
      if (typeof data === 'string') {
        errorMessage = data.trim()
      } else if (data && typeof data === 'object') {
        errorMessage = data.message || data.error || '文件上传失败，请重试'
      }
    } else if (error.message) {
      errorMessage = error.message
    }
    
    ElMessage.error(errorMessage)
  } finally {
    uploading.value = false
  }
}

// 注意：上传成功和失败的处理现在在 submitUpload 函数中统一处理

// 清除所有选择的文件
const clearFiles = () => {
  uploadFileList.value = []
  if (uploadRef.value) {
    uploadRef.value.clearFiles()
  }
}

// 拖拽事件处理
const handleDragOver = (event) => {
  event.preventDefault()
  isDragOver.value = true
}

const handleDragEnter = (event) => {
  event.preventDefault()
  isDragOver.value = true
}

const handleDragLeave = (event) => {
  event.preventDefault()
  // 检查是否真的离开了拖拽区域
  const rect = event.currentTarget.getBoundingClientRect()
  const x = event.clientX
  const y = event.clientY

  if (x < rect.left || x > rect.right || y < rect.top || y > rect.bottom) {
    isDragOver.value = false
  }
}

const handleDrop = (event) => {
  event.preventDefault()
  isDragOver.value = false

  const files = Array.from(event.dataTransfer.files)
  if (files.length > 0) {
    // 将拖拽的文件添加到uploadFileList
    files.forEach(file => {
      // 验证文件
      const isLt10M = file.size / 1024 / 1024 < 10
      if (!isLt10M) {
        ElMessage.error(`文件 "${file.name}" 超过10MB限制`)
        return
      }

      // 检查文件类型（与后端保持一致）
      const isImage = file.type && file.type.startsWith('image/')
      const isPdf = file.type === 'application/pdf'
      const isWord = file.type === 'application/msword' || 
                     file.type === 'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
      const isAllowed = isImage || isPdf || isWord
      
      if (!isAllowed) {
        ElMessage.error(`文件 "${file.name}" 类型不支持，只允许图片、PDF和Word文档`)
        return
      }

      // 检查是否已存在相同文件
      const exists = uploadFileList.value.some(f => f.name === file.name && (f.raw?.size || f.size) === file.size)
      if (exists) {
        ElMessage.warning(`文件 "${file.name}" 已存在`)
        return
      }
      
      // 添加到文件列表
      const fileItem = {
        name: file.name,
        size: file.size,
        type: file.type,
        raw: file, // 确保保存原始 File 对象
        uid: Date.now() + Math.random()
      }
      
      // 验证文件对象
      if (!(file instanceof File)) {
        ElMessage.error(`文件 "${file.name}" 对象无效`)
        return
      }
      
      uploadFileList.value.push(fileItem)

      // 显示验证成功提示
      ElMessage.success(`文件 "${file.name}" 已添加，可以上传`)
    })
  }
}

// 移除单个文件
const removeFile = (index) => {
  uploadFileList.value.splice(index, 1)
}

// 重置上传表单
const resetUpload = () => {
  uploadForm.value = {
    lawyerId: null,
    description: ''
  }
  clearFiles()
}

// 分页处理
const handleSizeChange = (newSize) => {
  pageSize.value = newSize
  loadFiles()
}

const handleCurrentChange = (newPage) => {
  currentPage.value = newPage
  loadFiles()
}

// 加载文件列表
const loadFiles = async () => {
  loadingFiles.value = true
  try {
    const response = await api.get('/api/files/list')
    fileList.value = response.data
    totalFiles.value = response.data.length
  } catch (error) {
    console.error('加载文件列表失败:', error)
    ElMessage.error('加载文件列表失败')
  } finally {
    loadingFiles.value = false
  }
}

// 下载文件
const downloadFile = async (file) => {
  downloadingFiles.value.push(file.id)
  try {
    const response = await api.get(`/api/files/download/${file.id}`, {
      responseType: 'blob'
    })

    // 创建下载链接
    const url = window.URL.createObjectURL(new Blob([response.data]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', file.originalFilename)
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)

    ElMessage.success(`文件 "${file.originalFilename}" 下载成功`)
  } catch (error) {
    console.error('下载文件失败:', error)
    ElMessage.error('下载文件失败')
  } finally {
    const index = downloadingFiles.value.indexOf(file.id)
    if (index > -1) {
      downloadingFiles.value.splice(index, 1)
    }
  }
}

// 删除文件
const deleteFile = async (file) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除文件 "${file.originalFilename}" 吗？此操作不可恢复。`,
      '确认删除',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning',
        customClass: 'delete-confirm-dialog'
      }
    )

    deletingFiles.value.push(file.id)
    await api.delete(`/api/files/${file.id}`)
    ElMessage.success('文件删除成功')
    loadFiles() // 重新加载文件列表
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除文件失败:', error)
      ElMessage.error('删除文件失败')
    }
  } finally {
    const index = deletingFiles.value.indexOf(file.id)
    if (index > -1) {
      deletingFiles.value.splice(index, 1)
    }
  }
}

// 判断是否可以删除文件
const canDeleteFile = (file) => {
  // 管理员可以删除所有文件
  if (userStore.isAdmin()) {
    return true
  }

  // 只有上传者可以删除自己的文件
  return file.uploaderId === userStore.user?.id
}

// 加载律师列表（客户用）
const loadLawyers = async () => {
  if (!userStore.isClient()) return

  try {
    const response = await api.get('/api/user/lawyers')
    lawyerList.value = response.data
  } catch (error) {
    console.error('加载律师列表失败:', error)
  }
}

// 页面初始化
onMounted(() => {
  loadFiles()
  loadLawyers()
})
</script>

<style scoped>
.file-management {
  min-height: calc(100vh - 60px);
  background: var(--bg-secondary);
  padding: var(--spacing-lg);
}

/* 页面头部 - 使用统一设计系统 */
.page-header {
  background: var(--bg-card);
  backdrop-filter: blur(10px);
  border-radius: var(--radius-lg);
  padding: var(--spacing-lg);
  margin-bottom: var(--spacing-lg);
  box-shadow: var(--shadow-md);
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-left {
  display: flex;
  flex-direction: column;
}

.page-title {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 0;
  font-size: 28px;
  font-weight: 700;
  color: #1a1a1a;
}

.title-icon {
  color: #409EFF;
  font-size: 32px;
}

.page-subtitle {
  margin: 8px 0 0 0;
  color: #666;
  font-size: 14px;
}

.header-right {
  display: flex;
  gap: 12px;
}

/* 页面内容 */
.page-content {
  max-width: 1400px;
  margin: 0 auto;
}

/* 卡片样式 - 使用统一设计系统 */
.upload-section, .file-list-section {
  height: calc(100vh - 200px);
  border-radius: var(--radius-lg);
  border: none;
  box-shadow: var(--shadow-md);
  background: var(--bg-card);
  backdrop-filter: blur(10px);
}

.section-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.section-icon {
  color: #409EFF;
  font-size: 20px;
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  color: #1a1a1a;
}

/* 上传区域 */
.upload-zone {
  margin-bottom: 20px;
}

.file-uploader {
  width: 100%;
}

.upload-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
  border: 2px dashed #d9d9d9;
  border-radius: 12px;
  background: #fafafa;
  transition: all 0.3s ease;
  cursor: pointer;
}

.upload-area:hover,
.upload-area.drag-over {
  border-color: #409EFF;
  background: #f0f8ff;
  transform: scale(1.02);
}

.upload-icon {
  margin-bottom: 16px;
}

.upload-text {
  text-align: center;
}

.primary-text {
  margin: 0 0 8px 0;
  font-size: 16px;
  font-weight: 500;
  color: #1a1a1a;
}

.secondary-text {
  margin: 0;
  font-size: 14px;
  color: #666;
}

/* 文件预览 */
.file-preview {
  margin-bottom: 24px;
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
  border: 1px solid #e9ecef;
}

.preview-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.preview-title {
  font-weight: 600;
  color: #1a1a1a;
}

.file-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.file-item-preview {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px;
  background: white;
  border-radius: 6px;
  border: 1px solid #e9ecef;
  transition: all 0.2s ease;
}

.file-item-preview:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.file-info {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
}

.file-type-icon {
  color: #409EFF;
  flex-shrink: 0;
}

.file-details {
  flex: 1;
  min-width: 0;
}

.file-name {
  font-weight: 500;
  color: #1a1a1a;
  margin-bottom: 2px;
  word-break: break-all;
}

.file-size {
  font-size: 12px;
  color: #666;
}

.remove-btn {
  color: #f56c6c;
}

.remove-btn:hover {
  color: #f56c6c;
  background: #fef0f0;
}

/* 上传配置 */
.upload-config {
  margin-bottom: 24px;
}

.config-section {
  margin-bottom: 16px;
}

.config-label {
  display: block;
  margin-bottom: 8px;
  font-weight: 500;
  color: #1a1a1a;
}

/* 操作按钮 */
.action-buttons {
  display: flex;
  gap: 12px;
  justify-content: center;
  padding-top: 16px;
  border-top: 1px solid #e9ecef;
}

.submit-btn {
  min-width: 120px;
}

/* 文件列表 */
.empty-files {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 300px;
}

.empty-tip {
  color: #999;
  font-size: 14px;
  margin-top: 8px;
}

.file-items {
  max-height: calc(100vh - 300px);
  overflow-y: auto;
  padding-right: 8px;
}

.file-item-card {
  margin-bottom: 12px;
  padding: 16px;
  border-radius: 8px;
  border: 1px solid #e9ecef;
  background: white;
  transition: all 0.2s ease;
}

.file-item-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  border-color: #409EFF;
}

.file-card-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.file-main-info {
  display: flex;
  gap: 12px;
}

.file-icon-wrapper {
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f0f8ff;
  border-radius: 8px;
}

.file-text-info {
  flex: 1;
  min-width: 0;
}

.file-title {
  margin: 0 0 4px 0;
  font-size: 16px;
  font-weight: 600;
  color: #1a1a1a;
  word-break: break-all;
}

.file-meta {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #666;
  margin-bottom: 4px;
}

.file-description {
  font-size: 14px;
  color: #666;
  line-height: 1.5;
  word-break: break-all;
}

.file-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.file-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
  padding-top: 8px;
  border-top: 1px solid #f0f0f0;
}

/* 分页 */
.pagination-wrapper {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .file-management {
    padding: 12px;
  }

  .page-title {
    font-size: 24px;
  }

  .upload-area {
    padding: 24px 12px;
  }

  .file-main-info {
    flex-direction: column;
    gap: 8px;
  }

  .file-actions {
    justify-content: center;
  }
}

/* 自定义确认对话框 */
.delete-confirm-dialog :deep(.el-messagebox__message) {
  font-size: 16px;
  color: #f56c6c;
  font-weight: 500;
}

/* 滚动条样式 */
.file-items::-webkit-scrollbar {
  width: 6px;
}

.file-items::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 3px;
}

.file-items::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 3px;
}

.file-items::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}
</style>
