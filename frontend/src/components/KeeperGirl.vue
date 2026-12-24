<script setup lang="ts">
withDefaults(
  defineProps<{
    float?: boolean
    ariaLabel?: string
  }>(),
  {
    float: true,
    ariaLabel: '小火龙招领处的值班小火龙，一只正在喷火的红色幼龙',
  },
)
</script>

<template>
  <div class="keeper" :class="{ floating: float }" role="img" :aria-label="ariaLabel">
    <img class="keeper-img" src="/fire-dragon.png" alt="" draggable="false" />
  </div>
</template>

<style scoped>
.keeper {
  position: relative;
  width: 100%;
  display: block;
  line-height: 1;
  user-select: none;
}

.keeper-img {
  width: 100%;
  height: auto;
  display: block;
  filter: drop-shadow(0 22px 34px rgba(0, 0, 0, 0.5));
}

.keeper.floating {
  animation: keeper-bob 5.4s ease-in-out infinite;
}

@keyframes keeper-bob {
  0%,
  100% {
    transform: translateY(0) rotate(-0.6deg);
  }
  50% {
    transform: translateY(-8px) rotate(0.8deg);
  }
}
</style>
