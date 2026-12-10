<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { goodsApi } from '@/api/catalog'
import { commentApi } from '@/api/trade'
import { marketingApi } from '@/api/marketing'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import { formatMoney } from '@/utils/format'
import { sanitizeHtml } from '@/utils/sanitize'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const cartStore = useCartStore()

const loading = ref(true)
const goods = ref<any>(null)
const comments = ref<any[]>([])
const activeImage = ref('')
const selectedSku = ref<any>(null)
const quantity = ref(1)
const activeTab = ref('detail')
const seckillInfo = ref<any>(null)
const safeDetailHtml = computed(() => sanitizeHtml(goods.value?.detailHtml))

const displayPrice = computed(() => {
  if (seckillInfo.value && selectedSku.value?.id === seckillInfo.value.skuId) {
    return seckillInfo.value.seckillPrice
  }
  return selectedSku.value?.price ?? goods.value?.price ?? 0
})

const displayStock = computed(() => {
  if (seckillInfo.value && selectedSku.value?.id === seckillInfo.value.skuId) {
    return Math.max(0, seckillInfo.value.seckillStock - seckillInfo.value.soldCount)
  }
  return selectedSku.value?.stock ?? goods.value?.stock ?? 0
})

async function loadDetail() {
  loading.value = true
  try {
    const id = route.params.id as string
    const [detailRes, commentRes] = await Promise.all([
      goodsApi.getById(id),
      commentApi.listByGoods(id)
    ])
    goods.value = detailRes
    comments.value = commentRes || []
    activeImage.value = detailRes.galleryImages?.[0] || detailRes.mainImage

    const preferredSkuId = route.query.skuId ? Number(route.query.skuId) : null
    selectedSku.value =
      detailRes.skus?.find((s: any) => s.id === preferredSkuId) ||
      detailRes.skus?.[0] ||
      null

    seckillInfo.value = null
    if (route.query.seckillId) {
      const activities = await marketingApi.listSeckill()
      for (const act of activities || []) {
        const hit = act.goodsList?.find((g: any) => g.id === Number(route.query.seckillId))
        if (hit) {
          seckillInfo.value = hit
          break
        }
      }
    }
  } finally {
    loading.value = false
  }
}

function selectSku(sku: any) {
  selectedSku.value = sku
  if (sku.image) activeImage.value = sku.image
  if (quantity.value > sku.stock) quantity.value = Math.max(1, sku.stock)
}

