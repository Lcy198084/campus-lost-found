<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { changeLostItemStatus, deleteLostItem, getLostItem } from '../api/lostItems'
import { listMyClaims } from '../api/claims'
import { openConversation } from '../api/messages'
import type { ClaimView, LostItemView } from '../api/types'
import ClaimDialog from '../components/ClaimDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import { useAuthStore } from '../stores/auth'
import { categoryMeta, statusDot } from '../utils/categoryMeta'
import { formatDateTime, lostStatus } from '../utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const item = ref<LostItemView | null>(null)
const loading = ref(true)
const notFound = ref(false)
const claimVisible = ref(false)
const acting = ref(false)
const myClaim = ref<ClaimView | null>(null)

const itemId = computed(() => Number(route.params.id))
const status = computed(() => lostStatus(item.value?.status))
const meta = computed(() => categoryMeta(item.value?.categoryName))
const dot = computed(() => statusDot(status.value.type))
const serial = computed(() => String(item.value?.id ?? 0).padStart(6, '0'))

const isOwner = computed(() =>
  Boolean(item.value && auth.user && (auth.isAdmin || auth.user.id === item.value.publisherId)),
)
const canClaim = computed(
  () => Boolean(item.value && !isOwner.value && ['OPEN', 'CLAIMING'].includes(item.value.status)),
)

const infoRows = computed(() => {
  if (!item.value) {
    return []
  }
  const rows: { label: string; value: string }[] = [
    { label: '物品类别', value: item.value.categoryName || '未分类' },
  ]
  if (item.value.color) {
    rows.push({ label: '颜色', value: item.value.color })
  }
  if (item.value.brand) {
    rows.push({ label: '品牌', value: item.value.brand })
  }
  rows.push(
    { label: '拾取地点', value: item.value.location || '未填写' },
    { label: '拾取时间', value: formatDateTime(item.value.foundTime) },
    { label: '发布时间', value: formatDateTime(item.value.createdAt) },
  )
  return rows
})

async function loadMyClaim() {
  if (!auth.isLoggedIn) {
    myClaim.value = null
    return
  }
  try {
    const res = await listMyClaims({ page: 1, size: 50 })
    myClaim.value = res.list.find((claim) => claim.lostItemId === itemId.value) ?? null
  } catch {
    myClaim.value = null
  }
}

async function load() {
  loading.value = true
  notFound.value = false
  try {
    item.value = await getLostItem(itemId.value)
    await loadMyClaim()
  } catch {
    notFound.value = true
  } finally {
    loading.value = false
  }
}

