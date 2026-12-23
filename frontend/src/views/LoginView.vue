<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

function redirectTarget(): string {
  return typeof route.query.redirect === 'string' ? route.query.redirect : '/'
}

async function submit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  loading.value = true
  try {
    await auth.login({ username: form.username.trim(), password: form.password })
    ElMessage.success('登录成功')
    router.replace(redirectTarget())
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-blob blob-a"></div>
    <div class="auth-blob blob-b"></div>

    <div class="auth-card fade-up">
      <RouterLink to="/" class="auth-brand">
        <span class="brand-mark"><el-icon :size="20"><Search /></el-icon></span>
        <span>校园AI失物招领</span>
      </RouterLink>

      <h1>欢迎回来</h1>
      <p class="auth-sub">登录后可以发布寻物、申请认领和管理消息通知</p>

      <el-form ref="formRef" :model="form" :rules="rules" size="large" label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" autocomplete="username" :prefix-icon="User" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="请输入密码"
            autocomplete="current-password"
            :prefix-icon="Lock"
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-button type="primary" native-type="submit" :loading="loading" class="submit-btn">登录</el-button>
      </el-form>

      <div class="auth-footer">
        <span>还没有账号？</span>
        <RouterLink :to="{ name: 'register', query: route.query }" class="link">立即注册</RouterLink>
      </div>
      <RouterLink to="/" class="back-home">
        <el-icon><ArrowLeft /></el-icon>返回首页
      </RouterLink>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 16px;
  background: linear-gradient(150deg, #eef2ff 0%, #f6f8ff 45%, #e9f9f2 100%);
  overflow: hidden;
}

.auth-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(40px);
  opacity: 0.55;
  pointer-events: none;
}

.blob-a {
  width: 360px;
  height: 360px;
  background: #c7d4ff;
  top: -110px;
  right: -80px;
}

.blob-b {
  width: 300px;
  height: 300px;
  background: #c9f2e0;
  bottom: -110px;
  left: -70px;
}

.auth-card {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 420px;
  background: #fff;
  border-radius: 22px;
  padding: 34px 34px 26px;
  box-shadow: 0 22px 60px rgba(31, 45, 84, 0.14);
  border: 1px solid rgba(255, 255, 255, 0.8);
}

.auth-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-weight: 700;
  font-size: 15px;
  color: var(--lf-text);
  margin-bottom: 22px;
}

.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: linear-gradient(135deg, #4a6cf7, #6f8cff);
  box-shadow: 0 6px 14px rgba(74, 108, 247, 0.35);
}

.auth-card h1 {
  font-size: 24px;
  font-weight: 800;
  margin-bottom: 6px;
}

.auth-sub {
  color: var(--lf-text-secondary);
  font-size: 13.5px;
  margin-bottom: 22px;
}

.submit-btn {
  width: 100%;
  border-radius: 12px;
  font-weight: 600;
  margin-top: 4px;
}

.auth-footer {
  margin-top: 18px;
  text-align: center;
  color: var(--lf-text-secondary);
  font-size: 13.5px;
}

.link {
  color: var(--el-color-primary);
  font-weight: 600;
  margin-left: 4px;
}

.back-home {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 4px;
  margin-top: 16px;
  color: var(--lf-text-muted);
  font-size: 13px;
}

.back-home:hover {
  color: var(--el-color-primary);
}
</style>
