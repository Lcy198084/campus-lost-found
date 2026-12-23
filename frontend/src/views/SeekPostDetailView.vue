<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  changeSeekPostStatus,
  deleteSeekPost,
  getSeekMatches,
  getSeekPost,
  rematchSeekPost,
} from '../api/seekPosts'
import type { MatchView, SeekPostView } from '../api/types'
import ClaimDialog from '../components/ClaimDialog.vue'
import { useAuthStore } from '../stores/auth'
import { statusDot } from '../utils/categoryMeta'
import { formatDateTime, lostStatus, seekStatus, sourceLabel } from '../utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const postId = computed(() => Number(route.params.id))
const post = ref<SeekPostView | null>(null)
const matches = ref<MatchView[]>([])
const loading = ref(true)
const notFound = ref(false)
const matchesLoading = ref(false)
const acting = ref(false)
const claimVisible = ref(false)
const claimTarget = ref<MatchView | null>(null)

let pollTimer: number | undefined

const isOwner = computed(() =>
  Boolean(post.value && auth.user && (auth.isAdmin || auth.user.id === post.value.userId)),
)

function itemClaimable(match: MatchView) {
  return Boolean(match.itemStatus && ['OPEN', 'CLAIMING'].includes(match.itemStatus))
}

function formatScore(score: number) {
  return Number(score).toFixed(1)
}

function scoreColor(score: number) {
  if (score >= 80) {
    return '#16a34a'
  }
  if (score >= 60) {
    return '#2563eb'
  }
  return '#d97706'
}

async function loadPost() {
  try {
    post.value = await getSeekPost(postId.value)
    notFound.value = false
  } catch {
    post.value = null
    notFound.value = true
  }
}

async function loadMatches(showLoading = false) {
  if (showLoading) {
    matchesLoading.value = true
  }
  try {
    matches.value = await getSeekMatches(postId.value)
  } catch {
    // 保留已有匹配结果
  } finally {
    if (showLoading) {
      matchesLoading.value = false
    }
  }
}

function stopPolling() {
  if (pollTimer !== undefined) {
    window.clearTimeout(pollTimer)
    pollTimer = undefined
  }
}

function startPolling() {
  stopPolling()
  let attempts = 0
  const tick = async () => {
    attempts += 1
    await loadMatches()
    if (matches.value.length === 0 && attempts < 6) {
      pollTimer = window.setTimeout(tick, 2500)
    } else {
      pollTimer = undefined
    }
  }
  pollTimer = window.setTimeout(tick, 1500)
}

async function refreshMatches() {
  stopPolling()
  await loadMatches(true)
  if (matches.value.length === 0 && post.value?.status === 'SEARCHING') {
    startPolling()
  } else if (matches.value.length === 0) {
    ElMessage.info('暂时没有新的匹配结果')
  }
}

async function handleRematch() {
  acting.value = true
  try {
    await rematchSeekPost(postId.value)
    ElMessage.success('已重新加入匹配队列，结果稍后自动刷新')
    startPolling()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    acting.value = false
  }
}

