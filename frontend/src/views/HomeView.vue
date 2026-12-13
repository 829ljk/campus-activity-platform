<script setup>
import { ref, onMounted } from 'vue'
import api from '../api'
import { store } from '../store'
import ActivityCard from '../components/ActivityCard.vue'
import SearchFilterBar from '../components/SearchFilterBar.vue'

const activities = ref([]), recommendations = ref([]), loading = ref(true), error = ref('')
const filters = ref({ keyword:'', category:'', status:'', sort:'soon' })
const categories = ref(['文艺','科技','志愿服务','体育','就业','社团','公益','学术','交流'])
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
  <section class="hero">
    <div><p class="eyebrow">CAMPUS MOMENTS</p><h1>让每一次校园相遇<br/>都值得期待</h1><p>发现讲座、比赛、志愿服务与社团活动，把感兴趣的日程收进个人计划。</p><div class="hero-actions"><a href="#discover" class="button">浏览活动</a><RouterLink to="/calendar" class="button secondary">查看日历</RouterLink></div></div>
    <div class="hero-art"><div class="sun"></div><div class="poster"><span>校园活动</span><strong>{{ activities.length }}</strong><small>场活动等你探索</small></div></div>
  </section>

  <section id="discover" class="section">
    <div class="section-heading"><div><p class="eyebrow">DISCOVER</p><h2>发现适合你的活动</h2></div><p>搜索、筛选并按时间或热度排序</p></div>
    <SearchFilterBar v-model="filters" :categories="categories" @search="load" />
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

