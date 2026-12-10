<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { marketingApi } from '@/api/marketing'
import { formatMoney } from '@/utils/format'

const router = useRouter()
const loading = ref(true)
const activities = ref<any[]>([])
const activeId = ref<number | null>(null)

const currentActivity = computed(() =>
  activities.value.find(a => a.id === activeId.value) || activities.value[0] || null
)

function parseTime(str?: string): number {
  if (!str) return 0
  return new Date(String(str).replace(' ', 'T')).getTime()
}

function getActivityState(act: any): 'upcoming' | 'ongoing' | 'ended' {
  if (!act) return 'ended'
  const now = Date.now()
  const start = parseTime(act.startTime)
  const end = parseTime(act.endTime)
  if (start && now < start) return 'upcoming'
  if (end && now > end) return 'ended'
  return 'ongoing'
}

const currentState = computed(() => getActivityState(currentActivity.value))

onMounted(async () => {
  loading.value = true
  try {
    activities.value = (await marketingApi.listSeckill()) || []
    if (activities.value.length) {
      activeId.value = activities.value[0].id
    }
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="pc-container seckill-page">
    <section class="seckill-hero">
      <div>
        <span class="seckill-hero__kicker">LIMITED TIME FLASH SALE</span>
        <h1>MiniShop 每日限时秒杀</h1>
        <p>官方补贴直降，抢完恢复原价，立即锁定爆款神价</p>
      </div>
      <div class="seckill-tabs">
        <button
          v-for="act in activities"
          :key="act.id"
          type="button"
          :class="['seckill-tab', { 'is-active': currentActivity?.id === act.id }]"
          @click="activeId = act.id"
        >
          <strong>{{ act.timeSlot }}</strong>
          <span>{{ act.title }}</span>
        </button>
      </div>
    </section>

    <t-loading :loading="loading">
      <div v-if="currentActivity?.goodsList?.length" class="seckill-grid">
        <div v-for="item in currentActivity.goodsList" :key="item.id" class="seckill-item">
          <img :src="item.goodsImage" :alt="item.goodsName" />
          <div class="seckill-item__body">
            <h3 class="ellipsis-2">{{ item.goodsName }}</h3>
            <p class="seckill-item__spec">{{ item.specText }} · {{ item.shopName }}</p>
            <div class="seckill-item__price">
              <span class="price-text">{{ formatMoney(item.seckillPrice) }}</span>
              <span class="line-price">{{ formatMoney(item.originalPrice) }}</span>
            </div>
            <div class="seckill-item__prog">
              <span>已抢 {{ item.soldCount }}/{{ item.seckillStock }}</span>
              <t-progress
                :percentage="Math.min(100, Math.round((item.soldCount / Math.max(1, item.seckillStock)) * 100))"
                color="#f42424"
                :label="false"
              />
            </div>
            <t-button
              theme="primary"
              block
              :disabled="currentState !== 'ongoing' || item.soldCount >= item.seckillStock"
              @click="router.push(`/goods/${item.goodsId}?seckillId=${item.id}&skuId=${item.skuId}`)"
            >
              {{
                currentState === 'upcoming'
                  ? '即将开抢'
                  : currentState === 'ended'
                    ? '活动已结束'
                    : item.soldCount >= item.seckillStock
                      ? '已抢光'
                      : '立即抢购'
              }}
            </t-button>
          </div>
        </div>
      </div>
      <div v-else-if="!loading" class="seckill-empty">
        <p>当前暂无进行中或即将开始的秒杀场次，敬请期待下一场限时好价~</p>
        <t-button theme="primary" @click="router.push('/goods')">逛逛热销商品</t-button>
      </div>
    </t-loading>
  </div>
</template>

<style lang="scss" scoped>
.seckill-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.seckill-hero {
  background: linear-gradient(135deg, #991b1b, #f42424);
  color: #fff;
  border-radius: 14px;
  padding: 28px 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;

  &__kicker {
    font-size: 12px;
    letter-spacing: 2px;
    opacity: 0.8;
  }
  h1 {
    font-size: 30px;
    margin: 6px 0;
  }
  p {
    opacity: 0.9;
    font-size: 14px;
  }
}

.seckill-tabs {
  display: flex;
  gap: 12px;
}

.seckill-tab {
  padding: 12px 20px;
  border-radius: 10px;
  border: 1px solid rgba(255, 255, 255, 0.35);
  background: rgba(255, 255, 255, 0.12);
  color: #fff;
  cursor: pointer;
  text-align: left;
  strong {
    display: block;
    font-size: 18px;
  }
  span {
    font-size: 12px;
    opacity: 0.9;
  }
  &.is-active {
    background: #fff;
    color: #dc2626;
  }
}

.seckill-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.seckill-item {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid #f0f2f5;
  img {
    width: 100%;
    height: 210px;
    object-fit: cover;
  }
  &__body {
    padding: 16px;
    h3 {
      font-size: 15px;
      height: 42px;
      line-height: 1.4;
    }
  }
  &__spec {
    font-size: 12px;
    color: #8f959e;
    margin: 6px 0 10px;
  }
  &__price {
    display: flex;
    align-items: baseline;
    gap: 8px;
    .price-text {
      font-size: 22px;
    }
  }
  &__prog {
    margin: 10px 0 14px;
    span {
      display: block;
      font-size: 12px;
      color: #646a73;
      margin-bottom: 4px;
    }
  }
}

.seckill-empty {
  background: #ffffff;
  border-radius: 12px;
  padding: 64px 20px;
  text-align: center;
  color: #8f959e;
  p {
    margin-bottom: 16px;
  }
}
</style>
