<script setup>
import { ref } from "vue";
import { useAuthStore } from "@/stores/auth";
import { useReaderInfoStore } from "@/stores/reader-info";
import { ElMessage } from "element-plus";
import { User, Lock, Reading } from '@element-plus/icons-vue'
import { loginService } from "@/api/login";
import router from "@/router";

const accountId = ref('')
const password = ref('')
const isLoading = ref(false)
const authStore = useAuthStore()
const readerInfoStore = useReaderInfoStore()

const handleLogin = async () => {
  if (!accountId.value || !password.value) {
    return ElMessage.warning('请填写账号和密码')
  }
  if (isLoading.value) return

  isLoading.value = true
  try {
    const { data } = await loginService({
      accountId: accountId.value,
      password: password.value
    })
    authStore.setToken(data.token)
    readerInfoStore.setReaderInfo(data.reader)
    ElMessage.success('欢迎进入知识殿堂')
    await router.push('/home')
  } catch (e) {
    ElMessage.error('账号或密码错误')
  } finally {
    isLoading.value = false
  }
}
</script>

<template>
  <div class="login-wrapper">
    <div class="liquid-bg">
      <div class="blob blob-1"></div>
      <div class="blob blob-2"></div>
      <div class="blob blob-3"></div>
      <div class="blob blob-4"></div>
    </div>

    <div class="glass-card">
      <div class="login-content">
        <div class="brand">
          <div class="icon-box">
            <el-icon><Reading /></el-icon>
          </div>
          <h1>LIB-SYSTEM</h1>
          <p>智慧图书管理平台</p>
        </div>

        <el-form class="custom-form">
          <div class="input-group">
            <label>Account</label>
            <el-input
                v-model="accountId"
                :prefix-icon="User"
                placeholder="请输入借阅卡号"
            />
          </div>
          <div class="input-group">
            <label>Password</label>
            <el-input
                v-model="password"
                type="password"
                :prefix-icon="Lock"
                placeholder="请输入登录密码"
                show-password
                @keyup.enter="handleLogin"
            />
          </div>

          <button class="submit-btn" :class="{ 'is-loading': isLoading }" @click.prevent="handleLogin">
            <span v-if="!isLoading">SIGN IN</span>
            <span v-else>认证中...</span>
          </button>
        </el-form>

        <div class="glass-footer">
          <span>&copy; 2025 Intelligent Library Architecture</span>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* 1. 基础容器与动态液态背景 */
.login-wrapper {
  position: relative;
  width: 100vw;
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #e0e5ec; /* 浅色底色 */
  overflow: hidden;
}

.liquid-bg {
  position: absolute;
  width: 100%;
  height: 100%;
  z-index: 1;
  background: #f0f2f5;
  filter: blur(80px); /* 关键：大像素模糊形成液态感 */
}

.blob {
  position: absolute;
  border-radius: 50%;
  opacity: 0.6;
  animation: move 20s infinite alternate;
}

.blob-1 {
  width: 500px;
  height: 500px;
  background: #4facfe;
  left: -100px;
  top: -100px;
}

.blob-2 {
  width: 600px;
  height: 600px;
  background: #00f2fe;
  right: -100px;
  bottom: -100px;
  animation-duration: 25s;
}

.blob-3 {
  width: 400px;
  height: 400px;
  background: #764ba2;
  left: 30%;
  top: 20%;
  animation-duration: 15s;
}

.blob-4 {
  width: 450px;
  height: 450px;
  background: #667eea;
  right: 20%;
  top: 10%;
  animation-delay: -5s;
}

@keyframes move {
  from { transform: translate(0, 0) scale(1); }
  to { transform: translate(100px, 50px) scale(1.2); }
}

/* 2. 磨砂玻璃卡片核心样式 */
.glass-card {
  position: relative;
  z-index: 10;
  width: 420px;
  padding: 50px 40px;
  /* 磨砂效果关键属性 */
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(25px);
  -webkit-backdrop-filter: blur(25px);

  border: 1px solid rgba(255, 255, 255, 0.5);
  border-radius: 30px;
  box-shadow: 0 25px 50px rgba(0, 0, 0, 0.1);
}

.brand {
  text-align: center;
  margin-bottom: 40px;
}

.icon-box {
  width: 60px;
  height: 60px;
  background: white;
  border-radius: 15px;
  display: flex;
  justify-content: center;
  align-items: center;
  margin: 0 auto 15px;
  font-size: 30px;
  color: #667eea;
  box-shadow: 0 10px 20px rgba(0,0,0,0.05);
}

.brand h1 {
  font-size: 28px;
  color: #1a1a1a;
  margin: 0;
  letter-spacing: 3px;
  font-weight: 800;
}

.brand p {
  font-size: 13px;
  color: #666;
  margin-top: 5px;
  letter-spacing: 1px;
}

/* 3. 表单美化 */
.input-group {
  margin-bottom: 25px;
}

.input-group label {
  display: block;
  font-size: 12px;
  font-weight: bold;
  color: #444;
  margin-bottom: 8px;
  margin-left: 5px;
  text-transform: uppercase;
}

:deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.6) !important;
  border: none !important;
  box-shadow: none !important;
  border-radius: 12px;
  height: 48px;
  padding: 0 15px;
  transition: all 0.3s;
}

:deep(.el-input__wrapper.is-focus) {
  background: rgba(255, 255, 255, 0.9) !important;
  box-shadow: 0 0 0 1px #667eea !important;
}

/* 4. 按钮样式 */
.submit-btn {
  width: 100%;
  height: 50px;
  margin-top: 10px;
  border: none;
  border-radius: 15px;
  background: #1a1a1a;
  color: white;
  font-weight: bold;
  letter-spacing: 2px;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.175, 0.885, 0.32, 1.275);
}

.submit-btn:hover {
  background: #333;
  transform: translateY(-3px);
  box-shadow: 0 15px 30px rgba(0,0,0,0.2);
}

.submit-btn:active {
  transform: translateY(0);
}

.glass-footer {
  text-align: center;
  margin-top: 40px;
  font-size: 11px;
  color: #777;
}
</style>
