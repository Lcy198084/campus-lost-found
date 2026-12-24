<script setup lang="ts">
import { useRouter } from 'vue-router'

defineProps<{ modelValue: boolean }>()
const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()
const router = useRouter()

function close() {
  emit('update:modelValue', false)
}

function go(path: string) {
  close()
  router.push(path)
}
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    width="min(680px, 94vw)"
    :close-on-click-modal="true"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <template #header>
      <div class="guide-head">
        <span class="mono kicker">[ 新手指引 · WELCOME ]</span>
        <h2 class="serif">欢迎来到小火龙招领处</h2>
        <p>三步就能在这里找到失物或把东西还给失主</p>
      </div>
    </template>

    <div class="guide-cards">
      <div class="guide-card">
        <span class="step mono">01</span>
        <h3>我丢了东西</h3>
        <p>发一张寻物悬赏，写清颜色、地点和特征，小火龙几秒内帮你翻相似失物。</p>
        <el-button size="small" @click="go('/seek-posts/new')">去发寻物启事</el-button>
      </div>
      <div class="guide-card">
        <span class="step mono">02</span>
        <h3>我捡到东西</h3>
        <p>登记到招领处，写清拾取地点和物品特征，系统会自动推荐给正在寻找的人。</p>
        <el-button size="small" @click="go('/lost-items/new')">去登记失物</el-button>
      </div>
      <div class="guide-card">
        <span class="step mono">03</span>
        <h3>找人问一问</h3>
        <p>看到线索可以直接私信发布者核验，确认后在站内私聊约定领取方式。</p>
        <el-button size="small" @click="go('/search')">先去搜一搜</el-button>
      </div>
    </div>

    <template #footer>
      <div class="guide-foot">
        <span class="mono hint">之后可在头像菜单里重新打开本指引</span>
        <el-button type="primary" @click="close">知道了</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<style scoped>
.guide-head {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.kicker {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: var(--lf-amber);
}

.guide-head h2 {
  margin: 0;
  font-size: 22px;
  color: var(--lf-text);
}

.guide-head p {
  margin: 0;
  font-size: 13px;
  color: var(--lf-text-secondary);
}

.guide-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 6px;
}

.guide-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 14px;
  border-radius: 12px;
  background: #1e120f;
  border: 1px solid var(--lf-border);
}

.step {
  font-size: 11px;
  color: var(--lf-amber-strong);
  letter-spacing: 0.08em;
}

.guide-card h3 {
  margin: 0;
  font-size: 15px;
  color: var(--lf-text);
}

.guide-card p {
  margin: 0;
  flex: 1;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--lf-text-secondary);
}

.guide-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
}

.hint {
  font-size: 11.5px;
  color: var(--lf-text-muted);
}

@media (max-width: 640px) {
  .guide-cards {
    grid-template-columns: 1fr;
  }
}
</style>
