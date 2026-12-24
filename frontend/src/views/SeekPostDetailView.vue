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
  submitMatchFeedback,
} from '../api/seekPosts'
import { openConversation } from '../api/messages'
import { listMyClaims } from '../api/claims'
import type { MatchView, SeekPostView } from '../api/types'
import ClaimDialog from '../components/ClaimDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import MascotBot from '../components/MascotBot.vue'
import { useAuthStore } from '../stores/auth'
import { formatDateTime, lostStatus, seekStatus } from '../utils/format'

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
const myClaimStatus = ref<Record<number, string>>({})

let pollTimer: number | undefined

const isOwner = computed(() =>
  Boolean(post.value && auth.user && (auth.isAdmin || auth.user.id === post.value.userId)),
)

function claimStateFor(match: MatchView) {
  return myClaimStatus.value[match.lostItemId] || ''
}

function itemClaimable(match: MatchView) {
  const status = claimStateFor(match)
  if (status === 'PENDING' || status === 'APPROVED') {
    return false
  }
  return Boolean(match.itemStatus && ['OPEN', 'CLAIMING'].includes(match.itemStatus))
}

async function loadMyClaims() {
  if (!auth.isLoggedIn) {
    myClaimStatus.value = {}
    return
  }
  try {
    const res = await listMyClaims({ page: 1, size: 50 })
    const map: Record<number, string> = {}
    res.list.forEach((claim) => {
      if (!map[claim.lostItemId]) {
        map[claim.lostItemId] = claim.status
      }
    })
    myClaimStatus.value = map
  } catch {
    myClaimStatus.value = {}
  }
}

function formatScore(score: number) {
  return Number(score).toFixed(1)
}

function scoreColor(score: number) {
  if (score >= 80) {
    return '#4ade80'
  }
  if (score >= 60) {
    return '#ff8a3d'
  }
  return '#ff8b7a'
}

function ntagFor(type: string) {
  if (type === 'success') {
    return 'green'
  }
  if (type === 'danger') {
    return 'hot'
  }
  if (type === 'info') {
    return 'mute'
  }
  return 'amber'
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
    ElMessage.info('暂时没有新的线索')
  }
}

