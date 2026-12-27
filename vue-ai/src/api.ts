import axios from 'axios'
import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

export interface User {
  id: number
  username: string
  realname: string
  role: number
  roleName: string
  status: number
}
export type Kind = 'SUPPLY' | 'DEMAND'
export interface Post {
  id: number
  type: Kind
  title: string
  category: string
  region: string
  description: string
  keywords: string
  quantity: string
  image: string
  ownerId: number
  ownerName: string
  createdAt: string
  status: string
  score?: number
  reason?: string
}
export interface Cooperation {
  id: number
  supplyId: number
  demandId: number
  supplyTitle: string
  demandTitle: string
  supplierName: string
  demanderName: string
  applicantId: number
  receiverId: number
  status: string
  createdAt: string
  note: string
  progress: { content: string; authorName: string; createdAt: string }[]
}
export interface Message {
  id: number
  content: string
  createdAt: string
  isRead: boolean
  cooperationId: number
}
export interface Stats {
  supplyCount: number
  demandCount: number
  cooperationCount: number
  completedCount: number
  userCount: number
  trend: { date: string; supply: number; demand: number }[]
  categories: { name: string; supply: number; demand: number }[]
}
export const roles = ['', '管理员', '资源提供方', '资源需求方']
export const me = ref<User>()
export const inbox = ref<Message[]>([])
export const unread = computed(() => inbox.value.filter((m) => !m.isRead).length)
export const ownerType = computed<Kind>(() => (me.value?.role === 2 ? 'SUPPLY' : 'DEMAND'))
export const admin = computed(() => me.value?.role === 1)
export const kindName = (t: string) => (t === 'SUPPLY' ? '资源' : '需求')
export const categories = ['农业', '教育', '医疗', '技术', '文旅', '人才']
export const states: Record<string, string> = {
  PENDING: '待审核',
  ACCEPTED: '合作中',
  REJECTED: '已拒绝',
  COMPLETED: '已完成',
}
export const confirmAction = async (message: string) =>
  ElMessageBox.confirm(message, '确认操作', {
    confirmButtonText: '确认',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(
    () => true,
    () => false,
  )
export async function api<T = void>(url: string, method = 'GET', data?: unknown, silent = false): Promise<T> {
  try {
    const r = await axios({ baseURL: '/api', url, method, data, timeout: 18000, validateStatus: () => true })
    const body = r.data
    if (r.status === 401 || body?.code === 401) {
      me.value = undefined
      inbox.value = []
      if (location.pathname.startsWith('/home')) location.replace('/')
    }
    if (body?.code !== 200) throw new Error(body?.message || body?.msg || '请求失败，请确认后端已启动')
    return body.data as T
  } catch (e) {
    const message = axios.isAxiosError(e) ? '连接失败，请检查网络或服务状态' : (e as Error).message
    if (!silent) ElMessage.error(message)
    throw e
  }
}
export async function updateInbox() {
  if (me.value) inbox.value = await api<Message[]>('/messages')
}
export function media(path: string) {
  return path.startsWith('/api/') ? path : '/api/' + path.replace(/^\//, '')
}
