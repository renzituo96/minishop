<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { brandApi, categoryApi, goodsApi } from '@/api/catalog'
import { formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const categories = ref<any[]>([])
const brands = ref<any[]>([])
const list = ref<any[]>([])
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 12,
  keyword: '',
  categoryId: undefined as number | undefined,
  brandId: undefined as number | undefined,
  minPrice: undefined as number | undefined,
  maxPrice: undefined as number | undefined,
  sort: 'default'
})

function syncFromRoute() {
  query.keyword = route.query.keyword ? String(route.query.keyword) : ''
  query.categoryId = route.query.categoryId ? Number(route.query.categoryId) : undefined
  query.brandId = route.query.brandId ? Number(route.query.brandId) : undefined
  query.sort = route.query.sort ? String(route.query.sort) : 'default'
  query.pageNum = 1
}

async function loadGoods() {
  loading.value = true
  try {
    const res = await goodsApi.pagePublic({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword || undefined,
      categoryId: query.categoryId,
      brandId: query.brandId,
      minPrice: query.minPrice,
      maxPrice: query.maxPrice,
      sort: query.sort
    })
    list.value = res?.records || []
    total.value = res?.total || 0
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  query.keyword = ''
  query.categoryId = undefined
  query.brandId = undefined
  query.minPrice = undefined
  query.maxPrice = undefined
  query.sort = 'default'
  query.pageNum = 1
  router.replace('/goods')
  loadGoods()
}

watch(() => route.query, () => {
  syncFromRoute()
  loadGoods()
})

onMounted(async () => {
  syncFromRoute()
  const [catRes, brandRes] = await Promise.all([categoryApi.list(), brandApi.list()])
  categories.value = catRes || []
  brands.value = brandRes || []
  await loadGoods()
})
</script>

<template>
  <div class="pc-container goods-list-page">
    <!-- 筛选面板 -->
    <section class="filter-panel">
      <div class="filter-row">
        <span class="filter-row__label">商品分类：</span>
        <div class="filter-row__items">
          <button
            type="button"
            :class="['filter-chip', { 'is-active': !query.categoryId }]"
            @click="query.categoryId = undefined; query.pageNum = 1; loadGoods()"
          >
            全部
          </button>
          <button
            v-for="c in categories"
            :key="c.id"
            type="button"
            :class="['filter-chip', { 'is-active': query.categoryId === c.id }]"
            @click="query.categoryId = c.id; query.pageNum = 1; loadGoods()"
          >
            {{ c.name }}
          </button>
        </div>
      </div>

      <div class="filter-row">
        <span class="filter-row__label">优选品牌：</span>
        <div class="filter-row__items">
          <button
            type="button"
            :class="['filter-chip', { 'is-active': !query.brandId }]"
            @click="query.brandId = undefined; query.pageNum = 1; loadGoods()"
          >
            全部品牌
          </button>
          <button
            v-for="b in brands"
            :key="b.id"
            type="button"
            :class="['filter-chip', { 'is-active': query.brandId === b.id }]"
            @click="query.brandId = b.id; query.pageNum = 1; loadGoods()"
          >
            {{ b.name }}
          </button>
        </div>
      </div>

      <div class="sort-bar">
        <div class="sort-bar__tabs">
          <button
            v-for="opt in [
              { key: 'default', label: '综合排序' },
              { key: 'sales_desc', label: '销量优先' },
              { key: 'price_asc', label: '价格从低到高' },
              { key: 'price_desc', label: '价格从高到低' },
              { key: 'newest', label: '最新上架' }
            ]"
            :key="opt.key"
            type="button"
            :class="['sort-btn', { 'is-active': query.sort === opt.key }]"
            @click="query.sort = opt.key; query.pageNum = 1; loadGoods()"
          >
            {{ opt.label }}
          </button>
        </div>

        <div class="sort-bar__right">
          <t-input-number v-model="query.minPrice" theme="normal" placeholder="最低价" style="width: 100px" />
          <span>-</span>
          <t-input-number v-model="query.maxPrice" theme="normal" placeholder="最高价" style="width: 100px" />
          <t-button size="small" theme="primary" @click="query.pageNum = 1; loadGoods()">筛选</t-button>
          <t-button size="small" variant="outline" @click="resetFilters">重置</t-button>
          <span class="sort-bar__total">共 <b>{{ total }}</b> 件商品</span>
        </div>
      </div>
    </section>

    <!-- 商品网格 -->
    <t-loading :loading="loading">
      <div v-if="list.length" class="goods-grid">
        <div v-for="item in list" :key="item.id" class="goods-card" @click="router.push(`/goods/${item.id}`)">
          <img :src="item.mainImage" :alt="item.name" class="goods-card__img" />
          <div class="goods-card__body">
            <h4 class="ellipsis-2">{{ item.name }}</h4>
            <p class="ellipsis-1">{{ item.subtitle }}</p>
            <div class="goods-card__price-row">
              <span class="price-text">{{ formatMoney(item.price) }}</span>
              <span class="goods-card__sales">已售 {{ item.salesCount }}</span>
            </div>
            <div class="goods-card__meta">
              <span class="ellipsis-1">{{ item.shopName }}</span>
              <t-tag size="small" variant="light">{{ item.categoryName }}</t-tag>
            </div>
          </div>
        </div>
      </div>
      <div v-else class="empty-box">
        <p>没有找到符合条件的商品，试试切换分类或重置筛选条件吧</p>
        <t-button theme="primary" @click="resetFilters">查看全部商品</t-button>
      </div>
    </t-loading>

    <div v-if="total > query.pageSize" class="pagination-wrap">
      <t-pagination
        v-model="query.pageNum"
        :page-size="query.pageSize"
        :total="total"
        :show-page-size="false"
        @current-change="loadGoods"
      />
    </div>
  </div>
