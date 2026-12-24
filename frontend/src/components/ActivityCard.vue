<script setup>
import { computed } from 'vue'
const props = defineProps({ activity: { type: Object, required: true } })
const status = computed(() => ({ upcoming: '即将开始', ongoing: '进行中', ended: '已结束' }[props.activity.status]))
const dateText = computed(() => new Intl.DateTimeFormat('zh-CN',{month:'short',day:'numeric',weekday:'short',hour:'2-digit',minute:'2-digit'}).format(new Date(props.activity.startTime)))
</script>

<template>
  <article v-reveal class="activity-card">
    <RouterLink :to="`/activities/${activity.id}`" class="card-image-wrap" :aria-label="`查看${activity.title}详情`">
      <span class="case-shell" aria-hidden="true">
        <span class="case-hinge"></span>
        <span class="case-disc"><img :src="activity.image" alt="" class="card-image" /><span class="disc-hub"></span></span>
        <span class="case-glint"></span>
      </span>
      <span class="status" :class="activity.status">{{ status }}</span>
    </RouterLink>
    <div class="card-body">
      <div class="card-meta"><span class="card-category">{{ activity.sourceUrl ? '华师大官网 · ' : '' }}{{ activity.category }}</span><span>ACT / {{ activity.id }}</span></div>
      <h3><RouterLink :to="`/activities/${activity.id}`">{{ activity.title }}</RouterLink></h3>
      <p class="card-line"><span class="card-line-icon" aria-hidden="true">/</span>{{ dateText }}</p>
      <p class="card-line"><span class="card-line-icon" aria-hidden="true">/</span>{{ activity.location }}</p>
      <div class="card-footer"><span>{{ activity.organizer }} · {{ activity.joinedCount }} 人{{ activity.sourceUrl ? '加入计划' : '报名' }}</span><span v-if="activity.joined" class="joined-mark">{{ activity.sourceUrl ? '已加入计划' : '已报名' }}</span><RouterLink v-else :to="`/activities/${activity.id}`" class="card-arrow" :aria-label="`查看${activity.title}详情`">↗</RouterLink></div>
    </div>
  </article>
</template>

