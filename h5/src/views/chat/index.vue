<script setup>
import { nextTick, onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showFailToast } from 'vant'
import { marked } from 'marked'

const router = useRouter()

const input = ref('')
const messages = ref([])
const streaming = ref(false)
const scrollRef = ref(null)

let controller = null

const quickQuestions = [
  '北京有哪些必去的景点?',
  '上海美食推荐',
  '成都三日游攻略',
  '如何选择旅行保险?',
]

function nowTime() {
  const d = new Date()
  const h = String(d.getHours()).padStart(2, '0')
  const m = String(d.getMinutes()).padStart(2, '0')
  return `${h}:${m}`
}

function scrollToBottom() {
  nextTick(() => {
    const el = scrollRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

function renderMarkdown(text) {
  if (!text) return ''
  const escaped = text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  return marked.parse(escaped, { breaks: true, gfm: true })
}

/**
 * 思考过程只展示尾部，避免 DOM 过大
 */
function reasoningTail(text) {
  return text.length > 240 ? `…${text.slice(-240)}` : text
}

/**
 * 解析一段 SSE 报文，把增量内容写入对应的消息
 */
function handleEvent(raw, index) {
  let event = 'message'
  const dataLines = []

  for (const line of raw.split('\n')) {
    if (line.startsWith('event:')) {
      event = line.slice(6).trim()
    } else if (line.startsWith('data:')) {
      dataLines.push(line.slice(5).replace(/^ /, ''))
    }
  }

  const data = dataLines.join('\n')
  const message = messages.value[index]
  if (!message) return

  if (event === 'start' || event === 'done') return

  if (event === 'error') {
    message.thinking = false
    message.error = true
    message.content = message.content || data
    return
  }

  try {
    const chunk = JSON.parse(data)
    if (!chunk.content) return

    if (event === 'reasoning') {
      // 思考过程：实时展示，正文开始后隐藏
      message.reasoning = (message.reasoning || '') + chunk.content
    } else {
      message.content += chunk.content
      message.thinking = false
    }
  } catch {
    // 忽略无法解析的报文
  }
}

async function sendMessage(text) {
  const content = text.trim()
  if (!content || streaming.value) return

  messages.value.push({ role: 'user', content, time: nowTime() })
  input.value = ''

  const index = messages.value.push({ role: 'assistant', content: '', thinking: true }) - 1
  streaming.value = true
  scrollToBottom()

  controller = new AbortController()

  try {
    const response = await fetch('/api/travel/chat', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ content }),
      signal: controller.signal,
    })

    if (!response.ok || !response.body) {
      const result = await response.json().catch(() => null)
      throw new Error(result?.msg || `请求失败（${response.status}）`)
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    for (;;) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const frames = buffer.split('\n\n')
      buffer = frames.pop() ?? ''
      frames.forEach((frame) => handleEvent(frame, index))
      scrollToBottom()
    }

    if (buffer.trim()) handleEvent(buffer, index)
  } catch (e) {
    const message = messages.value[index]
    if (e.name === 'AbortError') {
      if (message) {
        message.thinking = false
        if (!message.content) message.content = '（已停止生成）'
      }
    } else {
      if (message) {
        message.thinking = false
        message.error = true
        if (!message.content) message.content = e.message || '网络异常，请稍后重试'
      }
      showFailToast(e.message || '网络异常，请稍后重试')
    }
  } finally {
    const message = messages.value[index]
    if (message) {
      message.thinking = false
      message.time = nowTime()
    }
    streaming.value = false
    controller = null
    scrollToBottom()
  }
}

function stopStream() {
  if (controller) controller.abort()
}

function onSend() {
  if (streaming.value) {
    stopStream()
    return
  }
  sendMessage(input.value)
}

function onQuickTap(q) {
  sendMessage(q)
}

onBeforeUnmount(() => {
  if (controller) controller.abort()
})
</script>

<template>
  <div class="chat">
    <van-nav-bar
      title="AI 旅游助手"
      left-text="返回"
      left-arrow
      @click-left="router.back()"
    />

    <!-- ========== 默认态 ========== -->
    <div v-if="messages.length === 0" class="empty">
      <div class="empty-icon">
        <svg viewBox="0 0 64 64" width="72" height="72" fill="none">
          <rect x="10" y="14" width="44" height="36" rx="4" stroke="#c9cdd4" stroke-width="3" />
          <path d="M20 26h24M20 34h24" stroke="#c9cdd4" stroke-width="3" stroke-linecap="round" />
          <rect x="24" y="50" width="16" height="8" rx="2" fill="#e5e6eb" />
        </svg>
      </div>
      <div class="empty-text">开始和 AI 助手对话吧!</div>

      <div class="quick-title">常见问题</div>
      <div class="quick-list">
        <button v-for="q in quickQuestions" :key="q" class="quick-btn" @click="onQuickTap(q)">
          {{ q }}
        </button>
      </div>
    </div>

    <!-- ========== 对话列表 ========== -->
    <div v-else ref="scrollRef" class="message-list">
      <div v-for="(msg, idx) in messages" :key="idx" class="msg-row" :class="msg.role">
        <template v-if="msg.role === 'user'">
          <div class="bubble user-bubble">
            <div class="bubble-content">{{ msg.content }}</div>
            <div class="bubble-time">{{ msg.time }}</div>
          </div>
        </template>

        <template v-else>
          <div class="avatar ai-avatar">AI</div>
          <div v-if="msg.thinking && !msg.content" class="bubble ai-thinking">
            <div class="thinking-head">
              <van-loading size="14px" color="#969799" />
              <span>AI 正在思考中...</span>
            </div>
            <div v-if="msg.reasoning" class="reasoning-text">{{ reasoningTail(msg.reasoning) }}</div>
          </div>
          <div v-else class="bubble ai-bubble" :class="{ 'ai-bubble-error': msg.error }">
            <div class="bubble-content ai-content" v-html="renderMarkdown(msg.content)"></div>
            <span
              v-if="streaming && idx === messages.length - 1 && !msg.error"
              class="caret"
            ></span>
            <div v-if="msg.time" class="bubble-time">{{ msg.time }}</div>
          </div>
        </template>
      </div>
    </div>

    <!-- ========== 输入栏 ========== -->
    <div class="input-bar">
      <input
        v-model="input"
        class="input"
        type="text"
        placeholder="输入您的问题..."
        :disabled="streaming"
        @keyup.enter="onSend"
      />
      <button
        class="send-btn"
        :class="{ 'stop-btn': streaming }"
        :disabled="!streaming && !input.trim()"
        @click="onSend"
      >
        {{ streaming ? '停止' : '发送' }}
      </button>
    </div>
  </div>
