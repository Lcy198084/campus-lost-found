<script setup lang="ts">
import { watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import BotMark from '../components/BotMark.vue'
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
  } else if (command === 'admin') {
    router.push('/admin')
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
          <span class="brand-mark"><BotMark /></span>
          <span class="brand-text">
            <span class="brand-name serif">守夜人招领处</span>
            <span class="brand-sub mono">NIGHT WATCH · LOST &amp; FOUND</span>
          </span>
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
            <el-button type="primary" class="hide-sm" @click="router.push('/lost-items/new')">
              <el-icon class="btn-icon"><Plus /></el-icon>登记失物
            </el-button>
            <el-button class="hide-sm ghost-btn" @click="router.push('/seek-posts/new')">
              <el-icon class="btn-icon"><Promotion /></el-icon>发布寻物
            </el-button>
            <el-badge :value="notification.unread" :hidden="notification.unread === 0" :max="99">
              <button class="icon-btn" type="button" aria-label="消息通知" @click="router.push('/notifications')">
                <el-icon :size="18"><Bell /></el-icon>
              </button>
            </el-badge>
            <span class="divider"></span>
            <el-dropdown trigger="click" @command="handleCommand">
              <span class="user-chip">
                <el-avatar :size="30" class="avatar">{{ auth.avatarText }}</el-avatar>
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
                  <el-dropdown-item v-if="auth.isAdmin" command="admin">
                    <el-icon><Setting /></el-icon>管理后台
                  </el-dropdown-item>
                  <el-dropdown-item divided command="logout">
                    <el-icon><SwitchButton /></el-icon>退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <button class="text-btn" type="button" @click="router.push({ name: 'login', query: { redirect: route.fullPath } })">
              登录
            </button>
            <el-button type="primary" @click="router.push('/register')">免费注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="main">
      <RouterView />
    </main>

    <footer class="footer">
      <div class="footer-inner">
        <div class="footer-top">
          <div class="footer-brand">
            <span class="brand-mark small"><BotMark /></span>
            <div>
              <div class="footer-title serif">守夜人招领处</div>
              <div class="footer-desc">灯灭了以后，这里也为你留着灯 · 校园失物招领</div>
            </div>
          </div>
          <div class="footer-links">
            <div class="link-col">
              <span class="col-title mono">EXPLORE</span>
              <RouterLink to="/lost-items">失物招领</RouterLink>
              <RouterLink to="/seek-posts">寻物启事</RouterLink>
            </div>
            <div class="link-col">
              <span class="col-title mono">POST</span>
              <RouterLink to="/lost-items/new">登记失物</RouterLink>
              <RouterLink to="/seek-posts/new">发布寻物</RouterLink>
            </div>
          </div>
        </div>
        <div class="footer-bottom mono">
          <span>© 2026 守夜人招领处 · 哈尔滨工业大学（威海）</span>
          <span class="footer-right">
            <RouterLink to="/status" class="workbench-link">工作台</RouterLink>
            <span>夜深了，注意休息 · 小守在岗</span>
          </span>
        </div>
      </div>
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
  background: rgba(9, 14, 28, 0.82);
  backdrop-filter: saturate(1.3) blur(14px);
  border-bottom: 1px solid #1a2540;
}

.topbar-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
  height: 66px;
  display: flex;
  align-items: center;
  gap: 22px;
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
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #ffc66b, #ffb454);
  box-shadow: 0 6px 16px -6px rgba(255, 180, 84, 0.7);
  padding: 3px;
  flex-shrink: 0;
}

.brand-mark.small {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  padding: 2px;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.1;
  gap: 3px;
}

.brand-name {
  font-size: 17px;
  font-weight: 800;
  letter-spacing: 0.04em;
  color: var(--lf-text);
  white-space: nowrap;
}

.brand-sub {
  font-size: 10px;
  letter-spacing: 0.12em;
  color: var(--lf-text-muted);
  white-space: nowrap;
}

.nav {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
}

.nav-link {
  padding: 7px 14px;
  border-radius: 999px;
  border: 1px solid transparent;
  color: var(--lf-text-secondary);
  font-size: 14.5px;
  font-weight: 500;
  transition: all 0.18s ease;
  white-space: nowrap;
}

