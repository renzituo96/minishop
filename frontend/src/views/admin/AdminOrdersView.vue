<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Table as TTable } from 'tdesign-vue-next'
import { orderApi } from '@/api/trade'
import { formatMoney, ORDER_STATUS_MAP } from '@/utils/format'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, status: 'ALL', keyword: '' })

const columns = [
  { colKey: 'orderSn', title: '订单编号', width: 180 },
  { colKey: 'shopName', title: '店铺', width: 190 },
  { colKey: 'buyerUsername', title: '买家', width: 100 },
  { colKey: 'items', title: '购买商品', minWidth: 220 },
  { colKey: 'payAmount', title: '实付金额', width: 110 },
  { colKey: 'orderStatus', title: '订单状态', width: 100 },
  { colKey: 'createTime', title: '下单时间', width: 170 }
]

async function loadData() {
  loading.value = true
  try {
    const res = await orderApi.pageAdmin(query)
    list.value = res?.records || []
    total.value = res?.total || 0
  } finally {
    loading.value = false
  }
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
          <t-input v-model="query.keyword" placeholder="订单号/店铺/收货人" clearable style="width: 220px" @enter="loadData" />
          <t-button theme="primary" @click="loadData">搜索</t-button>
        </div>
      </div>

      <t-table :data="list" :columns="columns" :loading="loading" row-key="id" bordered>
        <template #items="{ row }">
          <div v-for="it in row.items" :key="it.id" style="font-size: 13px">
            {{ it.goodsName }} × {{ it.quantity }}
          </div>
        </template>
        <template #payAmount="{ row }"><span class="price-text">{{ formatMoney(row.payAmount) }}</span></template>
        <template #orderStatus="{ row }">
          <t-tag :theme="ORDER_STATUS_MAP[row.orderStatus]?.theme || 'default'" variant="light" size="small">
            {{ ORDER_STATUS_MAP[row.orderStatus]?.label || row.orderStatus }}
          </t-tag>
        </template>
      </t-table>

      <div style="margin-top: 16px; display: flex; justify-content: flex-end">
        <t-pagination v-model="query.pageNum" :page-size="query.pageSize" :total="total" @current-change="loadData" />
      </div>
    </div>
  </div>
</template>
