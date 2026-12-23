<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listCategories } from '../api/categories'
import { listLostItems } from '../api/lostItems'
import { listSeekPosts } from '../api/seekPosts'
import type { CategoryView, LostItemView } from '../api/types'
import LostItemCard from '../components/LostItemCard.vue'
import { categoryMeta } from '../utils/categoryMeta'

const router = useRouter()
const keyword = ref('')
const recent = ref<LostItemView[]>([])
const categories = ref<CategoryView[]>([])
const loading = ref(true)
const stats = ref({ open: 0, seeking: 0, claimed: 0 })

const hotWords = ['蓝色保温杯', '校园卡', '雨伞', '钥匙']

const steps = [
  {
    no: '01',
    title: '登记或发布',
    desc: '捡到物品的同学登记失物信息，失主用一段自然语言描述丢失经过，不需要记住准确的物品名称。',
  },
  {
    no: '02',
    title: 'AI 双路召回与精排',
    desc: '系统用语义向量与关键词同时检索，再由大模型结合颜色、地点等属性综合打分，并给出匹配理由。',
  },
  {
    no: '03',
    title: '认领核验与通知',
    desc: '失主提交只有物主才知道的细节，发布者审核通过后自动完成状态流转，全程消息提醒。',
  },
]

async function load() {
  loading.value = true
  try {
    const [openRes, claimedRes, seekRes, recentRes, categoryRes] = await Promise.all([
      listLostItems({ status: 'OPEN', page: 1, size: 1 }),
      listLostItems({ status: 'CLAIMED', page: 1, size: 1 }),
      listSeekPosts({ status: 'SEARCHING', page: 1, size: 1 }),
      listLostItems({ status: 'OPEN', page: 1, size: 8 }),
      listCategories(),
    ])
    stats.value = { open: openRes.total, claimed: claimedRes.total, seeking: seekRes.total }
    recent.value = recentRes.list
    categories.value = categoryRes
  } catch {
    recent.value = []
  } finally {
    loading.value = false
  }
}

function search() {
  const kw = keyword.value.trim()
  router.push({ path: '/lost-items', query: kw ? { keyword: kw } : {} })
}

function searchWord(word: string) {
  keyword.value = word
  search()
}

onMounted(load)
</script>

