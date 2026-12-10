<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { aiApi, type AiChatMessage } from '@/api/ai'

const WELCOME_TEXT =
  '您好！我是 MiniShop AI 智能客服助手，可以为您解答商品选购、优惠券领用、下单支付及售后退款等问题。请问有什么可以帮您？'

const quickQuestions = [
  '热门数码好物推荐',
  '优惠券如何领取和使用？',
  '订单怎么申请售后退款？',
  '发货与物流时效说明'
]

const open = ref(false)
const loading = ref(false)
const inputText = ref('')
const listRef = ref<HTMLElement | null>(null)
const messages = ref<AiChatMessage[]>([{ role: 'assistant', content: WELCOME_TEXT }])

async function scrollToBottom() {
  await nextTick()
  if (listRef.value) {
    listRef.value.scrollTop = listRef.value.scrollHeight
  }
}

function togglePanel() {
  open.value = !open.value
  if (open.value) {
    void scrollToBottom()
  }
}

function clearHistory() {
  messages.value = [{ role: 'assistant', content: WELCOME_TEXT }]
  void scrollToBottom()
}

async function sendMessage(preset?: string) {
  const text = (preset ?? inputText.value).trim()
  if (!text || loading.value) return

  const history = messages.value.slice(1).slice(-10)
  messages.value.push({ role: 'user', content: text })
  if (!preset) {
    inputText.value = ''
  }
  await scrollToBottom()

  loading.value = true
  try {
    const res = await aiApi.chat({ message: text, history })
    messages.value.push({
      role: 'assistant',
      content: res?.reply || '暂时未获取到有效回复，请稍后再试。'
    })
  } catch (err: any) {
    messages.value.push({
      role: 'assistant',
      content: err?.message ? `请求失败：${err.message}` : '服务连接异常，请稍后重试。'
    })
  } finally {
    loading.value = false
    await scrollToBottom()
  }
}
</script>

<template>
  <div class="ai-widget">
    <!-- 展开的悬浮聊天窗口 -->
    <transition name="ai-pop">
      <section v-if="open" class="ai-panel" aria-label="AI 智能客服窗口">
        <header class="ai-panel__header">
          <div class="ai-panel__title">
            <span class="ai-panel__avatar">AI</span>
            <div>
              <strong>MiniShop AI 智能客服</strong>
              <span class="ai-panel__sub">7×24 小时在线为您解答</span>
            </div>
          </div>
          <div class="ai-panel__actions">
            <button type="button" title="清空对话" @click="clearHistory">
              <t-icon name="delete" size="16px" />
            </button>
            <button type="button" title="收起窗口" @click="open = false">
              <t-icon name="close" size="18px" />
            </button>
          </div>
        </header>

        <!-- 快捷提问 -->
        <div class="ai-panel__quick">
          <button
            v-for="q in quickQuestions"
            :key="q"
            type="button"
            class="ai-quick-chip"
            :disabled="loading"
            @click="sendMessage(q)"
          >
            {{ q }}
          </button>
        </div>

        <!-- 消息列表 -->
        <div ref="listRef" class="ai-panel__body">
          <div
            v-for="(msg, idx) in messages"
            :key="idx"
            :class="['ai-msg', msg.role === 'user' ? 'ai-msg--user' : 'ai-msg--assistant']"
          >
            <div class="ai-msg__bubble">{{ msg.content }}</div>
          </div>

          <div v-if="loading" class="ai-msg ai-msg--assistant">
            <div class="ai-msg__bubble ai-msg__bubble--loading">正在思考中...</div>
          </div>
        </div>

        <!-- 输入区 -->
        <footer class="ai-panel__footer">
          <t-input
            v-model="inputText"
            placeholder="请输入您的问题，按 Enter 发送..."
            :disabled="loading"
            @enter="sendMessage()"
          />
          <t-button theme="primary" :loading="loading" @click="sendMessage()">发送</t-button>
        </footer>
      </section>
    </transition>

    <!-- 右下角悬浮球触发按钮 -->
    <button
      type="button"
      class="ai-fab"
      :aria-expanded="open"
      title="打开 AI 智能客服助手"
      @click="togglePanel"
    >
      <span class="ai-fab__dot"></span>
      <t-icon :name="open ? 'close' : 'service'" size="22px" />
      <span class="ai-fab__label">{{ open ? '收起' : 'AI 客服' }}</span>
    </button>
  </div>
