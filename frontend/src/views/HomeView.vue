<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Key, Mug, Postcard, Umbrella } from '@element-plus/icons-vue'
import { listCategories } from '../api/categories'
import { listLostItems } from '../api/lostItems'
import { listSeekPosts } from '../api/seekPosts'
import type { CategoryView, LostItemView, SeekPostView } from '../api/types'
import EmptyState from '../components/EmptyState.vue'
import KeeperGirl from '../components/KeeperGirl.vue'
import MascotBot from '../components/MascotBot.vue'
import { categoryMeta } from '../utils/categoryMeta'
import { formatDateTime, lostStatus, seekStatus } from '../utils/format'

const router = useRouter()
const keyword = ref('')
const recent = ref<LostItemView[]>([])
const seeks = ref<SeekPostView[]>([])
const categories = ref<CategoryView[]>([])
const loading = ref(true)
const stats = ref({ open: 0, seeking: 0, claimed: 0 })

const hotWords = ['水杯', '校园卡', '钥匙', '耳机', '雨伞']

const placeholders = [
  '试试搜：水杯',
  '试试搜：校园卡',
  '试试搜：钥匙',
  '试试搜：耳机',
  '试试搜：蓝牙耳机',
]
const placeholderIndex = ref(0)
let placeholderTimer: number | undefined

const placeholder = computed(() => placeholders[placeholderIndex.value])

const floatItems = [
  { icon: Mug, label: '保温杯', from: '#113c35', to: '#0c2a25', color: '#5ce1c4', cls: 'fi-1' },
  { icon: Postcard, label: '校园卡', from: '#3f221a', to: '#2b1712', color: '#ffb066', cls: 'fi-2' },
  { icon: Key, label: '钥匙', from: '#4a3a14', to: '#30260d', color: '#ffd166', cls: 'fi-3' },
  { icon: Umbrella, label: '雨伞', from: '#48203b', to: '#31152a', color: '#ff8fc0', cls: 'fi-4' },
]

const steps = [
  {
    no: 'STEP 01',
    title: '登记或悬赏',
    desc: '捡到东西，花半分钟把名字、颜色和地点登记下来；丢了东西，就发一张悬赏，把它的样子描述出来。',
  },
  {
    no: 'STEP 02',
    title: '看线索',
    desc: '小火龙会从招领处里挑出最像的几件，按匹配度排好，并告诉你它们像在哪里。',
  },
  {
    no: 'STEP 03',
    title: '核验认领',
    desc: '提交只有物主才知道的细节，发布者确认后，就能把东西带回家了。',
  },
]

function ntagFor(type: string) {
  if (type === 'success') {
    return 'green'
  }
  if (type === 'danger') {
    return 'hot'
  }
  if (type === 'info') {
    return 'mute'
  }
  return 'amber'
}

function isNew(item: LostItemView) {
  if (!item.createdAt) {
    return false
  }
  const created = new Date(item.createdAt.replace(' ', 'T')).getTime()
  return Date.now() - created < 24 * 3600 * 1000
}

function serial(id: number) {
  return `No.${String(id).padStart(6, '0')}`
}

async function load() {
  loading.value = true
  try {
    const [openRes, claimedRes, seekCountRes, recentRes, seekRes, categoryRes] = await Promise.all([
      listLostItems({ status: 'OPEN', page: 1, size: 1 }),
      listLostItems({ status: 'CLAIMED', page: 1, size: 1 }),
      listSeekPosts({ status: 'SEARCHING', page: 1, size: 1 }),
      listLostItems({ status: 'OPEN', page: 1, size: 6 }),
      listSeekPosts({ status: 'SEARCHING', page: 1, size: 3 }),
      listCategories(),
    ])
    stats.value = { open: openRes.total, claimed: claimedRes.total, seeking: seekCountRes.total }
    recent.value = recentRes.list
    seeks.value = seekRes.list
    categories.value = categoryRes
  } catch {
    recent.value = []
  } finally {
    loading.value = false
  }
}

function search() {
  const kw = keyword.value.trim()
  router.push({ path: '/search', query: kw ? { keyword: kw } : {} })
}

