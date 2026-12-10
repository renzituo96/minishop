<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { categoryApi } from '@/api/catalog'

const loading = ref(false)
const list = ref<any[]>([])
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ parentId: 0, name: '', icon: 'app', sortOrder: 0, status: 1 })

const rootCategories = computed(() => list.value.filter(c => c.parentId === 0))

const columns = [
  { colKey: 'id', title: 'ID', width: 70 },
  { colKey: 'name', title: '分类名称' },
  { colKey: 'parentId', title: '所属上级', width: 160 },
  { colKey: 'sortOrder', title: '排序', width: 90 },
  { colKey: 'op', title: '操作', width: 160 }
]

async function loadData() {
  loading.value = true
  try {
    list.value = (await categoryApi.list()) || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { parentId: 0, name: '', icon: 'app', sortOrder: list.value.length + 1, status: 1 })
  dialogVisible.value = true
}

function openEdit(row: any) {
  editingId.value = row.id
  Object.assign(form, { parentId: row.parentId, name: row.name, icon: row.icon || 'app', sortOrder: row.sortOrder, status: row.status })
  dialogVisible.value = true
}

async function save() {
  if (!form.name.trim()) {
    MessagePlugin.warning('请填写分类名称')
    return
  }
  if (editingId.value) {
    await categoryApi.update(editingId.value, { ...form })
    MessagePlugin.success('分类更新成功')
  } else {
    await categoryApi.create({ ...form })
    MessagePlugin.success('分类创建成功')
  }
  dialogVisible.value = false
  await loadData()
}

async function remove(id: number) {
  await categoryApi.delete(id)
  MessagePlugin.success('分类已删除')
  await loadData()
}

function parentName(pid: number) {
  if (!pid) return '顶级分类'
  return list.value.find(c => c.id === pid)?.name || '-'
}

onMounted(loadData)
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <div class="console-toolbar">
        <h3>商品分类管理（共 {{ list.length }} 个）</h3>
        <t-button theme="primary" @click="openCreate">新增分类</t-button>
      </div>
      <t-table :data="list" :columns="columns" :loading="loading" row-key="id" bordered>
        <template #parentId="{ row }">
          <t-tag :theme="row.parentId === 0 ? 'primary' : 'default'" variant="light" size="small">
            {{ parentName(row.parentId) }}
          </t-tag>
        </template>
        <template #op="{ row }">
          <t-space size="small">
            <t-button size="small" variant="text" theme="primary" @click="openEdit(row)">编辑</t-button>
            <t-popconfirm content="确认删除该分类？" @confirm="remove(row.id)">
              <t-button size="small" variant="text" theme="danger">删除</t-button>
            </t-popconfirm>
          </t-space>
        </template>
      </t-table>
    </div>

    <t-dialog v-model:visible="dialogVisible" :header="editingId ? '编辑分类' : '新增商品分类'" :on-confirm="save">
      <t-form label-width="90px">
        <t-form-item label="上级分类">
          <t-select v-model="form.parentId">
            <t-option :value="0" label="顶级分类" />
            <t-option v-for="c in rootCategories" :key="c.id" :value="c.id" :label="c.name" />
          </t-select>
        </t-form-item>
        <t-form-item label="分类名称"><t-input v-model="form.name" /></t-form-item>
        <t-form-item label="图标名"><t-input v-model="form.icon" placeholder="TDesign 图标名如 mobile/laptop" /></t-form-item>
        <t-form-item label="排序值"><t-input-number v-model="form.sortOrder" :min="0" /></t-form-item>
      </t-form>
    </t-dialog>
  </div>
</template>
