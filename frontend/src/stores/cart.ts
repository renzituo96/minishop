import { defineStore } from 'pinia'
import { ref } from 'vue'
import { cartApi } from '@/api/trade'
import { useAuthStore } from './auth'

export const useCartStore = defineStore('cart', () => {
  const cart = ref<any>({
    shopGroups: [],
    totalCount: 0,
    checkedCount: 0,
    checkedAmount: 0
  })
  const loading = ref(false)

  async function fetchCart() {
    const authStore = useAuthStore()
    if (!authStore.isLoggedIn('buyer')) {
      cart.value = { shopGroups: [], totalCount: 0, checkedCount: 0, checkedAmount: 0 }
      return
    }
    loading.value = true
    try {
      cart.value = await cartApi.get()
    } finally {
      loading.value = false
    }
  }

  async function addToCart(goodsId: number, skuId: number, quantity = 1) {
    await cartApi.add({ goodsId, skuId, quantity })
    await fetchCart()
  }

  return {
    cart,
    loading,
    fetchCart,
    addToCart
  }
})
