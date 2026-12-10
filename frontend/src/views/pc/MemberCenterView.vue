<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { authApi } from '@/api/auth'
import { goodsApi, shopApi } from '@/api/catalog'
import { addressApi, afterSaleApi, commentApi, orderApi } from '@/api/trade'
import { marketingApi } from '@/api/marketing'
import ImageUploader from '@/components/ImageUploader.vue'
import { useAuthStore } from '@/stores/auth'
import { AFTER_SALE_STATUS_MAP, formatMoney, ORDER_STATUS_MAP } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const activeTab = ref<string>(String(route.meta.tab || 'profile'))
const buyerUser = computed(() => authStore.sessions.buyer.user || {})

const navItems = [
  { key: 'profile', label: '个人资料与余额', path: '/member', icon: 'user' },
  { key: 'orders', label: '我的订单', path: '/member/orders', icon: 'fact-check' },
  { key: 'addresses', label: '收货地址', path: '/member/addresses', icon: 'location' },
  { key: 'coupons', label: '我的优惠券', path: '/member/coupons', icon: 'discount' },
  { key: 'favorites', label: '我的收藏', path: '/member/favorites', icon: 'heart' },
  { key: 'afterSales', label: '售后服务', path: '/member/after-sales', icon: 'service' },
  { key: 'shopApply', label: '商家入驻申请', path: '/member/shop-apply', icon: 'shop' }
]

// 个人资料与余额充值
const profileForm = reactive({ avatar: '', nickname: '', phone: '', email: '', password: '' })
const rechargeAmount = ref(500)

// 订单
const orderStatus = ref('ALL')
const orders = ref<any[]>([])
const ordersLoading = ref(false)

// 地址
const addresses = ref<any[]>([])
const addrDialog = ref(false)
const addrForm = reactive({
  id: null as number | null,
  receiverName: '',
  receiverPhone: '',
  province: '上海市',
  city: '上海市',
  district: '浦东新区',
  detailAddress: '',
  tag: '公司',
  isDefault: 0
})

// 优惠券、收藏、售后
const myCoupons = ref<any[]>([])
const favorites = ref<any[]>([])
const afterSales = ref<any[]>([])

const afterSaleColumns = [
  { colKey: 'serviceSn', title: '售后单号', width: 180 },
  { colKey: 'orderSn', title: '关联订单号', width: 170 },
  { colKey: 'shopName', title: '店铺' },
  { colKey: 'refundAmount', title: '退款金额', width: 110 },
  { colKey: 'reason', title: '申请原因' },
  { colKey: 'status', title: '处理状态', width: 120 }
]

// 售后弹窗
const afterSaleDialog = ref(false)
const afterSaleForm = reactive({ orderId: 0, serviceType: 'RETURN_REFUND', reason: '不想要了 / 规格拍错', description: '' })

// 评价弹窗
const commentDialog = ref(false)
const commentForm = reactive({ orderItemId: 0, goodsName: '', rating: 5, content: '' })

// 商家入驻
const shopApplyForm = reactive({
  shopName: '',
  logo: '',
  description: '',
  contactPhone: '',
  province: '广东省',
  city: '深圳市',
  address: ''
})

function syncProfileForm() {
  profileForm.avatar = buyerUser.value.avatar || ''
  profileForm.nickname = buyerUser.value.nickname || ''
  profileForm.phone = buyerUser.value.phone || ''
  profileForm.email = buyerUser.value.email || ''
  profileForm.password = ''
}

async function saveProfile() {
  const passwordChanged = Boolean(profileForm.password.trim())
  const updated = await authApi.updateProfile({
    avatar: profileForm.avatar || undefined,
    nickname: profileForm.nickname,
    phone: profileForm.phone,
    email: profileForm.email,
    password: profileForm.password.trim() || undefined
  })
  profileForm.password = ''
  if (passwordChanged) {
    authStore.clearSession('buyer')
    MessagePlugin.success('密码已修改，请使用新密码重新登录')
    router.replace('/login')
    return
  }
  authStore.setSession('buyer', authStore.sessions.buyer.token, updated, null)
  MessagePlugin.success('个人资料已更新')
}

