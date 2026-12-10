<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { ECharts } from 'echarts/core'
import { dashboardApi } from '@/api/marketing'
import { formatMoney } from '@/utils/format'

const router = useRouter()
const loading = ref(true)
const data = ref<any>({})
const chartRef = ref<HTMLElement | null>(null)
let chartInstance: ECharts | null = null

async function renderChart() {
  if (!chartRef.value) return
  const { default: echarts } = await import('@/utils/echarts')
  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value)
  }
  chartInstance.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['成交金额(元)', '订单数'] },
    grid: { left: 48, right: 48, top: 40, bottom: 28 },
    xAxis: { type: 'category', data: data.value.trendDates || [] },
    yAxis: [
      { type: 'value', name: '金额' },
      { type: 'value', name: '单量', minInterval: 1 }
    ],
    series: [
      {
        name: '成交金额(元)',
        type: 'bar',
        barWidth: 28,
        itemStyle: { color: '#0f766e', borderRadius: [6, 6, 0, 0] },
        data: data.value.trendTurnoverAmounts || []
      },
      {
        name: '订单数',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        itemStyle: { color: '#f59e0b' },
        data: data.value.trendOrderCounts || []
      }
    ]
  })
}

onMounted(async () => {
  loading.value = true
  try {
    data.value = (await dashboardApi.seller()) || {}
    await nextTick()
    await renderChart()
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(() => {
  chartInstance?.dispose()
})
</script>

<template>
  <t-loading :loading="loading">
    <div class="console-page">
      <!-- 店铺概览卡片（复刻 apps/seller/src/views/home.vue） -->
      <section v-if="data.shop" class="console-card shop-hero">
        <div class="shop-hero__left">
          <img :src="data.shop.logo" :alt="data.shop.shopName" />
          <div>
            <div class="shop-hero__title">
              <h2>{{ data.shop.shopName }}</h2>
              <t-tag v-if="data.shop.selfOperated === 1" theme="primary" variant="light">自营旗舰</t-tag>
              <t-tag theme="success" variant="light">{{ data.shop.auditStatus === 'APPROVED' ? '正常营业' : '审核中' }}</t-tag>
            </div>
            <p>{{ data.shop.description }}</p>
          </div>
        </div>
        <div class="shop-hero__stats">
          <div><span>店铺累计营收</span><strong class="price-text">{{ formatMoney(data.totalRevenue) }}</strong></div>
          <div><span>今日新增营收</span><strong>{{ formatMoney(data.todayRevenue) }}</strong></div>
          <div><span>商品评价数</span><strong>{{ data.commentCount || 0 }}</strong></div>
        </div>
      </section>

      <!-- 商品与交易待办矩阵 -->
      <section class="task-grid">
        <div class="console-card">
          <h3>商品运营概览</h3>
          <div class="metric-row">
            <div class="metric-tile" @click="router.push('/seller/goods')">
              <b>{{ data.marketGoodsCount || 0 }}</b>
              <span>出售中商品</span>
            </div>
            <div class="metric-tile" @click="router.push('/seller/goods')">
              <b>{{ data.offShelfGoodsCount || 0 }}</b>
              <span>仓库待上架</span>
            </div>
            <div class="metric-tile metric-tile--warn" @click="router.push('/seller/goods')">
              <b>{{ data.waitAuditGoodsCount || 0 }}</b>
              <span>平台待审核</span>
            </div>
          </div>
        </div>

        <div class="console-card">
          <h3>订单与售后待办</h3>
          <div class="metric-row metric-row--5">
            <div class="metric-tile" @click="router.push('/seller/orders')">
              <b>{{ data.allOrdersCount || 0 }}</b>
              <span>全部订单</span>
            </div>
            <div class="metric-tile metric-tile--warn" @click="router.push('/seller/orders')">
              <b>{{ data.waitShipCount || 0 }}</b>
              <span>待发货</span>
            </div>
            <div class="metric-tile" @click="router.push('/seller/orders')">
              <b>{{ data.waitReceiveCount || 0 }}</b>
              <span>待收货</span>
            </div>
            <div class="metric-tile" @click="router.push('/seller/orders')">
              <b>{{ data.completedCount || 0 }}</b>
              <span>已完成</span>
            </div>
            <div class="metric-tile metric-tile--danger" @click="router.push('/seller/after-sales')">
              <b>{{ data.pendingAfterSaleCount || 0 }}</b>
              <span>待处理售后</span>
            </div>
          </div>
        </div>
      </section>

      <!-- 近7日销售趋势图 -->
      <section class="console-card">
        <h3>店铺近 7 日成交趋势</h3>
        <div ref="chartRef" style="width: 100%; height: 320px; margin-top: 12px"></div>
      </section>
    </div>
  </t-loading>
</template>

<style lang="scss" scoped>
.shop-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  &__left {
    display: flex;
    align-items: center;
    gap: 16px;
    img {
      width: 60px;
      height: 60px;
      border-radius: 12px;
    }
    p {
      margin-top: 4px;
      font-size: 13px;
      color: #646a73;
    }
  }
  &__title {
    display: flex;
    align-items: center;
    gap: 10px;
    h2 {
      font-size: 20px;
    }
  }
  &__stats {
    display: flex;
    gap: 28px;
    text-align: right;
    span {
      display: block;
      font-size: 12px;
      color: #8f959e;
    }
    strong {
      font-size: 22px;
    }
  }
}

.task-grid {
  display: grid;
  grid-template-columns: 1fr 1.4fr;
  gap: 16px;
  h3 {
    font-size: 15px;
    margin-bottom: 14px;
  }
}

.metric-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  &--5 {
    grid-template-columns: repeat(5, 1fr);
  }
}

.metric-tile {
  background: #f8fafc;
  border-radius: 10px;
  padding: 16px 10px;
  text-align: center;
  cursor: pointer;
  transition: transform 0.15s, background 0.15s;
  &:hover {
    transform: translateY(-2px);
    background: #eef2ff;
  }
  b {
    display: block;
    font-size: 24px;
    color: #0f172a;
  }
  span {
    font-size: 12px;
    color: #646a73;
  }
  &--warn b {
    color: #d97706;
  }
  &--danger b {
    color: #dc2626;
  }
}
</style>
