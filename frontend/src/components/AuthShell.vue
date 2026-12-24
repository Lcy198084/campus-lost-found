<script setup lang="ts">
import BotMark from './BotMark.vue'
import KeeperGirl from './KeeperGirl.vue'
import MascotBot from './MascotBot.vue'

const points = [
  { no: '01', title: '描述一下就能找', desc: '记不清准确名字也没关系，写清颜色、地点和特征就能搜到' },
  { no: '02', title: '有新线索及时提醒', desc: '为你的寻物悬赏翻找相似失物，出现新线索第一时间通知你' },
  { no: '03', title: '认领有核验', desc: '凭只有物主才知道的细节认领，经发布者确认，避免冒领误领' },
]
</script>

<template>
  <div class="auth-shell">
    <section class="auth-panel">
      <RouterLink to="/" class="auth-brand">
        <span class="brand-mark"><BotMark /></span>
        <span class="brand-text">
          <span class="brand-name serif">小火龙招领处</span>
          <span class="brand-sub mono">LITTLE DRAGON · LOST &amp; FOUND</span>
        </span>
      </RouterLink>

      <div class="auth-center">
        <div class="auth-slot">
          <slot />
        </div>
      </div>

      <div class="auth-foot mono">
        <RouterLink to="/" class="foot-link">
          <el-icon :size="12"><ArrowLeft /></el-icon>返回首页
        </RouterLink>
        <span>哈尔滨工业大学（威海）</span>
      </div>
    </section>

    <aside class="auth-aside">
      <div class="aside-glow glow-amber"></div>
      <div class="aside-glow glow-blue"></div>
      <div class="aside-star st1"></div>
      <div class="aside-star st2"></div>
      <div class="aside-star st3"></div>
      <div class="aside-star st4"></div>

      <div class="aside-top">
        <span class="aside-tag mono"><i></i>[ 小火龙招领处 · 校园失物招领 ]</span>
        <h2 class="serif">丢了东西？<br /><span>让小火龙帮你找找。</span></h2>
        <p class="aside-lead">全校同学的失物招领处。捡到东西的同学登记物品，丢了东西的同学写下悬赏，在这里碰个面。</p>
      </div>

      <div class="aside-visual" aria-hidden="true">
        <div class="aside-bot">
          <MascotBot pose="happy" />
        </div>
        <div class="aside-keeper">
          <KeeperGirl />
        </div>
      </div>

      <ul class="points">
        <li v-for="point in points" :key="point.no">
          <span class="pt-no mono">{{ point.no }}</span>
          <div>
            <strong>{{ point.title }}</strong>
            <p>{{ point.desc }}</p>
          </div>
        </li>
      </ul>

      <div class="aside-foot">
        <p class="quote serif">「东西丢了别着急，写清特征更容易找到。」</p>
        <span class="quote-by mono">— 值班小火龙</span>
      </div>
    </aside>
  </div>
</template>

<style scoped>
.auth-shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(420px, 1fr) minmax(460px, 1.08fr);
  background: var(--lf-bg);
}

.auth-panel {
  display: flex;
  flex-direction: column;
  padding: 26px 40px 24px;
}

.auth-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  align-self: flex-start;
}

.brand-mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #fff3dc, #ffe0b2);
  box-shadow: 0 6px 16px -6px rgba(255, 138, 61, 0.7);
  padding: 2px;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.1;
  gap: 3px;
}

.brand-name {
  font-size: 17px;
  font-weight: 800;
  letter-spacing: 0.04em;
  color: var(--lf-text);
}

.brand-sub {
  font-size: 10px;
  letter-spacing: 0.12em;
  color: var(--lf-text-muted);
}

.auth-center {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px 0;
}

.auth-slot {
  width: 100%;
  max-width: 360px;
}

.auth-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 12px;
  color: var(--lf-text-muted);
  flex-wrap: wrap;
}

.foot-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--lf-text-secondary);
  font-weight: 500;
  transition: color 0.18s ease;
}

.foot-link:hover {
  color: var(--lf-amber-strong);
}

