<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { afterSaleApi } from '@/api/trade'
import { AFTER_SALE_STATUS_MAP, formatMoney } from '@/utils/format'

const loading = ref(false)
const list = ref<any[]>([])

const columns = [
  { colKey: 'serviceSn', title: '售后单号', width: 170 },
  { colKey: 'orderSn', title: '关联订单', width: 160 },
  { colKey: 'shopName', title: '店铺', width: 180 },
  { colKey: 'buyerUsername', title: '买家', width: 100 },
  { colKey: 'refundAmount', title: '退款金额', width: 110 },
  { colKey: 'reason', title: '申请原因' },
  { colKey: 'status', title: '状态', width: 110 },
  { colKey: 'op', title: '平台介入', width: 170 }
]

async function loadData() {
  loading.value = true
  try {
    list.value = (await afterSaleApi.listAdmin()) || []
  } finally {
    loading.value = false
  }
}

async function intervene(row: any, status: 'APPROVED' | 'REJECTED') {
  await afterSaleApi.handle(row.id, {
    auditStatus: status,
    auditRemark: status === 'APPROVED' ? '平台客服仲裁通过并执行退款' : '平台仲裁驳回'
  })
  MessagePlugin.success('平台处理完成')
  await loadData()
}

onMounted(loadData)
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <div class="console-toolbar">
        <h3>全平台售后服务单监管</h3>
        <t-button variant="outline" @click="loadData">刷新</t-button>
      </div>
      <t-table :data="list" :columns="columns" :loading="loading" row-key="id" bordered>
        <template #refundAmount="{ row }"><span class="price-text">{{ formatMoney(row.refundAmount) }}</span></template>
        <template #status="{ row }">
          <t-tag :theme="AFTER_SALE_STATUS_MAP[row.status]?.theme || 'default'" variant="light" size="small">
            {{ AFTER_SALE_STATUS_MAP[row.status]?.label || row.status }}
          </t-tag>
        </template>
        <template #op="{ row }">
          <t-space v-if="row.status === 'PENDING'" size="small">
            <t-button size="small" theme="primary" @click="intervene(row, 'APPROVED')">裁定退款</t-button>
            <t-button size="small" theme="danger" variant="outline" @click="intervene(row, 'REJECTED')">驳回</t-button>
          </t-space>
          <span v-else style="color: #9ca3af; font-size: 12px">已完结</span>
        </template>
      </t-table>
    </div>
  </div>
</template>
