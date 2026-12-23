<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { CircleCheck, DataAnalysis, MagicStick } from '@element-plus/icons-vue'
import { listLostItems } from '../api/lostItems'
import { listSeekPosts } from '../api/seekPosts'
import type { LostItemView } from '../api/types'
import LostItemCard from '../components/LostItemCard.vue'

const router = useRouter()
const keyword = ref('')
const recent = ref<LostItemView[]>([])
const loading = ref(true)
const stats = ref({ open: 0, seeking: 0, claimed: 0 })

const features = [
  {
    icon: MagicStick,
    color: '#4a6cf7',
    bg: '#eef1ff',
    title: '语义理解，表述不同也能匹配',
    desc: 'bge 向量检索与关键词召回双路并行，寻物描述贴近真实情况即可，不必和登记文案一字不差。',
  },
  {
    icon: DataAnalysis,
    color: '#16a34a',
    bg: '#ecfdf3',
    title: '大模型精排，给出匹配理由',
    desc: '综合颜色、品牌、地点等属性与语义相似度打分排序，同时说明匹配原因，方便快速判断。',
  },
  {
    icon: CircleCheck,
    color: '#d97706',
    bg: '#fff7e8',
    title: '认领核验，全程消息提醒',
    desc: '提交认领凭证，发布者审核后自动流转状态，发现候选和处理结果都会第一时间通知。',
  },
]

async function load() {
  loading.value = true
  try {
    const [openRes, claimedRes, seekRes, recentRes] = await Promise.all([
      listLostItems({ status: 'OPEN', page: 1, size: 1 }),
      listLostItems({ status: 'CLAIMED', page: 1, size: 1 }),
      listSeekPosts({ status: 'SEARCHING', page: 1, size: 1 }),
      listLostItems({ status: 'OPEN', page: 1, size: 8 }),
    ])
    stats.value = { open: openRes.total, claimed: claimedRes.total, seeking: seekRes.total }
    recent.value = recentRes.list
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

onMounted(load)
</script>

<template>
  <div class="home fade-up">
    <section class="hero-wrap">
      <div class="hero">
        <div class="hero-glow glow-a"></div>
        <div class="hero-glow glow-b"></div>
        <div class="hero-content">
          <span class="eyebrow">AI 语义匹配 · 两阶段召回精排</span>
          <h1>丢了别慌，AI 帮你找回</h1>
          <p class="hero-desc">
            拾到物品登记一条信息，失主发布一段描述，系统通过语义向量与关键词双路召回，再经大模型精排给出最可能的失物候选
          </p>

          <div class="hero-search">
            <el-input
              v-model="keyword"
              size="large"
              placeholder="搜索失物名称、描述或地点，例如：蓝色保温杯"
              clearable
              @keyup.enter="search"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <el-button type="primary" size="large" @click="search">搜索失物</el-button>
          </div>

          <div class="hero-stats">
            <div class="stat">
              <div class="stat-num">{{ stats.open }}</div>
              <div class="stat-label">在库待认领失物</div>
            </div>
            <div class="stat-divider"></div>
            <div class="stat">
              <div class="stat-num">{{ stats.seeking }}</div>
              <div class="stat-label">正在寻找的启事</div>
            </div>
            <div class="stat-divider"></div>
            <div class="stat">
              <div class="stat-num">{{ stats.claimed }}</div>
              <div class="stat-label">已成功认领</div>
            </div>
          </div>
        </div>

        <div class="hero-visual">
          <div class="visual-card card-a">
            <span class="visual-tag">寻物描述</span>
            <p>蓝色不锈钢水杯，杯盖有卡通贴纸，昨天在二食堂丢的</p>
          </div>
          <div class="visual-arrow">
            <el-icon :size="22"><Right /></el-icon>
          </div>
          <div class="visual-card card-b">
            <div class="visual-match">
              <span class="visual-tag success">匹配分 84.7</span>
              <span class="visual-source">混合召回</span>
            </div>
            <p class="visual-title">蓝色不锈钢保温杯</p>
            <p class="visual-reason">颜色一致，地点一致，语义描述接近，关键词重合</p>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <div>
          <h2>系统能帮你做什么</h2>
          <p>从发布描述到认领核验，一条完整的找回链路</p>
        </div>
      </div>
      <div class="feature-grid">
        <div v-for="feature in features" :key="feature.title" class="feature-card">
          <span class="feature-icon" :style="{ color: feature.color, background: feature.bg }">
            <el-icon :size="24"><component :is="feature.icon" /></el-icon>
          </span>
          <h3>{{ feature.title }}</h3>
          <p>{{ feature.desc }}</p>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <div>
          <h2>最新登记的失物</h2>
          <p>刚被捡到并登记的物品，也许就有你的</p>
        </div>
        <RouterLink to="/lost-items" class="more-link">
          查看全部<el-icon><ArrowRight /></el-icon>
        </RouterLink>
      </div>

      <div v-if="loading" class="card-grid">
        <div v-for="n in 4" :key="n" class="skeleton-card panel">
          <el-skeleton :rows="3" animated />
        </div>
      </div>
      <div v-else-if="recent.length === 0" class="panel empty-panel">
        <el-empty description="还没有登记的失物">
          <el-button type="primary" round @click="router.push('/lost-items/new')">登记第一条失物</el-button>
        </el-empty>
      </div>
      <div v-else class="card-grid">
        <LostItemCard v-for="item in recent" :key="item.id" :item="item" />
      </div>
    </section>

    <section class="cta-band">
      <div class="cta-text">
        <h3>捡到东西或者丢了东西？</h3>
        <p>登记只需要半分钟，剩下的交给 AI 匹配和全校同学</p>
      </div>
      <div class="cta-actions">
        <el-button size="large" round class="cta-btn-light" @click="router.push('/lost-items/new')">
          我捡到了东西
        </el-button>
        <el-button size="large" round class="cta-btn-primary" @click="router.push('/seek-posts/new')">
          我丢了东西
        </el-button>
      </div>
    </section>
  </div>
</template>

<style scoped>
.home {
  width: 100%;
  max-width: 1160px;
  margin: 0 auto;
  padding: 26px 20px 56px;
}

.hero {
  position: relative;
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 32px;
  align-items: center;
  padding: 44px 44px 40px;
  border-radius: 26px;
  background: linear-gradient(125deg, #3d5afe 0%, #4a6cf7 42%, #6d8bff 100%);
  color: #fff;
  overflow: hidden;
  box-shadow: 0 20px 48px rgba(61, 90, 254, 0.28);
}

.hero-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(6px);
  pointer-events: none;
}

.glow-a {
  width: 320px;
  height: 320px;
  right: -80px;
  top: -120px;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.22), transparent 70%);
}

