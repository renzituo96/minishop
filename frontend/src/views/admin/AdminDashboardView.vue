<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Table as TTable } from 'tdesign-vue-next'
import type { ECharts } from 'echarts/core'
import { dashboardApi } from '@/api/marketing'
import { formatMoney } from '@/utils/format'

const router = useRouter()
const loading = ref(true)
const dash = ref<any>({})

const pvChartRef = ref<HTMLElement | null>(null)
const turnoverChartRef = ref<HTMLElement | null>(null)
let pvChart: ECharts | null = null
let turnoverChart: ECharts | null = null

const overviewCards = computed(() => [
  { label: '商品数量', value: dash.value.goodsCount || 0, icon: 'cart', theme: 'orange', path: '/admin/goods' },
  { label: '会员数量', value: dash.value.memberCount || 0, icon: 'usergroup', theme: 'blue', path: '/admin/users' },
  { label: '订单数量', value: dash.value.orderCount || 0, icon: 'fact-check', theme: 'pink', path: '/admin/orders' },
  { label: '店铺数量', value: dash.value.shopCount || 0, icon: 'shop', theme: 'green', path: '/admin/shops' }
])

const todoItems = computed(() => [
  { label: '待审核商品', value: dash.value.waitAuditGoodsCount || 0, path: '/admin/goods?auditStatus=PENDING' },
  { label: '待审核店铺', value: dash.value.waitAuditShopCount || 0, path: '/admin/shops?auditStatus=PENDING' },
  { label: '待处理售后', value: dash.value.waitHandleAfterSaleCount || 0, path: '/admin/after-sales' }
])

const hotGoodsColumns = [
  { colKey: 'goodsName', title: '商品名称', minWidth: 200 },
  { colKey: 'shopName', title: '所属店铺', width: 150 },
  { colKey: 'salesCount', title: '累计销量', width: 90 },
  { colKey: 'price', title: '售价', width: 100 }
]

const hotShopColumns = [
  { colKey: 'shopName', title: '店铺名称', minWidth: 200 },
  { colKey: 'orderCount', title: '有效订单数', width: 110 },
  { colKey: 'turnover', title: '累计成交额', width: 130 }
]

async function renderCharts() {
  const { default: echarts } = await import('@/utils/echarts')
  if (pvChartRef.value) {
    pvChart = pvChart || echarts.init(pvChartRef.value)
    pvChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['平台访客数', '下单笔数'] },
      grid: { left: 46, right: 42, top: 38, bottom: 28 },
      xAxis: { type: 'category', data: dash.value.trendDates || [] },
      yAxis: [
        { type: 'value', name: '访客' },
        { type: 'value', name: '订单', minInterval: 1 }
      ],
      series: [
        {
          name: '平台访客数',
          type: 'line',
          smooth: true,
          areaStyle: { color: 'rgba(0, 82, 217, 0.12)' },
          itemStyle: { color: '#0052d9' },
          data: dash.value.trendVisits || []
        },
        {
          name: '下单笔数',
          type: 'bar',
          yAxisIndex: 1,
          barWidth: 20,
          itemStyle: { color: '#10b981', borderRadius: [4, 4, 0, 0] },
          data: dash.value.trendOrderCounts || []
        }
      ]
    })
  }

  if (turnoverChartRef.value) {
    turnoverChart = turnoverChart || echarts.init(turnoverChartRef.value)
    turnoverChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 56, right: 24, top: 30, bottom: 28 },
      xAxis: { type: 'category', data: dash.value.trendDates || [] },
      yAxis: { type: 'value', name: '交易额(元)' },
      series: [
        {
          name: '成交金额',
          type: 'line',
          smooth: true,
          areaStyle: { color: 'rgba(244, 36, 36, 0.12)' },
          itemStyle: { color: '#f42424' },
          data: dash.value.trendTurnoverAmounts || []
        }
      ]
    })
  }
}

