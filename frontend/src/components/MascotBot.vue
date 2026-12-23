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
    ariaLabel: '守夜小机器人小守',
  },
)
</script>

<template>
  <svg
    class="mascot"
    :class="[`pose-${pose}`, { floating: float }]"
    viewBox="0 0 200 256"
    role="img"
    :aria-label="ariaLabel"
  >
    <defs>
      <clipPath id="mb-visor">
        <rect x="54" y="60" width="92" height="52" rx="22" />
      </clipPath>
    </defs>

    <!-- box 姿态：箱子里的失物（在机器人后面） -->
    <g v-if="pose === 'box'">
      <g transform="rotate(-9 32 158)">
        <rect x="16" y="128" width="32" height="58" rx="10" fill="#BFD3FF" stroke="#1E2433" stroke-width="6" />
        <rect x="19" y="118" width="26" height="14" rx="6" fill="#FF5C35" stroke="#1E2433" stroke-width="5.5" />
      </g>
      <g transform="rotate(9 168 158)">
        <rect x="152" y="126" width="34" height="58" rx="8" fill="#FFB3CE" stroke="#1E2433" stroke-width="6" />
        <rect x="165" y="126" width="8" height="20" rx="3.5" fill="#2EC4A6" stroke="#1E2433" stroke-width="4" />
      </g>
    </g>

    <g :transform="pose === 'box' ? 'translate(100 0) scale(0.78) translate(-100 0)' : undefined">
      <!-- 环绕轨道 -->
      <ellipse
        class="orbit"
        cx="100"
        cy="130"
        rx="92"
        ry="30"
        fill="none"
        stroke="#45E3D3"
        stroke-width="2.5"
        stroke-dasharray="5 9"
        opacity="0.55"
      />

      <!-- 天线 -->
      <g class="antenna">
        <path d="M100 40 L 100 20" fill="none" stroke="#1E2433" stroke-width="6" stroke-linecap="round" />
        <circle cx="100" cy="14" r="9" fill="#FFB454" stroke="#1E2433" stroke-width="6" />
        <circle cx="97" cy="11" r="2.2" fill="#ffffff" opacity="0.85" />
      </g>

      <!-- 耳侧感应器 -->
      <circle cx="38" cy="88" r="11" fill="#FFB454" stroke="#1E2433" stroke-width="6" />
      <circle cx="162" cy="88" r="11" fill="#FFB454" stroke="#1E2433" stroke-width="6" />
      <circle cx="38" cy="88" r="3.2" fill="#FFE0D1" />
      <circle cx="162" cy="88" r="3.2" fill="#FFE0D1" />

      <!-- 手臂（位于身体后方） -->
      <g v-if="pose !== 'box'">
        <ellipse
          v-if="pose === 'wave' || pose === 'search' || pose === 'sleep' || pose === 'oops'"
          cx="48"
          cy="164"
          rx="12"
          ry="8.5"
          transform="rotate(22 48 164)"
          fill="#FBF8F1"
          stroke="#1E2433"
          stroke-width="6"
        />
        <ellipse
          v-if="pose === 'search' || pose === 'sleep' || pose === 'oops'"
          cx="152"
          cy="164"
          rx="12"
          ry="8.5"
          transform="rotate(-22 152 164)"
          fill="#FBF8F1"
          stroke="#1E2433"
          stroke-width="6"
        />
        <g v-if="pose === 'wave'" class="wave-arm">
          <ellipse
            cx="158"
            cy="134"
            rx="12.5"
            ry="8.5"
            transform="rotate(-55 158 134)"
            fill="#FBF8F1"
            stroke="#1E2433"
            stroke-width="6"
          />
        </g>
        <template v-if="pose === 'happy'">
          <g class="cheer-arm left">
            <ellipse
              cx="42"
              cy="132"
              rx="12.5"
              ry="8.5"
              transform="rotate(55 42 132)"
              fill="#FBF8F1"
              stroke="#1E2433"
              stroke-width="6"
            />
          </g>
          <g class="cheer-arm right">
            <ellipse
              cx="158"
              cy="132"
              rx="12.5"
              ry="8.5"
              transform="rotate(-55 158 132)"
              fill="#FBF8F1"
              stroke="#1E2433"
              stroke-width="6"
            />
          </g>
        </template>
      </g>

      <!-- 机身 -->
      <rect x="58" y="126" width="84" height="76" rx="32" fill="#EFEADF" stroke="#1E2433" stroke-width="7" />
      <!-- 胸前灯板 -->
      <rect x="76" y="148" width="48" height="30" rx="11" fill="#1E2637" />
      <path
        class="heart-led"
        d="M100 170 C 92 163 93.6 155.5 98.4 156.8 C 99.5 157.1 100 158.4 100 159.3 C 100 158.4 100.5 157.1 101.6 156.8 C 106.4 155.5 108 163 100 170 Z"
        fill="#FFB454"
      />
      <text x="100" y="194" text-anchor="middle" font-size="9.5" font-weight="700" letter-spacing="1.6" fill="#8E8A9E">
        NX-01
      </text>

      <!-- 头部 -->
      <rect x="40" y="36" width="120" height="100" rx="46" fill="#FBF8F1" stroke="#1E2433" stroke-width="7" />
      <path d="M60 58 C 68 48 83 43 97 43" fill="none" stroke="#ffffff" stroke-width="5" stroke-linecap="round" opacity="0.9" />

      <!-- 面罩 -->
      <rect x="54" y="60" width="92" height="52" rx="22" fill="#1E2637" />
      <rect x="56.5" y="62.5" width="87" height="47" rx="19.5" fill="none" stroke="#3A4660" stroke-width="2" />

      <!-- 普通 LED 眼睛 -->
      <template v-if="pose === 'wave' || pose === 'search' || pose === 'box'">
        <ellipse cx="80" cy="86" rx="13" ry="15" fill="#45E3D3" opacity="0.2" />
        <ellipse cx="120" cy="86" rx="13" ry="15" fill="#45E3D3" opacity="0.2" />
        <rect x="73" y="76" width="14" height="20" rx="7" fill="#5FF3E1" />
        <rect x="113" y="76" width="14" height="20" rx="7" fill="#5FF3E1" />
        <circle cx="77.5" cy="81" r="2" fill="#ffffff" />
        <circle cx="117.5" cy="81" r="2" fill="#ffffff" />
        <g v-if="pose === 'search'" clip-path="url(#mb-visor)">
          <rect class="scan-bar" x="58" y="64" width="9" height="44" rx="4.5" fill="#5FF3E1" opacity="0.38" />
        </g>
      </template>

      <!-- 欢呼表情 -->
      <template v-if="pose === 'happy'">
        <path d="M71 91 Q 80 80 89 91" fill="none" stroke="#45E3D3" stroke-width="13" stroke-linecap="round" opacity="0.25" />
        <path d="M111 91 Q 120 80 129 91" fill="none" stroke="#45E3D3" stroke-width="13" stroke-linecap="round" opacity="0.25" />
        <path d="M71 90 Q 80 79 89 90" fill="none" stroke="#5FF3E1" stroke-width="6.5" stroke-linecap="round" />
        <path d="M111 90 Q 120 79 129 90" fill="none" stroke="#5FF3E1" stroke-width="6.5" stroke-linecap="round" />
        <rect x="60" y="94" width="8" height="4" rx="2" fill="#FF7A9A" opacity="0.8" />
        <rect x="132" y="94" width="8" height="4" rx="2" fill="#FF7A9A" opacity="0.8" />
        <g transform="translate(30 56) scale(0.9)">
          <g class="sparkle s1">
            <path
              d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
              fill="#FFD23F"
              stroke="#1E2433"
              stroke-width="4.5"
              stroke-linejoin="round"
            />
          </g>
        </g>
        <g transform="translate(170 42) scale(0.7)">
          <g class="sparkle s2">
            <path
              d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
              fill="#5FF3E1"
              stroke="#1E2433"
              stroke-width="4.5"
              stroke-linejoin="round"
            />
          </g>
        </g>
      </template>

      <!-- 瞌睡表情 -->
      <template v-if="pose === 'sleep'">
        <path d="M72 87 L 88 87" fill="none" stroke="#5FF3E1" stroke-width="6" stroke-linecap="round" opacity="0.78" />
        <path d="M112 87 L 128 87" fill="none" stroke="#5FF3E1" stroke-width="6" stroke-linecap="round" opacity="0.78" />
        <g class="zzz">
          <text x="146" y="74" font-size="18" font-weight="800" fill="#1E2433">z</text>
          <text x="160" y="56" font-size="24" font-weight="800" fill="#1E2433">z</text>
          <text x="178" y="38" font-size="30" font-weight="800" fill="#FF5C35">Z</text>
        </g>
      </template>

      <!-- 疑惑表情 -->
      <template v-if="pose === 'oops'">
        <circle cx="80" cy="86" r="7" fill="#5FF3E1" />
        <circle cx="120" cy="86" r="7" fill="#5FF3E1" />
        <circle cx="77.5" cy="83.5" r="1.8" fill="#ffffff" />
        <circle cx="117.5" cy="83.5" r="1.8" fill="#ffffff" />
        <text x="14" y="82" font-size="42" font-weight="900" fill="#FF5C35" transform="rotate(-14 32 68)">?</text>
        <path d="M152 40 L 158 32 L 164 40" fill="none" stroke="#FFB454" stroke-width="5" stroke-linecap="round" stroke-linejoin="round" />
      </template>

      <!-- 放大镜（保留搜索姿态的识别度） -->
      <g v-if="pose === 'search'" class="glass">
        <path d="M158 138 L 186 164" fill="none" stroke="#1E2433" stroke-width="15" stroke-linecap="round" />
        <path d="M158 138 L 186 164" fill="none" stroke="#FF5C35" stroke-width="8" stroke-linecap="round" />
        <circle cx="136" cy="118" r="24" fill="#D6F0FF" fill-opacity="0.78" stroke="#1E2433" stroke-width="7" />
        <path d="M124 108 A 16 16 0 0 1 137 101" fill="none" stroke="#ffffff" stroke-width="4.5" stroke-linecap="round" />
      </g>

      <!-- 扫描波纹 -->
      <template v-if="pose === 'search'">
        <path class="radar r1" d="M28 72 A 24 24 0 0 0 28 108" fill="none" stroke="#45E3D3" stroke-width="5" stroke-linecap="round" />
        <path class="radar r2" d="M12 64 A 40 40 0 0 0 12 116" fill="none" stroke="#45E3D3" stroke-width="4.5" stroke-linecap="round" opacity="0.55" />
        <path class="radar r1" d="M172 72 A 24 24 0 0 1 172 108" fill="none" stroke="#45E3D3" stroke-width="5" stroke-linecap="round" />
        <path class="radar r2" d="M188 64 A 40 40 0 0 1 188 116" fill="none" stroke="#45E3D3" stroke-width="4.5" stroke-linecap="round" opacity="0.55" />
      </template>

      <!-- 悬浮推进器 -->
      <g class="thruster">
        <path d="M86 200 L 114 200 L 108 210 L 92 210 Z" fill="#C9CFDA" stroke="#1E2433" stroke-width="5" stroke-linejoin="round" />
        <ellipse cx="100" cy="216" rx="16" ry="5" fill="#5AD8FF" opacity="0.55" />
        <ellipse cx="100" cy="222" rx="8" ry="4" fill="#FFB38A" opacity="0.9" />
      </g>
    </g>

    <!-- box 正面 -->
    <g v-if="pose === 'box'">
      <rect x="32" y="180" width="136" height="22" rx="10" fill="#C79763" stroke="#1E2433" stroke-width="6.5" />
      <rect x="20" y="194" width="160" height="58" rx="12" fill="#EFC895" stroke="#1E2433" stroke-width="7" />
      <g transform="rotate(-3 100 220)">
        <rect x="68" y="206" width="64" height="28" rx="9" fill="#FFF8F1" stroke="#1E2433" stroke-width="4.5" />
        <text x="100" y="225" text-anchor="middle" font-size="14" font-weight="800" fill="#1E2433">招领处</text>
      </g>
    </g>
  </svg>
