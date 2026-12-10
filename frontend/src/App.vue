<script setup>
import Navbar from './components/Navbar.vue'
import { store } from './store'
</script>

<template>
  <Navbar />
  <main><RouterView /></main>
  <Transition name="toast"><div v-if="store.toast" class="toast" :class="store.toast.type">{{ store.toast.message }}</div></Transition>
  <footer><strong>拾光校园</strong><span>发现活动，安排你的校园生活</span><small>JavaEE 课程项目</small></footer>
</template>