function searchWord(word: string) {
  keyword.value = word
  search()
}

onMounted(() => {
  load()
  placeholderTimer = window.setInterval(() => {
    placeholderIndex.value = (placeholderIndex.value + 1) % placeholders.length
  }, 3000)
})

onUnmounted(() => {
  if (placeholderTimer !== undefined) {
    window.clearInterval(placeholderTimer)
  }
})
</script>

<template>
  <div class="home fade-up">
    <!-- 首屏 -->
    <section class="hero-wrap">
      <div class="hero-inner">
        <div class="hero-copy">
          <span class="eyebrow mono"><i class="eyebrow-dot"></i>[ 小火龙招领处 · 校园失物招领 ]</span>
          <h1 class="serif">丢了东西，<br />先来这里<span class="hl">找找</span>。</h1>
          <p class="lead">
            丢了东西就描述出来，捡到东西就登记上来，小火龙帮你把线索对上。
          </p>

          <div class="searchbar">
            <el-icon class="s-icon" :size="18"><Search /></el-icon>
            <input
              v-model="keyword"
              class="s-input"
              :placeholder="placeholder"
              @keyup.enter="search"
            />
            <button class="s-btn" type="button" @click="search">翻一翻招领处</button>
          </div>

          <div class="hot-words">
            <span class="mono hot-label">大家在找</span>
            <button v-for="word in hotWords" :key="word" type="button" @click="searchWord(word)">
              # {{ word }}
            </button>
          </div>

          <div class="hero-stats">
            <div class="hstat">
              <span class="num mono">{{ stats.open }}</span>
              <span class="cap">件失物在等主人</span>
            </div>
            <i></i>
            <div class="hstat">
              <span class="num mono">{{ stats.seeking }}</span>
              <span class="cap">张悬赏正在寻找</span>
            </div>
            <i></i>
            <div class="hstat">
              <span class="num mono">{{ stats.claimed }}</span>
              <span class="cap">件东西已经回家</span>
            </div>
          </div>
        </div>

        <div class="hero-visual" aria-hidden="true">
          <div class="halo halo-amber"></div>
          <div class="halo halo-cyan"></div>

          <div
            v-for="fi in floatItems"
            :key="fi.label"
            class="float-item"
            :class="fi.cls"
            :style="{ background: `linear-gradient(135deg, ${fi.from}, ${fi.to})`, color: fi.color }"
          >
            <el-icon :size="20"><component :is="fi.icon" /></el-icon>
            <span class="fi-label">{{ fi.label }}</span>
          </div>

          <div class="keeper-wrap">
            <KeeperGirl />
          </div>
          <div class="bot-wrap">
            <MascotBot pose="wave" />
          </div>

          <div class="quote-bubble">
            <p>「东西丢了别着急，写清特征更容易找到。」</p>
            <span class="mono">—— 值班小火龙</span>
          </div>
        </div>
      </div>
    </section>

    <!-- 公告条 -->
    <div class="notice-bar">
      <span class="ntag hot">小火龙公告</span>
      <span class="notice-text">
        招领处现在有 <strong class="mono">{{ stats.open }}</strong> 件东西在等主人。捡到东西请及时登记，认领需要说清只有物主才知道的细节。
      </span>
      <span class="notice-sign mono">— 值班小火龙</span>
    </div>

    <!-- 版块 -->
    <section class="section">
      <div class="board-layout">
        <div class="board-main">
          <div class="section-head">
            <div>
              <h2 class="serif">[ 最新招领 ]</h2>
              <p>最近登记的失物</p>
            </div>
            <RouterLink to="/search?type=lost" class="more-link mono">全部失物 →</RouterLink>
          </div>

          <div v-if="loading" class="panel skeleton-panel">
            <el-skeleton :rows="5" animated />
          </div>
          <div v-else-if="recent.length > 0" class="panel thread-list">
            <RouterLink
              v-for="item in recent"
              :key="item.id"
              :to="`/lost-items/${item.id}`"
              class="thread-row"
            >
              <span
                class="thread-icon"
                :style="{
                  background: `linear-gradient(135deg, ${categoryMeta(item.categoryName).from}, ${categoryMeta(item.categoryName).to})`,
                  color: categoryMeta(item.categoryName).color,
                }"
              >
                <el-icon :size="21"><component :is="categoryMeta(item.categoryName).icon" /></el-icon>
              </span>
              <div class="thread-main">
                <div class="thread-title-row">
                  <span v-if="isNew(item)" class="ntag hot">新</span>
                  <span class="ntag mute">{{ serial(item.id) }}</span>
                  <h3 class="ellipsis-1">{{ item.title }}</h3>
                </div>
                <p class="thread-desc ellipsis-1">{{ item.description || '楼主没有写描述' }}</p>
                <div class="thread-meta mono">
                  <span>楼主 {{ item.publisherName || '匿名' }}</span>
                  <i>·</i>
                  <span>{{ item.location || '地点未填' }}</span>
                  <i>·</i>
                  <span>{{ formatDateTime(item.createdAt) }}</span>
                </div>
              </div>
              <div class="thread-side">
                <span class="ntag" :class="ntagFor(lostStatus(item.status).type)">
                  {{ lostStatus(item.status).label }}
                </span>
                <el-icon class="thread-arrow" :size="14"><ArrowRight /></el-icon>
              </div>
            </RouterLink>
          </div>
          <div v-else class="panel">
            <EmptyState text="招领处今晚很安静" sub="还没有人登记失物，捡到东西的话可以来发第一条" pose="box">
              <el-button type="primary" @click="router.push('/lost-items/new')">登记失物</el-button>
            </EmptyState>
          </div>
        </div>

        <aside class="board-side">
          <div class="panel keeper-card">
            <div class="keeper-card-head">
              <span class="ntag amber">值班中</span>
              <span class="mono on-duty">ON DUTY</span>
            </div>
            <div class="keeper-ava">
              <KeeperGirl :float="false" />
            </div>
            <div class="keeper-name serif">焰<span class="role">招领处值班小火龙</span></div>
            <p class="keeper-quote">「捡到或丢了东西，都可以来问我。」</p>
            <div class="keeper-bot mono">
              <span class="bot-dot"></span>助手 小火龙 小焰 在岗
            </div>
          </div>

          <div class="panel side-block">
            <div class="side-head">
              <h3 class="serif">[ 最新寻物 ]</h3>
              <RouterLink to="/search?type=seek" class="more-link mono">全部 →</RouterLink>
            </div>
            <div v-if="seeks.length > 0" class="side-threads">
              <RouterLink v-for="post in seeks" :key="post.id" :to="`/seek-posts/${post.id}`" class="side-thread">
                <div class="st-title ellipsis-1">
                  <span class="ntag hot">悬赏</span>{{ post.title }}
                </div>
                <div class="st-meta mono">
                  {{ seekStatus(post.status).label }} · {{ post.locationHint || '地点未填' }} · {{ formatDateTime(post.createdAt) }}
                </div>
              </RouterLink>
            </div>
            <p v-else class="side-empty">暂时没有悬赏，看来大家都把东西看管得很好。</p>
          </div>

          <div class="panel side-block">
            <div class="side-head">
              <h3 class="serif">[ 小提示 ]</h3>
            </div>
            <ul class="guide-list">
              <li><span class="mono">01</span>捡到东西先在招领处登记，写清颜色和地点</li>
              <li><span class="mono">02</span>丢了东西发一张悬赏，小火龙会帮你找线索</li>
              <li><span class="mono">03</span>认领时说说只有物主才知道的细节</li>
            </ul>
          </div>
        </aside>
      </div>
    </section>

    <!-- 类别版块 -->
    <section v-if="categories.length > 0" class="section">
      <div class="section-head">
        <div>
          <h2 class="serif">[ 招领处版块 ]</h2>
          <p>按类别翻一翻，也许就在里面</p>
        </div>
      </div>
      <div class="cat-grid">
        <RouterLink
          v-for="category in categories"
          :key="category.id"
          :to="{ path: '/search', query: { type: 'lost', categoryId: String(category.id) } }"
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

    <!-- 流程 -->
    <section class="section">
      <div class="section-head">
        <div>
          <h2 class="serif">[ 寻回流程 ]</h2>
          <p>从发布到认领，简单三步</p>
        </div>
      </div>
      <div class="steps">
        <div v-for="step in steps" :key="step.no" class="step panel">
          <span class="step-no mono">{{ step.no }}</span>
          <h3 class="serif">{{ step.title }}</h3>
          <p>{{ step.desc }}</p>
        </div>
      </div>
    </section>

    <!-- 底部横幅 -->
    <section class="section">
      <div class="cta-band">
        <div class="cta-text">
          <h3 class="serif">捡到东西，或者丢了东西？</h3>
          <p>登记或发布寻物只需要半分钟。</p>
        </div>
        <div class="cta-actions">
          <el-button size="large" class="cta-ghost" @click="router.push('/lost-items/new')">
            我捡到了东西
          </el-button>
          <el-button size="large" type="primary" @click="router.push('/seek-posts/new')">
            我丢了东西
          </el-button>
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
    radial-gradient(820px 420px at 88% -10%, rgba(64, 100, 214, 0.24), transparent 65%),
    radial-gradient(680px 380px at -4% 100%, rgba(255, 138, 61, 0.07), transparent 60%);
  pointer-events: none;
}

