<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listCategories } from '../api/categories'
import { listLostItems } from '../api/lostItems'
import { listSeekPosts } from '../api/seekPosts'
import { searchSemantic } from '../api/search'
import type { CategoryView, LostItemView, SearchHit, SeekPostView } from '../api/types'
import EmptyState from '../components/EmptyState.vue'
import LostItemCard from '../components/LostItemCard.vue'
import {
  formatDateTime,
  LOST_STATUS_OPTIONS,
  lostStatus,
  SEEK_STATUS_OPTIONS,
  seekStatus,
} from '../utils/format'

const route = useRoute()
const router = useRouter()

const type = ref<'lost' | 'seek'>(route.query.type === 'seek' ? 'seek' : 'lost')
const keyword = ref(typeof route.query.keyword === 'string' ? route.query.keyword : '')
const categoryId = ref<number | null>(
  typeof route.query.categoryId === 'string' && route.query.categoryId !== ''
    ? Number(route.query.categoryId)
    : null,
)
const status = ref(typeof route.query.status === 'string' ? route.query.status : '')
const page = ref(1)
const pageSize = 12

const categories = ref<CategoryView[]>([])
const loading = ref(false)
const total = ref(0)
const fallback = ref(false)
const lostHits = ref<SearchHit<LostItemView>[]>([])
const seekHits = ref<SearchHit<SeekPostView>[]>([])
const lostList = ref<LostItemView[]>([])
const seekList = ref<SeekPostView[]>([])
const loadedOnce = ref(false)

const isSemantic = computed(() => keyword.value.trim().length > 0)
const statusTabs = computed(() => [
  { value: '', label: '全部' },
  ...(type.value === 'lost' ? LOST_STATUS_OPTIONS : SEEK_STATUS_OPTIONS),
])
const hasFilter = computed(
  () => Boolean(keyword.value.trim() || status.value || (type.value === 'lost' && typeof categoryId.value === 'number')),
)

const seekRows = computed(() => {
  if (isSemantic.value) {
    return seekHits.value.map((hit) => ({ post: hit.item, score: hit.score, reason: hit.reason }))
  }
  return seekList.value.map((post) => ({ post, score: null, reason: null }))
})

function syncQuery() {
  const query: Record<string, string> = {}
  if (type.value === 'seek') {
    query.type = 'seek'
  }
  if (keyword.value.trim()) {
    query.keyword = keyword.value.trim()
  }
  if (type.value === 'lost' && typeof categoryId.value === 'number') {
    query.categoryId = String(categoryId.value)
  }
  if (status.value) {
    query.status = status.value
  }
  router.replace({ path: '/search', query })
}

function applyRouteQuery() {
  const nextType = route.query.type === 'seek' ? 'seek' : 'lost'
  const nextKeyword = typeof route.query.keyword === 'string' ? route.query.keyword : ''
  const nextCategory =
    typeof route.query.categoryId === 'string' && route.query.categoryId !== ''
      ? Number(route.query.categoryId)
      : null
  const nextStatus = typeof route.query.status === 'string' ? route.query.status : ''
  if (
    nextType === type.value &&
    nextKeyword === keyword.value &&
    nextCategory === categoryId.value &&
    nextStatus === status.value
  ) {
    return false
  }
  type.value = nextType
  keyword.value = nextKeyword
  categoryId.value = nextType === 'lost' ? nextCategory : null
  status.value = nextStatus
  page.value = 1
  return true
}

watch(
  () => route.fullPath,
  () => {
    if (route.path === '/search' && applyRouteQuery()) {
      load()
    }
  },
)

async function load() {
  loading.value = true
  fallback.value = false
  try {
    const kw = keyword.value.trim()
    if (kw) {
      if (type.value === 'lost') {
        const res = await searchSemantic<LostItemView>('lost', {
          query: kw,
          categoryId: typeof categoryId.value === 'number' ? categoryId.value : undefined,
          status: status.value || undefined,
          size: 20,
        })
        lostHits.value = res.list
        seekHits.value = []
        total.value = res.total
        fallback.value = res.fallback
      } else {
        const res = await searchSemantic<SeekPostView>('seek', {
          query: kw,
          status: status.value || undefined,
          size: 20,
        })
        seekHits.value = res.list
        lostHits.value = []
        total.value = res.total
        fallback.value = res.fallback
      }
    } else if (type.value === 'lost') {
      const res = await listLostItems({
        page: page.value,
        size: pageSize,
        status: status.value || undefined,
        categoryId: typeof categoryId.value === 'number' ? categoryId.value : null,
      })
      lostList.value = res.list
      total.value = res.total
    } else {
      const res = await listSeekPosts({
        page: page.value,
        size: 10,
        status: status.value || undefined,
      })
      seekList.value = res.list
      total.value = res.total
    }
  } catch {
    lostHits.value = []
    seekHits.value = []
    lostList.value = []
    seekList.value = []
    total.value = 0
  } finally {
    loading.value = false
    loadedOnce.value = true
  }
}

