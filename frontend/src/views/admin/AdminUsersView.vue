<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { userAdminApi } from '@/api/marketing'
import { formatMoney } from '@/utils/format'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', role: '' })

const createDialog = ref(false)
const createForm = reactive({
  username: '',
  password: '',
  nickname: '',
  role: 'BUYER',
  phone: '',
  email: ''
})

const ROLE_TAG: Record<string, { label: string; theme: 'primary' | 'success' | 'warning' }> = {
  ADMIN: { label: '管理员', theme: 'warning' },
  SELLER: { label: '商家', theme: 'primary' },
  BUYER: { label: '买家会员', theme: 'success' }
}

const columns = [
  { colKey: 'id', title: 'ID', width: 70 },
  { colKey: 'username', title: '用户名', width: 130 },
  { colKey: 'nickname', title: '昵称', width: 150 },
  { colKey: 'role', title: '角色', width: 110 },
  { colKey: 'phone', title: '手机号', width: 130 },
  { colKey: 'balance', title: '账户余额', width: 120 },
  { colKey: 'points', title: '积分', width: 80 },
  { colKey: 'status', title: '状态', width: 90 },
  { colKey: 'op', title: '操作', width: 170 }
]

async function loadData() {
  loading.value = true
  try {
    const res = await userAdminApi.page({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword || undefined,
      role: query.role || undefined
    })
    list.value = res?.records || []
    total.value = res?.total || 0
  } finally {
    loading.value = false
  }
}

async function createUser() {
  if (!createForm.username.trim() || !createForm.password.trim() || !createForm.nickname.trim()) {
    MessagePlugin.warning('请填写用户名、密码与昵称')
    return
  }
  await userAdminApi.create({ ...createForm })
  createDialog.value = false
  Object.assign(createForm, { username: '', password: '', nickname: '', role: 'BUYER', phone: '', email: '' })
  MessagePlugin.success('用户创建成功')
  await loadData()
}

async function toggleStatus(row: any) {
  const next = row.status === 1 ? 0 : 1
  await userAdminApi.updateStatus(row.id, next)
  MessagePlugin.success(next === 1 ? '已启用账号' : '已禁用账号')
  await loadData()
}

async function removeUser(id: number) {
  await userAdminApi.delete(id)
  MessagePlugin.success('用户已逻辑删除')
  await loadData()
}

onMounted(loadData)
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <div class="console-toolbar">
        <div class="console-toolbar__left">
          <t-radio-group v-model="query.role" variant="default-filled" @change="query.pageNum = 1; loadData()">
            <t-radio-button value="">全部角色</t-radio-button>
            <t-radio-button value="BUYER">买家会员</t-radio-button>
            <t-radio-button value="SELLER">商家账号</t-radio-button>
            <t-radio-button value="ADMIN">管理员</t-radio-button>
          </t-radio-group>
          <t-input v-model="query.keyword" placeholder="用户名/昵称/手机" clearable style="width: 210px" @enter="loadData" />
          <t-button theme="primary" @click="loadData">查询</t-button>
        </div>
        <div class="console-toolbar__right">
          <t-button theme="primary" @click="createDialog = true">新增用户</t-button>
        </div>
      </div>

      <t-table :data="list" :columns="columns" :loading="loading" row-key="id" bordered>
        <template #role="{ row }">
          <t-tag :theme="ROLE_TAG[row.role]?.theme || 'primary'" variant="light" size="small">
            {{ ROLE_TAG[row.role]?.label || row.role }}
          </t-tag>
        </template>
        <template #balance="{ row }">{{ formatMoney(row.balance) }}</template>
        <template #status="{ row }">
          <t-tag :theme="row.status === 1 ? 'success' : 'danger'" size="small">
            {{ row.status === 1 ? '正常' : '禁用' }}
          </t-tag>
        </template>
        <template #op="{ row }">
          <t-space size="small">
            <t-button size="small" variant="text" @click="toggleStatus(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </t-button>
            <t-popconfirm v-if="row.username !== 'admin'" content="确认删除该用户？" @confirm="removeUser(row.id)">
              <t-button size="small" variant="text" theme="danger">删除</t-button>
            </t-popconfirm>
          </t-space>
        </template>
      </t-table>

      <div style="margin-top: 16px; display: flex; justify-content: flex-end">
        <t-pagination v-model="query.pageNum" :page-size="query.pageSize" :total="total" @current-change="loadData" />
      </div>
    </div>

    <t-dialog v-model:visible="createDialog" header="新增系统用户（三层架构 UserController.create）" :on-confirm="createUser">
      <t-form label-width="86px">
        <t-form-item label="用户名"><t-input v-model="createForm.username" placeholder="3-32位唯一用户名" /></t-form-item>
        <t-form-item label="初始密码"><t-input v-model="createForm.password" type="password" placeholder="至少6位" /></t-form-item>
        <t-form-item label="展示昵称"><t-input v-model="createForm.nickname" /></t-form-item>
        <t-form-item label="账号角色">
          <t-select v-model="createForm.role">
            <t-option value="BUYER" label="买家会员 (BUYER)" />
            <t-option value="SELLER" label="商家账号 (SELLER)" />
            <t-option value="ADMIN" label="管理员 (ADMIN)" />
          </t-select>
        </t-form-item>
        <t-form-item label="手机号"><t-input v-model="createForm.phone" /></t-form-item>
        <t-form-item label="邮箱"><t-input v-model="createForm.email" /></t-form-item>
      </t-form>
    </t-dialog>
  </div>
</template>