.hero-inner {
  position: relative;
  max-width: 1200px;
  margin: 0 auto;
  padding: 58px 24px 26px;
  display: grid;
  grid-template-columns: 1.05fr 0.95fr;
  gap: 40px;
  align-items: center;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 5px 12px;
  border-radius: 999px;
  background: rgba(255, 138, 61, 0.08);
  border: 1px solid rgba(255, 138, 61, 0.28);
  font-size: 12px;
  font-weight: 600;
  color: var(--lf-amber-strong);
  letter-spacing: 0.04em;
}

.eyebrow-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--lf-amber);
  box-shadow: 0 0 10px rgba(255, 138, 61, 0.9);
  animation: pulse-dot 2s ease-in-out infinite;
}

@keyframes pulse-dot {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.35;
  }
}

.hero-copy h1 {
  margin-top: 22px;
  font-size: clamp(36px, 4.4vw, 56px);
  line-height: 1.18;
  font-weight: 800;
  letter-spacing: 0.02em;
  color: var(--lf-text);
  text-shadow: 0 0 40px rgba(120, 150, 255, 0.18);
}

.hero-copy .hl {
  color: var(--lf-amber);
  text-shadow: 0 0 26px rgba(255, 138, 61, 0.45);
}

.lead {
  margin-top: 18px;
  max-width: 520px;
  font-size: 15px;
  line-height: 1.8;
  color: var(--lf-text-secondary);
}

