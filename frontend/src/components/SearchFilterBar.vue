<script setup>
const props = defineProps({ modelValue: Object, categories: Array })
const emit = defineEmits(['update:modelValue','search'])
function update(key, value) { emit('update:modelValue', { ...props.modelValue, [key]: value }) }
</script>

<template>
  <form class="filter-bar" @submit.prevent="$emit('search')">
    <label class="search-input"><span>⌕</span><input :value="modelValue.keyword" @input="update('keyword',$event.target.value)" placeholder="搜索活动名称或主办方" /></label>
    <select :value="modelValue.category" @change="update('category',$event.target.value)"><option value="">全部类别</option><option v-for="c in categories" :key="c" :value="c">{{ c }}</option></select>
    <select :value="modelValue.status" @change="update('status',$event.target.value)"><option value="">全部状态</option><option value="upcoming">即将开始</option><option value="ongoing">进行中</option><option value="ended">已结束</option></select>
    <select :value="modelValue.sort" @change="update('sort',$event.target.value)"><option value="soon">时间最近</option><option value="popular">最受欢迎</option><option value="latest">时间最晚</option></select>
    <button class="button" type="submit">搜索</button>
  </form>
</template>
