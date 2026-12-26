<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../api'
import { store } from '../store'
import ActivityBrowser from '../components/ActivityBrowser.vue'
import putuo from '../putuo.webp'
import minhang from '../minhang.webp'
import lingang from '../lingang.webp'
import CampusTabs from '../components/CampusTabs.vue'
import SearchFilterBar from '../components/SearchFilterBar.vue'
import AiRecommendationPanel from '../components/AiRecommendationPanel.vue'
import { matchesCampus } from '../campus'

const activities = ref([]), recommendations = ref([]), loading = ref(true), error = ref('')
const campus = ref('')
const banners = { 普陀: putuo, 闵行: minhang, 临港: lingang }
const defaults = () => ({ keyword:'', category:'', status:'', sort:'soon' })
const filters = ref(defaults())
const categories = computed(() => [...new Set(['文艺','学术','体育','志愿服务', ...activities.value.map(a => a.category)])])
const visible = computed(() => {
  const { keyword, category, status, sort } = filters.value
  const term = keyword.trim().toLowerCase()
  const rows = activities.value.filter(a => matchesCampus(a,campus.value) &&
    (!category || a.category === category) && (!status || a.status === status) &&
    [a.title, a.organizer].some(s => s.toLowerCase().includes(term)))
  if (sort === 'popular') rows.sort((a,b) => b.joinedCount - a.joinedCount)
  if (sort === 'latest') rows.sort((a,b) => b.startTime.localeCompare(a.startTime))
  return rows
})
const picks = computed(() => recommendations.value.filter(a => matchesCampus(a, campus.value)))
function joined(id) {
  for (const list of [activities.value, recommendations.value]) {
    const a = list.find(item => item.id === id)
    if (a && !a.joined) { a.joined = true; a.joinedCount++ }
  }
}
function clear() { filters.value = defaults(); campus.value = '' }
async function load() {
  loading.value = true
  error.value = ''
  try { activities.value = (await api.get('/activities')).data }
  catch(e) { error.value = e.message } finally { loading.value = false }
}
onMounted(async () => {
  await load()
  if (store.user?.role === 'STUDENT') {
    try { recommendations.value = (await api.get('/me/recommendations')).data } catch {}
  }
})
</script>
<template>
  <section class="spring-hero">
    <img v-for="(src, name) in banners" :key="name" class="campus-scene"
      :class="{ visible: campus === name, minhang: src === minhang, lingang: src === lingang }" :src="src" alt="" fetchpriority="low" />
    <div><h1>活动发现</h1><i aria-hidden="true"></i><p>在华师大，遇见感兴趣的事</p></div>
    <span v-for="n in 6" :key="n" aria-hidden="true" :style="{ '--n': n }"></span>
  </section>
  <section id="discover" class="spring-section" aria-label="活动一览">
    <div class="campus-tools">
      <CampusTabs v-model="campus" :items="activities" />
      <div>
        <select v-model="filters.status" aria-label="活动状态"><option value="">全部状态</option><option value="upcoming">即将开始</option><option value="ongoing">进行中</option><option value="ended">已结束</option></select>
        <select v-model="filters.sort" aria-label="活动排序"><option value="soon">时间最近</option><option value="popular">最受欢迎</option><option value="latest">时间最晚</option></select>
      </div>
    </div>
    <SearchFilterBar v-model="filters" :categories="categories" @search="$refs.browser?.selectFirst()" />
    <div v-if="loading" class="state">正在加载活动…</div>
    <div v-else-if="error" class="state error">{{ error }} <button class="button" @click="load">重新加载</button></div>
    <ActivityBrowser v-else-if="visible.length" ref="browser" :activities="visible" @joined="joined" />
    <div v-else class="state" role="status"><strong>暂无符合条件的活动</strong><button class="button secondary" @click="clear">清除筛选</button></div>
  </section>
  <section v-if="picks.length" class="spring-section">
    <h2>为你推荐</h2>
    <ActivityBrowser :activities="picks" @joined="joined" />
  </section>
  <AiRecommendationPanel :campus="campus" :activities="activities" @joined="joined" />
</template>
