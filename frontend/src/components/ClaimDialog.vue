<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { createClaim } from '../api/claims'

const props = defineProps<{
  modelValue: boolean
  lostItemId: number
  seekPostId?: number | null
  itemTitle?: string
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  submitted: []
}>()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({ proof: '' })

const rules: FormRules = {
  proof: [
    { required: true, message: '请填写认领凭证', trigger: 'blur' },
    { min: 5, max: 500, message: '请填写 5 到 500 字的说明', trigger: 'blur' },
  ],
}

watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      form.proof = ''
      formRef.value?.clearValidate()
    }
  },
)

function close() {
  emit('update:modelValue', false)
}

function onVisibleChange(value: boolean) {
  emit('update:modelValue', value)
}

async function submit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await createClaim({
      lostItemId: props.lostItemId,
      seekPostId: props.seekPostId ?? null,
      proof: form.proof.trim(),
    })
    ElMessage.success('认领申请已提交，等待发布者审核')
    emit('submitted')
    close()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    width="min(520px, 92vw)"
    :close-on-click-modal="false"
    @update:model-value="onVisibleChange"
  >
    <template #header>
      <div class="dialog-head">
        <span class="dialog-kicker mono">[ 申请认领 · CLAIM ]</span>
        <span class="dialog-title serif">认领核验</span>
      </div>
    </template>
    <div v-if="itemTitle" class="claim-item">
      申请认领：<strong>{{ itemTitle }}</strong>
    </div>
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="请描述只有失主才知道的细节，方便发布者核验身份"
      class="claim-tip"
    />
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent>
      <el-form-item label="身份核验说明" prop="proof">
        <el-input
          v-model="form.proof"
          type="textarea"
          :rows="5"
          maxlength="500"
          show-word-limit
          placeholder="例如：物品的颜色、特征、丢失经过，或只有你才知道的标记"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="close">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">提交申请</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.dialog-head {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.dialog-kicker {
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: var(--lf-amber);
}

.dialog-title {
  font-size: 20px;
  font-weight: 800;
  letter-spacing: 0.02em;
  color: var(--lf-text);
}

.claim-item {
  margin-bottom: 12px;
  font-size: 15px;
  color: var(--lf-text);
}

.claim-tip {
  margin-bottom: 16px;
  border-radius: 10px;
}
</style>
