<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listCategories } from '../api/categories'
import { listLostItems } from '../api/lostItems'
import type { CategoryView, LostItemView } from '../api/types'
import EmptyState from '../components/EmptyState.vue'
import LostItemCard from '../components/LostItemCard.vue'
import { LOST_STATUS_OPTIONS } from '../utils/format'

const route = useRoute()
const router = useRouter()

const items = ref<LostItemView[]>([])
const categories = ref<CategoryView[]>([])
const total = ref(0)
const loading = ref(false)
const pageSize = 12

const statusTabs = [{ value: '', label: '全部' }, ...LOST_STATUS_OPTIONS]

const filters = reactive<{ keyword: string; categoryId: number | null | undefined; status: string; page: number }>({
  keyword: typeof route.query.keyword === 'string' ? route.query.keyword : '',
  status: typeof route.query.status === 'string' ? route.query.status : '',
  categoryId:
    typeof route.query.categoryId === 'string' && route.query.categoryId !== ''
      ? Number(route.query.categoryId)
      : null,
  page: 1,
})

const hasFilter = computed(
  () => Boolean(filters.keyword.trim() || filters.status || typeof filters.categoryId === 'number'),
)

function buildQuery(): Record<string, string> {
  const query: Record<string, string> = {}
  if (filters.keyword.trim()) {
    query.keyword = filters.keyword.trim()
  }
  if (filters.status) {
    query.status = filters.status
  }
  if (typeof filters.categoryId === 'number') {
    query.categoryId = String(filters.categoryId)
  }
  return query
}

async function load() {
  loading.value = true
  try {
    const res = await listLostItems({
      page: filters.page,
      size: pageSize,
      status: filters.status || undefined,
      categoryId: typeof filters.categoryId === 'number' ? filters.categoryId : null,
      keyword: filters.keyword.trim() || undefined,
    })
    items.value = res.list
    total.value = res.total
  } catch {
    items.value = []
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
  filters.categoryId = null
  filters.page = 1
  router.replace({ query: {} })
  load()
}

function changePage(page: number) {
  filters.page = page
  load()
}

onMounted(() => {
  load()
  listCategories()
    .then((res) => {
      categories.value = res
    })
    .catch(() => {
      categories.value = []
    })
})
</script>

<template>
  <div class="page-container fade-up">
    <div class="page-heading">
      <div>
        <span class="kicker mono">[ 招领处 · LOST &amp; FOUND ]</span>
        <h2>失物招领</h2>
        <p>这里是拾到物品的同学登记的失物，找到你的东西后可以提交认领，说清楚只有物主才知道的细节</p>
      </div>
      <el-button type="primary" @click="router.push('/lost-items/new')">
        <el-icon class="mr-1"><Plus /></el-icon>登记失物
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
          placeholder="搜索物品名称、描述或地点"
          clearable
          @keyup.enter="search"
          @clear="search"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-select v-model="filters.categoryId" placeholder="全部类别" clearable @change="search">
          <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
        </el-select>
        <el-button type="primary" @click="search">搜索</el-button>
        <el-button v-if="hasFilter" @click="reset">重置</el-button>
      </div>
    </div>

    <div class="result-line mono">
      <span>共 <strong>{{ total }}</strong> 件失物</span>
      <span v-if="hasFilter" class="filter-hint">已应用筛选条件</span>
    </div>

    <div v-loading="loading" class="list-wrap">
      <div v-if="items.length > 0" class="card-grid">
        <LostItemCard v-for="item in items" :key="item.id" :item="item" />
      </div>
      <div v-else-if="!loading" class="panel empty-panel">
        <EmptyState
          v-if="hasFilter"
          text="没找到符合条件的失物"
          sub="换个关键词，或者清空筛选条件再翻翻看"
          pose="search"
          :size="120"
        >
          <el-button @click="reset">清空筛选条件</el-button>
          <el-button type="primary" @click="router.push('/lost-items/new')">登记失物</el-button>
        </EmptyState>
        <EmptyState
          v-else
          text="招领处现在空空如也"
          sub="还没有人登记失物，捡到东西的话可以来发第一条"
          pose="box"
          :size="120"
        >
          <el-button type="primary" @click="router.push('/lost-items/new')">登记失物</el-button>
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
  width: 260px;
}

.toolbar-right .el-select {
  width: 136px;
}

.result-line {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 18px 2px 16px;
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
  font-size: 11px;
}

.list-wrap {
  min-height: 200px;
}

.empty-panel {
  padding: 10px 0;
}

@media (max-width: 768px) {
  .toolbar-right {
    width: 100%;
  }

  .toolbar-right .el-input {
    width: 100%;
  }

  .toolbar-right .el-select {
    flex: 1;
    min-width: 120px;
  }
}
</style>