function search() {
  page.value = 1
  syncQuery()
  load()
}

function setType(next: 'lost' | 'seek') {
  if (type.value === next) {
    return
  }
  type.value = next
  status.value = ''
  if (next === 'seek') {
    categoryId.value = null
  }
  page.value = 1
  syncQuery()
  load()
}

function setStatus(value: string) {
  status.value = value
  page.value = 1
  syncQuery()
  load()
}

function onCategoryChange() {
  page.value = 1
  syncQuery()
  load()
}

function reset() {
  keyword.value = ''
  status.value = ''
  categoryId.value = null
  page.value = 1
  syncQuery()
  load()
}

function changePage(next: number) {
  page.value = next
  load()
}

function statusOf(value: string) {
  return type.value === 'lost' ? lostStatus(value) : seekStatus(value)
}

function ntagFor(kind: string) {
  if (kind === 'success') {
    return 'green'
  }
  if (kind === 'danger') {
    return 'hot'
  }
  if (kind === 'info') {
    return 'mute'
  }
  return 'amber'
}

function ntagForStatus(value: string) {
  return ntagFor(statusOf(value).type)
}

function formatScore(score: number | null) {
  return score == null ? '' : Number(score).toFixed(1)
}

function scoreColor(score: number | null) {
  if (score == null) {
    return '#ffb454'
  }
  if (score >= 80) {
    return '#4ade80'
  }
  if (score >= 60) {
    return '#ffb454'
  }
  return '#ff8b7a'
}

onMounted(() => {
  listCategories()
    .then((res) => {
      categories.value = res
    })
    .catch(() => {
      categories.value = []
    })
  load()
})
</script>

