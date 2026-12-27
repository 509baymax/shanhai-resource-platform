<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, CircleCheckFilled } from '@element-plus/icons-vue'
import { api, me, type User as Account } from '../api'

const route = useRoute()
const router = useRouter()
const register = computed(() => route.path === '/register')
const step = ref(0)
const busy = ref(false)
const form = reactive({ username: '', password: '', confirmPassword: '', realname: '', role: 2 })
watch(register, () => {
  step.value = 0
  form.password = form.confirmPassword = form.realname = ''
  form.role = 2
})
async function submit() {
  if (busy.value) return
  busy.value = true
  try {
    if (!register.value) {
      if (!form.username || !form.password) return ElMessage.warning('请填写用户名和密码')
      me.value = await api<Account>('/user/login', 'POST', {
        username: form.username, password: form.password,
      })
      await router.replace('/home')
    } else if (step.value === 0) {
      if (form.username.length < 3) return ElMessage.warning('用户名长度须为 3 至 20 位')
      if (await api<boolean>('/user/check?username=' + encodeURIComponent(form.username)))
        return ElMessage.warning('该用户名已存在')
      step.value = 1
    } else if (step.value === 1) {
      if (!form.realname) return ElMessage.warning('请填写个人或机构名称')
      if (form.password.length < 6 || form.password.length > 20 || !form.password.trim())
        return ElMessage.warning('密码长度须为 6 至 20 位，不能全为空格')
      if (form.password !== form.confirmPassword) return ElMessage.warning('两次输入的密码不一致')
      await api('/user/register', 'POST', form)
      form.password = form.confirmPassword = ''
      step.value = 2
    } else {
      await router.replace('/')
    }
  } catch {
    // api 已显示服务端的错误信息，保留表单以便修改。
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <div class="entrance">
    <form class="account" @submit.prevent="submit">
      <div class="auth-brand"><img src="/mark.svg" alt="" />山海相连</div>
      <h1>{{ register ? '注册账号' : '东西部资源对接系统' }}</h1>
      <el-steps v-if="register" align-center :active="step === 2 ? 3 : step" finish-status="success">
        <el-step title="校验用户" /><el-step title="校验密码" /><el-step title="注册完成" />
      </el-steps>
      <template v-if="step === 0">
        <label for="uname">用户名</label>
        <el-input id="uname" size="large" v-model.trim="form.username" autocomplete="username"
          maxlength="20" :disabled="busy" :prefix-icon="User" placeholder="请输入用户名" />
      </template>
      <template v-if="step === 1">
        <label for="display-name">个人或机构名称</label>
        <el-input id="display-name" size="large" v-model.trim="form.realname" maxlength="20" placeholder="请输入名称" />
        <label>账号身份</label>
        <el-radio-group v-model="form.role" aria-label="账号身份">
          <el-radio :value="2">资源提供方</el-radio><el-radio :value="3">资源需求方</el-radio>
        </el-radio-group>
      </template>
      <template v-if="!register || step === 1">
        <label for="pwd">密码</label>
        <el-input id="pwd" size="large" v-model="form.password" :prefix-icon="Lock" type="password"
          :autocomplete="register ? 'new-password' : 'current-password'" show-password
          :placeholder="register ? '6 至 20 位密码' : '请输入密码'" />
        <template v-if="register">
          <label for="confirm">确认密码</label>
          <el-input id="confirm" v-model="form.confirmPassword" type="password" :prefix-icon="Lock"
            show-password size="large" autocomplete="new-password" placeholder="请再次输入密码" />
        </template>
      </template>
      <div v-if="step===2" class="registered" role="status">
        <el-icon size="46"><CircleCheckFilled /></el-icon>
        <h2>注册成功</h2><p>现在可以使用 {{ form.username }} 登录了</p>
      </div>
      <div class="auth-actions">
        <el-button v-if="step===1" size="large" :disabled="busy" @click="step=0">上一步</el-button>
        <el-button class="signin" type="primary" native-type="submit" size="large" :loading="busy">
          {{ register ? ['验证用户名','确认注册','返回登录'][step] : '登录' }}
        </el-button>
      </div>
      <div class="switch" v-if="step!==2">
        {{ register ? '已有账号？' : '还没有账号？' }}
        <router-link :to="register ? '/' : '/register'">{{register ? '返回登录' : '立即注册'}}</router-link>
      </div>
    </form>
  </div>
</template>
