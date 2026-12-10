<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { marketingApi } from '@/api/marketing'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()
const loading = ref(true)
const coupons = ref<any[]>([])

async function loadCoupons() {
  loading.value = true
  try {
    coupons.value = (await marketingApi.listPublicCoupons()) || []
  } finally {
    loading.value = false
  }
}

async function claim(coupon: any) {
  if (!authStore.isLoggedIn('buyer')) {
    MessagePlugin.warning('请先登录买家账号')
    router.push('/login')
    return
  }
  await marketingApi.receiveCoupon(coupon.id)
  coupon.received = true
  coupon.receivedCount = (coupon.receivedCount || 0) + 1
  MessagePlugin.success('领券成功，结算时可直接使用！')
}

onMounted(loadCoupons)
</script>

<template>
  <div class="pc-container coupon-center">
    <section class="coupon-banner">
      <div>
        <h1>MiniShop 领券中心</h1>
        <p>领取平台通用满减券与店铺专属好券，下单立享折上折</p>
      </div>
      <t-button variant="outline" style="color: #fff; border-color: rgba(255,255,255,0.6)" @click="router.push('/member/coupons')">
        查看我的卡包
      </t-button>
    </section>

    <t-loading :loading="loading">
      <div class="coupon-list">
        <div v-for="c in coupons" :key="c.id" class="coupon-card">
          <div class="coupon-card__left">
            <div class="coupon-card__val">¥<b>{{ Number(c.discountAmount) }}</b></div>
            <span>满 {{ Number(c.minSpend) }} 元可用</span>
          </div>
          <div class="coupon-card__right">
            <t-tag :theme="c.shopId === 0 ? 'danger' : 'primary'" size="small" variant="light">
              {{ c.shopName }}
            </t-tag>
            <h3>{{ c.title }}</h3>
            <p>已领 {{ c.receivedCount }} / {{ c.totalCount }} · 有效期至 {{ String(c.endTime || '').slice(0, 10) }}</p>
            <t-button
              size="small"
              :theme="c.received ? 'default' : 'primary'"
              :disabled="c.received || c.receivedCount >= c.totalCount"
              @click="claim(c)"
            >
              {{ c.received ? '已领取' : c.receivedCount >= c.totalCount ? '已抢光' : '立即领取' }}
            </t-button>
          </div>
        </div>
      </div>
    </t-loading>
  </div>
</template>

<style lang="scss" scoped>
.coupon-center {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.coupon-banner {
  background: linear-gradient(135deg, #f42424, #fb923c);
  color: #fff;
  border-radius: 14px;
  padding: 28px 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  h1 {
    font-size: 28px;
    margin-bottom: 6px;
  }
  p {
    opacity: 0.92;
  }
}

.coupon-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.coupon-card {
  display: flex;
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.05);

  &__left {
    width: 170px;
    background: linear-gradient(150deg, #f42424, #dc2626);
    color: #fff;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 20px;
    flex-shrink: 0;
    span {
      font-size: 12px;
      opacity: 0.9;
      margin-top: 4px;
    }
  }

  &__val {
    font-size: 16px;
    font-weight: 700;
    b {
      font-size: 38px;
      line-height: 1;
    }
  }

  &__right {
    flex: 1;
    padding: 18px 20px;
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
    h3 {
      font-size: 16px;
    }
    p {
      font-size: 12px;
      color: #8f959e;
    }
  }
}
</style>
