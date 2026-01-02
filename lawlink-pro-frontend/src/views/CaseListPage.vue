<template>
  <div class="page-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="page-header-content">
        <div class="page-header-left">
          <h1 class="page-title">
            <el-icon class="page-title-icon"><Files /></el-icon>
            案件管理
          </h1>
          <p class="page-subtitle">管理所有案件信息与进度</p>
        </div>
        <div class="page-header-right">
          <el-input 
            v-model="searchKeyword" 
            placeholder="搜索案件编号/标题/客户/律师" 
            style="width: 300px;"
            clearable
            @keyup.enter="search">
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button type="primary" @click="search" :icon="Search">搜索</el-button>
          <el-button type="success" @click="openDialog('add')" :icon="Plus">添加案件</el-button>
        </div>
      </div>
    </div>

    <!-- 内容区域 -->
    <el-card class="unified-card">
      <el-table :data="filteredCases" style="width: 100%" border row-key="id" stripe>
      <el-table-column type="expand">
        <template #default="props">
          <div>
            <h4>案件进度</h4>
            <el-timeline>
              <el-timeline-item v-for="progress in props.row.progressList" :key="progress.id" :timestamp="progress.createdAt">
                <el-card>
                  <p>{{ progress.content }}</p>
                  <small>创建人: {{ progress.createdByName }}</small>
                </el-card>
              </el-timeline-item>
            </el-timeline>
            <el-button type="text" @click="openProgressDialog(props.row)">添加进度</el-button>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="caseNo" label="案件编号" />
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="type" label="类型" />
      <el-table-column prop="clientName" label="客户" />
      <el-table-column prop="lawyerName" label="律师" />
      <el-table-column prop="status" label="状态" />
      <el-table-column prop="amount" label="标的金额" />
      <el-table-column label="操作" width="150">
        <template #default="{ row }">
          <el-button type="text" @click="openDialog('edit', row)">编辑</el-button>
          <el-button type="text" @click="deleteCase(row.id)">删除</el-button>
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

    <!-- 添加/编辑案件对话框 -->
    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="600px">
      <el-form :model="form" ref="caseForm">
        <el-form-item label="案件编号">
          <el-input v-model="form.caseNo" />
        </el-form-item>
        <el-form-item label="标题">
          <el-input v-model="form.title" />
        </el-form-item>
        <el-form-item label="类型">
          <el-input v-model="form.type" />
        </el-form-item>
        <el-form-item label="客户ID">
          <el-input v-model="form.clientId" />
        </el-form-item>
        <el-form-item label="律师ID">
          <el-input v-model="form.lawyerId" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" placeholder="请选择">
            <el-option label="待处理" value="PENDING" />
            <el-option label="进行中" value="PROCESSING" />
            <el-option label="已结案" value="CLOSED" />
            <el-option label="已归档" value="ARCHIVED" />
          </el-select>
        </el-form-item>
        <el-form-item label="标的金额">
          <el-input v-model="form.amount" type="number" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveCase">确定</el-button>
      </template>
    </el-dialog>

    <!-- 添加进度对话框 -->
    <el-dialog title="添加进度" v-model="progressDialogVisible" width="500px">
      <el-form :model="progressForm">
        <el-form-item label="进度内容">
          <el-input v-model="progressForm.content" type="textarea" />
        </el-form-item>
        <el-form-item label="创建人ID">
          <el-input v-model="progressForm.createdBy" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="progressDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveProgress">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../utils/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Files, Search, Plus } from '@element-plus/icons-vue'

const caseList = ref([])
const searchKeyword = ref('')
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const dialogVisible = ref(false)
const dialogTitle = ref('添加案件')
const form = ref({
  id: null,
  caseNo: '',
  title: '',
  type: '',
  clientId: null,
  lawyerId: null,
  status: 'PENDING',
  amount: null,
  description: ''
})

const progressDialogVisible = ref(false)
const progressForm = ref({
  caseId: null,
  content: '',
  createdBy: null
})

const filteredCases = computed(() => {
  if (!searchKeyword.value) return caseList.value
  const keyword = searchKeyword.value.toLowerCase()
  return caseList.value.filter(cases =>
    cases.caseNo?.toLowerCase().includes(keyword) ||
    cases.title?.toLowerCase().includes(keyword) ||
    cases.clientName?.toLowerCase().includes(keyword) ||
    cases.lawyerName?.toLowerCase().includes(keyword)
  )
})

const fetchCases = async () => {
  try {
    const res = await api.get('/api/cases/list')
    caseList.value = res.data
    total.value = res.data.length
  } catch (err) {
    ElMessage.error('加载失败')
  }
}

const openDialog = (type, row = null) => {
  dialogTitle.value = type === 'add' ? '添加案件' : '编辑案件'
  form.value = row ? { ...row } : { id: null, caseNo: '', title: '', type: '', clientId: null, lawyerId: null, status: 'PENDING', amount: null, description: '' }
  dialogVisible.value = true
}

const saveCase = async () => {
  try {
    if (form.value.id) {
      await api.put('/api/cases', form.value)
      ElMessage.success('更新成功')
    } else {
      await api.post('/api/cases', form.value)
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    fetchCases()
  } catch (err) {
    ElMessage.error('操作失败')
  }
}

const deleteCase = (id) => {
  ElMessageBox.confirm('确定删除该案件?', '提示', {
    type: 'warning'
  }).then(async () => {
    await api.delete(`/api/cases/${id}`)
    ElMessage.success('删除成功')
    fetchCases()
  })
}

const openProgressDialog = (row) => {
  progressForm.value.caseId = row.id
  progressForm.value.createdBy = userStore.user.id  // 当前登录用户ID
  progressDialogVisible.value = true
}

const saveProgress = async () => {
  try {
    await api.post('/api/cases/progress', progressForm.value)
    ElMessage.success('进度添加成功')
    progressDialogVisible.value = false
    fetchCases()  // 刷新案件列表
  } catch (err) {
    ElMessage.error('添加失败')
  }
}
const search = () => {
  ElMessage.info('搜索功能待实现')  // ←←← 加这行，消除警告
  // 后续加搜索逻辑：根据searchKeyword过滤
}
const handleSizeChange = (val) => {
  pageSize.value = val
  fetchCases()
}

const handleCurrentChange = (val) => {
  page.value = val
  fetchCases()
}

onMounted(fetchCases)
</script>

<style scoped>
/* 使用统一设计系统样式 */
.unified-card {
  margin-top: var(--spacing-lg);
}

.unified-card :deep(.el-table) {
  border-radius: var(--radius-md);
  overflow: hidden;
}

.unified-card :deep(.el-table__header) {
  background: var(--bg-secondary);
}

.unified-card :deep(.el-table__row:hover) {
  background: var(--bg-secondary);
}
</style>