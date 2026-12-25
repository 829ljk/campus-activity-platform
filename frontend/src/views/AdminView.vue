<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../api'
import { notify } from '../store'

import ActivityPhoto from '../components/ActivityPhoto.vue'
import CampusTabs from '../components/CampusTabs.vue'
import { matchesCampus, campuses, venue } from '../campus'
const campus = ref('')
const visibleRows = computed(() => rows.value.filter(a => matchesCampus(a, campus.value)))
const rows = ref([]), busy = ref(false), loading = ref(true), error = ref(''), editingId = ref(null)
const notices = ref([]), noticeLoading = ref(false), noticeError = ref('')
const selectedActivity = ref(null), participants = ref([]), participantLoading = ref(false), participantError = ref(''), participantBusy = ref(null)
const blank = () => ({ title:'', category:'科技', college:'全校', startTime:'', endTime:'',
  campus:'', location:'', organizer:'', image:'',
  description:'', capacity:100, sourceUrl:'' })
const form = ref(blank())
const endTimeInput = ref(null)
const timeError = computed(() => Boolean(form.value.startTime && form.value.endTime
  && form.value.endTime <= form.value.startTime))

async function load() {
  loading.value = true; error.value = ''
  try { rows.value = (await api.get('/admin/activities')).data }
  catch (e) { error.value = e.message }
  finally { loading.value = false }
}
function edit(row) {
  editingId.value = row.id
  form.value = { title:row.title, category:row.category, college:row.college,
    startTime:row.startTime.slice(0,16), endTime:row.endTime.slice(0,16),
    campus:row.campus || '', location:row.location, organizer:row.organizer, image:row.image,
    description:row.description, capacity:row.capacity, sourceUrl:row.sourceUrl || '' }
  window.scrollTo({ top:0, behavior:'smooth' })
}
function reset() { editingId.value = null; form.value = blank() }
async function loadNotices() {
  noticeLoading.value = true; noticeError.value = ''
  try { notices.value = (await api.get('/admin/official-notices', { timeout: 90000 })).data }
  catch (e) { noticeError.value = e.message }
  finally { noticeLoading.value = false }
}
function useNotice(item) {
  editingId.value = null
  form.value = { ...blank(), title:item.title, category:item.category, college:'全校',
    startTime:item.startTime || '', endTime:'', campus:item.campus || '', location:item.location || '',
    organizer:item.organizer || '华东师范大学', image:item.image || '',
    description:item.description || '', capacity:100000, sourceUrl:item.sourceUrl }
  window.scrollTo({ top:0, behavior:'smooth' })
  notify('已带入表单，请核对时间、地点和内容后发布')
}
async function save() {
  if (timeError.value) {
    endTimeInput.value?.focus()
    notify('结束时间必须晚于开始时间','error')
    return
  }
  busy.value = true
  try {
    const url = editingId.value ? `/admin/activities/${editingId.value}` : '/admin/activities'
    const { data } = editingId.value ? await api.put(url,form.value) : await api.post(url,form.value)
    notify(data.message); reset(); await load()
  } catch (e) { notify(e.message,'error') }
  finally { busy.value = false }
}
async function remove(row) {
  if (!confirm(`确定删除“${row.title}”吗？该活动的报名记录也会删除。`)) return
  try { const {data} = await api.delete(`/admin/activities/${row.id}`); notify(data.message); await load() }
  catch (e) { notify(e.message,'error') }
}
async function openParticipants(row) {
  selectedActivity.value = row
  participantLoading.value = true; participantError.value = ''
  try { participants.value = (await api.get(`/admin/activities/${row.id}/participants`)).data }
  catch (e) { participantError.value = e.message }
  finally { participantLoading.value = false }
}
async function setCompletion(person) {
  participantBusy.value = person.userId
  try { const { data } = await api.put(`/admin/activities/${selectedActivity.value.id}/participants/${person.userId}/completion`, { completed: !person.completedAt }); notify(data.message); await openParticipants(selectedActivity.value) }
  catch (e) { notify(e.message, 'error') }
  finally { participantBusy.value = null }
}
onMounted(load)
</script>

