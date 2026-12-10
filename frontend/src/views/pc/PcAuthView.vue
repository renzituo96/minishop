<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const cartStore = useCartStore()

const activeTab = ref<string>(route.meta.mode === 'register' ? 'register' : 'login')
const loading = ref(false)
const redirectTarget = computed(() => String(route.query.redirect || '/'))

const loginForm = reactive({
  username: '',
  password: ''
})

const registerForm = reactive({
  username: '',
  nickname: '',
  phone: '',
  password: ''
})

function fillDemo(username: string) {
  activeTab.value = 'login'
  loginForm.username = username
  loginForm.password = '123456'
}

async function submitLogin() {
  if (!loginForm.username || !loginForm.password) {
    MessagePlugin.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    await authStore.login('buyer', {
      username: loginForm.username,
      password: loginForm.password
    })
    await cartStore.fetchCart()
    MessagePlugin.success('登录成功，欢迎回来！')
    router.replace(redirectTarget.value)
  } finally {
    loading.value = false
  }
}

async function submitRegister() {
  if (!registerForm.username || !registerForm.password || !registerForm.nickname) {
    MessagePlugin.warning('请完整填写注册信息')
    return
  }
  loading.value = true
  try {
    await authStore.registerBuyer(registerForm)
    await cartStore.fetchCart()
    MessagePlugin.success('注册成功，已自动登录并赠送新人体验金！')
    router.replace('/')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="pc-auth">
    <header class="pc-auth__header">
      <div class="pc-container pc-auth__header-inner">
        <router-link to="/" class="pc-auth__logo">
          <span class="pc-auth__logo-mark">M</span>
          <strong>MiniShop</strong>
          <span class="pc-auth__welcome">{{ activeTab === 'login' ? '欢迎登录' : '欢迎注册' }}</span>
        </router-link>
        <div class="pc-auth__links">
          <router-link to="/">返回首页</router-link>
          <router-link to="/seller/login">商家中心登录</router-link>
          <router-link to="/admin/login">平台管理端登录</router-link>
        </div>
      </div>
    </header>

    <section class="pc-auth__banner">
      <div class="pc-auth__banner-inner">
        <div class="pc-auth__campaign">
          <p class="pc-auth__kicker">MINISHOP MULTI-PORTAL MALL</p>
          <h1>购物轻松，品质直达</h1>
          <p class="pc-auth__copy">安全登录后继续浏览、收藏、领券、加购与极速结算体验</p>
          <div class="pc-auth__demo-box">
            <span class="pc-auth__demo-title">快捷填充买家演示账号（密码 123456）：</span>
            <div class="pc-auth__demo-btns">
              <button type="button" @click="fillDemo('buyer1')">买家 张小凡 (buyer1)</button>
              <button type="button" @click="fillDemo('buyer2')">买家 林清浅 (buyer2)</button>
            </div>
          </div>
        </div>

        <div class="pc-auth__card">
          <t-tabs v-model="activeTab" size="large">
            <t-tab-panel value="login" label="账号登录">
              <t-form class="pc-auth__form" label-align="top" @submit="submitLogin">
                <t-form-item label="用户名">
                  <t-input v-model="loginForm.username" size="large" placeholder="请输入用户名（如 buyer1）">
                    <template #prefix-icon><t-icon name="user" /></template>
                  </t-input>
                </t-form-item>
                <t-form-item label="登录密码">
                  <t-input v-model="loginForm.password" type="password" size="large" placeholder="请输入密码（如 123456）">
                    <template #prefix-icon><t-icon name="lock-on" /></template>
                  </t-input>
                </t-form-item>
                <t-button theme="primary" size="large" block :loading="loading" @click="submitLogin">
                  立即登录
                </t-button>
              </t-form>
            </t-tab-panel>

            <t-tab-panel value="register" label="免费注册">
              <t-form class="pc-auth__form" label-align="top" @submit="submitRegister">
                <t-form-item label="用户名">
                  <t-input v-model="registerForm.username" placeholder="3-32位字母或数字" />
                </t-form-item>
                <t-form-item label="昵称">
                  <t-input v-model="registerForm.nickname" placeholder="请输入展示昵称" />
                </t-form-item>
                <t-form-item label="手机号（选填）">
                  <t-input v-model="registerForm.phone" placeholder="用于收货联系" />
                </t-form-item>
                <t-form-item label="设置密码">
                  <t-input v-model="registerForm.password" type="password" placeholder="不少于6位" />
                </t-form-item>
                <t-button theme="primary" size="large" block :loading="loading" @click="submitRegister">
                  注册并登录
                </t-button>
              </t-form>
            </t-tab-panel>
          </t-tabs>
        </div>
      </div>
    </section>
  </div>
</template>

<style lang="scss" scoped>
.pc-auth {
  min-height: 100vh;
  background: #ffffff;

  &__header {
    height: 86px;
    border-bottom: 1px solid #f0f2f5;
  }

  &__header-inner {
    height: 100%;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  &__logo {
    display: flex;
    align-items: center;
    gap: 12px;
    strong {
      font-size: 24px;
      color: #1f2329;
    }
  }

  &__logo-mark {
    width: 42px;
    height: 42px;
    border-radius: 12px;
    background: linear-gradient(135deg, #f42424, #ff6b35);
    color: #fff;
    font-size: 22px;
    font-weight: 800;
    display: inline-flex;
    align-items: center;
    justify-content: center;
  }

  &__welcome {
    padding-left: 14px;
    border-left: 1px solid #dcdfe6;
    font-size: 18px;
    color: #4b5563;
  }

  &__links {
    display: flex;
    gap: 20px;
    font-size: 14px;
    color: #646a73;
    a:hover {
      color: var(--shop-primary);
    }
  }

  /* 复刻 apps/pc/src/views/auth/login.vue 经典红底斜纹 Banner */
  &__banner {
    min-height: 540px;
    display: flex;
    align-items: center;
    background:
      linear-gradient(
        135deg,
        rgba(255, 255, 255, 0.1) 0 25%,
        transparent 25% 50%,
        rgba(255, 255, 255, 0.08) 50% 75%,
        transparent 75%
      ),
      #e43b52;
    background-size: 96px 96px, auto;
  }

  &__banner-inner {
    width: 1080px;
    max-width: 94%;
    margin: 0 auto;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 40px;
    padding: 36px 0;
  }

  &__campaign {
    color: #ffffff;
    max-width: 520px;

    h1 {
      font-size: 44px;
      font-weight: 800;
      margin: 12px 0 16px;
      line-height: 1.15;
    }
  }

  &__kicker {
    display: inline-block;
    padding: 4px 12px;
    border-radius: 99px;
    background: rgba(255, 255, 255, 0.18);
    font-size: 12px;
    letter-spacing: 1px;
    font-weight: 600;
  }

  &__copy {
    font-size: 16px;
    color: rgba(255, 255, 255, 0.9);
    line-height: 1.6;
  }

  &__demo-box {
    margin-top: 28px;
    padding: 16px 18px;
    border-radius: 12px;
    background: rgba(0, 0, 0, 0.18);
    backdrop-filter: blur(8px);
  }

  &__demo-title {
    display: block;
    font-size: 13px;
    margin-bottom: 10px;
    color: rgba(255, 255, 255, 0.92);
  }

  &__demo-btns {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    button {
      border: 1px solid rgba(255, 255, 255, 0.45);
      background: rgba(255, 255, 255, 0.14);
      color: #fff;
      padding: 6px 14px;
      border-radius: 8px;
      cursor: pointer;
      font-size: 13px;
      transition: all 0.15s;
      &:hover {
        background: #fff;
        color: #e43b52;
      }
    }
  }

  &__card {
    width: 400px;
    background: #ffffff;
    border-radius: 16px;
    padding: 24px 28px 28px;
    box-shadow: 0 20px 50px rgba(0, 0, 0, 0.22);
  }

  &__form {
    margin-top: 18px;
  }
}
</style>
