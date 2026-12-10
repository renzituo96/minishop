<script setup lang="ts">
import { computed, ref } from 'vue'
import { MessagePlugin } from 'tdesign-vue-next'
import { fileApi, type UploadBizType } from '@/api/file'

const ALLOWED_TYPES = new Set(['image/jpeg', 'image/png', 'image/webp', 'image/gif'])
const ALLOWED_EXTS = new Set(['jpg', 'jpeg', 'png', 'webp', 'gif'])

const props = withDefaults(
  defineProps<{
    modelValue: string | string[]
    bizType?: UploadBizType
    multiple?: boolean
    maxCount?: number
    maxSizeMb?: number
    variant?: 'square' | 'banner' | 'avatar' | 'compact'
    placeholder?: string
    hint?: string
  }>(),
  {
    bizType: 'common',
    multiple: false,
    maxCount: 6,
    maxSizeMb: 5,
    variant: 'square',
    placeholder: '上传图片',
    hint: ''
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: string | string[]): void
}>()

const inputRef = ref<HTMLInputElement | null>(null)
const uploading = ref(false)
const dragOver = ref(false)
const previewVisible = ref(false)
const previewUrl = ref('')

const imageList = computed<string[]>(() => {
  if (props.multiple) {
    return Array.isArray(props.modelValue) ? props.modelValue.filter(Boolean) : []
  }
  return typeof props.modelValue === 'string' && props.modelValue ? [props.modelValue] : []
})

const canAddMore = computed(() => {
  if (props.multiple) {
    return imageList.value.length < props.maxCount
  }
  return imageList.value.length === 0
})

function triggerSelect() {
  if (uploading.value) return
  inputRef.value?.click()
}

function validateFile(file: File): boolean {
  const ext = file.name.includes('.') ? file.name.split('.').pop()?.toLowerCase() || '' : ''
  if (ext === 'svg' || file.type === 'image/svg+xml') {
    MessagePlugin.warning('不支持 SVG 格式，请上传 JPG、PNG、WEBP 或 GIF 真实图片')
    return false
  }
  if ((file.type && !ALLOWED_TYPES.has(file.type)) || (ext && !ALLOWED_EXTS.has(ext))) {
    MessagePlugin.warning('仅支持上传 JPG、PNG、WEBP、GIF 格式图片')
    return false
  }
  if (file.size > props.maxSizeMb * 1024 * 1024) {
    MessagePlugin.warning(`图片大小不能超过 ${props.maxSizeMb}MB`)
    return false
  }
  return true
}

async function processFiles(files: File[]) {
  if (!files.length || uploading.value) return
  const remaining = props.multiple ? Math.max(0, props.maxCount - imageList.value.length) : 1
  if (remaining <= 0) {
    MessagePlugin.warning(`最多仅可上传 ${props.maxCount} 张图片`)
    return
  }

  const queue = files.slice(0, remaining).filter(validateFile)
  if (!queue.length) return

  uploading.value = true
  try {
    const uploadedUrls: string[] = []
    for (const file of queue) {
      const res = await fileApi.uploadImage(file, props.bizType)
      if (res?.url) {
        uploadedUrls.push(res.url)
      }
    }
    if (!uploadedUrls.length) return

    if (props.multiple) {
      emit('update:modelValue', [...imageList.value, ...uploadedUrls].slice(0, props.maxCount))
    } else {
      emit('update:modelValue', uploadedUrls[0])
    }
    MessagePlugin.success(uploadedUrls.length > 1 ? `已上传 ${uploadedUrls.length} 张图片` : '图片上传成功')
  } finally {
    uploading.value = false
    if (inputRef.value) {
      inputRef.value.value = ''
    }
  }
}

function handleFileChange(event: Event) {
  const target = event.target as HTMLInputElement
  const files = target.files ? Array.from(target.files) : []
  processFiles(files)
}

function handleDrop(event: DragEvent) {
  dragOver.value = false
  const files = event.dataTransfer?.files ? Array.from(event.dataTransfer.files) : []
  processFiles(files)
}

function removeAt(index: number) {
  if (props.multiple) {
    const next = [...imageList.value]
    next.splice(index, 1)
    emit('update:modelValue', next)
  } else {
    emit('update:modelValue', '')
  }
}

function openPreview(url: string) {
  previewUrl.value = url
  previewVisible.value = true
}
</script>

