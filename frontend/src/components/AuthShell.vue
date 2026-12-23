<script setup lang="ts">
import { Bell, CircleCheck, Search } from '@element-plus/icons-vue'
</script>

<template>
  <div class="auth-shell">
    <section class="auth-panel">
      <RouterLink to="/" class="auth-brand">
        <span class="brand-mark"><el-icon :size="17"><Search /></el-icon></span>
        <span>校园失物招领</span>
      </RouterLink>

      <div class="auth-center">
        <div class="auth-slot">
          <slot />
        </div>
      </div>

      <div class="auth-foot">
        <RouterLink to="/" class="foot-link">
          <el-icon :size="12"><ArrowLeft /></el-icon>返回首页
        </RouterLink>
        <span>哈尔滨工业大学（威海）</span>
      </div>
    </section>

    <aside class="auth-aside">
      <div class="aside-glow glow-one"></div>
      <div class="aside-glow glow-two"></div>

      <div class="aside-top">
        <span class="aside-tag">校园失物招领 · 校内服务</span>
        <h2>丢了东西，<br /><span>先在这里找找。</span></h2>
        <p class="aside-lead">全校同学的失物招领处。捡到东西的同学登记物品，丢了东西的同学写下描述，在这里碰个面。</p>
      </div>

      <ul class="points">
        <li>
          <span class="pt-ic"><el-icon :size="17"><Search /></el-icon></span>
          <div>
            <strong>描述一下就能找</strong>
            <p>记不清准确名字也没关系，写清颜色、地点和特征就能找到</p>
          </div>
        </li>
        <li>
          <span class="pt-ic"><el-icon :size="17"><Bell /></el-icon></span>
          <div>
            <strong>有新线索及时提醒</strong>
            <p>为你的寻物启事查找相似失物，出现新线索第一时间通知你</p>
          </div>
        </li>
        <li>
          <span class="pt-ic"><el-icon :size="17"><CircleCheck /></el-icon></span>
          <div>
            <strong>认领有核验</strong>
            <p>凭只有物主才知道的细节认领，经发布者确认，避免冒领误领</p>
          </div>
        </li>
      </ul>

      <div class="aside-foot">
        <span>免费使用</span><i></i><span>校园专属</span><i></i><span>认领核验</span>
      </div>
    </aside>
  </div>
</template>

<style scoped>
.auth-shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(420px, 1fr) minmax(440px, 1.06fr);
  background: #fff;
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
  font-weight: 700;
  font-size: 15px;
  color: var(--lf-text);
  align-self: flex-start;
}

.brand-mark {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  background: var(--lf-ink);
  box-shadow: 0 4px 10px rgba(23, 24, 28, 0.24);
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
  color: var(--lf-primary);
}

.auth-aside {
  position: relative;
  overflow: hidden;
  background: #14151a;
  color: #fff;
  padding: 52px 56px 44px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 36px;
}

.aside-glow {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}

.glow-one {
  width: 420px;
  height: 420px;
  right: -140px;
  top: -130px;
  background: radial-gradient(circle, rgba(37, 99, 235, 0.42), transparent 68%);
}

.glow-two {
  width: 380px;
  height: 380px;
  left: -150px;
  bottom: -160px;
  background: radial-gradient(circle, rgba(16, 185, 129, 0.22), transparent 68%);
}

.aside-top,
.points,
.aside-foot {
  position: relative;
  z-index: 1;
}

.aside-tag {
  display: inline-block;
  font-size: 11.5px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 999px;
  padding: 5px 12px;
  margin-bottom: 22px;
}

.auth-aside h2 {
  font-size: clamp(30px, 3.2vw, 44px);
  line-height: 1.2;
  font-weight: 800;
  letter-spacing: -0.03em;
  margin-bottom: 14px;
}

.auth-aside h2 span {
  color: #8fb0ff;
}

.aside-lead {
  color: rgba(255, 255, 255, 0.62);
  font-size: 14px;
  line-height: 1.75;
  max-width: 380px;
}

.points {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-width: 400px;
}

.points li {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.pt-ic {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.09);
  border: 1px solid rgba(255, 255, 255, 0.1);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #a9c1ff;
  flex-shrink: 0;
}

.points strong {
  display: block;
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 2px;
}

.points p {
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.56);
  line-height: 1.6;
}

.aside-foot {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.46);
  letter-spacing: 0.02em;
}

.aside-foot i {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.3);
}

@media (max-width: 960px) {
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
