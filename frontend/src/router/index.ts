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
        },
        {
          path: 'lost-items',
          name: 'lost-list',
          component: () => import('../views/LostItemListView.vue'),
        },
        {
          path: 'lost-items/new',
          name: 'lost-create',
          component: () => import('../views/LostItemFormView.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: 'lost-items/:id',
          name: 'lost-detail',
          component: () => import('../views/LostItemDetailView.vue'),
        },
        {
          path: 'lost-items/:id/edit',
          name: 'lost-edit',
          component: () => import('../views/LostItemFormView.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: 'seek-posts',
          name: 'seek-list',
          component: () => import('../views/SeekPostListView.vue'),
        },
        {
          path: 'seek-posts/new',
          name: 'seek-create',
          component: () => import('../views/SeekPostFormView.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: 'seek-posts/:id',
          name: 'seek-detail',
          component: () => import('../views/SeekPostDetailView.vue'),
        },
        {
          path: 'me',
          name: 'me',
          component: () => import('../views/MyCenterView.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: 'notifications',
          name: 'notifications',
          component: () => import('../views/NotificationsView.vue'),
          meta: { requiresAuth: true },
        },
      ],
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/RegisterView.vue'),
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('../views/NotFoundView.vue'),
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

export default router
