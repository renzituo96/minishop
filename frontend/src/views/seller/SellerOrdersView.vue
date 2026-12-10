<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { orderApi } from '@/api/trade'
import { formatMoney, ORDER_STATUS_MAP } from '@/utils/format'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, status: 'ALL', keyword: '' })

const shipDialog = ref(false)
const shipOrderId = ref<number>(0)
const shipForm = reactive({ logisticsCompany: '顺丰速运', trackingNo: '' })

const columns = [
  { colKey: 'orderSn', title: '订单编号', width: 180 },
  { colKey: 'items', title: '商品明细', minWidth: 260 },
  { colKey: 'receiver', title: '收货人', width: 180 },
  { colKey: 'payAmount', title: '实付金额', width: 110 },
  { colKey: 'orderStatus', title: '状态', width: 100 },
  { colKey: 'logistics', title: '物流单号', width: 160 },
  { colKey: 'op', title: '操作', width: 110 }
]

async function loadData() {
  loading.value = true
  try {
    const res = await orderApi.pageSeller(query)
    list.value = res?.records || []
    total.value = res?.total || 0
  } finally {
    loading.value = false
  }
}

function openShip(row: any) {
  shipOrderId.value = row.id
  shipForm.logisticsCompany = '顺丰速运'
  shipForm.trackingNo = 'SF' + String(Date.now()).slice(-10)
  shipDialog.value = true
}

async function confirmShip() {
  if (!shipForm.trackingNo.trim()) {
    MessagePlugin.warning('请填写物流单号')
    return
  }
  await orderApi.ship(shipOrderId.value, { ...shipForm })
  shipDialog.value = false
  MessagePlugin.success('发货成功！买家端已同步更新物流单号')
  await loadData()
}

onMounted(loadData)
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <div class="console-toolbar">
        <div class="console-toolbar__left">
          <t-radio-group v-model="query.status" variant="default-filled" @change="query.pageNum = 1; loadData()">
            <t-radio-button value="ALL">全部</t-radio-button>
            <t-radio-button value="WAIT_PAY">待付款</t-radio-button>
            <t-radio-button value="WAIT_SHIP">待发货</t-radio-button>
            <t-radio-button value="WAIT_RECEIVE">待收货</t-radio-button>
            <t-radio-button value="COMPLETED">已完成</t-radio-button>
            <t-radio-button value="AFTER_SALE">售后中</t-radio-button>
          </t-radio-group>
        </div>
        <div class="console-toolbar__right">
          <t-input v-model="query.keyword" placeholder="搜索订单号/收货人" clearable style="width: 220px" @enter="loadData" />
          <t-button theme="primary" @click="loadData">搜索</t-button>
        </div>
      </div>

      <t-table :data="list" :columns="columns" :loading="loading" row-key="id" bordered>
        <template #items="{ row }">
          <div v-for="it in row.items" :key="it.id" style="font-size: 13px; margin-bottom: 4px">
            {{ it.goodsName }} <span style="color: #8f959e">({{ it.specText }} × {{ it.quantity }})</span>
          </div>
        </template>
        <template #receiver="{ row }">
          <div>{{ row.receiverName }} ({{ row.receiverPhone }})</div>
          <div style="font-size: 12px; color: #8f959e">{{ row.receiverAddress }}</div>
        </template>
        <template #payAmount="{ row }"><span class="price-text">{{ formatMoney(row.payAmount) }}</span></template>
        <template #orderStatus="{ row }">
          <t-tag :theme="ORDER_STATUS_MAP[row.orderStatus]?.theme || 'default'" variant="light" size="small">
            {{ ORDER_STATUS_MAP[row.orderStatus]?.label || row.orderStatus }}
          </t-tag>
        </template>
        <template #logistics="{ row }">
          <span v-if="row.trackingNo">{{ row.logisticsCompany }}: {{ row.trackingNo }}</span>
          <span v-else style="color: #9ca3af">-</span>
        </template>
        <template #op="{ row }">
          <t-button v-if="row.orderStatus === 'WAIT_SHIP'" size="small" theme="primary" @click="openShip(row)">
            立即发货
          </t-button>
          <span v-else style="color: #9ca3af; font-size: 12px">无需操作</span>
        </template>
      </t-table>

      <div style="margin-top: 16px; display: flex; justify-content: flex-end">
        <t-pagination v-model="query.pageNum" :page-size="query.pageSize" :total="total" @current-change="loadData" />
      </div>
    </div>

    <t-dialog v-model:visible="shipDialog" header="填写物流信息发货" :on-confirm="confirmShip">
      <t-form label-width="90px">
        <t-form-item label="物流公司">
          <t-select v-model="shipForm.logisticsCompany">
            <t-option value="顺丰速运" label="顺丰速运" />
            <t-option value="京东物流" label="京东物流" />
            <t-option value="中通快递" label="中通快递" />
            <t-option value="德邦快递" label="德邦快递" />
          </t-select>
        </t-form-item>
        <t-form-item label="物流单号"><t-input v-model="shipForm.trackingNo" /></t-form-item>
      </t-form>
    </t-dialog>
  </div>
</template>
