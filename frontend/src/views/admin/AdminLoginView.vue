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

function fillDemo() {
  form.username = 'admin'
  form.password = '123456'
}

async function handleLogin() {
  if (!form.username || !form.password) {
    MessagePlugin.warning('请输入管理员账号与密码')
    return
  }
  loading.value = true
  try {
    await authStore.login('admin', {
      username: form.username,
      password: form.password,
      expectedRole: 'ADMIN'
    })
    MessagePlugin.success('登录成功，欢迎进入 MiniShop 平台管理端')
    router.replace(String(route.query.redirect || '/admin/dashboard'))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="admin-login">
    <div class="admin-login__box">
      <div class="admin-login__left">
        <span class="kicker">PLATFORM ADMIN · SECURE ACCESS</span>
        <h1>MiniShop 平台管理端</h1>
        <p>全局统筹平台商品审核、分类品牌治理、店铺入驻审核、交易监管、首页轮播装修与会员体系。</p>
        <div class="demo-tip">
          <span>超级管理员演示账号：admin / 123456</span>
          <button type="button" @click="fillDemo">一键填入管理员账号</button>
        </div>
        <div class="links">
          <router-link to="/">← 返回买家商城</router-link>
          <router-link to="/seller/login">商家中心登录 →</router-link>
        </div>
      </div>

      <div class="admin-login__right">
        <h2>管理员身份验证</h2>
        <t-form label-align="top" @submit="handleLogin">
          <t-form-item label="管理员账号">
            <t-input v-model="form.username" size="large" placeholder="请输入账号（admin）" />
          </t-form-item>
          <t-form-item label="密码">
            <t-input v-model="form.password" type="password" size="large" placeholder="请输入密码（123456）" />
          </t-form-item>
          <t-button theme="primary" size="large" block :loading="loading" @click="handleLogin">
            安全登录后台
          </t-button>
        </t-form>
      </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.admin-login {
  min-height: 100vh;
  background: linear-gradient(135deg, #0b132b, #1e3a8a);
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
    background: linear-gradient(160deg, #0052d9, #1e40af);
    color: #fff;
    padding: 44px 36px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    .kicker {
      display: inline-block;
      width: fit-content;
      padding: 4px 12px;
      border-radius: 99px;
      background: rgba(255, 255, 255, 0.16);
      font-size: 11px;
      letter-spacing: 1px;
    }
    h1 {
      font-size: 30px;
      margin: 14px 0 10px;
    }
    p {
      opacity: 0.9;
      line-height: 1.65;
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

.demo-tip {
  margin-top: 24px;
  padding: 14px 16px;
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.18);
  display: flex;
  flex-direction: column;
  gap: 10px;
  span {
    font-size: 13px;
  }
  button {
    width: fit-content;
    border: 1px solid rgba(255, 255, 255, 0.5);
    background: rgba(255, 255, 255, 0.15);
    color: #fff;
    padding: 6px 14px;
    border-radius: 6px;
    cursor: pointer;
    font-size: 13px;
    &:hover {
      background: #fff;
      color: #0052d9;
    }
  }
}

.links {
  margin-top: 28px;
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  opacity: 0.85;
}
</style>
