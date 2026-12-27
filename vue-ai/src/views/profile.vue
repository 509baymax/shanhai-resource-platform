<script setup lang="ts">
import { reactive, ref } from 'vue'
import { api, me, roles, type User } from '../api'
import { ElMessage } from 'element-plus'
const model = reactive({ realname: me.value!.realname, oldPassword: '', password: '', confirm: '' })
const busy = ref(false)
async function save() {
  const { realname, oldPassword, password, confirm } = model
  if (!realname) return ElMessage.warning('请填写名称')
  if (password || oldPassword || confirm) {
    if (!oldPassword || password.length < 6 || password.length > 20)
      return ElMessage.warning('请填写原密码及 6 至 20 位新密码')
    if (password !== confirm) return ElMessage.warning('两次输入的新密码不一致')
  }
  busy.value = true
  try {
    me.value = await api<User>('/me', 'PUT', password ? { realname, password, oldPassword } : { realname })
    model.oldPassword = model.password = model.confirm = ''
    ElMessage.success('个人资料已更新')
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <h1>个人中心</h1>
  <div class="panel narrow" v-if="me">
    <div class="line">
      <span class="avatar">{{ me.realname[0] }}</span>
      <h2>{{ me.username }}</h2>
      <span class="badge">{{ roles[me.role] }}</span>
    </div>
    <el-divider />
    <el-form label-position="top" @submit.prevent="save">
      <el-form-item label="个人或机构名称"
        ><el-input v-model.trim="model.realname" maxlength="20"
      /></el-form-item>
      <h3>修改密码</h3>
      <p class="muted">无需修改密码时，请将下方三项留空。</p>
      <el-form-item label="原密码"
        ><el-input v-model="model.oldPassword" type="password" autocomplete="current-password" show-password
      /></el-form-item>
      <el-form-item label="新密码"
        ><el-input v-model="model.password" type="password" autocomplete="new-password" show-password
      /></el-form-item>
      <el-form-item label="确认新密码"
        ><el-input v-model="model.confirm" type="password" autocomplete="new-password" show-password
      /></el-form-item>
      <el-button type="primary" :loading="busy" native-type="submit">保存修改</el-button>
    </el-form>
  </div>
</template>