async function toggleStatus() {
  if (!post.value) {
    return
  }
  const target = post.value.status === 'SEARCHING' ? 'FOUND' : 'SEARCHING'
  try {
    await ElMessageBox.confirm(
      target === 'FOUND'
        ? '确认已经找回物品了吗？标记后该启事不再参与新的匹配'
        : '重新开启后该启事会恢复寻找状态并重新参与匹配，确定开启吗？',
      target === 'FOUND' ? '标记已找回' : '重新开启寻找',
      { type: 'info', confirmButtonText: '确定', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  acting.value = true
  try {
    post.value = await changeSeekPostStatus(post.value.id, target)
    ElMessage.success(target === 'FOUND' ? '已标记为找回' : '已重新开启寻找')
    if (target === 'SEARCHING') {
      startPolling()
    }
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    acting.value = false
  }
}

async function remove() {
  if (!post.value) {
    return
  }
  try {
    await ElMessageBox.confirm('删除后不可恢复，匹配记录也会一并清理，确定删除吗？', '删除寻物启事', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  acting.value = true
  try {
    await deleteSeekPost(post.value.id)
    ElMessage.success('寻物启事已删除')
    router.push('/seek-posts')
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    acting.value = false
  }
}

function openClaimFor(match: MatchView) {
  if (!auth.isLoggedIn) {
    ElMessage.info('请先登录后再申请认领')
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  claimTarget.value = match
  claimVisible.value = true
}

function onClaimSubmitted() {
  loadMatches(true)
}

onMounted(async () => {
  loading.value = true
  await loadPost()
  if (post.value) {
    await loadMatches()
    if (post.value.status === 'SEARCHING' && matches.value.length === 0) {
      startPolling()
    }
  }
  loading.value = false
})

onUnmounted(stopPolling)
</script>

<template>
  <div class="page-container fade-up">
    <div class="back-row">
      <el-button text @click="router.back()">
        <el-icon class="mr-1"><ArrowLeft /></el-icon>返回
      </el-button>
    </div>

    <div v-if="loading" class="panel loading-card">
      <el-skeleton :rows="6" animated />
    </div>

    <div v-else-if="notFound || !post" class="panel">
      <el-result icon="warning" title="寻物启事不存在" sub-title="该启事可能已被删除">
        <template #extra>
          <el-button type="primary" @click="router.push('/seek-posts')">返回寻物启事</el-button>
        </template>
      </el-result>
    </div>

    <template v-else>
      <div class="panel post-card">
        <div class="post-head">
          <div class="post-heading">
            <div class="tags">
              <span class="status-pill">
                <i :style="{ background: statusDot(seekStatus(post.status).type) }"></i>
                {{ seekStatus(post.status).label }}
              </span>
              <span class="ai-chip">
                <el-icon :size="13"><MagicStick /></el-icon>AI 语义匹配
              </span>
            </div>
            <h1>{{ post.title }}</h1>
            <div class="post-meta">
              <span class="meta-item">
                <el-icon><User /></el-icon>{{ post.userName || '匿名用户' }}
              </span>
              <span class="meta-item">
                <el-icon><Location /></el-icon>{{ post.locationHint || '丢失地点未填写' }}
              </span>
              <span class="meta-item">
                <el-icon><Clock /></el-icon>丢失时间 {{ formatDateTime(post.lostTime) }}
              </span>
              <span class="meta-item">发布于 {{ formatDateTime(post.createdAt) }}</span>
            </div>
          </div>

          <div v-if="isOwner" class="owner-actions">
            <el-button type="primary" plain :loading="acting" :disabled="post.status !== 'SEARCHING'" @click="handleRematch">
              <el-icon class="mr-1"><Refresh /></el-icon>重新匹配
            </el-button>
            <el-button :loading="acting" @click="toggleStatus">
              {{ post.status === 'SEARCHING' ? '标记已找回' : '重新开启寻找' }}
            </el-button>
            <el-button type="danger" plain :loading="acting" @click="remove">
              <el-icon class="mr-1"><Delete /></el-icon>删除
            </el-button>
          </div>
        </div>

        <div class="post-desc">{{ post.description }}</div>
      </div>

      <div class="matches-head">
        <div>
          <h2>AI 匹配结果<span class="count-badge">{{ matches.length }}</span></h2>
          <p>基于语义向量与关键词双路召回，再由大模型综合属性打分排序</p>
        </div>
        <el-button :loading="matchesLoading" @click="refreshMatches">
          <el-icon class="mr-1"><Refresh /></el-icon>刷新结果
        </el-button>
      </div>

      <div v-if="matchesLoading && matches.length === 0" class="panel loading-card">
        <el-skeleton :rows="4" animated />
      </div>

      <div v-else-if="matches.length === 0" class="panel empty-matches">
        <el-empty
          :description="
            post.status === 'SEARCHING'
              ? 'AI 正在为你检索候选失物，通常几秒内出结果'
              : '该寻物启事当前状态不再进行匹配'
          "
        >
          <p v-if="post.status === 'SEARCHING'" class="empty-tip">
            匹配任务在后台异步执行，提交后稍等片刻点击刷新即可
          </p>
        </el-empty>
      </div>

      <div v-else class="match-list">
        <div v-for="(match, index) in matches" :key="match.id" class="match-card panel">
          <div class="rank" :class="{ top: index < 3 }">{{ index + 1 }}</div>

          <div class="match-main">
            <div class="match-title-row">
              <h3>{{ match.itemTitle }}</h3>
              <span v-if="match.itemStatus" class="status-pill">
                <i :style="{ background: statusDot(lostStatus(match.itemStatus).type) }"></i>
                {{ lostStatus(match.itemStatus).label }}
              </span>
            </div>

            <p v-if="match.reason" class="reason">
              <el-icon><CircleCheck /></el-icon>
              <span>{{ match.reason }}</span>
            </p>

            <div class="match-tags">
              <span class="tag-pill">{{ sourceLabel(match.source) }}</span>
              <span class="tag-pill">
                <el-icon><Location /></el-icon>{{ match.itemLocation || '地点未填写' }}
              </span>
            </div>

            <div class="match-actions">
              <el-button size="small" @click="router.push(`/lost-items/${match.lostItemId}`)">
                查看失物详情
              </el-button>
              <el-button
                v-if="itemClaimable(match)"
                size="small"
                type="primary"
                @click="openClaimFor(match)"
              >
                {{ auth.isLoggedIn ? '申请认领' : '登录后申请认领' }}
              </el-button>
            </div>
          </div>

          <div class="match-score">
            <el-progress
              type="circle"
              :percentage="Math.min(Math.round(match.score), 100)"
              :width="64"
              :stroke-width="5"
              :color="scoreColor(match.score)"
            >
              <div class="ring-content">
                <span class="score-num" :style="{ color: scoreColor(match.score) }">
                  {{ formatScore(match.score) }}
                </span>
                <span class="score-cap">匹配分</span>
              </div>
            </el-progress>
          </div>
        </div>
      </div>

      <ClaimDialog
        v-if="claimTarget"
        v-model="claimVisible"
        :lost-item-id="claimTarget.lostItemId"
        :seek-post-id="post.id"
        :item-title="claimTarget.itemTitle"
        @submitted="onClaimSubmitted"
      />
    </template>
  </div>
</template>

<style scoped>
.back-row {
  margin-bottom: 12px;
}

.mr-1 {
  margin-right: 5px;
}

.loading-card {
  padding: 30px;
}

.post-card {
  padding: 26px 28px 28px;
  margin-bottom: 30px;
}

.post-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20px;
  flex-wrap: wrap;
}

.post-heading {
  flex: 1;
  min-width: 260px;
}

.tags {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  font-weight: 500;
  color: var(--lf-text-secondary);
  background: #f3f4f6;
  padding: 2px 10px;
  border-radius: 999px;
  line-height: 1.7;
}

.status-pill i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.ai-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  font-weight: 600;
  color: var(--lf-primary-ink);
  background: var(--lf-primary-soft);
  padding: 2px 10px;
  border-radius: 999px;
  line-height: 1.7;
}

.post-card h1 {
  font-size: 25px;
  font-weight: 800;
  letter-spacing: -0.02em;
  line-height: 1.35;
  margin-bottom: 10px;
}

.post-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 20px;
  color: var(--lf-text-muted);
  font-size: 13px;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.owner-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  flex-shrink: 0;
}

.post-desc {
  margin-top: 18px;
  font-size: 14.5px;
  line-height: 1.85;
  color: #333a46;
  background: #f8f9fb;
  border: 1px solid var(--lf-border-soft);
  border-radius: 12px;
  padding: 16px 18px;
  white-space: pre-wrap;
  word-break: break-word;
}

.matches-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.matches-head h2 {
  font-size: 20px;
  font-weight: 700;
  letter-spacing: -0.02em;
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.count-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 24px;
  height: 22px;
  padding: 0 7px;
  border-radius: 999px;
  background: var(--lf-ink);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.matches-head p {
  color: var(--lf-text-secondary);
  font-size: 13px;
}

.empty-matches {
  padding: 28px 0;
}

.empty-tip {
  color: var(--lf-text-muted);
  font-size: 13px;
  margin-top: -6px;
}

.match-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.match-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 22px;
  transition: box-shadow 0.2s ease, border-color 0.2s ease, transform 0.2s cubic-bezier(0.22, 1, 0.36, 1);
}

.match-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--lf-shadow);
  border-color: #d8dbe0;
}

.rank {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  background: #f2f3f5;
  color: var(--lf-text-secondary);
  font-weight: 800;
  font-size: 14px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-variant-numeric: tabular-nums;
}

.rank.top {
  background: var(--lf-ink);
  color: #fff;
}

.match-main {
  flex: 1;
  min-width: 0;
}

.match-title-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 8px;
}

.match-title-row h3 {
  font-size: 16.5px;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: var(--lf-text);
  word-break: break-word;
}

.reason {
  display: flex;
  gap: 6px;
  align-items: flex-start;
  font-size: 13.5px;
  color: #475467;
  line-height: 1.6;
  margin-bottom: 10px;
}

.reason .el-icon {
  color: #16a34a;
  margin-top: 2px;
  flex-shrink: 0;
}

.match-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 13px;
}

.tag-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--lf-text-secondary);
  background: #f3f4f6;
  padding: 2px 10px;
  border-radius: 999px;
  line-height: 1.7;
}

.match-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.match-score {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.ring-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  line-height: 1.1;
}

.score-num {
  font-size: 15px;
  font-weight: 800;
  letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
}

.score-cap {
  font-size: 9.5px;
  color: var(--lf-text-muted);
  margin-top: 2px;
}

@media (max-width: 720px) {
  .post-card {
    padding: 20px 16px 22px;
  }

  .matches-head {
    flex-direction: column;
    align-items: stretch;
  }

  .match-card {
    padding: 16px;
    gap: 10px;
    flex-wrap: wrap;
  }

  .match-score {
    order: -1;
    margin-left: auto;
  }

  .rank {
    display: none;
  }
}
</style>