async function handleRematch() {
  acting.value = true
  try {
    await rematchSeekPost(postId.value)
    ElMessage.success('已重新匹配，线索稍后自动刷新')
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
        ? '确认已经找回物品了吗？标记后这张悬赏不再参与新的匹配'
        : '重新开启后这张悬赏会恢复寻找状态并重新参与匹配，确定开启吗？',
      target === 'FOUND' ? '标记已找回' : '重新开启寻找',
      { type: 'info', confirmButtonText: '确定', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  acting.value = true
  try {
    post.value = await changeSeekPostStatus(post.value.id, target)
    ElMessage.success(target === 'FOUND' ? '已标记为找回，恭喜' : '已重新开启寻找')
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
    await ElMessageBox.confirm('删除后不可恢复，匹配线索也会一并清理，确定删除吗？', '删除寻物启事', {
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
    ElMessage.success('悬赏已删除')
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
  if (claimTarget.value) {
    myClaimStatus.value = { ...myClaimStatus.value, [claimTarget.value.lostItemId]: 'PENDING' }
  }
  loadMatches(true)
}

async function sendFeedback(match: MatchView, feedback: 'USEFUL' | 'NOT_USEFUL') {
  if (!post.value) {
    return
  }
  try {
    const updated = await submitMatchFeedback(post.value.id, match.id, feedback)
    const index = matches.value.findIndex((item) => item.id === match.id)
    if (index >= 0) {
      matches.value.splice(index, 1, updated)
    }
    ElMessage.success(feedback === 'USEFUL' ? '已记录，感谢你的反馈' : '已记录，后续会减少类似推荐')
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

async function openChatWithOwner() {
  if (!auth.isLoggedIn) {
    ElMessage.info('请先登录后再私信失主')
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  if (!post.value) {
    return
  }
  try {
    const conv = await openConversation(post.value.userId)
    router.push(`/messages/${conv.id}`)
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

onMounted(async () => {
  loading.value = true
  await loadPost()
  if (post.value) {
    await loadMatches()
    await loadMyClaims()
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
        <el-icon class="mr-1"><ArrowLeft /></el-icon>返回悬赏板
      </el-button>
    </div>

    <div v-if="loading" class="panel loading-card">
      <el-skeleton :rows="6" animated />
    </div>

    <div v-else-if="notFound || !post" class="panel">
      <EmptyState text="这张悬赏被吞了" sub="它可能已经被删除，去悬赏板看看别的帖子吧" pose="oops" :size="136">
        <el-button type="primary" @click="router.push('/seek-posts')">返回悬赏板</el-button>
      </EmptyState>
    </div>

    <template v-else>
      <div class="panel post-card">
        <div class="post-head">
          <div class="post-heading">
            <div class="tags">
              <span class="ntag hot">悬赏</span>
              <span class="ntag" :class="ntagFor(seekStatus(post.status).type)">
                {{ seekStatus(post.status).label }}
              </span>
              <span class="ntag mute">No.{{ String(post.id).padStart(6, '0') }}</span>
            </div>
            <h1 class="serif">{{ post.title }}</h1>
            <div class="post-meta mono">
              <span class="meta-item">
                <el-icon><User /></el-icon>{{ post.userName || '匿名用户' }}
              </span>
              <span class="meta-item">
                <el-icon><Location /></el-icon>{{ post.locationHint || '地点未填' }}
              </span>
              <span class="meta-item">
                <el-icon><Clock /></el-icon>丢失于 {{ formatDateTime(post.lostTime) }}
              </span>
              <span class="meta-item">发布于 {{ formatDateTime(post.createdAt) }}</span>
            </div>
          </div>

          <div v-if="isOwner" class="owner-actions">
            <el-button @click="router.push(`/seek-posts/${post.id}/edit`)">
              <el-icon class="mr-1"><Edit /></el-icon>编辑
            </el-button>
            <el-button type="primary" plain :loading="acting" :disabled="post.status !== 'SEARCHING'" @click="handleRematch">
              <el-icon class="mr-1"><Refresh /></el-icon>重新搜索
            </el-button>
            <el-button :loading="acting" @click="toggleStatus">
              {{ post.status === 'SEARCHING' ? '标记已找回' : '重新开启寻找' }}
            </el-button>
            <el-button type="danger" plain :loading="acting" @click="remove">
              <el-icon class="mr-1"><Delete /></el-icon>删除
            </el-button>
          </div>
          <div v-else class="owner-actions">
            <el-button type="primary" plain @click="openChatWithOwner">
              <el-icon class="mr-1"><ChatDotRound /></el-icon>
              {{ auth.isLoggedIn ? '私信失主' : '登录后私信失主' }}
            </el-button>
          </div>
        </div>

        <div class="post-desc">{{ post.description }}</div>
        <img v-if="post.imageUrl" :src="post.imageUrl" class="post-photo" alt="参考照片" />
      </div>

      <div class="matches-head">
        <div>
          <h2 class="serif">
            <span class="bracket">[</span> 线索 <span class="bracket">]</span>
            <span class="count-badge mono">{{ matches.length }}</span>
          </h2>
          <p>小火龙根据你描述的颜色、地点和特征，从招领处里挑出来的相似失物</p>
        </div>
        <el-button :loading="matchesLoading" @click="refreshMatches">
          <el-icon class="mr-1"><Refresh /></el-icon>刷新线索
        </el-button>
      </div>

      <div v-if="matchesLoading && matches.length === 0" class="panel loading-card">
        <el-skeleton :rows="4" animated />
      </div>

      <div v-else-if="matches.length === 0" class="panel scan-panel">
        <template v-if="post.status === 'SEARCHING'">
          <div class="scan-visual">
            <span class="radar-ring r1"></span>
            <span class="radar-ring r2"></span>
            <span class="radar-ring r3"></span>
            <div class="scan-bot">
              <MascotBot pose="search" />
            </div>
          </div>
          <p class="scan-title serif">小火龙正在翻遍招领处…</p>
          <p class="scan-sub mono">SCANNING · 通常几秒内就能翻出线索</p>
          <el-button class="scan-btn" :loading="matchesLoading" @click="refreshMatches">
            <el-icon class="mr-1"><Refresh /></el-icon>再翻一次
          </el-button>
        </template>
        <EmptyState
          v-else
          text="这张悬赏已经不再匹配了"
          sub="它当前不是寻找中的状态，重新开启后小火龙会继续帮你翻"
          pose="sleep"
          :size="124"
        />
      </div>

      <template v-else>
        <div class="result-banner">
          <span class="mono">叮！找到 {{ matches.length }} 条线索</span>
          <span class="result-hint mono">按匹配度从高到低排列</span>
        </div>
        <div class="match-list">
          <div
            v-for="(match, index) in matches"
            :key="match.id"
            class="match-card panel"
            :style="{ animationDelay: `${index * 90}ms` }"
          >
            <div class="rank mono">{{ index + 1 }}F</div>

            <div class="match-main">
              <div class="match-title-row">
                <span class="mono floor-mark">{{ index + 1 }}F</span>
                <h3>{{ match.itemTitle }}</h3>
                <span v-if="match.itemStatus" class="ntag" :class="ntagFor(lostStatus(match.itemStatus).type)">
                  {{ lostStatus(match.itemStatus).label }}
                </span>
              </div>

              <p v-if="match.reason" class="reason">
                <el-icon><CircleCheck /></el-icon>
                <span>{{ match.reason }}</span>
              </p>

              <div class="match-tags">
                <span class="tag-pill">
                  <el-icon><Location /></el-icon>{{ match.itemLocation || '地点未填' }}
                </span>
                <span class="tag-pill">来自招领处</span>
              </div>

              <div class="match-actions">
                <el-button size="small" @click="router.push(`/lost-items/${match.lostItemId}`)">
                  查看失物详情
                </el-button>
                <el-button
                  v-if="claimStateFor(match) === 'PENDING'"
                  size="small"
                  disabled
                >
                  已申请，等待审核
                </el-button>
                <el-button
                  v-else-if="itemClaimable(match)"
                  size="small"
                  type="primary"
                  @click="openClaimFor(match)"
                >
                  {{ auth.isLoggedIn ? (claimStateFor(match) === 'REJECTED' ? '重新申请认领' : '申请认领') : '登录后申请认领' }}
                </el-button>
              </div>

              <div v-if="isOwner" class="feedback-row">
                <span class="feedback-label mono">这条线索对你有帮助吗</span>
                <button
                  type="button"
                  class="feedback-btn"
                  :class="{ active: match.feedback === 'USEFUL' }"
                  @click="sendFeedback(match, 'USEFUL')"
                >
                  <el-icon><CircleCheck /></el-icon>有帮助
                </button>
                <button
                  type="button"
                  class="feedback-btn"
                  :class="{ active: match.feedback === 'NOT_USEFUL' }"
                  @click="sendFeedback(match, 'NOT_USEFUL')"
                >
                  <el-icon><Close /></el-icon>不相关
                </button>
              </div>
            </div>

            <div class="match-score">
              <el-progress
                type="circle"
                :percentage="Math.min(Math.round(match.score), 100)"
                :width="66"
                :stroke-width="5"
                :color="scoreColor(match.score)"
              >
                <div class="ring-content">
                  <span class="score-num mono" :style="{ color: scoreColor(match.score) }">
                    {{ formatScore(match.score) }}
                  </span>
                  <span class="score-cap">匹配度</span>
                </div>
              </el-progress>
            </div>
          </div>
        </div>
      </template>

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
  gap: 7px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.post-card h1 {
  font-size: 27px;
  font-weight: 800;
  letter-spacing: 0.02em;
  line-height: 1.35;
  margin-bottom: 10px;
}

.post-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 20px;
  color: var(--lf-text-muted);
  font-size: 12px;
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
  color: #ecd9ca;
  background: #1e120f;
  border: 1px solid var(--lf-border);
  border-radius: 12px;
  padding: 16px 18px;
  white-space: pre-wrap;
  word-break: break-word;
}

.post-photo {
  display: block;
  margin-top: 14px;
  width: 100%;
  max-width: 440px;
  max-height: 320px;
  object-fit: cover;
  border-radius: 14px;
  border: 1px solid var(--lf-border);
  background: #170c0a;
}

.matches-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.matches-head h2 {
  font-size: 21px;
  font-weight: 800;
  letter-spacing: 0.03em;
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.bracket {
  color: var(--lf-amber);
}

.count-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 24px;
  height: 22px;
  padding: 0 7px;
  border-radius: 6px;
  background: var(--lf-amber-soft);
  border: 1px solid rgba(255, 138, 61, 0.45);
  color: var(--lf-amber-strong);
  font-size: 12px;
  font-weight: 700;
}

.matches-head p {
  color: var(--lf-text-secondary);
  font-size: 13px;
}

/* 扫描等待 */
.scan-panel {
  padding: 26px 20px 34px;
  text-align: center;
  background: radial-gradient(600px 260px at 50% 0%, rgba(255, 209, 102, 0.08), transparent 70%), var(--lf-surface);
}

.scan-visual {
  position: relative;
  width: 240px;
  height: 210px;
  margin: 0 auto 6px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.scan-bot {
  position: relative;
  z-index: 2;
  width: 128px;
  filter: drop-shadow(0 14px 24px rgba(0, 0, 0, 0.5));
}

.radar-ring {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 120px;
  height: 120px;
  margin: -60px 0 0 -60px;
  border-radius: 50%;
  border: 1.5px solid rgba(255, 209, 102, 0.55);
  animation: radar-expand 2.8s ease-out infinite;
}

.radar-ring.r2 {
  animation-delay: 0.9s;
}

.radar-ring.r3 {
  animation-delay: 1.8s;
}

@keyframes radar-expand {
  0% {
    transform: scale(0.55);
    opacity: 0.85;
  }
  100% {
    transform: scale(2.15);
    opacity: 0;
  }
}

.scan-title {
  font-size: 19px;
  font-weight: 800;
  letter-spacing: 0.03em;
  color: var(--lf-text);
}

.scan-sub {
  margin-top: 6px;
  font-size: 12px;
  letter-spacing: 0.1em;
  color: var(--lf-cyan);
  opacity: 0.8;
}

.scan-btn {
  margin-top: 16px;
}

/* 结果 */
.result-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
  padding: 8px 14px;
  border-radius: 10px;
  background: var(--lf-amber-soft);
  border: 1px solid rgba(255, 138, 61, 0.3);
  color: var(--lf-amber-strong);
  font-size: 13px;
  font-weight: 700;
}

.result-hint {
  font-weight: 500;
  font-size: 12px;
  color: var(--lf-text-secondary);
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
  animation: lf-fade-up 0.5s cubic-bezier(0.22, 1, 0.36, 1) both;
  transition: box-shadow 0.2s ease, border-color 0.2s ease, transform 0.2s cubic-bezier(0.22, 1, 0.36, 1);
}

.match-card:hover {
  transform: translateY(-2px);
  border-color: rgba(255, 138, 61, 0.45);
  box-shadow: 0 16px 34px -20px rgba(0, 0, 0, 0.8), 0 0 22px rgba(255, 138, 61, 0.07);
}

.rank {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: rgba(255, 138, 61, 0.14);
  border: 1px solid rgba(255, 138, 61, 0.42);
  color: var(--lf-amber-strong);
  font-weight: 800;
  font-size: 13px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.floor-mark {
  display: none;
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
  color: var(--lf-text);
  word-break: break-word;
}

.reason {
  display: flex;
  gap: 6px;
  align-items: flex-start;
  font-size: 13.5px;
  color: #e0cbbf;
  line-height: 1.6;
  margin-bottom: 10px;
}

.reason .el-icon {
  color: var(--lf-green);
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
  background: rgba(30, 42, 71, 0.65);
  border: 1px solid #3c231c;
  padding: 2px 10px;
  border-radius: 999px;
  line-height: 1.7;
}

.match-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.feedback-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--lf-border);
}

.feedback-label {
  font-size: 12px;
  color: var(--lf-text-muted);
}

.feedback-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border-radius: 999px;
  border: 1px solid var(--lf-border);
  background: transparent;
  color: var(--lf-text-secondary);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.16s ease;
}

.feedback-btn:hover {
  border-color: rgba(255, 138, 61, 0.55);
  color: var(--lf-amber-strong);
}

.feedback-btn.active {
  border-color: rgba(255, 138, 61, 0.7);
  background: rgba(255, 138, 61, 0.14);
  color: var(--lf-amber-strong);
  font-weight: 600;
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
  font-variant-numeric: tabular-nums;
}

.score-cap {
  font-size: 12px;
  color: var(--lf-text-muted);
  margin-top: 2px;
  font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif;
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

  .rank {
    display: none;
  }

  .floor-mark {
    display: inline-flex;
    align-items: center;
    padding: 1px 7px;
    border-radius: 6px;
    background: var(--lf-amber-soft);
    border: 1px solid rgba(255, 138, 61, 0.42);
    color: var(--lf-amber-strong);
    font-size: 12px;
    font-weight: 700;
  }

  .match-score {
    margin-left: auto;
  }
}
</style>
