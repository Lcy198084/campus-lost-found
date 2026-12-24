<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import BotMark from '../components/BotMark.vue'
import { fetchStatus } from '../api/status'

interface ProgressTask {
  name: string
  status: 'done' | 'doing' | 'todo'
  note?: string
}

interface ProgressInfo {
  updatedAt?: string
  phase?: string
  current?: string
  tasks?: ProgressTask[]
  experiment?: { dataset?: string; current?: string; best?: string }
}

const status = ref<Record<string, any> | null>(null)
const progress = ref<ProgressInfo>({})
const connected = ref(true)
const loading = ref(true)
const lastUpdated = ref('')
let timer: number | undefined

const serviceRows = computed(() => [
  { name: '前端页面', ok: true, detail: 'Vite 开发服务器 5173' },
  {
    name: '业务后端',
    ok: Boolean(status.value?.backend?.ok),
    detail: status.value?.backend?.ok ? 'Spring Boot 8080 正常响应' : '未响应',
  },
  {
    name: 'AI 推理服务',
    ok: Boolean(status.value?.ai?.reachable),
    detail: status.value?.ai?.reachable
      ? `embedder ${status.value.ai.embedder || '-'} · reranker ${status.value.ai.reranker || '-'} · 索引 ${status.value.ai.indexed_items ?? '-'} 件`
      : '未响应，业务后端已降级运行',
  },
  {
    name: 'MySQL 数据库',
    ok: Boolean(status.value?.db),
    detail: status.value?.db ? `用户 ${status.value.db.users} · 失物 ${status.value.db.lostItems} · 匹配记录 ${status.value.db.matches}` : '未响应',
  },
])

const dbCells = computed(() => {
  const db = status.value?.db || {}
  return [
    { label: '注册用户', value: db.users ?? '-' },
    { label: '登记失物', value: db.lostItems ?? '-' },
    { label: '待认领失物', value: db.openItems ?? '-' },
    { label: '寻找中悬赏', value: db.seekingPosts ?? '-' },
    { label: '匹配记录', value: db.matches ?? '-' },
  ]
})

const model = computed(() => status.value?.model || {})
const modelPercent = computed(() => Number(model.value.percent || 0))
const modelDownloadedGB = computed(() => (Number(model.value.downloadedBytes || 0) / 1024 / 1024 / 1024).toFixed(2))
const modelExpectedGB = computed(() => (Number(model.value.expectedBytes || 0) / 1024 / 1024 / 1024).toFixed(2))

const taskMeta: Record<string, { label: string; cls: string }> = {
  done: { label: '已完成', cls: 'done' },
  doing: { label: '进行中', cls: 'doing' },
  todo: { label: '待办', cls: 'todo' },
}

async function refresh() {
  try {
    const data = await fetchStatus()
    status.value = data as Record<string, any>
    connected.value = true
    try {
      progress.value = JSON.parse((data?.progressJson as string) || '{}') as ProgressInfo
    } catch {
      progress.value = {}
    }
    lastUpdated.value = String(data?.time || '').replace('T', ' ')
  } catch {
    connected.value = false
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  refresh()
  timer = window.setInterval(refresh, 3000)
})

onUnmounted(() => {
  if (timer !== undefined) {
    window.clearInterval(timer)
  }
})
</script>