</template>

<style scoped>
.mascot {
  width: 100%;
  height: auto;
  display: block;
  overflow: visible;
}

.mascot text {
  font-family: 'PingFang SC', 'Microsoft YaHei', system-ui, sans-serif;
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

.orbit {
  animation: orbit-dash 7s linear infinite;
}

@keyframes orbit-dash {
  to {
    stroke-dashoffset: -84;
  }
}

.antenna {
  transform-box: fill-box;
  transform-origin: 50% 100%;
  animation: antenna-sway 3.2s ease-in-out infinite;
}

@keyframes antenna-sway {
  0%,
  100% {
    transform: rotate(-5deg);
  }
  50% {
    transform: rotate(5deg);
  }
}

.wave-arm {
  transform-box: fill-box;
  transform-origin: 10% 88%;
  animation: mascot-wave 2.4s ease-in-out infinite;
}

@keyframes mascot-wave {
  0%,
  100% {
    transform: rotate(0deg);
  }
  15%,
  55% {
    transform: rotate(-15deg);
  }
  35% {
    transform: rotate(5deg);
  }
}

.cheer-arm {
  transform-box: fill-box;
  animation: mascot-cheer-right 1.6s ease-in-out infinite;
}

.cheer-arm.left {
  transform-origin: 85% 80%;
  animation-name: mascot-cheer-left;
}

.cheer-arm.right {
  transform-origin: 15% 80%;
  animation-delay: 0.2s;
}

@keyframes mascot-cheer-left {
  0%,
  100% {
    transform: rotate(0deg);
  }
  50% {
    transform: rotate(10deg);
  }
}

@keyframes mascot-cheer-right {
  0%,
  100% {
    transform: rotate(0deg);
  }
  50% {
    transform: rotate(-10deg);
  }
}

.sparkle {
  transform-box: fill-box;
  transform-origin: center;
  animation: mascot-twinkle 2.2s ease-in-out infinite;
}

.sparkle.s2 {
  animation-delay: 0.6s;
}

@keyframes mascot-twinkle {
  0%,
  100% {
    opacity: 1;
    transform: scale(1);
  }
  50% {
    opacity: 0.5;
    transform: scale(0.8);
  }
}

.zzz {
  animation: mascot-zzz 2.6s ease-in-out infinite;
}

@keyframes mascot-zzz {
  0%,
  100% {
    opacity: 0.9;
    transform: translateY(0);
  }
  50% {
    opacity: 0.55;
    transform: translateY(-4px);
  }
}

.glass {
  animation: mascot-glass 2.8s ease-in-out infinite;
}

@keyframes mascot-glass {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-5px);
  }
}

.scan-bar {
  animation: visor-scan 2.2s ease-in-out infinite alternate;
}

@keyframes visor-scan {
  from {
    transform: translateX(0);
  }
  to {
    transform: translateX(76px);
  }
}

.radar {
  animation: radar-pulse 1.8s ease-in-out infinite;
}

.radar.r2 {
  animation-delay: 0.5s;
}

@keyframes radar-pulse {
  0%,
  100% {
    opacity: 0.25;
  }
  50% {
    opacity: 1;
  }
}

.heart-led {
  animation: heart-beat 1.8s ease-in-out infinite;
  transform-box: fill-box;
  transform-origin: center;
}

@keyframes heart-beat {
  0%,
  100% {
    transform: scale(1);
  }
  20% {
    transform: scale(1.18);
  }
  40% {
    transform: scale(1);
  }
}

.thruster {
  animation: thruster-flicker 1.1s ease-in-out infinite;
}

@keyframes thruster-flicker {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.72;
  }
}
</style>
