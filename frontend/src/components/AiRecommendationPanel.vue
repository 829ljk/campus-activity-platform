<script setup>
import { computed, ref } from 'vue'
import api from '../api'
import { notify, store } from '../store'
import ActivityCard from './ActivityCard.vue'

const preference = ref('')
const result = ref(null)
const loading = ref(false)
const error = ref('')
const examples = [
  '我喜欢摄影和城市漫步',
  '想学编程或人工智能',
  '想运动并认识新朋友',
  '希望参加志愿服务和公益'
]
const isStudent = computed(() => store.user?.role === 'STUDENT')
const providerLabel = computed(() => result.value?.provider === 'CHATECNU' ? '华东师大 ChatECNU' : '本地智能推荐')

function chooseExample(text) {
  preference.value = text
  error.value = ''
}

async function submit() {
  if (!isStudent.value) {
    notify('请先使用学生账号登录', 'error')
    return
  }
  const text = preference.value.trim()
  if (!text) {
    notify('先写下你最近想做的事或兴趣爱好', 'error')
    return
  }
  loading.value = true
  error.value = ''
  try {
    result.value = (await api.post('/ai/recommendations', { preference: text }, { timeout: 60000 })).data
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section id="ai-recommend" class="section ai-recommend-section">
    <div class="ai-command-shell">
      <div class="ai-command-copy">
        <p class="ai-eyebrow"><span aria-hidden="true">✦</span> CHATECNU · AI MATCH</p>
        <h2>把想法说出来，<br />让 AI 找到下一场校园体验</h2>
        <p class="ai-lead">不用先选类别。告诉 AI 你最近想学什么、喜欢什么，或希望认识怎样的人，它会从当前还能加入的活动里为你挑选。</p>
        <div class="ai-model-note">
          <span class="ai-pulse" aria-hidden="true"></span>
          <span>由学校 ChatECNU 提供语义理解，只推荐平台内真实存在的活动</span>
        </div>
      </div>

      <form class="ai-prompt-form" @submit.prevent="submit">
        <label for="ai-preference">你最近的想法或兴趣爱好</label>
        <div class="ai-textarea-wrap">
          <textarea id="ai-preference" v-model="preference" maxlength="500" rows="5"
            placeholder="例如：我喜欢摄影，最近也想认识一些喜欢户外和科技的朋友……" :disabled="loading"></textarea>
          <span>{{ preference.length }}/500</span>
        </div>
        <div class="ai-examples" aria-label="输入示例">
          <button v-for="example in examples" :key="example" type="button" @click="chooseExample(example)">{{ example }}</button>
        </div>
        <div v-if="error" class="ai-error" role="alert">{{ error }}</div>
        <div class="ai-form-footer">
          <small>输入内容仅用于本次推荐，不会写入活动数据库。</small>
          <RouterLink v-if="!isStudent" class="button ai-submit" to="/login">登录后体验</RouterLink>
          <button v-else class="button ai-submit" type="submit" :disabled="loading">
            <span v-if="loading" class="ai-spinner" aria-hidden="true"></span>
            {{ loading ? 'AI 正在寻找合适活动...' : '让 ChatECNU 帮我推荐' }}
          </button>
        </div>
      </form>
    </div>
  </section>

  <section v-if="loading || result" class="section ai-result-section" aria-live="polite">
    <div v-if="loading" class="ai-thinking-grid">
      <div v-for="index in 3" :key="index" class="ai-thinking-card"><i></i><b></b><span></span><span></span></div>
    </div>
    <template v-else>
      <div class="ai-result-heading">
        <div>
          <p class="ai-eyebrow"><span aria-hidden="true">✦</span> YOUR PICKS</p>
          <h2>为你找到 {{ result.items.length }} 场活动</h2>
          <p>{{ result.summary }}</p>
        </div>
        <div class="ai-provider" :class="{ fallback: result.provider !== 'CHATECNU' }">
          <span>{{ result.provider === 'CHATECNU' ? 'AI 生成' : '本地降级' }}</span>
          <strong>{{ providerLabel }}</strong>
        </div>
      </div>
      <div class="ai-notice" :class="{ fallback: result.provider !== 'CHATECNU' }">{{ result.notice }}</div>
      <div v-if="!result.items.length" class="state"><strong>暂时没有匹配活动</strong><p>可以换一种描述，或先去活动列表看看。</p></div>
      <div v-else class="ai-result-grid">
        <article v-for="item in result.items" :key="item.activity.id" class="ai-result-card">
          <ActivityCard :activity="item.activity" />
          <div class="ai-reason-panel">
            <div><span>匹配理由</span><strong>{{ item.score }}<small>%</small></strong></div>
            <p>{{ item.reason }}</p>
          </div>
        </article>
      </div>
    </template>
  </section>
</template>

<style scoped>
.ai-recommend-section { padding-top: 26px; padding-bottom: 42px; }
.ai-command-shell { position: relative; display: grid; grid-template-columns: minmax(0, .9fr) minmax(420px, 1.1fr); gap: 48px; overflow: hidden; padding: 50px; border: 1px solid rgba(255,255,255,.16); border-radius: 30px; color: #fff; background: radial-gradient(circle at 10% 0%, rgba(124,102,255,.58), transparent 40%), linear-gradient(135deg, #1f244a 0%, #302b73 50%, #5a4bc4 100%); box-shadow: 0 26px 70px rgba(39,35,105,.24); }
.ai-command-shell::after { content: '✦'; position: absolute; right: -30px; bottom: -115px; color: rgba(255,255,255,.045); font-size: 330px; line-height: 1; transform: rotate(12deg); pointer-events: none; }
.ai-command-copy, .ai-prompt-form { position: relative; z-index: 1; }
.ai-eyebrow { display: flex; align-items: center; gap: 9px; margin: 0 0 13px; color: #d9d5ff; font-size: 12px; font-weight: 800; letter-spacing: .16em; }
.ai-eyebrow span { display: grid; place-items: center; width: 25px; height: 25px; border-radius: 50%; color: #332b83; background: #fff; letter-spacing: 0; }
.ai-command-copy h2 { max-width: 570px; margin: 0; font-size: clamp(32px, 4.2vw, 52px); line-height: 1.12; letter-spacing: -.055em; }
.ai-lead { max-width: 560px; margin: 22px 0 30px; color: rgba(255,255,255,.72); font-size: 16px; line-height: 1.8; }
.ai-model-note { display: flex; align-items: center; gap: 10px; max-width: 520px; padding: 13px 16px; border: 1px solid rgba(255,255,255,.13); border-radius: 12px; color: rgba(255,255,255,.78); background: rgba(255,255,255,.07); font-size: 13px; line-height: 1.5; }
.ai-pulse { flex: 0 0 auto; width: 9px; height: 9px; border-radius: 50%; background: #7ff1c5; box-shadow: 0 0 0 5px rgba(127,241,197,.13); }
.ai-prompt-form { align-self: center; padding: 26px; border: 1px solid rgba(255,255,255,.18); border-radius: 22px; background: rgba(255,255,255,.11); backdrop-filter: blur(16px); box-shadow: inset 0 1px rgba(255,255,255,.1); }
.ai-prompt-form > label { display: block; margin-bottom: 10px; font-size: 14px; font-weight: 700; }
.ai-textarea-wrap { position: relative; }
.ai-textarea-wrap textarea { width: 100%; min-height: 142px; resize: vertical; padding: 16px 18px 32px; border: 1px solid rgba(255,255,255,.22); border-radius: 14px; outline: none; color: #242a42; background: rgba(255,255,255,.95); font: inherit; line-height: 1.7; transition: .2s; }
.ai-textarea-wrap textarea:focus { border-color: #bdb4ff; box-shadow: 0 0 0 4px rgba(191,183,255,.2); }
.ai-textarea-wrap > span { position: absolute; right: 13px; bottom: 11px; color: #8990a4; font-size: 11px; }
.ai-examples { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 13px; }
.ai-examples button { padding: 7px 10px; border: 1px solid rgba(255,255,255,.18); border-radius: 999px; color: rgba(255,255,255,.82); background: rgba(255,255,255,.08); font-size: 12px; transition: .2s; }
.ai-examples button:hover { color: #312b73; background: #fff; }
.ai-error { margin-top: 12px; padding: 10px 12px; border-radius: 9px; color: #ffe4e0; background: rgba(185,49,42,.28); font-size: 13px; }
.ai-form-footer { display: flex; align-items: center; justify-content: space-between; gap: 18px; margin-top: 18px; }
.ai-form-footer small { max-width: 260px; color: rgba(255,255,255,.55); font-size: 11px; line-height: 1.5; }
.ai-submit { flex: 0 0 auto; border-color: #fff; background: #fff; color: #342e7e; box-shadow: 0 12px 30px rgba(24,20,75,.25); }
.ai-submit:hover { background: #f2f0ff; color: #2e2874; box-shadow: 0 15px 34px rgba(24,20,75,.32); }
.ai-spinner { width: 15px; height: 15px; margin-right: 8px; border: 2px solid rgba(52,46,126,.25); border-top-color: #342e7e; border-radius: 50%; animation: ai-spin .7s linear infinite; }
.ai-result-section { padding-top: 36px; }
.ai-result-heading { display: flex; align-items: flex-end; justify-content: space-between; gap: 28px; margin-bottom: 18px; }
.ai-result-heading h2 { margin: 0 0 8px; color: #22273b; font-size: clamp(28px, 3vw, 40px); letter-spacing: -.04em; }
.ai-result-heading p:not(.ai-eyebrow) { margin: 0; color: #7b8294; line-height: 1.7; }
.ai-provider { display: grid; flex: 0 0 auto; gap: 2px; min-width: 166px; padding: 12px 15px; border: 1px solid #dcd8ff; border-radius: 13px; color: #5144bd; background: #f4f2ff; }
.ai-provider span { font-size: 10px; font-weight: 800; letter-spacing: .12em; text-transform: uppercase; }
.ai-provider strong { font-size: 14px; }
.ai-provider.fallback { border-color: #f0dfbd; color: #8a5a14; background: #fff7e8; }
.ai-notice { margin-bottom: 22px; padding: 11px 14px; border-radius: 10px; color: #5b50b4; background: #f1efff; font-size: 12px; }
.ai-notice.fallback { color: #855814; background: #fff5df; }
.ai-result-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 22px; }
.ai-result-card { overflow: hidden; border: 1px solid #dedcf0; border-radius: 14px; background: #fff; box-shadow: 0 12px 35px rgba(30,34,78,.07); }
.ai-result-card :deep(.activity-card) { border: 0; border-radius: 0; box-shadow: none; }
.ai-result-card :deep(.activity-card:hover) { transform: none; box-shadow: none; }
.ai-reason-panel { padding: 17px 20px 20px; border-top: 1px solid #eceaf6; background: linear-gradient(135deg, #f8f7ff, #fff); }
.ai-reason-panel > div { display: flex; align-items: center; justify-content: space-between; color: #5a4fc0; font-size: 11px; font-weight: 800; letter-spacing: .08em; }
.ai-reason-panel strong { color: #29284f; font-size: 22px; letter-spacing: -.04em; }
.ai-reason-panel strong small { margin-left: 2px; color: #827ca9; font-size: 11px; }
.ai-reason-panel p { margin: 8px 0 0; color: #555b70; font-size: 14px; line-height: 1.7; }
.ai-thinking-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 22px; }
.ai-thinking-card { display: grid; gap: 14px; padding: 20px; border: 1px solid #e3e1ef; border-radius: 14px; background: #fff; }
.ai-thinking-card i, .ai-thinking-card b, .ai-thinking-card span { display: block; border-radius: 8px; background: linear-gradient(90deg, #eeeef7 25%, #f8f8fc 50%, #eeeef7 75%); background-size: 200% 100%; animation: ai-shimmer 1.25s infinite; }
.ai-thinking-card i { height: 150px; }
.ai-thinking-card b { width: 72%; height: 22px; }
.ai-thinking-card span { width: 88%; height: 12px; }
.ai-thinking-card span:last-child { width: 58%; }
@keyframes ai-spin { to { transform: rotate(360deg); } }
@keyframes ai-shimmer { to { background-position: -200% 0; } }
@media (max-width: 900px) {
  .ai-command-shell { grid-template-columns: 1fr; gap: 30px; padding: 34px; }
  .ai-command-copy h2 { max-width: 680px; }
  .ai-result-grid { grid-template-columns: 1fr; }
}
@media (max-width: 620px) {
  .ai-recommend-section { padding: 18px 16px 32px; }
  .ai-command-shell { padding: 25px 20px; border-radius: 22px; }
  .ai-prompt-form { padding: 18px; }
  .ai-form-footer, .ai-result-heading { align-items: stretch; flex-direction: column; }
  .ai-submit { width: 100%; }
  .ai-provider { min-width: 0; }
  .ai-thinking-grid { grid-template-columns: 1fr; }
}
</style>
