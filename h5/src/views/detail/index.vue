<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showFailToast } from 'vant'

const route = useRoute()
const router = useRouter()

const city = computed(() => route.query.city || '')
const budget = computed(() => Number(route.query.budget) || 0)
const days = computed(() => Number(route.query.days) || 1)

const loading = ref(true)
const errorMsg = ref('')
const plan = ref(null)
const collapseActive = ref([])

const BUDGET_LABELS = {
  accommodation: '住宿',
  food: '餐饮',
  transportation: '交通',
  tickets: '门票',
  other: '其他',
}

const summaryCity = computed(() => plan.value?.city || city.value)
const summaryDays = computed(() => plan.value?.days || days.value)
const summaryBudget = computed(() => plan.value?.totalBudget ?? budget.value)

const itinerary = computed(() =>
  (plan.value?.dailyItinerary || []).map((item, index) => ({
    day: item.day ?? index + 1,
    sections: [
      { label: '上午', theme: 'morning', ...toSection(item.morning) },
      { label: '下午', theme: 'afternoon', ...toSection(item.afternoon) },
      { label: '晚上', theme: 'evening', ...toSection(item.evening) },
    ].filter((section) => section.title),
  })),
)

const budgetDetail = computed(() => {
  const breakdown = plan.value?.budgetBreakdown || {}
  return Object.entries(BUDGET_LABELS)
    .filter(([key]) => breakdown[key])
    .map(([key, label]) => ({
      label,
      text: String(breakdown[key]).replace(new RegExp(`^${label}[：:]\\s*`), ''),
    }))
})

const tips = computed(() => plan.value?.tips || [])

function toSection(section) {
  return {
    title: section?.spot || '',
    duration: section?.duration || '',
    price: section?.ticket || '',
    transport: section?.transportation || '',
    desc: section?.description || '',
  }
}

async function fetchPlan() {
  loading.value = true
  errorMsg.value = ''

  try {
    const response = await fetch('/api/travel/recommend', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        city: city.value,
        budget: budget.value,
        days: days.value,
      }),
    })
    const result = await response.json()

    if (!response.ok || !result.success) {
      throw new Error(result.msg || '行程生成失败')
    }

    plan.value = result.data
    // 默认展开第一天
    collapseActive.value = [0]
  } catch (e) {
    errorMsg.value = e.message || '网络异常，请稍后重试'
  } finally {
    loading.value = false
  }
}

function retry() {
  fetchPlan()
}

function handleConsult() {
  router.push({ name: 'Chat' })
}

onMounted(fetchPlan)
</script>

<template>
  <div class="detail">
    <van-nav-bar
      :title="`${summaryCity}行程规划`"
      left-text="返回"
      left-arrow
      @click-left="router.back()"
    />

    <!-- 接口获取中 -->
    <div v-if="loading" class="loading-wrap">
      <van-loading size="36px" color="#969799" />
      <div class="loading-text">正在生成旅游规划...</div>
      <div class="loading-hint">AI 生成约需 10-30 秒，请稍候</div>
    </div>

    <!-- 接口失败 -->
    <div v-else-if="errorMsg" class="error-wrap">
      <van-icon name="warning-o" class="error-icon" />
      <div class="error-text">{{ errorMsg }}</div>
      <van-button class="retry-btn" type="primary" round @click="retry">重新生成</van-button>
    </div>

    <!-- 接口获取后 -->
    <div v-else class="detail-body">
      <!-- 顶部摘要 -->
      <section class="summary-card">
        <div class="summary-main">
          <span class="summary-title">{{ summaryCity }}·{{ summaryDays }}天行程</span>
          <span class="summary-budget">预算：{{ summaryBudget }}元</span>
        </div>
      </section>

      <!-- 行程列表 -->
      <van-collapse v-model="collapseActive" class="day-collapse">
        <van-collapse-item
          v-for="item in itinerary"
          :key="item.day"
          :name="item.day - 1"
          :title="`第${item.day}天`"
        >
          <div v-for="(sec, idx) in item.sections" :key="idx" class="section">
            <div class="section-label" :class="sec.theme">{{ sec.label }}</div>
            <div class="attraction-title">{{ sec.title }}</div>
            <div class="meta">
              <span v-if="sec.duration" class="meta-item">
                <van-icon name="clock-o" />
                {{ sec.duration }}
              </span>
              <span v-if="sec.price" class="meta-item">
                <van-icon name="gold-coin-o" />
                {{ sec.price }}
              </span>
            </div>
            <div v-if="sec.transport" class="transport">
              <van-icon name="guide-o" />
              {{ sec.transport }}
            </div>
            <p v-if="sec.desc" class="desc">{{ sec.desc }}</p>
          </div>
        </van-collapse-item>
      </van-collapse>

      <!-- 预算明细 -->
      <section v-if="budgetDetail.length" class="card">
        <h2 class="card-title">预算明细</h2>
        <div class="budget-list">
          <div v-for="row in budgetDetail" :key="row.label" class="budget-row">
            <span class="budget-label">{{ row.label }}</span>
            <span class="budget-value">{{ row.text }}</span>
          </div>
          <div class="budget-row total">
            <span class="budget-label">总计</span>
            <span class="total-amount">¥{{ summaryBudget }}</span>
          </div>
        </div>
      </section>

      <!-- 温馨提示 -->
      <section v-if="tips.length" class="card">
        <h2 class="card-title">温馨提示</h2>
        <ul class="tips">
          <li v-for="(tip, idx) in tips" :key="idx">{{ tip }}</li>
        </ul>
      </section>

      <div class="bottom-action">
        <van-button class="consult-btn" type="primary" block @click="handleConsult">
          咨询 AI 助手
        </van-button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.detail {
  flex: 1;
  text-align: left;
  background: #f2f3f5;
  padding-bottom: env(safe-area-inset-bottom);
}

