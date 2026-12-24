<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { listMyClaims, listReceivedClaims, handleClaim } from '../api/claims'
import { changeLostItemStatus, deleteLostItem, getLostItem, listMyLostItems } from '../api/lostItems'
import { openConversation } from '../api/messages'
import { changeSeekPostStatus, deleteSeekPost, listMySeekPosts, rematchSeekPost } from '../api/seekPosts'
import type { ClaimView, LostItemView, SeekPostView } from '../api/types'
import CelebrationStamp from '../components/CelebrationStamp.vue'
import EmptyState from '../components/EmptyState.vue'
import { useAuthStore } from '../stores/auth'
import { useNotificationStore } from '../stores/notification'
import { claimStatus, formatDateTime, lostStatus, seekStatus } from '../utils/format'

type TabName = 'items' | 'seeks' | 'claims' | 'received'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const notification = useNotificationStore()

const validTabs: TabName[] = ['items', 'seeks', 'claims', 'received']
function initialTab(): TabName {
  const tab = route.query.tab
  return typeof tab === 'string' && (validTabs as string[]).includes(tab) ? (tab as TabName) : 'items'
}

const activeTab = ref<TabName>(initialTab())
const pageSize = 8
const celebrateVisible = ref(false)
const celebrateTitle = ref('')