</template>

<style lang="scss" scoped>
.goods-list-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.filter-panel {
  background: #ffffff;
  border-radius: 12px;
  padding: 18px 20px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);
}

.filter-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  font-size: 13px;

  &__label {
    color: #8f959e;
    width: 72px;
    padding-top: 5px;
    flex-shrink: 0;
  }

  &__items {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
}

.filter-chip {
  padding: 5px 12px;
  border-radius: 6px;
  border: 1px solid #e5e7eb;
  background: #fff;
  color: #374151;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.15s;
  &:hover,
  &.is-active {
    border-color: var(--shop-primary);
    background: #fff1f1;
    color: var(--shop-primary);
    font-weight: 600;
  }
}

.sort-bar {
  padding-top: 12px;
  border-top: 1px solid #f0f2f5;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;

  &__tabs {
    display: flex;
    gap: 8px;
  }

  &__right {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
  }

  &__total {
    color: #646a73;
    margin-left: 8px;
    b {
      color: var(--shop-primary);
    }
  }
}

.sort-btn {
  padding: 6px 14px;
  border: 1px solid #e5e7eb;
  background: #f8fafc;
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
  &.is-active {
    background: var(--shop-primary);
    border-color: var(--shop-primary);
    color: #fff;
    font-weight: 600;
  }
}

.goods-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.goods-card {
  background: #ffffff;
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid #f0f2f5;
  cursor: pointer;
  transition: transform 0.18s, box-shadow 0.18s;
  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 12px 24px rgba(15, 23, 42, 0.08);
  }
  &__img {
    width: 100%;
    height: 224px;
    background: #f8fafc;
    object-fit: cover;
  }
  &__body {
    padding: 14px;
    h4 {
      font-size: 14px;
      height: 40px;
      line-height: 1.45;
    }
    p {
      font-size: 12px;
      color: #8f959e;
      margin-top: 4px;
    }
  }
  &__price-row {
    margin-top: 12px;
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    .price-text {
      font-size: 20px;
    }
  }
  &__sales {
    font-size: 12px;
    color: #8f959e;
  }
  &__meta {
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid #f5f7fa;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    font-size: 12px;
    color: #646a73;
  }
}

.empty-box {
  background: #fff;
  border-radius: 12px;
  padding: 64px 20px;
  text-align: center;
  color: #8f959e;
  p {
    margin-bottom: 16px;
  }
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  padding-top: 8px;
}
</style>
