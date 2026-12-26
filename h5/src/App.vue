<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()

const pathToName = {
  '/': 'home',
  '/chat': 'chat',
  '/profile': 'profile',
}

const showTabbar = computed(() => !!pathToName[route.path])

const active = ref(pathToName[route.path] || 'home')

watch(
  () => route.path,
  (path) => {
    if (pathToName[path]) {
      active.value = pathToName[path]
    }
  }
)
</script>

<template>
  <div class="app-container">
    <router-view v-slot="{ Component }">
      <component :is="Component" class="page" />
    </router-view>
    <van-tabbar v-if="showTabbar" router v-model="active">
    <van-tabbar-item name="home" to="/" icon="home-o">首页</van-tabbar-item>
    <van-tabbar-item name="chat" to="/chat" icon="chat-o">对话</van-tabbar-item>
    <van-tabbar-item name="profile" to="/profile" icon="manager-o">我的</van-tabbar-item>
  </van-tabbar>
  </div>
</template>

<style scoped>
.app-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #f2f3f5;
}

.page {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
}

/* 让 tabbar 参与 flex 布局，而不是 fixed 脱离文档流 */
.app-container :deep(.van-tabbar) {
  position: static;
  flex-shrink: 0;
}
</style>
