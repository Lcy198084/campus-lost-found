<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { createSeekPost } from '../api/seekPosts'
import type { SeekPostPayload } from '../api/types'
import ImagePicker from '../components/ImagePicker.vue'

const router = useRouter()

const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive<{
  title: string
  description: string
  imageUrl: string
  locationHint: string
  lostTime: string
}>({
  title: '',
  description: '',
  imageUrl: '',
  locationHint: '',
  lostTime: '',
})

const rules: FormRules = {
  title: [
    { required: true, message: '请填写寻物标题', trigger: 'blur' },
    { max: 100, message: '标题不能超过 100 字', trigger: 'blur' },
  ],
  description: [
    { required: true, message: '请描述丢失物品的情况', trigger: 'blur' },
    { min: 5, message: '描述至少填写 5 个字，信息越完整匹配越准确', trigger: 'blur' },
    { max: 1000, message: '描述不能超过 1000 字', trigger: 'blur' },
  ],
}

async function submit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  const payload: SeekPostPayload = {
    title: form.title.trim(),
    description: form.description.trim(),
    imageUrl: form.imageUrl || null,
    locationHint: form.locationHint.trim() || null,
    lostTime: form.lostTime || null,
  }
  loading.value = true
  try {
    const saved = await createSeekPost(payload)
    ElMessage.success('悬赏已发布，小守正在帮你翻招领处')
    router.replace(`/seek-posts/${saved.id}`)
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="form-page fade-up">
    <div class="back-row">
      <el-button text @click="router.back()">
        <el-icon class="mr-1"><ArrowLeft /></el-icon>返回
      </el-button>
    </div>

    <div class="page-heading">
      <div>
        <span class="kicker mono">[ 发悬赏 · WANTED ]</span>
        <h2>发布寻物启事</h2>
        <p>把你丢的东西描述出来，守夜人帮你去招领处翻一翻</p>
      </div>
    </div>

    <div class="panel form-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @submit.prevent="submit">
        <el-form-item label="寻物标题" prop="title">
          <el-input v-model="form.title" maxlength="100" placeholder="例如：寻找蓝色保温杯" />
        </el-form-item>

        <el-form-item label="详细描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="5"
            maxlength="1000"
            show-word-limit
            placeholder="描述物品的颜色、品牌、外观特征，以及丢失的经过，例如：昨天中午在二食堂吃饭时丢了一个蓝色不锈钢水杯，杯盖上有卡通贴纸，杯身有点划痕"
          />
        </el-form-item>

        <div class="form-row">
          <el-form-item label="可能丢失地点" prop="locationHint" class="form-col">
            <el-input v-model="form.locationHint" maxlength="100" placeholder="例如：二食堂二楼" />
          </el-form-item>
          <el-form-item label="可能丢失时间" prop="lostTime" class="form-col">
            <el-date-picker
              v-model="form.lostTime"
              type="datetime"
              placeholder="选择丢失时间（选填）"
              format="YYYY-MM-DD HH:mm"
              value-format="YYYY-MM-DD[T]HH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
        </div>

        <el-form-item label="参考照片（选填）" prop="imageUrl">
          <ImagePicker
            v-model="form.imageUrl"
            hint="有物品的照片就更好找了；支持 JPG、PNG、WEBP，不超过 5MB"
          />
        </el-form-item>

        <div class="night-tip">
          <span class="tip-label mono">[ 守夜人提示 ]</span>
          <p>发布后小守会立刻去招领处翻找相似的失物，结果通常几秒内出现在详情页，有新线索也会通过消息通知你。</p>
        </div>

        <div class="form-actions">
          <el-button size="large" @click="router.back()">取消</el-button>
          <el-button type="primary" size="large" :loading="loading" @click="submit">发布悬赏，开始寻找</el-button>
        </div>
      </el-form>
    </div>
  </div>
</template>

<style scoped>
.form-page {
  width: 100%;
  max-width: 780px;
  margin: 0 auto;
  padding: 24px 20px 56px;
}

.back-row {
  margin-bottom: 8px;
}

.kicker {
  display: block;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: var(--lf-amber);
  margin-bottom: 8px;
}

.mr-1 {
  margin-right: 5px;
}

.form-card {
  padding: 26px 28px 28px;
}

.form-row {
  display: flex;
  gap: 16px;
}

.form-col {
  flex: 1;
  min-width: 0;
}

.night-tip {
  margin-top: 6px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #0e1628;
  border: 1px dashed var(--lf-border);
}

.tip-label {
  display: block;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--lf-amber);
  margin-bottom: 4px;
}

.night-tip p {
  font-size: 13px;
  line-height: 1.7;
  color: var(--lf-text-secondary);
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 16px;
}

@media (max-width: 640px) {
  .form-row {
    flex-direction: column;
    gap: 0;
  }

  .form-card {
    padding: 20px 16px 22px;
  }
}
</style>
