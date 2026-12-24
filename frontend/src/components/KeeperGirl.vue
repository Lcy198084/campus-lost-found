<script setup lang="ts">
withDefaults(
  defineProps<{
    float?: boolean
    ariaLabel?: string
  }>(),
  {
    float: true,
    ariaLabel: '小火龙招领处的值班小火龙焰，手托一团暖光炉火',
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
    <circle cx="196" cy="214" r="60" fill="#FF8A3D" opacity="0.12" />
    <circle cx="196" cy="214" r="38" fill="#FFD166" opacity="0.16" />

    <g transform="translate(34 54) scale(0.8)">
      <path
        class="spark s1"
        d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
        fill="#FFD166"
        stroke="#1a0c08"
        stroke-width="4"
        stroke-linejoin="round"
      />
    </g>
    <g transform="translate(212 92) scale(0.7)">
      <path
        class="spark s2"
        d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
        fill="#FF8A3D"
        stroke="#1a0c08"
        stroke-width="4"
        stroke-linejoin="round"
      />
    </g>
    <g transform="translate(26 150) scale(0.55)">
      <path
        class="spark s3"
        d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
        fill="#FFB066"
        stroke="#1a0c08"
        stroke-width="4.5"
        stroke-linejoin="round"
      />
    </g>

    <path
      d="M78 248 C40 272 16 246 26 220"
      fill="none"
      stroke="#1a0c08"
      stroke-width="26"
      stroke-linecap="round"
    />
    <path
      d="M78 248 C40 272 16 246 26 220"
      fill="none"
      stroke="#E5582D"
      stroke-width="14"
      stroke-linecap="round"
    />
    <g class="tail-flame">
      <path
        d="M26 210 C38 222 42 234 32 242 C22 248 12 242 12 232 C12 222 18 214 26 210 Z"
        fill="#FF5C35"
        stroke="#1a0c08"
        stroke-width="5.5"
        stroke-linejoin="round"
      />
      <path
        d="M26 222 C32 228 33 234 28 238 C23 240 20 237 20 232 C20 228 22 225 26 222 Z"
        fill="#FFD166"
      />
    </g>

    <path
      d="M84 152 C38 122 10 86 20 66 C40 74 56 92 64 112 C60 92 62 72 72 62 C84 82 92 112 96 140 Z"
      fill="#D94F2A"
      stroke="#1a0c08"
      stroke-width="6.5"
      stroke-linejoin="round"
    />
    <path
      d="M156 152 C202 122 230 86 220 66 C200 74 184 92 176 112 C180 92 178 72 168 62 C156 82 148 112 144 140 Z"
      fill="#D94F2A"
      stroke="#1a0c08"
      stroke-width="6.5"
      stroke-linejoin="round"
    />

    <path
      d="M58 170 C66 146 86 136 112 136 C138 136 158 146 166 170 L176 246 C176 258 168 264 156 264 L68 264 C56 264 48 258 48 246 Z"
      fill="#F06A32"
      stroke="#1a0c08"
      stroke-width="6.5"
      stroke-linejoin="round"
    />
    <ellipse cx="112" cy="212" rx="40" ry="44" fill="#FFD9A6" />
    <path d="M112 188 L124 207 L112 226 L100 207 Z" fill="#FFB066" opacity="0.8" />
    <path d="M92 232 Q112 244 132 232" fill="none" stroke="#E58A45" stroke-width="4" stroke-linecap="round" opacity="0.7" />

    <rect x="72" y="260" width="30" height="24" rx="11" fill="#C94A22" stroke="#1a0c08" stroke-width="6" />
    <rect x="122" y="260" width="30" height="24" rx="11" fill="#C94A22" stroke="#1a0c08" stroke-width="6" />

    <ellipse
      cx="58"
      cy="214"
      rx="14"
      ry="29"
      transform="rotate(10 58 214)"
      fill="#F06A32"
      stroke="#1a0c08"
      stroke-width="6"
    />
    <circle cx="54" cy="244" r="10" fill="#FFD9A6" stroke="#1a0c08" stroke-width="5.5" />

    <ellipse
      cx="174"
      cy="208"
      rx="14"
      ry="30"
      transform="rotate(38 174 208)"
      fill="#F06A32"
      stroke="#1a0c08"
      stroke-width="6"
    />
    <circle cx="188" cy="236" r="11" fill="#FFD9A6" stroke="#1a0c08" stroke-width="5.5" />

    <g class="flame-orb">
      <path
        d="M196 172 C208 188 224 198 222 214 C220 232 208 244 196 244 C184 244 172 232 170 214 C168 198 184 188 196 172 Z"
        fill="#FF8A3D"
        stroke="#1a0c08"
        stroke-width="6"
        stroke-linejoin="round"
      />
      <path
        d="M196 194 C203 203 210 209 208 219 C207 228 202 234 196 234 C190 234 185 228 184 219 C182 209 189 203 196 194 Z"
        fill="#FFD166"
      />
      <path
        d="M196 212 C200 218 202 222 200 227 C198 231 194 231 192 227 C190 223 192 218 196 212 Z"
        fill="#FFF3D6"
      />
    </g>

    <path
      d="M74 58 C60 38 52 20 58 6 C74 18 86 32 92 48 Z"
      fill="#FFD98A"
      stroke="#1a0c08"
      stroke-width="6"
      stroke-linejoin="round"
    />
    <path
      d="M150 58 C164 38 172 20 166 6 C150 18 138 32 132 48 Z"
      fill="#FFD98A"
      stroke="#1a0c08"
      stroke-width="6"
      stroke-linejoin="round"
    />

    <path d="M54 86 L24 74 L46 102 Z" fill="#FFB066" stroke="#1a0c08" stroke-width="5.5" stroke-linejoin="round" />
    <path d="M170 86 L200 74 L178 102 Z" fill="#FFB066" stroke="#1a0c08" stroke-width="5.5" stroke-linejoin="round" />

    <ellipse cx="112" cy="98" rx="62" ry="54" fill="#F06A32" stroke="#1a0c08" stroke-width="7" />
    <path d="M70 64 C82 54 98 50 112 50" fill="none" stroke="#FFD9A6" stroke-width="5" stroke-linecap="round" opacity="0.6" />

    <ellipse cx="112" cy="118" rx="34" ry="24" fill="#FFD9A6" />
    <ellipse cx="102" cy="115" rx="3" ry="3.6" fill="#1a0c08" />
    <ellipse cx="122" cy="115" rx="3" ry="3.6" fill="#1a0c08" />
    <path d="M96 126 Q112 137 128 126" fill="none" stroke="#1a0c08" stroke-width="4.5" stroke-linecap="round" />
    <path d="M102 129 L105 136 L108 129 Z" fill="#FFF6E8" />
    <path d="M116 129 L119 136 L122 129 Z" fill="#FFF6E8" />

    <path d="M72 70 L100 76" fill="none" stroke="#1a0c08" stroke-width="6" stroke-linecap="round" />
    <path d="M152 70 L124 76" fill="none" stroke="#1a0c08" stroke-width="6" stroke-linecap="round" />
    <ellipse cx="88" cy="90" rx="15" ry="18" fill="#FFD23F" stroke="#1a0c08" stroke-width="5" />
    <ellipse cx="136" cy="90" rx="15" ry="18" fill="#FFD23F" stroke="#1a0c08" stroke-width="5" />
    <ellipse cx="88" cy="91" rx="4.2" ry="12" fill="#2a0f08" />
    <ellipse cx="136" cy="91" rx="4.2" ry="12" fill="#2a0f08" />
    <circle cx="83.5" cy="84" r="3.6" fill="#FFF8E7" />
    <circle cx="131.5" cy="84" r="3.6" fill="#FFF8E7" />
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

.flame-orb {
  transform-box: fill-box;
  transform-origin: 50% 100%;
  animation: flame-orb-flicker 2s ease-in-out infinite;
}

@keyframes flame-orb-flicker {
  0%,
  100% {
    transform: scale(1) rotate(-1.5deg);
  }
  50% {
    transform: scale(1.05, 0.96) rotate(2deg);
  }
}

.tail-flame {
  transform-box: fill-box;
  transform-origin: 80% 20%;
  animation: tail-flame-flicker 1.8s ease-in-out infinite;
}

@keyframes tail-flame-flicker {
  0%,
  100% {
    transform: rotate(-2deg) scale(1);
  }
  50% {
    transform: rotate(4deg) scale(1.06, 0.95);
  }
}

.spark {
  transform-box: fill-box;
  transform-origin: center;
  animation: keeper-spark 2.6s ease-in-out infinite;
}

.spark.s2 {
  animation-delay: 0.8s;
}

.spark.s3 {
  animation-delay: 1.5s;
}

@keyframes keeper-spark {
  0%,
  100% {
    opacity: 0.85;
    transform: scale(1);
  }
  50% {
    opacity: 0.4;
    transform: scale(0.78);
  }
}
</style>
