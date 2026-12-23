<script setup lang="ts">
import { computed } from 'vue'
import type { LostItemView } from '../api/types'
import { formatDateTime, lostStatus } from '../utils/format'

const props = defineProps<{ item: LostItemView }>()
const status = computed(() => lostStatus(props.item.status))
</script>

<template>
  <RouterLink :to="`/lost-items/${item.id}`" class="item-card">
    <div class="item-top">
      <span class="category">{{ item.categoryName || '未分类' }}</span>
      <el-tag :type="status.type" size="small" round effect="light">{{ status.label }}</el-tag>
    </div>

    <h3 class="title ellipsis-1">{{ item.title }}</h3>
    <p class="desc ellipsis-2">{{ item.description || '发布者未填写描述' }}</p>

    <div class="meta">
      <span class="meta-row">
        <el-icon><Location /></el-icon>
        <span class="ellipsis-1">{{ item.location || '地点未填写' }}</span>
      </span>
      <span class="meta-row">
        <el-icon><Clock /></el-icon>
        <span>{{ formatDateTime(item.foundTime) }}</span>
      </span>
    </div>

    <div class="item-bottom">
      <div class="chips">
        <span v-if="item.color" class="chip">{{ item.color }}</span>
        <span v-if="item.brand" class="chip">{{ item.brand }}</span>
      </div>
      <span class="publisher ellipsis-1">{{ item.publisherName || '匿名用户' }}</span>
    </div>
  </RouterLink>
</template>

<style scoped>
.item-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 18px;
  background: var(--lf-surface);
  border: 1px solid var(--lf-border);
  border-radius: var(--lf-radius);
  box-shadow: 0 4px 16px rgba(31, 45, 84, 0.05);
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
  min-width: 0;
}

.item-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 12px 28px rgba(74, 108, 247, 0.14);
  border-color: var(--el-color-primary-light-7);
}

.item-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.category {
  font-size: 12px;
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
  padding: 2px 10px;
  border-radius: 999px;
  font-weight: 500;
}

.title {
  font-size: 16px;
  font-weight: 700;
  color: var(--lf-text);
}

.desc {
  font-size: 13px;
  color: var(--lf-text-secondary);
  min-height: 40px;
  line-height: 1.55;
}

.meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 12.5px;
  color: var(--lf-text-secondary);
}

.meta-row {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.meta-row .el-icon {
  color: var(--lf-text-muted);
  flex-shrink: 0;
}

.item-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding-top: 10px;
  border-top: 1px dashed var(--lf-border);
  margin-top: auto;
}

.chips {
  display: flex;
  gap: 6px;
  min-width: 0;
  overflow: hidden;
}

.chip {
  font-size: 11.5px;
  color: var(--lf-text-secondary);
  background: #f5f7fb;
  padding: 1px 8px;
  border-radius: 6px;
  white-space: nowrap;
}

.publisher {
  font-size: 12px;
  color: var(--lf-text-muted);
  max-width: 110px;
  flex-shrink: 0;
}
</style>