.searchbar {
  display: flex;
  align-items: center;
  gap: 8px;
  max-width: 560px;
  margin-top: 28px;
  padding: 6px 6px 6px 16px;
  background: #1e120f;
  border: 1px solid #4a2c23;
  border-radius: 16px;
  box-shadow: 0 14px 34px -18px rgba(0, 0, 0, 0.8);
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}

.searchbar:focus-within {
  border-color: rgba(255, 138, 61, 0.65);
  box-shadow: 0 0 0 4px rgba(255, 138, 61, 0.12), 0 14px 34px -18px rgba(0, 0, 0, 0.8);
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
  font-size: 14.5px;
  color: var(--lf-text);
}

.s-input::placeholder {
  color: var(--lf-text-muted);
}

.s-btn {
  height: 42px;
  padding: 0 20px;
  border: none;
  border-radius: 11px;
  background: linear-gradient(135deg, #ffb46b, #ff8a3d);
  color: #221607;
  font-family: inherit;
  font-size: 14px;
  font-weight: 800;
  cursor: pointer;
  white-space: nowrap;
  box-shadow: 0 8px 20px -8px rgba(255, 138, 61, 0.7);
  transition: transform 0.18s ease, filter 0.18s ease;
}

.s-btn:hover {
  filter: brightness(1.05);
  transform: translateY(-1px);
}

.hot-words {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 14px;
  font-size: 13px;
  color: var(--lf-text-muted);
}

.hot-label {
  font-size: 12px;
  letter-spacing: 0.05em;
}

.hot-words button {
  border: 1px solid #3c231c;
  background: rgba(22, 32, 58, 0.7);
  color: #d2b8aa;
  font-family: var(--lf-font-mono);
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 999px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.hot-words button:hover {
  border-color: rgba(255, 138, 61, 0.5);
  color: var(--lf-amber-strong);
  background: var(--lf-amber-soft);
}

.hero-stats {
  display: flex;
  align-items: center;
  gap: 26px;
  margin-top: 34px;
}

.hstat {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.hstat .num {
  font-size: 26px;
  font-weight: 800;
  line-height: 1.15;
  font-variant-numeric: tabular-nums;
  color: var(--lf-amber-strong);
  text-shadow: 0 0 18px rgba(255, 138, 61, 0.3);
}

.hstat .cap {
  font-size: 13px;
  color: var(--lf-text-muted);
}

.hero-stats > i {
  width: 1px;
  height: 30px;
  background: #3c231c;
}

/* ---------- Hero 视觉：值班小火龙 + 小火龙 + 漂浮失物 ---------- */

.hero-visual {
  position: relative;
  height: 440px;
}

.halo {
  position: absolute;
  border-radius: 50%;
  filter: blur(2px);
  pointer-events: none;
}

.halo-amber {
  width: 300px;
  height: 300px;
  right: 10px;
  bottom: 0;
  background: radial-gradient(circle, rgba(255, 138, 61, 0.16), transparent 68%);
}

.halo-cyan {
  width: 260px;
  height: 260px;
  left: 10px;
  top: 10px;
  background: radial-gradient(circle, rgba(255, 209, 102, 0.12), transparent 68%);
}

.keeper-wrap {
  position: absolute;
  right: 34px;
  bottom: -8px;
  width: 280px;
  filter: drop-shadow(0 24px 40px rgba(0, 0, 0, 0.55));
}

.bot-wrap {
  position: absolute;
  left: 26px;
  bottom: 6px;
  width: 132px;
  filter: drop-shadow(0 16px 26px rgba(0, 0, 0, 0.5));
}

.bot-wrap :deep(.dragon-img) {
  transform: scaleX(-1);
}

.float-item {
  position: absolute;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px 8px 9px;
  border-radius: 14px;
  border: 1px solid rgba(160, 190, 255, 0.22);
  box-shadow: 0 14px 30px -14px rgba(0, 0, 0, 0.7);
  font-size: 12px;
  font-weight: 600;
  animation: float-y 5.2s ease-in-out infinite;
  z-index: 2;
}

.fi-label {
  color: #f3e2d5;
}

.fi-1 {
  left: 4px;
  top: 44px;
  animation-delay: 0.2s;
}

.fi-2 {
  right: 6px;
  top: 20px;
  animation-delay: 1.1s;
}

.fi-3 {
  left: 116px;
  top: 154px;
  animation-delay: 1.9s;
}

.fi-4 {
  right: 0;
  top: 176px;
  animation-delay: 2.6s;
}

@keyframes float-y {
  0%,
  100% {
    transform: translateY(0) rotate(-1.5deg);
  }
  50% {
    transform: translateY(-9px) rotate(1.5deg);
  }
}

.quote-bubble {
  position: absolute;
  left: 0;
  top: 6px;
  max-width: 230px;
  padding: 12px 14px;
  border-radius: 14px;
  background: rgba(18, 27, 48, 0.92);
  border: 1px solid #4c2c22;
  box-shadow: var(--lf-shadow);
  font-size: 13px;
  color: #f0e0d3;
  z-index: 3;
}

.quote-bubble::after {
  content: '';
  position: absolute;
  right: 26px;
  bottom: -7px;
  width: 12px;
  height: 12px;
  background: rgba(18, 27, 48, 0.92);
  border-right: 1px solid #4c2c22;
  border-bottom: 1px solid #4c2c22;
  transform: rotate(45deg);
}

.quote-bubble span {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: var(--lf-amber);
  text-align: right;
}

/* ---------- 公告条 ---------- */

.notice-bar {
  max-width: 1200px;
  margin: 14px auto 0;
  padding: 10px 24px;
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 13px;
  color: var(--lf-text-secondary);
}

.notice-text strong {
  color: var(--lf-amber-strong);
}

.notice-sign {
  margin-left: auto;
  font-size: 12px;
  color: var(--lf-text-muted);
}

/* ---------- 版块布局 ---------- */

.section {
  max-width: 1200px;
  margin: 40px auto 0;
  padding: 0 24px;
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.section-head h2 {
  font-size: 22px;
  font-weight: 800;
  letter-spacing: 0.02em;
  color: var(--lf-text);
  margin-bottom: 4px;
}

.section-head p {
  color: var(--lf-text-secondary);
  font-size: 13px;
}

.more-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--lf-amber);
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  transition: color 0.18s ease;
}

.more-link:hover {
  color: var(--lf-amber-strong);
}

.board-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 330px;
  gap: 22px;
  align-items: start;
}

.skeleton-panel {
  padding: 22px;
}

.thread-list {
  overflow: hidden;
}

.thread-row {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 18px;
  border-bottom: 1px dashed var(--lf-border);
  transition: background 0.18s ease;
}

.thread-row:last-child {
  border-bottom: none;
}

.thread-row:hover {
  background: rgba(255, 138, 61, 0.05);
}

.thread-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.thread-main {
  flex: 1;
  min-width: 0;
}

.thread-title-row {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 4px;
  min-width: 0;
}

.thread-title-row h3 {
  font-size: 15.5px;
  font-weight: 700;
  color: var(--lf-text);
  min-width: 0;
}

.thread-desc {
  font-size: 13px;
  color: var(--lf-text-secondary);
  margin-bottom: 6px;
}

.thread-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--lf-text-muted);
}

