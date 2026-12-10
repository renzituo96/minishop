<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { shopApi } from '@/api/catalog'
import { AUDIT_STATUS_MAP } from '@/utils/format'

const route = useRoute()
const loading = ref(false)
const list = ref<any[]>([])
const query = reactive({
  keyword: '',
  auditStatus: route.query.auditStatus ? String(route.query.auditStatus) : ''
})

const columns = [
  { colKey: 'shopName', title: '店铺信息', minWidth: 240 },
  { colKey: 'goodsCount', title: '商品数', width: 90 },
  { colKey: 'auditStatus', title: '审核状态', width: 110 },
  { colKey: 'status', title: '营业状态', width: 100 },
  { colKey: 'op', title: '操作', width: 210 }
]

async function loadData() {
  loading.value = true
  try {
    list.value =
      (await shopApi.listAdmin({
        keyword: query.keyword || undefined,
        auditStatus: query.auditStatus || undefined
      })) || []
  } finally {
    loading.value = false
  }
}

async function auditShop(row: any, status: 'APPROVED' | 'REJECTED') {
  await shopApi.audit(row.id, {
    auditStatus: status,
    auditRemark: status === 'APPROVED' ? '入驻审核通过，已自动开通商家中心权限' : '资料不符，暂不通过'
  })
  MessagePlugin.success(status === 'APPROVED' ? '已批准该店铺入驻' : '已驳回入驻申请')
  await loadData()
}

async function toggleStatus(row: any) {
  const next = row.status === 1 ? 0 : 1
  await shopApi.updateStatus(row.id, next)
  MessagePlugin.success(next === 1 ? '已恢复营业' : '已关闭店铺')
  await loadData()
}

onMounted(loadData)
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <div class="console-toolbar">
        <div class="console-toolbar__left">
          <t-radio-group v-model="query.auditStatus" variant="default-filled" @change="loadData">
            <t-radio-button value="">全部店铺</t-radio-button>
            <t-radio-button value="PENDING">待审核</t-radio-button>
            <t-radio-button value="APPROVED">已通过</t-radio-button>
            <t-radio-button value="REJECTED">已驳回</t-radio-button>
          </t-radio-group>
        </div>
        <div class="console-toolbar__right">
          <t-input v-model="query.keyword" placeholder="搜索店铺名称" clearable style="width: 220px" @enter="loadData" />
          <t-button theme="primary" @click="loadData">查询</t-button>
        </div>
      </div>

      <t-table :data="list" :columns="columns" :loading="loading" row-key="id" bordered>
        <template #shopName="{ row }">
          <div style="display: flex; align-items: center; gap: 10px">
            <img :src="row.logo" style="width: 40px; height: 40px; border-radius: 8px; object-fit: cover" />
            <div>
              <strong>{{ row.shopName }}</strong>
              <div style="font-size: 12px; color: #8f959e">店主：{{ row.ownerUsername }} · {{ row.province }} {{ row.city }}</div>
            </div>
          </div>
        </template>
        <template #auditStatus="{ row }">
          <t-tag :theme="AUDIT_STATUS_MAP[row.auditStatus]?.theme || 'default'" variant="light" size="small">
            {{ AUDIT_STATUS_MAP[row.auditStatus]?.label || row.auditStatus }}
          </t-tag>
        </template>
        <template #status="{ row }">
          <t-tag :theme="row.status === 1 ? 'success' : 'default'" size="small">
            {{ row.status === 1 ? '营业中' : '已关闭' }}
          </t-tag>
        </template>
        <template #op="{ row }">
          <t-space size="small">
            <t-button v-if="row.auditStatus === 'PENDING'" size="small" theme="primary" @click="auditShop(row, 'APPROVED')">通过审核</t-button>
            <t-button v-if="row.auditStatus === 'PENDING'" size="small" theme="danger" variant="outline" @click="auditShop(row, 'REJECTED')">驳回</t-button>
            <t-button size="small" variant="text" @click="toggleStatus(row)">{{ row.status === 1 ? '关闭' : '开启' }}</t-button>
          </t-space>
        </template>
      </t-table>
    </div>
  </div>
</template>
