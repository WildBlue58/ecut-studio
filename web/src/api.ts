import { ElMessage, ElMessageBox } from 'element-plus'

export interface User { id: number; username: string; name: string; bio: string }
export interface Film { id: number; title: string; cover: string; synopsis: string; ownerId: number; director: string }

const stills = import.meta.env.BASE_URL + 'stills/'
export const covers: Record<string,string> = {
  rain: stills+'rain.jpg', sea: stills+'sea.jpg', night: stills+'night.jpg', campus: stills+'campus.jpg'
}

export const notify = (message: string) => ElMessage.success({ message, placement: 'bottom', grouping: true, duration: 2100 })

export function confirmAction(title: string, message: string, action: string) {
  return ElMessageBox.confirm(message, title, {
    confirmButtonText: action, cancelButtonText: '取消', closeOnClickModal: false,
    closeOnHashChange: true, customClass: 'studio-confirm'
  }).then(() => true, () => false)
}
let viewer = 0
export function setViewer(user: User | null) { viewer = user?.id || 0 }

export class ApiError extends Error {}

export async function api<T = void>(path: string, body?: unknown): Promise<T> {
  if (import.meta.env.MODE === 'pages') {
    if (body !== undefined) throw new ApiError('在线演示仅供浏览')
    const { preview } = await import('./preview')
    return preview(path) as T
  }
  try {
    const upload = body instanceof FormData
    const res = await fetch('/api' + path, body === undefined ? {} : {
      method: 'POST',
      headers: { 'X-Studio': String(viewer), ...(!upload ? { 'Content-Type': 'application/json' } : {}) },
      body: upload ? body : JSON.stringify(body)
    })
    if (res.status === 401) window.dispatchEvent(new Event('session-expired'))
    const raw = await res.text()
    const data = raw && res.headers.get('content-type')?.includes('json') ? JSON.parse(raw) : null
    if (!res.ok) throw new ApiError(data?.message || (res.status >= 500 ? '服务暂不可用，请稍后重试' : '操作失败，请核对信息'))
    return data
  } catch (error) {
    const message = error instanceof ApiError ? error.message : '连接中断，请检查网络后重试'
    ElMessage.error({ message, grouping: true })
    throw new ApiError(message)
  }
}
