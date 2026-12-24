<!--
From Uiverse.io by Praashoo7 - https://uiverse.io/Praashoo7/smooth-crab-52
MIT License, Copyright (c) Praashoo7 (Prashant)
-->
<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({ activities: { type: Array, required: true } })
const selected = ref(0)
const pageSize = 9
const first = computed(() => Math.floor(selected.value / pageSize) * pageSize)
const tiles = computed(() => props.activities.slice(first.value, first.value + pageSize))
const current = computed(() => props.activities[selected.value])
const status = { upcoming: '即将开始', ongoing: '进行中', ended: '已结束' }
const date = new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit' })
const time = new Intl.DateTimeFormat('zh-CN', { dateStyle: 'medium', timeStyle: 'short' })
const brokenImage = ref(false)
watch(() => current.value?.image, () => { brokenImage.value = false })
watch(() => props.activities.map(a => a.id).join(','), () => { selected.value = 0 })
</script>

<template>
  <section v-if="current" class="mosaic" aria-label="活动浏览">
    <div class="picker">
      <div class="board" :class="{ sparse: tiles.length < 4 }">
        <button v-for="(activity, i) in tiles" :key="activity.id" type="button"
          class="tile" :aria-pressed="selected === first + i" :title="activity.title"
          @click="selected = first + i">
          <span>
            <time :datetime="activity.startTime">{{ date.format(new Date(activity.startTime)) }}</time>
            <strong>{{ activity.title }}</strong>
          </span>
        </button>
        <i v-for="n in pageSize - tiles.length" :key="'empty' + n" class="tile" aria-hidden="true"></i>
        <div class="cover" aria-hidden="true">
          <small>{{ tiles.length }} 场活动</small>
          <b>探索活动</b>
          <small>移入展开</small>
        </div>
      </div>
      <div v-if="activities.length > pageSize" class="pages">
        <button type="button" aria-label="上一页" :disabled="!first" @click="selected = first - pageSize">←</button>
        <span>{{ first + 1 }} – {{ first + tiles.length }} / {{ activities.length }}</span>
        <button type="button" aria-label="下一页" :disabled="first + pageSize >= activities.length" @click="selected = first + pageSize">→</button>
      </div>
    </div>
    <article class="summary" aria-live="polite">
      <RouterLink :to="'/activities/' + current.id" class="preview">
        <img v-if="current.image && !brokenImage" :key="current.image" :src="current.image" alt="" @error="brokenImage = true" />
        <span>{{ current.category }} · {{ status[current.status] }}{{ current.joined ? (current.sourceUrl ? ' · 已加入计划' : ' · 已报名') : '' }}</span>
        <h3>{{ current.title }}</h3>
      </RouterLink>
      <p>{{ time.format(new Date(current.startTime)) }} · {{ current.location }}</p>
      <p>{{ current.organizer }} · {{ current.joinedCount }} 人{{ current.sourceUrl ? '加入计划' : '报名' }}</p>
      <slot name="reason" :index="selected" />
      <div class="actions">
        <slot name="actions" :activity="current" />
        <RouterLink class="button" :to="'/activities/' + current.id">查看活动详情 ↗</RouterLink>
      </div>
    </article>
  </section>
</template>

