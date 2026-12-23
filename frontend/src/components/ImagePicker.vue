<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadImage } from '../api/files'

withDefaults(
  defineProps<{
    modelValue: string | null | undefined
    hint?: string
  }>(),
  {
    hint: '支持 JPG、PNG、WEBP、GIF，不超过 5MB',
  },
)

const emit = defineEmits<{
  'update:modelValue': [value: string | null]
}>()

const inputRef = ref<HTMLInputElement>()
const uploading = ref(false)

function pick() {
  inputRef.value?.click()
}

async function onChange(event: Event) {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  target.value = ''
  if (!file) {
    return
  }
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片不能超过 5MB')
    return
  }
  uploading.value = true
  try {
    const res = await uploadImage(file)
    emit('update:modelValue', res.url)
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    uploading.value = false
  }
}

function clear() {
  emit('update:modelValue', null)
}
</script>

<template>
  <div class="image-picker">
    <input ref="inputRef" type="file" accept="image/*" class="native-input" @change="onChange" />
    <div v-if="modelValue" class="preview-wrap">
      <img :src="modelValue" alt="已上传图片" class="preview-img" />
      <div class="preview-actions">
        <el-button size="small" :loading="uploading" @click="pick">更换照片</el-button>
        <el-button size="small" type="danger" plain @click="clear">移除</el-button>
      </div>
    </div>
    <button v-else type="button" class="drop" :disabled="uploading" @click="pick">
      <el-icon :size="24"><Picture /></el-icon>
      <span class="drop-title">{{ uploading ? '上传中…' : '上传照片' }}</span>
      <span class="drop-hint">{{ hint }}</span>
    </button>
  </div>
</template>

<style scoped>
.native-input {
  display: none;
}

.drop {
  width: 100%;
  min-height: 118px;
  border: 1.5px dashed #2e3d64;
  border-radius: 14px;
  background: rgba(15, 23, 41, 0.6);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: var(--lf-text-secondary);
  font-family: inherit;
  cursor: pointer;
  transition: border-color 0.18s ease, background 0.18s ease, color 0.18s ease;
}

.drop .el-icon {
  color: var(--lf-amber);
}

.drop:hover {
  border-color: rgba(255, 180, 84, 0.6);
  color: var(--lf-amber-strong);
  background: rgba(255, 180, 84, 0.05);
}

.drop:disabled {
  opacity: 0.6;
  cursor: wait;
}

.drop-title {
  font-size: 14px;
  font-weight: 600;
}

.drop-hint {
  font-size: 12px;
  color: var(--lf-text-muted);
}

.preview-wrap {
  display: flex;
  align-items: flex-end;
  gap: 14px;
  flex-wrap: wrap;
}

.preview-img {
  width: 168px;
  height: 118px;
  object-fit: cover;
  border-radius: 12px;
  border: 1px solid var(--lf-border);
  background: #0c1324;
}

.preview-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  padding-bottom: 4px;
}
</style>
