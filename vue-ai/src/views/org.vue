<script setup lang="ts">
import {computed, onMounted, ref, watch} from 'vue'
import {api, type Post, kindName} from '../api'

interface Org { id:number; name:string; type:string; categories:string[]; posts:Post[] }
const query = ref('')
const type = ref('')
const page = ref(1)
const selected = ref<Org>()
const loading = ref(false)
const groups = ref<Org[]>([])
onMounted(async () => {
  loading.value = true
  try {
    const index = new Map<number, Org>()
    for (const post of await api<Post[]>('/posts')) {
      const org: Org = index.get(post.ownerId) ?? {
        id:post.ownerId, name:post.ownerName, type:post.type, categories:[], posts:[]
      }
      if (!org.categories.includes(post.category)) org.categories.push(post.category)
      org.posts.push(post)
      index.set(org.id, org)
    }
    groups.value = Array.from(index.values())
  } finally { loading.value = false }
})
const filtered = computed(() => groups.value.filter(org =>
  (!type.value || org.type === type.value) &&
  [org.name, ...org.categories, ...org.posts.map(p => p.title)].join(' ').includes(query.value)
))
watch([query,type], () => page.value = 1)
</script>
<template>
  <div class="bar"><h1>机构名录</h1><span class="muted">已发布供需信息的机构与个人</span></div>
  <div class="panel">
    <div class="filters">
      <el-input v-model.trim="query" clearable placeholder="搜索名称、分类或发布标题" />
      <el-select v-model="type" aria-label="发布身份">
        <el-option label="全部身份" value="" />
        <el-option label="资源提供方" value="SUPPLY" />
        <el-option label="资源需求方" value="DEMAND" />
      </el-select>
    </div>
    <el-table :data="filtered.slice((page-1)*10,page*10)" v-loading="loading">
      <el-table-column label="机构或个人" prop="name" min-width="180" />
      <el-table-column label="身份" min-width="130">
        <template #default="{ row }">{{ row.type === 'SUPPLY' ? '资源提供方' : '资源需求方' }}</template>
      </el-table-column>
      <el-table-column label="业务分类" min-width="170">
        <template #default="{ row }">{{ row.categories.join('、') }}</template>
      </el-table-column>
      <el-table-column label="发布数" width="96">
        <template #default="{ row }">{{ row.posts.length }}</template>
      </el-table-column>
      <el-table-column fixed="right" label="操作" width="118">
        <template #default="{ row }"><el-button link type="primary" @click="selected=row">查看发布</el-button></template>
      </el-table-column>
    </el-table>
    <el-pagination :total="filtered.length" :page-size="10" v-model:current-page="page" layout="total,prev,pager,next" />
  </div>
  <el-drawer :model-value="!!selected" @close="selected=undefined" :title="selected?.name" size="min(490px, 96vw)">
    <router-link v-for="post in selected?.posts" :key="post.id" class="entry"
      :to="{path:post.type==='SUPPLY'?'/home/resource':'/home/demand',query:{id:post.id}}">
      <small>{{ kindName(post.type) }} · {{ post.category }} · {{ post.status==='OPEN'?'对接中':'已关闭' }}</small>
      <h3>{{post.title}}</h3>
      <div class="muted">{{post.region}} · {{post.quantity}}</div>
    </router-link>
  </el-drawer>
</template>
<style scoped>
.entry {display:block;padding:18px 4px;border-bottom:1px solid var(--line)}
.entry h3 {margin:6px 0}
.entry:hover h3 {color:var(--accent)}
</style>
