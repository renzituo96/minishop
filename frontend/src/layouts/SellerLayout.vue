<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { useAuthStore } from '@/stores/auth'
import { shopApi } from '@/api/catalog'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const sellerUser = computed(() => authStore.sessions.seller.user)
const sellerShop = computed(() => authStore.sessions.seller.shop)
const activeMenu = computed(() => route.path)

const menuItems = [
  { path: '/seller/dashboard', label: '店铺工作台', icon: 'dashboard' },
  { path: '/seller/goods', label: '商品管理', icon: 'shop' },
  { path: '/seller/orders', label: '订单与发货', icon: 'fact-check' },
  { path: '/seller/after-sales', label: '售后审核', icon: 'service' },
  { path: '/seller/comments', label: '评价回复', icon: 'chat' },
  { path: '/seller/marketing', label: '促销与秒杀', icon: 'discount' },
  { path: '/seller/settings', label: '店铺设置', icon: 'setting' }
]

function handleMenuChange(val: string) {
  router.push(val)
}

function handleLogout() {
  authStore.clearSession('seller')
  MessagePlugin.success('已退出商家中心')
  router.push('/seller/login')
}

onMounted(async () => {
  if (authStore.isLoggedIn('seller') && !sellerShop.value) {
    try {
      const shop = await shopApi.myShop()
      authStore.setSession('seller', authStore.sessions.seller.token, authStore.sessions.seller.user, shop)
    } catch {
      // ignore
    }
  }
})
</script>

<template>
  <t-layout class="portal-layout">
    <t-aside width="232px" class="portal-aside portal-aside--seller">
      <div class="portal-brand">
        <img :src="sellerShop?.logo || '/images/shops/digital-shop.jpg'" class="portal-brand__logo" />
        <div class="portal-brand__info">
          <strong class="ellipsis-1">{{ sellerShop?.shopName || 'MiniShop 商家端' }}</strong>
          <span>Seller Workspace</span>
        </div>
      </div>

      <t-menu theme="dark" :value="activeMenu" width="232px" @change="(v) => handleMenuChange(String(v))">
        <t-menu-item v-for="item in menuItems" :key="item.path" :value="item.path">
          <template #icon><t-icon :name="item.icon" /></template>
          {{ item.label }}
        </t-menu-item>
      </t-menu>
    </t-aside>

    <t-layout>
      <t-header class="portal-header">
        <div class="portal-header__left">
          <span class="portal-header__title">{{ route.meta.title || '商家中心' }}</span>
          <t-tag v-if="sellerShop?.selfOperated === 1" theme="primary" variant="light" size="small">平台自营</t-tag>
        </div>
        <div class="portal-header__right">
          <t-button variant="outline" size="small" @click="router.push('/')">前往买家商城</t-button>
          <t-button variant="outline" size="small" @click="router.push('/admin/dashboard')">平台管理端</t-button>
          <span class="portal-header__user">{{ sellerUser?.nickname || sellerUser?.username }}</span>
          <t-button theme="danger" variant="text" size="small" @click="handleLogout">退出</t-button>
        </div>
      </t-header>

      <t-content class="portal-content">
        <router-view />
      </t-content>
    </t-layout>
  </t-layout>
</template>

<style lang="scss" scoped>
.portal-layout {
  min-height: 100vh;
}

.portal-aside {
  background: #141e27;
  display: flex;
  flex-direction: column;
  :deep(.t-default-menu.t-menu--dark) {
    background: transparent;
  }
}

.portal-brand {
  height: 64px;
  padding: 0 18px;
  display: flex;
  align-items: center;
  gap: 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  color: #fff;

  &__logo {
    width: 36px;
    height: 36px;
    border-radius: 8px;
    object-fit: cover;
    flex-shrink: 0;
  }

  &__info {
    overflow: hidden;
    strong {
      display: block;
      font-size: 14px;
    }
    span {
      font-size: 11px;
      color: rgba(255, 255, 255, 0.55);
    }
  }
}

.portal-header {
  height: 60px;
  padding: 0 24px;
  background: #ffffff;
  border-bottom: 1px solid #e7e9ee;
  display: flex;
  align-items: center;
  justify-content: space-between;

  &__left,
  &__right {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  &__title {
    font-size: 16px;
    font-weight: 600;
    color: #1f2329;
  }

  &__user {
    font-size: 13px;
    color: #4b5563;
    font-weight: 500;
  }
}

.portal-content {
  padding: 20px 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 60px);
}
</style>