async function doRecharge() {
  await authApi.recharge(rechargeAmount.value)
  await authStore.refreshUser('buyer')
  MessagePlugin.success(`成功充值 ${formatMoney(rechargeAmount.value)}`)
}

async function loadOrders() {
  ordersLoading.value = true
  try {
    const res = await orderApi.pageBuyer({ pageNum: 1, pageSize: 30, status: orderStatus.value })
    orders.value = res?.records || []
  } finally {
    ordersLoading.value = false
  }
}

async function cancelOrder(id: number) {
  await orderApi.cancel(id)
  MessagePlugin.success('订单已取消，库存已自动回滚')
  await loadOrders()
}

async function confirmReceive(id: number) {
  await orderApi.confirmReceive(id)
  MessagePlugin.success('已确认收货，欢迎对商品进行评价！')
  await loadOrders()
}

function openAfterSale(orderId: number) {
  afterSaleForm.orderId = orderId
  afterSaleForm.description = ''
  afterSaleDialog.value = true
}

async function submitAfterSale() {
  await afterSaleApi.apply({ ...afterSaleForm })
  afterSaleDialog.value = false
  MessagePlugin.success('售后申请已提交，等待商家处理')
  await loadOrders()
  await loadAfterSales()
}

function openComment(item: any) {
  commentForm.orderItemId = item.id
  commentForm.goodsName = item.goodsName
  commentForm.rating = 5
  commentForm.content = ''
  commentDialog.value = true
}

async function submitComment() {
  if (!commentForm.content.trim()) {
    MessagePlugin.warning('请填写评价内容')
    return
  }
  await commentApi.create({
    orderItemId: commentForm.orderItemId,
    rating: commentForm.rating,
    content: commentForm.content
  })
  commentDialog.value = false
  MessagePlugin.success('评价发布成功！')
  await loadOrders()
}

async function loadAddresses() {
  addresses.value = (await addressApi.list()) || []
}

function openAddAddr(row?: any) {
  if (row) {
    Object.assign(addrForm, row)
  } else {
    Object.assign(addrForm, {
      id: null,
      receiverName: '',
      receiverPhone: '',
      province: '上海市',
      city: '上海市',
      district: '浦东新区',
      detailAddress: '',
      tag: '家',
      isDefault: 0
    })
  }
  addrDialog.value = true
}

async function saveAddr() {
  if (addrForm.id) {
    await addressApi.update(addrForm.id, addrForm)
  } else {
    await addressApi.create(addrForm)
  }
  addrDialog.value = false
  MessagePlugin.success('收货地址保存成功')
  await loadAddresses()
}

async function setDefaultAddr(id: number) {
  await addressApi.setDefault(id)
  MessagePlugin.success('已设为默认地址')
  await loadAddresses()
}

async function deleteAddr(id: number) {
  await addressApi.delete(id)
  MessagePlugin.success('地址已删除')
  await loadAddresses()
}

async function loadCoupons() {
  myCoupons.value = (await marketingApi.listMyCoupons()) || []
}

async function loadFavorites() {
  favorites.value = (await goodsApi.listFavorites()) || []
}

async function removeFavorite(goodsId: number) {
  await goodsApi.toggleFavorite(goodsId)
  MessagePlugin.success('已取消收藏')
  await loadFavorites()
}

async function loadAfterSales() {
  afterSales.value = (await afterSaleApi.listBuyer()) || []
}

async function submitShopApply() {
  if (!shopApplyForm.shopName.trim()) {
    MessagePlugin.warning('请填写店铺名称')
    return
  }
  await shopApi.apply({ ...shopApplyForm })
  MessagePlugin.success('开店申请已提交！请前往平台管理端（admin）审核通过后即可成为商家')
}

