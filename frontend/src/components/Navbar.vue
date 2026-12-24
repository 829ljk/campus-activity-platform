<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { store, setUser, notify } from '../store'
import api from '../api'
const router = useRouter()
const menuOpen = ref(false)
const theme = ref(localStorage.getItem('campus-theme') === 'light' ? 'light' : 'dark')
function toggleTheme() { theme.value = theme.value === 'dark' ? 'light' : 'dark'; localStorage.setItem('campus-theme', theme.value); document.documentElement.dataset.theme = theme.value }
async function logout() { try { await api.post('/auth/logout') } catch {} setUser(null); notify('已退出登录'); router.push('/') }
</script>

<template>
  <header class="navbar">
    <RouterLink to="/" class="brand" @click="menuOpen = false"><span class="brand-mark">拾</span><span>拾光校园<small>CAMPUS LIFE</small></span></RouterLink>
    <nav :class="{ 'nav-open': menuOpen }" aria-label="主导航">
      <RouterLink to="/" @click="menuOpen = false">活动发现</RouterLink>
      <RouterLink to="/calendar" @click="menuOpen = false">活动日历</RouterLink>
      <RouterLink v-if="store.user?.role === 'STUDENT'" to="/mine" @click="menuOpen = false">我的活动</RouterLink>
      <RouterLink v-if="store.user?.role === 'STUDENT'" to="/profile" @click="menuOpen = false">个人中心</RouterLink>
      <RouterLink v-if="store.user?.role === 'ADMIN'" to="/admin" @click="menuOpen = false">活动管理</RouterLink>
    </nav>
    <div class="nav-user">
      <button class="theme-toggle" type="button" :aria-label="theme === 'dark' ? '切换日间模式' : '切换夜间模式'" :title="theme === 'dark' ? '切换日间模式' : '切换夜间模式'" @click="toggleTheme">{{ theme === 'dark' ? '☀' : '☾' }}</button>
      <span v-if="store.user" class="user-badge">{{ store.user.role === 'ADMIN' ? '管理员' : '学生' }} · {{ store.user.name }}</span>
      <button v-if="store.user" class="link-button" @click="logout">退出</button>
      <RouterLink v-else to="/login" class="button small">登录 / 注册</RouterLink>
    </div>
    <button class="menu-toggle" type="button" :aria-expanded="menuOpen" aria-label="切换导航菜单" @click="menuOpen = !menuOpen"><span></span><span></span><span></span></button>
  </header>
</template>