<template>
  <div class="home fade-up">
    <section class="hero-wrap">
      <div class="hero-inner">
        <div class="hero-copy">
          <span class="eyebrow"><i class="eyebrow-dot"></i>基于大模型语义匹配的校园失物招领</span>
          <h1>丢了东西别慌<br /><span class="hl">AI 帮你找回来</span></h1>
          <p class="lead">
            登记捡到的物品，或者描述你丢失的东西。系统通过语义向量与关键词双路召回，再由大模型综合打分，把最可能的失物排在最前面。
          </p>

          <div class="searchbar">
            <el-icon class="s-icon" :size="18"><Search /></el-icon>
            <input
              v-model="keyword"
              class="s-input"
              placeholder="搜索失物名称、描述或地点"
              @keyup.enter="search"
            />
            <button class="s-btn" type="button" @click="search">搜索失物</button>
          </div>

          <div class="hot-words">
            <span>大家在找</span>
            <button v-for="word in hotWords" :key="word" type="button" @click="searchWord(word)">
              {{ word }}
            </button>
          </div>

          <div class="hero-stats">
            <div class="hstat">
              <strong>{{ stats.open }}</strong>
              <span>件失物待认领</span>
            </div>
            <i></i>
            <div class="hstat">
              <strong>{{ stats.seeking }}</strong>
              <span>条寻物进行中</span>
            </div>
            <i></i>
            <div class="hstat">
              <strong>{{ stats.claimed }}</strong>
              <span>次成功认领</span>
            </div>
          </div>
        </div>

        <div class="hero-visual" aria-hidden="true">
          <div class="mock-toast">
            <span class="toast-dot"></span>发现 1 条匹配的失物
          </div>

          <div class="mock-card query">
            <div class="mock-kicker">寻物描述</div>
            <p class="mock-text">
              昨天中午在二食堂丢了一个蓝色不锈钢水杯，杯盖上有卡通贴纸，杯身有点划痕
            </p>
            <div class="mock-chips">
              <span>二食堂</span>
              <span>水杯餐具</span>
            </div>
          </div>

          <div class="mock-card match">
            <div class="mock-match-main">
              <div class="mock-kicker success"><i></i>匹配成功</div>
              <div class="mock-item-title">蓝色不锈钢保温杯</div>
              <p class="mock-reason">颜色一致，地点一致，语义描述接近，关键词重合</p>
              <div class="mock-chips">
                <span class="blue">混合召回</span>
                <span>待认领</span>
              </div>
            </div>
            <div class="mock-ring">
              <div class="ring-inner">
                <span class="ring-num">84.7</span>
                <span class="ring-cap">匹配分</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section v-if="categories.length > 0" class="section">
      <div class="section-head">
        <div>
          <h2>按类别找</h2>
          <p>看看有没有和你丢失物品同类的失物</p>
        </div>
        <RouterLink to="/lost-items" class="more-link">
          全部失物<el-icon :size="14"><ArrowRight /></el-icon>
        </RouterLink>
      </div>
      <div class="cat-grid">
        <RouterLink
          v-for="category in categories"
          :key="category.id"
          :to="{ path: '/lost-items', query: { categoryId: String(category.id) } }"
          class="cat-tile"
        >
          <span
            class="cat-icon"
            :style="{
              background: `linear-gradient(135deg, ${categoryMeta(category.name).from}, ${categoryMeta(category.name).to})`,
              color: categoryMeta(category.name).color,
            }"
          >
            <el-icon :size="22"><component :is="categoryMeta(category.name).icon" /></el-icon>
          </span>
          <span class="cat-name">{{ category.name }}</span>
        </RouterLink>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <div>
          <h2>最新登记的失物</h2>
          <p>刚被捡到并登记的物品，也许就有你的</p>
        </div>
        <RouterLink to="/lost-items" class="more-link">
          查看全部<el-icon :size="14"><ArrowRight /></el-icon>
        </RouterLink>
      </div>

      <div v-if="loading" class="card-grid">
        <div v-for="n in 4" :key="n" class="skeleton-card panel">
          <el-skeleton :rows="3" animated />
        </div>
      </div>
      <div v-else-if="recent.length === 0" class="panel empty-panel">
        <el-empty description="还没有登记的失物，来登记第一条吧">
          <el-button type="primary" @click="router.push('/lost-items/new')">登记失物</el-button>
        </el-empty>
      </div>
      <div v-else class="card-grid">
        <LostItemCard v-for="item in recent" :key="item.id" :item="item" />
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <div>
          <h2>三步找回你的物品</h2>
          <p>从描述到认领，一条完整的找回链路</p>
        </div>
      </div>
      <div class="steps">
        <div v-for="step in steps" :key="step.no" class="step">
          <span class="step-no">{{ step.no }}</span>
          <h3>{{ step.title }}</h3>
          <p>{{ step.desc }}</p>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="cta-band">
        <div class="cta-text">
          <h3>捡到东西，或者丢了东西？</h3>
          <p>登记只需要半分钟，剩下的交给 AI 匹配和全校同学</p>
        </div>
        <div class="cta-actions">
          <el-button size="large" class="cta-white" @click="router.push('/lost-items/new')">我捡到了东西</el-button>
          <el-button size="large" class="cta-ghost" @click="router.push('/seek-posts/new')">我丢了东西</el-button>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.home {
  padding-bottom: 20px;
}

/* ---------- Hero ---------- */

.hero-wrap {
  position: relative;
  overflow: hidden;
}

.hero-wrap::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    radial-gradient(760px 380px at 88% -10%, #e0eaff 0%, rgba(224, 234, 255, 0) 65%),
    radial-gradient(640px 360px at 0% 100%, #e7f4ed 0%, rgba(231, 244, 237, 0) 60%);
  pointer-events: none;
}

.hero-inner {
  position: relative;
  max-width: 1200px;
  margin: 0 auto;
  padding: 60px 24px 30px;
  display: grid;
  grid-template-columns: 1.06fr 0.94fr;
  gap: 44px;
  align-items: center;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 5px 12px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid var(--lf-border);
  box-shadow: var(--lf-shadow-sm);
  font-size: 12.5px;
  font-weight: 500;
  color: var(--lf-text-secondary);
}

.eyebrow-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--lf-primary);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.16);
}

.hero-copy h1 {
  margin-top: 22px;
  font-size: clamp(34px, 4.2vw, 52px);
  line-height: 1.16;
  font-weight: 800;
  letter-spacing: -0.03em;
  color: var(--lf-ink);
}

.hero-copy .hl {
  color: var(--lf-primary);
}

.lead {
  margin-top: 18px;
  max-width: 520px;
  font-size: 15.5px;
  line-height: 1.75;
  color: var(--lf-text-secondary);
}

