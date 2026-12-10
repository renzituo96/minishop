<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { MessagePlugin, Table as TTable } from 'tdesign-vue-next'
import { commentApi } from '@/api/trade'

const loading = ref(false)
const list = ref<any[]>([])
const replyDialog = ref(false)
const currentId = ref<number>(0)
const replyText = ref('')

const columns = [
  { colKey: 'goodsName', title: '商品名称', width: 220 },
  { colKey: 'userNickname', title: '买家', width: 110 },
  { colKey: 'rating', title: '评分', width: 130 },
  { colKey: 'content', title: '评价内容', minWidth: 220 },
  { colKey: 'replyContent', title: '商家回复', minWidth: 180 },
  { colKey: 'op', title: '操作', width: 100 }
]

async function loadData() {
  loading.value = true
  try {
    list.value = (await commentApi.listBySeller()) || []
  } finally {
    loading.value = false
  }
}

function openReply(row: any) {
  currentId.value = row.id
  replyText.value = row.replyContent || '感谢您的认可与支持，祝您生活愉快！'
  replyDialog.value = true
}

async function submitReply() {
  await commentApi.reply(currentId.value, replyText.value)
  replyDialog.value = false
  MessagePlugin.success('已回复买家评价')
  await loadData()
}

onMounted(loadData)
</script>

<template>
  <div class="console-page">
    <div class="console-card">
      <div class="console-toolbar">
        <h3>买家商品评价管理</h3>
        <t-button variant="outline" @click="loadData">刷新</t-button>
      </div>
      <t-table :data="list" :columns="columns" :loading="loading" row-key="id" bordered>
        <template #rating="{ row }"><t-rate :value="row.rating" readonly size="14px" /></template>
        <template #replyContent="{ row }">{{ row.replyContent || '暂未回复' }}</template>
        <template #op="{ row }">
          <t-button size="small" variant="text" theme="primary" @click="openReply(row)">回复</t-button>
        </template>
      </t-table>
    </div>

    <t-dialog v-model:visible="replyDialog" header="回复买家评价" :on-confirm="submitReply">
      <t-textarea v-model="replyText" :autosize="{ minRows: 3 }" placeholder="请输入商家回复内容" />
    </t-dialog>
  </div>
</template>
