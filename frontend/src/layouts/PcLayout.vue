<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import { categoryApi } from '@/api/catalog'
import { formatMoney } from '@/utils/format'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const cartStore = useCartStore()

const keyword = ref(String(route.query.keyword || ''))
const categories = ref<any[]>([])
const hotKeywords = ['旗舰手机', 'OLED笔记本', '降噪耳机', '机械键盘', '咖啡机', '人体工学椅']

const buyerUser = computed(() => authStore.sessions.buyer.user)
const isLoggedIn = computed(() => authStore.isLoggedIn('buyer'))

function handleSearch(word?: string) {
  const kw = (word ?? keyword.value).trim()
  keyword.value = kw
  router.push({ path: '/goods', query: kw ? { keyword: kw } : {} })
}

function handleLogout() {
  authStore.clearSession('buyer')
  cartStore.fetchCart()
  MessagePlugin.success('已退出买家登录')
  if (route.meta.requiresAuth) {
    router.push('/')
  }
}

onMounted(async () => {
  try {
    categories.value = await categoryApi.tree()
  } catch {
    categories.value = []
  }
  if (isLoggedIn.value) {
    await authStore.refreshUser('buyer')
    await cartStore.fetchCart()
  }
})
</script>

<template>
  <div class="pc-shell">
    <!-- 顶部快捷栏（复刻 apps/pc shortcut） -->
    <div class="pc-shortcut">
      <div class="pc-container pc-shortcut__inner">
        <div class="pc-shortcut__left">
          <span class="pc-shortcut__brand-tip">欢迎来到 MiniShop 品质商城</span>
          <template v-if="isLoggedIn">
            <router-link to="/member" class="pc-shortcut__link pc-shortcut__user">
              Hi，{{ buyerUser.nickname || buyerUser.username }}
            </router-link>
            <span class="pc-shortcut__balance">余额 {{ formatMoney(buyerUser.balance) }}</span>
            <a href="javascript:;" class="pc-shortcut__link" @click="handleLogout">退出</a>
          </template>
          <template v-else>
            <router-link to="/login" class="pc-shortcut__link pc-shortcut__link--accent">请登录</router-link>
            <router-link to="/register" class="pc-shortcut__link">免费注册</router-link>
          </template>
        </div>
        <div class="pc-shortcut__right">
          <router-link to="/member/orders" class="pc-shortcut__link">我的订单</router-link>
          <span class="pc-shortcut__sep">|</span>
          <router-link to="/member" class="pc-shortcut__link">会员中心</router-link>
          <span class="pc-shortcut__sep">|</span>
          <router-link to="/coupons" class="pc-shortcut__link">领券中心</router-link>
          <span class="pc-shortcut__sep">|</span>
          <router-link to="/seckill" class="pc-shortcut__link">限时秒杀</router-link>
          <span class="pc-shortcut__sep">|</span>
          <router-link to="/seller/dashboard" class="pc-shortcut__portal-btn pc-shortcut__portal-btn--seller">
            商家中心
          </router-link>
          <router-link to="/admin/dashboard" class="pc-shortcut__portal-btn pc-shortcut__portal-btn--admin">
            平台管理端
          </router-link>
        </div>
      </div>
    </div>

    <!-- 品牌与搜索头部（复刻 apps/pc headers） -->
    <header class="pc-header">
      <div class="pc-container pc-header__inner">
        <router-link to="/" class="pc-logo">
          <span class="pc-logo__mark">M</span>
          <div class="pc-logo__text">
            <strong>MiniShop</strong>
            <span>品质多端电商平台</span>
          </div>
        </router-link>

        <div class="pc-search">
          <div class="pc-search__box">
            <input
              v-model="keyword"
              type="text"
              placeholder="搜索商品名称、品牌或核心卖点，如：Nova 手机、咖啡机..."
              @keyup.enter="handleSearch()"
            />
            <button type="button" @click="handleSearch()">搜索</button>
          </div>
          <div class="pc-search__hot">
            <a
              v-for="word in hotKeywords"
              :key="word"
              href="javascript:;"
              @click="handleSearch(word)"
            >
              {{ word }}
            </a>
          </div>
        </div>

        <router-link to="/cart" class="pc-cart-entry">
          <t-icon name="cart" size="20px" />
          <span>我的购物车</span>
          <span class="pc-cart-entry__badge">{{ cartStore.cart.totalCount || 0 }}</span>
        </router-link>
      </div>

      <!-- 主导航条 -->
      <nav class="pc-nav">
        <div class="pc-container pc-nav__inner">
          <router-link to="/goods" class="pc-nav__all">
            <t-icon name="view-list" size="16px" />
            <span>全部商品分类</span>
          </router-link>
          <div class="pc-nav__links">
            <router-link to="/" class="pc-nav__item" exact-active-class="is-active">商城首页</router-link>
            <router-link to="/seckill" class="pc-nav__item pc-nav__item--hot" active-class="is-active">
              限时秒杀
            </router-link>
            <router-link to="/coupons" class="pc-nav__item" active-class="is-active">领券中心</router-link>
            <router-link
              v-for="cat in categories.slice(0, 6)"
              :key="cat.id"
              :to="`/goods?categoryId=${cat.id}`"
              class="pc-nav__item"
            >
              {{ cat.name }}
            </router-link>
          </div>
        </div>
      </nav>
    </header>

    <!-- 页面主内容 -->
    <main class="pc-main">
      <router-view />
    </main>

    <!-- 底部保障栏（复刻 apps/pc AppFooter） -->
    <footer class="pc-footer">
      <div class="pc-container">
        <div class="pc-footer__pillars">
          <div class="pc-footer__pillar">
            <span class="pc-footer__badge">正</span>
            <div>
              <strong>官方正品保障</strong>
              <p>严选品牌直供，假一赔十</p>
            </div>
          </div>
          <div class="pc-footer__pillar">
            <span class="pc-footer__badge">快</span>
            <div>
              <strong>极速闪电发货</strong>
              <p>核心仓次日达，全程物流追踪</p>
            </div>
          </div>
          <div class="pc-footer__pillar">
            <span class="pc-footer__badge">保</span>
            <div>
              <strong>无忧售后服务</strong>
              <p>支持7天无理由退换与极速退款</p>
            </div>
          </div>
          <div class="pc-footer__pillar">
            <span class="pc-footer__badge">全</span>
            <div>
              <strong>三端协同体系</strong>
              <p>买家前台 / 商家中心 / 平台管理一体联动</p>
            </div>
          </div>
        </div>
        <div class="pc-footer__copy">
          MiniShop Spring Boot 3 + Vue 3 三层架构全栈电商示范工程 · 演示账号统一密码：123456（买家 buyer1 / 商家 seller1 / 管理员 admin）
        </div>
      </div>
    </footer>
  </div>
