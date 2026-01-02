import { createApp } from 'vue'
import App from './App.vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import { createPinia } from 'pinia'
import router from './router'
import './styles/common.css' // 引入统一设计系统样式

// 全局注册所有 Element Plus 图标（可选，但推荐）
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

// 全局注册 ElMessage、ElMessageBox 等组件
import { ElMessage, ElMessageBox } from 'element-plus'

const app = createApp(App)
app.use(ElementPlus)
app.use(createPinia())
app.use(router)

// 注册图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

// 全局挂载 ElMessage 和 ElMessageBox
app.config.globalProperties.$message = ElMessage
app.config.globalProperties.$msgbox = ElMessageBox
app.config.globalProperties.$alert = ElMessageBox.alert
app.config.globalProperties.$confirm = ElMessageBox.confirm
app.config.globalProperties.$prompt = ElMessageBox.prompt

app.mount('#app')