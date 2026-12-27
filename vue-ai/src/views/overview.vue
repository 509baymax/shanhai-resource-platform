<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Box, Document, Connection, Finished, ArrowRight } from '@element-plus/icons-vue'
import { init, use, graphic, type ECharts } from 'echarts/core'
import { LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { api, admin, ownerType, me, type Stats, type Post } from '../api'
use([LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])
const stats = ref<Stats>(),
  posts = ref<Post[]>([]),
  trend = ref<HTMLElement>(),
  pie = ref<HTMLElement>()
const detail = useRoute().path.endsWith('stats')
const today = new Date().toLocaleDateString('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' })
const metrics = computed(() => [
  { name: '资源总量', value: stats.value?.supplyCount, icon: Box, path: 'resource' },
  { name: '需求总量', value: stats.value?.demandCount, icon: Document, path: 'demand' },
  { name: '合作申请', value: stats.value?.cooperationCount, icon: Connection, path: 'cooperation' },
  {
    name: '已完成合作',
    value: stats.value?.completedCount,
    icon: Finished,
    path: 'project?status=COMPLETED',
  },
])
const groups = [
  { type: 'SUPPLY', label: '最新资源', path: 'resource' },
  { type: 'DEMAND', label: '最新需求', path: 'demand' },
]
let line: ECharts, ring: ECharts
const observer = new ResizeObserver(() => {
  line?.resize()
  ring?.resize()
})
onUnmounted(() => {
  observer.disconnect()
  line?.dispose()
  ring?.dispose()
})
onMounted(async () => {
  if (!detail) api<Post[]>('/posts').then((data) => (posts.value = data))
  const data = (stats.value = await api<Stats>('/stats'))
  if (!trend.value || !pie.value) return
  line = init(trend.value)
  ring = init(pie.value)
  const palette = ['#bf5c33', '#57795e', '#daa04d', '#679397', '#98755c', '#8896ae']
  line.setOption({
    color: palette,
    tooltip: { trigger: 'axis' },
    grid: { top: 47, bottom: 27, left: 34, right: 15 },
    legend: { right: 0, top: 0, itemWidth: 14, itemHeight: 8, textStyle: { color: '#625a50' } },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: data.trend.map((t) => t.date),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#887f73', margin: 14 },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { type: 'dashed', color: '#e9e4db' } },
      axisLabel: { color: '#887f73' },
    },
    series: ['资源', '需求'].map((name, i) => ({
      name,
      type: 'line',
      data: data.trend.map((t) => (i ? t.demand : t.supply)),
      symbol: 'circle',
      symbolSize: 7,
      smooth: 0.26,
      lineStyle: { width: 2.8 },
      areaStyle: {
        color: new graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: palette[i] + '3a' },
          { offset: 1, color: palette[i] + '00' },
        ]),
      },
    })),
  })
  ring.setOption({
    tooltip: { trigger: 'item' },
    color: palette,
    legend: {
      orient: 'vertical',
      right: '1%',
      top: 'middle',
      itemHeight: 9,
      itemWidth: 9,
      icon: 'circle',
      itemGap: 16,
      formatter: (name: string) => {
        const c = data.categories.find((t) => t.name === name)!
        return name + '     ' + (c.supply + c.demand)
      },
      textStyle: { color: '#544c44', fontSize: 13 },
      selectedMode: false,
    },
    series: [
      {
        type: 'pie',
        radius: ['56%', '79%'],
        center: ['35%', '50%'],
        itemStyle: { borderRadius: 5, borderColor: '#fff', borderWidth: 3 },
        label: { show: false },
        data: data.categories.map((c) => ({ name: c.name, value: c.supply + c.demand })),
      },
    ],
  })
  observer.observe(trend.value)
  observer.observe(pie.value)
})
</script>
<template>
  <div class="bar" v-if="detail">
    <h1>数据统计</h1>
    <span class="muted">全平台 · {{ today }}</span>
  </div>
  <div v-else class="welcome">
    <div>
      <span>{{ today }}</span>
      <h1>你好，{{ me?.realname }}</h1>
      <router-link class="primary" to="/home/match"
        >查看供需匹配 <el-icon><ArrowRight /></el-icon
      ></router-link>
      <router-link
        class="secondary"
        v-if="!admin"
        :to="ownerType === 'SUPPLY' ? '/home/resource?new=1' : '/home/demand?new=1'"
        >{{ ownerType === 'SUPPLY' ? '发布资源' : '发布需求' }}</router-link
      >
    </div>
  </div>
  <div class="metrics">
    <router-link class="panel metric" v-for="m in metrics" :key="m.name" :to="'/home/' + m.path">
      <div>
        <span>{{ m.name }}</span
        ><strong>{{ m.value ?? '—' }}</strong>
      </div>
      <el-icon><component :is="m.icon" /></el-icon>
    </router-link>
  </div>
  <div class="charts">
    <div class="panel">
      <div class="bar">
        <h2>供需发布趋势</h2>
        <small>近 7 天</small>
      </div>
      <div class="chart" ref="trend" />
    </div>
    <div class="panel">
      <div class="bar">
        <h2>供需分类分布</h2>
        <small>全部发布</small>
      </div>
      <div class="donut">
        <div class="chart" ref="pie" />
        <div class="center">
          <b>{{ stats ? stats.supplyCount + stats.demandCount : '—' }}</b
          ><small>发布总量</small>
        </div>
      </div>
    </div>
  </div>
  <div v-if="detail" class="panel">
    <div class="bar">
      <h2>各类别供需明细</h2>
      <span>启用账号 {{ stats?.userCount ?? '—' }} 个</span>
    </div>
    <el-table :data="stats?.categories"
      ><el-table-column label="类别" prop="name" /><el-table-column
        label="供应数"
        prop="supply"
      /><el-table-column label="需求数" prop="demand" /><el-table-column label="合计"
        ><template #default="{ row }">{{ row.supply + row.demand }}</template></el-table-column
      ></el-table
    >
  </div>
  <div v-else class="two">
    <div class="panel" v-for="g in groups" :key="g.type">
      <div class="bar">
        <h2>{{ g.label }}</h2>
        <router-link :to="'/home/' + g.path">查看全部 ›</router-link>
      </div>
      <router-link
        class="recent"
        v-for="p in posts.filter((p) => p.type === g.type).slice(0, 4)"
        :key="p.id"
        :to="'/home/' + g.path + '?id=' + p.id"
      >
        <span class="badge">{{ p.category }}</span
        ><span>{{ p.title }}</span
        ><small>{{ p.createdAt.slice(5, 10) }}</small>
      </router-link>
      <div class="muted" v-if="!posts.some((p) => p.type === g.type)">暂未发布</div>
    </div>
  </div>
</template>
