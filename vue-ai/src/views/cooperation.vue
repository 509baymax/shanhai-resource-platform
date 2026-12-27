<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { api, me, admin, states, type Cooperation, updateInbox } from '../api'
const route = useRoute()
const project = route.path === '/home/project'
const options = project
  ? { '': '全部项目', ACCEPTED: '合作中', COMPLETED: '已完成' }
  : { '': '全部意向', ...states }
const rows = ref<Cooperation[]>([]),
  current = ref<Cooperation>(),
  busy = ref(false),
  page = ref(1)
const status = ref(String(route.query.status || '')),
  search = ref(''),
  received = ref(false)
const action = ref(''),
  note = ref(''),
  saving = ref(false)
const labels: Record<string, string> = {
  COMMENT: '记录沟通',
  ACCEPT: '同意合作',
  REJECT: '拒绝申请',
  PROGRESS: '更新进度',
  COMPLETE: '完成合作',
}
const filtered = computed(() =>
  rows.value.filter(
    (c) =>
      (!project || ['ACCEPTED', 'COMPLETED'].includes(c.status)) &&
      (!status.value || status.value === c.status) &&
      (!received.value || me.value?.id === c.receiverId) &&
      [c.supplyTitle, c.demandTitle, c.supplierName, c.demanderName].join(' ').includes(search.value),
  ),
)
watch([status, search, received], () => (page.value = 1))
async function load(id?: number) {
  busy.value = true
  try {
    rows.value = await api<Cooperation[]>('/cooperations')
    if (id) {
      current.value = rows.value.find((c) => c.id === id)
      if (!current.value) ElMessage.warning('未找到合作记录')
    }
    page.value = Math.max(1, Math.min(page.value, Math.ceil(filtered.value.length / 8)))
  } finally {
    busy.value = false
  }
}
function start(key: string) {
  note.value = ''
  action.value = key
}
async function save() {
  if (['PROGRESS','COMMENT'].includes(action.value) && !note.value) return ElMessage.warning('请填写记录内容')
  const id = current.value!.id
  saving.value = true
  try {
    await api('/cooperations/' + id + '/action', 'POST', { action: action.value, note: note.value })
    ElMessage.success('合作记录已更新')
    action.value = ''
    await load(id)
    await updateInbox()
  } finally {
    saving.value = false
  }
}
onMounted(() => load(Number(route.query.id)))
</script>
<template>
  <div class="bar">
    <h1>{{ project ? '项目跟踪' : '对接意向' }}</h1>
    <el-button @click="load()">刷新记录</el-button>
  </div>
  <div class="panel">
    <div class="filters">
      <el-input v-model.trim="search" clearable placeholder="搜索资源、需求或合作方" />
      <el-checkbox v-if="!admin" v-model="received">仅看收到的申请</el-checkbox>
    </div>
    <div class="pills">
      <button
        v-for="(label, key) in options"
        :key="key"
        :class="{ active: status === key }"
        @click="status = String(key)"
      >
        {{ label }}
      </button>
    </div>
    <el-table
      v-loading="busy"
      :data="filtered.slice((page - 1) * 8, page * 8)"
      empty-text="暂无符合条件的合作记录"
    >
      <el-table-column label="供应资源" min-width="210"
        ><template #default="{ row }"
          >{{ row.supplyTitle }}<small>{{ row.supplierName }}</small></template
        ></el-table-column
      >
      <el-table-column label="对接需求" min-width="210"
        ><template #default="{ row }"
          >{{ row.demandTitle }}<small>{{ row.demanderName }}</small></template
        ></el-table-column
      >
      <el-table-column v-if="project" label="最近动态" min-width="180" show-overflow-tooltip>
        <template #default="{row}">{{ row.progress.at(-1)?.content || '暂无记录' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt"  label="申请时间" width="160" />
      <el-table-column label="状态" width="105"
        ><template #default="{ row }"
          ><span :class="['badge', row.status]">{{ states[row.status] }}</span></template
        ></el-table-column
      >
      <el-table-column label="操作" fixed="right" width="105"
        ><template #default="{ row }"
          ><el-button link type="primary" @click="current = row">{{
            row.receiverId === me?.id && row.status === 'PENDING' ? '审核申请' : '查看详情'
          }}</el-button></template
        ></el-table-column
      >
    </el-table>
    <el-pagination
      :total="filtered.length"
      :page-size="8"
      v-model:current-page="page"
      layout="total,prev,pager,next"
    />
  </div>
  <el-drawer :model-value="!!current" @close="current = undefined" size="520px" title="合作详情">
    <template v-if="current">
      <div class="bar">
        <strong>合作单 #{{ current.id }}</strong
        ><span :class="['badge', current.status]">{{ states[current.status] }}</span>
      </div>
      <div class="info">
        <small>资源提供方 · {{ current.supplierName }}</small>
        <h3>{{ current.supplyTitle }}</h3>
        <small>资源需求方 · {{ current.demanderName }}</small>
        <h3>{{ current.demandTitle }}</h3>
      </div>
      <h3>申请说明</h3>
      <p class="description">{{ current.note || '未填写' }}</p>
      <small>申请于 {{ current.createdAt }}</small>
      <el-divider />
      <h3>沟通与进度</h3>
      <el-timeline
        ><el-timeline-item
          v-for="(item, i) in current.progress"
          :key="i"
          :timestamp="item.createdAt"
          type="primary"
          >{{ item.content }}<small>{{ item.authorName }}</small></el-timeline-item
        ></el-timeline
      >
      <p v-if="!current.progress.length" class="muted">暂无进度记录</p>
    </template>
    <template #footer>
      <template v-if="current && !admin">
        <el-button v-if="['PENDING','ACCEPTED'].includes(current.status)" @click="start('COMMENT')">记录沟通</el-button>
        <template v-if="current.status === 'PENDING' && current.receiverId === me?.id"
          ><el-button @click="start('REJECT')">拒绝申请</el-button
          ><el-button type="primary" @click="start('ACCEPT')">同意合作</el-button></template
        >
        <template v-if="current.status === 'ACCEPTED'"
          ><el-button @click="start('PROGRESS')">更新进度</el-button
          ><el-button type="primary" @click="start('COMPLETE')">完成合作</el-button></template
        >
      </template>
    </template>
  </el-drawer>
  <el-dialog
    :model-value="!!action"
    @close="action = ''"
    :title="labels[action]"
    width="450px"
    append-to-body
  >
    <p v-if="action === 'COMPLETE'">确认双方已完成本次合作？完成后将不能继续更新进度。</p>
    <el-input
      v-model.trim="note"
      type="textarea"
      :rows="4"
      :placeholder="action === 'COMMENT' ? '填写沟通内容，合作双方可见' : action === 'PROGRESS' ? '请填写最新进度' : '补充说明（选填）'"
      maxlength="500"
      show-word-limit
    />
    <template #footer
      ><el-button @click="action = ''">取消</el-button
      ><el-button type="primary" :loading="saving" @click="save"
        >确认{{ labels[action] }}</el-button
      ></template
    >
  </el-dialog>
</template>
