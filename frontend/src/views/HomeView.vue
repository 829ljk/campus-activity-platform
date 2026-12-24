<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../api'
import { store } from '../store'
import ActivityCard from '../components/ActivityCard.vue'
import SearchFilterBar from '../components/SearchFilterBar.vue'
import AiRecommendationPanel from '../components/AiRecommendationPanel.vue'

const activities = ref([]), recommendations = ref([]), loading = ref(true), error = ref('')
const filters = ref({ keyword:'', category:'', status:'', sort:'soon' })
const categories = ref(['文艺','科技','志愿服务','体育','就业','社团','公益','学术','交流'])
const featured = computed(() => activities.value.find(a => a.status === 'upcoming') || activities.value[0])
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
    <div class="hero-copy"><p class="eyebrow">EXPLORE YOUR CAMPUS</p><h1>好奇心出发，<br/><span>把校园过成故事。</span></h1><p>从一场讲座到一次志愿服务，发现值得参与的校园活动，和志同道合的人一起出发。</p><div class="hero-actions"><a href="#discover" class="button">探索活动 <span aria-hidden="true">↗</span></a><RouterLink to="/calendar" class="button secondary">查看活动日历</RouterLink></div><div class="hero-proof"><span class="proof-avatars" aria-hidden="true"><i>学</i><i>志</i><i>新</i></span><span>从这里开始，发现你的下一场精彩</span></div></div>
    <div class="hero-art" aria-label="校园活动精选">
      <div class="hero-feature" :style="featured ? { backgroundImage: `linear-gradient(180deg,rgba(14,19,42,.05),rgba(14,19,42,.82)),url(${featured.image})` } : {}"><span class="hero-feature-label">本周精选 · {{ featured?.category || '校园活动' }}</span><div><strong>{{ featured?.title || '发现你的校园活动' }}</strong><span>{{ featured?.location || '更多精彩，正在发生' }} <span aria-hidden="true">↗</span></span></div></div>
      <div class="hero-metric"><span>发现更多可能</span><strong>{{ activities.length }}<small>场活动</small></strong><span>从今天开始探索 ↗</span></div>
      <div class="hero-mini"><span class="hero-mini-icon" aria-hidden="true">✦</span><div><strong>你的校园计划</strong><span>探索 · 参与 · 记录</span></div></div>
    </div>
  </section>

  <AiRecommendationPanel />

  <section id="discover" class="section">
    <div v-reveal class="section-heading"><div><p class="eyebrow">DISCOVER</p><h2>发现适合你的活动</h2></div><p>搜索、筛选并按时间或热度排序</p></div>
    <div v-reveal="{ delay: .08 }"><SearchFilterBar v-model="filters" :categories="categories" @search="load" /></div>
    <div v-if="loading" class="state">正在加载活动...</div>
    <div v-else-if="error" class="state error"><p>{{ error }}</p><button class="button" @click="load">重新加载</button></div>
    <div v-else-if="!activities.length" class="state"><strong>没有找到符合条件的活动</strong><p>换一个关键词或清除筛选条件试试。</p><button class="button secondary" @click="filters={keyword:'',category:'',status:'',sort:'soon'};load()">清除筛选</button></div>
    <div v-else class="activity-grid"><ActivityCard v-for="a in activities" :key="a.id" :activity="a" /></div>
  </section>

  <section v-if="recommendations.length" class="section tinted">
    <div class="section-heading"><div><p class="eyebrow">FOR YOU</p><h2>根据你的报名偏好推荐</h2></div><p>优先匹配你参与较多的活动类别</p></div>
    <div class="activity-grid compact"><ActivityCard v-for="a in recommendations" :key="a.id" :activity="a" /></div>
  </section>
</template>
