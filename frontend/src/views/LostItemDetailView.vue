<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { changeLostItemStatus, deleteLostItem, getLostItem } from '../api/lostItems'
import type { LostItemView } from '../api/types'
import ClaimDialog from '../components/ClaimDialog.vue'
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

const itemId = computed(() => Number(route.params.id))
const status = computed(() => lostStatus(item.value?.status))
const meta = computed(() => categoryMeta(item.value?.categoryName))
const dot = computed(() => statusDot(status.value.type))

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
  return [
    { label: '物品类别', value: item.value.categoryName || '未分类' },
    { label: '颜色', value: item.value.color || '未填写' },
    { label: '品牌', value: item.value.brand || '未填写' },
    { label: '拾取地点', value: item.value.location || '未填写' },
    { label: '拾取时间', value: formatDateTime(item.value.foundTime) },
    { label: '发布时间', value: formatDateTime(item.value.createdAt) },
  ]
})

async function load() {
  loading.value = true
  notFound.value = false
  try {
    item.value = await getLostItem(itemId.value)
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

async function toggleOffShelf() {
  if (!item.value) {
    return
  }
  const offShelf = item.value.status !== 'CLOSED'
  try {
    await ElMessageBox.confirm(
      offShelf
        ? '下架后该失物不再展示在列表和 AI 匹配中，确定下架吗？'
        : '重新上架后失物会恢复展示并重新参与 AI 匹配，确定上架吗？',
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
        <el-icon class="mr-1"><ArrowLeft /></el-icon>返回
      </el-button>
    </div>

    <div v-if="loading" class="panel loading-card">
      <el-skeleton :rows="7" animated />
    </div>

    <div v-else-if="notFound || !item" class="panel">
      <el-result icon="warning" title="失物不存在" sub-title="该失物可能已被删除或下架">
        <template #extra>
          <el-button type="primary" @click="router.push('/lost-items')">返回失物招领</el-button>
        </template>
      </el-result>
    </div>

    <div v-else class="detail-layout">
      <div class="panel main-card">
        <div class="detail-cover" :style="{ background: `linear-gradient(120deg, ${meta.from}, ${meta.to})` }">
          <div class="cover-left">
            <span class="cover-icon">
              <el-icon :size="24"><component :is="meta.icon" /></el-icon>
            </span>
            <div>
              <div class="cover-cat">{{ item.categoryName || '未分类' }}</div>
              <div class="cover-sub">失物登记信息</div>
            </div>
          </div>
          <span class="cover-status">
            <i :style="{ background: dot }"></i>{{ status.label }}
          </span>
          <el-icon class="cover-big" :size="126" :style="{ color: meta.color }">
            <component :is="meta.icon" />
          </el-icon>
        </div>

        <div class="detail-body">
          <h1>{{ item.title }}</h1>
          <p class="publish-line">
            由 {{ item.publisherName || '匿名用户' }} 发布于 {{ formatDateTime(item.createdAt) }}
          </p>

          <div class="block">
            <h3>物品描述</h3>
            <p class="desc-text">{{ item.description || '发布者未填写详细描述' }}</p>
          </div>

          <div class="block">
            <h3>物品信息</h3>
            <div class="info-grid">
              <div v-for="row in infoRows" :key="row.label" class="info-cell">
                <span class="info-label">{{ row.label }}</span>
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
            <div class="publisher-role">失物发布者</div>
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
            如果你确定这是你丢失的物品，请描述物品的细节特征完成核验，发布者审核通过后即可领取。
          </p>
          <el-button v-if="canClaim" type="primary" size="large" class="claim-btn" @click="openClaim">
            {{ auth.isLoggedIn ? '申请认领' : '登录后申请认领' }}
          </el-button>
          <el-button v-else-if="item.status === 'CLAIMED'" size="large" disabled class="claim-btn">
            该失物已被认领
          </el-button>
          <el-button v-else-if="item.status === 'CLOSED'" size="large" disabled class="claim-btn">
            该失物已下架
          </el-button>
        </template>

        <div class="safety-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>认领过程中请勿提前透露关键特征，建议线下核验后领取</span>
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
  background: rgba(255, 255, 255, 0.78);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(16, 24, 40, 0.06);
}

.cover-cat {
  font-size: 15px;
  font-weight: 700;
  color: #2b303b;
}

.cover-sub {
  font-size: 12px;
  color: #5f6774;
}

.cover-status {
  position: absolute;
  z-index: 1;
  top: 22px;
  right: 24px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: rgba(255, 255, 255, 0.88);
  padding: 4px 11px;
  border-radius: 999px;
  font-size: 12.5px;
  font-weight: 600;
  color: #2b303b;
}

.cover-status i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

.cover-big {
  position: absolute;
  right: 28px;
  bottom: -34px;
  opacity: 0.2;
  transform: rotate(-10deg);
  pointer-events: none;
  color: #475467;
}

.detail-body {
  padding: 24px 28px 32px;
}

.detail-body h1 {
  font-size: 27px;
  font-weight: 800;
  letter-spacing: -0.02em;
  line-height: 1.3;
}

.publish-line {
  margin-top: 8px;
  font-size: 13px;
  color: var(--lf-text-muted);
}

.block {
  margin-top: 26px;
}

.block h3 {
  font-size: 14px;
  font-weight: 700;
  margin-bottom: 10px;
  color: var(--lf-text);
}

.desc-text {
  color: #333a46;
  font-size: 14.5px;
  line-height: 1.85;
  white-space: pre-wrap;
  word-break: break-word;
  background: #f8f9fb;
  border: 1px solid var(--lf-border-soft);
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
  gap: 2px;
  background: #fafbfc;
  border: 1px solid var(--lf-border-soft);
  border-radius: 12px;
  padding: 11px 14px;
}

.info-label {
  font-size: 12px;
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
  top: 84px;
}

.publisher {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar {
  background: var(--lf-ink);
  color: #fff;
  font-weight: 700;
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
}

.side-divider {
  height: 1px;
  background: var(--lf-border-soft);
  margin: 18px 0;
}

.owner-tip {
  margin-bottom: 14px;
  border-radius: 10px;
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
  font-weight: 600;
}

.safety-tip {
  display: flex;
  gap: 6px;
  margin-top: 16px;
  font-size: 12px;
  color: var(--lf-text-muted);
  line-height: 1.6;
}

.safety-tip .el-icon {
  margin-top: 2px;
  flex-shrink: 0;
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
    top: 18px;
    right: 16px;
  }
}
</style>