/* ========== 加载中 ========== */
.loading-wrap {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  min-height: 60vh;
}

.loading-text {
  font-size: 14px;
  color: #969799;
}

.loading-hint {
  font-size: 12px;
  color: #c9cdd4;
}

/* ========== 失败态 ========== */
.error-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
  padding: 80px 32px 0;
}

.error-icon {
  font-size: 40px;
  color: #ff976a;
}

.error-text {
  font-size: 14px;
  line-height: 1.6;
  color: #646566;
  text-align: center;
}

.retry-btn {
  width: 140px;
  height: 40px;
  border: none;
  background: #3a7afe;
}

/* ========== 主体 ========== */
.detail-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 12px;
}

/* 顶部摘要 */
.summary-card {
  padding: 16px;
  border-radius: 14px;
  background: #fff;
}

.summary-main {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
}

.summary-title {
  font-size: 17px;
  font-weight: 600;
  color: #1f2329;
  white-space: nowrap;
}

.summary-budget {
  font-size: 14px;
  line-height: 1.6;
  color: #ff6b35;
  word-break: break-word;
}

/* 行程折叠 */
.day-collapse {
  border-radius: 14px;
  overflow: hidden;
  background: #fff;
}

.day-collapse :deep(.van-cell),
.day-collapse :deep(.van-collapse-item__content) {
  padding-right: 16px;
  padding-left: 16px;
}

.day-collapse :deep(.van-cell__title) {
  font-size: 15px;
  font-weight: 500;
  color: #1f2329;
}

.section {
  padding: 12px 0 14px;
  border-top: 1px solid #f2f3f5;
}

.section:first-child {
  padding-top: 0;
  border-top: none;
}

.section-label {
  display: inline-block;
  padding: 2px 10px;
  margin-bottom: 8px;
  border-radius: 4px;
  font-size: 12px;
  line-height: 18px;
}

.section-label.morning {
  background: #fff5e6;
  color: #f08a1e;
}

.section-label.afternoon {
  background: #e8f4ff;
  color: #1989fa;
}

.section-label.evening {
  background: #eef0ff;
  color: #6465f6;
}

.attraction-title {
  margin-bottom: 8px;
  font-size: 15px;
  font-weight: 600;
  color: #1f2329;
}

.meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-bottom: 6px;
  font-size: 12px;
  color: #646566;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.meta-item :deep(.van-icon) {
  font-size: 13px;
}

.transport {
  display: flex;
  align-items: flex-start;
  gap: 4px;
  margin-bottom: 8px;
  font-size: 12px;
  line-height: 1.6;
  color: #646566;
}

.transport :deep(.van-icon) {
  margin-top: 3px;
  font-size: 13px;
}

.desc {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: #4e5969;
}

/* 卡片公共 */
.card {
  padding: 16px;
  border-radius: 14px;
  background: #fff;
}

.card-title {
  margin: 0 0 14px;
  font-size: 16px;
  font-weight: 600;
  color: #1f2329;
}

/* 预算明细 */
.budget-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.budget-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  font-size: 13px;
  line-height: 1.6;
  color: #4e5969;
}

.budget-label {
  flex-shrink: 0;
  width: 40px;
  color: #1f2329;
  white-space: nowrap;
}

.budget-value {
  flex: 1;
  min-width: 0;
  text-align: left;
  word-break: break-word;
}

.budget-row.total {
  padding-top: 12px;
  border-top: 1px solid #f2f3f5;
  font-size: 14px;
  font-weight: 500;
  color: #1f2329;
}

.budget-row.total .budget-label {
  width: auto;
}

.total-amount {
  flex: 1;
  min-width: 0;
  color: #ff6b35;
  font-weight: 600;
  text-align: left;
  word-break: break-word;
}

/* 温馨提示 */
.tips {
  padding-left: 18px;
  margin: 0;
  font-size: 13px;
  line-height: 1.8;
  color: #4e5969;
}

.tips li {
  margin-bottom: 6px;
}

/* 底部按钮 */
.bottom-action {
  padding: 4px 4px 16px;
}

.consult-btn {
  height: 46px;
  border: none;
  border-radius: 999px;
  background: #3a7afe;
  font-size: 16px;
}
</style>
