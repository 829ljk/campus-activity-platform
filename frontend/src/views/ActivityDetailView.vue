<script setup>
import { confirmSchedule } from '../schedule'
import { venue } from '../campus'
import { ref, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api from '../api'
import { store, notify } from '../store'
const activity=ref(null), loading=ref(true), error=ref(''), busy=ref(false)
const reviews=ref({ averageRating:0, count:0, canReview:false, myReview:null, reviews:[] })
const reviewError=ref(''), reviewBusy=ref(false), reviewForm=ref({ rating:5, comment:'' })
const route=useRoute(), router=useRouter()
const dateText=v=>new Intl.DateTimeFormat('zh-CN',{dateStyle:'full',timeStyle:'short'}).format(new Date(v))
async function loadReviews(){try{reviews.value=(await api.get(`/activities/${route.params.id}/reviews`)).data;reviewError.value='';if(reviews.value.myReview)reviewForm.value={rating:reviews.value.myReview.rating,comment:reviews.value.myReview.comment}}catch(e){reviewError.value=e.message}}
async function load(){try{activity.value=(await api.get(`/activities/${route.params.id}`)).data;await loadReviews()}catch(e){error.value=e.message}finally{loading.value=false;await nextTick();if(route.hash==='#reviews')document.getElementById('reviews')?.scrollIntoView()}}
async function toggle(){ if(!store.user)return router.push(`/login?redirect=${encodeURIComponent(route.fullPath)}`); busy.value=true; try{if(!activity.value.joined && !await confirmSchedule(api,activity.value))return;const {data}=activity.value.joined?await api.delete(`/activities/${activity.value.id}/join`):await api.post(`/activities/${activity.value.id}/join`);notify(data.message);await load()}catch(e){notify(e.message,'error')}finally{busy.value=false} }
async function saveReview(){reviewBusy.value=true;try{const {data}=await api.post(`/activities/${route.params.id}/reviews`,reviewForm.value);notify(data.message);await loadReviews()}catch(e){notify(e.message,'error')}finally{reviewBusy.value=false}}
onMounted(load)
</script>

<template>
  <div v-if="loading" class="state page-state">正在加载活动详情...</div>
  <div v-else-if="error" class="state page-state error">{{ error }}</div>
  <template v-else>
    <section class="detail-hero" :style="{backgroundImage:`linear-gradient(90deg,rgba(20,27,24,.93),rgba(20,27,24,.35)),url(${activity.image})`}">
      <div><RouterLink to="/" class="back-link">← 返回活动列表</RouterLink><span class="detail-category">{{ activity.category }}</span><h1>{{ activity.title }}</h1><p>{{ activity.description }}</p></div>
    </section>
    <section class="detail-layout section">
      <article class="detail-main"><h2>活动介绍</h2><p>{{ activity.description }}</p><p v-if="activity.sourceUrl"><a class="source-link" :href="activity.sourceUrl" target="_blank" rel="noopener noreferrer">查看学校官方原文 ↗</a></p><h2>活动信息</h2><dl class="info-list"><div><dt>开始时间</dt><dd>{{ dateText(activity.startTime) }}</dd></div><div><dt>结束时间</dt><dd>{{ dateText(activity.endTime) }}</dd></div><div><dt>活动地点</dt><dd>{{ venue(activity) }}</dd></div><div><dt>主办单位</dt><dd>{{ activity.organizer }}</dd></div><div><dt>面向学院</dt><dd>{{ activity.college }}</dd></div></dl></article>
      <aside class="join-panel"><span class="status" :class="activity.status">{{ {upcoming:'即将开始',ongoing:'进行中',ended:'已结束'}[activity.status] }}</span><strong><b>{{ activity.joinedCount }}</b><template v-if="!activity.sourceUrl"> / {{ activity.capacity }}</template></strong><p>{{ activity.sourceUrl ? '已加入个人计划' : '当前报名人数' }}</p><RouterLink v-if="store.user?.role==='ADMIN'" class="button wide" to="/admin">管理活动</RouterLink><button v-else class="button wide" :class="{secondary:activity.joined}" :disabled="busy||activity.status!=='upcoming'" @click="toggle">{{ busy?'处理中...':activity.joined?(activity.sourceUrl?'移出我的计划':'取消报名'):activity.status==='upcoming'?(activity.sourceUrl?'加入我的计划':'我要参加'):'活动已结束' }}</button><small v-if="store.user?.role!=='ADMIN'">{{ activity.sourceUrl ? '加入计划不等于在学校官网报名，请以官网原文为准。' : '报名后可在“我的活动”查看，状态会在所有页面同步。' }}</small></aside>
    </section>
    <section id="reviews" class="section review-section" aria-labelledby="reviews-title">
      <div class="section-heading"><div><h2 id="reviews-title">参与评价</h2><p>只有活动结束且经管理员确认完成的学生可以评价</p></div><strong v-if="reviews.count">{{ reviews.averageRating }} / 5 · {{ reviews.count }} 条评价</strong></div>
      <p v-if="reviewError" class="state error">{{ reviewError }}</p>
      <div v-else class="review-layout">
        <form v-if="reviews.canReview" class="review-form" @submit.prevent="saveReview"><h3>{{ reviews.myReview ? '修改我的评价' : '写下你的活动体验' }}</h3><fieldset><legend>评分</legend><div class="review-rating"><button v-for="score in 5" :key="score" type="button" :aria-label="`${score} 分`" :aria-pressed="reviewForm.rating===score" @click="reviewForm.rating=score">{{ score }}<span aria-hidden="true">★</span></button></div></fieldset><label for="review-comment">评价内容</label><textarea id="review-comment" v-model.trim="reviewForm.comment" required maxlength="500" rows="5" placeholder="分享活动内容、组织体验或给同学的建议"></textarea><small>{{ reviewForm.comment.length }}/500</small><button class="button" :disabled="reviewBusy">{{ reviewBusy ? '保存中...' : '发布评价' }}</button></form>
        <div v-else class="review-eligibility"><strong>活动结束后，分享你的真实体验</strong><p v-if="!store.user">登录学生账号后可查看评价资格。</p><p v-else-if="store.user.role==='ADMIN'">管理员可在活动管理页确认参与完成情况。</p><p v-else-if="activity.status!=='ended'">活动尚未结束。</p><p v-else-if="!activity.joined">你没有这场活动的报名或计划记录。</p><p v-else>等待管理员确认你已完成活动。</p></div>
        <div class="review-list"><p v-if="!reviews.reviews.length" class="mini-empty">还没有评价，完成活动后可以分享第一条体验。</p><article v-for="review in reviews.reviews" :key="review.id" class="review-item"><div><strong>{{ review.author }}</strong><span>{{ '★'.repeat(review.rating) }}{{ '☆'.repeat(5-review.rating) }}</span></div><p>{{ review.comment }}</p><small>{{ new Date(review.createdAt).toLocaleDateString('zh-CN') }}</small></article></div>
      </div>
    </section>
  </template>
</template>
