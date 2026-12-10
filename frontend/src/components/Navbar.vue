<script setup>
import { useRouter } from 'vue-router'
import { store, setUser, notify } from '../store'
const router = useRouter()
function logout() { setUser(null); notify('已退出登录'); router.push('/') }
</script>

<template>
  <header class="navbar">
    <RouterLink to="/" class="brand"><span class="brand-mark">拾</span><span>拾光校园</span></RouterLink>
    <nav>
      <RouterLink to="/">活动发现</RouterLink>
      <RouterLink to="/calendar">活动日历</RouterLink>
      <RouterLink v-if="store.user" to="/mine">我的活动</RouterLink>
      <RouterLink v-if="store.user" to="/profile">个人中心</RouterLink>
    </nav>
    <div class="nav-user">
      <span v-if="store.user">你好，{{ store.user.name }}</span>
      <button v-if="store.user" class="link-button" @click="logout">退出</button>
      <RouterLink v-else to="/login" class="button small">登录 / 注册</RouterLink>
    </div>
  </header>
</template>