</template>

<style scoped>
.chat {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #f2f3f5;
  text-align: left;
}

/* ========== 默认态 ========== */
.empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 40px 20px 24px;
}

.empty-icon {
  margin-bottom: 16px;
  opacity: 0.7;
}

.empty-text {
  margin-bottom: 28px;
  font-size: 15px;
  color: #969799;
}

.quick-title {
  margin-bottom: 14px;
  font-size: 14px;
  color: #8f959e;
}

.quick-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
}

.quick-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 18px;
  background: #e5e6eb;
  font-size: 13px;
  color: #4e5969;
  cursor: pointer;
}

/* ========== 消息列表 ========== */
.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px 12px 12px;
  -webkit-overflow-scrolling: touch;
}

.msg-row {
  display: flex;
  margin-bottom: 16px;
  align-items: flex-start;
}

.msg-row.user {
  justify-content: flex-end;
}

.msg-row.assistant {
  justify-content: flex-start;
}

.avatar {
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  margin-right: 8px;
  border-radius: 50%;
  background: #3a7afe;
  color: #fff;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.bubble {
  max-width: 78%;
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;
  position: relative;
}

.user-bubble {
  background: #3a7afe;
  color: #fff;
  border-top-right-radius: 4px;
}

.ai-bubble {
  background: #fff;
  color: #1f2329;
  border-top-left-radius: 4px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.05);
}

.ai-bubble-error {
  background: #fff7f0;
  color: #d84a1b;
}

.ai-thinking {
  display: inline-flex;
  flex-direction: column;
  gap: 6px;
  max-width: 78%;
  background: #fff;
  color: #969799;
  font-size: 13px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.05);
}

.thinking-head {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.reasoning-text {
  display: -webkit-box;
  overflow: hidden;
  font-size: 12px;
  line-height: 1.6;
  color: #a8adb5;
  text-align: left;
  word-break: break-word;
  white-space: pre-wrap;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 4;
}

.bubble-content {
  white-space: pre-wrap;
  word-break: break-word;
}

.ai-content {
  font-size: 13.5px;
  color: inherit;
  white-space: normal;
}

.ai-content :deep(h1),
.ai-content :deep(h2),
.ai-content :deep(h3) {
  margin: 10px 0 6px;
  font-size: 15px;
  font-weight: 600;
  color: #1f2329;
}

.ai-content :deep(h1:first-child),
.ai-content :deep(h2:first-child),
.ai-content :deep(h3:first-child) {
  margin-top: 0;
}

.ai-content :deep(p) {
  margin: 0 0 8px;
}

.ai-content :deep(p:last-child) {
  margin-bottom: 0;
}

.ai-content :deep(ul),
.ai-content :deep(ol) {
  padding-left: 18px;
  margin: 0 0 8px;
}

.ai-content :deep(li) {
  margin-bottom: 4px;
}

.ai-content :deep(strong) {
  font-weight: 600;
  color: #1f2329;
}

.ai-content :deep(code) {
  padding: 1px 4px;
  border-radius: 4px;
  background: #f2f3f5;
  font-size: 12.5px;
}

.caret {
  display: inline-block;
  width: 2px;
  height: 14px;
  margin-left: 2px;
  vertical-align: text-bottom;
  background: #3a7afe;
  animation: blink 1s step-end infinite;
}

@keyframes blink {
  50% {
    opacity: 0;
  }
}

.bubble-time {
  margin-top: 6px;
  font-size: 11px;
  opacity: 0.7;
  text-align: right;
}

/* ========== 输入栏 ========== */
.input-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  padding-bottom: calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #ebedf0;
}

.input {
  flex: 1;
  min-width: 0;
  height: 38px;
  padding: 0 12px;
  border: none;
  border-radius: 19px;
  background: #f5f6f8;
  outline: none;
  font-size: 14px;
  color: #1f2329;
}

.input::placeholder {
  color: #c9cdd4;
}

.send-btn {
  flex-shrink: 0;
  height: 38px;
  padding: 0 18px;
  border: none;
  border-radius: 19px;
  background: #3a7afe;
  color: #fff;
  font-size: 14px;
}

.send-btn:disabled {
  background: #a0c4ff;
}

.stop-btn {
  background: #ff6b35;
}
</style>