async function loadCurrentTab() {
  if (activeTab.value === 'profile') {
    await authStore.refreshUser('buyer')
    syncProfileForm()
  } else if (activeTab.value === 'orders') {
    await loadOrders()
  } else if (activeTab.value === 'addresses') {
    await loadAddresses()
  } else if (activeTab.value === 'coupons') {
    await loadCoupons()
  } else if (activeTab.value === 'favorites') {
    await loadFavorites()
  } else if (activeTab.value === 'afterSales') {
    await loadAfterSales()
  }
}

watch(
  () => route.meta.tab,
  val => {
    activeTab.value = String(val || 'profile')
    loadCurrentTab()
  }
)

onMounted(loadCurrentTab)
</script>

<template>
  <div class="pc-container member-layout">
    <!-- 左侧会员导航 -->
    <aside class="member-aside">
      <div class="member-profile-mini">
        <img :src="buyerUser.avatar || '/images/avatars/buyer1.jpg'" alt="avatar" />
        <strong>{{ buyerUser.nickname || buyerUser.username }}</strong>
        <span>余额 {{ formatMoney(buyerUser.balance) }} · 积分 {{ buyerUser.points || 0 }}</span>
      </div>
      <nav class="member-nav">
        <button
          v-for="item in navItems"
          :key="item.key"
          type="button"
          :class="['member-nav__item', { 'is-active': activeTab === item.key }]"
          @click="router.push(item.path)"
        >
          <t-icon :name="item.icon" size="16px" />
          <span>{{ item.label }}</span>
        </button>
      </nav>
    </aside>

    <!-- 右侧内容面板 -->
    <section class="member-main">
      <!-- 1. 个人资料与余额 -->
      <div v-if="activeTab === 'profile'" class="member-panel">
        <h2>个人资料与账户资产</h2>
        <div class="asset-cards">
          <div class="asset-card">
            <span>可用账户余额</span>
            <strong class="price-text">{{ formatMoney(buyerUser.balance) }}</strong>
            <div class="asset-card__recharge">
              <t-input-number v-model="rechargeAmount" :min="10" :step="100" size="small" style="width: 130px" />
              <t-button theme="primary" size="small" @click="doRecharge">模拟充值</t-button>
            </div>
          </div>
          <div class="asset-card">
            <span>会员成长积分</span>
            <strong>{{ buyerUser.points || 0 }}</strong>
            <p>每消费 ¥10 自动赠送 1 积分</p>
          </div>
        </div>

        <t-form label-width="96px" style="max-width: 520px; margin-top: 24px">
          <t-form-item label="个人头像">
            <ImageUploader
              v-model="profileForm.avatar"
              biz-type="avatar"
              variant="avatar"
              placeholder="上传头像"
              hint="支持 JPG / PNG / WEBP / GIF，不超过 5MB"
            />
          </t-form-item>
          <t-form-item label="登录账号"><t-input :value="buyerUser.username" disabled /></t-form-item>
          <t-form-item label="展示昵称"><t-input v-model="profileForm.nickname" /></t-form-item>
          <t-form-item label="联系手机"><t-input v-model="profileForm.phone" /></t-form-item>
          <t-form-item label="电子邮箱"><t-input v-model="profileForm.email" /></t-form-item>
          <t-form-item label="修改密码"><t-input v-model="profileForm.password" type="password" placeholder="留空表示不修改密码" /></t-form-item>
          <t-form-item>
            <t-button theme="primary" @click="saveProfile">保存个人资料</t-button>
          </t-form-item>
        </t-form>
      </div>

      <!-- 2. 我的订单 -->
      <div v-else-if="activeTab === 'orders'" class="member-panel">
        <div class="panel-head">
          <h2>我的订单</h2>
          <t-radio-group v-model="orderStatus" variant="default-filled" @change="loadOrders">
            <t-radio-button value="ALL">全部</t-radio-button>
            <t-radio-button value="WAIT_PAY">待付款</t-radio-button>
            <t-radio-button value="WAIT_SHIP">待发货</t-radio-button>
            <t-radio-button value="WAIT_RECEIVE">待收货</t-radio-button>
            <t-radio-button value="COMPLETED">已完成</t-radio-button>
            <t-radio-button value="AFTER_SALE">售后中</t-radio-button>
          </t-radio-group>
        </div>

        <t-loading :loading="ordersLoading">
          <div v-if="orders.length" class="order-list">
            <div v-for="o in orders" :key="o.id" class="order-card">
              <div class="order-card__head">
                <div>
                  <strong>{{ o.shopName }}</strong>
                  <span>订单号：{{ o.orderSn }} · {{ o.createTime }}</span>
                </div>
                <t-tag :theme="ORDER_STATUS_MAP[o.orderStatus]?.theme || 'default'" variant="light">
                  {{ ORDER_STATUS_MAP[o.orderStatus]?.label || o.orderStatus }}
                </t-tag>
              </div>
              <div class="order-card__items">
                <div v-for="it in o.items" :key="it.id" class="order-item-row">
                  <img :src="it.goodsImage" :alt="it.goodsName" @click="router.push(`/goods/${it.goodsId}`)" />
                  <div class="order-item-row__info">
                    <strong @click="router.push(`/goods/${it.goodsId}`)">{{ it.goodsName }}</strong>
                    <span>{{ it.specText }} × {{ it.quantity }}</span>
                  </div>
                  <div class="price-text">{{ formatMoney(it.subtotalAmount) }}</div>
                  <t-button
                    v-if="o.orderStatus === 'COMPLETED' && it.commented === 0"
                    size="small"
                    variant="outline"
                    @click="openComment(it)"
                  >
                    评价商品
                  </t-button>
                  <t-tag v-else-if="it.commented === 1" size="small" theme="success" variant="light">已评价</t-tag>
                </div>
              </div>
              <div class="order-card__foot">
                <div class="order-card__logistics">
                  <span v-if="o.logisticsCompany">🚚 {{ o.logisticsCompany }}：{{ o.trackingNo }}</span>
                  <span v-else>收货人：{{ o.receiverName }} ({{ o.receiverPhone }})</span>
                </div>
                <div class="order-card__actions">
                  <span>实付：<b class="price-text">{{ formatMoney(o.payAmount) }}</b></span>
                  <t-button v-if="o.orderStatus === 'WAIT_PAY'" size="small" theme="primary" @click="router.push(`/cashier?orderIds=${o.id}`)">去支付</t-button>
                  <t-button v-if="o.orderStatus === 'WAIT_PAY'" size="small" variant="outline" @click="cancelOrder(o.id)">取消订单</t-button>
                  <t-button v-if="o.orderStatus === 'WAIT_RECEIVE'" size="small" theme="primary" @click="confirmReceive(o.id)">确认收货</t-button>
                  <t-button
                    v-if="['WAIT_SHIP', 'WAIT_RECEIVE', 'COMPLETED'].includes(o.orderStatus)"
                    size="small"
                    variant="outline"
                    theme="danger"
                    @click="openAfterSale(o.id)"
                  >
                    申请售后
                  </t-button>
                </div>
              </div>
            </div>
          </div>
          <div v-else class="empty-tip">暂无符合状态的订单记录</div>
        </t-loading>
      </div>

      <!-- 3. 收货地址 -->
      <div v-else-if="activeTab === 'addresses'" class="member-panel">
        <div class="panel-head">
          <h2>收货地址管理</h2>
          <t-button theme="primary" @click="openAddAddr()">新增收货地址</t-button>
        </div>
        <div class="addr-list">
          <div v-for="a in addresses" :key="a.id" class="addr-row">
            <div>
              <strong>{{ a.receiverName }} · {{ a.receiverPhone }}</strong>
              <t-tag v-if="a.isDefault === 1" size="small" theme="danger" variant="light" style="margin-left: 8px">默认地址</t-tag>
              <p>{{ a.fullAddress }}</p>
            </div>
            <div style="display: flex; gap: 8px">
              <t-button v-if="a.isDefault !== 1" size="small" variant="outline" @click="setDefaultAddr(a.id)">设为默认</t-button>
              <t-button size="small" variant="outline" @click="openAddAddr(a)">编辑</t-button>
              <t-button size="small" variant="text" theme="danger" @click="deleteAddr(a.id)">删除</t-button>
            </div>
          </div>
        </div>
      </div>

      <!-- 4. 我的优惠券 -->
      <div v-else-if="activeTab === 'coupons'" class="member-panel">
        <div class="panel-head">
          <h2>我的优惠券</h2>
          <t-button theme="primary" variant="outline" @click="router.push('/coupons')">去领更多好券</t-button>
        </div>
        <div class="my-coupon-grid">
          <div v-for="c in myCoupons" :key="c.id" class="my-coupon">
            <div class="my-coupon__val">¥<b>{{ Number(c.discountAmount) }}</b></div>
            <div class="my-coupon__info">
              <strong>{{ c.title }}</strong>
              <span>{{ c.shopName }} · 满{{ Number(c.minSpend) }}元可用</span>
              <t-tag size="small" :theme="c.status === 'UNUSED' ? 'success' : 'default'" variant="light">
                {{ c.status === 'UNUSED' ? '未使用' : c.status === 'USED' ? '已核销' : '已过期' }}
              </t-tag>
            </div>
          </div>
        </div>
      </div>

      <!-- 5. 我的收藏 -->
      <div v-else-if="activeTab === 'favorites'" class="member-panel">
        <h2>我的收藏夹</h2>
        <div v-if="favorites.length" class="fav-grid">
          <div v-for="g in favorites" :key="g.id" class="fav-card">
            <img :src="g.mainImage" :alt="g.name" @click="router.push(`/goods/${g.id}`)" />
            <div class="fav-card__body">
              <strong class="ellipsis-2" @click="router.push(`/goods/${g.id}`)">{{ g.name }}</strong>
              <div class="fav-card__foot">
                <span class="price-text">{{ formatMoney(g.price) }}</span>
                <t-button size="small" variant="text" theme="danger" @click="removeFavorite(g.id)">取消收藏</t-button>
              </div>
            </div>
          </div>
        </div>
        <div v-else class="empty-tip">暂无收藏商品</div>
      </div>

      <!-- 6. 售后服务 -->
      <div v-else-if="activeTab === 'afterSales'" class="member-panel">
        <h2>售后服务与退款记录</h2>
        <t-table :data="afterSales" :columns="afterSaleColumns" row-key="id" bordered>
          <template #refundAmount="{ row }"><span class="price-text">{{ formatMoney(row.refundAmount) }}</span></template>
          <template #status="{ row }">
            <t-tag :theme="AFTER_SALE_STATUS_MAP[row.status]?.theme || 'default'" variant="light">
              {{ AFTER_SALE_STATUS_MAP[row.status]?.label || row.status }}
            </t-tag>
          </template>
        </t-table>
      </div>

      <!-- 7. 商家入驻申请 -->
      <div v-else-if="activeTab === 'shopApply'" class="member-panel">
        <h2>申请成为 MiniShop 平台入驻商家</h2>
        <p style="color: #646a73; font-size: 13px; margin: 8px 0 20px">
          提交入驻申请后，管理员在「平台管理端 → 店铺与入驻审核」审核通过后，当前账号将自动升级为商家身份。
        </p>
        <t-form label-width="100px" style="max-width: 560px">
          <t-form-item label="店铺 Logo">
            <ImageUploader
              v-model="shopApplyForm.logo"
              biz-type="shop"
              placeholder="上传店铺Logo"
              hint="选填，支持 JPG / PNG / WEBP / GIF，不超过 5MB"
            />
          </t-form-item>
          <t-form-item label="店铺名称"><t-input v-model="shopApplyForm.shopName" placeholder="例如：极客精选好物店" /></t-form-item>
          <t-form-item label="店铺简介"><t-textarea v-model="shopApplyForm.description" placeholder="介绍主营品类与特色服务" /></t-form-item>
          <t-form-item label="联系电话"><t-input v-model="shopApplyForm.contactPhone" /></t-form-item>
          <t-form-item label="所在省市">
            <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 10px; width: 100%">
              <t-input v-model="shopApplyForm.province" placeholder="省" />
              <t-input v-model="shopApplyForm.city" placeholder="市" />
            </div>
          </t-form-item>
          <t-form-item label="详细地址"><t-input v-model="shopApplyForm.address" /></t-form-item>
          <t-form-item>
            <t-button theme="primary" @click="submitShopApply">提交入驻申请</t-button>
          </t-form-item>
        </t-form>
      </div>
    </section>

    <!-- 地址弹窗 -->
    <t-dialog v-model:visible="addrDialog" :header="addrForm.id ? '编辑收货地址' : '新增收货地址'" :on-confirm="saveAddr">
      <t-form label-width="80px">
        <t-form-item label="收货人"><t-input v-model="addrForm.receiverName" /></t-form-item>
        <t-form-item label="手机号"><t-input v-model="addrForm.receiverPhone" /></t-form-item>
        <t-form-item label="省市区">
          <div style="display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 8px; width: 100%">
            <t-input v-model="addrForm.province" />
            <t-input v-model="addrForm.city" />
            <t-input v-model="addrForm.district" />
          </div>
        </t-form-item>
        <t-form-item label="详细地址"><t-input v-model="addrForm.detailAddress" /></t-form-item>
      </t-form>
    </t-dialog>

    <!-- 售后申请弹窗 -->
    <t-dialog v-model:visible="afterSaleDialog" header="申请售后服务" :on-confirm="submitAfterSale">
      <t-form label-width="88px">
        <t-form-item label="售后类型">
          <t-radio-group v-model="afterSaleForm.serviceType">
            <t-radio value="REFUND_ONLY">仅退款</t-radio>
            <t-radio value="RETURN_REFUND">退货退款</t-radio>
          </t-radio-group>
        </t-form-item>
        <t-form-item label="申请原因"><t-input v-model="afterSaleForm.reason" /></t-form-item>
        <t-form-item label="详细说明"><t-textarea v-model="afterSaleForm.description" placeholder="请补充具体情况便于商家快速审核" /></t-form-item>
      </t-form>
    </t-dialog>

    <!-- 评价弹窗 -->
    <t-dialog v-model:visible="commentDialog" header="发表商品评价" :on-confirm="submitComment">
      <t-form label-width="80px">
        <t-form-item label="商品">{{ commentForm.goodsName }}</t-form-item>
        <t-form-item label="综合评分"><t-rate v-model="commentForm.rating" /></t-form-item>
        <t-form-item label="评价内容"><t-textarea v-model="commentForm.content" placeholder="分享您的真实使用体验吧~" /></t-form-item>
      </t-form>
    </t-dialog>
  </div>
