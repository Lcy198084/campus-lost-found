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
    return '#4a6cf7'
  }
  return '#f59e0b'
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
          <el-button type="primary" round @click="router.push('/seek-posts')">返回寻物启事</el-button>
        </template>
      </el-result>
    </div>

    <template v-else>
      <div class="panel post-card">
        <div class="tags">
          <el-tag :type="seekStatus(post.status).type" round effect="light">
            {{ seekStatus(post.status).label }}
          </el-tag>
          <span class="ai-chip">
            <el-icon><MagicStick /></el-icon>AI 语义匹配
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
        <div class="post-desc">{{ post.description }}</div>

        <div v-if="isOwner" class="owner-actions">
          <el-button type="primary" plain :loading="acting" :disabled="post.status !== 'SEARCHING'" @click="handleRematch">
            <el-icon class="mr-1"><Refresh /></el-icon>重新匹配
          </el-button>
          <el-button :loading="acting" @click="toggleStatus">
            {{ post.status === 'SEARCHING' ? '标记已找回' : '重新开启寻找' }}
          </el-button>
          <el-button type="danger" plain :loading="acting" @click="remove">
            <el-icon class="mr-1"><Delete /></el-icon>删除启事
          </el-button>
        </div>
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
          <div class="match-body">
            <div class="match-top">
              <div class="match-title-row">
                <h3>{{ match.itemTitle }}</h3>
                <el-tag
                  v-if="match.itemStatus"
                  :type="lostStatus(match.itemStatus).type"
                  size="small"
                  round
                  effect="light"
                >
                  {{ lostStatus(match.itemStatus).label }}
                </el-tag>
              </div>
              <div class="score-box">
                <span class="score-num" :style="{ color: scoreColor(match.score) }">
                  {{ formatScore(match.score) }}
                </span>
                <span class="score-label">匹配分</span>
              </div>
            </div>

            <el-progress
              :percentage="Math.min(Math.round(match.score), 100)"
              :stroke-width="8"
              :show-text="false"
              :color="scoreColor(match.score)"
              class="score-bar"
            />

            <div class="match-tags">
              <span class="tag-pill">{{ sourceLabel(match.source) }}</span>
              <span class="tag-pill">
                <el-icon><Location /></el-icon>{{ match.itemLocation || '地点未填写' }}
              </span>
            </div>

            <p v-if="match.reason" class="reason">
              <el-icon><CircleCheck /></el-icon>
              <span>{{ match.reason }}</span>
            </p>

            <div class="match-actions">
              <el-button size="small" round @click="router.push(`/lost-items/${match.lostItemId}`)">
                查看失物详情
              </el-button>
              <el-button
                v-if="itemClaimable(match)"
                size="small"
                type="primary"
                round
                @click="openClaimFor(match)"
              >
                {{ auth.isLoggedIn ? '申请认领' : '登录后申请认领' }}
              </el-button>
            </div>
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
  margin-bottom: 10px;
}

.mr-1 {
  margin-right: 5px;
}

.loading-card {
  padding: 30px;
}

.post-card {
  padding: 26px 30px;
  margin-bottom: 26px;
}

.tags {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.ai-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  font-weight: 600;
  color: #3d5afe;
  background: #eef1ff;
  padding: 3px 10px;
  border-radius: 999px;
}

.post-card h1 {
  font-size: 25px;
  font-weight: 800;
  line-height: 1.35;
  margin-bottom: 10px;
}

.post-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 20px;
  color: var(--lf-text-muted);
  font-size: 13px;
  margin-bottom: 16px;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.post-desc {
  font-size: 14.5px;
  line-height: 1.8;
  color: #344054;
  background: #f8faff;
  border: 1px solid #edf1fa;
  border-radius: 12px;
  padding: 14px 16px;
  white-space: pre-wrap;
  word-break: break-word;
}

.owner-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 18px;
}

.matches-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.matches-head h2 {
  font-size: 20px;
  font-weight: 700;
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
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
  font-size: 12.5px;
  font-weight: 700;
}

.matches-head p {
  color: var(--lf-text-secondary);
  font-size: 13px;
}

.empty-matches {
  padding: 26px 0;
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
  gap: 16px;
  padding: 20px 22px;
  transition: box-shadow 0.2s ease, border-color 0.2s ease;
}

.match-card:hover {
  box-shadow: 0 12px 28px rgba(74, 108, 247, 0.13);
  border-color: var(--el-color-primary-light-7);
}

.rank {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  background: #f2f4fa;
  color: var(--lf-text-secondary);
  font-weight: 800;
  font-size: 15px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.rank.top {
  background: linear-gradient(135deg, #4a6cf7, #6f8cff);
  color: #fff;
  box-shadow: 0 6px 14px rgba(74, 108, 247, 0.3);
}

.match-body {
  flex: 1;
  min-width: 0;
}

.match-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 10px;
}

.match-title-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  min-width: 0;
}

.match-title-row h3 {
  font-size: 16.5px;
  font-weight: 700;
  color: var(--lf-text);
  word-break: break-word;
}

.score-box {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  flex-shrink: 0;
}

.score-num {
  font-size: 22px;
  font-weight: 800;
  line-height: 1.1;
}

.score-label {
  font-size: 11.5px;
  color: var(--lf-text-muted);
}

.score-bar {
  margin-bottom: 12px;
}

.match-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.tag-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--lf-text-secondary);
  background: #f5f7fb;
  padding: 2px 10px;
  border-radius: 999px;
}

.reason {
  display: flex;
  gap: 6px;
  align-items: flex-start;
  font-size: 13.5px;
  color: #475467;
  line-height: 1.6;
  margin-bottom: 14px;
}

.reason .el-icon {
  color: #16a34a;
  margin-top: 2px;
  flex-shrink: 0;
}

.match-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

@media (max-width: 640px) {
  .post-card {
    padding: 20px 16px;
  }

  .matches-head {
    flex-direction: column;
    align-items: stretch;
  }

  .match-card {
    padding: 16px;
    gap: 10px;
  }
}
</style>
