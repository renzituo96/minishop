<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { brandApi, categoryApi, goodsApi } from '@/api/catalog'
import ImageUploader from '@/components/ImageUploader.vue'
import { AUDIT_STATUS_MAP, formatMoney } from '@/utils/format'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const categories = ref<any[]>([])
const brands = ref<any[]>([])
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', marketEnable: undefined as number | undefined })

const columns = [
  { colKey: 'name', title: '商品信息', minWidth: 260 },
  { colKey: 'price', title: '售价', width: 110 },
  { colKey: 'stock', title: '库存', width: 80 },
  { colKey: 'salesCount', title: '销量', width: 80 },
  { colKey: 'auditStatus', title: '平台审核', width: 100 },
  { colKey: 'marketEnable', title: '状态', width: 90 },
  { colKey: 'op', title: '操作', width: 210 }
]

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({
  name: '',
  subtitle: '',
  categoryId: undefined as number | undefined,
  brandId: undefined as number | undefined,
  mainImage: '',
  extraGalleryImages: [] as string[],
  price: 999,
  originalPrice: 1299,
  stock: 50,
  detailHtml: '<p>精选高品质商品，官方正品保障。</p>',
  skus: [{ specText: '标准版 / 默认配色', image: '', price: 999, originalPrice: 1299, stock: 50 }] as any[]
})

async function loadData() {
  loading.value = true
  try {
    const res = await goodsApi.pageSeller(query)
    list.value = res?.records || []
    total.value = res?.total || 0
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    name: '',
    subtitle: '',
    categoryId: categories.value[0]?.id,
    brandId: brands.value[0]?.id,
    mainImage: '',
    extraGalleryImages: [],
    price: 999,
    originalPrice: 1199,
    stock: 50,
    detailHtml: '<p>全新上架品质商品，支持7天无理由退换。</p>',
    skus: [{ specText: '默认标准版', image: '', price: 999, originalPrice: 1199, stock: 50 }]
  })
  dialogVisible.value = true
}

function openEdit(row: any) {
  editingId.value = row.id
  const mainImg = row.mainImage || ''
  const rawGallery: string[] = Array.isArray(row.galleryImages) ? row.galleryImages : []
  const extraGallery = rawGallery.filter((img: string) => Boolean(img) && img !== mainImg)
  Object.assign(form, {
    name: row.name,
    subtitle: row.subtitle,
    categoryId: row.categoryId,
    brandId: row.brandId,
    mainImage: mainImg,
    extraGalleryImages: extraGallery,
    price: Number(row.price),
    originalPrice: Number(row.originalPrice || row.price),
    stock: row.stock,
    detailHtml: row.detailHtml || '',
    skus: (row.skus || []).map((s: any) => ({
      id: s.id,
      skuCode: s.skuCode,
      specText: s.specText,
      specJson: s.specJson,
      image: s.image || '',
      price: Number(s.price),
      originalPrice: Number(s.originalPrice || s.price),
      stock: s.stock
    }))
  })
  dialogVisible.value = true
}

function addSkuRow() {
  form.skus.push({
    specText: '升级版规格',
    image: '',
    price: form.price,
    originalPrice: form.originalPrice,
    stock: 30
  })
}

async function saveGoods() {
  if (!form.name.trim() || !form.categoryId) {
    MessagePlugin.warning('请填写商品名称并选择分类')
    return
  }
  if (!form.mainImage) {
    MessagePlugin.warning('请先上传商品主图')
    return
  }
  const galleryImages = [
    form.mainImage,
    ...form.extraGalleryImages.filter(img => Boolean(img) && img !== form.mainImage)
  ]
  const payload = {
    name: form.name,
    subtitle: form.subtitle,
    categoryId: form.categoryId,
    brandId: form.brandId,
    mainImage: form.mainImage,
    galleryImages,
    price: form.price,
    originalPrice: form.originalPrice,
    stock: form.stock,
    detailHtml: form.detailHtml,
    skus: form.skus.map((s: any) => ({
      ...s,
      image: s.image || form.mainImage
    }))
  }
  if (editingId.value) {
    await goodsApi.update(editingId.value, payload)
    MessagePlugin.success('商品更新成功')
  } else {
    await goodsApi.create(payload)
    MessagePlugin.success('商品发布成功')
  }
  dialogVisible.value = false
  await loadData()
}

async function toggleMarket(row: any) {
  const next = row.marketEnable === 1 ? 0 : 1
  await goodsApi.toggleMarket(row.id, next)
  MessagePlugin.success(next === 1 ? '已上架' : '已下架')
  await loadData()
}

async function removeGoods(id: number) {
  await goodsApi.delete(id)
  MessagePlugin.success('商品已删除')
  await loadData()
}

