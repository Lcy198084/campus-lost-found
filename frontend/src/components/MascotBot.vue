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
  <svg
    class="mascot"
    :class="[`pose-${pose}`, { floating: float }]"
    viewBox="0 0 200 256"
    role="img"
    :aria-label="ariaLabel"
  >
    <g v-if="pose === 'box'">
      <g transform="rotate(-9 32 158)">
        <rect x="16" y="128" width="32" height="58" rx="10" fill="#FFD9A6" stroke="#4a1f12" stroke-width="6" />
        <rect x="19" y="118" width="26" height="14" rx="6" fill="#FF6B35" stroke="#4a1f12" stroke-width="5.5" />
      </g>
      <g transform="rotate(9 168 158)">
        <rect x="152" y="126" width="34" height="58" rx="8" fill="#FFB38A" stroke="#4a1f12" stroke-width="6" />
        <rect x="165" y="126" width="8" height="20" rx="3.5" fill="#FFD166" stroke="#4a1f12" stroke-width="4" />
      </g>
    </g>

    <g :transform="pose === 'box' ? 'translate(100 0) scale(0.78) translate(-100 0)' : undefined">
      <!-- 长尾巴与尾焰 -->
      <path
        d="M122 184 C154 204 184 194 174 166"
        fill="none"
        stroke="#4a1f12"
        stroke-width="25"
        stroke-linecap="round"
      />
      <path
        d="M122 184 C154 204 184 194 174 166"
        fill="none"
        stroke="#FF8B42"
        stroke-width="15"
        stroke-linecap="round"
      />
      <g class="tail-flame">
        <path
          d="M172 132 C183 143 192 154 189 167 C187 179 178 186 169 185 C158 184 150 175 152 163 C154 151 165 143 172 132 Z"
          fill="#FF5C2E"
          stroke="#4a1f12"
          stroke-width="5"
          stroke-linejoin="round"
        />
        <path
          d="M171 150 C178 157 181 164 179 172 C177 179 171 181 167 178 C162 174 162 166 165 160 C167 156 169 153 171 150 Z"
          fill="#FF9A3D"
        />
        <path
          d="M170 163 C174 168 175 173 173 176 C170 179 166 177 166 173 C166 170 168 166 170 163 Z"
          fill="#FFE08A"
        />
      </g>

      <!-- 短胳膊 -->
      <g v-if="pose !== 'box'">
        <ellipse
          v-if="pose !== 'wave' && pose !== 'happy'"
          cx="64"
          cy="164"
          rx="10"
          ry="17"
          transform="rotate(18 64 164)"
          fill="#FF8B42"
          stroke="#4a1f12"
          stroke-width="5.5"
        />
        <ellipse
          v-if="pose === 'search' || pose === 'sleep' || pose === 'oops'"
          cx="136"
          cy="164"
          rx="10"
          ry="17"
          transform="rotate(-18 136 164)"
          fill="#FF8B42"
          stroke="#4a1f12"
          stroke-width="5.5"
        />
        <g v-if="pose === 'wave'" class="wave-arm">
          <ellipse
            cx="142"
            cy="146"
            rx="10"
            ry="19"
            transform="rotate(38 142 146)"
            fill="#FF8B42"
            stroke="#4a1f12"
            stroke-width="5.5"
          />
        </g>
        <g v-if="pose === 'wave'">
          <ellipse
            cx="64"
            cy="164"
            rx="10"
            ry="17"
            transform="rotate(18 64 164)"
            fill="#FF8B42"
            stroke="#4a1f12"
            stroke-width="5.5"
          />
        </g>
        <template v-if="pose === 'happy'">
          <g class="cheer-arm left">
            <ellipse
              cx="58"
              cy="142"
              rx="10"
              ry="19"
              transform="rotate(-42 58 142)"
              fill="#FF8B42"
              stroke="#4a1f12"
              stroke-width="5.5"
            />
          </g>
          <g class="cheer-arm right">
            <ellipse
              cx="142"
              cy="142"
              rx="10"
              ry="19"
              transform="rotate(42 142 142)"
              fill="#FF8B42"
              stroke="#4a1f12"
              stroke-width="5.5"
            />
          </g>
        </template>
      </g>

      <!-- 圆润的身体 -->
      <path
        d="M100 120 C124 120 138 138 139 166 C140 190 124 206 100 206 C76 206 60 190 61 166 C62 138 76 120 100 120 Z"
        fill="#FF8B42"
        stroke="#4a1f12"
        stroke-width="6.5"
        stroke-linejoin="round"
      />
      <ellipse cx="100" cy="170" rx="23" ry="27" fill="#FFE1B0" />
      <path d="M88 180 Q100 187 112 180" fill="none" stroke="#E8A05A" stroke-width="3.2" stroke-linecap="round" opacity="0.7" />

      <!-- 短腿与脚趾 -->
      <path
        d="M74 194 C68 202 70 212 80 213 C90 214 96 208 96 200 Z"
        fill="#FF8B42"
        stroke="#4a1f12"
        stroke-width="5.5"
        stroke-linejoin="round"
      />
      <path
        d="M126 194 C132 202 130 212 120 213 C110 214 104 208 104 200 Z"
        fill="#FF8B42"
        stroke="#4a1f12"
        stroke-width="5.5"
        stroke-linejoin="round"
      />
      <path d="M76 208 L78 213 L82 209 Z" fill="#FFF3DC" />
      <path d="M84 209 L86 214 L90 210 Z" fill="#FFF3DC" />
      <path d="M124 208 L122 213 L118 209 Z" fill="#FFF3DC" />
      <path d="M116 209 L114 214 L110 210 Z" fill="#FFF3DC" />

      <!-- 小角 -->
      <path
        d="M68 46 C60 34 58 23 63 14 C73 21 81 31 85 43 Z"
        fill="#FFD98A"
        stroke="#4a1f12"
        stroke-width="5"
        stroke-linejoin="round"
      />
      <path
        d="M132 46 C140 34 142 23 137 14 C127 21 119 31 115 43 Z"
        fill="#FFD98A"
        stroke="#4a1f12"
        stroke-width="5"
        stroke-linejoin="round"
      />

      <!-- 圆圆的大脑袋 -->
      <ellipse cx="100" cy="79" rx="49" ry="43" fill="#FF8B42" stroke="#4a1f12" stroke-width="6.5" />
      <path d="M68 52 C76 46 86 43 95 42" fill="none" stroke="#FFD9A6" stroke-width="4.2" stroke-linecap="round" opacity="0.65" />

      <!-- 吻部 -->
      <ellipse cx="100" cy="95" rx="22" ry="14" fill="#FF9A4D" />
      <ellipse cx="92" cy="90" rx="2.4" ry="2.8" fill="#4a1f12" />
      <ellipse cx="108" cy="90" rx="2.4" ry="2.8" fill="#4a1f12" />

      <!-- 默认大圆眼 -->
      <template v-if="pose === 'wave' || pose === 'search' || pose === 'box'">
        <circle cx="78" cy="80" r="12.5" fill="#FFD23F" stroke="#4a1f12" stroke-width="4.5" />
        <circle cx="122" cy="80" r="12.5" fill="#FFD23F" stroke="#4a1f12" stroke-width="4.5" />
        <circle cx="78" cy="81" r="6.5" fill="#32110A" />
        <circle cx="122" cy="81" r="6.5" fill="#32110A" />
        <circle cx="74.5" cy="77" r="3" fill="#FFF8E7" />
        <circle cx="118.5" cy="77" r="3" fill="#FFF8E7" />
      </template>

      <!-- 开心大圆弯眼 -->
      <template v-if="pose === 'happy'">
        <path d="M67 84 Q78 69 89 84" fill="none" stroke="#4a1f12" stroke-width="6" stroke-linecap="round" />
        <path d="M111 84 Q122 69 133 84" fill="none" stroke="#4a1f12" stroke-width="6" stroke-linecap="round" />
        <circle cx="66" cy="96" r="6" fill="#FF5C5C" opacity="0.35" />
        <circle cx="134" cy="96" r="6" fill="#FF5C5C" opacity="0.35" />
        <g transform="translate(26 48) scale(0.88)">
          <g class="sparkle s1">
            <path
              d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
              fill="#FFD166"
              stroke="#4a1f12"
              stroke-width="4.5"
              stroke-linejoin="round"
            />
          </g>
        </g>
        <g transform="translate(174 42) scale(0.68)">
          <g class="sparkle s2">
            <path
              d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
              fill="#FF8B42"
              stroke="#4a1f12"
              stroke-width="4.5"
              stroke-linejoin="round"
            />
          </g>
        </g>
      </template>

      <!-- 瞌睡 -->
      <template v-if="pose === 'sleep'">
        <path d="M68 82 Q78 89 88 82" fill="none" stroke="#4a1f12" stroke-width="5" stroke-linecap="round" />
        <path d="M112 82 Q122 89 132 82" fill="none" stroke="#4a1f12" stroke-width="5" stroke-linecap="round" />
        <path d="M94 103 Q100 107 106 103" fill="none" stroke="#4a1f12" stroke-width="3.5" stroke-linecap="round" />
        <g class="zzz">
          <text x="148" y="76" font-size="18" font-weight="800" fill="#FFB066">z</text>
          <text x="161" y="58" font-size="24" font-weight="800" fill="#FF8A3D">z</text>
          <text x="177" y="40" font-size="30" font-weight="800" fill="#FF5C35">Z</text>
        </g>
      </template>

      <!-- 疑惑 -->
      <template v-if="pose === 'oops'">
        <circle cx="78" cy="80" r="12" fill="#FFD23F" stroke="#4a1f12" stroke-width="4.5" />
        <circle cx="122" cy="80" r="12" fill="#FFD23F" stroke="#4a1f12" stroke-width="4.5" />
        <circle cx="78" cy="81" r="4.5" fill="#32110A" />
        <circle cx="122" cy="81" r="4.5" fill="#32110A" />
        <circle cx="75.5" cy="77.5" r="2.4" fill="#FFF8E7" />
        <circle cx="119.5" cy="77.5" r="2.4" fill="#FFF8E7" />
        <ellipse cx="100" cy="104" rx="6" ry="7" fill="#7A2315" stroke="#4a1f12" stroke-width="3" />
        <text x="10" y="86" font-size="42" font-weight="900" fill="#FF5C35" transform="rotate(-14 28 70)">?</text>
      </template>

      <!-- 笑嘴与小龙牙 -->
      <template v-if="pose === 'wave' || pose === 'search' || pose === 'box' || pose === 'happy'">
        <path d="M88 100 Q100 115 112 100 Z" fill="#7A2315" stroke="#4a1f12" stroke-width="3.5" stroke-linejoin="round" />
        <ellipse cx="100" cy="111" rx="6.5" ry="3.2" fill="#FF6B6B" />
        <path d="M91 101 L94 106 L97 101 Z" fill="#FFF8E7" />
        <path d="M103 101 L106 106 L109 101 Z" fill="#FFF8E7" />
      </template>

      <!-- 喷出的小火苗 -->
      <g v-if="pose === 'wave' || pose === 'happy'" class="fire-puff">
        <path
          d="M118 98 C128 90 140 94 148 84 C151 95 144 104 134 104 C141 110 135 120 123 117 C126 111 121 106 118 98 Z"
          fill="#FF8A3D"
          stroke="#4a1f12"
          stroke-width="4.5"
          stroke-linejoin="round"
        />
        <path
          d="M127 100 C133 97 139 97 143 92 C143 99 139 104 132 104 C135 108 131 112 126 111 C127 107 125 104 127 100 Z"
          fill="#FFD166"
        />
      </g>

      <!-- 放大镜 -->
      <g v-if="pose === 'search'" class="glass">
        <path d="M152 140 L 182 166" fill="none" stroke="#4a1f12" stroke-width="15" stroke-linecap="round" />
        <path d="M152 140 L 182 166" fill="none" stroke="#FF8A3D" stroke-width="8" stroke-linecap="round" />
        <circle cx="130" cy="120" r="23" fill="#FFF3D6" fill-opacity="0.85" stroke="#4a1f12" stroke-width="7" />
        <path d="M118 110 A 15 15 0 0 1 131 103" fill="none" stroke="#ffffff" stroke-width="4.5" stroke-linecap="round" />
      </g>
    </g>

    <g v-if="pose === 'box'">
      <rect x="32" y="180" width="136" height="22" rx="10" fill="#D9A066" stroke="#4a1f12" stroke-width="6.5" />
      <rect x="20" y="194" width="160" height="58" rx="12" fill="#F5D3A3" stroke="#4a1f12" stroke-width="7" />
      <g transform="rotate(-3 100 220)">
        <rect x="68" y="206" width="64" height="28" rx="9" fill="#FFF8F1" stroke="#4a1f12" stroke-width="4.5" />
        <text x="100" y="225" text-anchor="middle" font-size="14" font-weight="800" fill="#4a1f12">招领处</text>
      </g>
      <ellipse cx="72" cy="194" rx="8" ry="6" fill="#FF8B42" stroke="#4a1f12" stroke-width="4" />
      <ellipse cx="128" cy="194" rx="8" ry="6" fill="#FF8B42" stroke="#4a1f12" stroke-width="4" />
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

.tail-flame {
  transform-box: fill-box;
  transform-origin: 50% 100%;
  animation: flame-flicker 1.6s ease-in-out infinite;
}

@keyframes flame-flicker {
  0%,
  100% {
    transform: scale(1) rotate(-2deg);
  }
  50% {
    transform: scale(1.08, 0.94) rotate(3deg);
  }
}

.wave-arm {
  transform-box: fill-box;
  transform-origin: 20% 85%;
  animation: mascot-wave 2.4s ease-in-out infinite;
}

@keyframes mascot-wave {
  0%,
  100% {
    transform: rotate(0deg);
  }
  15%,
  55% {
    transform: rotate(-16deg);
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

.fire-puff {
  transform-box: fill-box;
  transform-origin: 0% 60%;
  animation: puff-flicker 1.7s ease-in-out infinite;
}

@keyframes puff-flicker {
  0%,
  100% {
    transform: scale(1) rotate(0deg);
  }
  50% {
    transform: scale(1.08, 0.94) rotate(-3deg);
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
</style>
