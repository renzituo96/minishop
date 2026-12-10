<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { marketingApi } from '@/api/marketing'
import ImageUploader from '@/components/ImageUploader.vue'
import { formatMoney } from '@/utils/format'

const activeTab = ref('banners')
const banners = ref<any[]>([])
const coupons = ref<any[]>([])
const seckills = ref<any[]>([])

const bannerDialog = ref(false)
const bannerForm = reactive({
  title: '',
  subtitle: '',
  imageUrl: '',
  linkUrl: '/goods',
  position: 'HERO_BANNER',
  sortOrder: 1,
  status: 1
})

const couponDialog = ref(false)
const couponForm = reactive({ title: '', discountAmount: 100, minSpend: 999, totalCount: 300 })

const seckillDialog = ref(false)
const seckillForm = reactive({ title: '', timeSlot: '16:00 场', status: 1 })

const bannerColumns = [
  { colKey: 'imageUrl', title: '预览', width: 160 },
  { colKey: 'title', title: '标题' },
  { colKey: 'linkUrl', title: '跳转路径', width: 160 },
  { colKey: 'position', title: '展位', width: 130 },
  { colKey: 'sortOrder', title: '排序', width: 80 },
  { colKey: 'op', title: '操作', width: 90 }
]

const couponColumns = [
  { colKey: 'title', title: '券名称' },
  { colKey: 'shopName', title: '适用范围', width: 180 },
  { colKey: 'discountAmount', title: '面额', width: 100 },
  { colKey: 'minSpend', title: '门槛', width: 110 },
  { colKey: 'receivedCount', title: '领取进度', width: 120 },
  { colKey: 'op', title: '操作', width: 90 }
]

const seckillColumns = [
  { colKey: 'title', title: '活动标题' },
  { colKey: 'timeSlot', title: '时间场次', width: 120 },
  { colKey: 'timeRange', title: '有效时间窗', width: 320 },
  { colKey: 'activityState', title: '状态', width: 100 },
  { colKey: 'goodsList', title: '参与商品数', width: 110 }
]

function getSeckillState(row: any): { label: string; theme: 'success' | 'warning' | 'default' } {
  const now = Date.now()
  const start = row.startTime ? new Date(String(row.startTime).replace(' ', 'T')).getTime() : 0
  const end = row.endTime ? new Date(String(row.endTime).replace(' ', 'T')).getTime() : 0
  if (start && now < start) return { label: '未开始', theme: 'warning' }
  if (end && now > end) return { label: '已结束', theme: 'default' }
  return { label: '进行中', theme: 'success' }
}

async function loadAll() {
  const [bRes, cRes, sRes] = await Promise.all([
    marketingApi.listAdminBanners(),
    marketingApi.listManageCoupons(),
    marketingApi.listAdminSeckill()
  ])
  banners.value = bRes || []
  coupons.value = cRes || []
  seckills.value = sRes || []
}

function openCreateBanner() {
  Object.assign(bannerForm, {
    title: '',
    subtitle: '',
    imageUrl: '',
    linkUrl: '/goods',
    position: 'HERO_BANNER',
    sortOrder: banners.value.length + 1,
    status: 1
  })
  bannerDialog.value = true
}

async function createBanner() {
  if (!bannerForm.title.trim()) {
    MessagePlugin.warning('请填写轮播主标题')
    return
  }
  if (!bannerForm.imageUrl) {
    MessagePlugin.warning('请上传轮播图片')
    return
  }
  await marketingApi.createBanner({ ...bannerForm })
  bannerDialog.value = false
  MessagePlugin.success('首页轮播配置已新增')
  await loadAll()
}

async function deleteBanner(id: number) {
  await marketingApi.deleteBanner(id)
  MessagePlugin.success('已删除配置')
  await loadAll()
}

async function createCoupon() {
  await marketingApi.createCoupon({ ...couponForm })
  couponDialog.value = false
  MessagePlugin.success('平台通用优惠券已发布')
  await loadAll()
}

async function deleteCoupon(id: number) {
  await marketingApi.deleteCoupon(id)
  MessagePlugin.success('优惠券已删除')
  await loadAll()
}

async function createSeckill() {
  await marketingApi.createSeckillActivity({ ...seckillForm })
  seckillDialog.value = false
  MessagePlugin.success('秒杀场次已创建')
  await loadAll()
}