.glow-b {
  width: 260px;
  height: 260px;
  left: -90px;
  bottom: -130px;
  background: radial-gradient(circle, rgba(124, 255, 214, 0.2), transparent 70%);
}

.hero-content {
  position: relative;
  z-index: 1;
}

.eyebrow {
  display: inline-block;
  font-size: 12.5px;
  letter-spacing: 0.5px;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.22);
  margin-bottom: 16px;
}

.hero h1 {
  font-size: 36px;
  font-weight: 800;
  letter-spacing: 0.5px;
  margin-bottom: 12px;
}

.hero-desc {
  font-size: 15px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.86);
  max-width: 520px;
  margin-bottom: 24px;
}

.hero-search {
  display: flex;
  gap: 10px;
  max-width: 540px;
  margin-bottom: 26px;
}

.hero-search .el-input {
  flex: 1;
}

.hero-search :deep(.el-input__wrapper) {
  border-radius: 12px;
  box-shadow: none;
  padding: 4px 14px;
}

.hero-search :deep(.el-button) {
  border-radius: 12px;
  border: none;
  background: #fff;
  color: #3d5afe;
  font-weight: 600;
  padding: 0 22px;
}

.hero-search :deep(.el-button:hover) {
  background: #f2f5ff;
  color: #3d5afe;
}

.hero-stats {
  display: flex;
  align-items: center;
  gap: 26px;
}

