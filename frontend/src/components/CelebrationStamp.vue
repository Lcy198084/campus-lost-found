<script setup lang="ts">
import { onUnmounted, watch } from 'vue'

const props = defineProps<{
  modelValue: boolean
  title?: string
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
}>()

let timer: number | undefined

function close() {
  emit('update:modelValue', false)
}

watch(
  () => props.modelValue,
  (visible) => {
    if (timer !== undefined) {
      window.clearTimeout(timer)
      timer = undefined
    }
    if (visible) {
      timer = window.setTimeout(() => {
        emit('update:modelValue', false)
        timer = undefined
      }, 2800)
    }
  },
)

onUnmounted(() => {
  if (timer !== undefined) {
    window.clearTimeout(timer)
  }
})
</script>

<template>
  <Teleport to="body">
    <Transition name="celebrate">
      <div v-if="modelValue" class="celebrate-mask" @click="close">
        <div class="celebrate-card" @click.stop>
          <span class="spark sp1"></span>
          <span class="spark sp2"></span>
          <span class="spark sp3"></span>
          <span class="spark sp4"></span>
          <span class="spark sp5"></span>
          <span class="spark sp6"></span>

          <div class="stamp">
            <span>物归原主</span>
          </div>
          <p v-if="title" class="celebrate-title">《{{ title }}》</p>
          <p class="celebrate-sub">又一件东西回家了 · 小守敬礼</p>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.celebrate-mask {
  position: fixed;
  inset: 0;
  z-index: 2000;
  background: rgba(4, 8, 18, 0.72);
  backdrop-filter: blur(3px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.celebrate-card {
  position: relative;
  min-width: 300px;
  max-width: 420px;
  padding: 40px 44px 30px;
  border-radius: 24px;
  background: linear-gradient(160deg, #17223c, #101829);
  border: 1px solid #2a3a60;
  box-shadow: 0 0 60px rgba(255, 180, 84, 0.16), var(--lf-shadow-lg);
  text-align: center;
  overflow: hidden;
}

.stamp {
  display: inline-block;
  padding: 10px 26px 8px 32px;
  border: 5px double #ff5d6c;
  border-radius: 14px;
  color: #ff5d6c;
  font-family: var(--lf-font-serif);
  font-size: 38px;
  font-weight: 900;
  letter-spacing: 8px;
  line-height: 1.2;
  transform: rotate(-10deg);
  text-shadow: 0 0 18px rgba(255, 93, 108, 0.4);
  animation: stamp-slam 0.55s cubic-bezier(0.2, 1.4, 0.4, 1) both;
}

@keyframes stamp-slam {
  0% {
    opacity: 0;
    transform: rotate(-10deg) scale(2.5);
  }
  65% {
    opacity: 1;
    transform: rotate(-10deg) scale(0.92);
  }
  100% {
    opacity: 1;
    transform: rotate(-10deg) scale(1);
  }
}

.celebrate-title {
  margin-top: 20px;
  font-size: 15px;
  font-weight: 700;
  color: var(--lf-text);
  word-break: break-word;
}

.celebrate-sub {
  margin-top: 6px;
  font-size: 12.5px;
  color: var(--lf-text-secondary);
  font-family: var(--lf-font-mono);
  letter-spacing: 0.04em;
}

.spark {
  position: absolute;
  width: 8px;
  height: 8px;
  border-radius: 2px;
  opacity: 0;
  animation: spark-fall 1.6s ease-out 0.25s forwards;
}

.sp1 {
  left: 14%;
  top: 16%;
  background: #ffb454;
  --dx: 26px;
  --rot: 120deg;
}

.sp2 {
  left: 82%;
  top: 12%;
  background: #6ee7f2;
  --dx: -22px;
  --rot: -140deg;
  animation-delay: 0.35s;
}

.sp3 {
  left: 24%;
  top: 6%;
  background: #ff5d6c;
  --dx: 14px;
  --rot: 90deg;
  animation-delay: 0.45s;
}

.sp4 {
  left: 70%;
  top: 22%;
  background: #ffb454;
  width: 6px;
  height: 6px;
  --dx: -26px;
  --rot: 160deg;
  animation-delay: 0.4s;
}

.sp5 {
  left: 88%;
  top: 62%;
  background: #a78bfa;
  --dx: 12px;
  --rot: -100deg;
  animation-delay: 0.5s;
}

.sp6 {
  left: 10%;
  top: 58%;
  background: #4ade80;
  width: 6px;
  height: 6px;
  --dx: -12px;
  --rot: 100deg;
  animation-delay: 0.55s;
}

@keyframes spark-fall {
  0% {
    opacity: 0;
    transform: translate(0, 0) rotate(0);
  }
  15% {
    opacity: 1;
  }
  100% {
    opacity: 0;
    transform: translate(var(--dx), 120px) rotate(var(--rot));
  }
}

.celebrate-enter-active {
  transition: opacity 0.22s ease;
}

.celebrate-leave-active {
  transition: opacity 0.3s ease;
}

.celebrate-enter-from,
.celebrate-leave-to {
  opacity: 0;
}
</style>
