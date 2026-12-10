<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { brandApi } from '@/api/catalog'
import ImageUploader from '@/components/ImageUploader.vue'

const loading = ref(false)
const keyword = ref('')
const list = ref<any[]>([])
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ name: '', logo: '', description: '', sortOrder: 0, status: 1 })

const columns = [
  { colKey: 'name', title: '品牌信息', width: 240 },
  { colKey: 'description', title: '品牌描述' },
  { colKey: 'sortOrder', title: '排序', width: 90 },
  { colKey: 'op', title: '操作', width: 160 }
]

async function loadData() {
  loading.value = true
  try {
    list.value = (await brandApi.list(keyword.value || undefined)) || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { name: '', logo: '', description: '', sortOrder: list.value.length + 1, status: 1 })
  dialogVisible.value = true
}

function openEdit(row: any) {
  editingId.value = row.id
  Object.assign(form, { name: row.name, logo: row.logo, description: row.description, sortOrder: row.sortOrder, status: row.status })
  dialogVisible.value = true
}

async function save() {
  if (!form.name.trim()) {
    MessagePlugin.warning('请填写品牌名称')
    return
  }
  if (editingId.value) {
    await brandApi.update(editingId.value, { ...form })
    MessagePlugin.success('品牌更新成功')
  } else {
    await brandApi.create({ ...form })
    MessagePlugin.success('品牌创建成功')
  }
  dialogVisible.value = false
  await loadData()
}

async function remove(id: number) {
  await brandApi.delete(id)
  MessagePlugin.success('品牌已删除')
  await loadData()
}

onMounted(loadData)
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <div class="console-toolbar">
        <div class="console-toolbar__left">
          <t-input v-model="keyword" placeholder="搜索品牌名" clearable style="width: 220px" @enter="loadData" />
          <t-button theme="primary" @click="loadData">查询</t-button>
        </div>
        <t-button theme="primary" @click="openCreate">新增品牌</t-button>
      </div>
      <t-table :data="list" :columns="columns" :loading="loading" row-key="id" bordered>
        <template #name="{ row }">
          <div style="display: flex; align-items: center; gap: 10px">
            <img :src="row.logo" style="width: 34px; height: 34px; border-radius: 8px; object-fit: cover" />
            <strong>{{ row.name }}</strong>
          </div>
        </template>
        <template #op="{ row }">
          <t-space size="small">
            <t-button size="small" variant="text" theme="primary" @click="openEdit(row)">编辑</t-button>
            <t-popconfirm content="确认删除该品牌？" @confirm="remove(row.id)">
              <t-button size="small" variant="text" theme="danger">删除</t-button>
            </t-popconfirm>
          </t-space>
        </template>
      </t-table>
    </div>

    <t-dialog v-model:visible="dialogVisible" :header="editingId ? '编辑品牌' : '新增品牌'" :on-confirm="save">
      <t-form label-width="90px">
        <t-form-item label="品牌 Logo">
          <ImageUploader
            v-model="form.logo"
            biz-type="brand"
            placeholder="上传品牌Logo"
            hint="支持 JPG / PNG / WEBP / GIF，建议 1:1 正方形图片，不超过 5MB"
          />
        </t-form-item>
        <t-form-item label="品牌名称"><t-input v-model="form.name" /></t-form-item>
        <t-form-item label="品牌简介"><t-textarea v-model="form.description" /></t-form-item>
        <t-form-item label="排序值"><t-input-number v-model="form.sortOrder" :min="0" /></t-form-item>
      </t-form>
    </t-dialog>
  </div>
</template>