onMounted(async () => {
  loading.value = true
  try {
    dash.value = (await dashboardApi.admin()) || {}
    await nextTick()
    await renderCharts()
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(() => {
  pvChart?.dispose()
  turnoverChart?.dispose()
})
</script>

<template>
  <t-loading :loading="loading">
    <div class="console-page">
      <!-- 复刻 apps/admin/src/views/home.vue 四大总览卡片 -->
      <section class="kpi-grid">
        <div
          v-for="item in overviewCards"
          :key="item.label"
          :class="['kpi-card', `kpi-card--${item.theme}`]"
          @click="router.push(item.path)"
        >
          <div class="kpi-card__icon"><t-icon :name="item.icon" size="26px" /></div>
          <div>
            <span>{{ item.label }}</span>
            <strong>{{ item.value }}</strong>
          </div>
        </div>
      </section>

      <!-- 待审核待办 & 核心成交摘要 -->
      <section class="mid-grid">
        <div class="console-card">
          <h3 class="block-title">平台待审核事项</h3>
          <div class="todo-grid">
            <div v-for="t in todoItems" :key="t.label" class="todo-card" @click="router.push(t.path)">
              <b :class="{ 'has-pending': t.value > 0 }">{{ t.value }}</b>
              <span>{{ t.label }}</span>
            </div>
          </div>
        </div>

        <div class="console-card">
          <h3 class="block-title">实时交易指标</h3>
          <div class="today-grid">
            <div><span>平台累计 GMV</span><strong class="price-text">{{ formatMoney(dash.totalGmv) }}</strong></div>
            <div><span>今日交易额</span><strong>{{ formatMoney(dash.todayOrderAmount) }}</strong></div>
            <div><span>今日订单数</span><strong>{{ dash.todayOrderCount || 0 }}</strong></div>
            <div><span>全平台评价数</span><strong>{{ dash.commentCount || 0 }}</strong></div>
          </div>
        </div>
      </section>

      <!-- 双 ECharts 趋势折线图 -->
      <section class="chart-grid">
        <div class="console-card">
          <h3 class="block-title">近 7 日访客与下单趋势</h3>
          <div ref="pvChartRef" style="width: 100%; height: 290px"></div>
        </div>
        <div class="console-card">
          <h3 class="block-title">近 7 日平台成交金额趋势</h3>
          <div ref="turnoverChartRef" style="width: 100%; height: 290px"></div>
        </div>
      </section>

      <!-- 热销商品与热门店铺排行 -->
      <section class="chart-grid">
        <div class="console-card">
          <h3 class="block-title">热销商品排行榜 Top 5</h3>
          <t-table :data="dash.hotGoods || []" :columns="hotGoodsColumns" row-key="id" size="small" bordered>
            <template #price="{ row }"><span class="price-text">{{ formatMoney(row.price) }}</span></template>
          </t-table>
        </div>

        <div class="console-card">
          <h3 class="block-title">热门店铺成交排行 Top 5</h3>
          <t-table :data="dash.hotShops || []" :columns="hotShopColumns" row-key="id" size="small" bordered>
            <template #turnover="{ row }"><span class="price-text">{{ formatMoney(row.turnover) }}</span></template>
          </t-table>
        </div>
      </section>
    </div>
  </t-loading>
</template>

<style lang="scss" scoped>
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.kpi-card {
  background: #ffffff;
  border-radius: 12px;
  padding: 20px 22px;
  display: flex;
  align-items: center;
  gap: 16px;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);
  transition: transform 0.15s;
  &:hover {
    transform: translateY(-2px);
  }
  &__icon {
    width: 54px;
    height: 54px;
    border-radius: 14px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
  }
  span {
    display: block;
    font-size: 13px;
    color: #646a73;
  }
  strong {
    font-size: 28px;
    color: #0f172a;
  }

  &--orange .kpi-card__icon { background: linear-gradient(135deg, #f97316, #fb923c); }
  &--blue .kpi-card__icon { background: linear-gradient(135deg, #0052d9, #38bdf8); }
  &--pink .kpi-card__icon { background: linear-gradient(135deg, #ec4899, #f43f5e); }
  &--green .kpi-card__icon { background: linear-gradient(135deg, #10b981, #059669); }
}

.block-title {
  font-size: 15px;
  margin-bottom: 14px;
  color: #1f2329;
}

.mid-grid,
.chart-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.todo-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.todo-card {
  background: #f8fafc;
  border-radius: 10px;
  padding: 18px 12px;
  text-align: center;
  cursor: pointer;
  b {
    display: block;
    font-size: 28px;
    color: #0f172a;
    &.has-pending {
      color: #f42424;
    }
  }
  span {
    font-size: 13px;
    color: #646a73;
  }
}

.today-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
  > div {
    background: #f8fafc;
    border-radius: 10px;
    padding: 14px 16px;
    span {
      display: block;
      font-size: 12px;
      color: #646a73;
    }
    strong {
      font-size: 20px;
    }
  }
}
</style>
