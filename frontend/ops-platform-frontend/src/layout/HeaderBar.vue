<template>
  <div class="header-left">
    <span class="page-title">{{ pageTitle }}</span>
  </div>
  <div class="header-right">
    <el-dropdown @command="onCommand">
      <span class="user-info">
        <el-icon><UserFilled /></el-icon>
        <span class="username">{{ authStore.profile?.realName || authStore.profile?.username }}</span>
        <el-tag size="small" type="info" effect="plain" class="role-tag">{{ roleText }}</el-tag>
        <el-icon><ArrowDown /></el-icon>
      </span>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item command="logout">退出登录</el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const pageTitle = computed(() => (route.meta.title as string) || '首页')
const roleText = computed(() => {
  const map: Record<string, string> = { ADMIN: '管理员', MANAGER: '主管', ENGINEER: '工程师', VIEWER: '只读' }
  return (authStore.roles[0] && map[authStore.roles[0]]) || authStore.roles[0] || ''
})

function onCommand(cmd: string) {
  if (cmd === 'logout') {
    ElMessageBox.confirm('确定退出登录吗?', '提示', { type: 'warning' }).then(() => {
      authStore.logout()
      router.push('/login')
    }).catch(() => {})
  }
}
</script>

<style scoped>
.header-left { display: flex; align-items: center; }
.page-title { font-size: 16px; font-weight: 600; color: #303133; }
.header-right { display: flex; align-items: center; }
.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #303133;
}
.username { font-size: 14px; }
.role-tag { margin: 0 4px; }
</style>
