<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({ activities: { type: Array, required: true } })
const layout = ref(localStorage.getItem('activity-layout') === 'shelf' ? 'shelf' : 'wave')
function setLayout(value) { layout.value = value; localStorage.setItem('activity-layout', value) }
const activeIndex = ref(Math.floor((props.activities.length - 1) / 2))
const current = computed(() => props.activities[activeIndex.value])
const visible = computed(() => props.activities.map((activity, index) => ({ activity, index, offset: index - activeIndex.value }))
  .filter(item => Math.abs(item.offset) <= 3))
watch(() => props.activities.map(item => item.id).join(','), () => { activeIndex.value = Math.floor((props.activities.length - 1) / 2) })
function step(direction) { activeIndex.value = Math.min(Math.max(activeIndex.value + direction, 0), props.activities.length - 1) }
let touchStart = null
function startTouch(event) { touchStart = { x: event.changedTouches[0].clientX, y: event.changedTouches[0].clientY } }
function endTouch(event) {
  if (!touchStart) return
  const dx = event.changedTouches[0].clientX - touchStart.x
  const dy = event.changedTouches[0].clientY - touchStart.y
  if (Math.abs(dx) > 45 && Math.abs(dx) > Math.abs(dy)) step(dx < 0 ? 1 : -1)
  else if (Math.abs(dy) > 45 && Math.abs(dy) > Math.abs(dx)) step(dy < 0 ? 1 : -1)
  touchStart = null
}
const dateText = value => new Intl.DateTimeFormat('zh-CN', { month:'short', day:'numeric', weekday:'short', hour:'2-digit', minute:'2-digit' }).format(new Date(value))
</script>

<template>
  <section v-if="current" class="activity-fan" :data-layout="layout" aria-label="活动唱片浏览" @keydown.left.prevent="step(-1)" @keydown.right.prevent="step(1)" @keydown.up.prevent="step(-1)" @keydown.down.prevent="step(1)">
    <div class="fan-toolbar"><span>活动档案 / {{ activities.length }} 场</span><div class="fan-layout-switch" role="group" aria-label="唱片排列方式"><button type="button" :aria-pressed="layout === 'wave'" @click="setLayout('wave')">Wave</button><button type="button" :aria-pressed="layout === 'shelf'" @click="setLayout('shelf')">Shelf</button></div></div>
    <div class="fan-stage" @touchstart.passive="startTouch" @touchend.passive="endTouch">
      <button v-for="item in visible" :key="item.activity.id" type="button" class="fan-disc"
        :data-offset="item.offset" :style="{ zIndex: 10 - Math.abs(item.offset), '--offset': item.offset, '--distance': Math.abs(item.offset) }"
        :aria-pressed="item.index === activeIndex" :aria-label="`查看活动：${item.activity.title}`"
        @click="activeIndex = item.index">
        <span class="case-shell" aria-hidden="true"><span class="case-hinge"></span><span class="case-disc"><img :src="item.activity.image" alt="" class="card-image" /><span class="disc-hub"></span></span><span class="case-glint"></span></span><span class="fan-spine" aria-hidden="true">{{ item.activity.title }}</span>
      </button>
    </div>
    <div class="fan-timeline"><button type="button" :disabled="activeIndex === 0" aria-label="上一个活动" @click="step(-1)">←</button><span>{{ String(activeIndex + 1).padStart(2, '0') }} / {{ String(activities.length).padStart(2, '0') }}</span><button type="button" :disabled="activeIndex === activities.length - 1" aria-label="下一个活动" @click="step(1)">→</button></div>
    <div class="fan-details" :key="current.id"><div><span class="fan-kicker">{{ current.category }} / {{ { upcoming:'即将开始', ongoing:'进行中', ended:'已结束' }[current.status] }}</span><h3>{{ current.title }}</h3><p>{{ dateText(current.startTime) }} <span aria-hidden="true">·</span> {{ current.location }}</p><p>{{ current.organizer }} · {{ current.joinedCount }} 人{{ current.sourceUrl ? '加入计划' : '报名' }}</p></div><div class="fan-details-actions"><slot name="actions" :activity="current"></slot><RouterLink class="button" :to="`/activities/${current.id}`">查看活动详情 ↗</RouterLink></div></div>
  </section>
</template>
