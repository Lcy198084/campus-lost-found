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
      <el-button type="primary" round @click="router.push('/seek-posts/new')">
        <el-icon class="mr-1"><Promotion /></el-icon>发布寻物
      </el-button>
    </div>

    <div class="panel filter-bar">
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
      <el-select v-model="filters.status" placeholder="全部状态" @change="search">
        <el-option label="全部状态" value="" />
        <el-option v-for="option in SEEK_STATUS_OPTIONS" :key="option.value" :label="option.label" :value="option.value" />
      </el-select>
      <el-button type="primary" @click="search">
        <el-icon class="mr-1"><Search /></el-icon>搜索
      </el-button>
      <el-button v-if="hasFilter" @click="reset">重置</el-button>
      <span class="result-count">共 {{ total }} 条寻物启事</span>
    </div>

    <div v-loading="loading" class="list-wrap">
      <div v-if="posts.length > 0" class="seek-list">
        <RouterLink v-for="post in posts" :key="post.id" :to="`/seek-posts/${post.id}`" class="seek-row panel">
          <div class="seek-main">
            <div class="seek-title-row">
              <h3 class="ellipsis-1">{{ post.title }}</h3>
              <el-tag :type="seekStatus(post.status).type" size="small" round effect="light">
                {{ seekStatus(post.status).label }}
              </el-tag>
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
          <div class="seek-side">
            <span class="ai-hint">
              <el-icon><MagicStick /></el-icon>AI 语义匹配
            </span>
            <span class="go">查看匹配<el-icon><ArrowRight /></el-icon></span>
          </div>
        </RouterLink>
      </div>
      <div v-else-if="!loading" class="panel empty-panel">
        <el-empty :description="hasFilter ? '没有找到符合条件的寻物启事' : '还没有人发布寻物启事'">
          <el-button v-if="hasFilter" round @click="reset">清空筛选条件</el-button>
          <el-button type="primary" round @click="router.push('/seek-posts/new')">发布寻物</el-button>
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
  margin-right: 4px;
}

.result-count {
  margin-left: auto;
  color: var(--lf-text-secondary);
  font-size: 13px;
  white-space: nowrap;
}

.list-wrap {
  min-height: 200px;
}

.seek-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.seek-row {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 20px 22px;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.seek-row:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 28px rgba(74, 108, 247, 0.13);
  border-color: var(--el-color-primary-light-7);
}

.seek-main {
  flex: 1;
  min-width: 0;
}

.seek-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 6px;
}

.seek-title-row h3 {
  font-size: 17px;
  font-weight: 700;
  color: var(--lf-text);
  min-width: 0;
}

.desc {
  color: var(--lf-text-secondary);
  font-size: 13.5px;
  margin-bottom: 10px;
}

.seek-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 18px;
  font-size: 12.5px;
  color: var(--lf-text-muted);
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.seek-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10px;
  flex-shrink: 0;
}

.ai-hint {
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

.go {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  color: var(--el-color-primary);
  font-size: 13.5px;
  font-weight: 600;
}

.empty-panel {
  padding: 28px 0;
}

@media (max-width: 720px) {
  .seek-row {
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
  }

  .seek-side {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
  }

  .result-count {
    margin-left: 0;
  }
}
</style>
