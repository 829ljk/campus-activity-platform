<script setup>
import { ref, onMounted } from 'vue'
import api from '../api'
import { notify } from '../store'
import ActivityFan from '../components/ActivityFan.vue'
const activities=ref([]), loading=ref(true), error=ref('')
async function load(){loading.value=true;try{activities.value=(await api.get('/me/activities')).data}catch(e){error.value=e.message}finally{loading.value=false}}
async function cancel(activity){if(!confirm(activity.sourceUrl?'确定从个人计划中移除吗？':'确定取消报名吗？'))return;try{const{data}=await api.delete(`/activities/${activity.id}/join`);notify(data.message);load()}catch(e){notify(e.message,'error')}}
onMounted(load)
</script>
<template>
  <section class="page-header"><p class="eyebrow">MY PLAN</p><h1>我的活动</h1><p>集中管理已经报名的校园活动</p></section>
  <section class="section">
    <div v-if="loading" class="state">正在加载个人计划...</div><div v-else-if="error" class="state error">{{error}}</div>
    <div v-else-if="!activities.length" class="state"><strong>个人计划还是空的</strong><p>去发现感兴趣的活动，点击“我要参加”即可加入。</p><RouterLink class="button" to="/">发现活动</RouterLink></div>
    <ActivityFan v-else :activities="activities"><template #actions="{ activity }"><button v-if="activity.status === 'upcoming'" class="button secondary" @click="cancel(activity)">{{ activity.sourceUrl ? '移出计划' : '取消报名' }}</button><RouterLink v-else-if="activity.completed" class="button secondary" :to="`/activities/${activity.id}#reviews`">写评价</RouterLink><span v-else class="fan-completion-note">{{ activity.status === 'ended' ? '等待管理员确认完成' : '活动进行中' }}</span></template></ActivityFan>
  </section>
</template>

