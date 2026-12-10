<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AiAssistantWidget from '@/components/AiAssistantWidget.vue'

const route = useRoute()
const isPcPortal = computed(() => !route.path.startsWith('/admin') && !route.path.startsWith('/seller'))
</script>

<template>
  <div :class="['mini-shop-root', { 'pc-theme': isPcPortal }]">
    <router-view />
    <AiAssistantWidget />
  </div>
</template>

<style scoped>
.mini-shop-root {
  min-height: 100vh;
}
</style>
