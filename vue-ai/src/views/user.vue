<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { api, me, roles, type User, confirmAction } from '../api'
const page = ref(1),
  total = ref(0),
  rows = ref<User[]>([]),
  busy = ref(false),
  visible = ref(false),
  saving = ref(false)
const filters = reactive({ username: '', role: '', status: '' })
const blank = () => ({
  id: undefined as number | undefined,
  username: '',
  realname: '',
  role: 2,
  status: 1,
  password: '',
})
const form = ref(blank())
async function load(reset = false) {
  if (reset) page.value = 1
  busy.value = true
  try {
    const params = new URLSearchParams({ page: String(page.value), pageSize: '10' })
    Object.entries(filters).forEach(([k, v]) => {
      if (v !== '' && v != null) params.set(k, String(v))
    })
    const data = await api<{ records: User[]; total: number }>('/user?' + params)
    rows.value = data.records
    total.value = data.total
  } finally {
    busy.value = false
  }
}
function edit(row?: User) {
  form.value = row
    ? {
        id: row.id,
        username: row.username,
        realname: row.realname,
        role: row.role,
        status: row.status,
        password: '',
      }
    : blank()
  visible.value = true
}
async function save() {
  const { username, realname, password, id } = form.value
  if (!username || !realname) return ElMessage.warning('请完整填写用户名和名称')
  if ((!id || password) && (password.length < 6 || password.length > 20))
    return ElMessage.warning('密码长度为 6 至 20 位')
  saving.value = true
  try {
    await api('/user', id ? 'PUT' : 'POST', form.value)
    visible.value = false
    ElMessage.success('用户已保存')
    await load(!id)
  } finally {
    saving.value = false
  }
}
async function change(row: User, del = false) {
  const label = del ? '删除' : row.status ? '禁用' : '启用'
  if (!(await confirmAction('确定' + label + '用户「' + row.username + '」吗？'))) return
  await api('/user/' + row.id + (del ? '' : '/status/' + (1 - row.status)), del ? 'DELETE' : 'PUT')
  if (del && page.value > 1 && rows.value.length === 1) page.value--
  ElMessage.success('已' + label)
  await load()
}
onMounted(() => load())
</script>
<template>
  <div class="bar">
    <h1>用户管理</h1>
    <el-button type="primary" :icon="Plus" @click="edit()">新增用户</el-button>
  </div>
  <div class="panel">
    <form class="filters" @submit.prevent="load(true)">
      <el-input v-model.trim="filters.username" clearable placeholder="搜索用户名" @clear="load(true)" />
      <el-select v-model="filters.role" placeholder="全部角色" clearable @change="load(true)"
        ><el-option v-for="(r, i) of roles.slice(1)" :key="r" :value="String(i + 1)" :label="r"
      /></el-select>
      <el-select v-model="filters.status" clearable placeholder="全部状态" @change="load(true)"
        ><el-option value="1" label="启用" /><el-option value="0" label="禁用"
      /></el-select>
      <el-button type="primary" native-type="submit">查询</el-button>
    </form>
    <el-table :data="rows" v-loading="busy" empty-text="没有符合条件的用户">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" min-width="135" />
      <el-table-column prop="realname" label="名称" min-width="180" />
      <el-table-column label="角色" min-width="118"
        ><template #default="{ row }">{{ roles[row.role] }}</template></el-table-column
      >
      <el-table-column label="状态" width="90"
        ><template #default="{ row }"
          ><span class="badge" :class="{ off: !row.status }">{{
            row.status ? '启用' : '禁用'
          }}</span></template
        ></el-table-column
      >
      <el-table-column label="操作" width="180" fixed="right"
        ><template #default="{ row }">
          <router-link v-if="row.id === me?.id" to="/home/profile">我的资料</router-link>
          <template v-else
            ><el-button link type="primary" @click="edit(row)">编辑</el-button
            ><el-button link @click="change(row)">{{ row.status ? '禁用' : '启用' }}</el-button
            ><el-button link type="danger" @click="change(row, true)">删除</el-button></template
          >
        </template></el-table-column
      >
    </el-table>
    <el-pagination
      v-model:current-page="page"
      :total="total"
      :page-size="10"
      layout="total,prev,pager,next"
      @current-change="load()"
    />
  </div>
  <el-dialog v-model="visible" :title="form.id ? '编辑用户' : '新增用户'" width="460px">
    <el-form label-position="top">
      <el-form-item label="用户名"><el-input v-model.trim="form.username" maxlength="20" /></el-form-item>
      <el-form-item label="个人或机构名称"
        ><el-input v-model.trim="form.realname" maxlength="20"
      /></el-form-item>
      <el-form-item label="密码"
        ><el-input
          v-model="form.password"
          type="password"
          autocomplete="new-password"
          show-password
          :placeholder="form.id ? '不修改请留空' : '6 至 20 位密码'"
      /></el-form-item>
      <el-form-item label="角色"
        ><el-radio-group v-model="form.role"
          ><el-radio v-for="(r, i) of roles.slice(1)" :key="r" :value="i + 1">{{
            r
          }}</el-radio></el-radio-group
        ></el-form-item
      >
      <el-form-item label="状态"
        ><el-switch
          v-model="form.status"
          :active-value="1"
          :inactive-value="0"
          active-text="启用"
          inactive-text="禁用"
      /></el-form-item>
    </el-form>
    <template #footer
      ><el-button @click="visible = false">取消</el-button
      ><el-button type="primary" :loading="saving" @click="save">保存</el-button></template
    >
  </el-dialog>
</template>
