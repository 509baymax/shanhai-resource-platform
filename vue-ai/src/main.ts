import { createApp, h } from 'vue'
import { createRouter, createWebHistory, RouterView } from 'vue-router'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import './style.css'
import { api, me, admin, type User } from './api'
import Home from './views/home.vue'
import Login from './views/login.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', component: Login },
    { path: '/register', component: Login },
    {
      path: '/home',
      component: Home,
      children: [
        { path: 'dashboard', redirect: '/home' },
        { path: 'notice', redirect: '/home/messages' },
        { path: 'intention', redirect: '/home/cooperation' },
        { path: 'org', component: () => import('./views/org.vue') },
        { path: 'project', component: () => import('./views/cooperation.vue') },
        { path: '', component: () => import('./views/overview.vue') },
        { path: 'stats', component: () => import('./views/overview.vue') },
        { path: 'resource', component: () => import('./views/market.vue') },
        { path: 'demand', component: () => import('./views/market.vue') },
        { path: 'match', component: () => import('./views/market.vue') },
        { path: 'cooperation', component: () => import('./views/cooperation.vue') },
        { path: 'messages', component: () => import('./views/messages.vue') },
        { path: 'user', component: () => import('./views/user.vue') },
        { path: 'profile', component: () => import('./views/profile.vue') },
      ],
    },
    { path: '/:pathMatch(.*)*', redirect: '/home' },
  ],
})
router.beforeEach(async (to) => {
  if (!me.value)
    try {
      me.value = await api<User>('/me', 'GET', undefined, true)
    } catch {}
  if (to.path.startsWith('/home')) {
    if (!me.value) return '/'
    if (to.path === '/home/user' && !admin.value) return '/home'
  } else if (me.value) return '/home'
})

const app = createApp({ render: () => h(RouterView) })
app.config.errorHandler = (e) => console.error(e)
app.use(ElementPlus, { locale: zhCn }).use(router).mount('#app')