<style scoped>
.mosaic {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.18fr);
  align-items: center;
  gap: clamp(28px, 6vw, 90px);
  --glass: rgb(255 255 255 / .09);
  --edge: rgb(255 255 255 / .22);
  --ink: #fafafe;
  --sub: #b8b8c5;
  color: var(--ink);
}
html[data-theme="light"] .mosaic {
  --glass: rgb(242 242 248 / .65);
  --edge: #d9d9e6;
  --ink: #17171b;
  --sub: #51515e;
}
.picker { width: min(100%, 460px); margin: auto; }
.board {
  position: relative;
  isolation: isolate;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  grid-template-rows: repeat(3, minmax(0, 1fr));
  aspect-ratio: 1;
  container-type: inline-size;
}
.board::before {
  content: '';
  position: absolute;
  inset: 1%;
  z-index: -1;
  border-radius: 10px;
  transform: rotate(90deg);
  background: linear-gradient(270deg, #03a9f4, #cc39a4, #ffb5d2);
  box-shadow: inset 0 0 180px 5px white;
  transition: opacity .4s ease-in-out;
}
.tile {
  display: grid;
  place-items: center;
  margin: calc(var(--open, 0) * 1cqw);
  min-width: 0;
  padding: 0;
  border: 1px solid transparent;
  background: rgb(255 255 255 / .596);
  backdrop-filter: blur(5px);
  color: var(--ink);
  transition: .4s ease-in-out, background-color .2s ease-in-out;
}
.tile:nth-child(1) { border-top-left-radius: 10px; --accent: #cc39a4; }
.tile:nth-child(2) { --accent: #03a9f4; }
.tile:nth-child(3) { border-top-right-radius: 10px; --accent: #ffb5d2; }
.tile:nth-child(4) { --accent: #1e1f26; }
.tile:nth-child(5) { --accent: #6248ff; }
.tile:nth-child(6) { --accent: #8c9eff; }
.tile:nth-child(7) { border-bottom-left-radius: 10px; --accent: black; }
.tile:nth-child(8) { --accent: #29b6f6; }
.tile:nth-child(9) { border-bottom-right-radius: 10px; --accent: #ff4500; }
.cover {
  position: absolute;
  inset: 0;
  display: grid;
  grid-template-rows: repeat(3, 1fr);
  place-items: center;
  color: #171424;
  font-size: clamp(14px, 4cqw, 19px);
  font-weight: 700;
  letter-spacing: .33em;
  pointer-events: none;
  transition: opacity .4s ease-in-out;
}
.cover b { font-size: 1.5em; }
.tile span { opacity: var(--open, 0); width: 90%; min-width: 0; transition: opacity .2s ease-in-out; }
.tile time { font: bold clamp(13px, 4.6cqw, 22px) monospace; color: inherit; }
.tile strong {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
  overflow-wrap: anywhere;
  margin-top: 1.6cqw;
  font-size: clamp(12px, 3.3cqw, 16px);
  line-height: 1.35;
}
.board:is(:hover, :focus-within, .sparse) { --open: 1; }
@media (hover: none), (pointer: coarse) { .board { --open: 1; } }
.board::before, .cover { opacity: calc(1 - var(--open, 0)); }
.board i.tile { opacity: calc(1 - var(--open, 0)); pointer-events: none; }
.board button:not(:hover, :focus-visible) time {
  color: color-mix(in srgb, var(--accent) 45%, var(--ink));
}
.board.sparse {
  aspect-ratio: auto;
  grid-template-rows: auto;
  grid-template-columns: repeat(auto-fit, minmax(30%, 1fr));
}
.sparse .tile { min-height: clamp(100px, 32cqw, 145px); }
.sparse i, .sparse .cover, .sparse::before { display: none; }
.board:is(:hover, :focus-within, .sparse) .tile {
  border-radius: 10px;
  box-shadow: 0 4px 30px rgb(0 0 0 / .1);
  border-color: var(--edge);
  background: var(--glass);
}
@media (hover: none), (pointer: coarse) {
  .board .tile { border-radius: 10px; border-color: var(--edge); background: var(--glass); }
}
.board button.tile[aria-pressed="true"] span::before {
  content: '';
  display: inline-block;
  width: 7px;
  height: 7px;
  background: currentColor;
  border-radius: 50%;
  margin-right: 5px;
}
.board button.tile:is(:hover, :focus-visible) {
  background-color: var(--accent);
  color: white;
}
.board button.tile:is(:nth-child(2), :nth-child(3), :nth-child(6), :nth-child(8)):is(:hover, :focus-visible) { color: #101020; }
.board button.tile:nth-child(5):is(:hover, :focus-visible) {
  animation: prism .1s forwards;
}
@keyframes prism { to { background-image: linear-gradient(#bf66ff, #6248ff, #00ddeb); } }
.board button.tile:focus-visible { outline: 2px solid var(--ink); outline-offset: 1px; }
.pages, .actions { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; }
.pages { justify-content: center; margin-top: 16px; font: 13px monospace; }
.pages button { background: var(--glass); border: 1px solid var(--edge); color: inherit; width: 42px; height: 38px; border-radius: 10px; }
.preview { position: relative; isolation: isolate; display: flex; flex-direction: column; justify-content: end; min-height: 240px; padding: 24px; background: linear-gradient(135deg,#502648,#343574,#14475a); color: white; border-radius: 12px; overflow: hidden; }
.preview img, .preview::after { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; z-index: -2; }
.preview::after { content: ''; z-index: -1; background: linear-gradient(transparent, rgb(0 0 0 / .84)); }
.preview span { font-size: 13px; }
.preview h3 { margin: 10px 0 0; color: white; font-size: clamp(23px, 2.5vw, 36px); line-height: 1.3; overflow-wrap: anywhere; }
.summary > p { color: var(--sub); margin: 12px 0; overflow-wrap: anywhere; }
.actions { margin-top: 20px; }
@media (max-width: 760px) {
  .mosaic { grid-template-columns: minmax(0,1fr); }
  .preview { min-height: 170px; padding: 18px; }
}
@media (prefers-reduced-motion: reduce) {
  .board::before, .cover, .tile, .tile span { transition: none; }
  .board button.tile:nth-child(5):is(:hover, :focus-visible) { animation: none; }
}
</style>
