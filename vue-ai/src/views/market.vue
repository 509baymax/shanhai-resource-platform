<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Search, Location, ArrowRight, Upload } from '@element-plus/icons-vue'
import {
  api,
  type Post,
  type Kind,
  me,
  ownerType,
  admin,
  kindName,
  categories,
  confirmAction,
  media,
} from '../api'
const route = useRoute(),
  router = useRouter()
const matching = route.path === '/home/match'
const type: Kind = route.path === '/home/resource' ? 'SUPPLY' : 'DEMAND'
const name = kindName(type)
const own = ref(false),
  status = ref(''),
  category = ref(''),
  search = ref(''),
  page = ref(1)
const posts = ref<Post[]>([]),
  matches = ref<Post[]>([]),
  source = ref<number>()
const detail = ref<Post>(),
  editor = ref(false),
  applying = ref(false),
  target = ref<Post>(),
  myId = ref<number>(),
  note = ref('')
const busy = ref(false),
  saving = ref(false),
  uploading = ref(false)
const publishPath = computed(() => (ownerType.value === 'SUPPLY' ? '/home/resource' : '/home/demand'))
const blank = () => ({
  id: 0,
  type,
  title: '',
  category: '',
  region: '',
  keywords: '',
  description: '',
  quantity: '',
  image: '',
  status: 'OPEN',
})
const form = ref(blank())
const eligible = computed(() =>
  posts.value.filter((p) => p.status === 'OPEN' && (admin.value || p.ownerId === me.value?.id)),
)
const selected = computed(() => eligible.value.find((p) => p.id === source.value))
const listing = computed(() => {
  if (matching) return matches.value
  return posts.value.filter(
    (p) =>
      p.type === type &&
      (!category.value || p.category === category.value) &&
      (!own.value || me.value?.id === p.ownerId) &&
      (!status.value || p.status === status.value) &&
      [p.title, p.keywords, p.region, p.ownerName, p.description]
        .join(' ')
        .toLowerCase()
        .includes(search.value.toLowerCase()),
  )
})
watch([category, own, status, search], () => (page.value = 1))
const editable = (p: Post) => admin.value || p.ownerId === me.value?.id
const canApply = (p: Post) => !admin.value && p.type !== ownerType.value && p.status === 'OPEN'
const view = (p: Post) => {
  detail.value = p
}
const label = (p: Post) => '【' + kindName(p.type) + '】' + p.title + ' · ' + p.region
async function recommend(id: number) {
  source.value = id
  busy.value = true
  matches.value = []
  page.value = 1
  try {
    const results = await api<Post[]>('/matches/' + id)
    if (source.value === id) matches.value = results
  } finally {
    if (source.value === id) busy.value = false
  }
}
async function load() {
  busy.value = true
  try {
    posts.value = await api<Post[]>('/posts')
    if (matching && eligible.value.length) {
      const id = eligible.value.find((p) => p.id === Number(route.query.id))?.id || eligible.value[0]!.id
      await recommend(id)
    }
    if (!matching && route.query.id)
      detail.value = posts.value.find((p) => p.id === Number(route.query.id) && p.type === type)
    if (!matching && route.query.new && type === ownerType.value && !admin.value) edit()
    if (!matching && (route.query.id || route.query.new)) await router.replace(route.path)
    page.value = Math.max(1, Math.min(page.value, Math.ceil(listing.value.length / 9)))
  } finally {
    busy.value = false
  }
}
function edit(p?: Post) {
  form.value = p
    ? {
        id: p.id,
        type: p.type,
        title: p.title,
        category: p.category,
        region: p.region,
        keywords: p.keywords,
        description: p.description,
        quantity: p.quantity,
        image: p.image,
        status: p.status,
      }
    : blank()
  detail.value = undefined
  editor.value = true
}
async function upload(e: Event) {
  const input = e.target as HTMLInputElement,
    file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (file.size > 5242880 || !['image/jpeg', 'image/png'].includes(file.type))
    return ElMessage.warning('请选择 5 MB 以内的 JPG 或 PNG 图片')
  uploading.value = true
  const data = new FormData()
  data.append('file', file)
  try {
    form.value.image = await api<string>('/upload/file', 'POST', data)
  } finally {
    uploading.value = false
  }
}
async function save() {
  const { id, ...data } = form.value
  if (!data.title || !data.category || !data.region || !data.keywords || !data.description || !data.quantity)
    return ElMessage.warning('请完整填写标题、类别、地区、数量、关键词和说明')
  saving.value = true
  try {
    await api(id ? '/posts/' + id : '/posts', id ? 'PUT' : 'POST', data)
    editor.value = false
    ElMessage.success(id ? '修改已保存' : '发布成功')
    if (!id) {
      search.value = category.value = status.value = ''
      page.value = 1
    }
    await load()
  } finally {
    saving.value = false
  }
}
async function remove(p: Post) {
  if (!(await confirmAction('确定删除「' + p.title + '」吗？'))) return
  await api('/posts/' + p.id, 'DELETE')
  detail.value = undefined
  ElMessage.success('已删除')
  await load()
}
function apply(p: Post) {
  target.value = p
  note.value = ''
  myId.value = selected.value?.id || eligible.value[0]?.id
  applying.value = true
}
async function submit() {
  const p = target.value
  if (!p || !myId.value) return
  const args =
    p.type === 'SUPPLY' ? { supplyId: p.id, demandId: myId.value } : { supplyId: myId.value, demandId: p.id }
  saving.value = true
  try {
    await api('/cooperations', 'POST', { ...args, note: note.value })
    applying.value = false
    detail.value = undefined
    ElMessage.success('申请已发送，等待对方审核')
    await router.push('/home/cooperation')
  } finally {
    saving.value = false
  }
}
const goTop = () => window.scrollTo(0, 0)
onMounted(load)
</script>
<template>
  <div class="bar">
    <h1>{{ matching ? '供需匹配' : name + '大厅' }}</h1>
    <el-button v-if="!matching && !admin && type === ownerType" :icon="Plus" type="primary" @click="edit()"
      >发布{{ name }}</el-button
    >
  </div>
  <div class="panel find" v-if="matching">
    <h3>{{ admin ? '选择一条供需信息' : '选择我的' + kindName(ownerType) }}</h3>
    <el-select
      v-if="eligible.length"
      v-model="source"
      filterable
      size="large"
      @change="recommend"
      placeholder="选择进行匹配的信息"
    >
      <el-option v-for="p in eligible" :key="p.id" :label="label(p)" :value="p.id" />
    </el-select>
    <div v-else-if="!busy">
      暂无可匹配的开放信息。<router-link v-if="!admin" :to="publishPath + '?new=1'">去发布</router-link>
    </div>
    <p class="muted">
      同类加 50 分，按需求关键词命中比例加 0–30 分，地区相同加 20 分。优先展示同类或有共同关键词的供需信息。
    </p>
  </div>
  <div class="panel" v-else>
    <div class="filters">
      <el-input
        placeholder="搜索标题、地区、关键词或发布方"
        v-model.trim="search"
        clearable
        :prefix-icon="Search"
      />
      <el-select v-model="status" placeholder="全部状态" clearable
        ><el-option value="OPEN" label="对接中" /><el-option value="CLOSED" label="已关闭"
      /></el-select>
      <el-checkbox v-if="!admin && type === ownerType" v-model="own">仅看我发布的</el-checkbox>
    </div>
    <div class="pills">
      <button
        v-for="c in ['', ...categories]"
        :key="c"
        :class="{ active: category === c }"
        @click="category = c"
      >
        {{ c || '全部分类' }}
      </button>
    </div>
  </div>
  <div class="bar count">
    <h3>
      {{ matching ? '匹配结果' : '全部' + name }} <span class="muted">· {{ listing.length }} 条</span>
    </h3>
    <span class="muted">{{ matching ? '按匹配分排序' : '按发布时间排序' }}</span>
  </div>
  <div v-loading="busy" style="min-height: 175px">
    <div class="cards">
      <article class="post panel" v-for="p in listing.slice((page - 1) * 9, page * 9)" :key="p.id">
        <button class="cover" @click="view(p)" :aria-label="p.title">
          <img :src="p.image ? media(p.image) : '/theme-' + p.category + '.svg'" alt="" />
          <span>{{ p.category }} · {{ kindName(p.type) }}</span>
          <b v-if="matching">{{ p.score }} 分</b>
        </button>
        <div class="postbody">
          <button class="posttitle" @click="view(p)" :title="p.title">{{ p.title }}</button>
          <div class="line meta">
            <el-icon><Location /></el-icon><span>{{ p.region }}</span
            ><i />{{ p.quantity }}
          </div>
          <p class="excerpt">{{ matching ? p.reason : p.description }}</p>
          <div class="line who">
            <span>{{ p.ownerName }}</span
            ><em :class="['badge', { off: p.status !== 'OPEN' }]">{{
              p.status === 'OPEN' ? '对接中' : '已关闭'
            }}</em>
          </div>
          <div class="actions">
            <el-button link type="primary" @click="view(p)"
              >查看详情<el-icon><ArrowRight /></el-icon
            ></el-button>
            <div v-if="!matching && editable(p)">
              <el-button link @click="edit(p)">编辑</el-button
              ><el-button link type="danger" @click="remove(p)">删除</el-button>
            </div>
            <el-button v-else-if="canApply(p)" size="small" type="primary" plain @click="apply(p)"
              >申请合作</el-button
            >
          </div>
        </div>
      </article>
    </div>
    <el-empty
      v-if="!listing.length && !busy"
      :description="matching ? '暂无符合条件的信息，请尝试其他条目' : '暂无符合条件的信息，请调整筛选条件'"
    />
  </div>
  <el-pagination
    v-if="listing.length > 9"
    :page-size="9"
    :total="listing.length"
    v-model:current-page="page"
    layout="prev,pager,next"
    @current-change="goTop"
  />
  <el-dialog
    :model-value="!!detail"
    @close="detail = undefined"
    width="560px"
    :title="detail ? kindName(detail.type) + '详情' : ''"
  >
    <template v-if="detail">
      <img class="preview" v-if="detail.image" :src="media(detail.image)" alt="发布配图" />
      <h2>{{ detail.title }}</h2>
      <p class="muted">{{ detail.ownerName }} · {{ detail.createdAt }}</p>
      <div class="line">
        <span class="badge">{{ detail.category }}</span
        >{{ detail.region }} · {{ detail.quantity }}
      </div>
      <p class="description">{{ detail.description }}</p>
      <p>关键词：{{ detail.keywords }}</p>
      <p v-if="detail.reason" class="score">{{ detail.score }} 分 · {{ detail.reason }}</p>
    </template>
    <template #footer>
      <template v-if="detail">
        <el-button @click="detail = undefined">关闭</el-button>
        <el-button
          v-if="!matching && editable(detail) && detail.status === 'OPEN'"
          @click="router.push('/home/match?id=' + detail.id)"
          type="primary"
          >查看匹配</el-button
        >
        <el-button v-if="canApply(detail)" @click="apply(detail)" type="primary">申请合作</el-button>
      </template>
    </template>
  </el-dialog>
  <el-dialog
    v-model="editor"
    :title="(form.id ? '编辑' : '发布') + name"
    width="610px"
    top="5vh"
    :close-on-click-modal="false"
    :show-close="!uploading"
    :close-on-press-escape="!uploading"
  >
    <el-form label-position="top">
      <el-form-item label="标题" required
        ><el-input
          v-model.trim="form.title"
          placeholder="简要描述供应或采购内容"
          maxlength="80"
          show-word-limit
      /></el-form-item>
      <div class="two">
        <el-form-item label="类别" required
          ><el-select v-model="form.category" placeholder="请选择类别"
            ><el-option v-for="c in categories" :key="c" :value="c" /></el-select
        ></el-form-item>
        <el-form-item :label="type === 'SUPPLY' ? '资源地区' : '期望资源产地'" required
          ><el-input v-model.trim="form.region" maxlength="40" placeholder="例如：新疆"
        /></el-form-item>
        <el-form-item label="数量或规模" required
          ><el-input v-model.trim="form.quantity" maxlength="50" placeholder="例如：500 公斤"
        /></el-form-item>
        <el-form-item label="对接状态"
          ><el-radio-group v-model="form.status"
            ><el-radio value="OPEN">对接中</el-radio
            ><el-radio value="CLOSED">已关闭</el-radio></el-radio-group
          ></el-form-item
        >
      </div>
      <el-form-item label="关键词" required
        ><el-input
          v-model.trim="form.keywords"
          maxlength="120"
          placeholder="多个关键词用逗号分隔，例如：苹果，鲜果，冷链"
      /></el-form-item>
      <el-form-item label="详细说明" required
        ><el-input v-model.trim="form.description" type="textarea" :rows="3" maxlength="1500" show-word-limit
      /></el-form-item>
      <div class="line">
        <label class="upload"
          ><input
            type="file"
            accept="image/png,image/jpeg"
            hidden
            :disabled="uploading"
            @change="upload"
          /><el-icon><Upload /></el-icon>{{ uploading ? '上传中…' : '上传配图' }}</label
        >
        <template v-if="form.image"
          ><img :src="media(form.image)" alt="预览" height="44" /><el-button link @click="form.image = ''"
            >移除</el-button
          ></template
        >
        <span class="muted" v-else>可选，JPG / PNG，最大 5 MB</span>
      </div>
    </el-form>
    <template #footer
      ><el-button @click="editor = false" :disabled="uploading">取消</el-button
      ><el-button type="primary" :disabled="uploading" :loading="saving" @click="save">{{
        form.id ? '保存' : '确认发布'
      }}</el-button></template
    >
  </el-dialog>
  <el-dialog v-model="applying" width="500px" title="申请合作" append-to-body>
    <h3>{{ target?.title }}</h3>
    <p class="muted">{{ target?.ownerName }}</p>
    <el-form v-if="eligible.length" label-position="top">
      <el-form-item :label="'我的' + kindName(ownerType)"
        ><el-select v-model="myId" filterable
          ><el-option v-for="p in eligible" :key="p.id" :value="p.id" :label="p.title" /></el-select
      ></el-form-item>
      <el-form-item label="申请说明"
        ><el-input
          type="textarea"
          v-model.trim="note"
          :rows="4"
          maxlength="500"
          show-word-limit
          placeholder="补充意向、交付时间等信息（选填）"
      /></el-form-item>
    </el-form>
    <p v-else>请先发布一条对接中的{{ kindName(ownerType) }}，再发起合作。</p>
    <template #footer
      ><el-button @click="applying = false">取消</el-button
      ><el-button type="primary" :loading="saving" @click="submit" v-if="eligible.length">提交申请</el-button
      ><el-button v-else type="primary" @click="router.push(publishPath + '?new=1')"
        >去发布</el-button
      ></template
    >
  </el-dialog>
</template>