async function openChatWith(targetUserId: number) {
  try {
    const conv = await openConversation(targetUserId)
    router.push(`/messages/${conv.id}`)
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

async function chatWithPublisher(row: ClaimView) {
  try {
    const item = await getLostItem(row.lostItemId)
    await openChatWith(item.publisherId)
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

// ---------- 编辑资料 ----------

const profileVisible = ref(false)
const profileSaving = ref(false)
const profileFormRef = ref<FormInstance>()
const profileForm = reactive({ nickname: '', phone: '' })
const profileRules: FormRules = {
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
}

function openProfileEdit() {
  profileForm.nickname = auth.user?.nickname ?? ''
  profileForm.phone = auth.user?.phone ?? ''
  profileVisible.value = true
}

async function saveProfile() {
  if (profileFormRef.value) {
    const valid = await profileFormRef.value.validate().catch(() => false)
    if (!valid) {
      return
    }
  }
  profileSaving.value = true
  try {
    await auth.updateProfile({ nickname: profileForm.nickname.trim(), phone: profileForm.phone.trim() })
    ElMessage.success('资料已更新')
    profileVisible.value = false
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    profileSaving.value = false
  }
}

const itemState = reactive({ list: [] as LostItemView[], total: 0, page: 1, loading: false })
const seekState = reactive({ list: [] as SeekPostView[], total: 0, page: 1, loading: false })
const claimState = reactive({ list: [] as ClaimView[], total: 0, page: 1, loading: false })
const receivedState = reactive({ list: [] as ClaimView[], total: 0, page: 1, loading: false })
const loaded = reactive<Record<TabName, boolean>>({ items: false, seeks: false, claims: false, received: false })

async function loadItems() {
  itemState.loading = true
  try {
    const res = await listMyLostItems({ page: itemState.page, size: pageSize })
    itemState.list = res.list
    itemState.total = res.total
    loaded.items = true
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    itemState.loading = false
  }
}

async function loadSeeks() {
  seekState.loading = true
  try {
    const res = await listMySeekPosts({ page: seekState.page, size: pageSize })
    seekState.list = res.list
    seekState.total = res.total
    loaded.seeks = true
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    seekState.loading = false
  }
}

async function loadClaims() {
  claimState.loading = true
  try {
    const res = await listMyClaims({ page: claimState.page, size: pageSize })
    claimState.list = res.list
    claimState.total = res.total
    loaded.claims = true
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    claimState.loading = false
  }
}

async function loadReceived() {
  receivedState.loading = true
  try {
    const res = await listReceivedClaims({ page: receivedState.page, size: pageSize })
    receivedState.list = res.list
    receivedState.total = res.total
    loaded.received = true
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    receivedState.loading = false
  }
}

function loadTab(tab: TabName) {
  if (tab === 'items') {
    return loadItems()
  }
  if (tab === 'seeks') {
    return loadSeeks()
  }
  if (tab === 'claims') {
    return loadClaims()
  }
  return loadReceived()
}

watch(activeTab, (tab) => {
  router.replace({ query: { tab } })
  if (!loaded[tab]) {
    loadTab(tab)
  }
})

// ---------- 我的失物 ----------

function changeItemPage(page: number) {
  itemState.page = page
  loadItems()
}

async function toggleItemStatus(item: LostItemView) {
  const offShelf = item.status !== 'CLOSED'
  if (offShelf) {
    try {
      await ElMessageBox.confirm('下架后该失物不再展示在失物招领列表中，确定下架吗？', '下架失物', {
        type: 'warning',
        confirmButtonText: '确定下架',
        cancelButtonText: '取消',
      })
    } catch {
      return
    }
  }
  try {
    await changeLostItemStatus(item.id, offShelf ? 'CLOSED' : 'OPEN')
    ElMessage.success(offShelf ? '已下架' : '已重新上架')
    await loadItems()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

async function removeItem(item: LostItemView) {
  try {
    await ElMessageBox.confirm('删除后不可恢复，确定删除该失物吗？', '删除失物', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await deleteLostItem(item.id)
    ElMessage.success('失物已删除')
    if (itemState.list.length === 1 && itemState.page > 1) {
      itemState.page -= 1
    }
    await loadItems()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

// ---------- 我的寻物 ----------

function changeSeekPage(page: number) {
  seekState.page = page
  loadSeeks()
}

async function rematchSeek(post: SeekPostView) {
  try {
    await rematchSeekPost(post.id)
    ElMessage.success('已重新加入匹配队列，结果稍后可在详情页查看')
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

async function toggleSeekStatus(post: SeekPostView) {
  const target = post.status === 'SEARCHING' ? 'CLOSED' : 'SEARCHING'
  try {
    await ElMessageBox.confirm(
      target === 'CLOSED' ? '关闭后该寻物启事不再参与匹配，确定关闭吗？' : '重新开启后该启事会恢复寻找状态并重新参与匹配，确定开启吗？',
      target === 'CLOSED' ? '关闭启事' : '重新开启',
      { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await changeSeekPostStatus(post.id, target)
    ElMessage.success(target === 'CLOSED' ? '已关闭启事' : '已重新开启寻找')
    await loadSeeks()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

async function removeSeek(post: SeekPostView) {
  try {
    await ElMessageBox.confirm('删除后不可恢复，匹配记录也会一并清理，确定删除吗？', '删除启事', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await deleteSeekPost(post.id)
    ElMessage.success('寻物启事已删除')
    if (seekState.list.length === 1 && seekState.page > 1) {
      seekState.page -= 1
    }
    await loadSeeks()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

// ---------- 认领申请 ----------

function changeClaimPage(page: number) {
  claimState.page = page
  loadClaims()
}

function changeReceivedPage(page: number) {
  receivedState.page = page
  loadReceived()
}

async function reviewClaim(claim: ClaimView, approve: boolean) {
  const actionText = approve ? '通过' : '拒绝'
  try {
    await ElMessageBox.confirm(
      approve
        ? '通过后该失物将标记为已认领并通知申请人，同一失物的其他待审核申请会被自动拒绝，确定通过吗？'
        : '确定拒绝该认领申请吗？申请人会收到通知',
      `${actionText}认领申请`,
      {
        type: approve ? 'success' : 'warning',
        confirmButtonText: `确定${actionText}`,
        cancelButtonText: '取消',
      },
    )
  } catch {
    return
  }
  try {
    await handleClaim(claim.id, approve ? 'APPROVED' : 'REJECTED')
    ElMessage.success(`已${actionText}该认领申请`)
    if (approve) {
      celebrateTitle.value = claim.lostItemTitle
      celebrateVisible.value = true
    }
    await loadReceived()
    notification.refreshUnread()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

onMounted(() => {
  loadTab(activeTab.value)
})
</script>

<template>
  <div class="page-container fade-up">
    <div class="page-heading">
      <div>
        <span class="kicker mono">[ 我的小火龙档案 · MY LITTLE DRAGON ]</span>
        <h2>个人中心</h2>
        <p>管理你发布的失物、寻物启事和认领申请</p>
      </div>
    </div>

    <div class="panel profile-card">
      <el-avatar :size="56" class="avatar">{{ auth.avatarText }}</el-avatar>
      <div class="profile-main">
        <div class="profile-name">
          {{ auth.displayName }}
          <el-tag v-if="auth.isAdmin" size="small" type="danger" effect="light" round>管理员</el-tag>
        </div>
        <div class="profile-sub">
          <span>用户名 {{ auth.user?.username }}</span>
          <span v-if="auth.user?.phone">手机号 {{ auth.user.phone }}</span>
          <span>注册于 {{ formatDateTime(auth.user?.createdAt) }}</span>
        </div>
      </div>
      <div class="profile-actions">
        <el-button round @click="openProfileEdit">
          <el-icon class="mr-1"><Edit /></el-icon>编辑资料
        </el-button>
        <el-button round @click="router.push('/lost-items/new')">
          <el-icon class="mr-1"><Plus /></el-icon>登记失物
        </el-button>
        <el-button round type="primary" @click="router.push('/seek-posts/new')">
          <el-icon class="mr-1"><Promotion /></el-icon>发布寻物
        </el-button>
      </div>
    </div>

    <div class="panel tabs-panel">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="我的失物" name="items">
          <div v-loading="itemState.loading" class="tab-body">
            <el-table v-if="itemState.list.length > 0" :data="itemState.list">
              <el-table-column label="物品" min-width="200">
                <template #default="{ row }">
                  <div class="cell-title">{{ row.title }}</div>
                  <div class="cell-sub">{{ row.categoryName || '未分类' }} · {{ row.location || '地点未填写' }}</div>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="96">
                <template #default="{ row }">
                  <el-tag :type="lostStatus(row.status).type" size="small" round effect="light">
                    {{ lostStatus(row.status).label }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="拾取时间" width="150">
                <template #default="{ row }">{{ formatDateTime(row.foundTime) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="220" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" @click="router.push(`/lost-items/${row.id}`)">查看</el-button>
                  <el-button link type="primary" @click="router.push(`/lost-items/${row.id}/edit`)">编辑</el-button>
                  <el-button link type="primary" @click="toggleItemStatus(row)">
                    {{ row.status === 'CLOSED' ? '上架' : '下架' }}
                  </el-button>
                  <el-button link type="danger" @click="removeItem(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <EmptyState
              v-else-if="!itemState.loading"
              text="还没有发布过失物"
              sub="捡到东西时，记得来招领处登记一下"
              pose="box"
              :size="112"
            >
              <el-button type="primary" @click="router.push('/lost-items/new')">去登记失物</el-button>
            </EmptyState>
            <div v-if="itemState.total > pageSize" class="pagination-wrap">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="itemState.total"
                :page-size="pageSize"
                :current-page="itemState.page"
                @current-change="changeItemPage"
              />
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="我的寻物" name="seeks">
          <div v-loading="seekState.loading" class="tab-body">
            <el-table v-if="seekState.list.length > 0" :data="seekState.list">
              <el-table-column label="寻物启事" min-width="220">
                <template #default="{ row }">
                  <div class="cell-title">{{ row.title }}</div>
                  <div class="cell-sub ellipsis-1">{{ row.description }}</div>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="96">
                <template #default="{ row }">
                  <el-tag :type="seekStatus(row.status).type" size="small" round effect="light">
                    {{ seekStatus(row.status).label }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="丢失时间" width="150">
                <template #default="{ row }">{{ formatDateTime(row.lostTime) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="260" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" @click="router.push(`/seek-posts/${row.id}`)">查看</el-button>
                  <el-button link type="primary" :disabled="row.status !== 'SEARCHING'" @click="rematchSeek(row)">
                    重新匹配
                  </el-button>
                  <el-button link type="primary" @click="toggleSeekStatus(row)">
                    {{ row.status === 'SEARCHING' ? '关闭' : '开启' }}
                  </el-button>
                  <el-button link type="danger" @click="removeSeek(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <EmptyState
              v-else-if="!seekState.loading"
              text="还没有发布过悬赏"
              sub="丢了东西就发一张悬赏，小火龙帮你翻线索"
              pose="search"
              :size="112"
            >
              <el-button type="primary" @click="router.push('/seek-posts/new')">去发布寻物</el-button>
            </EmptyState>
            <div v-if="seekState.total > pageSize" class="pagination-wrap">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="seekState.total"
                :page-size="pageSize"
                :current-page="seekState.page"
                @current-change="changeSeekPage"
              />
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="我的认领" name="claims">
          <div v-loading="claimState.loading" class="tab-body">
            <el-table v-if="claimState.list.length > 0" :data="claimState.list">
              <el-table-column label="认领的失物" min-width="180">
                <template #default="{ row }">
                  <el-button link type="primary" class="link-title" @click="router.push(`/lost-items/${row.lostItemId}`)">
                    {{ row.lostItemTitle }}
                  </el-button>
                </template>
              </el-table-column>
              <el-table-column label="核验说明" min-width="220" show-overflow-tooltip>
                <template #default="{ row }">{{ row.proof }}</template>
              </el-table-column>
              <el-table-column label="状态" width="96">
                <template #default="{ row }">
                  <el-tag :type="claimStatus(row.status).type" size="small" round effect="light">
                    {{ claimStatus(row.status).label }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="申请时间" width="150">
                <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
              </el-table-column>
              <el-table-column label="处理时间" width="150">
                <template #default="{ row }">{{ row.handledAt ? formatDateTime(row.handledAt) : '待处理' }}</template>
              </el-table-column>
              <el-table-column label="操作" width="120">
                <template #default="{ row }">
                  <el-button v-if="row.status === 'APPROVED'" link type="primary" @click="chatWithPublisher(row)">
                    私信发布者
                  </el-button>
                  <span v-else class="text-muted">—</span>
                </template>
              </el-table-column>
            </el-table>
            <EmptyState
              v-else-if="!claimState.loading"
              text="还没有提交过认领申请"
              sub="在招领处看到自己的东西，就可以申请认领"
              pose="sleep"
              :size="112"
            >
              <el-button @click="router.push('/lost-items')">去招领处看看</el-button>
            </EmptyState>
            <div v-if="claimState.total > pageSize" class="pagination-wrap">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="claimState.total"
                :page-size="pageSize"
                :current-page="claimState.page"
                @current-change="changeClaimPage"
              />
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="收到的认领" name="received">
          <div v-loading="receivedState.loading" class="tab-body">
            <el-table v-if="receivedState.list.length > 0" :data="receivedState.list">
              <el-table-column label="失物" min-width="160">
                <template #default="{ row }">
                  <el-button link type="primary" class="link-title" @click="router.push(`/lost-items/${row.lostItemId}`)">
                    {{ row.lostItemTitle }}
                  </el-button>
                </template>
              </el-table-column>
              <el-table-column label="申请人" width="120">
                <template #default="{ row }">{{ row.applicantName || '匿名用户' }}</template>
              </el-table-column>
              <el-table-column label="核验说明" min-width="220" show-overflow-tooltip>
                <template #default="{ row }">{{ row.proof }}</template>
              </el-table-column>
              <el-table-column label="状态" width="96">
                <template #default="{ row }">
                  <el-tag :type="claimStatus(row.status).type" size="small" round effect="light">
                    {{ claimStatus(row.status).label }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="申请时间" width="150">
                <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="180" fixed="right">
                <template #default="{ row }">
                  <template v-if="row.status === 'PENDING'">
                    <el-button link type="success" @click="reviewClaim(row, true)">通过</el-button>
                    <el-button link type="danger" @click="reviewClaim(row, false)">拒绝</el-button>
                  </template>
                  <el-button
                    v-else-if="row.status === 'APPROVED'"
                    link
                    type="primary"
                    @click="openChatWith(row.applicantId)"
                  >
                    私信申请人
                  </el-button>
                  <span v-else class="text-muted">已处理</span>
                </template>
              </el-table-column>
            </el-table>
            <EmptyState
              v-else-if="!receivedState.loading"
              text="还没有收到认领申请"
              sub="有人认领你登记的失物时，会出现在这里"
              pose="sleep"
              :size="112"
            />
            <div v-if="receivedState.total > pageSize" class="pagination-wrap">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="receivedState.total"
                :page-size="pageSize"
                :current-page="receivedState.page"
                @current-change="changeReceivedPage"
              />
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="profileVisible" width="min(420px, 92vw)" :close-on-click-modal="false">
      <template #header>
        <div class="dialog-head">
          <span class="dialog-kicker mono">[ 值班档案 · PROFILE ]</span>
          <span class="dialog-title serif">编辑资料</span>
        </div>
      </template>
      <el-form
        ref="profileFormRef"
        :model="profileForm"
        :rules="profileRules"
        label-position="top"
        size="large"
        @submit.prevent
      >
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="profileForm.nickname" maxlength="50" placeholder="展示给其他同学的名字" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="profileForm.phone" maxlength="11" placeholder="方便失主联系（选填）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="profileVisible = false">取消</el-button>
        <el-button type="primary" :loading="profileSaving" @click="saveProfile">保存资料</el-button>
      </template>
    </el-dialog>

    <CelebrationStamp v-model="celebrateVisible" :title="celebrateTitle" />
  </div>
</template>

<style scoped>
.mr-1 {
  margin-right: 4px;
}

.dialog-head {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.dialog-kicker {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: var(--lf-amber);
}

.dialog-title {
  font-size: 20px;
  font-weight: 800;
  letter-spacing: 0.02em;
  color: var(--lf-text);
}

.kicker {
  display: block;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: var(--lf-amber);
  margin-bottom: 8px;
}

.profile-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 22px 24px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}

.avatar {
  background: linear-gradient(135deg, #ffb46b, #ff8a3d);
  color: #221607;
  font-weight: 800;
  font-size: 20px;
  flex-shrink: 0;
}

.profile-main {
  flex: 1;
  min-width: 200px;
}

.profile-name {
  font-size: 18px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.profile-sub {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
  font-size: 13px;
  color: var(--lf-text-secondary);
}

.profile-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.tabs-panel {
  padding: 8px 22px 24px;
}

.tab-body {
  min-height: 200px;
}

.cell-title {
  font-weight: 600;
  color: var(--lf-text);
  line-height: 1.5;
}

.cell-sub {
  font-size: 13px;
  color: var(--lf-text-muted);
  line-height: 1.5;
}

.link-title {
  font-weight: 600;
  padding: 0;
  height: auto;
  white-space: normal;
  text-align: left;
}

@media (max-width: 720px) {
  .tabs-panel {
    padding: 6px 10px 18px;
  }

  .profile-actions {
    width: 100%;
  }

  .profile-actions .el-button {
    flex: 1;
  }
}
</style>
