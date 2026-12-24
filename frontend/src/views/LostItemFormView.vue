<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { listCategories } from '../api/categories'
import { createLostItem, getLostItem, updateLostItem } from '../api/lostItems'
import type { CategoryView, LostItemPayload } from '../api/types'
import ImagePicker from '../components/ImagePicker.vue'
import { toDateTimeInput } from '../utils/format'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => route.name === 'lost-edit')
const itemId = computed(() => Number(route.params.id))

const formRef = ref<FormInstance>()
const loading = ref(false)
const initializing = ref(true)
const categories = ref<CategoryView[]>([])

const form = reactive<{
  title: string
  categoryId: number | undefined
  color: string
  brand: string
  location: string
  foundTime: string
  description: string
  imageUrl: string
}>({
  title: '',
  categoryId: undefined,
  color: '',
  brand: '',
  location: '',
  foundTime: '',
  description: '',
  imageUrl: '',
})

const rules: FormRules = {
  title: [
    { required: true, message: '请填写物品名称', trigger: 'blur' },
    { max: 100, message: '物品名称不能超过 100 字', trigger: 'blur' },
  ],
  description: [{ max: 1000, message: '描述不能超过 1000 字', trigger: 'blur' }],
}

async function submit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  const payload: LostItemPayload = {
    title: form.title.trim(),
    categoryId: typeof form.categoryId === 'number' ? form.categoryId : null,
    color: form.color.trim() || null,
    brand: form.brand.trim() || null,
    location: form.location.trim() || null,
    foundTime: form.foundTime || null,
    description: form.description.trim() || null,
    imageUrl: form.imageUrl || null,
  }
  loading.value = true
  try {
    const saved = isEdit.value
      ? await updateLostItem(itemId.value, payload)
      : await createLostItem(payload)
    ElMessage.success(isEdit.value ? '失物信息已更新' : '失物登记成功，已发布到失物招领')
    router.replace(`/lost-items/${saved.id}`)
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    categories.value = await listCategories()
    if (isEdit.value) {
      const item = await getLostItem(itemId.value)
      form.title = item.title
      form.categoryId = item.categoryId ?? undefined
      form.color = item.color ?? ''
      form.brand = item.brand ?? ''
      form.location = item.location ?? ''
      form.foundTime = toDateTimeInput(item.foundTime)
      form.description = item.description ?? ''
      form.imageUrl = item.imageUrl ?? ''
    }
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    initializing.value = false
  }
})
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
        <span class="kicker mono">{{ isEdit ? '[ 编辑失物 · EDIT ]' : '[ 登记失物 · NEW ITEM ]' }}</span>
        <h2>{{ isEdit ? '编辑失物信息' : '登记失物' }}</h2>
        <p>捡到东西了？花半分钟登记一下，写清颜色和地点，失主更容易找到它</p>
      </div>
    </div>

    <div class="panel form-card">
      <el-skeleton v-if="initializing" :rows="6" animated />
      <el-form
        v-else
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        size="large"
        @submit.prevent="submit"
      >
        <el-form-item label="物品名称" prop="title">
          <el-input v-model="form.title" maxlength="100" placeholder="例如：蓝色不锈钢保温杯" />
        </el-form-item>

        <div class="form-row">
          <el-form-item label="物品类别" prop="categoryId" class="form-col">
            <el-select v-model="form.categoryId" placeholder="选择类别（选填）" clearable style="width: 100%">
              <el-option
                v-for="category in categories"
                :key="category.id"
                :label="category.name"
                :value="category.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="拾取地点" prop="location" class="form-col">
            <el-input v-model="form.location" maxlength="100" placeholder="例如：二食堂二楼" />
          </el-form-item>
        </div>

        <div class="form-row">
          <el-form-item label="颜色" prop="color" class="form-col">
            <el-input v-model="form.color" maxlength="30" placeholder="例如：蓝色" />
          </el-form-item>
          <el-form-item label="品牌" prop="brand" class="form-col">
            <el-input v-model="form.brand" maxlength="50" placeholder="例如：膳魔师" />
          </el-form-item>
        </div>

        <el-form-item label="拾取时间" prop="foundTime">
          <el-date-picker
            v-model="form.foundTime"
            type="datetime"
            placeholder="选择拾取时间（选填）"
            format="YYYY-MM-DD HH:mm"
            value-format="YYYY-MM-DD[T]HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="物品描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="5"
            maxlength="1000"
            show-word-limit
            placeholder="描述物品的颜色、外观特征、有没有贴纸或划痕、在哪里捡到的等，描述越具体，越容易被失主认出来"
          />
        </el-form-item>

        <el-form-item label="物品照片（选填）" prop="imageUrl">
          <ImagePicker
            v-model="form.imageUrl"
            hint="拍一张物品的照片，失主一眼就能认出来；支持 JPG、PNG、WEBP，不超过 5MB"
          />
        </el-form-item>

        <div class="night-tip">
          <span class="tip-label mono">[ 小火龙提示 ]</span>
          <p>提交后，正在寻找失物的同学就能在失物招领里看到这件物品，小火龙也会把它推荐给正在寻找的悬赏。</p>
        </div>

        <div class="form-actions">
          <el-button size="large" @click="router.back()">取消</el-button>
          <el-button type="primary" size="large" :loading="loading" @click="submit">
            {{ isEdit ? '保存修改' : '提交登记' }}
          </el-button>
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
  background: #1e120f;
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
