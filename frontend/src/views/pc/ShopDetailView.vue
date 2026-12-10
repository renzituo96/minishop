<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { goodsApi, shopApi } from '@/api/catalog'
import { marketingApi } from '@/api/marketing'
import { useAuthStore } from '@/stores/auth'
import { formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const loading = ref(true)
const shop = ref<any>(null)
const goodsList = ref<any[]>([])
const coupons = ref<any[]>([])

async function claim(c: any) {
  if (!authStore.isLoggedIn('buyer')) {
    MessagePlugin.warning('请先登录买家账号')
    router.push('/login')
    return
  }
  await marketingApi.receiveCoupon(c.id)
  c.received = true
  MessagePlugin.success('领取成功')
}

onMounted(async () => {
  loading.value = true
  try {
    const id = Number(route.params.id)
    const [shopRes, goodsRes, couponRes] = await Promise.all([
      shopApi.getById(id),
      goodsApi.pagePublic({ pageNum: 1, pageSize: 20, shopId: id }),
      marketingApi.listPublicCoupons(id)
    ])
    shop.value = shopRes
    goodsList.value = goodsRes?.records || []
    coupons.value = couponRes || []
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="pc-container shop-page">
    <t-loading :loading="loading">
      <section v-if="shop" class="shop-banner">
        <div class="shop-banner__left">
          <img :src="shop.logo" :alt="shop.shopName" />
          <div>
            <div class="shop-banner__title">
              <h1>{{ shop.shopName }}</h1>
              <t-tag v-if="shop.selfOperated === 1" theme="danger">平台自营</t-tag>
            </div>
            <p>{{ shop.description }}</p>
            <span class="shop-banner__addr">📍 {{ shop.province }} {{ shop.city }} {{ shop.address }} · ☎ {{ shop.contactPhone }}</span>
          </div>
        </div>
        <div class="shop-banner__scores">
          <div><span>描述相符</span><b>{{ shop.descriptionScore }}</b></div>
          <div><span>服务态度</span><b>{{ shop.serviceScore }}</b></div>
          <div><span>发货速度</span><b>{{ shop.deliveryScore }}</b></div>
        </div>
      </section>

      <section v-if="coupons.length" class="shop-coupons">
        <h3>店铺专属优惠券</h3>
        <div class="shop-coupons__list">
          <div v-for="c in coupons" :key="c.id" class="shop-coupon">
            <div>
              <strong class="price-text">¥{{ Number(c.discountAmount) }}</strong>
              <span>满{{ Number(c.minSpend) }}元可用 · {{ c.title }}</span>
            </div>
            <t-button size="small" theme="primary" :disabled="c.received" @click="claim(c)">
              {{ c.received ? '已领取' : '领取' }}
            </t-button>
          </div>
        </div>
      </section>

      <section class="shop-goods">
        <h3>在售商品 ({{ goodsList.length }})</h3>
        <div class="goods-grid">
          <div v-for="g in goodsList" :key="g.id" class="goods-card" @click="router.push(`/goods/${g.id}`)">
            <img :src="g.mainImage" :alt="g.name" />
            <div class="goods-card__body">
              <h4 class="ellipsis-2">{{ g.name }}</h4>
              <div class="goods-card__foot">
                <span class="price-text">{{ formatMoney(g.price) }}</span>
                <span>已售 {{ g.salesCount }}</span>
              </div>
            </div>
          </div>
        </div>
      </section>
    </t-loading>
  </div>
</template>

<style lang="scss" scoped>
.shop-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.shop-banner {
  background: linear-gradient(135deg, #1f2937, #334155);
  color: #fff;
  border-radius: 14px;
  padding: 28px 30px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;

  &__left {
    display: flex;
    align-items: center;
    gap: 20px;
    img {
      width: 72px;
      height: 72px;
      border-radius: 16px;
      object-fit: cover;
    }
    p {
      margin: 6px 0;
      font-size: 13px;
      color: rgba(255, 255, 255, 0.85);
    }
  }

  &__title {
    display: flex;
    align-items: center;
    gap: 10px;
    h1 {
      font-size: 24px;
    }
  }

  &__addr {
    font-size: 12px;
    color: rgba(255, 255, 255, 0.65);
  }

  &__scores {
    display: flex;
    gap: 24px;
    background: rgba(255, 255, 255, 0.1);
    padding: 14px 24px;
    border-radius: 10px;
    text-align: center;
    span {
      display: block;
      font-size: 12px;
      opacity: 0.8;
    }
    b {
      font-size: 20px;
      color: #fde047;
    }
  }
}

.shop-coupons,
.shop-goods {
  h3 {
    font-size: 18px;
    margin-bottom: 14px;
  }
}

.shop-coupons__list {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.shop-coupon {
  background: #fff;
  border: 1px dashed #fca5a5;
  border-radius: 10px;
  padding: 14px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  strong {
    font-size: 22px;
    margin-right: 10px;
  }
  span {
    font-size: 13px;
    color: #4b5563;
  }
}

.goods-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.goods-card {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  border: 1px solid #f0f2f5;
  img {
    width: 100%;
    height: 220px;
    object-fit: cover;
  }
  &__body {
    padding: 14px;
    h4 {
      font-size: 14px;
      height: 40px;
      line-height: 1.45;
    }
  }
  &__foot {
    margin-top: 10px;
    display: flex;
    justify-content: space-between;
    align-items: baseline;
    .price-text {
      font-size: 18px;
    }
    span:last-child {
      font-size: 12px;
      color: #8f959e;
    }
  }
}
</style>