</template>

<style lang="scss" scoped>
.ai-widget {
  position: fixed;
  right: 28px;
  bottom: 28px;
  z-index: 2000;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 14px;
}

.ai-fab {
  position: relative;
  height: 50px;
  padding: 0 18px;
  border: none;
  border-radius: 999px;
  background: linear-gradient(135deg, #f42424, #ff6b35);
  color: #ffffff;
  font-size: 14px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  box-shadow: 0 10px 26px rgba(244, 36, 36, 0.35);
  transition: transform 0.18s, box-shadow 0.18s;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 14px 30px rgba(244, 36, 36, 0.45);
  }

  &__dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    background: #4ade80;
    box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.4);
  }
}

.ai-panel {
  width: 380px;
  height: 540px;
  max-width: calc(100vw - 32px);
  max-height: calc(100vh - 110px);
  background: #ffffff;
  border-radius: 16px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  border: 1px solid #ebedf0;
  box-shadow: 0 20px 50px rgba(15, 23, 42, 0.22);

  &__header {
    padding: 14px 16px;
    background: linear-gradient(135deg, #f42424, #ff6b35);
    color: #ffffff;
    display: flex;
    align-items: center;
    justify-content: space-between;
    flex-shrink: 0;
  }

  &__title {
    display: flex;
    align-items: center;
    gap: 10px;
    strong {
      display: block;
      font-size: 15px;
      line-height: 1.25;
    }
  }

  &__avatar {
    width: 34px;
    height: 34px;
    border-radius: 10px;
    background: rgba(255, 255, 255, 0.22);
    font-size: 13px;
    font-weight: 800;
    display: inline-flex;
    align-items: center;
    justify-content: center;
  }

  &__sub {
    display: block;
    font-size: 11px;
    opacity: 0.9;
    margin-top: 2px;
  }

  &__actions {
    display: flex;
    align-items: center;
    gap: 6px;
    button {
      width: 28px;
      height: 28px;
      border: none;
      border-radius: 6px;
      background: rgba(255, 255, 255, 0.16);
      color: #ffffff;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      cursor: pointer;
      &:hover {
        background: rgba(255, 255, 255, 0.28);
      }
    }
  }

  &__quick {
    padding: 10px 12px;
    background: #fafafa;
    border-bottom: 1px solid #f0f2f5;
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    flex-shrink: 0;
  }

  &__body {
    flex: 1;
    padding: 14px 14px 8px;
    overflow-y: auto;
    background: #f5f7fa;
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  &__footer {
    padding: 12px;
    background: #ffffff;
    border-top: 1px solid #ebedf0;
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
  }
}

.ai-quick-chip {
  padding: 4px 10px;
  border-radius: 999px;
  border: 1px solid #fecaca;
  background: #fff5f5;
  color: #dc2626;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.15s;
  &:hover:not(:disabled) {
    background: #f42424;
    border-color: #f42424;
    color: #ffffff;
  }
  &:disabled {
    opacity: 0.6;
    cursor: not-allowed;
  }
}

.ai-msg {
  display: flex;
  &--user {
    justify-content: flex-end;
    .ai-msg__bubble {
      background: linear-gradient(135deg, #f42424, #ff5b37);
      color: #ffffff;
      border-bottom-right-radius: 4px;
    }
  }
  &--assistant {
    justify-content: flex-start;
    .ai-msg__bubble {
      background: #ffffff;
      color: #1f2329;
      border: 1px solid #ebedf0;
      border-bottom-left-radius: 4px;
    }
  }

  &__bubble {
    max-width: 82%;
    padding: 10px 13px;
    border-radius: 12px;
    font-size: 13px;
    line-height: 1.55;
    white-space: pre-wrap;
    word-break: break-word;
    box-shadow: 0 1px 3px rgba(15, 23, 42, 0.04);

    &--loading {
      color: #646a73;
      font-style: italic;
    }
  }
}

.ai-pop-enter-active,
.ai-pop-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}
.ai-pop-enter-from,
.ai-pop-leave-to {
  opacity: 0;
  transform: translateY(10px) scale(0.97);
}
</style>