onMounted(async () => {
  const [catRes, brandRes] = await Promise.all([categoryApi.list(), brandApi.list()])
  categories.value = catRes || []
  brands.value = brandRes || []
  await loadData()
})
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <div class="console-toolbar">
        <div class="console-toolbar__left">
          <t-input v-model="query.keyword" placeholder="搜索商品名称" clearable style="width: 220px" @enter="loadData" />
          <t-select v-model="query.marketEnable" placeholder="上下架状态" clearable style="width: 140px" @change="loadData">
            <t-option :value="1" label="出售中" />
            <t-option :value="0" label="已下架" />
          </t-select>
          <t-button theme="primary" @click="query.pageNum = 1; loadData()">查询</t-button>
        </div>
        <div class="console-toolbar__right">
          <t-button theme="primary" @click="openCreate">
            <template #icon><t-icon name="add" /></template>
            发布新商品
          </t-button>
        </div>
      </div>

      <t-table :data="list" :columns="columns" :loading="loading" row-key="id" bordered>
        <template #name="{ row }">
          <div style="display: flex; align-items: center; gap: 10px">
            <img :src="row.mainImage" style="width: 48px; height: 48px; border-radius: 6px; object-fit: cover" />
            <div>
              <strong>{{ row.name }}</strong>
              <div style="font-size: 12px; color: #8f959e">{{ row.categoryName }} · {{ row.skus?.length || 0 }} 个规格</div>
            </div>
          </div>
        </template>
        <template #price="{ row }"><span class="price-text">{{ formatMoney(row.price) }}</span></template>
        <template #auditStatus="{ row }">
          <t-tag :theme="AUDIT_STATUS_MAP[row.auditStatus]?.theme || 'default'" variant="light" size="small">
            {{ AUDIT_STATUS_MAP[row.auditStatus]?.label || row.auditStatus }}
          </t-tag>
        </template>
        <template #marketEnable="{ row }">
          <t-tag :theme="row.marketEnable === 1 ? 'success' : 'default'" size="small">
            {{ row.marketEnable === 1 ? '出售中' : '已下架' }}
          </t-tag>
        </template>
        <template #op="{ row }">
          <t-space size="small">
            <t-button size="small" variant="text" theme="primary" @click="openEdit(row)">编辑</t-button>
            <t-button size="small" variant="text" @click="toggleMarket(row)">
              {{ row.marketEnable === 1 ? '下架' : '上架' }}
            </t-button>
            <t-popconfirm content="确定删除该商品？" @confirm="removeGoods(row.id)">
              <t-button size="small" variant="text" theme="danger">删除</t-button>
            </t-popconfirm>
          </t-space>
        </template>
      </t-table>

      <div style="margin-top: 16px; display: flex; justify-content: flex-end">
        <t-pagination v-model="query.pageNum" :page-size="query.pageSize" :total="total" @current-change="loadData" />
      </div>
    </div>

    <t-dialog v-model:visible="dialogVisible" :header="editingId ? '编辑商品与 SKU' : '发布新商品'" width="780px" :on-confirm="saveGoods">
      <t-form label-width="96px">
        <t-form-item label="商品名称" required-mark><t-input v-model="form.name" placeholder="请输入商品标题" /></t-form-item>
        <t-form-item label="卖点副标题"><t-input v-model="form.subtitle" placeholder="简述核心配置与卖点" /></t-form-item>
        <t-form-item label="分类与品牌" required-mark>
          <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 12px; width: 100%">
            <t-select v-model="form.categoryId" placeholder="选择分类">
              <t-option v-for="c in categories" :key="c.id" :value="c.id" :label="c.name" />
            </t-select>
            <t-select v-model="form.brandId" placeholder="选择品牌" clearable>
              <t-option v-for="b in brands" :key="b.id" :value="b.id" :label="b.name" />
            </t-select>
          </div>
        </t-form-item>
        <t-form-item label="商品主图" required-mark>
          <ImageUploader
            v-model="form.mainImage"
            biz-type="goods"
            placeholder="上传主图"
            hint="请上传 1:1 真实商品图（JPG / PNG / WEBP / GIF，不超过 5MB），将作为商城封面与首图展示"
          />
        </t-form-item>
        <t-form-item label="更多展示图">
          <ImageUploader
            v-model="form.extraGalleryImages"
            biz-type="goods"
            multiple
            :max-count="5"
            placeholder="添加图集"
            hint="选填，最多额外上传 5 张多角度实拍图，在商品详情页相册中展示"
          />
        </t-form-item>
        <t-form-item label="多规格 SKU">
          <div style="width: 100%; display: flex; flex-direction: column; gap: 10px">
            <div style="display: grid; grid-template-columns: 52px 1.8fr 1fr 1fr auto; gap: 8px; font-size: 12px; color: #8f959e; padding: 0 2px">
              <span>规格图</span>
              <span>规格文案</span>
              <span>售价 (元)</span>
              <span>库存</span>
              <span />
            </div>
            <div
              v-for="(sku, idx) in form.skus"
              :key="idx"
              style="display: grid; grid-template-columns: 52px 1.8fr 1fr 1fr auto; gap: 8px; align-items: center"
            >
              <ImageUploader v-model="sku.image" biz-type="goods" variant="compact" placeholder="规格图" />
              <t-input v-model="sku.specText" placeholder="规格文案（如 黑色/256G）" />
              <t-input-number v-model="sku.price" theme="normal" placeholder="售价" />
              <t-input-number v-model="sku.stock" theme="normal" placeholder="库存" />
              <t-button v-if="form.skus.length > 1" theme="danger" variant="text" @click="form.skus.splice(idx, 1)">删</t-button>
            </div>
            <div style="display: flex; align-items: center; justify-content: space-between; gap: 12px">
              <t-button size="small" variant="dashed" @click="addSkuRow">+ 添加一条规格</t-button>
              <span style="font-size: 12px; color: #8f959e">未单独上传规格图时，默认沿用商品主图</span>
            </div>
          </div>
        </t-form-item>
        <t-form-item label="详情介绍">
          <t-textarea v-model="form.detailHtml" :autosize="{ minRows: 3 }" />
        </t-form-item>
      </t-form>
    </t-dialog>
  </div>
</template>