</template>

<style lang="scss" scoped>
.member-layout {
  display: grid;
  grid-template-columns: 230px 1fr;
  gap: 18px;
  align-items: start;
}

.member-aside {
  background: #ffffff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}

.member-profile-mini {
  padding: 22px 16px;
  background: linear-gradient(135deg, #f42424, #ff6b35);
  color: #fff;
  text-align: center;
  img {
    width: 60px;
    height: 60px;
    border-radius: 50%;
    object-fit: cover;
    margin: 0 auto 10px;
    border: 2px solid rgba(255, 255, 255, 0.7);
  }
  strong {
    display: block;
    font-size: 16px;
  }
  span {
    display: block;
    margin-top: 4px;
    font-size: 12px;
    opacity: 0.9;
  }
}

.member-nav {
  padding: 10px;
  display: flex;
  flex-direction: column;
  gap: 4px;

  &__item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 11px 14px;
    border: none;
    background: transparent;
    border-radius: 8px;
    font-size: 14px;
    color: #374151;
    cursor: pointer;
    text-align: left;
    transition: all 0.15s;
    &:hover,
    &.is-active {
      background: #fff1f1;
      color: var(--shop-primary);
      font-weight: 600;
    }
  }
}

.member-main {
  background: #ffffff;
  border-radius: 12px;
  padding: 24px 28px;
  min-height: 560px;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}

.member-panel h2 {
  font-size: 20px;
  margin-bottom: 18px;
}

.panel-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 18px;
  h2 {
    margin-bottom: 0;
  }
}

