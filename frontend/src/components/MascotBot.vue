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
    ariaLabel: '小火龙吉祥物',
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
        <rect x="16" y="128" width="32" height="58" rx="10" fill="#FFD9A6" stroke="#3a1c12" stroke-width="6" />
        <rect x="19" y="118" width="26" height="14" rx="6" fill="#FF6B35" stroke="#3a1c12" stroke-width="5.5" />
      </g>
      <g transform="rotate(9 168 158)">
        <rect x="152" y="126" width="34" height="58" rx="8" fill="#FFB38A" stroke="#3a1c12" stroke-width="6" />
        <rect x="165" y="126" width="8" height="20" rx="3.5" fill="#FFD166" stroke="#3a1c12" stroke-width="4" />
      </g>
    </g>

    <g :transform="pose === 'box' ? 'translate(100 0) scale(0.78) translate(-100 0)' : undefined">
      <ellipse
        class="orbit"
        cx="100"
        cy="136"
        rx="92"
        ry="30"
        fill="none"
        stroke="#FF9A4D"
        stroke-width="2.5"
        stroke-dasharray="5 9"
        opacity="0.5"
      />

      <g class="tail">
        <path
          d="M132 186 C164 212 182 196 172 174"
          fill="none"
          stroke="#3a1c12"
          stroke-width="20"
          stroke-linecap="round"
        />
        <path
          d="M132 186 C164 212 182 196 172 174"
          fill="none"
          stroke="#FF8A3D"
          stroke-width="10"
          stroke-linecap="round"
        />
        <g class="tail-flame">
          <path
            d="M172 164 C182 174 186 182 178 190 C172 196 164 192 164 184 C164 176 168 170 172 164 Z"
            fill="#FF5C35"
            stroke="#3a1c12"
            stroke-width="4.5"
            stroke-linejoin="round"
          />
          <path
            d="M172 173 C177 178 178 183 174 186 C170 188 168 186 168 182 C168 179 170 176 172 173 Z"
            fill="#FFD166"
          />
        </g>
      </g>

      <g class="wings">
        <path
          d="M64 136 C28 112 14 88 24 78 C36 84 46 98 52 106 C50 92 54 80 62 74 C70 88 72 108 74 126 Z"
          fill="#FF6B35"
          stroke="#3a1c12"
          stroke-width="5"
          stroke-linejoin="round"
        />
        <path
          d="M136 136 C172 112 186 88 176 78 C164 84 154 98 148 106 C150 92 146 80 138 74 C130 88 128 108 126 126 Z"
          fill="#FF6B35"
          stroke="#3a1c12"
          stroke-width="5"
          stroke-linejoin="round"
        />
      </g>

      <g v-if="pose !== 'box'">
        <ellipse
          v-if="pose === 'wave' || pose === 'search' || pose === 'sleep' || pose === 'oops'"
          cx="56"
          cy="170"
          rx="12"
          ry="8.5"
          transform="rotate(22 56 170)"
          fill="#FF8A3D"
          stroke="#3a1c12"
          stroke-width="5.5"
        />
        <ellipse
          v-if="pose === 'search' || pose === 'sleep' || pose === 'oops'"
          cx="144"
          cy="170"
          rx="12"
          ry="8.5"
          transform="rotate(-22 144 170)"
          fill="#FF8A3D"
          stroke="#3a1c12"
          stroke-width="5.5"
        />
        <g v-if="pose === 'wave'" class="wave-arm">
          <ellipse
            cx="152"
            cy="144"
            rx="12.5"
            ry="8.5"
            transform="rotate(-55 152 144)"
            fill="#FF8A3D"
            stroke="#3a1c12"
            stroke-width="5.5"
          />
        </g>
        <template v-if="pose === 'happy'">
          <g class="cheer-arm left">
            <ellipse
              cx="50"
              cy="144"
              rx="12.5"
              ry="8.5"
              transform="rotate(55 50 144)"
              fill="#FF8A3D"
              stroke="#3a1c12"
              stroke-width="5.5"
            />
          </g>
          <g class="cheer-arm right">
            <ellipse
              cx="150"
              cy="144"
              rx="12.5"
              ry="8.5"
              transform="rotate(-55 150 144)"
              fill="#FF8A3D"
              stroke="#3a1c12"
              stroke-width="5.5"
            />
          </g>
        </template>
      </g>

      <rect x="58" y="124" width="84" height="80" rx="36" fill="#FF8A3D" stroke="#3a1c12" stroke-width="6.5" />
      <ellipse cx="100" cy="170" rx="27" ry="29" fill="#FFD9A6" />
      <path d="M100 152 L109 166 L100 180 L91 166 Z" fill="#FFB066" opacity="0.75" />
      <path d="M82 184 Q100 194 118 184" fill="none" stroke="#E58A45" stroke-width="3.5" stroke-linecap="round" opacity="0.7" />

      <ellipse cx="78" cy="204" rx="16" ry="9" fill="#FF9A4D" stroke="#3a1c12" stroke-width="5.5" />
      <ellipse cx="122" cy="204" rx="16" ry="9" fill="#FF9A4D" stroke="#3a1c12" stroke-width="5.5" />

      <path
        d="M62 50 C50 36 44 20 48 8 C62 18 72 32 76 44 Z"
        fill="#FFD98A"
        stroke="#3a1c12"
        stroke-width="5"
        stroke-linejoin="round"
      />
      <path
        d="M138 50 C150 36 156 20 152 8 C138 18 128 32 124 44 Z"
        fill="#FFD98A"
        stroke="#3a1c12"
        stroke-width="5"
        stroke-linejoin="round"
      />

      <ellipse cx="100" cy="84" rx="52" ry="46" fill="#FF8A3D" stroke="#3a1c12" stroke-width="6.5" />
      <path d="M66 54 C74 47 86 44 96 44" fill="none" stroke="#FFD9A6" stroke-width="4.5" stroke-linecap="round" opacity="0.65" />

      <ellipse cx="100" cy="99" rx="27" ry="19" fill="#FFD9A6" />
      <ellipse cx="90" cy="96" rx="2.6" ry="3.2" fill="#3a1c12" />
      <ellipse cx="110" cy="96" rx="2.6" ry="3.2" fill="#3a1c12" />
      <path d="M88 105 Q100 114 112 105" fill="none" stroke="#3a1c12" stroke-width="4" stroke-linecap="round" />
      <path d="M94 108 L96.5 114 L99 108 Z" fill="#FFF6E8" />
      <path d="M101 108 L103.5 114 L106 108 Z" fill="#FFF6E8" />

      <template v-if="pose === 'wave' || pose === 'search' || pose === 'box'">
        <ellipse cx="78" cy="79" rx="12" ry="15" fill="#FFD23F" stroke="#3a1c12" stroke-width="4.5" />
        <ellipse cx="122" cy="79" rx="12" ry="15" fill="#FFD23F" stroke="#3a1c12" stroke-width="4.5" />
        <ellipse cx="78" cy="80" rx="3.2" ry="10" fill="#32110A" />
        <ellipse cx="122" cy="80" rx="3.2" ry="10" fill="#32110A" />
        <circle cx="74.5" cy="74" r="3" fill="#FFF8E7" />
        <circle cx="118.5" cy="74" r="3" fill="#FFF8E7" />
        <g v-if="pose === 'search'" class="glance">
          <ellipse cx="78" cy="82" rx="4.5" ry="10" fill="#FF9A4D" opacity="0.25" />
          <ellipse cx="122" cy="82" rx="4.5" ry="10" fill="#FF9A4D" opacity="0.25" />
        </g>
      </template>

      <template v-if="pose === 'happy'">
        <path d="M67 83 Q78 69 89 83" fill="none" stroke="#3a1c12" stroke-width="6" stroke-linecap="round" />
        <path d="M111 83 Q122 69 133 83" fill="none" stroke="#3a1c12" stroke-width="6" stroke-linecap="round" />
        <circle cx="67" cy="95" r="6" fill="#FF5C5C" opacity="0.35" />
        <circle cx="133" cy="95" r="6" fill="#FF5C5C" opacity="0.35" />
        <g transform="translate(28 52) scale(0.9)">
          <g class="sparkle s1">
            <path
              d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
              fill="#FFD166"
              stroke="#3a1c12"
              stroke-width="4.5"
              stroke-linejoin="round"
            />
          </g>
        </g>
        <g transform="translate(172 42) scale(0.7)">
          <g class="sparkle s2">
            <path
              d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
              fill="#FF8A3D"
              stroke="#3a1c12"
              stroke-width="4.5"
              stroke-linejoin="round"
            />
          </g>
        </g>
      </template>

      <template v-if="pose === 'sleep'">
        <path d="M68 81 Q78 88 88 81" fill="none" stroke="#3a1c12" stroke-width="5" stroke-linecap="round" />
        <path d="M112 81 Q122 88 132 81" fill="none" stroke="#3a1c12" stroke-width="5" stroke-linecap="round" />
        <g class="zzz">
          <text x="148" y="74" font-size="18" font-weight="800" fill="#FFB066">z</text>
          <text x="161" y="56" font-size="24" font-weight="800" fill="#FF8A3D">z</text>
          <text x="177" y="38" font-size="30" font-weight="800" fill="#FF5C35">Z</text>
        </g>
      </template>

      <template v-if="pose === 'oops'">
        <ellipse cx="78" cy="79" rx="11" ry="14" fill="#FFD23F" stroke="#3a1c12" stroke-width="4.5" />
        <ellipse cx="122" cy="79" rx="11" ry="14" fill="#FFD23F" stroke="#3a1c12" stroke-width="4.5" />
        <circle cx="78" cy="80" r="4.5" fill="#32110A" />
        <circle cx="122" cy="80" r="4.5" fill="#32110A" />
        <circle cx="76" cy="77" r="1.8" fill="#FFF8E7" />
        <circle cx="120" cy="77" r="1.8" fill="#FFF8E7" />
        <text x="12" y="82" font-size="42" font-weight="900" fill="#FF5C35" transform="rotate(-14 30 68)">?</text>
        <path d="M154 44 C158 38 162 34 166 38" fill="none" stroke="#FFD166" stroke-width="5" stroke-linecap="round" />
      </template>

      <g v-if="pose === 'search'" class="glass">
        <path d="M156 138 L 184 164" fill="none" stroke="#3a1c12" stroke-width="15" stroke-linecap="round" />
        <path d="M156 138 L 184 164" fill="none" stroke="#FF8A3D" stroke-width="8" stroke-linecap="round" />
        <circle cx="134" cy="118" r="24" fill="#FFF3D6" fill-opacity="0.85" stroke="#3a1c12" stroke-width="7" />
        <path d="M122 108 A 16 16 0 0 1 135 101" fill="none" stroke="#ffffff" stroke-width="4.5" stroke-linecap="round" />
      </g>

      <template v-if="pose === 'search'">
        <path class="radar r1" d="M28 72 A 24 24 0 0 0 28 108" fill="none" stroke="#FFB066" stroke-width="5" stroke-linecap="round" />
        <path class="radar r2" d="M12 64 A 40 40 0 0 0 12 116" fill="none" stroke="#FF8A3D" stroke-width="4.5" stroke-linecap="round" opacity="0.55" />
        <path class="radar r1" d="M172 72 A 24 24 0 0 1 172 108" fill="none" stroke="#FFB066" stroke-width="5" stroke-linecap="round" />
        <path class="radar r2" d="M188 64 A 40 40 0 0 1 188 116" fill="none" stroke="#FF8A3D" stroke-width="4.5" stroke-linecap="round" opacity="0.55" />
      </template>
    </g>

    <g v-if="pose === 'box'">
      <rect x="32" y="180" width="136" height="22" rx="10" fill="#D9A066" stroke="#3a1c12" stroke-width="6.5" />
      <rect x="20" y="194" width="160" height="58" rx="12" fill="#F5D3A3" stroke="#3a1c12" stroke-width="7" />
      <g transform="rotate(-3 100 220)">
        <rect x="68" y="206" width="64" height="28" rx="9" fill="#FFF8F1" stroke="#3a1c12" stroke-width="4.5" />
        <text x="100" y="225" text-anchor="middle" font-size="14" font-weight="800" fill="#3a1c12">招领处</text>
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
</style>
