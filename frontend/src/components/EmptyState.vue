<script setup lang="ts">
import MascotBot from './MascotBot.vue'

withDefaults(
  defineProps<{
    text?: string
    sub?: string
    pose?: 'wave' | 'search' | 'happy' | 'sleep' | 'oops' | 'box'
    size?: number
  }>(),
  {
    text: '这里空空的',
    sub: '',
    pose: 'sleep',
    size: 128,
  },
)
</script>

<template>
  <div class="empty-state">
    <div class="mascot-wrap" :style="{ width: `${size}px` }">
      <MascotBot :pose="pose" :float="false" />
    </div>
    <p class="empty-text">{{ text }}</p>
    <p v-if="sub" class="empty-sub">{{ sub }}</p>
    <div v-if="$slots.default" class="empty-action">
      <slot />
    </div>
  </div>
</template>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 36px 20px;
}

.mascot-wrap {
  max-width: 60%;
  margin-bottom: 8px;
  opacity: 0.95;
}

.empty-text {
  font-size: 15px;
  font-weight: 600;
  color: var(--lf-text-secondary);
}

.empty-sub {
  margin-top: 4px;
  font-size: 12.5px;
  color: var(--lf-text-muted);
  max-width: 380px;
}

.empty-action {
  margin-top: 16px;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: center;
}
</style>
