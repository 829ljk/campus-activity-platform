<script setup>
import Navbar from './components/Navbar.vue'
import { store } from './store'
import { gsap } from 'gsap'
import { prefersReducedMotion } from './motion'

function enter(el, done) {
  if (prefersReducedMotion()) return done()
  gsap.fromTo(el, { autoAlpha: 0, y: 20, scale: .985, filter: 'blur(7px)' },
    { autoAlpha: 1, y: 0, scale: 1, filter: 'blur(0px)', duration: .52, ease: 'power3.out', onComplete: done })
}
function leave(el, done) {
  if (prefersReducedMotion()) return done()
  gsap.to(el, { autoAlpha: 0, y: -8, scale: .99, duration: .19, ease: 'power2.in', onComplete: done })
}
</script>

<template>
  <Navbar />
  <main><RouterView v-slot="{ Component, route }"><Transition mode="out-in" :css="false" @enter="enter" @leave="leave"><div :key="route.fullPath" class="route-page"><component :is="Component" /></div></Transition></RouterView></main>
  <Transition name="toast"><div v-if="store.toast" class="toast" :class="store.toast.type">{{ store.toast.message }}</div></Transition>
  <footer><strong>拾光校园</strong><span>发现活动，安排你的校园生活</span><small>JavaEE 课程项目</small></footer>
</template>