.auth-aside {
  position: relative;
  overflow: hidden;
  background: #1e120f;
  color: #fff;
  padding: 46px 52px 38px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 18px;
  border-left: 1px solid var(--lf-border);
}

.aside-glow {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}

.glow-amber {
  width: 460px;
  height: 460px;
  right: -120px;
  bottom: -140px;
  background: radial-gradient(circle, rgba(255, 138, 61, 0.24), transparent 66%);
}

.glow-blue {
  width: 460px;
  height: 460px;
  left: -160px;
  top: -160px;
  background: radial-gradient(circle, rgba(255, 100, 40, 0.32), transparent 66%);
}

.aside-star {
  position: absolute;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: #fff;
  opacity: 0.7;
  animation: star-twinkle 3s ease-in-out infinite;
}

.st1 {
  left: 12%;
  top: 14%;
}

.st2 {
  right: 18%;
  top: 22%;
  animation-delay: 0.8s;
}

.st3 {
  left: 30%;
  bottom: 30%;
  animation-delay: 1.4s;
  opacity: 0.5;
}

.st4 {
  right: 10%;
  bottom: 16%;
  animation-delay: 2s;
}

@keyframes star-twinkle {
  0%,
  100% {
    opacity: 0.7;
  }
  50% {
    opacity: 0.2;
  }
}

.aside-top,
.aside-visual,
.points,
.aside-foot {
  position: relative;
  z-index: 1;
}

.aside-tag {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 12px;
  letter-spacing: 0.06em;
  color: var(--lf-amber-strong);
  border: 1px solid rgba(255, 138, 61, 0.32);
  background: rgba(255, 138, 61, 0.08);
  border-radius: 999px;
  padding: 5px 12px;
  margin-bottom: 20px;
}

.aside-tag i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--lf-amber);
  box-shadow: 0 0 10px rgba(255, 138, 61, 0.9);
}

.auth-aside h2 {
  font-size: clamp(30px, 3.1vw, 42px);
  line-height: 1.22;
  font-weight: 800;
  letter-spacing: 0.03em;
  margin-bottom: 14px;
}

.auth-aside h2 span {
  color: var(--lf-amber);
  text-shadow: 0 0 28px rgba(255, 138, 61, 0.4);
}

.aside-lead {
  color: #cbb0a1;
  font-size: 13.5px;
  line-height: 1.8;
  max-width: 400px;
}

.aside-visual {
  height: 210px;
  margin: 4px 0;
}

.aside-keeper {
  position: absolute;
  right: 10px;
  bottom: -18px;
  width: 172px;
  filter: drop-shadow(0 16px 26px rgba(0, 0, 0, 0.55));
}

.aside-bot {
  position: absolute;
  left: 12px;
  bottom: -4px;
  width: 100px;
  filter: drop-shadow(0 12px 20px rgba(0, 0, 0, 0.5));
}

.aside-bot :deep(.dragon-img) {
  transform: scaleX(-1);
}

.points {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
  max-width: 420px;
}

.points li {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.pt-no {
  font-size: 12px;
  font-weight: 700;
  color: var(--lf-amber);
  border: 1px solid rgba(255, 138, 61, 0.35);
  background: rgba(255, 138, 61, 0.07);
  border-radius: 7px;
  padding: 2px 7px;
  flex-shrink: 0;
  margin-top: 2px;
}

.points strong {
  display: block;
  font-size: 14px;
  font-weight: 700;
  margin-bottom: 2px;
  color: #f8ece3;
}

.points p {
  font-size: 13px;
  color: #b89b8b;
  line-height: 1.6;
}

.aside-foot {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  border-top: 1px dashed var(--lf-border);
  padding-top: 14px;
}

.quote {
  font-size: 14px;
  color: #f5e7dc;
  letter-spacing: 0.02em;
}

.quote-by {
  font-size: 12px;
  color: var(--lf-text-muted);
  letter-spacing: 0.04em;
}

@media (max-width: 980px) {
  .auth-shell {
    grid-template-columns: 1fr;
  }

  .auth-aside {
    display: none;
  }

  .auth-panel {
    padding: 24px 22px 20px;
  }
}
</style>
