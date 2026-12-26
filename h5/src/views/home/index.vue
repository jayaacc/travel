<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showFailToast } from 'vant'

const router = useRouter()

const destination = ref('北京')
const budget = ref('')
const days = ref('')

const hotCities = ['北京', '上海', '广州', '深圳', '成都', '杭州', '西安', '重庆']
const selectedCity = ref('北京')

const cities = [
  '北京', '上海', '广州', '深圳', '成都', '杭州', '西安', '重庆',
  '南京', '武汉', '苏州', '长沙', '天津', '郑州', '济南', '青岛',
  '大连', '沈阳', '哈尔滨', '长春', '福州', '厦门', '南昌', '合肥',
  '昆明', '贵阳', '南宁', '桂林', '海口', '三亚', '丽江', '大理',
  '兰州', '乌鲁木齐', '拉萨', '呼和浩特', '太原', '石家庄',
]

const cityColumns = cities.map((city) => ({ text: city, value: city }))

const showPicker = ref(false)
const pickerValue = ref([destination.value])

function openPicker() {
  pickerValue.value = [destination.value]
  showPicker.value = true
}

function onPickerConfirm({ selectedValues }) {
  const city = selectedValues[0]
  destination.value = city
  selectedCity.value = city
  showPicker.value = false
}

function selectCity(city) {
  selectedCity.value = city
  destination.value = city
}

function handlePlan() {
  if (!destination.value || !cities.includes(destination.value)) {
    showFailToast('请选择目的地')
    return
  }

  const budgetNum = Number(budget.value)
  if (budget.value === '' || Number.isNaN(budgetNum)) {
    showFailToast('请输入预算金额')
    return
  }
  if (!Number.isFinite(budgetNum) || budgetNum <= 0) {
    showFailToast('预算金额必须大于 0')
    return
  }
  if (budgetNum > 1000000) {
    showFailToast('预算金额过大，请调整')
    return
  }

  const daysNum = Number(days.value)
  if (days.value === '' || Number.isNaN(daysNum)) {
    showFailToast('请输入旅行天数')
    return
  }
  if (!Number.isFinite(daysNum) || !Number.isInteger(daysNum) || daysNum <= 0) {
    showFailToast('天数必须是正整数')
    return
  }
  if (daysNum > 365) {
    showFailToast('天数最多 365 天')
    return
  }

  router.push({
    name: 'Detail',
    query: {
      city: destination.value,
      budget: String(budgetNum),
      days: String(daysNum),
    },
  })
}
</script>

<template>
  <div class="home">
    <header class="home-header">智能旅游助手</header>

    <div class="home-body">
      <div class="notice">
        <van-icon name="info-o" class="notice-icon" />
        <span>基于 AI 的智能景点介绍与行程规划系统</span>
      </div>

      <section class="card">
        <h2 class="card-title">规划你的旅程</h2>

        <div class="field field-click" @click="openPicker">
          <span class="field-label">目的地</span>
          <span class="field-value">{{ destination }}</span>
          <span class="locate"><van-icon name="location" /></span>
        </div>

        <div class="field">
          <span class="field-label">预算(元)</span>
          <input
            v-model="budget"
            class="field-input"
            type="number"
            inputmode="decimal"
            placeholder="请输入预算金额"
          />
        </div>

        <div class="field">
          <span class="field-label">天数</span>
          <input
            v-model="days"
            class="field-input"
            type="number"
            inputmode="numeric"
            placeholder="请输入旅行天数"
          />
        </div>

        <van-button class="plan-btn" type="primary" block @click="handlePlan">开始规划</van-button>
      </section>

      <section class="card">
        <h2 class="card-title">快捷入口</h2>

        <div class="quick">
          <div class="quick-item" @click="router.push('/chat')">
            <van-icon name="chat-o" class="quick-icon" />
            <span class="quick-label">AI 对话</span>
          </div>
          <div class="quick-item" @click="router.push('/profile')">
            <van-icon name="user-o" class="quick-icon" />
            <span class="quick-label">我的</span>
          </div>
        </div>
      </section>

      <section class="card">
        <h2 class="card-title">热门目的地</h2>

        <div class="cities">
          <button
            v-for="city in hotCities"
            :key="city"
            class="city"
            :class="{ active: selectedCity === city }"
            @click="selectCity(city)"
          >
            {{ city }}
          </button>
        </div>
      </section>
    </div>

    <van-popup v-model:show="showPicker" position="bottom" round>
      <van-picker
        v-model="pickerValue"
        class="city-picker"
        title="选择目的地"
        :columns="cityColumns"
        cancel-button-text="取消"
        confirm-button-text="确定"
        @confirm="onPickerConfirm"
        @cancel="showPicker = false"
      />
    </van-popup>
  </div>
</template>

<style scoped>
.home {
  flex: 1;
  text-align: left;
  background: #f2f3f5;
}

.home-header {
  position: sticky;
  top: 0;
  z-index: 10;
  padding: calc(12px + env(safe-area-inset-top)) 16px 12px;
  background: #f7f8fa;
  border-bottom: 1px solid #ebedf0;
  font-size: 16px;
  font-weight: 600;
  color: #1f2329;
  text-align: center;
}

.home-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 12px;
}

.notice {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 12px;
  border-radius: 10px;
  background: #fdf6e3;
  color: #c9890b;
  font-size: 13px;
  line-height: 1.4;
}

.notice-icon {
  font-size: 15px;
}

.card {
  padding: 16px;
  border-radius: 14px;
  background: #fff;
}

.card-title {
  margin: 0 0 14px;
  font-size: 17px;
  font-weight: 600;
  color: #1f2329;
}

.field {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 44px;
  margin-bottom: 10px;
  padding: 0 12px;
  border-radius: 10px;
  background: #f6f7f9;
}

.field-label {
  flex: none;
  font-size: 14px;
  color: #4e5969;
}

.field-value {
  font-size: 14px;
  color: #1f2329;
}

.field-click {
  cursor: pointer;
}

.city-picker {
  padding-bottom: env(safe-area-inset-bottom);
}

.field-input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font: inherit;
  font-size: 14px;
  color: #1f2329;
}

.field-input::placeholder {
  color: #c9cdd4;
}

.locate {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  margin-left: auto;
  border-radius: 50%;
  background: #4b4f57;
  box-shadow: 0 0 0 5px rgba(75, 79, 87, 0.12);
  color: #fff;
  font-size: 14px;
}

.plan-btn {
  margin-top: 8px;
  height: 46px;
  border: none;
  border-radius: 999px;
  background: #3a7afe;
  font-size: 16px;
}

.quick {
  display: flex;
  border: 1px solid #eef0f3;
  border-radius: 10px;
  overflow: hidden;
}

.quick-item {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 18px 0;
}

.quick-item + .quick-item {
  border-left: 1px solid #eef0f3;
}

.quick-icon {
  font-size: 26px;
  color: #1f2329;
}

.quick-label {
  font-size: 13px;
  color: #4e5969;
}

.cities {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
}

.city {
  height: 38px;
  border: none;
  border-radius: 10px;
  background: #f5f6f8;
  font-size: 13px;
  color: #4e5969;
}

.city.active {
  background: #3a7afe;
  color: #fff;
}
</style>
