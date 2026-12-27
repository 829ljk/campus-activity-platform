<script setup>
import { ref, computed } from 'vue'
import { campuses } from '../campus'
import { expand, labels, screenshot, overlaps } from '../schedule'
import api from '../api'
import { notify } from '../store'
const secure=window.isSecureContext
const props=defineProps({day:String,events:Array})
const emit=defineEmits(['saved'])
const dialog=ref(), rows=ref([]), monday=ref(''), busy=ref(false), error=ref(''), mode=ref('')
function open(kind) {
  rows.value=[]; monday.value=''; mode.value=kind; error.value=''
  if(kind==='personal') add()
  dialog.value.showModal()
}
function add(kind=mode.value) {
  rows.value.push({kind,title:'',date:props.day,start:'',end:'',weekday:1,weeks:'',location:'',campus:'',teacher:'',seat:''})
}
async function read(event) {
  const file=event.target.files[0]
  if (!file) return
  event.target.value=''
  busy.value=true; error.value=''
  try {
    let data
    if(mode.value==='file') {
      if(file.size>500000) throw Error('日程文件过大')
      data=JSON.parse(await file.text())
    } else {
      const form=new FormData()
      form.append('file',await screenshot(file),'schedule.jpg')
      form.append('kind',mode.value)
      data=(await api.post('/me/schedule/recognize',form,{timeout:90000})).data
    }
    if(!Array.isArray(data?.rows)||!data.rows.length||data.rows.length>100) throw Error('没有找到有效日程，请检查文件或截图类型')
    const parsed=data.rows.map(r=>{
      const kind=mode.value==='file'?r.kind:mode.value
      if(!['course','exam','personal'].includes(kind)) throw Error('未知日程类型')
      const row={kind}
      for(const field of ['title','date','start','end','weeks','weekday','location','teacher','seat'])
        row[field]=String(r[field]??'').trim()
      row.campus=campuses.includes(r.campus)?r.campus:''
      for(const key of ['start','end']) row[key]=row[key].replace(/^(\d):/,'0$1:')
      return row
    })
    rows.value=parsed
    monday.value=String(data.monday||'')
  } catch(e) {error.value=e.message} finally {busy.value=false}
}
const preview=computed(()=>{
  try {
    const items=expand(rows.value,monday.value)
    const all=[...props.events,...items]
    const conflicts=items.filter(i=>all.some(a=>a!==i && overlaps(i,a) &&
      !(a.title===i.title && a.kind===i.kind && a.startTime.slice(0,16)===i.startTime && a.endTime.slice(0,16)===i.endTime)))
    return {items,conflicts}
  } catch(e) {return {error:e.message}}
})
async function save() {
  const items=preview.value.items
  if(!items?.length||busy.value) return
  busy.value=true; error.value=''
  try {
    const {data}=await api.post('/me/schedule',{items},{timeout:45000})
    dialog.value.close()
    notify('已添加 '+data.added+' 条，跳过重复 '+data.skipped+' 条')
    emit('saved',items[0].startTime.slice(0,10))
  } catch(e){error.value=e.message} finally{busy.value=false}
}
</script>
<template>
  <button class="accent" @click="open('course')">导入课表</button>
  <button @click="open('exam')">导入考试</button>
  <button @click="open('file')">日程文件</button>
  <button @click="open('personal')">＋ 新建</button>
  <dialog ref="dialog" @cancel="busy && $event.preventDefault()">
    <form @submit.prevent="save">
      <header class="bar"><h2>{{mode==='file'?'导入日程文件':mode==='personal'?'新建个人日程':'导入'+labels[mode]+'截图'}}</h2>
      <button type="button" :disabled="busy" @click="dialog.close()">关闭</button></header>
      <div class="body">
        <p v-if="!secure" role="alert">当前连接未加密。请使用 HTTPS 或本机访问，并使用个人账号，避免在共享账号中保存课表和座位号。</p>
        <template v-if="mode!=='personal' && !rows.length">
          <p>{{mode==='file'?'选择 JSON 文件，本地解析后核对。':'选择图片后将发送给服务器配置的 AI 服务识别。请遮挡姓名、学号，保留完整日期、星期和时间。'}}</p>
          <input type="file" :disabled="busy" :accept="mode==='file'?'.json':'image/png,image/jpeg'" @change="read"/>
          <p v-if="busy">正在读取，请稍候…</p>
        </template>
        <p v-if="rows.some(r=>r.kind==='course')">第一教学周周一 <input required type="date" v-model="monday">　周次示例 1-3,5,7-16 或 1-15单。请核对调休及补课。</p>
        <fieldset v-for="(r,i) in rows" :key="i">
          <legend>{{i+1}} · {{labels[r.kind]}}</legend>
          <label class="wide">名称<input v-model="r.title" required maxlength="120"></label>
          <template v-if="r.kind==='course'">
            <label>星期<select v-model="r.weekday" required><option v-for="(d,n) in '一二三四五六日'" :key="d" :value="n+1">周{{d}}</option></select></label>
            <label>周次<input v-model="r.weeks" required></label>
          </template>
          <label v-else>日期<input type="date" required v-model="r.date"></label>
          <label>开始<input type="time" required v-model="r.start"></label>
          <label>结束<input type="time" required v-model="r.end"></label>
          <label>校区<select v-model="r.campus"><option value="">待确认</option><option v-for="c in campuses" :key="c">{{c}}</option></select></label>
          <label class="wide">地点<input v-model="r.location" maxlength="160"></label>
          <label v-if="r.kind==='exam'">座位号<input v-model="r.seat" maxlength="30"></label>
          <label v-if="r.kind==='course'">教师<input v-model="r.teacher" maxlength="100"></label>
          <button type="button" @click="rows.splice(i,1)">移除此行</button>
        </fieldset>
        <button v-if="mode!=='file'" type="button" @click="add()">＋ 手动添加{{labels[mode]}}</button>
        <details v-if="preview.items?.length"><summary>核对展开后的日期（{{preview.items.length}} 条）</summary>
          <p v-for="(a,i) in preview.items" :key="i">{{a.startTime.replace('T',' ')}}–{{a.endTime.slice(11)}} {{a.title}} {{a.location}} {{preview.conflicts.includes(a)?' · 时间冲突':''}}</p>
        </details>
      </div>
      <div class="bar bottom">
        <strong role="alert">{{error || preview.error || (preview.conflicts?.length ? preview.conflicts.length+' 条时间冲突，请核对':'')}}</strong>
        <button class="accent" :disabled="busy||!preview.items?.length">确认保存 {{preview.items?.length||0}} 条</button>
      </div>
    </form>
  </dialog>
</template>
<style scoped>
dialog{width:min(910px,95vw);border:1px solid var(--rule);padding:0;background:var(--sheet);color:var(--pen);border-radius:14px}
dialog::backdrop{background:#10243888;backdrop-filter:blur(4px)}
form{display:flex;flex-direction:column;max-height:88dvh}
.body{overflow:auto;padding:0 20px 14px}
header,.bottom{padding:15px 20px}
.bottom{border-top:1px solid var(--rule)}
strong{color:var(--alert)}
fieldset{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(136px,42%),1fr));gap:10px;border:1px solid var(--rule);margin:12px 0;min-width:0;align-items:end}
label{display:grid;gap:5px;font-size:14px;min-width:0}
.wide{grid-column:span 2}
input,select{min-width:0;max-width:100%}
summary{cursor:pointer;padding:14px 0}
</style>