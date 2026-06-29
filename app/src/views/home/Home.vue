<script setup>
import { useMenuStore } from "@/stores/menu-store";
import { useReaderInfoStore } from "@/stores/reader-info";
import { useAuthStore } from "@/stores/auth";
import { useRoute, useRouter } from 'vue-router'
import { onMounted, ref, computed } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { getMenuService } from "@/api/menu";
// 引入借阅查询接口
import { queryReaderNotReturnBookService } from "@/api/borrow";

import {
  Fold, Expand, Collection, User, Notebook,
  ArrowRight, Reading, Timer, Warning
} from '@element-plus/icons-vue'

const menuStore = useMenuStore()
const readerStore = useReaderInfoStore()
const authStore = useAuthStore()
const router = useRouter()
const route = useRoute()

const menus = ref([])
const isCollapse = ref(false)
const activeMenu = computed(() => route.path)

// --- 读者模式数据 ---
const myBorrowList = ref([])
const isLoadingBooks = ref(false)

/**
 * 身份判定：adminRoles 为 0 是读者
 */
const isReader = computed(() => {
  return readerStore.readerInfo?.adminRoles === 0
})

/**
 * 获取管理员菜单 (已修复刷新报错问题)
 */
const getMenu = async () => {
  const info = readerStore.readerInfo;

  // 1. 数据未就绪或明确是读者，直接终止，不发请求
  if (!info || Number(info.adminRoles) === 0) {
    return;
  }

  try {
    const result = await getMenuService()
    menus.value = result.data
    menuStore.setMenus(result.data)
  } catch (e) {
    console.error("菜单加载异常:", e)
  }
}

/**
 * 获取当前读者的借阅列表 (已修复字段映射)
 */
const getMyBorrows = async () => {
  if (!isReader.value || !readerStore.readerInfo?.id) return;

  isLoadingBooks.value = true;
  try {
    const res = await queryReaderNotReturnBookService({
      readerId: readerStore.readerInfo.id,
      pageNum: 1,
      pageSize: 100 // 获取全部未还
    });

    if (res.code === 1 || res.code === 200) {
      // 核心修正：后端返回的是 borrows 列表
      myBorrowList.value = res.data.borrows || [];
    }
  } catch (e) {
    console.error("获取借阅列表失败", e);
  } finally {
    isLoadingBooks.value = false;
  }
}

const handleLogout = () => {
  ElMessageBox.confirm('确定要退出当前系统吗？', '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'info'
  }).then(() => {
    authStore.setToken('')
    readerStore.removeReaderInfo()
    router.push('/login')
  })
}

/**
 * 计算剩余天数/是否逾期
 * 参数: dateRetPlan (应还日期)
 */
const getDueStatus = (endTime) => {
  if (!endTime) return { text: '无期限', type: 'info' };
  const end = new Date(endTime).getTime();
  const now = new Date().getTime();
  // 计算相差天数
  const diffDays = Math.ceil((end - now) / (1000 * 60 * 60 * 24));

  if (diffDays < 0) {
    return { text: `逾期 ${Math.abs(diffDays)} 天`, type: 'danger' };
  } else {
    return { text: `剩余 ${diffDays} 天`, type: 'primary' };
  }
}

onMounted(() => {
  getMenu();
  if (isReader.value) {
    getMyBorrows();
  }
})
</script>

