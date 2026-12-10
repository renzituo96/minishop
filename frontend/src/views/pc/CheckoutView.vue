<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { addressApi, cartApi, orderApi } from '@/api/trade'
import { goodsApi } from '@/api/catalog'
import { marketingApi } from '@/api/marketing'
import { useCartStore } from '@/stores/cart'
import { formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const cartStore = useCartStore()

const loading = ref(true)
const submitting = ref(false)
const addresses = ref<any[]>([])
const selectedAddressId = ref<number | null>(null)
const myCoupons = ref<any[]>([])
const selectedCouponId = ref<number | null>(null)
const buyerRemark = ref('')
const previewItems = ref<any[]>([])

const isDirect = computed(() => route.query.mode === 'direct')
const addDialogVisible = ref(false)
const newAddr = reactive({
  receiverName: '',
  receiverPhone: '',
  province: '上海市',
  city: '上海市',
  district: '浦东新区',
  detailAddress: '',
  tag: '公司',
  isDefault: 1
})

const totalAmount = computed(() =>
  previewItems.value.reduce((sum, item) => sum + Number(item.unitPrice) * Number(item.quantity), 0)
)

const usableCoupons = computed(() =>
  myCoupons.value.filter(c => {
    if (c.status !== 'UNUSED') return false
    if (totalAmount.value < Number(c.minSpend)) return false
    if (c.shopId === 0) return true
    return previewItems.value.some(item => item.shopId === c.shopId)
  })
)

const discountAmount = computed(() => {
  const c = usableCoupons.value.find(item => item.id === selectedCouponId.value)
  if (!c) return 0
  return Math.min(totalAmount.value, Number(c.discountAmount))
})

const payAmount = computed(() => Math.max(0, totalAmount.value - discountAmount.value))

async function loadAddresses() {
  addresses.value = (await addressApi.list()) || []
  const def = addresses.value.find(a => a.isDefault === 1) || addresses.value[0]
  if (def && !selectedAddressId.value) {
    selectedAddressId.value = def.id
  }
}

async function saveAddress() {
  if (!newAddr.receiverName || !newAddr.receiverPhone || !newAddr.detailAddress) {
    MessagePlugin.warning('请填写完整的收货信息')
    return
  }
  const id = await addressApi.create({ ...newAddr })
  addDialogVisible.value = false
  await loadAddresses()
  selectedAddressId.value = id
  MessagePlugin.success('收货地址添加成功')
}

async function submitOrder() {
  if (!selectedAddressId.value) {
    MessagePlugin.warning('请先选择或新增收货地址')
    return
  }
  if (!previewItems.value.length) {
    MessagePlugin.warning('没有可结算的商品')
    return
  }
  submitting.value = true
  try {
    const payload: any = {
      addressId: selectedAddressId.value,
      userCouponId: selectedCouponId.value || undefined,
      buyerRemark: buyerRemark.value || undefined
    }
    if (isDirect.value) {
      payload.directSkuId = Number(route.query.skuId)
      payload.directQuantity = Number(route.query.quantity || 1)
      if (route.query.seckillGoodsId) {
        payload.seckillGoodsId = Number(route.query.seckillGoodsId)
      }
    }
    const orders = await orderApi.create(payload)
    await cartStore.fetchCart()
    const ids = (orders || []).map((o: any) => o.id).join(',')
    MessagePlugin.success('订单已创建，请完成支付')
    router.replace({ path: '/cashier', query: { orderIds: ids } })
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    await loadAddresses()
    myCoupons.value = (await marketingApi.listMyCoupons('UNUSED')) || []

    if (isDirect.value && route.query.goodsId && route.query.skuId) {
      const goods = await goodsApi.getById(Number(route.query.goodsId))
      const sku = goods.skus?.find((s: any) => s.id === Number(route.query.skuId)) || goods.skus?.[0]
      let unitPrice = sku?.price ?? goods.price
      if (route.query.seckillGoodsId) {
        const acts = await marketingApi.listSeckill()
        for (const a of acts || []) {
          const hit = a.goodsList?.find((g: any) => g.id === Number(route.query.seckillGoodsId))
          if (hit) {
            unitPrice = hit.seckillPrice
            break
          }
        }
      }
      previewItems.value = [
        {
          shopId: goods.shopId,
          shopName: goods.shopName,
          goodsId: goods.id,
          goodsName: goods.name,
          goodsImage: sku?.image || goods.mainImage,
          specText: sku?.specText || '标准规格',
          unitPrice,
          quantity: Number(route.query.quantity || 1)
        }
      ]
    } else {
      const cart = await cartApi.get()
      const items: any[] = []
      for (const group of cart.shopGroups || []) {
        for (const it of group.items || []) {
          if (it.checked === 1 && it.valid !== false) {
            items.push({
              shopId: it.shopId,
              shopName: it.shopName,
              goodsId: it.goodsId,
              goodsName: it.goodsName,
              goodsImage: it.goodsImage,
              specText: it.specText,
              unitPrice: it.price,
              quantity: it.quantity
            })
          }
        }
      }
      previewItems.value = items
    }
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="pc-container checkout-page">
    <h2 class="checkout-title">填写并核对订单信息</h2>

    <t-loading :loading="loading">
      <!-- 1. 收货地址 -->
      <section class="checkout-card">
        <div class="checkout-card__head">
          <h3>1. 选择收货地址</h3>
          <t-button size="small" variant="outline" @click="addDialogVisible = true">新增收货地址</t-button>
        </div>
        <div v-if="addresses.length" class="address-grid">
          <div
            v-for="addr in addresses"
            :key="addr.id"
            :class="['address-card', { 'is-active': selectedAddressId === addr.id }]"
            @click="selectedAddressId = addr.id"
          >
            <div class="address-card__top">
              <strong>{{ addr.receiverName }}</strong>
              <span>{{ addr.receiverPhone }}</span>
              <t-tag v-if="addr.isDefault === 1" size="small" theme="danger" variant="light">默认</t-tag>
            </div>
            <p>{{ addr.fullAddress }}</p>
          </div>
        </div>
        <div v-else class="empty-tip">暂无收货地址，请先点击右上角新增地址</div>
      </section>

      <!-- 2. 商品清单 -->
      <section class="checkout-card">
        <div class="checkout-card__head">
          <h3>2. 确认商品清单</h3>
          <span class="sub-tip">不同店铺商品下单后将自动按店铺拆单</span>
        </div>
        <div class="items-list">
          <div v-for="(item, idx) in previewItems" :key="idx" class="checkout-item">
            <img :src="item.goodsImage" :alt="item.goodsName" />
            <div class="checkout-item__info">
              <strong>{{ item.goodsName }}</strong>
              <span>{{ item.shopName }} · {{ item.specText }}</span>
            </div>
            <div class="checkout-item__qty">{{ formatMoney(item.unitPrice) }} × {{ item.quantity }}</div>
            <div class="price-text">{{ formatMoney(item.unitPrice * item.quantity) }}</div>
          </div>
        </div>
      </section>

      <!-- 3. 优惠券与留言 -->
      <section class="checkout-card">
        <div class="checkout-card__head">
          <h3>3. 优惠券与订单备注</h3>
        </div>
        <div class="coupon-picker">
          <button
            type="button"
            :class="['coupon-opt', { 'is-active': !selectedCouponId }]"
            @click="selectedCouponId = null"
          >
            不使用优惠券
          </button>
          <button
            v-for="c in usableCoupons"
            :key="c.id"
            type="button"
            :class="['coupon-opt', { 'is-active': selectedCouponId === c.id }]"
            @click="selectedCouponId = c.id"
          >
            <b>-¥{{ Number(c.discountAmount) }}</b> {{ c.title }}
          </button>
        </div>
        <t-input v-model="buyerRemark" placeholder="选填：给商家的留言（如配送时间、包装要求等）" style="margin-top: 14px" />
      </section>

      <!-- 4. 底部提交汇总 -->
      <section class="checkout-summary">
        <div class="checkout-summary__rows">
          <div>商品总金额：<span>{{ formatMoney(totalAmount) }}</span></div>
          <div>优惠券抵扣：<span class="price-text">-{{ formatMoney(discountAmount) }}</span></div>
          <div>运费：<span>¥0.00（包邮）</span></div>
          <div class="checkout-summary__pay">
            应付总额：<strong class="price-text">{{ formatMoney(payAmount) }}</strong>
          </div>
        </div>
        <t-button theme="primary" size="large" :loading="submitting" @click="submitOrder">
          提交订单并去支付
        </t-button>
      </section>
    </t-loading>

    <t-dialog v-model:visible="addDialogVisible" header="新增收货地址" :on-confirm="saveAddress">
      <t-form label-width="80px">
        <t-form-item label="收货人"><t-input v-model="newAddr.receiverName" /></t-form-item>
        <t-form-item label="手机号"><t-input v-model="newAddr.receiverPhone" /></t-form-item>
        <t-form-item label="省市区">
          <div style="display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 8px; width: 100%">
            <t-input v-model="newAddr.province" placeholder="省" />
            <t-input v-model="newAddr.city" placeholder="市" />
            <t-input v-model="newAddr.district" placeholder="区" />
          </div>
        </t-form-item>
        <t-form-item label="详细地址"><t-input v-model="newAddr.detailAddress" /></t-form-item>
      </t-form>
    </t-dialog>
  </div>
</template>

<style lang="scss" scoped>
.checkout-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.checkout-title {
  font-size: 22px;
}

.checkout-card {
  background: #ffffff;
  border-radius: 12px;
  padding: 20px 24px;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);

  &__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 16px;
    h3 {
      font-size: 16px;
    }
    .sub-tip {
      font-size: 12px;
      color: #8f959e;
    }
  }
}

.address-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.address-card {
  border: 2px solid #ebedf0;
  border-radius: 10px;
  padding: 14px;
  cursor: pointer;
  transition: all 0.15s;
  &.is-active {
    border-color: var(--shop-primary);
    background: #fff6f6;
  }
  &__top {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 8px;
    font-size: 14px;
  }
  p {
    font-size: 13px;
    color: #646a73;
    line-height: 1.5;
  }
}

.items-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.checkout-item {
  display: grid;
  grid-template-columns: 64px 1fr 160px 120px;
  align-items: center;
  gap: 14px;
  padding-bottom: 12px;
  border-bottom: 1px solid #f5f7fa;
  &:last-child {
    border-bottom: none;
    padding-bottom: 0;
  }
  img {
    width: 64px;
    height: 64px;
    border-radius: 8px;
    object-fit: cover;
  }
  &__info {
    strong {
      display: block;
      font-size: 14px;
      margin-bottom: 4px;
    }
    span {
      font-size: 12px;
      color: #8f959e;
    }
  }
  &__qty {
    font-size: 13px;
    color: #646a73;
  }
}

.coupon-picker {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.coupon-opt {
  padding: 8px 14px;
  border-radius: 8px;
  border: 1px solid #dcdfe6;
  background: #fff;
  cursor: pointer;
  font-size: 13px;
  b {
    color: var(--shop-primary);
    margin-right: 4px;
  }
  &.is-active {
    border-color: var(--shop-primary);
    background: #fff1f1;
    color: var(--shop-primary);
    font-weight: 600;
  }
}

.checkout-summary {
  background: #ffffff;
  border-radius: 12px;
  padding: 20px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.06);

  &__rows {
    display: flex;
    flex-direction: column;
    gap: 6px;
    font-size: 14px;
    color: #646a73;
  }

  &__pay {
    margin-top: 4px;
    font-size: 16px;
    color: #1f2329;
    strong {
      font-size: 28px;
    }
  }
}

.empty-tip {
  color: #8f959e;
  font-size: 13px;
}
</style>