<template>
  <div class="page-container fade-up">
    <div class="page-heading">
      <div>
        <span class="kicker mono">[ 统一搜索 · SEMANTIC SEARCH ]</span>
        <h2>搜索招领处</h2>
        <p>直接描述物品的颜色、地点和特征，小守用语义匹配同时翻失物和寻物启事</p>
      </div>
    </div>

    <div class="search-box panel">
      <el-input
        v-model="keyword"
        size="large"
        placeholder="例如：昨天在 M105 丢了一只白色蓝牙耳机"
        clearable
        @keyup.enter="search"
        @clear="search"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-button type="primary" size="large" :loading="loading" @click="search">
        {{ loading && isSemantic ? 'AI 精排中' : '语义搜索' }}
      </el-button>
    </div>
    <p v-if="loading && isSemantic" class="searching-hint mono">小守正在用大模型精排候选，通常需要 2 到 3 秒</p>

    <div class="type-switch">
      <button type="button" class="type-tab" :class="{ active: type === 'lost' }" @click="setType('lost')">
        <el-icon><Box /></el-icon>失物招领
      </button>
      <button type="button" class="type-tab" :class="{ active: type === 'seek' }" @click="setType('seek')">
        <el-icon><Promotion /></el-icon>寻物启事
      </button>
    </div>

    <div class="toolbar">
      <div class="pill-tabs">
        <button
          v-for="tab in statusTabs"
          :key="tab.value"
          type="button"
          :class="{ active: status === tab.value }"
          @click="setStatus(tab.value)"
        >
          {{ tab.label }}
        </button>
      </div>
      <div class="toolbar-right">
        <el-select
          v-if="type === 'lost'"
          v-model="categoryId"
          placeholder="全部类别"
          clearable
          @change="onCategoryChange"
        >
          <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
        </el-select>
        <el-button v-if="hasFilter" @click="reset">清空条件</el-button>
      </div>
    </div>

    <div class="result-line mono">
      <span v-if="isSemantic">
        语义匹配到 <strong>{{ total }}</strong> {{ type === 'lost' ? '件失物' : '张寻物启事' }}
      </span>
      <span v-else>共 <strong>{{ total }}</strong> {{ type === 'lost' ? '件失物' : '张寻物启事' }}</span>
      <span v-if="isSemantic" class="filter-hint">按匹配度排序</span>
      <span v-if="isSemantic" class="filter-hint subtle">语义搜索</span>
    </div>

    <el-alert
      v-if="fallback"
      type="warning"
      :closable="false"
      show-icon
      title="AI 服务暂不可用，已降级为关键词搜索"
      class="fallback-alert"
    />

    <div v-loading="loading" class="list-wrap">
      <!-- 失物结果 -->
      <template v-if="type === 'lost'">
        <div v-if="isSemantic && lostHits.length > 0" class="hit-grid">
          <RouterLink
            v-for="hit in lostHits"
            :key="hit.item.id"
            :to="`/lost-items/${hit.item.id}`"
            class="hit-card panel"
          >
            <div class="hit-top">
              <div class="hit-title-row">
                <h3 class="ellipsis-1">{{ hit.item.title }}</h3>
                <span class="ntag" :class="ntagForStatus(hit.item.status)">{{ lostStatus(hit.item.status).label }}</span>
              </div>
              <div class="hit-meta mono">
                <span>{{ hit.item.categoryName || '未分类' }}</span>
                <i>·</i>
                <span class="ellipsis-1">{{ hit.item.location || '地点未填' }}</span>
                <i>·</i>
                <span>{{ formatDateTime(hit.item.createdAt) }}</span>
              </div>
            </div>
            <p class="hit-desc ellipsis-2">{{ hit.item.description || '楼主没有写描述' }}</p>
            <p v-if="hit.reason" class="hit-reason">
              <el-icon><CircleCheck /></el-icon><span>{{ hit.reason }}</span>
            </p>
            <div class="hit-foot">
              <span class="hit-publisher">{{ hit.item.publisherName || '匿名用户' }}</span>
              <span class="hit-score" :style="{ color: scoreColor(hit.score) }">
                <strong class="mono">{{ formatScore(hit.score) }}</strong>
                <small>匹配度</small>
              </span>
            </div>
          </RouterLink>
        </div>
        <div v-else-if="!isSemantic && lostList.length > 0" class="card-grid">
          <LostItemCard v-for="item in lostList" :key="item.id" :item="item" />
        </div>
      </template>

      <!-- 寻物结果 -->
      <template v-else>
        <div v-if="seekRows.length > 0" class="seek-list">
          <RouterLink
            v-for="row in seekRows"
            :key="row.post.id"
            :to="`/seek-posts/${row.post.id}`"
            class="seek-row panel"
          >
            <span class="row-icon">
              <el-icon :size="21"><Promotion /></el-icon>
            </span>
            <div class="seek-main">
              <div class="seek-title-row">
                <span class="ntag hot">悬赏</span>
                <h3 class="ellipsis-1">{{ row.post.title }}</h3>
                <span class="ntag" :class="ntagForStatus(row.post.status)">{{ seekStatus(row.post.status).label }}</span>
              </div>
              <p class="desc ellipsis-2">{{ row.post.description }}</p>
              <p v-if="row.reason" class="hit-reason">
                <el-icon><CircleCheck /></el-icon><span>{{ row.reason }}</span>
              </p>
              <div class="seek-meta mono">
                <span class="meta-item"><el-icon><User /></el-icon>{{ row.post.userName || '匿名用户' }}</span>
                <span class="meta-item"><el-icon><Location /></el-icon>{{ row.post.locationHint || '地点未填' }}</span>
                <span class="meta-item"><el-icon><Clock /></el-icon>丢失于 {{ formatDateTime(row.post.lostTime) }}</span>
              </div>
            </div>
            <div v-if="row.score != null" class="seek-score">
              <strong class="mono" :style="{ color: scoreColor(row.score) }">{{ formatScore(row.score) }}</strong>
              <small>匹配度</small>
            </div>
            <span v-else class="go mono">查看线索<el-icon :size="13"><ArrowRight /></el-icon></span>
          </RouterLink>
        </div>
      </template>

      <!-- 空状态 -->
      <div
        v-if="loadedOnce && !loading && total === 0"
        class="panel empty-panel"
      >
        <EmptyState
          v-if="hasFilter"
          text="没有找到相关线索"
          sub="换个描述试试，把颜色、地点和特征写得更具体一些"
          pose="search"
          :size="120"
        >
          <el-button @click="reset">清空条件</el-button>
        </EmptyState>
        <EmptyState
          v-else
          text="招领处现在空空如也"
          sub="还没有人发布内容，去发布第一条吧"
          pose="box"
          :size="120"
        />
      </div>
    </div>

    <div v-if="!isSemantic && total > (type === 'lost' ? pageSize : 10)" class="pagination-wrap">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :total="total"
        :page-size="type === 'lost' ? pageSize : 10"
        :current-page="page"
        @current-change="changePage"
      />
    </div>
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

.search-box {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px;
  margin-top: 18px;
}

.search-box .el-input {
  flex: 1;
}

.searching-hint {
  margin: 8px 4px 0;
  font-size: 12px;
  color: var(--lf-amber-strong);
}

