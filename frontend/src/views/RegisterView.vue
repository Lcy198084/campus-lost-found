<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({
  username: '',
  nickname: '',
  phone: '',
  password: '',
  confirmPassword: '',
})

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{3,20}$/, message: '用户名为 3 到 20 位字母、数字或下划线', trigger: 'blur' },
  ],
  phone: [
    {
      validator: (_rule, value: string, callback) => {
        if (value && !/^1[3-9]\d{9}$/.test(value)) {
          callback(new Error('请输入 11 位手机号'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度为 6 到 32 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (value !== form.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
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
    await auth.register({
      username: form.username.trim(),
      password: form.password,
      nickname: form.nickname.trim() || undefined,
      phone: form.phone.trim() || undefined,
    })
    await auth.login({ username: form.username.trim(), password: form.password })
    ElMessage.success('注册成功，已自动登录')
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

      <h1>创建账号</h1>
      <p class="auth-sub">注册后即可登记失物、发布寻物启事和申请认领</p>

      <el-form ref="formRef" :model="form" :rules="rules" size="large" label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="3 到 20 位字母、数字或下划线" autocomplete="username" />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="昵称（选填）" prop="nickname" class="form-col">
            <el-input v-model="form.nickname" maxlength="50" placeholder="展示给其他同学的名字" />
          </el-form-item>
          <el-form-item label="手机号（选填）" prop="phone" class="form-col">
            <el-input v-model="form.phone" maxlength="11" placeholder="方便失主联系" />
          </el-form-item>
        </div>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="6 到 32 位"
            autocomplete="new-password"
          />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            show-password
            placeholder="请再次输入密码"
            autocomplete="new-password"
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-button type="primary" native-type="submit" :loading="loading" class="submit-btn">注册并登录</el-button>
      </el-form>

      <div class="auth-footer">
        <span>已经有账号？</span>
        <RouterLink :to="{ name: 'login', query: route.query }" class="link">去登录</RouterLink>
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
  max-width: 460px;
  background: #fff;
  border-radius: 22px;
  padding: 32px 34px 24px;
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
  margin-bottom: 20px;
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
  margin-bottom: 18px;
}

.form-row {
  display: flex;
  gap: 12px;
}

.form-col {
  flex: 1;
  min-width: 0;
}

.submit-btn {
  width: 100%;
  border-radius: 12px;
  font-weight: 600;
  margin-top: 4px;
}

.auth-footer {
  margin-top: 16px;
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
  margin-top: 14px;
  color: var(--lf-text-muted);
  font-size: 13px;
}

.back-home:hover {
  color: var(--el-color-primary);
}

@media (max-width: 480px) {
  .form-row {
    flex-direction: column;
    gap: 0;
  }
}
</style>
