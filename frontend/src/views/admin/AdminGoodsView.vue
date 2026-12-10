<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { goodsApi } from '@/api/catalog'
import { AUDIT_STATUS_MAP, formatMoney } from '@/utils/format'

const route = useRoute()
const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  auditStatus: route.query.auditStatus ? String(route.query.auditStatus) : ''
})

const columns = [
  { colKey: 'name', title: '商品信息', minWidth: 260 },
  { colKey: 'price', title: '售价', width: 110 },
  { colKey: 'stock', title: '库存', width: 80 },
  { colKey: 'salesCount', title: '销量', width: 80 },
  { colKey: 'auditStatus', title: '审核状态', width: 100 },
  { colKey: 'marketEnable', title: '上下架', width: 90 },
  { colKey: 'op', title: '治理操作', width: 210 }
]

async function loadData() {
  loading.value = true
  try {
    const res = await goodsApi.pageAdmin({
      ...query,
      auditStatus: query.auditStatus || undefined
    })
    list.value = res?.records || []
    total.value = res?.total || 0
  } finally {
    loading.value = false
  }
}

async function handleAudit(row: any, status: 'APPROVED' | 'REJECTED') {
  await goodsApi.audit(row.id, {
    auditStatus: status,
    auditRemark: status === 'APPROVED' ? '平台审核通过，准予展示销售' : '信息不完整，请完善后重新提交'
  })
  MessagePlugin.success(status === 'APPROVED' ? '商品审核通过' : '商品已驳回')
  await loadData()
}

async function toggleMarket(row: any) {
  await goodsApi.toggleMarket(row.id, row.marketEnable === 1 ? 0 : 1)
  MessagePlugin.success('已更新上下架状态')
  await loadData()
}

onMounted(loadData)
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <div class="console-toolbar">
        <div class="console-toolbar__left">
          <t-radio-group v-model="query.auditStatus" variant="default-filled" @change="query.pageNum = 1; loadData()">
            <t-radio-button value="">全部商品</t-radio-button>
            <t-radio-button value="PENDING">待审核</t-radio-button>
            <t-radio-button value="APPROVED">已通过</t-radio-button>
            <t-radio-button value="REJECTED">已驳回</t-radio-button>
          </t-radio-group>
        </div>
        <div class="console-toolbar__right">
          <t-input v-model="query.keyword" placeholder="搜索商品名称" clearable style="width: 220px" @enter="loadData" />
          <t-button theme="primary" @click="loadData">查询</t-button>
        </div>
      </div>

      <t-table :data="list" :columns="columns" :loading="loading" row-key="id" bordered>
        <template #name="{ row }">
          <div style="display: flex; align-items: center; gap: 10px">
            <img :src="row.mainImage" style="width: 44px; height: 44px; border-radius: 6px; object-fit: cover" />
            <div>
              <strong>{{ row.name }}</strong>
              <div style="font-size: 12px; color: #8f959e">{{ row.shopName }} · {{ row.categoryName }}</div>
            </div>
          </div>
        </template>
        <template #price="{ row }"><span class="price-text">{{ formatMoney(row.price) }}</span></template>
        <template #auditStatus="{ row }">
          <t-tag :theme="AUDIT_STATUS_MAP[row.auditStatus]?.theme || 'default'" variant="light" size="small">
            {{ AUDIT_STATUS_MAP[row.auditStatus]?.label || row.auditStatus }}
          </t-tag>
        </template>
        <template #marketEnable="{ row }">
          <t-tag :theme="row.marketEnable === 1 ? 'success' : 'default'" size="small">
            {{ row.marketEnable === 1 ? '在售' : '下架' }}
          </t-tag>
        </template>
        <template #op="{ row }">
          <t-space size="small">
            <t-button v-if="row.auditStatus === 'PENDING'" size="small" theme="primary" @click="handleAudit(row, 'APPROVED')">通过</t-button>
            <t-button v-if="row.auditStatus === 'PENDING'" size="small" theme="danger" variant="outline" @click="handleAudit(row, 'REJECTED')">驳回</t-button>
            <t-button size="small" variant="text" @click="toggleMarket(row)">{{ row.marketEnable === 1 ? '强制下架' : '恢复上架' }}</t-button>
          </t-space>
        </template>
      </t-table>

      <div style="margin-top: 16px; display: flex; justify-content: flex-end">
        <t-pagination v-model="query.pageNum" :page-size="query.pageSize" :total="total" @current-change="loadData" />
      </div>
    </div>
  </div>
</template>