<template>
  <div class="status-page">
    <header class="status-head">
      <RouterLink to="/" class="brand">
        <span class="brand-mark"><BotMark /></span>
        <span class="brand-text">
          <span class="brand-name serif">小火龙招领处 · 工作台</span>
          <span class="brand-sub mono">PROJECT WORKBENCH · AUTO REFRESH 3S</span>
        </span>
      </RouterLink>
      <div class="head-right">
        <span class="live-dot" :class="{ off: !connected }"></span>
        <span class="mono head-state">{{ connected ? '实时监控中' : '后端未连接' }}</span>
        <span v-if="lastUpdated" class="mono head-time">更新于 {{ lastUpdated }}</span>
        <RouterLink to="/" class="back-link mono">返回首页 →</RouterLink>
      </div>
    </header>

    <main class="status-main" v-loading="loading">
      <div class="grid">
        <section class="card panel">
          <h3 class="serif card-title"><span class="bracket">[</span> 服务状态 <span class="bracket">]</span></h3>
          <div class="svc-list">
            <div v-for="row in serviceRows" :key="row.name" class="svc-row">
              <span class="svc-dot" :class="{ off: !row.ok }"></span>
              <div class="svc-main">
                <div class="svc-name">{{ row.name }}</div>
                <div class="svc-detail mono">{{ row.detail }}</div>
              </div>
              <span class="ntag" :class="row.ok ? 'green' : 'hot'">{{ row.ok ? '在线' : '离线' }}</span>
            </div>
          </div>
        </section>

        <section class="card panel">
          <h3 class="serif card-title"><span class="bracket">[</span> 模型下载进度 <span class="bracket">]</span></h3>
          <div class="model-head">
            <div>
              <div class="model-name">Qwen2.5-1.5B-Instruct</div>
              <div class="model-sub mono">本地精排权重 · ai-service/models/qwen2.5-1.5b-instruct</div>
            </div>
            <span class="ntag" :class="model.ready ? 'green' : 'amber'">{{ model.ready ? '已就绪' : '下载中' }}</span>
          </div>
          <div class="progress-track">
            <div class="progress-fill" :style="{ width: `${modelPercent}%` }"></div>
          </div>
          <div class="progress-meta mono">
            <span>{{ modelPercent }}%</span>
            <span>{{ modelDownloadedGB }} GB / {{ modelExpectedGB }} GB · {{ model.fileCount || 0 }} 个文件</span>
          </div>
        </section>

        <section class="card panel card-wide">
          <h3 class="serif card-title"><span class="bracket">[</span> 当前工作进度 <span class="bracket">]</span></h3>
          <div class="phase-row">
            <span class="ntag amber">{{ progress.phase || '暂无' }}</span>
            <span class="phase-current">{{ progress.current || '暂无进行中的任务' }}</span>
          </div>
          <div class="task-list">
            <div v-for="task in progress.tasks || []" :key="task.name" class="task-row">
              <span class="task-badge mono" :class="taskMeta[task.status]?.cls">
                {{ taskMeta[task.status]?.label || task.status }}
              </span>
              <div class="task-main">
                <div class="task-name" :class="{ muted: task.status === 'todo' }">{{ task.name }}</div>
                <div v-if="task.note" class="task-note mono">{{ task.note }}</div>
              </div>
            </div>
          </div>
          <div v-if="progress.updatedAt" class="task-updated mono">进度文件更新于 {{ progress.updatedAt.replace('T', ' ') }}</div>
        </section>

        <section class="card panel">
          <h3 class="serif card-title"><span class="bracket">[</span> 数据概览 <span class="bracket">]</span></h3>
          <div class="stat-grid">
            <div v-for="cell in dbCells" :key="cell.label" class="stat-cell">
              <div class="stat-num mono">{{ cell.value }}</div>
              <div class="stat-label">{{ cell.label }}</div>
            </div>
          </div>
        </section>

        <section class="card panel">
          <h3 class="serif card-title"><span class="bracket">[</span> 实验进展 <span class="bracket">]</span></h3>
          <div class="exp-rows">
            <div class="exp-row"><span class="mono exp-label">评测集</span><span>{{ progress.experiment?.dataset || '-' }}</span></div>
            <div class="exp-row"><span class="mono exp-label">当前</span><span>{{ progress.experiment?.current || '-' }}</span></div>
            <div class="exp-row"><span class="mono exp-label">最佳</span><span>{{ progress.experiment?.best || '-' }}</span></div>
          </div>
        </section>
      </div>
    </main>
  </div>
</template>

<style scoped>
.status-page {
  min-height: 100vh;
  padding-bottom: 40px;
}

.status-head {
  max-width: 1160px;
  margin: 0 auto;
  padding: 22px 24px 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand-mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #ffb46b, #ff8a3d);
  box-shadow: 0 6px 16px -6px rgba(255, 138, 61, 0.7);
  padding: 3px;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.1;
  gap: 3px;
}

.brand-name {
  font-size: 18px;
  font-weight: 800;
  letter-spacing: 0.03em;
  color: var(--lf-text);
}

.brand-sub {
  font-size: 10px;
  letter-spacing: 0.12em;
  color: var(--lf-text-muted);
}

.head-right {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--lf-text-secondary);
}

