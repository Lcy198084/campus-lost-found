<script setup lang="ts">
withDefaults(
  defineProps<{
    float?: boolean
    ariaLabel?: string
  }>(),
  {
    float: true,
    ariaLabel: '小火龙招领处的值班小火龙焰，是一只友善的喷火小龙',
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
    <circle cx="118" cy="150" r="104" fill="#FF8A3D" opacity="0.08" />

    <g transform="translate(28 40) scale(0.75)">
      <path
        class="spark s1"
        d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
        fill="#FFD166"
        stroke="#1a0c08"
        stroke-width="4"
        stroke-linejoin="round"
      />
    </g>
    <g transform="translate(218 96) scale(0.65)">
      <path
        class="spark s2"
        d="M0 -11 L3 -3 L11 0 L3 3 L0 11 L-3 3 L-11 0 L-3 -3 Z"
        fill="#FF8A3D"
        stroke="#1a0c08"
        stroke-width="4"
        stroke-linejoin="round"
      />
    </g>

    <!-- 长尾巴与尾焰 -->
    <path
      d="M80 236 C46 264 18 246 24 218"
      fill="none"
      stroke="#1a0c08"
      stroke-width="30"
      stroke-linecap="round"
    />
    <path
      d="M80 236 C46 264 18 246 24 218"
      fill="none"
      stroke="#FF8B42"
      stroke-width="18"
      stroke-linecap="round"
    />
    <g class="tail-flame">
      <path
        d="M24 200 C36 212 40 226 30 236 C20 244 8 238 6 226 C4 214 12 206 24 200 Z"
        fill="#FF5C2E"
        stroke="#1a0c08"
        stroke-width="6"
        stroke-linejoin="round"
      />
      <path
        d="M24 215 C30 221 32 228 27 233 C22 236 17 233 17 227 C17 223 20 219 24 215 Z"
        fill="#FFD166"
      />
    </g>

    <!-- 展开的龙翅膀 -->
    <path
      d="M96 140 C72 112 42 92 12 86 C22 102 26 116 24 132 C40 124 54 124 66 130 C62 142 64 152 70 162 C84 154 92 148 96 140 Z"
      fill="#FF6A2B"
      stroke="#1a0c08"
      stroke-width="6.5"
      stroke-linejoin="round"
    />
    <path d="M24 132 C40 124 54 124 66 130" fill="none" stroke="#C94A22" stroke-width="4.5" stroke-linecap="round" opacity="0.85" />
    <path d="M70 162 C72 148 78 132 90 120" fill="none" stroke="#C94A22" stroke-width="4.5" stroke-linecap="round" opacity="0.85" />
    <path
      d="M144 140 C168 112 198 92 228 86 C218 102 214 116 216 132 C200 124 186 124 174 130 C178 142 176 152 170 162 C156 154 148 148 144 140 Z"
      fill="#FF6A2B"
      stroke="#1a0c08"
      stroke-width="6.5"
      stroke-linejoin="round"
    />
    <path d="M216 132 C200 124 186 124 174 130" fill="none" stroke="#C94A22" stroke-width="4.5" stroke-linecap="round" opacity="0.85" />
    <path d="M170 162 C168 148 162 132 150 120" fill="none" stroke="#C94A22" stroke-width="4.5" stroke-linecap="round" opacity="0.85" />

    <!-- 圆润的身体 -->
    <path
      d="M120 132 C154 132 174 158 174 200 C174 238 152 260 120 260 C88 260 66 238 66 200 C66 158 86 132 120 132 Z"
      fill="#FF8B42"
      stroke="#1a0c08"
      stroke-width="7"
      stroke-linejoin="round"
    />
    <ellipse cx="120" cy="208" rx="36" ry="42" fill="#FFE1B0" />
    <path d="M102 206 Q120 216 138 206" fill="none" stroke="#E8A05A" stroke-width="4" stroke-linecap="round" opacity="0.7" />
    <path d="M104 222 Q120 231 136 222" fill="none" stroke="#E8A05A" stroke-width="4" stroke-linecap="round" opacity="0.7" />

    <!-- 短腿与大脚 -->
    <path
      d="M82 242 C70 254 72 270 88 272 C104 274 112 262 110 248 Z"
      fill="#FF8B42"
      stroke="#1a0c08"
      stroke-width="6.5"
      stroke-linejoin="round"
    />
    <path
      d="M158 242 C170 254 168 270 152 272 C136 274 128 262 130 248 Z"
      fill="#FF8B42"
      stroke="#1a0c08"
      stroke-width="6.5"
      stroke-linejoin="round"
    />
    <path d="M82 264 L85 272 L91 266 Z" fill="#FFF3DC" />
    <path d="M94 266 L97 273 L103 267 Z" fill="#FFF3DC" />
    <path d="M158 264 L155 272 L149 266 Z" fill="#FFF3DC" />
    <path d="M146 266 L143 273 L137 267 Z" fill="#FFF3DC" />

    <!-- 左胳膊 -->
    <ellipse
      cx="70"
      cy="190"
      rx="13"
      ry="24"
      transform="rotate(-18 70 190)"
      fill="#FF8B42"
      stroke="#1a0c08"
      stroke-width="6"
    />
    <!-- 右胳膊挥手 -->
    <g class="wave-arm">
      <ellipse
        cx="178"
        cy="152"
        rx="13"
        ry="27"
        transform="rotate(36 178 152)"
        fill="#FF8B42"
        stroke="#1a0c08"
        stroke-width="6"
      />
      <path d="M188 132 L190 124 L195 132 Z" fill="#FFF3DC" stroke="#1a0c08" stroke-width="2.5" stroke-linejoin="round" />
      <path d="M194 138 L199 132 L200 141 Z" fill="#FFF3DC" stroke="#1a0c08" stroke-width="2.5" stroke-linejoin="round" />
    </g>

    <!-- 小角 -->
    <path
      d="M84 52 C74 39 70 27 75 17 C87 25 97 37 101 50 Z"
      fill="#FFD98A"
      stroke="#1a0c08"
      stroke-width="6"
      stroke-linejoin="round"
    />
    <path
      d="M156 52 C166 39 170 27 165 17 C153 25 143 37 139 50 Z"
      fill="#FFD98A"
      stroke="#1a0c08"
      stroke-width="6"
      stroke-linejoin="round"
    />

    <!-- 大脑袋 -->
    <ellipse cx="120" cy="92" rx="54" ry="47" fill="#FF8B42" stroke="#1a0c08" stroke-width="7" />
    <path d="M84 62 C94 54 106 50 118 49" fill="none" stroke="#FFD9A6" stroke-width="5" stroke-linecap="round" opacity="0.65" />

    <!-- 吻部 -->
    <ellipse cx="120" cy="110" rx="25" ry="16" fill="#FF9A4D" />
    <ellipse cx="111" cy="104" rx="2.8" ry="3.2" fill="#1a0c08" />
    <ellipse cx="129" cy="104" rx="2.8" ry="3.2" fill="#1a0c08" />

    <!-- 大圆眼 -->
    <circle cx="96" cy="91" r="14" fill="#FFD23F" stroke="#1a0c08" stroke-width="5" />
    <circle cx="144" cy="91" r="14" fill="#FFD23F" stroke="#1a0c08" stroke-width="5" />
    <circle cx="96" cy="92" r="7.5" fill="#32110A" />
    <circle cx="144" cy="92" r="7.5" fill="#32110A" />
    <circle cx="91.5" cy="87" r="3.5" fill="#FFF8E7" />
    <circle cx="139.5" cy="87" r="3.5" fill="#FFF8E7" />
    <circle cx="98.5" cy="95" r="1.6" fill="#FFF8E7" opacity="0.8" />
    <circle cx="146.5" cy="95" r="1.6" fill="#FFF8E7" opacity="0.8" />

    <!-- 笑嘴与龙牙 -->
    <path d="M105 114 Q120 130 135 114 Z" fill="#7A2315" stroke="#1a0c08" stroke-width="4" stroke-linejoin="round" />
    <ellipse cx="120" cy="125" rx="7" ry="3.5" fill="#FF6B6B" />
    <path d="M109 115 L112 121 L115 115 Z" fill="#FFF8E7" />
    <path d="M125 115 L128 121 L131 115 Z" fill="#FFF8E7" />

    <!-- 嘴边小火苗 -->
    <g class="fire-puff">
      <path
        d="M139 112 C150 103 164 108 174 96 C178 108 170 119 158 119 C166 126 159 137 145 133 C149 126 143 120 139 112 Z"
        fill="#FF8A3D"
        stroke="#1a0c08"
        stroke-width="5"
        stroke-linejoin="round"
      />
      <path
        d="M150 115 C157 111 164 111 169 105 C170 113 165 119 157 119 C161 123 156 129 150 127 C151 122 149 118 150 115 Z"
        fill="#FFD166"
      />
    </g>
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

.wave-arm {
  transform-box: fill-box;
  transform-origin: 25% 85%;
  animation: keeper-wave 2.8s ease-in-out infinite;
}

@keyframes keeper-wave {
  0%,
  100% {
    transform: rotate(0deg);
  }
  20%,
  60% {
    transform: rotate(-8deg);
  }
  40% {
    transform: rotate(4deg);
  }
}

.tail-flame {
  transform-box: fill-box;
  transform-origin: 70% 20%;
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

.fire-puff {
  transform-box: fill-box;
  transform-origin: 0% 50%;
  animation: puff-flicker 1.9s ease-in-out infinite;
}

@keyframes puff-flicker {
  0%,
  100% {
    transform: scale(1) rotate(0deg);
  }
  50% {
    transform: scale(1.07, 0.94) rotate(-2deg);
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
