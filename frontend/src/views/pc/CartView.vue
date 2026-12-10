<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { cartApi } from '@/api/trade'
import { useCartStore } from '@/stores/cart'
import { formatMoney } from '@/utils/format'

const router = useRouter()
const cartStore = useCartStore()

const shopGroups = computed(() => cartStore.cart.shopGroups || [])
const invalidItems = computed(() =>
  shopGroups.value.flatMap((g: any) => (g.items || []).filter((it: any) => it.valid === false))
)
const validGroups = computed(() =>
  shopGroups.value.filter((g: any) => (g.items || []).some((it: any) => it.valid !== false))
)
const allChecked = computed(() =>
  validGroups.value.length > 0 && validGroups.value.every((g: any) => g.allChecked)
)

async function toggleAll(val: boolean) {
  await cartApi.checkAll(val ? 1 : 0)
  await cartStore.fetchCart()
}

async function toggleItem(item: any, val: boolean) {
  if (item.valid === false) return
  await cartApi.updateChecked(item.id, val ? 1 : 0)
  await cartStore.fetchCart()
}

async function changeQty(item: any, qty: number) {
  if (item.valid === false || !qty || qty < 1) return
  await cartApi.updateQuantity(item.id, qty)
  await cartStore.fetchCart()
}

async function removeItem(id: number) {
  await cartApi.delete(id)
  MessagePlugin.success('已移出购物车')
  await cartStore.fetchCart()
}

async function clearInvalidItems() {
  if (!invalidItems.value.length) return
  await Promise.all(invalidItems.value.map((it: any) => cartApi.delete(it.id)))
  MessagePlugin.success('已清理全部失效商品')
  await cartStore.fetchCart()
}

function goGoods(item: any) {
  if (item.valid === false) return
  router.push(`/goods/${item.goodsId}`)
}

function goCheckout() {
  if (!cartStore.cart.checkedCount) {
    MessagePlugin.warning('请至少勾选一件商品再结算')
    return
  }
  router.push('/checkout')
}

onMounted(() => {
  cartStore.fetchCart()
})
</script>

<template>
  <div class="pc-container cart-page">
    <div class="cart-head">
      <h2>我的购物车</h2>
      <span>全部商品 {{ cartStore.cart.totalCount || 0 }} 件</span>
    </div>

    <t-loading :loading="cartStore.loading">
      <template v-if="shopGroups.length">
        <div v-if="invalidItems.length" class="cart-invalid-banner">
          <span>当前购物车中有 <b>{{ invalidItems.length }}</b> 件商品已失效（下架/关店/规格变更/缺货），不参与结算</span>
          <t-button size="small" variant="outline" theme="danger" @click="clearInvalidItems">一键清理失效商品</t-button>
        </div>

        <div class="cart-table-head">
          <t-checkbox :checked="allChecked" :disabled="validGroups.length === 0" @change="(v) => toggleAll(Boolean(v))">全选</t-checkbox>
          <span>商品信息</span>
          <span>单价</span>
          <span>数量</span>
          <span>小计</span>
          <span>操作</span>
        </div>

        <section v-for="group in shopGroups" :key="group.shopId" class="cart-shop-block">
          <div class="cart-shop-block__head">
            <t-icon name="shop" size="16px" />
            <router-link :to="`/shop/${group.shopId}`">{{ group.shopName }}</router-link>
          </div>
          <div v-for="item in group.items" :key="item.id" :class="['cart-row', { 'is-invalid': item.valid === false }]">
            <t-checkbox
              :checked="item.valid !== false && item.checked === 1"
              :disabled="item.valid === false"
              @change="(v) => toggleItem(item, Boolean(v))"
            />
            <div class="cart-row__goods" @click="goGoods(item)">
              <img :src="item.goodsImage" :alt="item.goodsName" />
              <div>
                <div class="cart-row__title-line">
                  <t-tag v-if="item.valid === false" theme="danger" variant="light" size="small">已失效</t-tag>
                  <strong class="ellipsis-2">{{ item.goodsName }}</strong>
                </div>
                <span class="cart-row__spec">{{ item.specText }}</span>
                <div v-if="item.valid === false" class="cart-row__invalid-reason">{{ item.invalidReason || '商品已失效' }}</div>
              </div>
            </div>
            <div class="cart-row__price">{{ formatMoney(item.price) }}</div>
            <div>
              <t-input-number
                :value="item.quantity"
                :min="1"
                :max="Math.max(1, item.stock || 1)"
                :disabled="item.valid === false"
                size="small"
                style="width: 110px"
                @change="(v) => changeQty(item, Number(v))"
              />
            </div>
            <div class="price-text">{{ item.valid === false ? '--' : formatMoney(item.subtotal) }}</div>
            <div>
              <t-button variant="text" theme="danger" size="small" @click="removeItem(item.id)">删除</t-button>
            </div>
          </div>
        </section>

        <!-- 底部结算条 -->
        <div class="cart-summary-bar">
          <t-checkbox :checked="allChecked" :disabled="validGroups.length === 0" @change="(v) => toggleAll(Boolean(v))">全选</t-checkbox>
          <div class="cart-summary-bar__right">
            <span>已选 <b>{{ cartStore.cart.checkedCount || 0 }}</b> 件商品</span>
            <span>
              合计（不含运费）：<strong class="price-text">{{ formatMoney(cartStore.cart.checkedAmount) }}</strong>
            </span>
            <t-button theme="primary" size="large" @click="goCheckout">去结算</t-button>
          </div>
        </div>
      </template>

      <div v-else class="cart-empty">
        <p>购物车还是空的，快去挑选心仪的好物吧~</p>
        <t-button theme="primary" @click="router.push('/goods')">去逛逛商品</t-button>
      </div>
    </t-loading>
  </div>
