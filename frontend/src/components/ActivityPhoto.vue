<script setup>
import { ref, watch } from 'vue'
const props = defineProps({ src: String })
const failed = ref(false)
watch(() => props.src, () => { failed.value = false })
</script>

<template>
  <img v-if="src && !failed" :key="src" :src="src" alt="" referrerpolicy="no-referrer" @error="failed = true" />
  <span v-else class="missing-photo">{{ src ? '图片加载失败' : '暂无图片' }}</span>
</template>