.thread-meta i {
  font-style: normal;
  opacity: 0.5;
}

.thread-side {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.thread-arrow {
  color: var(--lf-text-muted);
  transition: transform 0.18s ease, color 0.18s ease;
}

.thread-row:hover .thread-arrow {
  color: var(--lf-amber);
  transform: translateX(2px);
}

/* ---------- 侧栏 ---------- */

.board-side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.keeper-card {
  padding: 16px 18px 18px;
  background: linear-gradient(170deg, #2a1814, #1e120f);
  border-color: #4a2c23;
  position: relative;
  overflow: hidden;
}

.keeper-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.on-duty {
  font-size: 12px;
  letter-spacing: 0.14em;
  color: var(--lf-text-muted);
}

.keeper-ava {
  width: 108px;
  margin: 6px auto 2px;
  filter: drop-shadow(0 10px 18px rgba(0, 0, 0, 0.5));
}

.keeper-name {
  text-align: center;
  font-size: 19px;
  font-weight: 800;
  color: var(--lf-text);
}

.keeper-name .role {
  font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif;
  font-size: 12px;
  font-weight: 500;
  color: var(--lf-text-muted);
  margin-left: 8px;
}

.keeper-quote {
  margin-top: 8px;
  text-align: center;
  font-size: 13px;
  color: #ecd9ca;
}

.keeper-bot {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--lf-border);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  font-size: 12px;
  color: var(--lf-text-secondary);
}

.bot-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--lf-cyan);
  box-shadow: 0 0 8px rgba(255, 209, 102, 0.9);
  animation: pulse-dot 2.2s ease-in-out infinite;
}

