<template>
  <div class="page-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="page-header-content">
        <div class="page-header-left">
          <h1 class="page-title">
            <el-icon class="page-title-icon"><User /></el-icon>
            客户管理
          </h1>
          <p class="page-subtitle">管理所有客户信息</p>
        </div>
        <div class="page-header-right">
          <el-input 
            v-model="searchKeyword" 
            placeholder="搜索用户名/姓名/手机号" 
            style="width: 300px;"
            clearable
            @keyup.enter="search">
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button type="primary" @click="search" :icon="Search">搜索</el-button>
          <el-button type="success" @click="openDialog('add')" :icon="Plus">添加客户</el-button>
        </div>
      </div>
    </div>

    <!-- 内容区域 -->
    <el-card class="unified-card">
      <el-table :data="filteredClients" style="width: 100%" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="realName" label="姓名" />
      <el-table-column prop="phone" label="手机号" />
      <el-table-column prop="email" label="邮箱" />
      <el-table-column prop="source" label="来源" />
      <el-table-column label="操作" width="150">
        <template #default="{ row }">
          <el-button type="text" @click="openDialog('edit', row)">编辑</el-button>
          <el-button type="text" @click="deleteClient(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div style="margin-top: 20px; display: flex; justify-content: center;">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>
    </el-card>

    <!-- 添加/编辑对话框 -->
    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="500px">
      <el-form :model="form" ref="clientForm">
        <el-form-item label="关联用户ID">
          <el-input v-model="form.userId" />
        </el-form-item>
        <el-form-item label="性别">
          <el-select v-model="form.gender" placeholder="请选择">
            <el-option label="男" value="MALE" />
            <el-option label="女" value="FEMALE" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="身份证">
          <el-input v-model="form.idCard" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="form.address" />
        </el-form-item>
        <el-form-item label="来源">
          <el-input v-model="form.source" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveClient">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../utils/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, Search, Plus } from '@element-plus/icons-vue'

const clientList = ref([])
const searchKeyword = ref('')
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const dialogVisible = ref(false)
const dialogTitle = ref('添加客户')
const form = ref({
  id: null,
  userId: null,
  gender: '',
  idCard: '',
  address: '',
  source: '',
  remark: ''
})

const filteredClients = computed(() => {
  if (!clientList.value || clientList.value.length === 0) {
    return []
  }
  if (!searchKeyword.value) {
    return clientList.value
  }
  const keyword = searchKeyword.value.toLowerCase()
  return clientList.value.filter(client =>
    client.username?.toLowerCase().includes(keyword) ||
    client.realName?.toLowerCase().includes(keyword) ||
    client.phone?.toLowerCase().includes(keyword)
  )
})

const fetchClients = async () => {
  try {
    const res = await api.get('/api/client/list')
    clientList.value = res.data || []
    total.value = res.data?.length || 0
  } catch (err) {
    console.error('加载客户列表失败:', err)
    ElMessage.error('加载失败: ' + (err.response?.data || err.message))
    clientList.value = []
    total.value = 0
  }
}

const search = () => {
  // 搜索功能已通过computed实现，这里可以添加其他逻辑
  if (!searchKeyword.value) {
    ElMessage.info('请输入搜索关键词')
  }
}

const openDialog = (type, row = null) => {
  dialogTitle.value = type === 'add' ? '添加客户' : '编辑客户'
  form.value = row ? { ...row } : { id: null, userId: null, gender: '', idCard: '', address: '', source: '', remark: '' }
  dialogVisible.value = true
}

const saveClient = async () => {
  try {
    if (form.value.id) {
      await api.put('/api/client', form.value)
      ElMessage.success('更新成功')
    } else {
      await api.post('/api/client', form.value)
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    fetchClients()
  } catch (err) {
    ElMessage.error('操作失败')
  }
}

const deleteClient = (id) => {
  ElMessageBox.confirm('确定删除该客户?', '提示', {
    type: 'warning'
  }).then(async () => {
    await api.delete(`/api/client/${id}`)
    ElMessage.success('删除成功')
    fetchClients()
  })
}

const handleSizeChange = (val) => {
  pageSize.value = val
  fetchClients()
}

const handleCurrentChange = (val) => {
  page.value = val
  fetchClients()
}

onMounted(fetchClients)
</script>

<style scoped>
/* 使用统一设计系统样式 */
</style>