<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { marketingApi } from '@/api/marketing'
import { goodsApi } from '@/api/catalog'
import { formatMoney } from '@/utils/format'

const coupons = ref<any[]>([])
const seckillActivities = ref<any[]>([])
const myGoods = ref<any[]>([])

const couponDialog = ref(false)
const couponForm = reactive({ title: '', discountAmount: 50, minSpend: 399, totalCount: 100 })

const seckillDialog = ref(false)
const seckillForm = reactive({
  activityId: undefined as number | undefined,
  goodsId: undefined as number | undefined,
  skuId: undefined as number | undefined,
  seckillPrice: 299,
  seckillStock: 20
})

const couponColumns = [
  { colKey: 'title', title: '优惠券名称' },
  { colKey: 'discountAmount', title: '面额', width: 100 },
  { colKey: 'minSpend', title: '使用门槛', width: 120 },
  { colKey: 'receivedCount', title: '已领 / 总量', width: 130 },
  { colKey: 'op', title: '操作', width: 90 }
]

const seckillColumns = [
  { colKey: 'title', title: '秒杀场次' },
  { colKey: 'timeSlot', title: '时间段', width: 120 },
  { colKey: 'goodsList', title: '当前参与商品数', width: 150 }
]

async function loadAll() {
  const [cRes, sRes, gRes] = await Promise.all([
    marketingApi.listManageCoupons(),
    marketingApi.listSeckill(),
    goodsApi.pageSeller({ pageNum: 1, pageSize: 50 })
  ])
  coupons.value = cRes || []
  seckillActivities.value = sRes || []
  myGoods.value = gRes?.records || []
}

function handleGoodsSelect(goodsId: number) {
  const found = myGoods.value.find(g => g.id === goodsId)
  if (found?.skus?.length) {
    seckillForm.skuId = found.skus[0].id
    seckillForm.seckillPrice = Math.max(1, Math.round(Number(found.skus[0].price) * 0.8))
  }
}

async function createCoupon() {
  await marketingApi.createCoupon({ ...couponForm })
  couponDialog.value = false
  MessagePlugin.success('店铺优惠券已发放')
  await loadAll()
}

async function deleteCoupon(id: number) {
  await marketingApi.deleteCoupon(id)
  MessagePlugin.success('优惠券已删除')
  await loadAll()
}

async function joinSeckill() {
  if (!seckillForm.activityId || !seckillForm.goodsId || !seckillForm.skuId) {
    MessagePlugin.warning('请选择秒杀场次与商品')
    return
  }
  await marketingApi.addSeckillGoods({ ...seckillForm })
  seckillDialog.value = false
  MessagePlugin.success('已成功报名限时秒杀活动')
  await loadAll()
}

onMounted(loadAll)
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <div class="console-toolbar">
        <h3>店铺优惠券管理</h3>
        <t-button theme="primary" @click="couponDialog = true">新建店铺优惠券</t-button>
      </div>
      <t-table :data="coupons" :columns="couponColumns" row-key="id" bordered>
        <template #discountAmount="{ row }"><span class="price-text">{{ formatMoney(row.discountAmount) }}</span></template>
        <template #minSpend="{ row }">满 {{ Number(row.minSpend) }} 元</template>
        <template #receivedCount="{ row }">{{ row.receivedCount }} / {{ row.totalCount }}</template>
        <template #op="{ row }">
          <t-button size="small" variant="text" theme="danger" @click="deleteCoupon(row.id)">删除</t-button>
        </template>
      </t-table>
    </div>

    <div class="console-card">
      <div class="console-toolbar">
        <h3>平台秒杀活动报名</h3>
        <t-button theme="primary" variant="outline" @click="seckillDialog = true">报名秒杀商品</t-button>
      </div>
      <t-table :data="seckillActivities" :columns="seckillColumns" row-key="id" bordered>
        <template #goodsList="{ row }">{{ row.goodsList?.length || 0 }} 件</template>
      </t-table>
    </div>

    <t-dialog v-model:visible="couponDialog" header="新建店铺优惠券" :on-confirm="createCoupon">
      <t-form label-width="90px">
        <t-form-item label="券名称"><t-input v-model="couponForm.title" placeholder="例如：旗舰店满399减50专享券" /></t-form-item>
        <t-form-item label="减免金额"><t-input-number v-model="couponForm.discountAmount" :min="1" /></t-form-item>
        <t-form-item label="使用门槛"><t-input-number v-model="couponForm.minSpend" :min="0" /></t-form-item>
        <t-form-item label="发行总量"><t-input-number v-model="couponForm.totalCount" :min="1" /></t-form-item>
      </t-form>
    </t-dialog>

    <t-dialog v-model:visible="seckillDialog" header="商品报名秒杀" :on-confirm="joinSeckill">
      <t-form label-width="90px">
        <t-form-item label="秒杀场次">
          <t-select v-model="seckillForm.activityId">
            <t-option v-for="a in seckillActivities" :key="a.id" :value="a.id" :label="`${a.timeSlot} - ${a.title}`" />
          </t-select>
        </t-form-item>
        <t-form-item label="选择商品">
          <t-select v-model="seckillForm.goodsId" @change="(v) => handleGoodsSelect(Number(v))">
            <t-option v-for="g in myGoods" :key="g.id" :value="g.id" :label="g.name" />
          </t-select>
        </t-form-item>
        <t-form-item label="秒杀特价"><t-input-number v-model="seckillForm.seckillPrice" :min="1" /></t-form-item>
        <t-form-item label="秒杀库存"><t-input-number v-model="seckillForm.seckillStock" :min="1" /></t-form-item>
      </t-form>
    </t-dialog>
  </div>
</template>
