<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { changeLostItemStatus, deleteLostItem, getLostItem } from '../api/lostItems'
import type { LostItemView } from '../api/types'
import ClaimDialog from '../components/ClaimDialog.vue'
import { useAuthStore } from '../stores/auth'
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
          <el-button type="primary" round @click="router.push('/lost-items')">返回失物招领</el-button>
        </template>
      </el-result>
    </div>

    <div v-else class="detail-layout">
      <div class="panel main-card">
        <div class="title-block">
          <div class="tags">
            <el-tag :type="lostStatus(item.status).type" round effect="light">
              {{ lostStatus(item.status).label }}
            </el-tag>
            <span class="category-chip">{{ item.categoryName || '未分类' }}</span>
          </div>
          <h1>{{ item.title }}</h1>
        </div>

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

      <aside class="panel side-card">
        <div class="publisher">
          <el-avatar :size="46" class="avatar">{{ (item.publisherName || '用').slice(0, 1) }}</el-avatar>
          <div>
            <div class="publisher-name">{{ item.publisherName || '匿名用户' }}</div>
            <div class="publisher-role">失物发布者</div>
          </div>
        </div>

        <el-divider />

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
          <el-button
            v-if="canClaim"
            type="primary"
            size="large"
            class="claim-btn"
            @click="openClaim"
          >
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
  margin-bottom: 10px;
}

.mr-1 {
  margin-right: 5px;
}

.loading-card {
  padding: 30px;
}

.detail-layout {
  display: grid;
  grid-template-columns: 1fr 330px;
  gap: 20px;
  align-items: start;
}

.main-card {
  padding: 28px 30px 32px;
}

.title-block {
  margin-bottom: 24px;
}

.tags {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.category-chip {
  font-size: 12px;
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
  padding: 2px 10px;
  border-radius: 999px;
  font-weight: 500;
}

.title-block h1 {
  font-size: 26px;
  font-weight: 800;
  line-height: 1.35;
}

.block {
  margin-top: 22px;
}

.block h3 {
  font-size: 15px;
  font-weight: 700;
  margin-bottom: 10px;
  color: var(--lf-text);
}

.desc-text {
  color: #344054;
  font-size: 14.5px;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
  background: #f8faff;
  border: 1px solid #edf1fa;
  border-radius: 12px;
  padding: 14px 16px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.info-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  background: #fafbfe;
  border: 1px solid #eef1f8;
  border-radius: 12px;
  padding: 10px 14px;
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
  background: linear-gradient(135deg, #4a6cf7, #7c9cff);
  color: #fff;
  font-weight: 700;
  font-size: 18px;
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
}

.claim-hint {
  font-size: 13.5px;
  color: var(--lf-text-secondary);
  line-height: 1.7;
  margin-bottom: 14px;
}

.claim-btn {
  width: 100%;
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

  .main-card {
    padding: 22px 18px 26px;
  }
}
</style>