.nav-link:hover {
  color: var(--lf-text);
  background: rgba(255, 255, 255, 0.05);
}

.nav-link.active {
  color: var(--lf-amber-strong);
  background: var(--lf-amber-soft);
  border-color: rgba(255, 180, 84, 0.35);
  font-weight: 700;
}

.actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.btn-icon {
  margin-right: 5px;
}

.ghost-btn {
  background: rgba(22, 32, 58, 0.7);
  border-color: #2a3a60;
  color: #dbe3f3;
}

.ghost-btn:hover {
  border-color: rgba(255, 180, 84, 0.55);
  color: var(--lf-amber-strong);
  background: var(--lf-amber-soft);
}

.icon-btn {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--lf-text-secondary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.18s ease;
}

.icon-btn:hover {
  color: var(--lf-amber-strong);
  background: var(--lf-amber-soft);
}

.icon-btn:hover .el-icon {
  animation: bell-ring 0.55s ease;
}

@keyframes bell-ring {
  0%,
  100% {
    transform: rotate(0);
  }
  25% {
    transform: rotate(14deg);
  }
  50% {
    transform: rotate(-12deg);
  }
  75% {
    transform: rotate(8deg);
  }
}

.divider {
  width: 1px;
  height: 20px;
  background: #243355;
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 3px 8px 3px 3px;
  border-radius: 999px;
  transition: background 0.18s ease;
  outline: none;
}

.user-chip:hover {
  background: rgba(255, 255, 255, 0.06);
}

.avatar {
  background: linear-gradient(135deg, #ffc66b, #ffb454);
  color: #221607;
  font-weight: 800;
  font-size: 13px;
}

.user-name {
  max-width: 88px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 500;
  font-size: 13.5px;
  color: var(--lf-text);
}

.caret {
  color: var(--lf-text-muted);
  font-size: 12px;
}

.text-btn {
  border: none;
  background: transparent;
  font-family: inherit;
  font-size: 14.5px;
  font-weight: 500;
  color: var(--lf-text);
  padding: 8px 12px;
  border-radius: 999px;
  cursor: pointer;
  transition: background 0.18s ease;
}

.text-btn:hover {
  background: rgba(255, 255, 255, 0.06);
}

.main {
  flex: 1;
}

.footer {
  border-top: 1px solid #1a2540;
  background: rgba(8, 12, 24, 0.8);
}

.footer-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 32px 24px 24px;
}

.footer-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 24px;
  flex-wrap: wrap;
  padding-bottom: 24px;
}

.footer-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.footer-title {
  font-size: 15px;
  font-weight: 800;
  letter-spacing: 0.04em;
  color: var(--lf-text);
}

.footer-desc {
  font-size: 13px;
  color: var(--lf-text-muted);
  margin-top: 3px;
}

.footer-links {
  display: flex;
  gap: 56px;
}

.link-col {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  color: var(--lf-text-muted);
}

.col-title {
  color: var(--lf-amber);
  font-weight: 700;
  margin-bottom: 2px;
  font-size: 12px;
  letter-spacing: 0.12em;
}

.link-col a {
  color: var(--lf-text-secondary);
  transition: color 0.18s ease;
}

.link-col a:hover {
  color: var(--lf-amber-strong);
}

.footer-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  padding-top: 16px;
  border-top: 1px dashed var(--lf-border);
  font-size: 12px;
  color: var(--lf-text-muted);
}

.footer-right {
  display: inline-flex;
  align-items: center;
  gap: 12px;
}

.workbench-link {
  color: var(--lf-amber);
  font-weight: 600;
  transition: color 0.18s ease;
}

.workbench-link:hover {
  color: var(--lf-amber-strong);
}

@media (max-width: 1040px) {
  .brand-sub {
    display: none;
  }
}

@media (max-width: 960px) {
  .hide-sm {
    display: none;
  }

  .topbar-inner {
    gap: 10px;
    padding: 0 16px;
  }

  .nav-link {
    padding: 7px 10px;
    font-size: 14px;
  }

  .user-name {
    display: none;
  }

  .divider {
    display: none;
  }
}

@media (max-width: 640px) {
  .brand-name {
    font-size: 15px;
  }

  .brand-mark {
    width: 32px;
    height: 32px;
  }

  .footer-links {
    gap: 36px;
  }
}
</style>
