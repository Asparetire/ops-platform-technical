<template>
  <div class="login-container">
    <div class="login-card">
      <div class="login-title">
        <el-icon :size="28" color="#409eff"><Monitor /></el-icon>
        <h2>企业级设备运维与智能告警平台</h2>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="onLogin">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" :prefix-icon="User" size="large" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" :prefix-icon="Lock" size="large" @keyup.enter="onLogin" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="onLogin">登 录</el-button>
        </el-form-item>
      </el-form>
      <div class="demo-accounts">
        <div class="demo-title">演示账号(密码均为 123456)</div>
        <el-space wrap>
          <el-tag v-for="a in accounts" :key="a.u" class="demo-tag" @click="quick(a.u)">点击填充 {{ a.u }} / {{ a.r }}</el-tag>
        </el-space>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ username: 'admin', password: '123456' })
const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}
const accounts = [
  { u: 'admin', r: '管理员' },
  { u: 'manager', r: '主管' },
  { u: 'engineer', r: '工程师' },
  { u: 'viewer', r: '只读' }
]

function quick(u: string) {
  form.username = u
  form.password = '123456'
}

async function onLogin() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      await authStore.login(form.username, form.password)
      ElMessage.success('登录成功')
      const redirect = (route.query.redirect as string) || '/dashboard'
      router.push(redirect)
    } catch {
      // 错误已在拦截器提示
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.login-container {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1e3c72 0%, #2a5298 100%);
}
.login-card {
  width: 420px;
  padding: 36px 32px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
}
.login-title {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 28px;
}
.login-title h2 {
  font-size: 18px;
  margin: 0;
  color: #303133;
}
.demo-accounts {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px dashed #e6e6e6;
}
.demo-title {
  font-size: 12px;
  color: #909399;
  margin-bottom: 10px;
}
.demo-tag {
  cursor: pointer;
}
</style>
