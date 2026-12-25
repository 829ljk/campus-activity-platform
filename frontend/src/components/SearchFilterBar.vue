<script setup>
const filters = defineModel({ required: true })
defineProps({ categories: Array })
defineEmits(['search'])
</script>
<template>
  <form class="event-search" @submit.prevent="$emit('search')">
    <div class="kind-tabs" role="group" aria-label="活动类别">
      <button v-for="kind in ['', ...categories.slice(0,4)]" :key="kind" type="button"
        :aria-pressed="filters.category === kind" @click="filters.category = kind">{{ kind || '全部活动' }}</button>
      <select aria-label="更多类别" :value="categories.slice(4).includes(filters.category) ? filters.category : ''"
        @change="filters.category = $event.target.value">
        <option value="">更多</option><option v-for="kind in categories.slice(4)" :key="kind">{{ kind }}</option>
      </select>
    </div>
    <div class="event-keyword">
      <button aria-label="搜索活动" type="submit"><svg width="20" height="20" viewBox="0 0 24 24" stroke="currentColor" stroke-width="1.8" fill="none"><circle cx="10" cy="10" r="7"/><path d="m15 15 6 6"/></svg></button>
      <input v-model="filters.keyword" type="search" placeholder="搜索活动或主办方" aria-label="搜索活动或主办方" />
    </div>
  </form>
</template>
