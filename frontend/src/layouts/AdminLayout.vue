<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const adminUser = computed(() => authStore.sessions.admin.user)
const activeMenu = computed(() => route.path)

const menuItems = [
  { path: '/admin/dashboard', label: '平台数据看板', icon: 'chart-line' },
  { path: '/admin/goods', label: '商品管理与审核', icon: 'cart' },
  { path: '/admin/categories', label: '商品分类管理', icon: 'view-module' },
  { path: '/admin/brands', label: '品牌管理', icon: 'star' },
  { path: '/admin/shops', label: '店铺与入驻审核', icon: 'shop' },
  { path: '/admin/orders', label: '全平台订单', icon: 'fact-check' },
  { path: '/admin/after-sales', label: '售后监管', icon: 'service' },
  { path: '/admin/marketing', label: '营销与首页装修', icon: 'discount' },
  { path: '/admin/users', label: '会员与用户管理', icon: 'usergroup' }
]

function handleMenuChange(val: string) {
  router.push(val)
}

function handleLogout() {
  authStore.clearSession('admin')
  MessagePlugin.success('已退出平台管理端')
  router.push('/admin/login')
}
</script>

<template>
  <t-layout class="portal-layout">
    <t-aside width="232px" class="portal-aside">
      <div class="portal-brand">
        <div class="portal-brand__badge">M</div>
        <div class="portal-brand__info">
          <strong>MiniShop Admin</strong>
          <span>平台运营管理中心</span>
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
          <span class="portal-header__title">{{ route.meta.title || '平台管理端' }}</span>
        </div>
        <div class="portal-header__right">
          <t-button variant="outline" size="small" @click="router.push('/')">前往买家商城</t-button>
          <t-button variant="outline" size="small" @click="router.push('/seller/dashboard')">商家中心</t-button>
          <span class="portal-header__user">{{ adminUser?.nickname || adminUser?.username }}</span>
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
  background: #0f172a;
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

  &__badge {
    width: 36px;
    height: 36px;
    border-radius: 10px;
    background: linear-gradient(135deg, #0052d9, #38bdf8);
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 18px;
    font-weight: 800;
  }

  &__info {
    strong {
      display: block;
      font-size: 15px;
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
