<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MessagePlugin } from 'tdesign-vue-next'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const form = reactive({ username: '', password: '' })

function fillDemo(username: string) {
  form.username = username
  form.password = '123456'
}

async function handleLogin() {
  if (!form.username || !form.password) {
    MessagePlugin.warning('请输入商家账号与密码')
    return
  }
  loading.value = true
  try {
    await authStore.login('seller', {
      username: form.username,
      password: form.password,
      expectedRole: 'SELLER'
    })
    MessagePlugin.success('欢迎回到 MiniShop 商家中心')
    router.replace(String(route.query.redirect || '/seller/dashboard'))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="seller-login">
    <div class="seller-login__box">
      <div class="seller-login__left">
        <span class="badge">SELLER WORKSPACE</span>
        <h1>MiniShop 商家管理中心</h1>
        <p>一站式管理商品多规格库存、订单极速发货、售后审核与促销活动。</p>
        <div class="demo-box">
          <span>演示商家账号（统一密码 123456）：</span>
          <div class="demo-btns">
            <button type="button" @click="fillDemo('seller1')">智选数码掌柜 (seller1)</button>
            <button type="button" @click="fillDemo('seller2')">栖居生活馆长 (seller2)</button>
          </div>
        </div>
        <div class="left-links">
          <router-link to="/">← 返回买家商城</router-link>
          <router-link to="/admin/login">平台管理端 →</router-link>
        </div>
      </div>

      <div class="seller-login__right">
        <h2>商家账号登录</h2>
        <t-form label-align="top" @submit="handleLogin">
          <t-form-item label="商家用户名">
            <t-input v-model="form.username" size="large" placeholder="请输入商家账号（如 seller1）" />
          </t-form-item>
          <t-form-item label="登录密码">
            <t-input v-model="form.password" type="password" size="large" placeholder="请输入密码（如 123456）" />
          </t-form-item>
          <t-button theme="primary" size="large" block :loading="loading" @click="handleLogin">
            进入商家工作台
          </t-button>
        </t-form>
      </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.seller-login {
  min-height: 100vh;
  background: linear-gradient(135deg, #0f172a, #134e4a);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;

  &__box {
    width: 920px;
    max-width: 100%;
    background: #fff;
    border-radius: 18px;
    overflow: hidden;
    display: grid;
    grid-template-columns: 1.15fr 1fr;
    box-shadow: 0 24px 60px rgba(0, 0, 0, 0.35);
  }

  &__left {
    background: linear-gradient(160deg, #0f766e, #115e59);
    color: #fff;
    padding: 44px 36px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    .badge {
      display: inline-block;
      width: fit-content;
      padding: 4px 12px;
      border-radius: 99px;
      background: rgba(255, 255, 255, 0.16);
      font-size: 12px;
      letter-spacing: 1px;
    }
    h1 {
      font-size: 30px;
      margin: 14px 0 10px;
    }
    p {
      opacity: 0.9;
      line-height: 1.6;
      font-size: 14px;
    }
  }

  &__right {
    padding: 44px 38px;
    h2 {
      font-size: 22px;
      margin-bottom: 24px;
    }
  }
}

.demo-box {
  margin-top: 24px;
  padding: 14px;
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.18);
  span {
    display: block;
    font-size: 12px;
    margin-bottom: 10px;
  }
}

.demo-btns {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  button {
    border: 1px solid rgba(255, 255, 255, 0.45);
    background: rgba(255, 255, 255, 0.12);
    color: #fff;
    padding: 6px 12px;
    border-radius: 6px;
    cursor: pointer;
    font-size: 12px;
    &:hover {
      background: #fff;
      color: #0f766e;
    }
  }
}

.left-links {
  margin-top: 28px;
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  opacity: 0.85;
}
</style>
