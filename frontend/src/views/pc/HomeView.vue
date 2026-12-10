<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { brandApi, categoryApi, goodsApi } from '@/api/catalog'
import { marketingApi } from '@/api/marketing'
import { useAuthStore } from '@/stores/auth'
import { formatMoney } from '@/utils/format'

const router = useRouter()
const authStore = useAuthStore()

const loading = ref(true)
const categories = ref<any[]>([])
const banners = ref<any[]>([])
const seckillActivity = ref<any>(null)
const hotGoods = ref<any[]>([])
const newGoods = ref<any[]>([])
const coupons = ref<any[]>([])
const brands = ref<any[]>([])

const countdown = ref({ hours: '01', minutes: '59', seconds: '59' })
let timer: number | null = null

const heroBanners = computed(() => banners.value.filter(b => b.position === 'HERO_BANNER'))
const buyerUser = computed(() => authStore.sessions.buyer.user)

function updateCountdown() {
  const now = new Date()
  const end = new Date()
  end.setHours(23, 59, 59, 999)
  const diff = Math.max(0, Math.floor((end.getTime() - now.getTime()) / 1000))
  const h = String(Math.floor(diff / 3600)).padStart(2, '0')
  const m = String(Math.floor((diff % 3600) / 60)).padStart(2, '0')
  const s = String(diff % 60).padStart(2, '0')
  countdown.value = { hours: h, minutes: m, seconds: s }
}

async function claimCoupon(coupon: any) {
  if (!authStore.isLoggedIn('buyer')) {
    MessagePlugin.warning('请先登录买家账号领取优惠券')
    router.push('/login')
    return
  }
  await marketingApi.receiveCoupon(coupon.id)
  coupon.received = true
  MessagePlugin.success(`成功领取「${coupon.title}」`)
}

