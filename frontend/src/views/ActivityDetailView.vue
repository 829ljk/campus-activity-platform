<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api from '../api'
import { store, notify } from '../store'
const activity=ref(null), loading=ref(true), error=ref(''), busy=ref(false)
const route=useRoute(), router=useRouter()
const dateText=v=>new Intl.DateTimeFormat('zh-CN',{dateStyle:'full',timeStyle:'short'}).format(new Date(v))
async function load(){try{activity.value=(await api.get(`/activities/${route.params.id}`)).data}catch(e){error.value=e.message}finally{loading.value=false}}
async function toggle(){ if(!store.user)return router.push(`/login?redirect=${encodeURIComponent(route.fullPath)}`); busy.value=true; try{const {data}=activity.value.joined?await api.delete(`/activities/${activity.value.id}/join`):await api.post(`/activities/${activity.value.id}/join`);notify(data.message);await load()}catch(e){notify(e.message,'error')}finally{busy.value=false} }
onMounted(load)
</script>

<template>
  <div v-if="loading" class="state page-state">正在加载活动详情...</div>
  <div v-else-if="error" class="state page-state error">{{ error }}</div>
  <template v-else>
    <section class="detail-hero" :style="{backgroundImage:`linear-gradient(90deg,rgba(20,27,24,.93),rgba(20,27,24,.35)),url(${activity.image})`}">
      <div><RouterLink to="/" class="back-link">← 返回活动列表</RouterLink><span class="detail-category">{{ activity.category }}</span><h1>{{ activity.title }}</h1><p>{{ activity.description }}</p></div>
    </section>
    <section class="detail-layout section">
      <article class="detail-main"><h2>活动介绍</h2><p>{{ activity.description }}</p><h2>活动信息</h2><dl class="info-list"><div><dt>开始时间</dt><dd>{{ dateText(activity.startTime) }}</dd></div><div><dt>结束时间</dt><dd>{{ dateText(activity.endTime) }}</dd></div><div><dt>活动地点</dt><dd>{{ activity.location }}</dd></div><div><dt>主办单位</dt><dd>{{ activity.organizer }}</dd></div><div><dt>面向学院</dt><dd>{{ activity.college }}</dd></div></dl></article>
      <aside class="join-panel"><span class="status" :class="activity.status">{{ {upcoming:'即将开始',ongoing:'进行中',ended:'已结束'}[activity.status] }}</span><strong><b>{{ activity.joinedCount }}</b> / {{ activity.capacity }}</strong><p>当前报名人数</p><button class="button wide" :class="{secondary:activity.joined}" :disabled="busy||activity.status!=='upcoming'" @click="toggle">{{ busy?'处理中...':activity.joined?'取消报名':activity.status==='upcoming'?'我要参加':'报名已结束' }}</button><small>报名后可在“我的活动”查看，状态会在所有页面同步。</small></aside>
    </section>
  </template>
</template>