.type-switch {
  display: inline-flex;
  gap: 6px;
  padding: 4px;
  margin-top: 18px;
  border-radius: 12px;
  background: #0e1628;
  border: 1px solid var(--lf-border);
}

.type-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 18px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: var(--lf-text-secondary);
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.16s ease;
}

.type-tab.active {
  background: var(--lf-amber);
  color: #1a1206;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  margin-top: 14px;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.toolbar-right .el-select {
  width: 140px;
}

.pill-tabs {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.pill-tabs button {
  padding: 6px 14px;
  border-radius: 999px;
  border: 1px solid var(--lf-border);
  background: transparent;
  color: var(--lf-text-secondary);
  font-size: 13px;
  cursor: pointer;
}

.pill-tabs button.active {
  border-color: rgba(255, 180, 84, 0.55);
  background: rgba(255, 180, 84, 0.12);
  color: var(--lf-amber-strong);
  font-weight: 600;
}

.result-line {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 18px 2px 14px;
  font-size: 12px;
  color: var(--lf-text-muted);
}

.result-line strong {
  color: var(--lf-amber-strong);
  font-weight: 700;
}

.filter-hint {
  padding: 1px 9px;
  border-radius: 6px;
  background: var(--lf-amber-soft);
  border: 1px solid rgba(255, 180, 84, 0.4);
  color: var(--lf-amber-strong);
  font-size: 12px;
}

.filter-hint.subtle {
  background: rgba(90, 160, 255, 0.1);
  border-color: rgba(90, 160, 255, 0.3);
  color: #9dc0ff;
}

.fallback-alert {
  margin-bottom: 14px;
  border-radius: 10px;
}

.list-wrap {
  min-height: 200px;
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(245px, 1fr));
  gap: 16px;
}

.hit-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 14px;
}

.hit-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 16px 18px;
  min-width: 0;
  transition: transform 0.18s ease, border-color 0.18s ease;
}

.hit-card:hover {
  transform: translateY(-3px);
  border-color: rgba(255, 180, 84, 0.45);
}

.hit-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.hit-title-row h3 {
  font-size: 16px;
  font-weight: 700;
  color: var(--lf-text);
  flex: 1;
  min-width: 0;
}

.hit-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 5px;
  font-size: 12px;
  color: var(--lf-text-muted);
  min-width: 0;
}

.hit-meta i {
  font-style: normal;
  opacity: 0.5;
}

.hit-desc {
  font-size: 13px;
  line-height: 1.65;
  color: var(--lf-text-secondary);
  min-height: 42px;
}

.hit-reason {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  font-size: 12.5px;
  line-height: 1.6;
  color: #8fe0b4;
  margin: 0;
}

.hit-reason .el-icon {
  margin-top: 3px;
  flex-shrink: 0;
}

.hit-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 10px;
  border-top: 1px dashed var(--lf-border);
}

.hit-publisher {
  font-size: 12.5px;
  color: var(--lf-text-muted);
}

.hit-score {
  display: inline-flex;
  align-items: baseline;
  gap: 4px;
}

.hit-score strong {
  font-size: 20px;
}

.hit-score small {
  font-size: 11px;
  color: var(--lf-text-muted);
}

.seek-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.seek-row {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 16px 18px;
  min-width: 0;
  transition: border-color 0.18s ease;
}

.seek-row:hover {
  border-color: rgba(255, 180, 84, 0.45);
}

.row-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: rgba(255, 93, 108, 0.12);
  color: #ff8f9a;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.seek-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.seek-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.seek-title-row h3 {
  font-size: 15.5px;
  font-weight: 700;
  color: var(--lf-text);
  flex: 1;
  min-width: 0;
}

.seek-main .desc {
  font-size: 13px;
  line-height: 1.6;
  color: var(--lf-text-secondary);
}

.seek-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 12px;
  color: var(--lf-text-muted);
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.seek-score {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
  flex-shrink: 0;
}

.seek-score strong {
  font-size: 20px;
  line-height: 1;
}

.seek-score small {
  font-size: 11px;
  color: var(--lf-text-muted);
}

.go {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 12px;
  color: var(--lf-text-muted);
  white-space: nowrap;
  flex-shrink: 0;
}

.empty-panel {
  padding: 10px 0;
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}

@media (max-width: 768px) {
  .search-box {
    flex-direction: column;
    align-items: stretch;
  }

  .toolbar-right {
    width: 100%;
  }

  .toolbar-right .el-select {
    flex: 1;
  }

  .hit-grid,
  .card-grid {
    grid-template-columns: 1fr;
  }

  .seek-row {
    flex-wrap: wrap;
  }
}
</style>
