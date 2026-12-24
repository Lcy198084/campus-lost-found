<script setup lang="ts">
withDefaults(
  defineProps<{
    pose?: 'wave' | 'search' | 'happy' | 'sleep' | 'oops' | 'box'
    float?: boolean
    ariaLabel?: string
  }>(),
  {
    pose: 'wave',
    float: true,
    ariaLabel: '喷火小火龙吉祥物',
  },
)
</script>

<template>
  <div
    class="mascot"
    :class="[`pose-${pose}`, { floating: float }]"
    role="img"
    :aria-label="ariaLabel"
  >
    <img class="dragon-img" src="/fire-dragon.png" alt="" draggable="false" />
    <span v-if="pose === 'sleep'" class="fx zzz">z Z</span>
    <span v-if="pose === 'happy'" class="fx spark">✦</span>
    <span v-if="pose === 'oops'" class="fx question">?</span>
    <span v-if="pose === 'search'" class="fx magnifier"></span>
  </div>
</template>

<style scoped>
.mascot {
  position: relative;
  width: 100%;
  display: block;
  line-height: 1;
  user-select: none;
}

.dragon-img {
  width: 100%;
  height: auto;
  display: block;
  filter: drop-shadow(0 12px 20px rgba(0, 0, 0, 0.4));
  transition: transform 0.2s ease;
}

.mascot.floating {
  animation: mascot-bob 4s ease-in-out infinite;
}

@keyframes mascot-bob {
  0%,
  100% {
    transform: translateY(0) rotate(-1deg);
  }
  50% {
    transform: translateY(-7px) rotate(1.2deg);
  }
}

.pose-sleep .dragon-img {
  filter: saturate(0.72) brightness(0.88) drop-shadow(0 12px 20px rgba(0, 0, 0, 0.4));
  transform: rotate(-4deg) scale(0.97);
}

.pose-search .dragon-img {
  transform: scale(0.96);
}

.pose-oops .dragon-img {
  transform: rotate(-3deg);
}

.fx {
  position: absolute;
  font-family: 'PingFang SC', 'Microsoft YaHei', system-ui, sans-serif;
  font-weight: 800;
  pointer-events: none;
}

.zzz {
  top: 2%;
  right: 4%;
  font-size: 1.5rem;
  color: #ffd166;
  letter-spacing: 0.08em;
  text-shadow: 0 2px 6px rgba(0, 0, 0, 0.4);
  animation: mascot-zzz 2.6s ease-in-out infinite;
}

@keyframes mascot-zzz {
  0%,
  100% {
    opacity: 0.9;
    transform: translateY(0);
  }
  50% {
    opacity: 0.5;
    transform: translateY(-4px);
  }
}

.spark {
  top: 4%;
  right: 10%;
  font-size: 1.6rem;
  color: #ffd166;
  text-shadow: 0 0 10px rgba(255, 209, 102, 0.7);
  animation: mascot-twinkle 2.2s ease-in-out infinite;
}

@keyframes mascot-twinkle {
  0%,
  100% {
    opacity: 1;
    transform: scale(1) rotate(0deg);
  }
  50% {
    opacity: 0.45;
    transform: scale(0.75) rotate(15deg);
  }
}

.question {
  top: 4%;
  right: 6%;
  font-size: 2rem;
  color: #ff5c35;
  text-shadow: 0 2px 6px rgba(0, 0, 0, 0.35);
  transform: rotate(-10deg);
}

.magnifier {
  right: 4%;
  bottom: 14%;
  width: 24%;
  aspect-ratio: 1;
  border-radius: 50%;
  border: 0.28rem solid #4a1f12;
  background: rgba(255, 243, 214, 0.45);
  box-shadow: inset 0 0 0 0.14rem rgba(255, 255, 255, 0.5);
  animation: mascot-glass 2.8s ease-in-out infinite;
}

.magnifier::after {
  content: '';
  position: absolute;
  right: -32%;
  bottom: -20%;
  width: 52%;
  height: 0.28rem;
  border-radius: 999px;
  background: #4a1f12;
  transform: rotate(42deg);
  transform-origin: left center;
}

@keyframes mascot-glass {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-4px);
  }
}
</style>
