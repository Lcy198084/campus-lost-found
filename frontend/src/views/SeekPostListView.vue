<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listSeekPosts } from '../api/seekPosts'
import type { SeekPostView } from '../api/types'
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

onMounted(load)
</script>

<template>
  <div class="page-container fade-up">
    <div class="page-heading">
      <div>
        <h2>寻物启事</h2>
        <p>发布你丢失的物品描述，系统会自动与登记在库的失物做语义匹配并推送候选</p>
      </div>
      <el-button type="primary" @click="router.push('/seek-posts/new')">
        <el-icon class="mr-1"><Promotion /></el-icon>发布寻物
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
          placeholder="搜索寻物标题、描述或地点"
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

    <div class="result-line">
      <span>共 <strong>{{ total }}</strong> 条寻物启事</span>
    </div>

    <div v-loading="loading" class="list-wrap">
      <div v-if="posts.length > 0" class="seek-list">
        <RouterLink v-for="post in posts" :key="post.id" :to="`/seek-posts/${post.id}`" class="seek-row panel">
          <span class="row-icon">
            <el-icon :size="22"><MagicStick /></el-icon>
          </span>
          <div class="seek-main">
            <div class="seek-title-row">
              <h3 class="ellipsis-1">{{ post.title }}</h3>
              <span class="status-pill">
                <i :class="'dot-' + seekStatus(post.status).type"></i>{{ seekStatus(post.status).label }}
              </span>
            </div>
            <p class="desc ellipsis-2">{{ post.description }}</p>
            <div class="seek-meta">
              <span class="meta-item">
                <el-icon><User /></el-icon>{{ post.userName || '匿名用户' }}
              </span>
              <span class="meta-item">
                <el-icon><Location /></el-icon>{{ post.locationHint || '地点未填写' }}
              </span>
              <span class="meta-item">
                <el-icon><Clock /></el-icon>丢失时间 {{ formatDateTime(post.lostTime) }}
              </span>
              <span class="meta-item">发布于 {{ formatDateTime(post.createdAt) }}</span>
            </div>
          </div>
          <span class="go">
            查看 AI 匹配<el-icon :size="13"><ArrowRight /></el-icon>
          </span>
        </RouterLink>
      </div>
      <div v-else-if="!loading" class="panel empty-panel">
        <el-empty :description="hasFilter ? '没有找到符合条件的寻物启事' : '还没有人发布寻物启事'">
          <el-button v-if="hasFilter" @click="reset">清空筛选条件</el-button>
          <el-button type="primary" @click="router.push('/seek-posts/new')">发布寻物</el-button>
        </el-empty>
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
  font-size: 13px;
  color: var(--lf-text-muted);
}

.result-line strong {
  color: var(--lf-text);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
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
  box-shadow: var(--lf-shadow);
  border-color: #d8dbe0;
}

.row-icon {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  background: linear-gradient(135deg, #eef4ff, #e0eaff);
  color: var(--lf-primary-ink);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.seek-main {
  flex: 1;
  min-width: 0;
}

.seek-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 5px;
}

.seek-title-row h3 {
  font-size: 16.5px;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: var(--lf-text);
  min-width: 0;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 500;
  color: var(--lf-text-secondary);
  background: #f3f4f6;
  padding: 2px 9px;
  border-radius: 999px;
  line-height: 1.6;
}

.status-pill i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #64748b;
}

.status-pill i.dot-primary {
  background: #2563eb;
}

.status-pill i.dot-success {
  background: #16a34a;
}

.status-pill i.dot-info {
  background: #64748b;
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
  font-size: 12.5px;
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
  color: var(--lf-text);
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  flex-shrink: 0;
  transition: color 0.18s ease;
}

.seek-row:hover .go {
  color: var(--lf-primary);
}

.empty-panel {
  padding: 32px 0;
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
