<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { orderApi } from '@/api/trade'
import { useAuthStore } from '@/stores/auth'
import { formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const loading = ref(true)
const paying = ref(false)
const paid = ref(false)
const orders = ref<any[]>([])
const payMethod = ref<'BALANCE' | 'WECHAT' | 'ALIPAY'>('BALANCE')

const buyerUser = computed(() => authStore.sessions.buyer.user)
const totalPay = computed(() => orders.value.reduce((s, o) => s + Number(o.payAmount), 0))

async function handlePay() {
  paying.value = true
  try {
    await orderApi.pay(
      orders.value.map(o => o.id),
      payMethod.value
    )
    await authStore.refreshUser('buyer')
    paid.value = true
    MessagePlugin.success('支付成功，商家将尽快为您发货！')
  } finally {
    paying.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    const raw = String(route.query.orderIds || '')
    const ids = raw
      .split(',')
      .map(Number)
      .filter(n => Number.isFinite(n) && n > 0)
    const list = await Promise.all(ids.map(id => orderApi.getById(id)))
    orders.value = list
    await authStore.refreshUser('buyer')
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="pc-container cashier-page">
    <t-loading :loading="loading">
      <section v-if="paid" class="cashier-success">
        <t-icon name="check-circle-filled" size="64px" style="color: #16a34a" />
        <h2>订单支付成功！</h2>
        <p>实付金额 <b class="price-text">{{ formatMoney(totalPay) }}</b>，已赠送对应会员积分，商家将尽快为您安排发货。</p>
        <div class="cashier-success__btns">
          <t-button theme="primary" @click="router.push('/member/orders')">查看我的订单</t-button>
          <t-button variant="outline" @click="router.push('/')">继续逛商城</t-button>
        </div>
      </section>

      <section v-else class="cashier-card">
        <div class="cashier-header">
          <div>
            <h2>MiniShop 安全收银台</h2>
            <p>共 {{ orders.length }} 笔待支付订单，订单号：{{ orders.map(o => o.orderSn).join('、') }}</p>
          </div>
          <div class="cashier-header__amount">
            <span>应付金额</span>
            <strong class="price-text">{{ formatMoney(totalPay) }}</strong>
          </div>
        </div>

        <div class="pay-methods">
          <h3>选择支付方式</h3>
          <div class="pay-grid">
            <div :class="['pay-card', { 'is-active': payMethod === 'BALANCE' }]" @click="payMethod = 'BALANCE'">
              <strong>账户余额支付</strong>
              <p>当前可用余额：{{ formatMoney(buyerUser?.balance) }}</p>
            </div>
            <div :class="['pay-card', { 'is-active': payMethod === 'WECHAT' }]" @click="payMethod = 'WECHAT'">
              <strong>微信支付（模拟）</strong>
              <p>免密极速演示支付通道</p>
            </div>
            <div :class="['pay-card', { 'is-active': payMethod === 'ALIPAY' }]" @click="payMethod = 'ALIPAY'">
              <strong>支付宝支付（模拟）</strong>
              <p>支持花呗/余额宝演示通道</p>
            </div>
          </div>
        </div>

        <div class="cashier-foot">
          <t-button variant="outline" @click="router.push('/member/orders')">稍后支付</t-button>
          <t-button theme="primary" size="large" :loading="paying" @click="handlePay">
            确认支付 {{ formatMoney(totalPay) }}
          </t-button>
        </div>
      </section>
    </t-loading>
  </div>
</template>

<style lang="scss" scoped>
.cashier-card,
.cashier-success {
  background: #ffffff;
  border-radius: 14px;
  padding: 32px 36px;
  box-shadow: 0 4px 18px rgba(15, 23, 42, 0.06);
}

.cashier-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 24px;
  border-bottom: 1px solid #f0f2f5;
  h2 {
    font-size: 22px;
    margin-bottom: 6px;
  }
  p {
    font-size: 13px;
    color: #646a73;
  }
  &__amount {
    text-align: right;
    span {
      display: block;
      font-size: 13px;
      color: #8f959e;
    }
    strong {
      font-size: 32px;
    }
  }
}

.pay-methods {
  padding: 24px 0;
  h3 {
    font-size: 16px;
    margin-bottom: 14px;
  }
}

.pay-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.pay-card {
  border: 2px solid #e5e7eb;
  border-radius: 12px;
  padding: 18px 20px;
  cursor: pointer;
  transition: all 0.15s;
  strong {
    display: block;
    font-size: 16px;
    margin-bottom: 6px;
  }
  p {
    font-size: 13px;
    color: #646a73;
  }
  &.is-active {
    border-color: var(--shop-primary);
    background: #fff5f5;
  }
}

.cashier-foot {
  padding-top: 20px;
  border-top: 1px solid #f0f2f5;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.cashier-success {
  text-align: center;
  padding: 64px 24px;
  h2 {
    margin: 16px 0 8px;
    font-size: 24px;
  }
  p {
    color: #646a73;
    margin-bottom: 24px;
  }
  &__btns {
    display: flex;
    justify-content: center;
    gap: 14px;
  }
}
</style>
