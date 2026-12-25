<script setup>
import ActivityPhoto from '../components/ActivityPhoto.vue'
import { venue } from '../campus'
import { ref, onMounted } from 'vue'
import api from '../api'
import { store, setUser, notify } from '../store'
const form=ref({}), recent=ref([]), stats=ref(null), loading=ref(true), saving=ref(false), error=ref('')
onMounted(async()=>{try{const [p,r,s]=await Promise.all([api.get('/users/me'),api.get('/me/recent'),api.get('/stats')]);form.value=p.data;recent.value=r.data;stats.value=s.data}catch(e){error.value=e.message}finally{loading.value=false}})
async function save(){saving.value=true;try{const{data}=await api.put('/users/me',form.value);setUser({...store.user,name:data.name});notify('个人资料已保存')}catch(e){notify(e.message,'error')}finally{saving.value=false}}
</script>
<template>
  <section class="page-header"><p class="eyebrow">PROFILE</p><h1>个人中心</h1><p>资料保存后，刷新网页或重启后端仍可查询</p></section>
  <section v-if="loading" class="state page-state">正在加载个人资料...</section><section v-else-if="error" class="state page-state error">{{error}}</section>
  <section v-else class="profile-layout section">
    <form class="profile-form" @submit.prevent="save"><div class="avatar">{{ form.name?.slice(0,1) }}</div><h2>{{ form.name }}</h2><p class="username">@{{ form.username }}</p><div class="form-grid"><label>姓名<input v-model.trim="form.name" required maxlength="40" /></label><label>学院<input v-model.trim="form.college" maxlength="80" /></label><label>学号<input v-model.trim="form.studentNo" maxlength="40" /></label><label>电子邮箱<input v-model.trim="form.email" type="email" maxlength="80" /></label><label>联系电话<input v-model.trim="form.phone" maxlength="30" /></label><label class="full">个人简介<textarea v-model.trim="form.bio" maxlength="255" rows="4"></textarea></label></div><button class="button" :disabled="saving">{{saving?'保存中...':'保存资料'}}</button></form>
    <aside><div class="stats-row"><div><strong>{{stats?.joinedCount}}</strong><span>已报名</span></div><div><strong>{{stats?.upcomingCount}}</strong><span>近期活动</span></div><div><strong>{{stats?.activityCount}}</strong><span>活动总数</span></div></div><h2>最近浏览</h2><div v-if="!recent.length" class="mini-empty">浏览活动详情后会显示在这里。</div><div v-else class="recent-list"><RouterLink v-for="a in recent" :key="a.id" :to="`/activities/${a.id}`"><ActivityPhoto :src="a.image" /><div><strong>{{a.title}}</strong><span>{{a.category}} · {{venue(a)}}</span></div></RouterLink></div></aside>
  </section>
</template>