onMounted(loadAll)
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <t-tabs v-model="activeTab">
        <t-tab-panel value="banners" label="首页轮播装修">
          <div class="console-toolbar" style="margin-top: 16px">
            <span>控制 PC 买家商城首页主轮播与推荐位</span>
            <t-button theme="primary" @click="openCreateBanner">新增轮播图</t-button>
          </div>
          <t-table :data="banners" :columns="bannerColumns" row-key="id" bordered>
            <template #imageUrl="{ row }">
              <img :src="row.imageUrl" style="width: 130px; height: 48px; object-fit: cover; border-radius: 6px" />
            </template>
            <template #op="{ row }">
              <t-button size="small" variant="text" theme="danger" @click="deleteBanner(row.id)">删除</t-button>
            </template>
          </t-table>
        </t-tab-panel>

        <t-tab-panel value="coupons" label="全平台优惠券">
          <div class="console-toolbar" style="margin-top: 16px">
            <span>管理平台通用券与各店铺发放的优惠券</span>
            <t-button theme="primary" @click="couponDialog = true">发布平台通用券</t-button>
          </div>
          <t-table :data="coupons" :columns="couponColumns" row-key="id" bordered>
            <template #discountAmount="{ row }"><span class="price-text">{{ formatMoney(row.discountAmount) }}</span></template>
            <template #minSpend="{ row }">满 {{ Number(row.minSpend) }} 元</template>
            <template #receivedCount="{ row }">{{ row.receivedCount }} / {{ row.totalCount }}</template>
            <template #op="{ row }">
              <t-button size="small" variant="text" theme="danger" @click="deleteCoupon(row.id)">删除</t-button>
            </template>
          </t-table>
        </t-tab-panel>

        <t-tab-panel value="seckill" label="限时秒杀场次">
          <div class="console-toolbar" style="margin-top: 16px">
            <span>平台配置秒杀场次，商家可在商家中心报名参与</span>
            <t-button theme="primary" @click="seckillDialog = true">新建秒杀场次</t-button>
          </div>
          <t-table :data="seckills" :columns="seckillColumns" row-key="id" bordered>
            <template #timeRange="{ row }">
              <span style="font-size: 12px; color: #646a73">{{ row.startTime }} ~ {{ row.endTime }}</span>
            </template>
            <template #activityState="{ row }">
              <t-tag :theme="getSeckillState(row).theme" variant="light" size="small">
                {{ getSeckillState(row).label }}
              </t-tag>
            </template>
            <template #goodsList="{ row }">{{ row.goodsList?.length || 0 }} 件</template>
          </t-table>
        </t-tab-panel>
      </t-tabs>
    </div>

    <t-dialog v-model:visible="bannerDialog" header="新增首页轮播" :on-confirm="createBanner">
      <t-form label-width="90px">
        <t-form-item label="主标题"><t-input v-model="bannerForm.title" /></t-form-item>
        <t-form-item label="副标题"><t-input v-model="bannerForm.subtitle" /></t-form-item>
        <t-form-item label="轮播图片" required-mark>
          <ImageUploader
            v-model="bannerForm.imageUrl"
            biz-type="banner"
            variant="banner"
            placeholder="上传轮播横幅图"
            hint="建议上传 16:9 宽屏高清图（JPG / PNG / WEBP / GIF，不超过 5MB）"
          />
        </t-form-item>
        <t-form-item label="跳转路径"><t-input v-model="bannerForm.linkUrl" placeholder="/goods/1 或 /seckill" /></t-form-item>
        <t-form-item label="排序"><t-input-number v-model="bannerForm.sortOrder" :min="0" /></t-form-item>
      </t-form>
    </t-dialog>

    <t-dialog v-model:visible="couponDialog" header="发布平台通用优惠券" :on-confirm="createCoupon">
      <t-form label-width="90px">
        <t-form-item label="券名称"><t-input v-model="couponForm.title" /></t-form-item>
        <t-form-item label="减免金额"><t-input-number v-model="couponForm.discountAmount" :min="1" /></t-form-item>
        <t-form-item label="使用门槛"><t-input-number v-model="couponForm.minSpend" :min="0" /></t-form-item>
        <t-form-item label="发行总量"><t-input-number v-model="couponForm.totalCount" :min="1" /></t-form-item>
      </t-form>
    </t-dialog>

    <t-dialog v-model:visible="seckillDialog" header="新建秒杀场次" :on-confirm="createSeckill">
      <t-form label-width="90px">
        <t-form-item label="场次标题"><t-input v-model="seckillForm.title" /></t-form-item>
        <t-form-item label="时间段"><t-input v-model="seckillForm.timeSlot" placeholder="如 16:00 场" /></t-form-item>
      </t-form>
    </t-dialog>
  </div>
</template>
