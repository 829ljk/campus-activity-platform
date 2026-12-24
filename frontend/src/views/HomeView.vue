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
    <div class="hero-copy"><span class="hero-index">拾光校园 / 活动发现</span><h1>今天的校园，<br/><span>有什么值得去？</span></h1><p>讲座、演出、志愿服务与社团活动，找到你想参与的那一场。</p><div class="hero-actions"><a href="#discover" class="button">浏览活动</a><RouterLink to="/calendar" class="button secondary">按日期查看</RouterLink></div><div class="hero-proof">活动由平台管理员发布 · 可按类别和时间筛选</div></div>
    <div class="hero-art" aria-label="校园活动精选">
      <div class="hero-feature" :style="featured?.image ? { backgroundImage: `linear-gradient(180deg,rgba(4,15,31,.06),rgba(4,15,31,.88)),url(${featured.image})` } : {}"><span class="hero-feature-label">最近活动 · {{ featured?.category || '校园活动' }}</span><div><strong>{{ featured?.title || '活动正在更新' }}</strong><span>{{ featured?.location || '浏览下方活动列表' }}</span><RouterLink v-if="featured" :to="`/activities/${featured.id}`" class="feature-link">查看活动详情 <span aria-hidden="true">→</span></RouterLink></div></div>
    </div>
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