<template>
  <div :class="['img-uploader', `img-uploader--${variant}`]">
    <input
      ref="inputRef"
      type="file"
      accept=".jpg,.jpeg,.png,.webp,.gif,image/jpeg,image/png,image/webp,image/gif"
      :multiple="multiple"
      style="display: none"
      @change="handleFileChange"
    />

    <div class="img-uploader__list">
      <div v-for="(url, idx) in imageList" :key="`${url}-${idx}`" class="img-uploader__item">
        <img :src="url" alt="uploaded image" />
        <div class="img-uploader__mask">
          <button type="button" title="预览大图" @click.stop="openPreview(url)">
            <t-icon name="browse" size="16px" />
          </button>
          <button v-if="!multiple" type="button" title="重新上传" @click.stop="triggerSelect">
            <t-icon name="upload" size="16px" />
          </button>
          <button type="button" title="移除图片" @click.stop="removeAt(idx)">
            <t-icon name="delete" size="16px" />
          </button>
        </div>
      </div>

      <div
        v-if="canAddMore"
        :class="['img-uploader__trigger', { 'is-dragover': dragOver, 'is-loading': uploading }]"
        @click="triggerSelect"
        @dragover.prevent="dragOver = true"
        @dragleave.prevent="dragOver = false"
        @drop.prevent="handleDrop"
      >
        <t-loading v-if="uploading" size="small" />
        <template v-else>
          <t-icon name="add" :size="variant === 'compact' ? '18px' : '22px'" />
          <span v-if="variant !== 'compact'">{{ placeholder }}</span>
        </template>
      </div>
    </div>

    <div v-if="hint && variant !== 'compact'" class="img-uploader__hint">{{ hint }}</div>

    <t-dialog
      v-model:visible="previewVisible"
      header="图片预览"
      :footer="false"
      width="640px"
    >
      <div class="img-uploader__preview-body">
        <img :src="previewUrl" alt="preview" />
      </div>
    </t-dialog>
  </div>
</template>

<style lang="scss" scoped>
.img-uploader {
  display: flex;
  flex-direction: column;
  gap: 6px;

  &__list {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    align-items: center;
  }

  &__item,
  &__trigger {
    width: 104px;
    height: 104px;
    border-radius: 10px;
    overflow: hidden;
    position: relative;
    flex-shrink: 0;
  }

  &__item {
    border: 1px solid #e5e7eb;
    background: #f8fafc;
    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
      display: block;
    }
    &:hover .img-uploader__mask {
      opacity: 1;
    }
  }

  &__mask {
    position: absolute;
    inset: 0;
    background: rgba(15, 23, 42, 0.58);
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    opacity: 0;
    transition: opacity 0.16s ease;

    button {
      width: 28px;
      height: 28px;
      border-radius: 50%;
      border: none;
      background: rgba(255, 255, 255, 0.2);
      color: #ffffff;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      cursor: pointer;
      transition: background 0.15s;
      &:hover {
        background: rgba(255, 255, 255, 0.36);
      }
    }
  }

  &__trigger {
    border: 1.5px dashed #cbd5e1;
    background: #f8fafc;
    color: #64748b;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 4px;
    cursor: pointer;
    transition: all 0.16s ease;
    font-size: 12px;
    padding: 6px;
    text-align: center;

    &:hover,
    &.is-dragover {
      border-color: var(--shop-primary, #f42424);
      color: var(--shop-primary, #f42424);
      background: #fff5f5;
    }

    &.is-loading {
      cursor: wait;
    }
  }

  &__hint {
    font-size: 12px;
    color: #8f959e;
    line-height: 1.4;
  }

  &__preview-body {
    display: flex;
    justify-content: center;
    align-items: center;
    background: #f8fafc;
    border-radius: 8px;
    padding: 12px;
    img {
      max-width: 100%;
      max-height: 68vh;
      object-fit: contain;
      border-radius: 6px;
    }
  }

  &--banner {
    .img-uploader__item,
    .img-uploader__trigger {
      width: 260px;
      height: 112px;
    }
  }

  &--avatar {
    .img-uploader__item,
    .img-uploader__trigger {
      width: 88px;
      height: 88px;
      border-radius: 50%;
    }
  }

  &--compact {
    .img-uploader__item,
    .img-uploader__trigger {
      width: 44px;
      height: 44px;
      border-radius: 8px;
    }
    .img-uploader__mask {
      gap: 2px;
      button {
        width: 20px;
        height: 20px;
      }
    }
  }
}
</style>
