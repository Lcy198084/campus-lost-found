<script setup lang="ts">
import { computed } from 'vue'
import type { LostItemView } from '../api/types'
import { categoryMeta, statusDot } from '../utils/categoryMeta'
import { formatDateTime, lostStatus } from '../utils/format'

const props = defineProps<{ item: LostItemView }>()
const status = computed(() => lostStatus(props.item.status))
const meta = computed(() => categoryMeta(props.item.categoryName))
const dot = computed(() => statusDot(status.value.type))
const serial = computed(() => `No.${String(props.item.id).padStart(6, '0')}`)

const isNew = computed(() => {
  if (!props.item.createdAt) {
    return false
  }
  const created = new Date(props.item.createdAt.replace(' ', 'T')).getTime()
  return Date.now() - created < 24 * 3600 * 1000 && props.item.status === 'OPEN'
})
</script>

<template>
  <RouterLink :to="`/lost-items/${item.id}`" class="item-card">
    <div
      class="cover"
      :style="item.imageUrl ? undefined : { background: `linear-gradient(135deg, ${meta.from}, ${meta.to})` }"
    >
      <template v-if="item.imageUrl">
        <img :src="item.imageUrl" class="cover-img" alt="" />
        <span class="cover-shade"></span>
      </template>
      <span class="cover-cat">
        <el-icon :size="13" :style="{ color: meta.color }"><component :is="meta.icon" /></el-icon>
        {{ item.categoryName || '未分类' }}
      </span>
      <span class="cover-status">
        <i :style="{ background: dot, boxShadow: `0 0 8px ${dot}` }"></i>{{ status.label }}
      </span>
      <el-icon v-if="!item.imageUrl" class="cover-icon" :size="82" :style="{ color: meta.color }">
        <component :is="meta.icon" />
      </el-icon>
      <span class="cover-serial mono">{{ serial }}</span>
      <span v-if="isNew" class="sticker-new">新</span>
    </div>

    <div class="body">
      <h3 class="title ellipsis-1">{{ item.title }}</h3>
      <p class="desc ellipsis-2">{{ item.description || '楼主没有写描述' }}</p>

      <div class="meta-row">
        <span class="meta-item">
          <el-icon><Location /></el-icon>
          <span class="ellipsis-1">{{ item.location || '地点未填' }}</span>
        </span>
        <i class="meta-sep"></i>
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
        <span class="go mono">查看 →</span>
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
  border-color: rgba(255, 138, 61, 0.45);
  box-shadow: 0 18px 34px -18px rgba(0, 0, 0, 0.8), 0 0 22px rgba(255, 138, 61, 0.08);
}

.cover {
  position: relative;
  height: 104px;
  padding: 11px 12px;
  overflow: hidden;
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
}

.cover-cat {
  position: relative;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  font-weight: 600;
  color: #f3e2d5;
  background: rgba(8, 13, 26, 0.55);
  backdrop-filter: blur(4px);
  padding: 2px 9px;
  border-radius: 999px;
  line-height: 1.6;
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.cover-status {
  position: absolute;
  z-index: 1;
  top: 11px;
  right: 11px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  font-weight: 600;
  color: #f3e2d5;
  background: rgba(8, 13, 26, 0.6);
  padding: 2px 9px;
  border-radius: 999px;
  line-height: 1.6;
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.cover-status i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.cover-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(6, 10, 20, 0.5) 0%, rgba(6, 10, 20, 0.05) 45%, rgba(6, 10, 20, 0.6) 100%);
}

.cover-icon {
  position: absolute;
  right: 12px;
  bottom: -16px;
  opacity: 0.28;
  transform: rotate(-8deg);
  pointer-events: none;
}

.cover-serial {
  position: absolute;
  z-index: 1;
  left: 12px;
  bottom: 9px;
  font-size: 12px;
  letter-spacing: 0.05em;
  color: rgba(219, 228, 245, 0.72);
}

.sticker-new {
  position: absolute;
  z-index: 1;
  right: 12px;
  bottom: 8px;
  width: 24px;
  height: 24px;
  border-radius: 8px;
  background: var(--lf-red);
  color: #fff;
  font-size: 13px;
  font-weight: 800;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  transform: rotate(6deg);
  box-shadow: 0 4px 12px -4px rgba(255, 93, 108, 0.8);
  border: 1.5px solid rgba(8, 13, 26, 0.6);
  animation: new-pulse 2.2s ease-in-out infinite;
}

@keyframes new-pulse {
  0%,
  100% {
    box-shadow: 0 4px 12px -4px rgba(255, 93, 108, 0.8);
  }
  50% {
    box-shadow: 0 4px 16px -2px rgba(255, 93, 108, 1);
  }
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
  font-size: 12px;
  color: var(--lf-text-secondary);
  min-width: 0;
  font-family: var(--lf-font-mono);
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
  background: #5a382d;
  flex-shrink: 0;
}

.foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding-top: 10px;
  margin-top: auto;
  border-top: 1px dashed var(--lf-border);
}

.publisher {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--lf-text-secondary);
  min-width: 0;
}

.pub-avatar {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: rgba(255, 138, 61, 0.16);
  color: var(--lf-amber-strong);
  font-size: 12px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.go {
  font-size: 12px;
  font-weight: 600;
  color: var(--lf-text-muted);
  white-space: nowrap;
  flex-shrink: 0;
  transition: color 0.18s ease;
}

.item-card:hover .go {
  color: var(--lf-amber);
}
</style>
