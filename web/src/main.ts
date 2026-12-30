import { createApp, defineAsyncComponent } from 'vue'
import { ElDialog } from 'element-plus'
import 'element-plus/es/components/dialog/style/css'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import 'element-plus/es/components/segmented/style/css'
import './style.css'
import { ApiError } from './api'
import App from './App.vue'

const app = createApp(import.meta.env.MODE === 'pages' ? defineAsyncComponent(() => import('./Pages.vue')) : App)
app.component('ElDialog', ElDialog)
app.config.errorHandler = error => {
  if (!(error instanceof ApiError)) console.error(error)
}
app.mount('#app')