</template>

<style lang="scss" scoped>
.cart-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.cart-head {
  display: flex;
  align-items: baseline;
  gap: 12px;
  h2 {
    font-size: 22px;
  }
  span {
    font-size: 13px;
    color: var(--shop-primary);
    font-weight: 600;
  }
}

.cart-table-head,
.cart-row {
  display: grid;
  grid-template-columns: 76px 1fr 120px 140px 130px 90px;
  align-items: center;
  gap: 12px;
}

.cart-table-head {
  background: #ffffff;
  border-radius: 10px;
  padding: 14px 20px;
  font-size: 13px;
  color: #646a73;
  font-weight: 600;
}

.cart-shop-block {
  background: #ffffff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);

  &__head {
    padding: 12px 20px;
    background: #fafafa;
    border-bottom: 1px solid #f0f2f5;
    display: flex;
    align-items: center;
    gap: 8px;
    font-weight: 600;
    font-size: 14px;
  }
}

.cart-invalid-banner {
  background: #fff1f2;
  border: 1px solid #fecdd3;
  border-radius: 10px;
  padding: 12px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  color: #be123c;
}

.cart-row {
  padding: 16px 20px;
  border-bottom: 1px solid #f5f7fa;
  &:last-child {
    border-bottom: none;
  }
  &.is-invalid {
    background: #fafafa;
    opacity: 0.72;
  }

  &__title-line {
    display: flex;
    align-items: center;
    gap: 6px;
  }

  &__invalid-reason {
    margin-top: 4px;
    font-size: 12px;
    color: #e11d48;
  }

  &__goods {
    display: flex;
    align-items: center;
    gap: 14px;
    cursor: pointer;
    img {
      width: 72px;
      height: 72px;
      border-radius: 8px;
      object-fit: cover;
      flex-shrink: 0;
    }
    strong {
      font-size: 14px;
      color: #1f2329;
    }
  }

  &__spec {
    display: inline-block;
    margin-top: 6px;
    padding: 2px 8px;
    background: #f3f4f6;
    border-radius: 4px;
    font-size: 12px;
    color: #646a73;
  }
}

.cart-summary-bar {
  background: #ffffff;
  border-radius: 12px;
  padding: 16px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.06);

  &__right {
    display: flex;
    align-items: center;
    gap: 24px;
    font-size: 14px;
    b {
      color: var(--shop-primary);
    }
    strong {
      font-size: 24px;
    }
  }
}

.cart-empty {
  background: #fff;
  border-radius: 12px;
  padding: 72px 20px;
  text-align: center;
  color: #8f959e;
  p {
    margin-bottom: 16px;
  }
}
</style>