<template>
  <div class="main-wrapper" :class="{ 'reader-mode': isReader }">

    <template v-if="isReader">
      <div class="reader-header">
        <div class="minimal-logo">
          <el-icon><Notebook /></el-icon> 个人数字书斋
        </div>
        <div class="header-right">
          <el-dropdown trigger="click">
            <div class="reader-user">
              <div class="user-info-text">
                <span class="u-name">{{ readerStore.readerInfo?.name }}</span>
                <span class="u-dept">{{ readerStore.readerInfo?.department }}</span>
              </div>
              <el-avatar :size="36" class="reader-avatar" :src="readerStore.readerInfo?.photo">
                {{ readerStore.readerInfo?.name?.charAt(0).toUpperCase() }}
              </el-avatar>
            </div>
            <template #dropdown>
              <el-dropdown-menu class="clean-dropdown">
                <el-dropdown-item @click="router.push('/home/user/update-password')">修改密码</el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout" style="color: #f56c6c;">退出系统</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>

      <div class="book-stage">
        <div class="the-book">
          <div class="book-cover">
            <div class="book-spine"></div>
            <div class="book-content">

              <div class="book-top">
                <div class="icon-circle">
                  <el-icon><Reading /></el-icon>
                </div>
                <h2>正在阅读</h2>
                <div class="book-stats">
                  <span>当前借阅: <b style="color: #4f46e5; font-size: 16px;">{{ myBorrowList.length }}</b> 本</span>
                </div>
              </div>

              <div class="book-list-container">
                <div v-if="isLoadingBooks" class="loading-state">加载中...</div>

                <div v-else-if="myBorrowList.length > 0" class="borrow-scroll-area">
                  <div v-for="item in myBorrowList" :key="item.id" class="borrow-item">

                    <div class="book-info">
                      <div class="b-name" :title="item.book?.name">
                        {{ item.book ? item.book.name : '未知书名' }}
                      </div>
                      <div class="b-author">
                        {{ item.book ? item.book.author : '未知作者' }}
                      </div>
                    </div>

                    <div class="due-info">
                      <el-tag size="small" :type="getDueStatus(item.dateRetPlan).type" effect="plain">
                        {{ getDueStatus(item.dateRetPlan).text }}
                      </el-tag>
                    </div>
                  </div>
                </div>

                <div v-else class="empty-state">
                  <el-icon size="40" color="#e5e7eb"><Notebook /></el-icon>
                  <p>书桌空空如也<br>去图书馆借本书吧</p>
                </div>
              </div>

              <div class="book-footer">
                <p>Status: {{ readerStore.readerInfo?.status }}</p>
              </div>
            </div>
          </div>
          <div class="book-pages-layer-1"></div>
          <div class="book-pages-layer-2"></div>
        </div>
      </div>
    </template>

    <el-container v-else class="app-layout">
      <el-aside :width="isCollapse ? '64px' : '240px'" class="aside-nav">
        <div class="aside-inner">
          <div class="brand-box">
            <div class="brand-logo"><el-icon><Collection /></el-icon></div>
            <h2 v-show="!isCollapse">管理中心</h2>
          </div>
          <el-scrollbar>
            <el-menu router :default-active="activeMenu" :collapse="isCollapse" class="side-menu">
              <el-sub-menu v-for="menu in menus" :key="menu.path" :index="menu.path">
                <template #title>
                  <el-icon><Collection /></el-icon>
                  <span>{{ menu.name }}</span>
                </template>
                <el-menu-item v-for="child in menu.children" :key="child.path" :index="child.path">
                  {{ child.name }}
                </el-menu-item>
              </el-sub-menu>
            </el-menu>
          </el-scrollbar>
          <div class="collapse-toggle" @click="isCollapse = !isCollapse">
            <el-icon><Expand v-if="isCollapse" /><Fold v-else /></el-icon>
          </div>
        </div>
      </el-aside>

      <el-container class="main-container">
        <el-header class="top-header">
          <div class="header-content">
            <div class="breadcrumb-area">
              <span class="root-tag">ROOT</span>
              <el-icon class="sep-icon"><ArrowRight /></el-icon>
              <span class="current-tag">{{ route.name }}</span>
            </div>
            <div class="user-area">
              <el-dropdown trigger="click">
                <div class="user-profile">
                  <div class="user-meta">
                    <span class="user-name">{{ readerStore.readerInfo?.name }}</span>
                    <span class="user-status">在线</span>
                  </div>
                  <el-avatar :size="36" class="avatar-circle">
                    {{ readerStore.readerInfo?.name?.charAt(0).toUpperCase() }}
                  </el-avatar>
                </div>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item @click="router.push('/home/user/update-password')">账户设置</el-dropdown-item>
                    <el-dropdown-item divided @click="handleLogout" style="color: #ff4d4f;">退出登录</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </div>
        </el-header>

        <el-main class="content-body">
          <div class="page-container">
            <router-view v-slot="{ Component }">
              <transition name="page-fade" mode="out-in"><component :is="Component" /></transition>
            </router-view>
          </div>
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<style scoped>
/* 基础背景 */
.main-wrapper { width: 100vw; height: 100vh; background-color: #f9fafb; overflow: hidden; }

/* --- 读者模式专属 (清新书斋) --- */
.reader-mode {
  background-color: #f5f2eb;
  background-image:
      linear-gradient(90deg, rgba(0,0,0,0.02) 1px, transparent 1px),
      linear-gradient(rgba(0,0,0,0.02) 1px, transparent 1px);
  background-size: 20px 20px;
}

.reader-header { padding: 30px 60px; display: flex; justify-content: space-between; align-items: center; }
.minimal-logo { font-size: 20px; font-weight: 600; color: #5d5a52; display: flex; align-items: center; gap: 10px; }

.reader-user { display: flex; align-items: center; gap: 15px; cursor: pointer; }
.user-info-text { display: flex; flex-direction: column; align-items: flex-end; }
.u-name { font-weight: 600; color: #374151; font-size: 15px; }
.u-dept { font-size: 11px; color: #9ca3af; background: #eeebe3; padding: 1px 6px; border-radius: 4px; }
.reader-avatar { background-color: #4f46e5; border: 2px solid #fff; box-shadow: 0 2px 8px rgba(0,0,0,0.1); }

/* 书籍容器 */
.book-stage { height: calc(100vh - 120px); display: flex; align-items: center; justify-content: center; padding-bottom: 40px; }
.the-book { width: 440px; height: 620px; position: relative; }

.book-cover {
  width: 100%; height: 100%; background: #fff; border-radius: 4px 15px 15px 4px;
  display: flex; position: relative; z-index: 5; overflow: hidden;
  box-shadow: 15px 20px 40px rgba(0,0,0,0.08);
}
.book-spine { width: 32px; height: 100%; background: linear-gradient(to right, #4f46e5, #4338ca); flex-shrink: 0; }
.book-content { flex: 1; padding: 40px 30px; display: flex; flex-direction: column; justify-content: space-between; overflow: hidden; }

/* 书籍顶部 */
.book-top { text-align: center; margin-bottom: 20px; }
.icon-circle {
  width: 60px; height: 60px; background: #f5f3ff; color: #4f46e5;
  border-radius: 50%; display: flex; align-items: center; justify-content: center;
  margin: 0 auto 15px; font-size: 28px;
}
.book-top h2 { font-size: 22px; color: #1f2937; letter-spacing: 2px; margin: 0; }
.book-stats { margin-top: 8px; font-size: 13px; color: #9ca3af; }

/* --- 列表区域 --- */
.book-list-container {
  flex: 1;
  background: #fdfdfd;
  border-radius: 8px;
  border: 1px dashed #e5e7eb;
  padding: 10px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.borrow-scroll-area {
  flex: 1;
  overflow-y: auto;
  padding-right: 5px;
}
.borrow-scroll-area::-webkit-scrollbar { width: 4px; }
.borrow-scroll-area::-webkit-scrollbar-thumb { background: #e5e7eb; border-radius: 4px; }

.borrow-item {
  display: flex; justify-content: space-between; align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid #f3f4f6;
}
.borrow-item:last-child { border-bottom: none; }

.book-info { flex: 1; overflow: hidden; padding-right: 10px; }
.b-name { font-size: 14px; color: #374151; font-weight: 500; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.b-author { font-size: 12px; color: #9ca3af; margin-top: 2px; }
.due-info { flex-shrink: 0; }

.empty-state {
  height: 100%; display: flex; flex-direction: column; align-items: center; justify-content: center;
  color: #9ca3af; font-size: 13px; text-align: center;
}
.empty-state p { margin-top: 10px; line-height: 1.6; }

.book-footer { text-align: center; font-size: 11px; color: #e5e7eb; letter-spacing: 1px; margin-top: 20px; }

/* 纸张效果 */
.book-pages-layer-1 { position: absolute; top: 8px; right: -8px; width: 100%; height: calc(100% - 16px); background: #fff; border: 1px solid #e5e7eb; border-radius: 0 15px 15px 0; z-index: 3; }
.book-pages-layer-2 { position: absolute; top: 16px; right: -16px; width: 100%; height: calc(100% - 32px); background: #fff; border: 1px solid #e5e7eb; border-radius: 0 15px 15px 0; z-index: 1; }

/* --- 管理员模式样式 --- */
.app-layout { height: 100%; }
.aside-nav { background-color: #fff; border-right: 1px solid #e5e7eb; transition: width 0.3s cubic-bezier(0.4, 0, 0.2, 1); }
.aside-inner { height: 100%; display: flex; flex-direction: column; }
.brand-box { height: 80px; display: flex; align-items: center; padding: 0 24px; gap: 12px; }
.brand-logo { width: 32px; height: 32px; background-color: #4f46e5; color: #fff; border-radius: 8px; display: flex; align-items: center; justify-content: center; }
.side-menu { border: none !important; }
:deep(.el-menu-item) { margin: 4px 12px; border-radius: 8px; }
:deep(.el-menu-item.is-active) { background-color: #f3f4ff !important; color: #4f46e5 !important; font-weight: 500; }
.top-header { height: 64px !important; background: #fff; border-bottom: 1px solid #e5e7eb; padding: 0 24px; }
.header-content { height: 100%; display: flex; align-items: center; justify-content: space-between; }
.content-body { padding: 24px !important; }
.page-container { min-height: 100%; background: #fff; border-radius: 12px; border: 1px solid #e5e7eb; padding: 30px; }
.page-fade-enter-active, .page-fade-leave-active { transition: opacity 0.2s; }
.page-fade-enter-from, .page-fade-leave-to { opacity: 0; }
</style>