.stat-num {
  font-size: 26px;
  font-weight: 800;
  line-height: 1.2;
}

.stat-label {
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.78);
  margin-top: 2px;
}

.stat-divider {
  width: 1px;
  height: 34px;
  background: rgba(255, 255, 255, 0.22);
}

.hero-visual {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.visual-card {
  background: rgba(255, 255, 255, 0.96);
  color: var(--lf-text);
  border-radius: 16px;
  padding: 14px 16px;
  box-shadow: 0 12px 30px rgba(20, 34, 90, 0.18);
  font-size: 13px;
  line-height: 1.6;
}

.card-a {
  margin-right: 26px;
}

.card-b {
  margin-left: 26px;
}

.visual-tag {
  display: inline-block;
  font-size: 11.5px;
  font-weight: 600;
  color: #3d5afe;
  background: #eef1ff;
  border-radius: 6px;
  padding: 1px 8px;
  margin-bottom: 6px;
}

.visual-tag.success {
  color: #16a34a;
  background: #e9fbf0;
}

.visual-match {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.visual-source {
  font-size: 11.5px;
  color: var(--lf-text-muted);
}

.visual-title {
  font-weight: 700;
  font-size: 14px;
  margin-bottom: 2px;
}

.visual-reason {
  color: var(--lf-text-secondary);
  font-size: 12.5px;
}

.visual-arrow {
  align-self: center;
  color: rgba(255, 255, 255, 0.85);
  transform: rotate(90deg);
}

.section {
  margin-top: 42px;
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 18px;
  gap: 12px;
}

.section-head h2 {
  font-size: 22px;
  font-weight: 700;
  margin-bottom: 4px;
}

.section-head p {
  color: var(--lf-text-secondary);
  font-size: 14px;
}

.more-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--el-color-primary);
  font-weight: 500;
  white-space: nowrap;
}

.more-link:hover {
  color: var(--el-color-primary-dark-2);
}

.feature-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
}

.feature-card {
  padding: 22px 22px 24px;
  background: #fff;
  border: 1px solid var(--lf-border);
  border-radius: var(--lf-radius);
  box-shadow: 0 4px 16px rgba(31, 45, 84, 0.05);
}

.feature-icon {
  display: inline-flex;
  width: 46px;
  height: 46px;
  border-radius: 13px;
  align-items: center;
  justify-content: center;
  margin-bottom: 14px;
}

.feature-card h3 {
  font-size: 16px;
  font-weight: 700;
  margin-bottom: 8px;
}

.feature-card p {
  color: var(--lf-text-secondary);
  font-size: 13.5px;
  line-height: 1.65;
}

.skeleton-card {
  padding: 20px;
}

.empty-panel {
  padding: 26px 0;
}

.cta-band {
  margin-top: 44px;
  padding: 28px 34px;
  border-radius: 22px;
  background: linear-gradient(120deg, #101a3d, #1d2b5e 60%, #2b3f86);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}

.cta-text h3 {
  font-size: 20px;
  font-weight: 700;
  margin-bottom: 4px;
}

.cta-text p {
  color: rgba(255, 255, 255, 0.76);
  font-size: 13.5px;
}

.cta-actions {
  display: flex;
  gap: 10px;
}

.cta-btn-light {
  border: none;
  background: rgba(255, 255, 255, 0.14);
  color: #fff;
}

.cta-btn-light:hover {
  background: rgba(255, 255, 255, 0.22);
  color: #fff;
}

.cta-btn-primary {
  border: none;
  background: #4a6cf7;
  color: #fff;
}

.cta-btn-primary:hover {
  background: #6d8bff;
  color: #fff;
}

@media (max-width: 960px) {
  .hero {
    grid-template-columns: 1fr;
    padding: 32px 26px;
  }

  .hero h1 {
    font-size: 28px;
  }

  .feature-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 560px) {
  .hero-search {
    flex-direction: column;
  }

  .hero-stats {
    gap: 16px;
  }

  .stat-num {
    font-size: 22px;
  }

  .visual-arrow {
    transform: rotate(0deg);
  }
}
</style>