async function handleAddCart() {
  if (!authStore.isLoggedIn('buyer')) {
    MessagePlugin.warning('请先登录买家账号')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (!selectedSku.value) {
    MessagePlugin.warning('请选择商品规格')
    return
  }
  await cartStore.addToCart(goods.value.id, selectedSku.value.id, quantity.value)
  MessagePlugin.success('已加入购物车')
}

function handleBuyNow() {
  if (!authStore.isLoggedIn('buyer')) {
    MessagePlugin.warning('请先登录买家账号')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (!selectedSku.value) {
    MessagePlugin.warning('请选择商品规格')
    return
  }
  router.push({
    path: '/checkout',
    query: {
      mode: 'direct',
      goodsId: String(goods.value.id),
      skuId: String(selectedSku.value.id),
      quantity: String(quantity.value),
      seckillGoodsId:
        seckillInfo.value && selectedSku.value.id === seckillInfo.value.skuId
          ? String(seckillInfo.value.id)
          : undefined
    }
  })
}

async function handleToggleFavorite() {
  if (!authStore.isLoggedIn('buyer')) {
    MessagePlugin.warning('请先登录')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  const fav = await goodsApi.toggleFavorite(goods.value.id)
  goods.value.favorited = fav
  MessagePlugin.success(fav ? '已加入收藏夹' : '已取消收藏')
}

watch(() => route.params.id, loadDetail)
onMounted(loadDetail)
</script>

<template>
  <div class="pc-container">
    <t-loading :loading="loading">
      <template v-if="goods">
        <!-- 主信息区 -->
        <section class="detail-top">
          <!-- 左侧相册 -->
          <div class="detail-gallery">
            <div class="detail-gallery__main">
              <img :src="activeImage || goods.mainImage" :alt="goods.name" />
            </div>
            <div class="detail-gallery__thumbs">
              <div
                v-for="(img, idx) in goods.galleryImages"
                :key="idx"
                :class="['detail-gallery__thumb', { 'is-active': activeImage === img }]"
                @click="activeImage = img"
              >
                <img :src="img" alt="thumb" />
              </div>
            </div>
          </div>

          <!-- 中间选购面板 -->
          <div class="detail-purchase">
            <div class="detail-purchase__tags">
              <t-tag v-if="goods.shop?.selfOperated === 1" theme="danger" size="small">平台自营</t-tag>
              <t-tag v-if="goods.brandName && goods.brandName !== '-'" theme="primary" variant="light" size="small">{{ goods.brandName }}</t-tag>
              <t-tag variant="light" size="small">{{ goods.categoryName }}</t-tag>
            </div>
            <h1>{{ goods.name }}</h1>
            <p class="detail-purchase__sub">{{ goods.subtitle }}</p>

            <div class="detail-price-box">
              <div v-if="seckillInfo && selectedSku?.id === seckillInfo.skuId" class="seckill-strip">
                <span>⚡ 限时超级秒杀专享价</span>
                <span>剩余 {{ displayStock }} 件</span>
              </div>
              <div class="detail-price-box__row">
                <span class="label">商城价</span>
                <span class="price-text detail-price-box__val">{{ formatMoney(displayPrice) }}</span>
                <span v-if="selectedSku?.originalPrice > displayPrice" class="line-price">
                  {{ formatMoney(selectedSku.originalPrice) }}
                </span>
              </div>
              <div class="detail-price-box__meta">
                <span>累计销量：<b>{{ goods.salesCount }}</b> 件</span>
                <span>当前规格库存：<b>{{ displayStock }}</b> 件</span>
                <span>运费：<b>全场包邮</b></span>
              </div>
            </div>

            <!-- 多规格 SKU 选择 -->
            <div class="sku-section">
              <div class="sku-section__label">选择规格：</div>
              <div class="sku-section__list">
                <button
                  v-for="sku in goods.skus"
                  :key="sku.id"
                  type="button"
                  :class="['sku-pill', { 'is-active': selectedSku?.id === sku.id, 'is-disabled': sku.stock <= 0 }]"
                  :disabled="sku.stock <= 0"
                  @click="selectSku(sku)"
                >
                  {{ sku.specText }}
                  <span class="sku-pill__price">{{ formatMoney(sku.price) }}</span>
                </button>
              </div>
            </div>

            <!-- 数量与操作按钮 -->
            <div class="qty-section">
              <span class="qty-section__label">购买数量：</span>
              <t-input-number v-model="quantity" :min="1" :max="Math.max(1, displayStock)" />
            </div>

            <div class="action-row">
              <t-button theme="primary" size="large" :disabled="displayStock <= 0" @click="handleBuyNow">
                立即购买
              </t-button>
              <t-button variant="outline" theme="primary" size="large" :disabled="displayStock <= 0" @click="handleAddCart">
                <template #icon><t-icon name="cart" /></template>
                加入购物车
              </t-button>
              <t-button variant="outline" size="large" @click="handleToggleFavorite">
                <template #icon><t-icon :name="goods.favorited ? 'heart-filled' : 'heart'" /></template>
                {{ goods.favorited ? '已收藏' : '收藏商品' }}
              </t-button>
            </div>
          </div>

          <!-- 右侧店铺卡片 -->
          <aside v-if="goods.shop" class="shop-card">
            <div class="shop-card__head">
              <img :src="goods.shop.logo" :alt="goods.shop.shopName" />
              <div>
                <strong>{{ goods.shop.shopName }}</strong>
                <t-tag v-if="goods.shop.selfOperated === 1" theme="danger" size="small" variant="light">官方自营</t-tag>
              </div>
            </div>
            <p class="shop-card__desc">{{ goods.shop.description }}</p>
            <div class="shop-card__scores">
              <div><span>描述相符</span><b>{{ goods.shop.descriptionScore }}</b></div>
              <div><span>服务态度</span><b>{{ goods.shop.serviceScore }}</b></div>
              <div><span>物流速度</span><b>{{ goods.shop.deliveryScore }}</b></div>
            </div>
            <t-button theme="default" variant="outline" block @click="router.push(`/shop/${goods.shop.id}`)">
              进入店铺逛逛
            </t-button>
          </aside>
        </section>

        <!-- 下半区：商品详情与评价 -->
        <section class="detail-tabs-card">
          <t-tabs v-model="activeTab" size="large">
            <t-tab-panel value="detail" label="商品详情">
              <div class="rich-content" v-html="safeDetailHtml"></div>
            </t-tab-panel>
            <t-tab-panel value="comments" :label="`买家评价 (${comments.length})`">
              <div v-if="comments.length" class="comment-list">
                <div v-for="c in comments" :key="c.id" class="comment-item">
                  <div class="comment-item__user">
                    <img :src="c.userAvatar || '/images/avatars/buyer1.jpg'" alt="avatar" />
                    <div>
                      <strong>{{ c.userNickname }}</strong>
                      <span>{{ c.specText }} · {{ c.createTime }}</span>
                    </div>
                    <t-rate :value="c.rating" readonly size="16px" />
                  </div>
                  <p class="comment-item__text">{{ c.content }}</p>
                  <div v-if="c.replyContent" class="comment-item__reply">
                    <b>商家回复：</b>{{ c.replyContent }}
                  </div>
                </div>
              </div>
              <div v-else class="comment-empty">暂无评价，购买确认收货后可发表首条评价~</div>
            </t-tab-panel>
          </t-tabs>
        </section>
      </template>
    </t-loading>
  </div>
</template>

<style lang="scss" scoped>
.detail-top {
  background: #ffffff;
  border-radius: 12px;
  padding: 24px;
  display: grid;
  grid-template-columns: 380px 1fr 240px;
  gap: 28px;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}

.detail-gallery {
  &__main {
    width: 380px;
    height: 380px;
    border-radius: 12px;
    overflow: hidden;
    background: #f8fafc;
    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  }
  &__thumbs {
    margin-top: 12px;
    display: flex;
    gap: 10px;
  }
  &__thumb {
    width: 68px;
    height: 68px;
    border-radius: 8px;
    overflow: hidden;
    border: 2px solid transparent;
    cursor: pointer;
    &.is-active {
      border-color: var(--shop-primary);
    }
    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  }
}

.detail-purchase {
  display: flex;
  flex-direction: column;
  gap: 14px;

  &__tags {
    display: flex;
    gap: 8px;
  }

  h1 {
    font-size: 22px;
    line-height: 1.35;
    color: #1f2329;
  }

  &__sub {
    font-size: 14px;
    color: #f42424;
  }
}

.detail-price-box {
  background: #fff6f6;
  border-radius: 10px;
  overflow: hidden;
  border: 1px solid #fee2e2;

  .seckill-strip {
    background: linear-gradient(90deg, #dc2626, #f97316);
    color: #fff;
    padding: 8px 16px;
    font-size: 13px;
    font-weight: 700;
    display: flex;
    justify-content: space-between;
  }

  &__row {
    padding: 16px 18px 10px;
    display: flex;
    align-items: baseline;
    gap: 12px;
    .label {
      font-size: 13px;
      color: #646a73;
    }
  }

  &__val {
    font-size: 32px;
  }

  &__meta {
    padding: 0 18px 14px;
    display: flex;
    gap: 24px;
    font-size: 12px;
    color: #646a73;
    b {
      color: #1f2329;
    }
  }
}

.sku-section {
  &__label {
    font-size: 13px;
    color: #646a73;
    margin-bottom: 10px;
  }
  &__list {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
  }
}

.sku-pill {
  padding: 9px 14px;
  border-radius: 8px;
  border: 1px solid #dcdfe6;
  background: #fff;
  cursor: pointer;
  font-size: 13px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  transition: all 0.15s;

  &__price {
    color: #8f959e;
    font-size: 12px;
  }

  &:hover,
  &.is-active {
    border-color: var(--shop-primary);
    background: #fff1f1;
    color: var(--shop-primary);
    font-weight: 600;
    .sku-pill__price {
      color: var(--shop-primary);
    }
  }

  &.is-disabled {
    opacity: 0.45;
    cursor: not-allowed;
  }
}

.qty-section {
  display: flex;
  align-items: center;
  gap: 12px;
  &__label {
    font-size: 13px;
    color: #646a73;
  }
}

.action-row {
  margin-top: 8px;
  display: flex;
  gap: 12px;
}

.shop-card {
  border-left: 1px solid #f0f2f5;
  padding-left: 20px;
  display: flex;
  flex-direction: column;
  gap: 14px;

  &__head {
    display: flex;
    align-items: center;
    gap: 10px;
    img {
      width: 44px;
      height: 44px;
      border-radius: 10px;
      object-fit: cover;
    }
    strong {
      display: block;
      font-size: 14px;
      margin-bottom: 4px;
    }
  }

  &__desc {
    font-size: 12px;
    color: #646a73;
    line-height: 1.5;
  }

  &__scores {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    background: #f8fafc;
    border-radius: 8px;
    padding: 10px 6px;
    text-align: center;
    span {
      display: block;
      font-size: 11px;
      color: #8f959e;
    }
    b {
      color: var(--shop-primary);
      font-size: 14px;
    }
  }
}

.detail-tabs-card {
  margin-top: 20px;
  background: #ffffff;
  border-radius: 12px;
  padding: 20px 24px;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}

.rich-content {
  padding: 20px 8px;
  line-height: 1.8;
  font-size: 15px;
  color: #374151;
  :deep(h3) {
    font-size: 18px;
    margin-bottom: 10px;
    color: #1f2329;
  }
  :deep(ul) {
    margin-top: 10px;
    padding-left: 22px;
  }
  :deep(img) {
    max-width: 100%;
    height: auto;
    border-radius: 8px;
  }
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-top: 16px;
}

.comment-item {
  border-bottom: 1px solid #f0f2f5;
  padding-bottom: 16px;

  &__user {
    display: flex;
    align-items: center;
    gap: 12px;
    img {
      width: 36px;
      height: 36px;
      border-radius: 50%;
      object-fit: cover;
    }
    strong {
      display: block;
      font-size: 14px;
    }
    span {
      font-size: 12px;
      color: #8f959e;
    }
    > div {
      flex: 1;
    }
  }

  &__text {
    margin-top: 10px;
    font-size: 14px;
    line-height: 1.6;
    color: #1f2329;
  }

  &__reply {
    margin-top: 10px;
    padding: 10px 14px;
    background: #f8fafc;
    border-radius: 8px;
    font-size: 13px;
    color: #4b5563;
  }
}

.comment-empty {
  padding: 40px 0;
  text-align: center;
  color: #8f959e;
}
</style>
