<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listCategories } from '../api/categories'
import { listLostItems } from '../api/lostItems'
import type { CategoryView, LostItemView } from '../api/types'
import LostItemCard from '../components/LostItemCard.vue'
import { LOST_STATUS_OPTIONS } from '../utils/format'

const route = useRoute()
const router = useRouter()

const items = ref<LostItemView[]>([])
const categories = ref<CategoryView[]>([])
const total = ref(0)
const loading = ref(false)
const pageSize = 10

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
        <h2>失物招领</h2>
        <p>这里是拾到物品的同学登记的失物信息，找到你的物品后可以提交认领申请</p>
      </div>
      <el-button type="primary" round @click="router.push('/lost-items/new')">
        <el-icon class="mr-1"><Plus /></el-icon>登记失物
      </el-button>
    </div>

    <div class="panel filter-bar">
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
      <el-select v-model="filters.status" placeholder="全部状态" @change="search">
        <el-option label="全部状态" value="" />
        <el-option v-for="option in LOST_STATUS_OPTIONS" :key="option.value" :label="option.label" :value="option.value" />
      </el-select>
      <el-button type="primary" @click="search">
        <el-icon class="mr-1"><Search /></el-icon>搜索
      </el-button>
      <el-button v-if="hasFilter" @click="reset">重置</el-button>
      <span class="result-count">共 {{ total }} 件失物</span>
    </div>

    <div v-loading="loading" class="list-wrap">
      <div v-if="items.length > 0" class="card-grid">
        <LostItemCard v-for="item in items" :key="item.id" :item="item" />
      </div>
      <div v-else-if="!loading" class="panel empty-panel">
        <el-empty :description="hasFilter ? '没有找到符合条件的失物，换个关键词试试' : '还没有登记的失物'">
          <el-button v-if="hasFilter" round @click="reset">清空筛选条件</el-button>
          <el-button type="primary" round @click="router.push('/lost-items/new')">登记失物</el-button>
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

.empty-panel {
  padding: 28px 0;
}

@media (max-width: 768px) {
  .result-count {
    margin-left: 0;
  }
}
</style>
