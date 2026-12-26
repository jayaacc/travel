<script setup>
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'

const router = useRouter()

const services = [
  { icon: 'star-o', label: '我的收藏', arrow: true },
  { icon: 'clock-o', label: '历史记录', arrow: true },
  { icon: 'setting-o', label: '设置', arrow: true },
]

const about = [
  { icon: 'friends-o', label: '关于我们', arrow: true },
  { icon: 'info-o', label: '版本信息', arrow: false, value: 'v1.0.0' },
]

function onItemTap(item) {
  if (item.label === '版本信息') {
    showToast('已是最新版本 v1.0.0')
    return
  }
  if (item.label === '设置') {
    showConfirmDialog({
      title: '设置',
      message: '功能入口（主题切换、消息通知等）占位，后续接入真实配置。',
      showCancelButton: false,
    })
    return
  }
  showToast(`${item.label} 功能开发中`)
}
</script>

<template>
  <div class="profile">
    <van-nav-bar
      title="我的"
      left-text="返回"
      left-arrow
      @click-left="router.back()"
    />

    <!-- 用户卡片 -->
    <section class="user-card">
      <div class="user-avatar">
        <van-icon name="user-o" />
      </div>
      <div class="user-info">
        <div class="user-name">游客</div>
        <div class="user-desc">欢迎使用智能旅游助手</div>
      </div>
    </section>

    <!-- 我的服务 -->
    <section class="group">
      <h2 class="group-title">我的服务</h2>
      <van-cell-group inset class="cell-group">
        <van-cell
          v-for="item in services"
          :key="item.label"
          :icon="item.icon"
          :title="item.label"
          is-link
          @click="onItemTap(item)"
        />
      </van-cell-group>
    </section>

    <!-- 关于 -->
    <section class="group">
      <h2 class="group-title">关于</h2>
      <van-cell-group inset class="cell-group">
        <van-cell
          v-for="item in about"
          :key="item.label"
          :icon="item.icon"
          :title="item.label"
          :value="item.value"
          :is-link="item.arrow"
          @click="onItemTap(item)"
        />
      </van-cell-group>
    </section>
  </div>
</template>

<style scoped>
.profile {
  text-align: left;
  background: #f2f3f5;
  min-height: 100%;
}

/* 用户卡片 */
.user-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 24px 20px;
  margin: 12px;
  border-radius: 14px;
  background: linear-gradient(135deg, #5b9eff 0%, #9fbeff 100%);
  color: #fff;
}

.user-avatar {
  flex-shrink: 0;
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.25);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32px;
  color: #fff;
}

.user-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.user-name {
  font-size: 20px;
  font-weight: 600;
}

.user-desc {
  font-size: 13px;
  opacity: 0.85;
}

/* 分组 */
.group {
  margin-top: 16px;
}

.group-title {
  padding: 0 20px 8px;
  margin: 0;
  font-size: 14px;
  color: #8f959e;
}

.cell-group {
  margin: 0 12px;
  border-radius: 14px;
  overflow: hidden;
  background: #fff;
}
</style>
