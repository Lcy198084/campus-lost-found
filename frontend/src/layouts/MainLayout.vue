<script setup lang="ts">
import { watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import { useNotificationStore } from '../stores/notification'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const notification = useNotificationStore()

watch(
  () => auth.isLoggedIn,
  (loggedIn) => {
    if (loggedIn) {
      notification.startPolling()
    } else {
      notification.stopPolling()
      notification.reset()
    }
  },
  { immediate: true },
)

function isActive(prefix: string) {
  if (prefix === '/') {
    return route.path === '/'
  }
  return route.path.startsWith(prefix)
}

function handleCommand(command: string) {
  if (command === 'me') {
    router.push('/me')
  } else if (command === 'notifications') {
    router.push('/notifications')
  } else if (command === 'logout') {
    auth.logoutLocal()
    notification.stopPolling()
    notification.reset()
    ElMessage.success('已退出登录')
    router.push('/')
  }
}
</script>

<template>
  <div class="layout">
    <header class="topbar">
      <div class="topbar-inner">
        <RouterLink to="/" class="brand">
          <span class="brand-mark"><el-icon :size="20"><Search /></el-icon></span>
          <span class="brand-text">校园AI失物招领</span>
        </RouterLink>

        <nav class="nav">
          <RouterLink to="/" class="nav-link" :class="{ active: isActive('/') }">首页</RouterLink>
          <RouterLink to="/lost-items" class="nav-link" :class="{ active: isActive('/lost-items') }">
            失物招领
          </RouterLink>
          <RouterLink to="/seek-posts" class="nav-link" :class="{ active: isActive('/seek-posts') }">
            寻物启事
          </RouterLink>
        </nav>

        <div class="actions">
          <template v-if="auth.isLoggedIn">
            <el-button type="primary" round class="hide-sm" @click="router.push('/lost-items/new')">
              <el-icon class="btn-icon"><Plus /></el-icon>登记失物
            </el-button>
            <el-button round class="hide-sm" @click="router.push('/seek-posts/new')">
              <el-icon class="btn-icon"><Promotion /></el-icon>发布寻物
            </el-button>
            <el-badge :value="notification.unread" :hidden="notification.unread === 0" :max="99">
              <button class="icon-btn" type="button" aria-label="消息通知" @click="router.push('/notifications')">
                <el-icon :size="19"><Bell /></el-icon>
              </button>
            </el-badge>
            <el-dropdown trigger="click" @command="handleCommand">
              <span class="user-chip">
                <el-avatar :size="32" class="avatar">{{ auth.avatarText }}</el-avatar>
                <span class="user-name">{{ auth.displayName }}</span>
                <el-icon class="caret"><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="me">
                    <el-icon><User /></el-icon>个人中心
                  </el-dropdown-item>
                  <el-dropdown-item command="notifications">
                    <el-icon><Bell /></el-icon>我的通知
                  </el-dropdown-item>
                  <el-dropdown-item divided command="logout">
                    <el-icon><SwitchButton /></el-icon>退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="router.push({ name: 'login', query: { redirect: route.fullPath } })">
              登录
            </el-button>
            <el-button type="primary" round @click="router.push('/register')">注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="main">
      <RouterView />
    </main>

    <footer class="footer">
      <p>基于大模型语义匹配的校园AI失物招领系统</p>
      <p class="footer-sub">哈尔滨工业大学（威海）本科毕业设计</p>
    </footer>
  </div>
</template>

<style scoped>
.layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--lf-border);
}

.topbar-inner {
  max-width: 1160px;
  margin: 0 auto;
  padding: 0 20px;
  height: 64px;
  display: flex;
  align-items: center;
  gap: 28px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.brand-mark {
  width: 36px;
  height: 36px;
  border-radius: 11px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: linear-gradient(135deg, #4a6cf7, #6f8cff);
  box-shadow: 0 6px 14px rgba(74, 108, 247, 0.35);
}

.brand-text {
  font-size: 17px;
  font-weight: 700;
  color: var(--lf-text);
  white-space: nowrap;
}

.nav {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 1;
}

.nav-link {
  padding: 7px 14px;
  border-radius: 10px;
  color: var(--lf-text-secondary);
  font-size: 15px;
  font-weight: 500;
  transition: all 0.2s;
  white-space: nowrap;
}

.nav-link:hover {
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}

.nav-link.active {
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
  font-weight: 600;
}

.actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.btn-icon {
  margin-right: 4px;
}

.icon-btn {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: 1px solid var(--lf-border);
  background: #fff;
  color: var(--lf-text-secondary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
}

.icon-btn:hover {
  color: var(--el-color-primary);
  border-color: var(--el-color-primary-light-5);
  background: var(--el-color-primary-light-9);
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 6px 4px 4px;
  border-radius: 22px;
  transition: background 0.2s;
  outline: none;
}

.user-chip:hover {
  background: #f2f4fa;
}

.avatar {
  background: linear-gradient(135deg, #4a6cf7, #7c9cff);
  color: #fff;
  font-weight: 600;
}

.user-name {
  max-width: 90px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 500;
  color: var(--lf-text);
}

.caret {
  color: var(--lf-text-muted);
  font-size: 12px;
}

.main {
  flex: 1;
}

.footer {
  padding: 26px 20px 30px;
  text-align: center;
  color: var(--lf-text-muted);
  font-size: 13px;
  border-top: 1px solid var(--lf-border);
  background: #fff;
}

.footer-sub {
  margin-top: 4px;
  font-size: 12px;
  color: #b3bccb;
}

@media (max-width: 900px) {
  .hide-sm {
    display: none;
  }

  .topbar-inner {
    gap: 12px;
  }

  .nav-link {
    padding: 6px 9px;
    font-size: 14px;
  }

  .user-name {
    display: none;
  }
}

@media (max-width: 640px) {
  .brand-text {
    display: none;
  }
}
</style>
