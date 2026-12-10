<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { MessagePlugin } from 'tdesign-vue-next'
import { shopApi } from '@/api/catalog'
import ImageUploader from '@/components/ImageUploader.vue'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
const loading = ref(false)
const form = reactive({
  shopName: '',
  logo: '/images/shops/digital-shop.jpg',
  description: '',
  contactPhone: '',
  province: '',
  city: '',
  address: ''
})

async function loadShop() {
  loading.value = true
  try {
    const shop = await shopApi.myShop()
    Object.assign(form, shop)
  } finally {
    loading.value = false
  }
}

async function saveShop() {
  const updated = await shopApi.updateMyShop({ ...form })
  authStore.setSession('seller', authStore.sessions.seller.token, authStore.sessions.seller.user, updated)
  MessagePlugin.success('店铺信息已更新')
}

onMounted(loadShop)
</script>

<template>
  <div class="console-page">
    <t-loading :loading="loading">
      <div class="console-card" style="max-width: 680px">
        <h3 style="margin-bottom: 20px">店铺基础信息设置</h3>
        <t-form label-width="100px">
          <t-form-item label="店铺 Logo">
            <ImageUploader
              v-model="form.logo"
              biz-type="shop"
              placeholder="上传店铺Logo"
              hint="支持 JPG / PNG / WEBP / GIF，建议 1:1 正方形图片，不超过 5MB"
            />
          </t-form-item>
          <t-form-item label="店铺名称"><t-input v-model="form.shopName" /></t-form-item>
          <t-form-item label="店铺简介"><t-textarea v-model="form.description" :autosize="{ minRows: 3 }" /></t-form-item>
          <t-form-item label="客服电话"><t-input v-model="form.contactPhone" /></t-form-item>
          <t-form-item label="所在地区">
            <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 10px; width: 100%">
              <t-input v-model="form.province" placeholder="省" />
              <t-input v-model="form.city" placeholder="市" />
            </div>
          </t-form-item>
          <t-form-item label="发货地址"><t-input v-model="form.address" /></t-form-item>
          <t-form-item>
            <t-button theme="primary" @click="saveShop">保存店铺设置</t-button>
          </t-form-item>
        </t-form>
      </div>
    </t-loading>
  </div>
</template>