</template>

<style lang="scss" scoped>
.pc-shell {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.pc-shortcut {
  background: #f3f4f6;
  border-bottom: 1px solid #e5e7eb;
  font-size: 12px;
  color: #646a73;

  &__inner {
    height: 36px;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  &__left,
  &__right {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  &__brand-tip {
    color: #8f959e;
  }

  &__link {
    transition: color 0.15s;
    &:hover {
      color: var(--shop-primary);
    }
    &--accent {
      color: var(--shop-primary);
      font-weight: 600;
    }
  }

  &__user {
    font-weight: 600;
    color: #1f2329;
  }

  &__balance {
    color: #d97706;
    font-weight: 600;
  }

  &__sep {
    color: #d1d5db;
  }

  &__portal-btn {
    padding: 2px 10px;
    border-radius: 99px;
    font-weight: 600;
    font-size: 12px;
    &--seller {
      background: #e6f7f1;
      color: #0f766e;
    }
    &--admin {
      background: #e8f0fe;
      color: #0052d9;
    }
  }
}

.pc-header {
  background: #ffffff;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);

  &__inner {
    height: 92px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 32px;
  }
}

.pc-logo {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;

  &__mark {
    width: 44px;
    height: 44px;
    border-radius: 12px;
    background: linear-gradient(135deg, #f42424, #ff6b35);
    color: #fff;
    font-size: 24px;
    font-weight: 800;
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 6px 14px rgba(244, 36, 36, 0.25);
  }

  &__text {
    display: flex;
    flex-direction: column;
    strong {
      font-size: 22px;
      line-height: 1.1;
      letter-spacing: -0.5px;
      color: #1f2329;
    }
    span {
      font-size: 12px;
      color: #8f959e;
      margin-top: 2px;
    }
  }
}

.pc-search {
  flex: 1;
  max-width: 600px;

  &__box {
    display: flex;
    height: 42px;
    border: 2px solid var(--shop-primary);
    border-radius: 8px;
    overflow: hidden;
    background: #fff;

    input {
      flex: 1;
      border: none;
      outline: none;
      padding: 0 14px;
      font-size: 14px;
    }

    button {
      width: 96px;
      border: none;
      background: var(--shop-primary);
      color: #fff;
      font-size: 15px;
      font-weight: 600;
      cursor: pointer;
      transition: background 0.15s;
      &:hover {
        background: var(--shop-primary-hover);
      }
    }
  }

  &__hot {
    margin-top: 6px;
    display: flex;
    gap: 14px;
    font-size: 12px;
    color: #8f959e;
    a:hover {
      color: var(--shop-primary);
    }
  }
}

.pc-cart-entry {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 42px;
  padding: 0 18px;
  border: 1px solid #fecaca;
  background: #fff5f5;
  color: var(--shop-primary);
  border-radius: 8px;
  font-weight: 600;
  font-size: 14px;
  flex-shrink: 0;
  transition: all 0.15s;

  &:hover {
    background: var(--shop-primary);
    color: #fff;
    .pc-cart-entry__badge {
      background: #fff;
      color: var(--shop-primary);
    }
  }

  &__badge {
    min-width: 22px;
    height: 22px;
    padding: 0 6px;
    border-radius: 99px;
    background: var(--shop-primary);
    color: #fff;
    font-size: 12px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
  }
}

.pc-nav {
  border-top: 1px solid #f2f3f5;
  border-bottom: 2px solid var(--shop-primary);

  &__inner {
    height: 44px;
    display: flex;
    align-items: center;
    gap: 24px;
  }

  &__all {
    width: 210px;
    height: 44px;
    background: var(--shop-primary);
    color: #fff;
    font-weight: 600;
    font-size: 14px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    flex-shrink: 0;
  }

  &__links {
    display: flex;
    align-items: center;
    gap: 26px;
    overflow-x: auto;
  }

  &__item {
    font-size: 15px;
    font-weight: 500;
    color: #1f2329;
    white-space: nowrap;
    transition: color 0.15s;
    &:hover,
    &.is-active {
      color: var(--shop-primary);
      font-weight: 600;
    }
    &--hot {
      color: var(--shop-primary);
      font-weight: 700;
    }
  }
}

.pc-main {
  flex: 1 0 auto;
  padding: 20px 0 48px;
}

.pc-footer {
  background: #ffffff;
  border-top: 1px solid #e5e7eb;
  padding: 32px 0 24px;

  &__pillars {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 24px;
    padding-bottom: 24px;
    border-bottom: 1px solid #f0f2f5;
  }

  &__pillar {
    display: flex;
    align-items: center;
    gap: 14px;
    strong {
      display: block;
      font-size: 15px;
      color: #1f2329;
    }
    p {
      font-size: 12px;
      color: #8f959e;
      margin-top: 2px;
    }
  }

  &__badge {
    width: 42px;
    height: 42px;
    border-radius: 50%;
    border: 2px solid var(--shop-primary);
    color: var(--shop-primary);
    font-size: 18px;
    font-weight: 800;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  &__copy {
    padding-top: 18px;
    text-align: center;
    font-size: 12px;
    color: #8f959e;
  }
}
</style>
