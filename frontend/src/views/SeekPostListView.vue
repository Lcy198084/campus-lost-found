<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listSeekPosts } from '../api/seekPosts'
import type { SeekPostView } from '../api/types'
import EmptyState from '../components/EmptyState.vue'
import { formatDateTime, SEEK_STATUS_OPTIONS, seekStatus } from '../utils/format'

const route = useRoute()
const router = useRouter()

const posts = ref<SeekPostView[]>([])
const total = ref(0)
const loading = ref(false)
const pageSize = 8

const statusTabs = [{ value: '', label: '全部' }, ...SEEK_STATUS_OPTIONS]

const filters = reactive<{ keyword: string; status: string; page: number }>({
  keyword: typeof route.query.keyword === 'string' ? route.query.keyword : '',
  status: typeof route.query.status === 'string' ? route.query.status : '',
  page: 1,
})

const hasFilter = computed(() => Boolean(filters.keyword.trim() || filters.status))

function buildQuery(): Record<string, string> {
  const query: Record<string, string> = {}
  if (filters.keyword.trim()) {
    query.keyword = filters.keyword.trim()
  }
  if (filters.status) {
    query.status = filters.status
  }
  return query
}

async function load() {
  loading.value = true
  try {
    const res = await listSeekPosts({
      page: filters.page,
      size: pageSize,
      status: filters.status || undefined,
      keyword: filters.keyword.trim() || undefined,
    })
    posts.value = res.list
    total.value = res.total
  } catch {
    posts.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  filters.page = 1
  router.replace({ query: buildQuery() })
  load()
}

function setStatus(value: string) {
  filters.status = value
  search()
}

function reset() {
  filters.keyword = ''
  filters.status = ''
  filters.page = 1
  router.replace({ query: {} })
  load()
}

function changePage(page: number) {
  filters.page = page
  load()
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

onMounted(load)
</script>

<template>
  <div class="page-container fade-up">
    <div class="page-heading">
      <div>
        <span class="kicker mono">[ 悬赏板 · WANTED ]</span>
        <h2>寻物启事</h2>
        <p>没找到自己的东西？发一张悬赏，把它的样子描述出来，守夜人帮你翻遍招领处</p>
      </div>
      <el-button type="primary" @click="router.push('/seek-posts/new')">
        <el-icon class="mr-1"><Promotion /></el-icon>发悬赏寻物
      </el-button>
    </div>

    <div class="toolbar">
      <div class="pill-tabs">
        <button
          v-for="tab in statusTabs"
          :key="tab.value"
          type="button"
          :class="{ active: filters.status === tab.value }"
          @click="setStatus(tab.value)"
        >
          {{ tab.label }}
        </button>
      </div>
      <div class="toolbar-right">
        <el-input
          v-model="filters.keyword"
          placeholder="搜索悬赏标题、描述或地点"
          clearable
          @keyup.enter="search"
          @clear="search"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" @click="search">搜索</el-button>
        <el-button v-if="hasFilter" @click="reset">重置</el-button>
      </div>
    </div>

    <div class="result-line mono">
      <span>共 <strong>{{ total }}</strong> 张悬赏</span>
    </div>

    <div v-loading="loading" class="list-wrap">
      <div v-if="posts.length > 0" class="seek-list">
        <RouterLink v-for="post in posts" :key="post.id" :to="`/seek-posts/${post.id}`" class="seek-row panel">
          <span class="row-icon">
            <el-icon :size="21"><Promotion /></el-icon>
          </span>
          <div class="seek-main">
            <div class="seek-title-row">
              <span class="ntag hot">悬赏</span>
              <h3 class="ellipsis-1">{{ post.title }}</h3>
              <span class="ntag" :class="ntagFor(seekStatus(post.status).type)">
                {{ seekStatus(post.status).label }}
              </span>
            </div>
            <p class="desc ellipsis-2">{{ post.description }}</p>
            <div class="seek-meta mono">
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
          <span class="go mono">
            查看线索<el-icon :size="13"><ArrowRight /></el-icon>
          </span>
        </RouterLink>
      </div>
      <div v-else-if="!loading" class="panel empty-panel">
        <EmptyState
          v-if="hasFilter"
          text="没有找到符合条件的悬赏"
          sub="换个关键词，或者清空筛选条件再试试"
          pose="search"
          :size="120"
        >
          <el-button @click="reset">清空筛选条件</el-button>
          <el-button type="primary" @click="router.push('/seek-posts/new')">发悬赏寻物</el-button>
        </EmptyState>
        <EmptyState
          v-else
          text="悬赏板还没有帖子"
          sub="还没人发布寻物启事，希望大家都别丢东西"
          pose="sleep"
          :size="120"
        >
          <el-button type="primary" @click="router.push('/seek-posts/new')">发悬赏寻物</el-button>
        </EmptyState>
      </div>
    </div>

    <div v-if="total > pageSize" class="pagination-wrap">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :total="total"
        :page-size="pageSize"
        :current-page="filters.page"
        @current-change="changePage"
      />
    </div>
  </div>
</template>

<style scoped>
.mr-1 {
  margin-right: 5px;
}

.kicker {
  display: block;
  font-size: 11.5px;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: var(--lf-amber);
  margin-bottom: 8px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.toolbar-right .el-input {
  width: 280px;
}

.result-line {
  margin: 18px 2px 16px;
  font-size: 12px;
  color: var(--lf-text-muted);
}

.result-line strong {
  color: var(--lf-amber-strong);
  font-weight: 700;
}

.list-wrap {
  min-height: 200px;
}

.seek-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.seek-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 18px 20px;
  transition: transform 0.2s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.2s ease, border-color 0.2s ease;
}

.seek-row:hover {
  transform: translateY(-2px);
  border-color: rgba(255, 180, 84, 0.45);
  box-shadow: 0 14px 30px -18px rgba(0, 0, 0, 0.8), 0 0 22px rgba(255, 180, 84, 0.07);
}

.row-icon {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  background: linear-gradient(135deg, #4a2a16, #301d0f);
  color: #ffb454;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  border: 1px solid rgba(255, 180, 84, 0.24);
}

.seek-main {
  flex: 1;
  min-width: 0;
}

.seek-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 5px;
  flex-wrap: wrap;
}

.seek-title-row h3 {
  font-size: 16.5px;
  font-weight: 700;
  color: var(--lf-text);
  min-width: 0;
}

.desc {
  color: var(--lf-text-secondary);
  font-size: 13.5px;
  margin-bottom: 9px;
  line-height: 1.6;
}

.seek-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 5px 18px;
  font-size: 11.5px;
  color: var(--lf-text-muted);
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.go {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  color: var(--lf-text-secondary);
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
  flex-shrink: 0;
  transition: color 0.18s ease;
}

.seek-row:hover .go {
  color: var(--lf-amber);
}

.empty-panel {
  padding: 10px 0;
}

@media (max-width: 720px) {
  .toolbar-right,
  .toolbar-right .el-input {
    width: 100%;
  }

  .seek-row {
    flex-wrap: wrap;
    padding: 16px;
  }

  .row-icon {
    width: 40px;
    height: 40px;
  }

  .go {
    width: 100%;
    padding-left: 56px;
  }
}
</style>
