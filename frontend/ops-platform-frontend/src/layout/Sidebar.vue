<template>
  <div class="logo">
    <el-icon :size="22"><Monitor /></el-icon>
    <span class="logo-text">设备运维平台</span>
  </div>
  <el-menu
    :default-active="activeMenu"
    router
    background-color="#001529"
    text-color="#b7c3d3"
    active-text-color="#fff"
    class="side-menu"
  >
    <template v-for="item in menuItems" :key="item.path">
      <el-menu-item :index="item.path">
        <el-icon><component :is="item.icon" /></el-icon>
        <span>{{ item.title }}</span>
      </el-menu-item>
    </template>
  </el-menu>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import router from '@/router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const authStore = useAuthStore()

interface MenuItem { path: string; title: string; icon: string }

const menuItems = computed<MenuItem[]>(() => {
  const root = router.options.routes.find(r => r.path === '/')
  if (!root || !root.children) return []
  return root.children
    .filter(c => !c.meta?.hidden && c.meta?.title)
    .filter(c => {
      const perm = c.meta?.permission as string | undefined
      if (!perm) return true
      return authStore.hasPermission(perm)
    })
    .map(c => ({
      path: '/' + c.path,
      title: c.meta!.title as string,
      icon: (c.meta!.icon as string) || 'Menu'
    }))
})

const activeMenu = computed(() => route.path)
</script>

<style scoped>
.logo {
  height: 60px;
  display: flex;
  align-items: center;
  gap: 10px;
  color: #fff;
  padding: 0 20px;
  font-size: 16px;
  font-weight: 600;
  border-bottom: 1px solid #1f2d3d;
}
.side-menu {
  border-right: none;
}
</style>
