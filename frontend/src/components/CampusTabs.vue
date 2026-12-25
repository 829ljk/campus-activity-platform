<script setup>
import { campuses } from '../campus'
const campus = defineModel({ default: '' })
defineProps({ items: { type: Array, required: true } })
</script>
<template>
  <div class="campus-tabs" role="group" aria-label="按校区筛选">
    <button v-for="key in ['', ...campuses]" :key="key" type="button"
      :aria-pressed="campus === key" @click="campus = key">{{ key ? key + '校区' : '全部校区' }}</button>
    <button v-if="campus === 'unknown' || items.some(item => !item.campus)" type="button"
      :aria-pressed="campus === 'unknown'" @click="campus = 'unknown'">待确认</button>
  </div>
</template>