.asset-cards {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.asset-card {
  padding: 18px 20px;
  border-radius: 10px;
  background: #f8fafc;
  border: 1px solid #eef0f4;
  span {
    font-size: 13px;
    color: #646a73;
  }
  strong {
    display: block;
    font-size: 28px;
    margin: 8px 0;
  }
  p {
    font-size: 12px;
    color: #8f959e;
  }
  &__recharge {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-top: 6px;
  }
}

.order-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.order-card {
  border: 1px solid #ebedf0;
  border-radius: 10px;
  overflow: hidden;

  &__head {
    background: #fafafa;
    padding: 10px 16px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    strong {
      margin-right: 12px;
      font-size: 14px;
    }
    span {
      font-size: 12px;
      color: #8f959e;
    }
  }

  &__items {
    padding: 14px 16px;
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  &__foot {
    padding: 12px 16px;
    border-top: 1px solid #f5f7fa;
    display: flex;
    justify-content: space-between;
    align-items: center;
    font-size: 13px;
  }

  &__logistics {
    color: #646a73;
    font-size: 12px;
  }

  &__actions {
    display: flex;
    align-items: center;
    gap: 10px;
  }
}

.order-item-row {
  display: grid;
  grid-template-columns: 60px 1fr 110px auto;
  align-items: center;
  gap: 14px;
  img {
    width: 60px;
    height: 60px;
    border-radius: 8px;
    object-fit: cover;
    cursor: pointer;
  }
  &__info {
    strong {
      display: block;
      font-size: 14px;
      cursor: pointer;
    }
    span {
      font-size: 12px;
      color: #8f959e;
    }
  }
}

.addr-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.addr-row {
  padding: 16px;
  border: 1px solid #ebedf0;
  border-radius: 10px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  p {
    font-size: 13px;
    color: #646a73;
    margin-top: 4px;
  }
}

.my-coupon-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}

.my-coupon {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  border-radius: 10px;
  border: 1px dashed #fca5a5;
  background: #fff7f7;
  &__val {
    color: var(--shop-primary);
    font-weight: 700;
    b {
      font-size: 30px;
    }
  }
  &__info {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
    span {
      font-size: 12px;
      color: #646a73;
    }
  }
}

.fav-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.fav-card {
  border: 1px solid #f0f2f5;
  border-radius: 10px;
  overflow: hidden;
  img {
    width: 100%;
    height: 170px;
    object-fit: cover;
    cursor: pointer;
  }
  &__body {
    padding: 12px;
    strong {
      font-size: 13px;
      height: 36px;
      cursor: pointer;
    }
  }
  &__foot {
    margin-top: 8px;
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
}

.empty-tip {
  padding: 48px 0;
  text-align: center;
  color: #8f959e;
}
</style>