.searchbar {
  display: flex;
  align-items: center;
  gap: 8px;
  max-width: 560px;
  margin-top: 28px;
  padding: 6px 6px 6px 16px;
  background: #fff;
  border: 1px solid var(--lf-border);
  border-radius: 16px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04), 0 14px 34px -16px rgba(16, 24, 40, 0.18);
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}

.searchbar:focus-within {
  border-color: #a9bef7;
  box-shadow: 0 0 0 4px rgba(37, 99, 235, 0.1), 0 14px 34px -16px rgba(16, 24, 40, 0.18);
}

.s-icon {
  color: var(--lf-text-muted);
  flex-shrink: 0;
}

.s-input {
  flex: 1;
  min-width: 0;
  height: 42px;
  border: none;
  outline: none;
  background: transparent;
  font-family: inherit;
  font-size: 15px;
  color: var(--lf-text);
}

.s-input::placeholder {
  color: var(--lf-text-muted);
}

.s-btn {
  height: 42px;
  padding: 0 22px;
  border: none;
  border-radius: 11px;
  background: var(--lf-ink);
  color: #fff;
  font-family: inherit;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  transition: background 0.18s ease, transform 0.18s ease;
}

.s-btn:hover {
  background: #000;
  transform: translateY(-1px);
}

.hot-words {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 14px;
  font-size: 12.5px;
  color: var(--lf-text-muted);
}

.hot-words button {
  border: none;
  background: rgba(23, 24, 28, 0.05);
  color: var(--lf-text-secondary);
  font-family: inherit;
  font-size: 12.5px;
  padding: 4px 11px;
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.hot-words button:hover {
  background: #e6e8ec;
  color: var(--lf-text);
}

.hero-stats {
  display: flex;
  align-items: center;
  gap: 26px;
  margin-top: 34px;
}

.hstat strong {
  display: block;
  font-size: 26px;
  font-weight: 800;
  letter-spacing: -0.02em;
  line-height: 1.15;
  font-variant-numeric: tabular-nums;
  color: var(--lf-ink);
}

.hstat span {
  font-size: 12.5px;
  color: var(--lf-text-muted);
}

.hero-stats > i {
  width: 1px;
  height: 30px;
  background: var(--lf-border);
}

/* ---------- Hero 产品预览 ---------- */

.hero-visual {
  position: relative;
  padding: 26px 0 14px;
}

.mock-card {
  background: #fff;
  border: 1px solid rgba(232, 233, 235, 0.9);
  border-radius: 18px;
  padding: 16px 18px;
  box-shadow: 0 24px 60px -22px rgba(16, 24, 40, 0.24);
}

.mock-card.query {
  width: 86%;
  transform: rotate(-1.2deg);
}

.mock-card.match {
  width: 92%;
  margin-left: auto;
  margin-top: 12px;
  transform: rotate(0.8deg);
  display: flex;
  align-items: center;
  gap: 16px;
}

.mock-kicker {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11.5px;
  font-weight: 600;
  color: var(--lf-text-muted);
  margin-bottom: 6px;
}

.mock-kicker.success {
  color: #15803d;
}

.mock-kicker.success i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #16a34a;
}

.mock-text {
  font-size: 13px;
  line-height: 1.65;
  color: #333a46;
  margin-bottom: 10px;
}

.mock-match-main {
  flex: 1;
  min-width: 0;
}

.mock-item-title {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: -0.01em;
  margin-bottom: 4px;
}

.mock-reason {
  font-size: 12px;
  line-height: 1.55;
  color: var(--lf-text-secondary);
  margin-bottom: 10px;
}

.mock-chips {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.mock-chips span {
  font-size: 11.5px;
  color: var(--lf-text-secondary);
  background: #f3f4f6;
  padding: 2px 9px;
  border-radius: 999px;
  line-height: 1.6;
}

.mock-chips span.blue {
  color: var(--lf-primary-ink);
  background: var(--lf-primary-soft);
}

.mock-ring {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: conic-gradient(#2563eb 0 84.7%, #e6ecf7 84.7% 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.ring-inner {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  line-height: 1.1;
}

.ring-num {
  font-size: 15px;
  font-weight: 800;
  letter-spacing: -0.02em;
  color: var(--lf-primary-ink);
  font-variant-numeric: tabular-nums;
}

.ring-cap {
  font-size: 9.5px;
  color: var(--lf-text-muted);
  margin-top: 2px;
}

.mock-toast {
  position: absolute;
  top: 0;
  right: 4px;
  z-index: 2;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  background: #fff;
  border: 1px solid var(--lf-border);
  border-radius: 999px;
  padding: 7px 14px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--lf-text);
  box-shadow: 0 14px 34px -14px rgba(16, 24, 40, 0.24);
  transform: rotate(1.5deg);
}

.toast-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #16a34a;
  box-shadow: 0 0 0 3px rgba(22, 163, 74, 0.16);
}

