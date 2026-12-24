<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  fetchAdminOverview,
  fetchDeadTasks,
  listAdminClaims,
  listAdminUsers,
  requeueDeadTasks,
  updateUserRole,
} from '../api/admin'
import { handleClaim } from '../api/claims'
import { changeLostItemStatus, deleteLostItem, listLostItems } from '../api/lostItems'
import { changeSeekPostStatus, deleteSeekPost, listSeekPosts } from '../api/seekPosts'
import type { ClaimView, LostItemView, SeekPostView, UserView } from '../api/types'
import EmptyState from '../components/EmptyState.vue'
import { useAuthStore } from '../stores/auth'
import {
  claimStatus,
  formatDateTime,
  LOST_STATUS_OPTIONS,
  lostStatus,
  SEEK_STATUS_OPTIONS,
  seekStatus,
} from '../utils/format'

type TabName = 'overview' | 'lost' | 'seek' | 'claims' | 'users' | 'tasks'
type NtagClass = 'amber' | 'green' | 'hot' | 'mute'

const auth = useAuthStore()
const router = useRouter()

const activeTab = ref<TabName>('overview')
const overview = ref<Record<string, any> | null>(null)
const overviewLoading = ref(false)

function ntagFor(type: string): NtagClass {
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

function trendMax(list: { count: number }[] | undefined) {
  if (!list || list.length === 0) {
    return 1
  }
  return Math.max(1, ...list.map((d) => d.count))
}

function catMax(list: { count: number }[] | undefined) {
  if (!list || list.length === 0) {
    return 1
  }
  return Math.max(1, ...list.map((d) => d.count))
}

async function loadOverview() {
  overviewLoading.value = true
  try {
    overview.value = await fetchAdminOverview()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    overviewLoading.value = false
  }
}

// ---------- 失物管理 ----------
const lostLoading = ref(false)
const lostState = reactive({ list: [] as LostItemView[], total: 0, page: 1, keyword: '', status: '' })

async function loadLost() {
  lostLoading.value = true
  try {
    const res = await listLostItems({
      page: lostState.page,
      size: 8,
      status: lostState.status || undefined,
      keyword: lostState.keyword.trim() || undefined,
    })
    lostState.list = res.list
    lostState.total = res.total
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    lostLoading.value = false
  }
}

function searchLost() {
  lostState.page = 1
  loadLost()
}

async function toggleLost(row: LostItemView) {
  const off = row.status !== 'CLOSED'
  try {
    await ElMessageBox.confirm(
      off ? '下架后不再展示在列表并移出匹配索引，确定下架吗？' : '重新上架后恢复展示并重新参与匹配，确定上架吗？',
      off ? '下架失物' : '重新上架',
      { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await changeLostItemStatus(row.id, off ? 'CLOSED' : 'OPEN')
    ElMessage.success(off ? '已下架' : '已重新上架')
    await loadLost()
    loadOverview()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

async function removeLost(row: LostItemView) {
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
    await deleteLostItem(row.id)
    ElMessage.success('失物已删除')
    await loadLost()
    loadOverview()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

// ---------- 寻物管理 ----------
const seekLoading = ref(false)
const seekState = reactive({ list: [] as SeekPostView[], total: 0, page: 1, keyword: '', status: '' })

async function loadSeek() {
  seekLoading.value = true
  try {
    const res = await listSeekPosts({
      page: seekState.page,
      size: 8,
      status: seekState.status || undefined,
      keyword: seekState.keyword.trim() || undefined,
    })
    seekState.list = res.list
    seekState.total = res.total
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    seekLoading.value = false
  }
}

function searchSeek() {
  seekState.page = 1
  loadSeek()
}

async function toggleSeek(row: SeekPostView) {
  const target = row.status === 'CLOSED' ? 'SEARCHING' : 'CLOSED'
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
    await changeSeekPostStatus(row.id, target)
    ElMessage.success(target === 'CLOSED' ? '已关闭启事' : '已重新开启寻找')
    await loadSeek()
    loadOverview()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

async function removeSeek(row: SeekPostView) {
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
    await deleteSeekPost(row.id)
    ElMessage.success('寻物启事已删除')
    await loadSeek()
    loadOverview()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

// ---------- 认领审核 ----------
const claimLoading = ref(false)
const claimState = reactive({ list: [] as ClaimView[], total: 0, page: 1, status: '' })
const claimTabs = [
  { value: '', label: '全部' },
  { value: 'PENDING', label: '待审核' },
  { value: 'APPROVED', label: '已通过' },
  { value: 'REJECTED', label: '已拒绝' },
]

async function loadClaims() {
  claimLoading.value = true
  try {
    const res = await listAdminClaims({
      page: claimState.page,
      size: 8,
      status: claimState.status || undefined,
    })
    claimState.list = res.list
    claimState.total = res.total
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    claimLoading.value = false
  }
}

function setClaimStatus(status: string) {
  claimState.status = status
  claimState.page = 1
  loadClaims()
}

async function reviewClaim(claim: ClaimView, approve: boolean) {
  const actionText = approve ? '通过' : '拒绝'
  try {
    await ElMessageBox.confirm(
      approve
        ? '通过后该失物将标记为已认领，其他待审核申请自动拒绝并通知相关用户，确定通过吗？'
        : '确定拒绝该认领申请吗？申请人会收到通知',
      `${actionText}认领申请`,
      { type: approve ? 'success' : 'warning', confirmButtonText: `确定${actionText}`, cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await handleClaim(claim.id, approve ? 'APPROVED' : 'REJECTED')
    ElMessage.success(`已${actionText}该认领申请`)
    await loadClaims()
    loadOverview()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

// ---------- 用户管理 ----------
const userLoading = ref(false)
const userState = reactive({ list: [] as UserView[], total: 0, page: 1, keyword: '' })

async function loadUsers() {
  userLoading.value = true
  try {
    const res = await listAdminUsers({
      page: userState.page,
      size: 8,
      keyword: userState.keyword.trim() || undefined,
    })
    userState.list = res.list
    userState.total = res.total
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    userLoading.value = false
  }
}

function searchUsers() {
  userState.page = 1
  loadUsers()
}

async function toggleRole(row: UserView) {
  const target = row.role === 'ADMIN' ? 'USER' : 'ADMIN'
  try {
    await ElMessageBox.confirm(
      target === 'ADMIN' ? `确定将 ${row.nickname || row.username} 设为管理员吗？` : `确定将 ${row.nickname || row.username} 设为普通用户吗？`,
      '修改角色',
      { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await updateUserRole(row.id, target)
    ElMessage.success('角色已更新')
    await loadUsers()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

// ---------- 任务队列 ----------
const deadState = reactive({ count: 0, items: [] as string[], loading: false })

async function loadDead() {
  deadState.loading = true
  try {
    const res = await fetchDeadTasks(30)
    deadState.count = res.count
    deadState.items = res.items
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    deadState.loading = false
  }
}

async function requeueDead() {
  try {
    await ElMessageBox.confirm('将死信任务重置重试次数后重新放入匹配队列，确定重新入队吗？', '重新入队', {
      type: 'info',
      confirmButtonText: '确定',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    const n = await requeueDeadTasks()
    ElMessage.success(`已将 ${n} 条任务重新入队`)
    await loadDead()
    loadOverview()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

function loadTab(tab: TabName) {
  if (tab === 'overview') {
    loadOverview()
  } else if (tab === 'lost') {
    loadLost()
  } else if (tab === 'seek') {
    loadSeek()
  } else if (tab === 'claims') {
    loadClaims()
  } else if (tab === 'users') {
    loadUsers()
  } else if (tab === 'tasks') {
    loadDead()
  }
}

function refreshCurrent() {
  loadTab(activeTab.value)
}

function changeLostPage(p: number) {
  lostState.page = p
  loadLost()
}

function changeSeekPage(p: number) {
  seekState.page = p
  loadSeek()
}

function changeClaimsPage(p: number) {
  claimState.page = p
  loadClaims()
}

function changeUsersPage(p: number) {
  userState.page = p
  loadUsers()
}

watch(activeTab, (tab) => {
  loadTab(tab)
})

onMounted(() => {
  if (auth.isAdmin) {
    loadOverview()
  }
})
</script>

<template>
  <div class="page-container fade-up admin-page">
    <template v-if="!auth.isAdmin">
      <div class="panel no-auth">
        <EmptyState text="这里只有管理员能进来" sub="当前账号不是管理员，如需演示管理后台请使用管理员账号登录" pose="oops" :size="140">
          <el-button type="primary" @click="router.push('/')">返回首页</el-button>
        </EmptyState>
      </div>
    </template>

    <template v-else>
      <div class="page-heading">
        <div>
          <span class="kicker mono">[ 管理后台 · ADMIN CONSOLE ]</span>
          <h2>小火龙控制台</h2>
          <p>查看数据统计，管理失物、寻物、认领申请、用户与异步任务队列</p>
        </div>
        <el-button :loading="overviewLoading" @click="refreshCurrent">
          <el-icon class="mr-1"><Refresh /></el-icon>刷新数据
        </el-button>
      </div>

      <div class="panel admin-panel">
        <el-tabs v-model="activeTab">
          <!-- 数据统计 -->
          <el-tab-pane label="数据统计" name="overview">
            <div v-loading="overviewLoading" class="tab-body">
              <template v-if="overview">
                <div class="ov-cards">
                  <div class="ov-card"><div class="ov-num mono">{{ overview.users }}</div><div class="ov-label">注册用户</div></div>
                  <div class="ov-card"><div class="ov-num mono">{{ overview.lostItems }}</div><div class="ov-label">登记失物</div></div>
                  <div class="ov-card"><div class="ov-num mono">{{ overview.seekPosts }}</div><div class="ov-label">寻物启事</div></div>
                  <div class="ov-card"><div class="ov-num mono">{{ overview.claims }}</div><div class="ov-label">认领申请</div></div>
                  <div class="ov-card"><div class="ov-num mono">{{ overview.matches }}</div><div class="ov-label">匹配记录</div></div>
                  <div class="ov-card"><div class="ov-num mono">{{ overview.notifications }}</div><div class="ov-label">站内通知</div></div>
                  <div class="ov-card"><div class="ov-num mono">{{ overview.foundRate }}%</div><div class="ov-label">找回率</div></div>
                  <div class="ov-card"><div class="ov-num mono">{{ overview.avgMatchScore }}</div><div class="ov-label">平均匹配分</div></div>
                  <div class="ov-card"><div class="ov-num mono">{{ overview.highMatchCount }}</div><div class="ov-label">高匹配线索（60 分以上）</div></div>
                  <div class="ov-card"><div class="ov-num mono">{{ overview.feedbackUsefulRate ?? 0 }}%</div><div class="ov-label">线索反馈有用率（{{ overview.feedbackUseful ?? 0 }}/{{ overview.feedbackTotal ?? 0 }}）</div></div>
                </div>

                <div class="ov-grid">
                  <div class="ov-panel">
                    <h4 class="serif">失物状态分布</h4>
                    <div class="status-rows">
                      <div v-for="(count, key) in overview.lostStatus" :key="key" class="status-row">
                        <span class="ntag" :class="ntagFor(lostStatus(String(key)).type)">{{ lostStatus(String(key)).label }}</span>
                        <span class="mono status-count">{{ count }}</span>
                      </div>
                    </div>
                  </div>
                  <div class="ov-panel">
                    <h4 class="serif">寻物状态分布</h4>
                    <div class="status-rows">
                      <div v-for="(count, key) in overview.seekStatus" :key="key" class="status-row">
                        <span class="ntag" :class="ntagFor(seekStatus(String(key)).type)">{{ seekStatus(String(key)).label }}</span>
                        <span class="mono status-count">{{ count }}</span>
                      </div>
                    </div>
                  </div>
                  <div class="ov-panel">
                    <h4 class="serif">认领申请状态</h4>
                    <div class="status-rows">
                      <div v-for="(count, key) in overview.claimStatus" :key="key" class="status-row">
                        <span class="ntag" :class="ntagFor(claimStatus(String(key)).type)">{{ claimStatus(String(key)).label }}</span>
                        <span class="mono status-count">{{ count }}</span>
                      </div>
                    </div>
                  </div>
                  <div class="ov-panel">
                    <h4 class="serif">失物类别分布</h4>
                    <div v-if="overview.categoryDist && overview.categoryDist.length" class="cat-bars">
                      <div v-for="cat in overview.categoryDist" :key="cat.name" class="cat-bar-row">
                        <span class="cat-bar-name">{{ cat.name }}</span>
                        <div class="cat-bar-track">
                          <div class="cat-bar-fill" :style="{ width: `${Math.max(6, (cat.count / catMax(overview.categoryDist)) * 100)}%` }"></div>
                        </div>
                        <span class="mono cat-bar-count">{{ cat.count }}</span>
                      </div>
                    </div>
                    <p v-else class="muted-line">暂无失物数据</p>
                  </div>
                </div>

                <div class="ov-grid two">
                  <div class="ov-panel">
                    <h4 class="serif">近 7 日新增失物</h4>
                    <div class="trend">
                      <div v-for="d in overview.lostTrend" :key="d.date" class="trend-col">
                        <span class="trend-val mono">{{ d.count }}</span>
                        <div class="trend-bar" :style="{ height: `${Math.max(8, (d.count / trendMax(overview.lostTrend)) * 100)}%` }"></div>
                        <span class="trend-date mono">{{ d.date }}</span>
                      </div>
                    </div>
                  </div>
                  <div class="ov-panel">
                    <h4 class="serif">近 7 日新增寻物</h4>
                    <div class="trend">
                      <div v-for="d in overview.seekTrend" :key="d.date" class="trend-col">
                        <span class="trend-val mono">{{ d.count }}</span>
                        <div class="trend-bar cool" :style="{ height: `${Math.max(8, (d.count / trendMax(overview.seekTrend)) * 100)}%` }"></div>
                        <span class="trend-date mono">{{ d.date }}</span>
                      </div>
                    </div>
                  </div>
                </div>
              </template>
            </div>
          </el-tab-pane>

          <!-- 失物管理 -->
          <el-tab-pane label="失物管理" name="lost">
            <div class="tab-toolbar">
              <el-input v-model="lostState.keyword" placeholder="搜索名称、描述或地点" clearable @keyup.enter="searchLost" @clear="searchLost">
                <template #prefix><el-icon><Search /></el-icon></template>
              </el-input>
              <el-select v-model="lostState.status" placeholder="全部状态" @change="searchLost">
                <el-option label="全部状态" value="" />
                <el-option v-for="opt in LOST_STATUS_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
              <el-button type="primary" @click="searchLost">搜索</el-button>
            </div>
            <div v-loading="lostLoading" class="tab-body">
              <el-table v-if="lostState.list.length" :data="lostState.list">
                <el-table-column label="物品" min-width="200">
                  <template #default="{ row }">
                    <div class="cell-title">{{ row.title }}</div>
                    <div class="cell-sub">{{ row.categoryName || '未分类' }} · {{ row.location || '地点未填' }}</div>
                  </template>
                </el-table-column>
                <el-table-column label="发布者" width="110">
                  <template #default="{ row }">{{ row.publisherName || '匿名' }}</template>
                </el-table-column>
                <el-table-column label="状态" width="92">
                  <template #default="{ row }">
                    <span class="ntag" :class="ntagFor(lostStatus(row.status).type)">{{ lostStatus(row.status).label }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="发布时间" width="150">
                  <template #default="{ row }"><span class="mono">{{ formatDateTime(row.createdAt) }}</span></template>
                </el-table-column>
                <el-table-column label="操作" width="190" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="router.push(`/lost-items/${row.id}`)">查看</el-button>
                    <el-button link type="primary" @click="toggleLost(row)">{{ row.status === 'CLOSED' ? '上架' : '下架' }}</el-button>
                    <el-button link type="danger" @click="removeLost(row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
              <EmptyState v-else-if="!lostLoading" text="没有找到符合条件的失物" pose="search" :size="110" />
              <div v-if="lostState.total > 8" class="pagination-wrap">
                <el-pagination background layout="prev, pager, next" :total="lostState.total" :page-size="8" :current-page="lostState.page" @current-change="changeLostPage" />
              </div>
            </div>
          </el-tab-pane>

          <!-- 寻物管理 -->
          <el-tab-pane label="寻物管理" name="seek">
            <div class="tab-toolbar">
              <el-input v-model="seekState.keyword" placeholder="搜索标题、描述或地点" clearable @keyup.enter="searchSeek" @clear="searchSeek">
                <template #prefix><el-icon><Search /></el-icon></template>
              </el-input>
              <el-select v-model="seekState.status" placeholder="全部状态" @change="searchSeek">
                <el-option label="全部状态" value="" />
                <el-option v-for="opt in SEEK_STATUS_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
              <el-button type="primary" @click="searchSeek">搜索</el-button>
            </div>
            <div v-loading="seekLoading" class="tab-body">
              <el-table v-if="seekState.list.length" :data="seekState.list">
                <el-table-column label="寻物启事" min-width="220">
                  <template #default="{ row }">
                    <div class="cell-title">{{ row.title }}</div>
                    <div class="cell-sub ellipsis-1">{{ row.description }}</div>
                  </template>
                </el-table-column>
                <el-table-column label="发布者" width="100">
                  <template #default="{ row }">{{ row.userName || '匿名' }}</template>
                </el-table-column>
                <el-table-column label="状态" width="92">
                  <template #default="{ row }">
                    <span class="ntag" :class="ntagFor(seekStatus(row.status).type)">{{ seekStatus(row.status).label }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="发布时间" width="150">
                  <template #default="{ row }"><span class="mono">{{ formatDateTime(row.createdAt) }}</span></template>
                </el-table-column>
                <el-table-column label="操作" width="190" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="router.push(`/seek-posts/${row.id}`)">查看</el-button>
                    <el-button link type="primary" @click="toggleSeek(row)">{{ row.status === 'CLOSED' ? '开启' : '关闭' }}</el-button>
                    <el-button link type="danger" @click="removeSeek(row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
              <EmptyState v-else-if="!seekLoading" text="没有找到符合条件的寻物启事" pose="search" :size="110" />
              <div v-if="seekState.total > 8" class="pagination-wrap">
                <el-pagination background layout="prev, pager, next" :total="seekState.total" :page-size="8" :current-page="seekState.page" @current-change="changeSeekPage" />
              </div>
            </div>
          </el-tab-pane>

          <!-- 认领审核 -->
          <el-tab-pane label="认领审核" name="claims">
            <div class="tab-toolbar">
              <div class="pill-tabs">
                <button v-for="tab in claimTabs" :key="tab.value" type="button" :class="{ active: claimState.status === tab.value }" @click="setClaimStatus(tab.value)">
                  {{ tab.label }}
                </button>
              </div>
            </div>
            <div v-loading="claimLoading" class="tab-body">
              <el-table v-if="claimState.list.length" :data="claimState.list">
                <el-table-column label="失物" min-width="160">
                  <template #default="{ row }">
                    <el-button link type="primary" class="link-title" @click="router.push(`/lost-items/${row.lostItemId}`)">{{ row.lostItemTitle }}</el-button>
                  </template>
                </el-table-column>
                <el-table-column label="申请人" width="110">
                  <template #default="{ row }">{{ row.applicantName || '匿名' }}</template>
                </el-table-column>
                <el-table-column label="核验说明" min-width="200" show-overflow-tooltip>
                  <template #default="{ row }">{{ row.proof }}</template>
                </el-table-column>
                <el-table-column label="状态" width="92">
                  <template #default="{ row }">
                    <span class="ntag" :class="ntagFor(claimStatus(row.status).type)">{{ claimStatus(row.status).label }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="申请时间" width="150">
                  <template #default="{ row }"><span class="mono">{{ formatDateTime(row.createdAt) }}</span></template>
                </el-table-column>
                <el-table-column label="操作" width="130" fixed="right">
                  <template #default="{ row }">
                    <template v-if="row.status === 'PENDING'">
                      <el-button link type="success" @click="reviewClaim(row, true)">通过</el-button>
                      <el-button link type="danger" @click="reviewClaim(row, false)">拒绝</el-button>
                    </template>
                    <span v-else class="text-muted">已处理</span>
                  </template>
                </el-table-column>
              </el-table>
              <EmptyState v-else-if="!claimLoading" text="没有符合条件的认领申请" pose="sleep" :size="110" />
              <div v-if="claimState.total > 8" class="pagination-wrap">
                <el-pagination background layout="prev, pager, next" :total="claimState.total" :page-size="8" :current-page="claimState.page" @current-change="changeClaimsPage" />
              </div>
            </div>
          </el-tab-pane>

          <!-- 用户管理 -->
          <el-tab-pane label="用户管理" name="users">
            <div class="tab-toolbar">
              <el-input v-model="userState.keyword" placeholder="搜索用户名或昵称" clearable @keyup.enter="searchUsers" @clear="searchUsers">
                <template #prefix><el-icon><Search /></el-icon></template>
              </el-input>
              <el-button type="primary" @click="searchUsers">搜索</el-button>
            </div>
            <div v-loading="userLoading" class="tab-body">
              <el-table v-if="userState.list.length" :data="userState.list">
                <el-table-column label="ID" width="70">
                  <template #default="{ row }"><span class="mono">{{ row.id }}</span></template>
                </el-table-column>
                <el-table-column label="用户名" min-width="140">
                  <template #default="{ row }"><span class="mono">{{ row.username }}</span></template>
                </el-table-column>
                <el-table-column label="昵称" min-width="120">
                  <template #default="{ row }">{{ row.nickname || '未设置' }}</template>
                </el-table-column>
                <el-table-column label="手机号" width="130">
                  <template #default="{ row }"><span class="mono">{{ row.phone || '-' }}</span></template>
                </el-table-column>
                <el-table-column label="角色" width="90">
                  <template #default="{ row }">
                    <span class="ntag" :class="row.role === 'ADMIN' ? 'amber' : 'mute'">{{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="注册时间" width="150">
                  <template #default="{ row }"><span class="mono">{{ formatDateTime(row.createdAt) }}</span></template>
                </el-table-column>
                <el-table-column label="操作" width="130" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" :disabled="auth.user?.id === row.id" @click="toggleRole(row)">
                      {{ row.role === 'ADMIN' ? '设为普通用户' : '设为管理员' }}
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
              <EmptyState v-else-if="!userLoading" text="没有找到用户" pose="search" :size="110" />
              <div v-if="userState.total > 8" class="pagination-wrap">
                <el-pagination background layout="prev, pager, next" :total="userState.total" :page-size="8" :current-page="userState.page" @current-change="changeUsersPage" />
              </div>
            </div>
          </el-tab-pane>

          <!-- 任务队列 -->
          <el-tab-pane label="任务队列" name="tasks">
            <div v-loading="deadState.loading" class="tab-body">
              <div class="dead-head">
                <div>
                  <div class="dead-title serif">匹配任务死信队列</div>
                  <div class="dead-sub mono">任务重试 2 次仍失败时会进入死信队列，可在此查看并重新入队。当前共 {{ deadState.count }} 条</div>
                </div>
                <div class="dead-actions">
                  <el-button @click="loadDead"><el-icon class="mr-1"><Refresh /></el-icon>刷新</el-button>
                  <el-button type="primary" :disabled="deadState.count === 0" @click="requeueDead">全部重新入队</el-button>
                </div>
              </div>
              <div v-if="deadState.items.length" class="dead-list">
                <div v-for="(task, i) in deadState.items" :key="i" class="dead-row mono">
                  <span class="dead-idx">{{ i + 1 }}</span>{{ task }}
                </div>
              </div>
              <EmptyState v-else text="死信队列是空的" sub="目前没有处理失败的匹配任务" pose="happy" :size="110" />
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </template>
  </div>
</template>

<style scoped>
.kicker {
  display: block;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: var(--lf-amber);
  margin-bottom: 8px;
}

.mr-1 {
  margin-right: 4px;
}

.no-auth {
  padding: 20px 0;
}

.admin-panel {
  padding: 8px 22px 24px;
}

.tab-body {
  min-height: 220px;
}

.tab-toolbar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  align-items: center;
  margin-bottom: 14px;
}

.tab-toolbar .el-input {
  width: 260px;
}

.tab-toolbar .el-select {
  width: 140px;
}

.cell-title {
  font-weight: 600;
  color: var(--lf-text);
  line-height: 1.5;
}

.cell-sub {
  font-size: 12.5px;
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

.muted-line {
  color: var(--lf-text-muted);
  font-size: 13px;
}

/* 概览卡片 */
.ov-cards {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.ov-card {
  padding: 14px 16px;
  border-radius: 14px;
  background: #1e120f;
  border: 1px solid var(--lf-border-soft);
}

.ov-num {
  font-size: 24px;
  font-weight: 800;
  color: var(--lf-amber-strong);
  line-height: 1.2;
}

.ov-label {
  margin-top: 3px;
  font-size: 12.5px;
  color: var(--lf-text-muted);
}

.ov-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}

.ov-panel {
  padding: 16px 18px;
  border-radius: 14px;
  background: #1e120f;
  border: 1px solid var(--lf-border-soft);
}

.ov-panel h4 {
  font-size: 14.5px;
  font-weight: 800;
  letter-spacing: 0.02em;
  margin-bottom: 12px;
  color: var(--lf-text);
}

.status-rows {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.status-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.status-count {
  font-size: 15px;
  font-weight: 700;
  color: var(--lf-text);
}

.cat-bars {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.cat-bar-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
}

.cat-bar-name {
  width: 68px;
  flex-shrink: 0;
  color: var(--lf-text-secondary);
  white-space: nowrap;
}

.cat-bar-track {
  flex: 1;
  height: 10px;
  border-radius: 999px;
  background: #2a1814;
  overflow: hidden;
}

.cat-bar-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #ff8a3d, #ffb46b);
}

.cat-bar-count {
  width: 24px;
  text-align: right;
  color: var(--lf-text);
  font-weight: 700;
}

.trend {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  height: 150px;
  padding-top: 10px;
}

.trend-col {
  flex: 1;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
  gap: 4px;
  min-width: 0;
}

.trend-val {
  font-size: 12px;
  color: var(--lf-text-secondary);
}

.trend-bar {
  width: 55%;
  max-width: 26px;
  border-radius: 6px 6px 3px 3px;
  background: linear-gradient(180deg, #ffb46b, #ff8a3d);
}

.trend-bar.cool {
  background: linear-gradient(180deg, #ffd166, #ff8a3d);
}

.trend-date {
  font-size: 11px;
  color: var(--lf-text-muted);
  white-space: nowrap;
}

/* 死信队列 */
.dead-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.dead-title {
  font-size: 16px;
  font-weight: 800;
  color: var(--lf-text);
  margin-bottom: 4px;
}

.dead-sub {
  font-size: 12px;
  color: var(--lf-text-muted);
}

.dead-actions {
  display: flex;
  gap: 8px;
}

.dead-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.dead-row {
  padding: 10px 14px;
  border-radius: 10px;
  background: #1e120f;
  border: 1px solid var(--lf-border-soft);
  font-size: 13px;
  color: #f0e0d3;
  display: flex;
  gap: 10px;
  align-items: center;
}

.dead-idx {
  color: var(--lf-amber);
  font-weight: 700;
  width: 22px;
  flex-shrink: 0;
}

@media (max-width: 900px) {
  .ov-cards {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .ov-grid {
    grid-template-columns: 1fr;
  }

  .admin-panel {
    padding: 6px 10px 18px;
  }

  .tab-toolbar .el-input {
    width: 100%;
  }
}
</style>