onMounted(async () => {
  updateCountdown()
  timer = window.setInterval(updateCountdown, 1000)
  loading.value = true
  try {
    const [catRes, bannerRes, seckillRes, hotRes, newRes, couponRes, brandRes] = await Promise.all([
      categoryApi.tree(),
      marketingApi.listBanners(),
      marketingApi.listSeckill(),
      goodsApi.pagePublic({ pageNum: 1, pageSize: 8, isHot: 1 }),
      goodsApi.pagePublic({ pageNum: 1, pageSize: 8, sort: 'newest' }),
      marketingApi.listPublicCoupons(),
      brandApi.list()
    ])
    categories.value = catRes || []
    banners.value = bannerRes || []
    seckillActivity.value = (seckillRes && seckillRes[0]) || null
    hotGoods.value = hotRes?.records || []
    newGoods.value = newRes?.records || []
    coupons.value = (couponRes || []).slice(0, 4)
    brands.value = (brandRes || []).slice(0, 8)
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<template>
  <div class="pc-container pc-home">
    <!-- 首屏三栏：左侧分类导航 + 中间轮播 + 右侧快捷卡片 -->
    <section class="hero-grid">
      <aside class="hero-cats">
        <div
          v-for="cat in categories"
          :key="cat.id"
          class="hero-cat-item"
          @click="router.push(`/goods?categoryId=${cat.id}`)"
        >
          <div class="hero-cat-item__head">
            <t-icon :name="cat.icon || 'app'" size="16px" />
            <span>{{ cat.name }}</span>
          </div>
          <div v-if="cat.children?.length" class="hero-cat-item__subs">
            <a
              v-for="sub in cat.children.slice(0, 2)"
              :key="sub.id"
              href="javascript:;"
              @click.stop="router.push(`/goods?categoryId=${sub.id}`)"
            >
              {{ sub.name }}
            </a>
          </div>
        </div>
      </aside>

      <div class="hero-carousel">
        <t-swiper v-if="heroBanners.length" :duration="350" :interval="4500" navigation-placement="inside">
          <t-swiper-item v-for="banner in heroBanners" :key="banner.id">
            <div
              class="hero-slide"
              :style="{ background: banner.bgColor || '#181c2c' }"
              @click="router.push(banner.linkUrl || '/goods')"
            >
              <img :src="banner.imageUrl" :alt="banner.title" />
              <div class="hero-slide__scrim">
                <div class="hero-slide__copy">
                  <span class="hero-slide__badge">甄选推荐</span>
                  <h2>{{ banner.title }}</h2>
                  <p v-if="banner.subtitle">{{ banner.subtitle }}</p>
                  <span class="hero-slide__cta">立即查看 →</span>
                </div>
              </div>
            </div>
          </t-swiper-item>
        </t-swiper>
      </div>

      <aside class="hero-user-card">
        <div class="hero-user-card__top">
          <img
            :src="buyerUser?.avatar || '/images/avatars/buyer1.jpg'"
            class="hero-user-card__avatar"
            alt="avatar"
          />
          <div>
            <strong>{{ buyerUser ? `Hi，${buyerUser.nickname}` : 'Hi，欢迎逛 MiniShop' }}</strong>
            <p>{{ buyerUser ? `积分 ${buyerUser.points || 0} · 余额 ${formatMoney(buyerUser.balance)}` : '登录享专属好价与领券权益' }}</p>
          </div>
        </div>
        <div v-if="!buyerUser" class="hero-user-card__actions">
          <t-button theme="primary" size="small" block @click="router.push('/login')">立即登录</t-button>
          <t-button variant="outline" size="small" block @click="router.push('/register')">免费注册</t-button>
        </div>
        <div v-else class="hero-user-card__actions">
          <t-button theme="primary" size="small" block @click="router.push('/member/orders')">我的订单</t-button>
          <t-button variant="outline" size="small" block @click="router.push('/member/coupons')">我的卡券</t-button>
        </div>

        <div class="hero-user-card__shortcuts">
          <div class="shortcut-tile" @click="router.push('/seckill')">
            <t-icon name="time" size="20px" />
            <span>限时秒杀</span>
          </div>
          <div class="shortcut-tile" @click="router.push('/coupons')">
            <t-icon name="discount" size="20px" />
            <span>领券中心</span>
          </div>
          <div class="shortcut-tile" @click="router.push('/member/favorites')">
            <t-icon name="heart" size="20px" />
            <span>我的收藏</span>
          </div>
          <div class="shortcut-tile" @click="router.push('/member/shop-apply')">
            <t-icon name="shop" size="20px" />
            <span>商家入驻</span>
          </div>
        </div>

        <div class="hero-user-card__notice">
          <t-tag theme="danger" size="small" variant="light">三端体验</t-tag>
          <span>顶部快捷栏可一键切换至商家中心与平台管理后台</span>
        </div>
      </aside>
    </section>

    <!-- 限时秒杀楼层（复刻 apps/pc seckill floor） -->
    <section v-if="seckillActivity?.goodsList?.length" class="seckill-floor">
      <div class="seckill-floor__banner" @click="router.push('/seckill')">
        <span class="seckill-floor__kicker">FLASH SALE</span>
        <h2>MiniShop 秒杀</h2>
        <p>{{ seckillActivity.timeSlot }} 正在热抢</p>
        <div class="seckill-floor__timer">
          <span>{{ countdown.hours }}</span> : <span>{{ countdown.minutes }}</span> : <span>{{ countdown.seconds }}</span>
        </div>
        <span class="seckill-floor__more">查看全部秒杀 →</span>
      </div>

      <div class="seckill-floor__list">
        <div
          v-for="item in seckillActivity.goodsList.slice(0, 4)"
          :key="item.id"
          class="seckill-card"
          @click="router.push(`/goods/${item.goodsId}?seckillId=${item.id}&skuId=${item.skuId}`)"
        >
          <img :src="item.goodsImage" :alt="item.goodsName" class="seckill-card__img" />
          <div class="seckill-card__name ellipsis-2">{{ item.goodsName }}</div>
          <div class="seckill-card__price">
            <span class="price-text">{{ formatMoney(item.seckillPrice) }}</span>
            <span class="line-price">{{ formatMoney(item.originalPrice) }}</span>
          </div>
          <t-progress
            theme="plump"
            :percentage="Math.min(100, Math.round((item.soldCount / Math.max(1, item.seckillStock)) * 100))"
            color="#f42424"
            size="small"
          />
        </div>
      </div>
    </section>

    <!-- 优惠券专享条 -->
    <section v-if="coupons.length" class="floor-block">
      <div class="floor-head">
        <div>
          <h3>先领券，再下单</h3>
          <span>平台神券与精选店铺满减券免费领</span>
        </div>
        <router-link to="/coupons" class="floor-head__more">全部优惠券 →</router-link>
      </div>
      <div class="coupon-grid">
        <div v-for="c in coupons" :key="c.id" class="coupon-ticket">
          <div class="coupon-ticket__left">
            <span class="coupon-ticket__amount">¥<b>{{ Number(c.discountAmount) }}</b></span>
            <span class="coupon-ticket__cond">满{{ Number(c.minSpend) }}元可用</span>
          </div>
          <div class="coupon-ticket__mid">
            <strong class="ellipsis-1">{{ c.title }}</strong>
            <span>{{ c.shopName }}</span>
          </div>
          <t-button
            size="small"
            :theme="c.received ? 'default' : 'primary'"
            :disabled="c.received"
            @click="claimCoupon(c)"
          >
            {{ c.received ? '已领取' : '领取' }}
          </t-button>
        </div>
      </div>
    </section>

    <!-- 爆款热销楼层 -->
    <section class="floor-block">
      <div class="floor-head">
        <div>
          <h3>热销甄选</h3>
          <span>人气高口碑好物，官方品质保障</span>
        </div>
        <router-link to="/goods?sort=sales_desc" class="floor-head__more">查看更多 →</router-link>
      </div>
      <t-loading :loading="loading">
        <div class="goods-grid">
          <div
            v-for="item in hotGoods"
            :key="item.id"
            class="goods-card"
            @click="router.push(`/goods/${item.id}`)"
          >
            <div class="goods-card__thumb">
              <img :src="item.mainImage" :alt="item.name" />
              <span v-if="item.isHot === 1" class="goods-card__tag">热销</span>
            </div>
            <div class="goods-card__body">
              <h4 class="ellipsis-2">{{ item.name }}</h4>
              <p class="ellipsis-1">{{ item.subtitle }}</p>
              <div class="goods-card__foot">
                <div>
                  <span class="price-text goods-card__price">{{ formatMoney(item.price) }}</span>
                  <span v-if="item.originalPrice > item.price" class="line-price">{{ formatMoney(item.originalPrice) }}</span>
                </div>
                <span class="goods-card__sales">已售 {{ item.salesCount }}</span>
              </div>
              <div class="goods-card__shop ellipsis-1">{{ item.shopName }}</div>
            </div>
          </div>
        </div>
      </t-loading>
    </section>

    <!-- 新品首发楼层 -->
    <section class="floor-block">
      <div class="floor-head">
        <div>
          <h3>新品首发</h3>
          <span>前沿数码与质感家居新品抢先体验</span>
        </div>
        <router-link to="/goods?sort=newest" class="floor-head__more">逛逛全部新品 →</router-link>
      </div>
      <div class="goods-grid">
        <div
          v-for="item in newGoods"
          :key="item.id"
          class="goods-card"
          @click="router.push(`/goods/${item.id}`)"
        >
          <div class="goods-card__thumb">
            <img :src="item.mainImage" :alt="item.name" />
            <span class="goods-card__tag goods-card__tag--new">新品</span>
          </div>
          <div class="goods-card__body">
            <h4 class="ellipsis-2">{{ item.name }}</h4>
            <p class="ellipsis-1">{{ item.subtitle }}</p>
            <div class="goods-card__foot">
              <span class="price-text goods-card__price">{{ formatMoney(item.price) }}</span>
              <span class="goods-card__sales">库存 {{ item.stock }}</span>
            </div>
            <div class="goods-card__shop ellipsis-1">{{ item.shopName }}</div>
          </div>
        </div>
      </div>
    </section>

    <!-- 优选品牌墙 -->
    <section v-if="brands.length" class="floor-block">
      <div class="floor-head">
        <div>
          <h3>严选合作品牌</h3>
          <span>点击品牌直达官方在售好物</span>
        </div>
      </div>
      <div class="brand-grid">
        <div
          v-for="b in brands"
          :key="b.id"
          class="brand-card"
          @click="router.push(`/goods?brandId=${b.id}`)"
        >
          <img :src="b.logo" :alt="b.name" />
          <strong>{{ b.name }}</strong>
          <span class="ellipsis-1">{{ b.description }}</span>
        </div>
      </div>
    </section>
  </div>
</template>

<style lang="scss" scoped>
.pc-home {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.hero-grid {
  display: grid;
  grid-template-columns: 210px 1fr 248px;
  gap: 14px;
  height: 368px;
}

.hero-cats {
  background: #ffffff;
  border-radius: 10px;
  padding: 10px 0;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
  overflow-y: auto;
}

.hero-cat-item {
  padding: 10px 16px;
  cursor: pointer;
  transition: background 0.15s;
  &:hover {
    background: #fff5f5;
    .hero-cat-item__head {
      color: var(--shop-primary);
    }
  }
  &__head {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 14px;
    font-weight: 600;
    color: #1f2329;
  }
  &__subs {
    margin-top: 4px;
    padding-left: 24px;
    display: flex;
    gap: 10px;
    font-size: 12px;
    color: #8f959e;
    a:hover {
      color: var(--shop-primary);
    }
  }
}

.hero-carousel {
  border-radius: 10px;
  overflow: hidden;
  background: #181c2c;
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.08);
  height: 368px;
  :deep(.t-swiper),
  :deep(.t-swiper__wrap),
  :deep(.t-swiper__content),
  :deep(.t-swiper__container) {
    height: 368px;
  }
}

.hero-slide {
  position: relative;
  height: 368px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }
  &__scrim {
    position: absolute;
    inset: 0;
    background: linear-gradient(90deg, rgba(15, 23, 42, 0.84) 0%, rgba(15, 23, 42, 0.45) 52%, rgba(15, 23, 42, 0.08) 100%);
    display: flex;
    align-items: center;
    padding: 36px 40px;
  }
  &__copy {
    max-width: 390px;
    color: #ffffff;
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
    h2 {
      font-size: 28px;
      line-height: 1.25;
      font-weight: 800;
      text-shadow: 0 2px 12px rgba(0, 0, 0, 0.35);
    }
    p {
      font-size: 14px;
      line-height: 1.6;
      color: rgba(255, 255, 255, 0.88);
    }
  }
  &__badge {
    padding: 3px 12px;
    border-radius: 99px;
    background: var(--shop-primary);
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.5px;
  }
  &__cta {
    margin-top: 6px;
    padding: 8px 20px;
    border-radius: 99px;
    background: #ffffff;
    color: #181c2c;
    font-size: 13px;
    font-weight: 700;
    box-shadow: 0 6px 18px rgba(0, 0, 0, 0.2);
  }
}

.hero-user-card {
  background: #ffffff;
  border-radius: 10px;
  padding: 18px 16px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);

  &__top {
    display: flex;
    align-items: center;
    gap: 12px;
    strong {
      display: block;
      font-size: 14px;
      color: #1f2329;
    }
    p {
      font-size: 12px;
      color: #8f959e;
      margin-top: 3px;
    }
  }

  &__avatar {
    width: 46px;
    height: 46px;
    border-radius: 50%;
    object-fit: cover;
    flex-shrink: 0;
  }

  &__actions {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
  }

  &__shortcuts {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 10px;
  }

  &__notice {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px;
    border-radius: 8px;
    background: #fff7ed;
    font-size: 12px;
    color: #9a3412;
    line-height: 1.4;
  }
}

.shortcut-tile {
  padding: 12px 8px;
  border-radius: 8px;
  background: #f8fafc;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #374151;
  cursor: pointer;
  transition: all 0.15s;
  &:hover {
    background: #fff1f1;
    color: var(--shop-primary);
  }
}

.seckill-floor {
  display: grid;
  grid-template-columns: 230px 1fr;
  background: #ffffff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(244, 36, 36, 0.08);

  &__banner {
    background: linear-gradient(160deg, #dc2626, #991b1b);
    color: #ffffff;
    padding: 28px 20px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    text-align: center;
    h2 {
      font-size: 26px;
      font-weight: 800;
      margin: 6px 0;
    }
    p {
      font-size: 13px;
      opacity: 0.9;
    }
  }

  &__kicker {
    font-size: 11px;
    letter-spacing: 2px;
    opacity: 0.78;
  }

  &__timer {
    margin: 18px 0 14px;
    display: flex;
    align-items: center;
    gap: 6px;
    font-weight: 700;
    span {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 34px;
      height: 34px;
      border-radius: 6px;
      background: #1f2329;
      color: #fff;
      font-size: 16px;
    }
  }

  &__more {
    font-size: 13px;
    padding: 4px 14px;
    border-radius: 99px;
    border: 1px solid rgba(255, 255, 255, 0.5);
  }

  &__list {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    padding: 16px;
    gap: 16px;
  }
}

.seckill-card {
  border: 1px solid #f2f3f5;
  border-radius: 10px;
  padding: 12px;
  cursor: pointer;
  transition: transform 0.15s, box-shadow 0.15s;
  &:hover {
    transform: translateY(-3px);
    box-shadow: 0 8px 20px rgba(15, 23, 42, 0.08);
  }
  &__img {
    width: 100%;
    height: 168px;
    object-fit: cover;
    background: #f8fafc;
    border-radius: 8px;
  }
  &__name {
    margin-top: 10px;
    font-size: 13px;
    line-height: 1.4;
    height: 36px;
    color: #1f2329;
  }
  &__price {
    margin: 8px 0;
    display: flex;
    align-items: baseline;
    gap: 8px;
    .price-text {
      font-size: 18px;
    }
  }
}

.floor-block {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.floor-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  h3 {
    font-size: 20px;
    font-weight: 700;
    color: #1f2329;
    display: inline-block;
    margin-right: 12px;
  }
  span {
    font-size: 13px;
    color: #8f959e;
  }
  &__more {
    font-size: 13px;
    color: var(--shop-primary);
    font-weight: 600;
  }
}

.coupon-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.coupon-ticket {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 14px;
  border-radius: 10px;
  background: linear-gradient(135deg, #fff5f5, #ffffff);
  border: 1px dashed #fca5a5;

  &__left {
    display: flex;
    flex-direction: column;
    color: var(--shop-primary);
    flex-shrink: 0;
  }
  &__amount {
    font-size: 13px;
    font-weight: 700;
    b {
      font-size: 26px;
    }
  }
  &__cond {
    font-size: 11px;
    color: #b91c1c;
  }
  &__mid {
    flex: 1;
    overflow: hidden;
    strong {
      display: block;
      font-size: 13px;
      color: #1f2329;
    }
    span {
      font-size: 11px;
      color: #8f959e;
    }
  }
}

.goods-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.goods-card {
  background: #ffffff;
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  border: 1px solid #f0f2f5;
  transition: transform 0.18s, box-shadow 0.18s;

  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 12px 26px rgba(15, 23, 42, 0.08);
  }

  &__thumb {
    position: relative;
    height: 224px;
    background: #f8fafc;
    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  }

  &__tag {
    position: absolute;
    top: 10px;
    left: 10px;
    padding: 2px 8px;
    border-radius: 6px;
    background: var(--shop-primary);
    color: #fff;
    font-size: 11px;
    font-weight: 700;
    &--new {
      background: #0f766e;
    }
  }

  &__body {
    padding: 14px;
    h4 {
      font-size: 14px;
      font-weight: 600;
      line-height: 1.45;
      height: 40px;
      color: #1f2329;
    }
    p {
      font-size: 12px;
      color: #8f959e;
      margin-top: 4px;
    }
  }

  &__foot {
    margin-top: 12px;
    display: flex;
    align-items: baseline;
    justify-content: space-between;
  }

  &__price {
    font-size: 19px;
    margin-right: 6px;
  }

  &__sales {
    font-size: 12px;
    color: #8f959e;
  }

  &__shop {
    margin-top: 8px;
    padding-top: 8px;
    border-top: 1px solid #f5f7fa;
    font-size: 12px;
    color: #646a73;
  }
}

.brand-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.brand-card {
  background: #fff;
  border-radius: 10px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 8px;
  cursor: pointer;
  border: 1px solid #f0f2f5;
  transition: border-color 0.15s, transform 0.15s;
  &:hover {
    border-color: var(--shop-primary);
    transform: translateY(-2px);
  }
  img {
    width: 52px;
    height: 52px;
    border-radius: 12px;
    object-fit: cover;
  }
  strong {
    font-size: 14px;
  }
  span {
    font-size: 12px;
    color: #8f959e;
    width: 100%;
  }
}
</style>
