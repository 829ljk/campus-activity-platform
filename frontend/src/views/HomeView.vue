<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../api'
import { store } from '../store'
import ActivityCard from '../components/ActivityCard.vue'
import SearchFilterBar from '../components/SearchFilterBar.vue'
import AiRecommendationPanel from '../components/AiRecommendationPanel.vue'
import { prefersReducedMotion } from '../motion'

const activities = ref([]), recommendations = ref([]), loading = ref(true), error = ref('')
const filters = ref({ keyword:'', category:'', status:'', sort:'soon' })
const categories = ref(['文艺','科技','志愿服务','体育','就业','社团','公益','学术','交流'])
const featured = computed(() => activities.value.find(a => a.status === 'upcoming') || activities.value[0])
async function chooseCategory(category) {
  filters.value = { ...filters.value, category }
  await load()
  document.getElementById('discover')?.scrollIntoView({ behavior: prefersReducedMotion() ? 'auto' : 'smooth' })
}
async function load() {
  loading.value = true; error.value = ''
  try {
    activities.value = (await api.get('/activities',{params:filters.value})).data
    categories.value = [...new Set([...categories.value, ...activities.value.map(a => a.category)])]
  }
  catch(e) { error.value = e.message } finally { loading.value = false }
}
onMounted(async () => { load(); if(store.user) try { recommendations.value=(await api.get('/me/recommendations')).data } catch {} })
</script>

<template>
  <section v-reveal="{ y: 12 }" class="hero">
    <div class="hero-copy"><h1>让每一天的校园生活<br/><span>都有值得期待的事</span></h1><p>从讲座、社团到志愿服务，在这里找到下一场想参加的活动。</p><div class="hero-actions"><a href="#discover" class="button">探索活动 <span aria-hidden="true">↗</span></a><RouterLink to="/calendar" class="button secondary">查看日历</RouterLink></div></div>
  </section>

  <section class="section category-section" aria-labelledby="category-title">
    <div class="section-heading"><h2 id="category-title">从兴趣出发，<span>找到你的活动</span></h2><p>选择感兴趣的类别，直接查看对应活动。</p></div>
    <div class="category-grid"><button v-for="(category, index) in categories.slice(0, 8)" :key="category" type="button" @click="chooseCategory(category)"><small>{{ String(index + 1).padStart(2, '0') }}</small><strong>{{ category }}</strong><span aria-hidden="true">↗</span></button></div>
  </section>

  <section v-if="featured" class="section featured-section" aria-label="最近活动">
    <RouterLink :to="`/activities/${featured.id}`" class="featured-link"><img :src="featured.image" :alt="featured.title" /><div><span>最近活动 · {{ featured.category }}</span><h2>{{ featured.title }}</h2><p>{{ featured.location }}</p><strong>查看活动详情 ↗</strong></div></RouterLink>
  </section>

  <AiRecommendationPanel />

  <section id="discover" class="section">
    <div v-reveal class="section-heading"><div><h2>活动一览</h2></div><p>搜索、筛选并按时间或热度排序</p></div>
    <div v-reveal="{ delay: .08 }"><SearchFilterBar v-model="filters" :categories="categories" @search="load" /></div>
    <div v-if="loading" class="state">正在加载活动...</div>
    <div v-else-if="error" class="state error"><p>{{ error }}</p><button class="button" @click="load">重新加载</button></div>
    <div v-else-if="!activities.length" class="state"><strong>没有找到符合条件的活动</strong><p>换一个关键词或清除筛选条件试试。</p><button class="button secondary" @click="filters={keyword:'',category:'',status:'',sort:'soon'};load()">清除筛选</button></div>
    <div v-else class="activity-grid"><ActivityCard v-for="a in activities" :key="a.id" :activity="a" /></div>
  </section>

  <section v-if="recommendations.length" class="section tinted">
    <div class="section-heading"><div><h2>为你推荐</h2></div><p>根据你的报名偏好匹配活动类别</p></div>
    <div class="activity-grid compact"><ActivityCard v-for="a in recommendations" :key="a.id" :activity="a" /></div>
  </section>
</template>
