<script setup lang="ts">
import { computed } from 'vue'
import type { LostItemView } from '../api/types'
import { categoryMeta, statusDot } from '../utils/categoryMeta'
import { formatDateTime, lostStatus } from '../utils/format'

const props = defineProps<{ item: LostItemView }>()
const status = computed(() => lostStatus(props.item.status))
const meta = computed(() => categoryMeta(props.item.categoryName))
const dot = computed(() => statusDot(status.value.type))
</script>

<template>
  <RouterLink :to="`/lost-items/${item.id}`" class="item-card">
    <div class="cover" :style="{ background: `linear-gradient(135deg, ${meta.from}, ${meta.to})` }">
      <span class="cover-cat">
        <el-icon :size="13" :style="{ color: meta.color }"><component :is="meta.icon" /></el-icon>
        {{ item.categoryName || '未分类' }}
      </span>
      <span class="cover-status">
        <i :style="{ background: dot }"></i>{{ status.label }}
      </span>
      <el-icon class="cover-icon" :size="78" :style="{ color: meta.color }">
        <component :is="meta.icon" />
      </el-icon>
    </div>

    <div class="body">
      <h3 class="title ellipsis-1">{{ item.title }}</h3>
      <p class="desc ellipsis-2">{{ item.description || '发布者未填写描述' }}</p>

      <div class="meta-row">
        <span class="meta-item">
          <el-icon><Location /></el-icon>
          <span class="ellipsis-1">{{ item.location || '地点未填写' }}</span>
        </span>
        <span class="meta-sep"></span>
        <span class="meta-item shrink">
          <el-icon><Clock /></el-icon>
          <span>{{ formatDateTime(item.foundTime) }}</span>
        </span>
      </div>

      <div class="foot">
        <span class="publisher">
          <span class="pub-avatar">{{ (item.publisherName || '匿').slice(0, 1) }}</span>
          <span class="ellipsis-1">{{ item.publisherName || '匿名用户' }}</span>
        </span>
        <span class="go">
          查看详情<el-icon :size="12"><ArrowRight /></el-icon>
        </span>
      </div>
    </div>
  </RouterLink>
</template>

<style scoped>
.item-card {
  display: flex;
  flex-direction: column;
  background: var(--lf-surface);
  border: 1px solid var(--lf-border);
  border-radius: var(--lf-radius);
  overflow: hidden;
  box-shadow: var(--lf-shadow-sm);
  transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.22s ease, border-color 0.22s ease;
  min-width: 0;
}

.item-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--lf-shadow);
  border-color: #d8dbe0;
}

.cover {
  position: relative;
  height: 104px;
  padding: 12px;
  overflow: hidden;
}

.cover-cat {
  position: relative;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  font-weight: 600;
  color: #333a46;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(4px);
  padding: 3px 9px;
  border-radius: 999px;
  line-height: 1.5;
}

.cover-status {
  position: absolute;
  z-index: 1;
  top: 12px;
  right: 12px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  font-weight: 600;
  color: #333a46;
  background: rgba(255, 255, 255, 0.86);
  padding: 3px 9px;
  border-radius: 999px;
  line-height: 1.5;
}

.cover-status i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.cover-icon {
  position: absolute;
  right: 14px;
  bottom: -14px;
  opacity: 0.24;
  transform: rotate(-8deg);
  pointer-events: none;
}

.body {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 14px 16px 14px;
  flex: 1;
  min-width: 0;
}

.title {
  font-size: 15.5px;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: var(--lf-text);
}

.desc {
  font-size: 13px;
  color: var(--lf-text-secondary);
  line-height: 1.6;
  min-height: 41px;
}

.meta-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  color: var(--lf-text-secondary);
  min-width: 0;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-width: 0;
}

.meta-item .el-icon {
  color: var(--lf-text-muted);
  flex-shrink: 0;
}

.meta-item.shrink {
  flex-shrink: 0;
}

.meta-sep {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: #cdd2da;
  flex-shrink: 0;
}

.foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding-top: 10px;
  margin-top: auto;
  border-top: 1px solid var(--lf-border-soft);
}

.publisher {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  color: var(--lf-text-secondary);
  min-width: 0;
}

.pub-avatar {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: #eef0f3;
  color: #565d6b;
  font-size: 11px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.go {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--lf-text);
  white-space: nowrap;
  flex-shrink: 0;
  transition: color 0.18s ease;
}

.item-card:hover .go {
  color: var(--lf-primary);
}
</style>