.side-block {
  padding: 16px 18px;
}

.side-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.side-head h3 {
  font-size: 15px;
  font-weight: 800;
  color: var(--lf-text);
  letter-spacing: 0.02em;
}

.side-threads {
  display: flex;
  flex-direction: column;
}

.side-thread {
  padding: 9px 0;
  border-bottom: 1px dashed var(--lf-border);
  display: block;
}

.side-thread:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.side-thread:first-child {
  padding-top: 2px;
}

.st-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--lf-text);
  transition: color 0.18s ease;
}

.side-thread:hover .st-title {
  color: var(--lf-amber-strong);
}

.st-meta {
  margin-top: 3px;
  font-size: 12px;
  color: var(--lf-text-muted);
}

.side-empty {
  font-size: 13px;
  color: var(--lf-text-muted);
  line-height: 1.7;
}

.guide-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.guide-list li {
  display: flex;
  gap: 9px;
  font-size: 13px;
  color: var(--lf-text-secondary);
  line-height: 1.65;
}

.guide-list li span {
  color: var(--lf-amber);
  font-size: 12px;
  flex-shrink: 0;
  margin-top: 1px;
}

/* ---------- 类别 ---------- */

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
  padding: 18px 8px 15px;
  background: var(--lf-surface);
  border: 1px solid var(--lf-border);
  border-radius: 14px;
  transition: transform 0.2s cubic-bezier(0.22, 1, 0.36, 1), border-color 0.2s ease, box-shadow 0.2s ease;
}

