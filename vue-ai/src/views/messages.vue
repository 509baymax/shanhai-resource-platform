<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Bell } from '@element-plus/icons-vue'
import { api, inbox, unread, updateInbox, type Message } from '../api'
const router = useRouter(),
  only = ref(false),
  page = ref(1)
const list = computed(() => inbox.value.filter((m) => !only.value || !m.isRead))
async function read(m?: Message) {
  await api('/messages' + (m ? '/' + m.id : '') + '/read', 'PUT')
  inbox.value.forEach((n) => {
    if (!m || n.id === m.id) n.isRead = true
  })
  page.value = Math.min(page.value, Math.max(1, Math.ceil(list.value.length / 10)))
}
async function open(m: Message) {
  if (!m.isRead) await read(m)
  await router.push('/home/cooperation?id=' + m.cooperationId)
}
function filterMessages(unreadOnly: boolean) {
  only.value = unreadOnly
  page.value = 1
}
onMounted(updateInbox)
</script>
<template>
  <div class="bar">
    <h1>消息中心</h1>
    <el-button :disabled="!unread" @click="read()">全部标为已读</el-button>
  </div>
  <div class="panel">
    <div class="pills">
      <button
        :class="{ active: !only }"
        @click="filterMessages(false)"
      >
        全部消息</button
      ><button
        :class="{ active: only }"
        @click="filterMessages(true)"
      >
        未读 {{ unread }}
      </button>
    </div>
    <div
      v-for="m in list.slice((page - 1) * 10, page * 10)"
      :key="m.id"
      class="msg"
      :class="{ read: m.isRead }"
    >
      <el-icon><Bell /></el-icon>
      <div>
        {{ m.content }}<small>{{ m.createdAt }}</small>
      </div>
      <el-button v-if="!m.isRead" link @click="read(m)">标为已读</el-button
      ><el-button v-if="m.cooperationId" link type="primary" @click="open(m)">查看合作</el-button>
    </div>
    <el-empty v-if="!list.length" description="暂无消息" />
    <el-pagination
      v-if="list.length > 10"
      :total="list.length"
      v-model:current-page="page"
      layout="prev,pager,next"
    />
  </div>
</template>

