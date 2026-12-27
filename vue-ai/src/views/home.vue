<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  House,
  OfficeBuilding,
  Briefcase,
  Box,
  Document,
  Connection,
  Link,
  Bell,
  User,
  TrendCharts,
  Setting,
  SwitchButton,
  Fold,
} from '@element-plus/icons-vue'
import { api, me, roles, admin, inbox, unread, updateInbox, confirmAction } from '../api'
const route = useRoute(),
  router = useRouter(),
  menu = ref(false)
const links = [
  { key: '', label: '工作台', icon: House },
  { key: '/resource', label: '资源大厅', icon: Box },
  { key: '/demand', label: '需求大厅', icon: Document },
  { key: '/match', label: '供需匹配', icon: Connection },
  { key: '/cooperation', label: '对接意向', icon: Link },
  { key: '/project', label: '项目跟踪', icon: Briefcase },
  { key: '/org', label: '机构名录', icon: OfficeBuilding },
  { key: '/stats', label: '数据统计', icon: TrendCharts },
  { key: '/messages', label: '消息中心', icon: Bell },
  { key: '/user', label: '用户管理', icon: User },
  { key: '/profile', label: '个人中心', icon: Setting },
]
const active = computed(() => links.find((t) => route.path === '/home' + t.key)?.label)
async function logout() {
  if (!(await confirmAction('确定退出当前账号吗？'))) return
  await api('/logout', 'POST')
  me.value = undefined
  inbox.value = []
  await router.replace('/')
}
let timer: number
onMounted(() => {
  updateInbox().catch(() => {})
  timer = window.setInterval(() => {
    if (!document.hidden) updateInbox().catch(() => {})
  }, 30000)
})
onUnmounted(() => clearInterval(timer))
</script>
<template>
  <div v-if="me">
    <div class="veil" v-if="menu" @click="menu = false" />
    <aside :class="{ open: menu }">
      <div class="brand"><img src="/mark.svg" alt="" />山海相连</div>
      <nav>
        <template v-for="(item, i) of links" :key="item.key">
          <small v-if="i === 0 || item.key === '/messages'">{{ i === 0 ? '业务空间' : '账号与管理' }}</small>
          <router-link v-if="admin || item.key !== '/user'" :to="'/home' + item.key" @click="menu = false">
            <el-icon><component :is="item.icon" /></el-icon>{{ item.label
            }}<em v-if="item.key === '/messages' && unread">{{ unread }}</em>
          </router-link>
        </template>
      </nav>
      <button class="out" @click="logout">
        <el-icon><SwitchButton /></el-icon>退出登录
      </button>
    </aside>
    <main>
      <header>
        <button class="mobile" @click="menu = true" aria-label="菜单">
          <el-icon><Fold /></el-icon>
        </button>
        <div class="crumb">
          东西部资源对接系统 <b>/</b> <strong>{{ active }}</strong>
        </div>
        <router-link title="消息中心" to="/home/messages"
          ><el-badge is-dot :hidden="!unread"
            ><el-icon :size="20"><Bell /></el-icon></el-badge
        ></router-link>
        <router-link class="identity" to="/home/profile"
          ><span class="avatar">{{ me.realname?.slice(0, 1) }}</span>
          <div>
            {{ me.realname }}<small>{{ roles[me.role] }}</small>
          </div></router-link
        >
      </header>
      <section class="wrap"><router-view :key="route.path" /></section>
    </main>
  </div>
</template>
