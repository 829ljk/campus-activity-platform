<script setup>
import { confirmSchedule } from '../schedule'
import { computed, ref, watch } from 'vue'
import { venue } from '../campus'
import { store, notify } from '../store'
import { useRouter } from 'vue-router'
import api from '../api'
import ActivityPhoto from './ActivityPhoto.vue'

const props = defineProps({ activities: { type: Array, required: true } })
const emit = defineEmits(['joined'])
const router = useRouter()
const selected = ref(0)
const rows = ref(null)
const busy = ref(false)
const current = computed(() => props.activities[selected.value])
const date = new Intl.DateTimeFormat('zh-CN',{month:'short',day:'numeric',hour:'2-digit',minute:'2-digit'})
const dateText = a => date.format(new Date(a.startTime))
const link = computed(() => '/activities/' + current.value.id)
const canJoin = computed(() => current.value.status === 'upcoming' && !current.value.joined && current.value.joinedCount < current.value.capacity)
const state = computed(() => {
  const a = current.value
  if (a.completed) return '已完成'
  if (a.status === 'ended') return '已结束'
  if (a.status === 'ongoing') return '进行中'
  if (a.joined) return a.sourceUrl ? '已加入计划' : '已报名'
  return canJoin.value ? (a.sourceUrl ? '可加入计划' : '报名中') : '名额已满'
})
function selectFirst() { selected.value = 0; if (rows.value) rows.value.scrollTop = 0 }
defineExpose({ selectFirst })
watch(() => props.activities.map(a => a.id).join(','), selectFirst)
async function join() {
  if (!store.user) return router.push({path:'/login',query:{redirect:link.value}})
  if (busy.value || !canJoin.value) return
  const id = current.value.id
  busy.value = true
  try {
    if (!await confirmSchedule(api,current.value)) return
    const {data} = await api.post('/activities/' + id + '/join')
    notify(data.message)
    emit('joined',id)
  } catch(e) { notify(e.message,'error') } finally { busy.value = false }
}
</script>
<template>
  <div v-if="current" class="event-browser">
    <div ref="rows" class="event-rows" role="group" aria-label="选择活动">
      <div class="event-marker" aria-hidden="true" :style="{transform:'translateY(calc(' + selected + ' * (100% + 10px)))'}"></div>
      <button v-for="(a,index) in activities" :key="a.id" type="button" :aria-pressed="selected === index"
        @click="selected = index" :title="a.title + ' · ' + venue(a)">
        <ActivityPhoto :src="a.image" loading="lazy" />
        <span>
          <strong>{{ a.title }}</strong>
          <small><svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 6v6l4 2"/></svg>{{ dateText(a) }}</small>
          <small><svg viewBox="0 0 24 24"><path d="M12 22S4 14 4 9a8 8 0 1 1 16 0Q20 14 12 22Z"/><circle cx="12" cy="9" r="2.6"/></svg>{{ venue(a) }}</small>
        </span>
        <i aria-hidden="true">›</i>
      </button>
    </div>
    <article class="event-focus" aria-live="polite">
      <div class="event-art">
        <Transition name="pan" appear>
          <ActivityPhoto :key="current.id" :src="current.image" />
        </Transition>
      </div>
      <div class="event-copy" :key="current.id">
        <div class="event-heading"><h2><RouterLink :to="link">{{ current.title }}</RouterLink></h2><span>{{ state }}</span></div>
        <p>{{ dateText(current) }}　·　{{ venue(current) }}</p>
        <small>{{ current.organizer }} · {{ current.joinedCount }} 人{{ current.sourceUrl ? '加入计划' : '报名' }}</small>
        <p v-if="current.sourceUrl">加入计划后，仍需按学校官网原文要求报名。</p>
        <slot name="reason" :index="selected" />
      </div>
      <div class="event-actions">
        <RouterLink :to="link">查看详情 ›</RouterLink>
        <slot name="actions" :activity="current">
          <RouterLink v-if="store.user?.role === 'ADMIN'" class="button" to="/admin">管理活动</RouterLink>
          <RouterLink v-else-if="current.completed" class="button" :to="link + '#reviews'">写评价</RouterLink>
          <button v-else-if="canJoin" class="button" :disabled="busy" @click="join">{{ busy ? '处理中…' : current.sourceUrl ? '加入计划' : '立即报名' }}</button>
          <RouterLink v-else-if="current.status === 'ended'" class="button" :to="link + '#reviews'">查看评价</RouterLink>
        </slot>
      </div>
    </article>
  </div>
</template>
