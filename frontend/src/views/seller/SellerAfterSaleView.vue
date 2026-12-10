<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { afterSaleApi } from '@/api/trade'
import { AFTER_SALE_STATUS_MAP, formatMoney } from '@/utils/format'

const loading = ref(false)
const list = ref<any[]>([])

const columns = [
  { colKey: 'serviceSn', title: '售后单号', width: 180 },
  { colKey: 'orderSn', title: '订单号', width: 170 },
  { colKey: 'buyerUsername', title: '买家', width: 110 },
  { colKey: 'refundAmount', title: '退款金额', width: 110 },
  { colKey: 'reason', title: '申请原因与说明', minWidth: 220 },
  { colKey: 'status', title: '状态', width: 110 },
  { colKey: 'op', title: '审核操作', width: 180 }
]

async function loadData() {
  loading.value = true
  try {
    list.value = (await afterSaleApi.listSeller()) || []
  } finally {
    loading.value = false
  }
}

async function handleAudit(row: any, auditStatus: 'APPROVED' | 'REJECTED') {
  await afterSaleApi.handle(row.id, {
    auditStatus,
    auditRemark: auditStatus === 'APPROVED' ? '商家同意售后并已按原支付渠道退款' : '不符合售后条件，已驳回'
  })
  MessagePlugin.success(auditStatus === 'APPROVED' ? '已同意并完成退款' : '已拒绝该售后申请')
  await loadData()
}

onMounted(loadData)
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <div class="console-toolbar">
        <h3>售后退款审核列表</h3>
        <t-button variant="outline" @click="loadData">刷新</t-button>
      </div>
      <t-table :data="list" :columns="columns" :loading="loading" row-key="id" bordered>
        <template #refundAmount="{ row }"><span class="price-text">{{ formatMoney(row.refundAmount) }}</span></template>
        <template #reason="{ row }">
          <strong>{{ row.reason }}</strong>
          <div style="font-size: 12px; color: #646a73">{{ row.description }}</div>
        </template>
        <template #status="{ row }">
          <t-tag :theme="AFTER_SALE_STATUS_MAP[row.status]?.theme || 'default'" variant="light" size="small">
            {{ AFTER_SALE_STATUS_MAP[row.status]?.label || row.status }}
          </t-tag>
        </template>
        <template #op="{ row }">
          <t-space v-if="row.status === 'PENDING'" size="small">
            <t-button size="small" theme="primary" @click="handleAudit(row, 'APPROVED')">同意退款</t-button>
            <t-button size="small" theme="danger" variant="outline" @click="handleAudit(row, 'REJECTED')">拒绝</t-button>
          </t-space>
          <span v-else style="font-size: 12px; color: #8f959e">{{ row.sellerRemark || '已处理' }}</span>
        </template>
      </t-table>
    </div>
  </div>
</template>
