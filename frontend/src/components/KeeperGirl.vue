<script setup lang="ts">
withDefaults(
  defineProps<{
    float?: boolean
    ariaLabel?: string
  }>(),
  {
    float: true,
    ariaLabel: '守夜人招领处的值班学姐萤，手提一盏暖光提灯',
  },
)
</script>

<template>
  <svg
    class="keeper"
    :class="{ floating: float }"
    viewBox="0 0 240 292"
    role="img"
    :aria-label="ariaLabel"
  >
    <!-- 提灯光晕 -->
    <circle cx="196" cy="216" r="58" fill="#FFB454" opacity="0.1" />
    <circle cx="196" cy="216" r="36" fill="#FFB454" opacity="0.14" />

    <!-- 星屑 -->
    <g transform="translate(34 54) scale(0.8)">
      <g class="spark s1">
        <path
          d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
          fill="#6EE7F2"
          stroke="#0C1220"
          stroke-width="4"
          stroke-linejoin="round"
        />
      </g>
    </g>
    <g transform="translate(212 92) scale(0.7)">
      <g class="spark s2">
        <path
          d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
          fill="#FFB454"
          stroke="#0C1220"
          stroke-width="4"
          stroke-linejoin="round"
        />
      </g>
    </g>
    <g transform="translate(26 150) scale(0.55)">
      <g class="spark s3">
        <path
          d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
          fill="#FFB454"
          stroke="#0C1220"
          stroke-width="4.5"
          stroke-linejoin="round"
        />
      </g>
    </g>

    <!-- 后发 -->
    <ellipse cx="104" cy="102" rx="64" ry="62" fill="#2A3A6B" stroke="#0C1220" stroke-width="6.5" />

    <!-- 斗篷身体 -->
    <path
      d="M60 180 C 66 158 84 150 104 150 C 124 150 142 158 148 180 L 158 250 C 158 260 150 265 140 265 L 68 265 C 58 265 50 260 50 250 Z"
      fill="#1C2747"
      stroke="#0C1220"
      stroke-width="6.5"
      stroke-linejoin="round"
    />
    <!-- 靴子 -->
    <rect x="76" y="262" width="24" height="22" rx="9" fill="#2E3D6B" stroke="#0C1220" stroke-width="6" />
    <rect x="110" y="262" width="24" height="22" rx="9" fill="#2E3D6B" stroke="#0C1220" stroke-width="6" />

    <!-- 左臂（垂放） -->
    <ellipse
      cx="52"
      cy="220"
      rx="13"
      ry="27"
      transform="rotate(8 52 220)"
      fill="#1C2747"
      stroke="#0C1220"
      stroke-width="6"
    />
    <ellipse cx="53" cy="210" rx="11" ry="6.5" fill="#FFB454" stroke="#0C1220" stroke-width="4.5" />
    <circle cx="50" cy="248" r="9" fill="#FBE9D6" stroke="#0C1220" stroke-width="6" />

    <!-- 右臂（举灯） -->
    <ellipse
      cx="170"
      cy="190"
      rx="13"
      ry="28"
      transform="rotate(48 170 190)"
      fill="#1C2747"
      stroke="#0C1220"
      stroke-width="6"
    />
    <circle cx="188" cy="170" r="9.5" fill="#FBE9D6" stroke="#0C1220" stroke-width="6" />

    <!-- 提灯 -->
    <g class="lantern">
      <path d="M194 180 L 196 190" fill="none" stroke="#0C1220" stroke-width="4.5" stroke-linecap="round" />
      <path d="M186 194 Q 196 180 206 194" fill="none" stroke="#0C1220" stroke-width="5" stroke-linecap="round" />
      <path
        d="M178 198 L 214 198 L 206 206 L 186 206 Z"
        fill="#2E3D6B"
        stroke="#0C1220"
        stroke-width="5"
        stroke-linejoin="round"
      />
      <rect x="184" y="206" width="24" height="34" rx="9" fill="#FFE2A6" stroke="#0C1220" stroke-width="5.5" />
      <path
        d="M196 211 C 201 218 204 222 204 227 C 204 233 200 236 196 236 C 192 236 188 233 188 227 C 188 222 191 218 196 211 Z"
        fill="#FFB454"
      />
      <ellipse cx="206" cy="224" rx="3.4" ry="8" fill="#FFD98A" opacity="0.8" />
      <rect x="186" y="240" width="20" height="8" rx="3.5" fill="#2E3D6B" stroke="#0C1220" stroke-width="5" />
    </g>

    <!-- 脸 -->
    <ellipse cx="104" cy="102" rx="47" ry="45" fill="#FBE9D6" stroke="#0C1220" stroke-width="6.5" />

    <!-- 刘海 -->
    <path
      d="M58 96 C 62 60 84 44 104 44 C 128 44 148 62 150 94 C 136 78 122 74 114 82 C 102 72 84 78 58 96 Z"
      fill="#2A3A6B"
      stroke="#0C1220"
      stroke-width="6.5"
      stroke-linejoin="round"
    />
    <!-- 刘海高光 -->
    <path d="M84 62 C 92 56 102 54 112 56" fill="none" stroke="#4A5FA0" stroke-width="4.5" stroke-linecap="round" />

    <!-- 两侧发束 -->
    <path
      d="M60 88 C 46 108 46 136 56 154 C 60 136 62 112 70 98 Z"
      fill="#2A3A6B"
      stroke="#0C1220"
      stroke-width="6"
      stroke-linejoin="round"
    />
    <path
      d="M148 88 C 162 108 162 136 152 154 C 148 136 146 112 138 98 Z"
      fill="#2A3A6B"
      stroke="#0C1220"
      stroke-width="6"
      stroke-linejoin="round"
    />

    <!-- 星星发卡 -->
    <g transform="translate(142 64) scale(0.85)">
      <path
        d="M0 -12 L3.2 -3.2 L12 0 L3.2 3.2 L0 12 L-3.2 3.2 L-12 0 L-3.2 -3.2 Z"
        fill="#FFB454"
        stroke="#0C1220"
        stroke-width="4.5"
        stroke-linejoin="round"
      />
    </g>

    <!-- 腮红 -->
    <ellipse cx="73" cy="123" rx="8.5" ry="4.5" fill="#FF8FA8" opacity="0.55" />
    <ellipse cx="135" cy="123" rx="8.5" ry="4.5" fill="#FF8FA8" opacity="0.55" />

    <!-- 眼睛 -->
    <ellipse cx="88" cy="108" rx="11" ry="13" fill="#FFC46E" stroke="#0C1220" stroke-width="5" />
    <ellipse cx="120" cy="108" rx="11" ry="13" fill="#FFC46E" stroke="#0C1220" stroke-width="5" />
    <ellipse cx="88" cy="109" rx="5" ry="6.5" fill="#1B2544" />
    <ellipse cx="120" cy="109" rx="5" ry="6.5" fill="#1B2544" />
    <circle cx="84.5" cy="103.5" r="3" fill="#ffffff" />
    <circle cx="116.5" cy="103.5" r="3" fill="#ffffff" />
    <circle cx="91" cy="113.5" r="1.5" fill="#ffffff" opacity="0.85" />
    <circle cx="123" cy="113.5" r="1.5" fill="#ffffff" opacity="0.85" />

    <!-- 嘴巴 -->
    <path d="M98 130 Q 104 135 110 130" fill="none" stroke="#0C1220" stroke-width="4.5" stroke-linecap="round" />

    <!-- 围巾 -->
    <path
      d="M68 164 C 80 178 128 178 140 164 C 148 172 148 184 138 190 C 118 200 90 200 70 190 C 60 184 60 172 68 164 Z"
      fill="#FF9A4D"
      stroke="#0C1220"
      stroke-width="6"
      stroke-linejoin="round"
    />
    <path
      d="M132 188 L 148 222 L 130 226 L 120 192 Z"
      fill="#FF9A4D"
      stroke="#0C1220"
      stroke-width="6"
      stroke-linejoin="round"
    />
  </svg>
</template>

<style scoped>
.keeper {
  width: 100%;
  height: auto;
  display: block;
  overflow: visible;
}

.keeper.floating {
  animation: keeper-bob 4.6s ease-in-out infinite;
}

@keyframes keeper-bob {
  0%,
  100% {
    transform: translateY(0) rotate(-0.8deg);
  }
  50% {
    transform: translateY(-7px) rotate(0.8deg);
  }
}

.lantern {
  transform-box: fill-box;
  transform-origin: 50% 0%;
  animation: lantern-sway 3.6s ease-in-out infinite;
}

@keyframes lantern-sway {
  0%,
  100% {
    transform: rotate(-3deg);
  }
  50% {
    transform: rotate(3deg);
  }
}

.spark {
  transform-box: fill-box;
  transform-origin: center;
  animation: keeper-twinkle 2.6s ease-in-out infinite;
}

.spark.s2 {
  animation-delay: 0.6s;
}

.spark.s3 {
  animation-delay: 1.2s;
}

@keyframes keeper-twinkle {
  0%,
  100% {
    opacity: 1;
    transform: scale(1);
  }
  50% {
    opacity: 0.45;
    transform: scale(0.78);
  }
}
</style>
