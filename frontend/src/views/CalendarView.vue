<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import api from '../api'
import { store, notify } from '../store'
import CampusTabs from '../components/CampusTabs.vue'
import ScheduleEditor from '../components/ScheduleEditor.vue'
import { matchesCampus } from '../campus'
import { dayKey, shift, labels, overlaps } from '../schedule'
import '../agenda.css'

const student=computed(()=>store.user?.role==='STUDENT')
const today=()=>new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Shanghai'}).format(new Date())
const day=ref(today()), view=ref('月'), campus=ref(''), showAll=ref(!student.value)
const activities=ref([]), privateRows=ref([]), error=ref(''), loading=ref(false)
async function load(date) {
  if(date) {day.value=date; campus.value=''}
  loading.value=true; error.value=''
  try {
    const [events,entries]=await Promise.all([api.get('/activities',{params:{sort:'soon'}}),
      student.value?api.get('/me/schedule'):{data:[]}])
    activities.value=events.data.map(a=>({...a,kind:'activity'}))
    privateRows.value=student.value?entries.data:[]
  } catch(e){error.value=e.message} finally {loading.value=false}
}
onMounted(()=>load())
watch(()=>store.user?.userId,()=>{privateRows.value=[];activities.value=[];showAll.value=!student.value;load()})
const mine=computed(()=>[...privateRows.value,...activities.value.filter(a=>a.joined)])
const events=computed(()=>[...privateRows.value,...activities.value.filter(a=>showAll.value||a.joined)]
  .filter(a=>matchesCampus(a,campus.value)).sort((a,b)=>a.startTime.localeCompare(b.startTime)))
const weekStart=d=>shift(d,-((new Date(d+'T12:00').getDay()+6)%7))
const days=computed(()=>{
  const start=view.value==='月'?weekStart(day.value.slice(0,8)+'01'):view.value==='周'?weekStart(day.value):day.value
  const dates=[]
  for(let i=0;i<(view.value==='月'?42:view.value==='周'?7:1);i++){
    const date=shift(start,i)
    if(i>=28 && i%7===0 && date.slice(0,7)!==day.value.slice(0,7)) break
    dates.push({date,items:events.value.filter(a=>a.startTime.slice(0,10)<=date && a.endTime.slice(0,16)>date+'T00:00')})
  }
  return dates
})
function move(n) {
  const d=new Date(day.value+'T12:00')
  day.value=view.value==='月'?dayKey(new Date(d.getFullYear(),d.getMonth()+n,1)):shift(day.value,n*(view.value==='周'?7:1))
}
const selected=computed(()=>days.value.find(d=>d.date===day.value)?.items||[])
const next=computed(()=>privateRows.value.find(e=>e.kind==='exam' && e.endTime>new Date(Date.now()+28800000).toISOString().slice(0,19)))
const until=computed(()=>next.value?Math.round((Date.parse(next.value.startTime.slice(0,10))-Date.parse(today()))/86400000):0)
const conflict=a=>mine.value.find(b=>a!==b && overlaps(a,b))
async function remove(a) {
  if(!confirm('删除 '+a.startTime.slice(0,10)+' 的「'+a.title+'」？仅删除本次。')) return
  try{await api.delete('/me/schedule/'+a.id);await load()}catch(e){notify(e.message,'error')}
}
</script>
<template>
  <section class="agenda">
    <div class="bar">
      <h1>{{student?'我的日程':'活动日历'}}</h1>
      <div class="bar" v-if="student"><ScheduleEditor :day="day" :events="mine" @saved="load"/></div>
    </div>
    <button v-if="next" class="countdown" @click="day=next.startTime.slice(0,10); campus=''">下一场考试 · {{next.title}}　{{next.startTime.slice(0,10)}}　{{until?'还有 '+until+' 天':'今天'}} →</button>
    <div class="bar filters">
      <CampusTabs v-model="campus" :items="[...activities,...privateRows]" />
      <label v-if="student"><input type="checkbox" v-model="showAll"> 同时显示未报名活动</label>
    </div>
    <div class="bar tools">
      <div class="bar">
        <button aria-label="上一页" @click="move(-1)">‹</button>
        <input type="date" aria-label="选择日期" :value="day" @change="day=$event.target.value||day">
        <button aria-label="下一页" @click="move(1)">›</button>
        <button @click="day=today()">今天</button>
      </div>
      <div class="bar"><button v-for="v in ['日','周','月']" :key="v" :class="{accent:view===v}" @click="view=v">{{v}}</button></div>
    </div>
    <p v-if="error" role="alert">{{error}} <button @click="load()">重试</button></p>
    <p v-else-if="loading">正在读取日程…</p>
    <template v-else>
      <div v-if="view!=='日'" class="date-grid">
        <b v-for="w in '一二三四五六日'" :key="w">周{{w}}</b>
        <button v-for="d in days" :key="d.date" :aria-label="d.date+' 共 '+d.items.length+' 项'" :aria-pressed="d.date===day"
          :class="{outside:view==='月'&&d.date.slice(0,7)!==day.slice(0,7)}" @click="day=d.date">
          <strong>{{view==='周'?d.date.slice(5):Number(d.date.slice(8))}}</strong>
          <span v-for="a in d.items.slice(0,view==='周'?10:3)" :key="a.kind+a.id" :class="a.kind"><i/>{{a.startTime.slice(11,16)}} {{a.title}}</span>
          <small v-if="view==='月'&&d.items.length>3">+{{d.items.length-3}}</small>
        </button>
      </div>
      <div class="bar summary"><h2>{{day}} · 周{{'日一二三四五六'[new Date(day+'T12:00').getDay()]}}</h2>
        <div class="bar"><span v-for="(name,k) in labels" :key="k" :class="k"><i/>{{name}}</span></div>
      </div>
      <p v-if="!selected.length">当天没有符合筛选条件的安排。</p>
      <article v-for="a in selected" :key="a.kind+a.id" :class="a.kind">
        <time>{{a.startTime.slice(11,16)}} — {{a.endTime.slice(0,10)!==day?a.endTime.slice(5,10):''}} {{a.endTime.slice(11,16)}}</time>
        <div>
          <strong>{{labels[a.kind]}} · {{a.title}}</strong>
          <p>{{[a.campus&&a.campus+'校区',a.location,a.teacher,a.seat&&'座位号 '+a.seat].filter(Boolean).join(' · ')}}</p>
          <b v-if="conflict(a)" role="alert">与「{{conflict(a).title}}」时间冲突</b>
        </div>
        <RouterLink v-if="a.kind==='activity'" :to="'/activities/'+a.id">{{a.joined?'已加入 · ':''}}详情 →</RouterLink>
        <button v-else @click="remove(a)">删除</button>
      </article>
    </template>
  </section>
</template>