<template>
  <section class="page-header"><p class="eyebrow">ADMIN</p><h1>活动管理</h1><p>管理员可发布、修改和删除校园活动</p></section>
  <div class="section admin-layout">
    <form v-reveal class="profile-form admin-form" @submit.prevent="save">
      <h2>{{ editingId ? '编辑活动' : '发布新活动' }}</h2>
      <div class="form-grid">
        <label class="full">活动名称<input v-model.trim="form.title" required maxlength="120" /></label>
        <label>类别<input v-model.trim="form.category" required maxlength="40" /></label>
        <label>面向学院<input v-model.trim="form.college" required maxlength="100" /></label>
        <label>开始时间<input v-model="form.startTime" type="datetime-local" required /></label>
        <label>结束时间<input ref="endTimeInput" v-model="form.endTime" type="datetime-local" required
          :class="{ 'time-invalid': timeError }" :aria-invalid="timeError"
          :aria-describedby="timeError ? 'end-time-error' : undefined" /></label>
        <label>校区<select v-model="form.campus" required><option disabled value="">请选择校区</option><option v-for="name in campuses" :key="name" :value="name">{{ name }}校区</option></select></label>
        <label>地点<input v-model.trim="form.location" required maxlength="120" /></label>
        <label>主办方<input v-model.trim="form.organizer" required maxlength="120" /></label>
        <label class="full">活动照片链接<input v-model.trim="form.image" type="url" placeholder="粘贴活动照片或海报的网址" required maxlength="500" /></label>
        <div v-if="form.image" class="full photo-check"><ActivityPhoto :src="form.image" /></div>
        <label>{{ form.sourceUrl ? '计划人数上限（非官网名额）' : '活动名额' }}<input v-model.number="form.capacity" type="number" min="1" required /></label>
        <label class="full">活动介绍<textarea v-model.trim="form.description" required rows="4" /></label>
        <label v-if="form.sourceUrl" class="full">官方原文<input v-model.trim="form.sourceUrl" type="url" required maxlength="500" /></label>
      </div>
      <p v-if="timeError" id="end-time-error" class="time-error" role="alert">⚠ 结束时间必须晚于开始时间，请调整后再保存活动。</p>
      <p v-if="form.sourceUrl" class="admin-note">请打开官方原文核对开始、结束时间和地点。这里的“加入计划”不是学校官方报名。</p>
      <div class="admin-actions"><button class="button" :disabled="busy">{{ busy ? '保存中...' : editingId ? '保存修改' : '发布活动' }}</button><button v-if="editingId" type="button" class="button secondary" @click="reset">取消编辑</button></div>
    </form>
    <div class="admin-right">
    <section v-reveal="{ delay: .08 }" class="admin-list official-list">
      <div class="section-heading"><h2>学校官网候选通知</h2><button class="button small" :disabled="noticeLoading" @click="loadNotices">{{ noticeLoading ? '采集中...' : '从官网获取' }}</button></div>
      <p class="admin-note">来源：学校主站“通知公告”和“学术文化”，以及研究生院、数据科学学院、经管学院、生环学院、法学院、学生工作部等官方栏目。这里只保留近期且与活动相关的候选，共 {{ notices.length }} 条；先核对原文，再带入表单发布，不会自动发布或代替官网报名。</p>
      <div v-if="noticeError" class="state error">{{ noticeError }}</div>
      <div v-else-if="!noticeLoading && !notices.length" class="state">当前没有需要核对的近期活动候选，可稍后再次获取。</div>
      <article v-for="item in notices" :key="item.sourceUrl" class="official-row">
        <div><strong>{{ item.title }}</strong><p>{{ item.sourceName }} · {{ item.startTime ? item.startTime.replace('T',' ') : '活动时间待核对' }} · {{ item.location || '地点待核对' }}</p><a :href="item.sourceUrl" target="_blank" rel="noopener noreferrer">查看官方原文 ↗</a></div>
        <button class="button small" :disabled="item.imported" @click="useNotice(item)">{{ item.imported ? '已发布' : '带入表单' }}</button>
      </article>
    </section>
    <section v-reveal="{ delay: .12 }" class="admin-list">
      <div class="section-heading"><h2>活动列表</h2><span>共 {{ visibleRows.length }} 场</span></div>
      <CampusTabs v-model="campus" :items="rows" />
      <div v-if="loading" class="state">正在加载活动...</div>
      <div v-else-if="error" class="state error">{{ error }} <button class="button" @click="load">重试</button></div>
      <div v-else-if="!visibleRows.length" class="state">当前筛选下没有活动。</div>
      <article v-for="row in visibleRows" :key="row.id" class="admin-row">
        <ActivityPhoto :src="row.image" />
        <div><strong>{{ row.title }}</strong><p>{{ row.category }} · {{ venue(row) }}</p><small>{{ row.startTime.replace('T',' ').slice(0,16) }} · {{ row.sourceUrl ? `已加入计划 ${row.joinedCount}` : `已报名 ${row.joinedCount}/${row.capacity}` }}</small></div>
        <div class="admin-row-actions"><button v-if="row.status==='ended'" @click="openParticipants(row)">完成确认</button><button @click="edit(row)">编辑</button><button class="danger" @click="remove(row)">删除</button></div>
      </article>
    </section>
    <section v-if="selectedActivity" class="admin-list attendance-panel"><div class="section-heading"><h2>确认完成 · {{ selectedActivity.title }}</h2><button class="button secondary small" @click="selectedActivity=null">关闭</button></div><p class="admin-note">请核对实际参与情况后确认。加入官网活动的个人计划不等于完成活动。</p><p v-if="participantLoading" class="state">正在读取报名名单...</p><p v-else-if="participantError" class="state error">{{ participantError }}</p><p v-else-if="!participants.length" class="state">该活动没有报名或加入计划的学生。</p><div v-else class="attendance-list"><div v-for="person in participants" :key="person.userId" class="attendance-row"><div><strong>{{ person.name }}</strong><small>{{ person.studentNo || '未填写学号' }} · {{ person.completedAt ? '已确认完成' : '待确认' }}</small></div><button class="button small" :class="{secondary:person.completedAt}" :disabled="participantBusy===person.userId" @click="setCompletion(person)">{{ person.completedAt ? '撤销确认' : '确认完成' }}</button></div></div></section>
    </div>
  </div>
</template>