function openClaim() {
  if (!auth.isLoggedIn) {
    ElMessage.info('请先登录后再申请认领')
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  claimVisible.value = true
}

async function openChat() {
  if (!auth.isLoggedIn) {
    ElMessage.info('请先登录后再私信发布者')
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  if (!item.value) {
    return
  }
  try {
    const conv = await openConversation(item.value.publisherId)
    router.push(`/messages/${conv.id}`)
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

async function toggleOffShelf() {
  if (!item.value) {
    return
  }
  const offShelf = item.value.status !== 'CLOSED'
  try {
    await ElMessageBox.confirm(
      offShelf
        ? '下架后该失物不再展示在失物招领中，确定下架吗？'
        : '重新上架后失物会恢复展示，并重新为寻物的同学提供线索，确定上架吗？',
      offShelf ? '下架失物' : '重新上架',
      { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  acting.value = true
  try {
    item.value = await changeLostItemStatus(item.value.id, offShelf ? 'CLOSED' : 'OPEN')
    ElMessage.success(offShelf ? '已下架' : '已重新上架')
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    acting.value = false
  }
}

async function remove() {
  if (!item.value) {
    return
  }
  try {
    await ElMessageBox.confirm('删除后不可恢复，相关的匹配记录也会一并清理，确定删除吗？', '删除失物', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  acting.value = true
  try {
    await deleteLostItem(item.value.id)
    ElMessage.success('失物已删除')
    router.push('/lost-items')
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    acting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page-container fade-up">
    <div class="back-row">
      <el-button text @click="router.back()">
        <el-icon class="mr-1"><ArrowLeft /></el-icon>返回招领处
      </el-button>
    </div>

    <div v-if="loading" class="panel loading-card">
      <el-skeleton :rows="7" animated />
    </div>

    <div v-else-if="notFound || !item" class="panel">
      <EmptyState text="这件失物不见了" sub="它可能已经被删除或下架了，去招领处翻翻别的吧" pose="oops" :size="136">
        <el-button type="primary" @click="router.push('/lost-items')">返回失物招领</el-button>
      </EmptyState>
    </div>

    <div v-else class="detail-layout">
      <div class="panel main-card">
        <div
          class="detail-cover"
          :class="{ 'has-photo': item.imageUrl }"
          :style="item.imageUrl ? undefined : { background: `linear-gradient(120deg, ${meta.from}, ${meta.to})` }"
        >
          <template v-if="item.imageUrl">
            <img :src="item.imageUrl" class="cover-photo" alt="物品照片" />
            <span class="cover-shade"></span>
          </template>
          <div class="cover-left">
            <span class="cover-icon">
              <el-icon :size="24" :style="{ color: item.imageUrl ? '#ffc97a' : meta.color }">
                <component :is="meta.icon" />
              </el-icon>
            </span>
            <div>
              <div class="cover-cat">{{ item.categoryName || '未分类' }}</div>
              <div class="cover-sub mono">No.{{ serial }} · LOST ITEM</div>
            </div>
          </div>
          <span class="cover-status">
            <i :style="{ background: dot, boxShadow: `0 0 8px ${dot}` }"></i>{{ status.label }}
          </span>
          <el-icon v-if="!item.imageUrl" class="cover-big" :size="128" :style="{ color: meta.color }">
            <component :is="meta.icon" />
          </el-icon>
        </div>

        <div class="detail-body">
          <h1 class="serif">{{ item.title }}</h1>
          <div class="thread-byline mono">
            <el-avatar :size="24" class="mini-ava">{{ (item.publisherName || '匿').slice(0, 1) }}</el-avatar>
            <span>楼主 {{ item.publisherName || '匿名用户' }}</span>
            <i>·</i>
            <span>发表于 {{ formatDateTime(item.createdAt) }}</span>
          </div>

          <div class="block">
            <h3 class="serif">[ 物品描述 ]</h3>
            <p class="desc-text">{{ item.description || '楼主没有填写详细描述' }}</p>
          </div>

          <div class="block">
            <h3 class="serif">[ 物品信息 ]</h3>
            <div class="info-grid">
              <div v-for="row in infoRows" :key="row.label" class="info-cell">
                <span class="info-label mono">{{ row.label }}</span>
                <span class="info-value">{{ row.value }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <aside class="side-card panel">
        <div class="publisher">
          <el-avatar :size="44" class="avatar">{{ (item.publisherName || '用').slice(0, 1) }}</el-avatar>
          <div>
            <div class="publisher-name">{{ item.publisherName || '匿名用户' }}</div>
            <div class="publisher-role mono">楼主 · 拾到者</div>
          </div>
        </div>

        <div class="side-divider"></div>

        <template v-if="isOwner">
          <el-alert
            type="info"
            :closable="false"
            title="这是你发布的失物，可以在个人中心审核收到的认领申请"
            class="owner-tip"
          />
          <div class="action-stack">
            <el-button type="primary" size="large" @click="router.push(`/lost-items/${item.id}/edit`)">
              <el-icon class="mr-1"><Edit /></el-icon>编辑信息
            </el-button>
            <el-button size="large" :loading="acting" @click="toggleOffShelf">
              {{ item.status === 'CLOSED' ? '重新上架' : '下架失物' }}
            </el-button>
            <el-button size="large" @click="router.push({ path: '/me', query: { tab: 'received' } })">
              <el-icon class="mr-1"><List /></el-icon>查看认领申请
            </el-button>
            <el-button size="large" type="danger" plain :loading="acting" @click="remove">
              <el-icon class="mr-1"><Delete /></el-icon>删除失物
            </el-button>
          </div>
        </template>

        <template v-else>
          <p class="claim-hint">
            如果它真的是你丢的东西，说说只有物主才知道的细节，比如划痕、贴纸、刻字。发布者确认后就能取回。
          </p>
          <el-button v-if="myClaim?.status === 'PENDING'" size="large" disabled class="claim-btn">
            已申请，等待审核
          </el-button>
          <el-button v-else-if="myClaim?.status === 'APPROVED'" size="large" disabled class="claim-btn">
            认领已通过
          </el-button>
          <el-button v-else-if="canClaim" type="primary" size="large" class="claim-btn" @click="openClaim">
            {{
              auth.isLoggedIn
                ? myClaim?.status === 'REJECTED'
                  ? '重新申请认领'
                  : '申请认领'
                : '登录后申请认领'
            }}
          </el-button>
          <el-button v-else-if="item.status === 'CLAIMED'" size="large" disabled class="claim-btn">
            该失物已被认领
          </el-button>
          <el-button v-else-if="item.status === 'CLOSED'" size="large" disabled class="claim-btn">
            该失物已下架
          </el-button>
          <el-button size="large" class="claim-btn chat-btn" @click="openChat">
            <el-icon class="mr-1"><ChatDotRound /></el-icon>
            {{ auth.isLoggedIn ? '私信发布者' : '登录后私信发布者' }}
          </el-button>
        </template>

        <div class="night-tip">
          <div class="tip-title mono">[ 守夜人提示 ]</div>
          <p>认领时请描述只有物主才知道的细节，关键特征不要提前公开，建议线下核验后再领取。</p>
        </div>
      </aside>
    </div>

    <ClaimDialog
      v-if="item"
      v-model="claimVisible"
      :lost-item-id="item.id"
      :item-title="item.title"
      @submitted="load"
    />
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

.detail-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 336px;
  gap: 22px;
  align-items: start;
}

.main-card {
  overflow: hidden;
}

.detail-cover {
  position: relative;
  height: 132px;
  padding: 22px 26px;
  overflow: hidden;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.detail-cover.has-photo {
  height: 260px;
}

.cover-photo {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(6, 10, 20, 0.55) 0%, rgba(6, 10, 20, 0.1) 45%, rgba(6, 10, 20, 0.55) 100%);
}

.cover-left {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 12px;
}

.cover-icon {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  background: rgba(8, 13, 26, 0.55);
  border: 1px solid rgba(255, 255, 255, 0.1);
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.cover-cat {
  font-size: 15px;
  font-weight: 700;
  color: #eef2fb;
}

.cover-sub {
  font-size: 12px;
  letter-spacing: 0.08em;
  color: rgba(222, 231, 247, 0.62);
  margin-top: 2px;
}

.cover-status {
  position: absolute;
  z-index: 1;
  top: 20px;
  right: 22px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: rgba(8, 13, 26, 0.62);
  border: 1px solid rgba(255, 255, 255, 0.1);
  padding: 4px 11px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  color: #dbe4f5;
}

.cover-status i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

.cover-big {
  position: absolute;
  right: 26px;
  bottom: -36px;
  opacity: 0.2;
  transform: rotate(-10deg);
  pointer-events: none;
}

.detail-body {
  padding: 24px 28px 32px;
}

.detail-body h1 {
  font-size: 28px;
  font-weight: 800;
  letter-spacing: 0.02em;
  line-height: 1.35;
  color: var(--lf-text);
}

.thread-byline {
  margin-top: 10px;
  display: flex;
  align-items: center;
  gap: 7px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--lf-text-muted);
}

.thread-byline i {
  font-style: normal;
  opacity: 0.5;
}

.mini-ava {
  background: rgba(255, 180, 84, 0.16);
  color: var(--lf-amber-strong);
  font-size: 12px;
  font-weight: 700;
}

.block {
  margin-top: 26px;
}

.block h3 {
  font-size: 15px;
  font-weight: 800;
  letter-spacing: 0.03em;
  margin-bottom: 10px;
  color: var(--lf-text);
}

.desc-text {
  color: #cbd5e8;
  font-size: 14.5px;
  line-height: 1.85;
  white-space: pre-wrap;
  word-break: break-word;
  background: #0e1628;
  border: 1px solid var(--lf-border);
  border-radius: 12px;
  padding: 16px 18px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.info-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
  background: #0f1729;
  border: 1px solid var(--lf-border);
  border-radius: 12px;
  padding: 11px 14px;
}

.info-label {
  font-size: 12px;
  letter-spacing: 0.04em;
  color: var(--lf-text-muted);
}

.info-value {
  font-size: 14px;
  font-weight: 600;
  color: var(--lf-text);
  word-break: break-word;
}

.side-card {
  padding: 22px;
  position: sticky;
  top: 86px;
}

.publisher {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar {
  background: linear-gradient(135deg, #ffc66b, #ffb454);
  color: #221607;
  font-weight: 800;
  font-size: 17px;
  flex-shrink: 0;
}

.publisher-name {
  font-size: 15px;
  font-weight: 700;
}

.publisher-role {
  font-size: 12px;
  color: var(--lf-text-muted);
  letter-spacing: 0.04em;
}

.side-divider {
  height: 1px;
  background: var(--lf-border);
  margin: 18px 0;
}

.owner-tip {
  margin-bottom: 14px;
}

.action-stack {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.action-stack .el-button {
  width: 100%;
  margin-left: 0;
  height: 44px;
}

.claim-hint {
  font-size: 13.5px;
  color: var(--lf-text-secondary);
  line-height: 1.75;
  margin-bottom: 16px;
}

.claim-btn {
  width: 100%;
  height: 46px;
  margin-left: 0;
  margin-bottom: 8px;
  font-weight: 700;
}

.chat-btn {
  margin-top: 2px;
}

.night-tip {
  margin-top: 18px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #0e1628;
  border: 1px dashed var(--lf-border);
}

.tip-title {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--lf-amber);
  margin-bottom: 4px;
}

.night-tip p {
  font-size: 12px;
  line-height: 1.7;
  color: var(--lf-text-muted);
}

@media (max-width: 900px) {
  .detail-layout {
    grid-template-columns: 1fr;
  }

  .side-card {
    position: static;
  }

  .info-grid {
    grid-template-columns: 1fr;
  }

  .detail-body {
    padding: 20px 18px 26px;
  }

  .detail-cover {
    padding: 18px;
  }

  .cover-status {
    top: 16px;
    right: 14px;
  }
}
</style>