/* ---------- Sections ---------- */

.section {
  max-width: 1200px;
  margin: 58px auto 0;
  padding: 0 24px;
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 20px;
}

.section-head h2 {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--lf-ink);
  margin-bottom: 4px;
}

.section-head p {
  color: var(--lf-text-secondary);
  font-size: 13.5px;
}

.more-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--lf-text-secondary);
  font-size: 13.5px;
  font-weight: 500;
  white-space: nowrap;
  transition: color 0.18s ease;
}

.more-link:hover {
  color: var(--lf-primary);
}

/* 类别入口 */
.cat-grid {
  display: grid;
  grid-template-columns: repeat(8, minmax(0, 1fr));
  gap: 12px;
}

.cat-tile {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 18px 8px 14px;
  background: #fff;
  border: 1px solid var(--lf-border);
  border-radius: 14px;
  box-shadow: var(--lf-shadow-sm);
  transition: transform 0.2s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.2s ease, border-color 0.2s ease;
}

.cat-tile:hover {
  transform: translateY(-3px);
  box-shadow: var(--lf-shadow);
  border-color: #d8dbe0;
}

.cat-icon {
  width: 44px;
  height: 44px;
  border-radius: 13px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.cat-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--lf-text);
  white-space: nowrap;
}

.skeleton-card {
  padding: 20px;
}

.empty-panel {
  padding: 30px 0;
}

/* 三步 */
.steps {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 30px;
}

.step {
  border-top: 1px solid #d5d8dd;
  padding-top: 18px;
}

.step-no {
  font-size: 12.5px;
  font-weight: 700;
  letter-spacing: 0.14em;
  color: var(--lf-primary);
}

.step h3 {
  margin: 10px 0 6px;
  font-size: 17px;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: var(--lf-ink);
}

.step p {
  font-size: 13.5px;
  line-height: 1.75;
  color: var(--lf-text-secondary);
}

/* CTA */
.cta-band {
  position: relative;
  overflow: hidden;
  background: #17181c;
  color: #fff;
  border-radius: 24px;
  padding: 40px 44px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
}

.cta-band::before {
  content: '';
  position: absolute;
  right: -80px;
  top: -120px;
  width: 340px;
  height: 340px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(37, 99, 235, 0.4), transparent 70%);
  pointer-events: none;
}

.cta-text {
  position: relative;
}

.cta-text h3 {
  font-size: 24px;
  font-weight: 700;
  letter-spacing: -0.02em;
  margin-bottom: 6px;
}

.cta-text p {
  color: rgba(255, 255, 255, 0.66);
  font-size: 14px;
}

.cta-actions {
  position: relative;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.cta-white {
  border: none;
  background: #fff;
  color: var(--lf-ink);
  font-weight: 600;
}

.cta-white:hover {
  background: #f1f2f4;
  color: var(--lf-ink);
}

.cta-ghost {
  border: 1px solid rgba(255, 255, 255, 0.26);
  background: transparent;
  color: #fff;
}

.cta-ghost:hover {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.4);
  color: #fff;
}

@media (max-width: 1080px) {
  .cat-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@media (max-width: 960px) {
  .hero-inner {
    grid-template-columns: 1fr;
    padding-top: 40px;
    gap: 28px;
  }

  .hero-visual {
    max-width: 560px;
  }

  .steps {
    grid-template-columns: 1fr;
    gap: 22px;
  }

  .cta-band {
    padding: 30px 26px;
  }

  .section {
    margin-top: 44px;
  }
}

@media (max-width: 560px) {
  .hero-inner {
    padding-left: 16px;
    padding-right: 16px;
  }

  .searchbar {
    padding-left: 12px;
  }

  .s-btn {
    padding: 0 14px;
  }

  .hero-stats {
    gap: 16px;
  }

  .hstat strong {
    font-size: 22px;
  }

  .hero-visual {
    display: none;
  }

  .cat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .cta-text h3 {
    font-size: 20px;
  }
}
</style>