.cat-tile:hover {
  transform: translateY(-3px);
  border-color: rgba(255, 138, 61, 0.45);
  box-shadow: 0 12px 26px -14px rgba(0, 0, 0, 0.7), 0 0 20px rgba(255, 138, 61, 0.1);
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
  font-weight: 600;
  color: var(--lf-text);
  white-space: nowrap;
}

/* ---------- 流程 ---------- */

.steps {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
}

.step {
  padding: 22px 22px 24px;
  position: relative;
  overflow: hidden;
}

.step::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  width: 100%;
  height: 2px;
  background: linear-gradient(90deg, rgba(255, 138, 61, 0.65), transparent);
}

.step-no {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.12em;
  color: var(--lf-amber);
}

.step h3 {
  margin: 10px 0 6px;
  font-size: 17px;
  font-weight: 800;
  color: var(--lf-text);
}

.step p {
  font-size: 13.5px;
  line-height: 1.75;
  color: var(--lf-text-secondary);
}

/* ---------- CTA ---------- */

.cta-band {
  position: relative;
  overflow: hidden;
  background: linear-gradient(140deg, #3f221a, #121d38 55%, #101829);
  border: 1px solid #4a2c23;
  color: #fff;
  border-radius: 22px;
  padding: 36px 42px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
}

.cta-band::before {
  content: '';
  position: absolute;
  right: -60px;
  top: -140px;
  width: 340px;
  height: 340px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 138, 61, 0.22), transparent 68%);
  pointer-events: none;
}

.cta-text {
  position: relative;
}

.cta-text h3 {
  font-size: 24px;
  font-weight: 800;
  letter-spacing: 0.02em;
  margin-bottom: 6px;
  color: #f3f6ff;
}

.cta-text p {
  color: rgba(214, 224, 245, 0.66);
  font-size: 13.5px;
}

.cta-actions {
  position: relative;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.cta-ghost {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.22);
  color: #eef2ff;
}

.cta-ghost:hover {
  background: rgba(255, 255, 255, 0.12);
  border-color: rgba(255, 255, 255, 0.38);
  color: #fff;
}

@media (max-width: 1080px) {
  .cat-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@media (max-width: 980px) {
  .hero-inner {
    grid-template-columns: 1fr;
    padding-top: 38px;
    gap: 26px;
  }

  .hero-visual {
    height: 380px;
    max-width: 540px;
  }

  .keeper-wrap {
    width: 240px;
    right: 20px;
  }

  .board-layout {
    grid-template-columns: 1fr;
  }

  .steps {
    grid-template-columns: 1fr;
  }

  .cta-band {
    padding: 28px 24px;
  }
}

@media (max-width: 620px) {
  .hero-inner {
    padding-left: 16px;
    padding-right: 16px;
  }

  .hero-visual {
    height: 330px;
  }

  .keeper-wrap {
    width: 200px;
    right: 8px;
  }

  .bot-wrap {
    width: 104px;
    left: 4px;
  }

  .float-item {
    padding: 6px 9px 6px 7px;
    font-size: 12px;
  }

  .fi-3 {
    left: 84px;
    top: 128px;
  }

  .quote-bubble {
    max-width: 185px;
    font-size: 12px;
    top: 0;
  }

  .s-btn {
    padding: 0 12px;
    font-size: 13px;
  }

  .hero-stats {
    gap: 14px;
  }

  .hstat .num {
    font-size: 22px;
  }

  .cat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .notice-sign {
    margin-left: 0;
  }

  .thread-side .ntag {
    display: none;
  }
}
</style>