.live-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--lf-green);
  box-shadow: 0 0 10px rgba(74, 222, 128, 0.9);
  animation: pulse 1.8s ease-in-out infinite;
}

.live-dot.off {
  background: var(--lf-red);
  box-shadow: 0 0 10px rgba(255, 93, 108, 0.9);
}

@keyframes pulse {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.35;
  }
}

.head-time {
  color: var(--lf-text-muted);
}

.back-link {
  color: var(--lf-amber);
  font-weight: 600;
}

.status-main {
  max-width: 1160px;
  margin: 20px auto 0;
  padding: 0 24px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.card {
  padding: 20px 22px;
}

.card-wide {
  grid-column: span 2;
}

.card-title {
  font-size: 16px;
  font-weight: 800;
  letter-spacing: 0.03em;
  margin-bottom: 14px;
  color: var(--lf-text);
}

.bracket {
  color: var(--lf-amber);
}

.svc-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.svc-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.svc-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--lf-green);
  box-shadow: 0 0 8px rgba(74, 222, 128, 0.8);
  flex-shrink: 0;
}

.svc-dot.off {
  background: var(--lf-red);
  box-shadow: 0 0 8px rgba(255, 93, 108, 0.8);
}

.svc-main {
  flex: 1;
  min-width: 0;
}

.svc-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--lf-text);
}

.svc-detail {
  font-size: 12px;
  color: var(--lf-text-muted);
  word-break: break-all;
}

.model-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 14px;
}

.model-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--lf-text);
}

.model-sub {
  margin-top: 3px;
  font-size: 12px;
  color: var(--lf-text-muted);
  word-break: break-all;
}

.progress-track {
  height: 12px;
  border-radius: 999px;
  background: #0d1424;
  border: 1px solid var(--lf-border);
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #ff8a3d, #ffb46b);
  box-shadow: 0 0 16px rgba(255, 138, 61, 0.5);
  transition: width 0.5s ease;
}

.progress-meta {
  margin-top: 10px;
  display: flex;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--lf-text-secondary);
}

.phase-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.phase-current {
  font-size: 13.5px;
  color: #f0e0d3;
}

.task-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.task-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 9px 12px;
  border-radius: 12px;
  background: #1e120f;
  border: 1px solid var(--lf-border-soft);
}

.task-badge {
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 700;
  padding: 2px 9px;
  border-radius: 6px;
  border: 1px solid;
  margin-top: 1px;
  white-space: nowrap;
}

.task-badge.done {
  color: var(--lf-green);
  border-color: rgba(74, 222, 128, 0.4);
  background: var(--lf-green-soft);
}

.task-badge.doing {
  color: var(--lf-amber-strong);
  border-color: rgba(255, 138, 61, 0.45);
  background: var(--lf-amber-soft);
  animation: pulse 1.8s ease-in-out infinite;
}

.task-badge.todo {
  color: #b0968a;
  border-color: #4a2c23;
  background: rgba(46, 60, 94, 0.3);
}

.task-name {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--lf-text);
}

.task-name.muted {
  color: var(--lf-text-secondary);
  font-weight: 500;
}

.task-note {
  margin-top: 2px;
  font-size: 12px;
  color: var(--lf-text-muted);
}

.task-updated {
  margin-top: 12px;
  font-size: 12px;
  color: var(--lf-text-muted);
  text-align: right;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.stat-cell {
  padding: 12px;
  border-radius: 12px;
  background: #1e120f;
  border: 1px solid var(--lf-border-soft);
  text-align: center;
}

.stat-num {
  font-size: 22px;
  font-weight: 800;
  color: var(--lf-amber-strong);
  line-height: 1.2;
}

.stat-label {
  margin-top: 3px;
  font-size: 12px;
  color: var(--lf-text-muted);
}

.exp-rows {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.exp-row {
  display: flex;
  gap: 10px;
  font-size: 13px;
  color: #ecd9ca;
  line-height: 1.6;
}

.exp-label {
  flex-shrink: 0;
  width: 52px;
  color: var(--lf-amber);
  font-size: 12px;
  padding-top: 1px;
}

@media (max-width: 860px) {
  .grid {
    grid-template-columns: 1fr;
  }

  .card-wide {
    grid-column: span 1;
  }

  .stat-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
