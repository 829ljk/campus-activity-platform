<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../api'
import CampusTabs from '../components/CampusTabs.vue'
import { matchesCampus } from '../campus'
const campus = ref('')
const activities=ref([]), loading=ref(true), cursor=ref(new Date())
onMounted(async()=>{try{activities.value=(await api.get('/activities',{params:{sort:'soon'}})).data}catch{}finally{loading.value=false}})
const monthLabel=computed(()=>new Intl.DateTimeFormat('zh-CN',{year:'numeric',month:'long'}).format(cursor.value))
const days=computed(()=>{const y=cursor.value.getFullYear(),m=cursor.value.getMonth(),first=new Date(y,m,1),last=new Date(y,m+1,0),cells=[];for(let i=0;i<first.getDay();i++)cells.push(null);for(let d=1;d<=last.getDate();d++){const date=new Date(y,m,d);cells.push({date:d,items:activities.value.filter(a=>{const x=new Date(a.startTime);return matchesCampus(a,campus.value)&&x.getFullYear()===y&&x.getMonth()===m&&x.getDate()===d})})}return cells})
function move(delta){cursor.value=new Date(cursor.value.getFullYear(),cursor.value.getMonth()+delta,1)}
</script>
<template>
  <section class="page-header"><p class="eyebrow">CALENDAR</p><h1>活动日历</h1><p>按月份查看校园活动分布</p></section>
  <section class="section calendar-section"><CampusTabs v-model="campus" :items="activities" /><div class="calendar-toolbar"><button class="icon-button" @click="move(-1)">←</button><h2>{{monthLabel}}</h2><button class="icon-button" @click="move(1)">→</button></div><div v-if="loading" class="state">正在加载日历...</div><div v-else class="calendar"><div v-for="w in ['日','一','二','三','四','五','六']" :key="w" class="weekday">周{{w}}</div><div v-for="(day,i) in days" :key="i" class="calendar-day" :class="{blank:!day}"><template v-if="day"><span>{{day.date}}</span><RouterLink v-for="a in day.items" :key="a.id" :to="`/activities/${a.id}`">{{a.campus || "待确认"}} · {{a.title}}</RouterLink></template></div></div></section>
</template>
