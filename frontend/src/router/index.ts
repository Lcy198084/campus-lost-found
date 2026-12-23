import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import MainLayout from '../layouts/MainLayout.vue'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    {
      path: '/',
      component: MainLayout,
      children: [
        {
          path: '',
          name: 'home',
          component: () => import('../views/HomeView.vue'),
          meta: { title: '首页' },
        },
        {
          path: 'lost-items',
          name: 'lost-list',
          component: () => import('../views/LostItemListView.vue'),
          meta: { title: '失物招领' },
        },
        {
          path: 'lost-items/new',
          name: 'lost-create',
          component: () => import('../views/LostItemFormView.vue'),
          meta: { requiresAuth: true, title: '登记失物' },
        },
        {
          path: 'lost-items/:id',
          name: 'lost-detail',
          component: () => import('../views/LostItemDetailView.vue'),
          meta: { title: '失物详情' },
        },
        {
          path: 'lost-items/:id/edit',
          name: 'lost-edit',
          component: () => import('../views/LostItemFormView.vue'),
          meta: { requiresAuth: true, title: '编辑失物' },
        },
        {
          path: 'seek-posts',
          name: 'seek-list',
          component: () => import('../views/SeekPostListView.vue'),
          meta: { title: '寻物启事' },
        },
        {
          path: 'seek-posts/new',
          name: 'seek-create',
          component: () => import('../views/SeekPostFormView.vue'),
          meta: { requiresAuth: true, title: '发布寻物' },
        },
        {
          path: 'seek-posts/:id',
          name: 'seek-detail',
          component: () => import('../views/SeekPostDetailView.vue'),
          meta: { title: '寻物详情' },
        },
        {
          path: 'seek-posts/:id/edit',
          name: 'seek-edit',
          component: () => import('../views/SeekPostFormView.vue'),
          meta: { requiresAuth: true, title: '编辑寻物' },
        },
        {
          path: 'admin',
          name: 'admin',
          component: () => import('../views/AdminView.vue'),
          meta: { requiresAuth: true, title: '管理后台' },
        },
        {
          path: 'me',
          name: 'me',
          component: () => import('../views/MyCenterView.vue'),
          meta: { requiresAuth: true, title: '个人中心' },
        },
        {
          path: 'notifications',
          name: 'notifications',
          component: () => import('../views/NotificationsView.vue'),
          meta: { requiresAuth: true, title: '消息通知' },
        },
      ],
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { title: '登录' },
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/RegisterView.vue'),
      meta: { title: '注册' },
    },
    {
      path: '/status',
      name: 'status',
      component: () => import('../views/StatusView.vue'),
      meta: { title: '工作台' },
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('../views/NotFoundView.vue'),
      meta: { title: '页面不存在' },
    },
  ],
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (auth.token && !auth.user) {
    await auth.loadMe()
  }
  if (to.meta.requiresAuth && !auth.token) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if ((to.name === 'login' || to.name === 'register') && auth.token) {
    return { path: '/' }
  }
  return true
})

router.afterEach((to) => {
  const title = typeof to.meta.title === 'string' ? to.meta.title : ''
  document.title = title && title !== '首页' ? `${title} · 守夜人招领处` : '守夜人招领处'
})

export default router
