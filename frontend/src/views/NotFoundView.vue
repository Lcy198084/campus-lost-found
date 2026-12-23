<script setup lang="ts">
import { useRouter } from 'vue-router'
import EmptyState from '../components/EmptyState.vue'

const router = useRouter()
</script>

<template>
  <div class="not-found">
    <div class="nf-card panel">
      <span class="nf-code mono">ERROR 404 · PAGE NOT FOUND</span>
      <EmptyState
        text="这条帖子被夜风卷走了"
        sub="你要找的页面不存在，可能被删除了，也可能是地址写错了"
        pose="oops"
        :size="150"
      >
        <el-button type="primary" @click="router.push('/')">回守夜大厅</el-button>
        <el-button @click="router.push('/lost-items')">去招领处翻翻</el-button>
      </EmptyState>
      <p class="nf-quote serif">「找不到东西的时候，先别慌。」<span class="mono">— 值班员 萤</span></p>
    </div>
  </div>
</template>

<style scoped>
.not-found {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}

.nf-card {
  width: 100%;
  max-width: 560px;
  padding: 28px 30px 26px;
  text-align: center;
  background: linear-gradient(170deg, #131c31, #0e1628);
}

.nf-code {
  display: inline-block;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.16em;
  color: var(--lf-amber);
  border: 1px solid rgba(255, 180, 84, 0.35);
  background: var(--lf-amber-soft);
  border-radius: 999px;
  padding: 4px 14px;
}

.nf-quote {
  margin-top: 10px;
  padding-top: 16px;
  border-top: 1px dashed var(--lf-border);
  font-size: 14px;
  color: #c7d2e6;
  letter-spacing: 0.02em;
}

.nf-quote span {
  display: block;
  margin-top: 4px;
  font-size: 10.5px;
  color: var(--lf-text-muted);
  letter-spacing: 0.05em;
}
</style>
