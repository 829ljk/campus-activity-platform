const pad = n => String(n).padStart(2,'0')
export const dayKey = d => [d.getFullYear(),pad(d.getMonth()+1),pad(d.getDate())].join('-')
export const shift = (day,n) => {
  const d = new Date(day+'T12:00')
  d.setDate(d.getDate()+n)
  return dayKey(d)
}
export const labels = {course:'课程',exam:'考试',personal:'个人',activity:'活动'}
export const overlaps = (a,b) => a.startTime.slice(0,16)<b.endTime.slice(0,16) && b.startTime.slice(0,16)<a.endTime.slice(0,16)

export function weeks(text) {
  const result = new Set()
  for (const part of String(text).replace(/[\s周]/g,'').split(/[,，、]/)) {
    const m = part.match(/^(\d+)(?:[-~～至](\d+))?(?:[（(]?([单双])[)）]?)?$/)
    if (!m) throw Error('周次请填 1-3,5,7-16 或 1-15单')
    const first = Number(m[1]), last = Number(m[2] || first)
    if (first<1 || last>30 || last<first) throw Error('周次须在 1 至 30 之间')
    for (let w=first;w<=last;w++) if (!m[3] || (w%2?'单':'双')===m[3]) result.add(w)
  }
  if (!result.size) throw Error('没有符合条件的周次')
  return [...result]
}

export function expand(rows,monday) {
  const items = []
  const time = /^([01]\d|2[0-3]):[0-5]\d$/
  rows.forEach((r,index)=>{
    try {
      if (!r.title.trim()) throw Error('请填写名称')
      if (!time.test(r.start)||!time.test(r.end)||r.start>=r.end) throw Error('请检查时间，结束须晚于开始')
      let dates = [r.date]
      if (r.kind==='course') {
        if (new Date(monday+'T12:00').getDay()!==1 || shift(monday,0)!==monday) throw Error('请选择第一周周一')
        if (!/^[1-7]$/.test(r.weekday)) throw Error('请确认星期')
        dates = weeks(r.weeks).map(w=>shift(monday,7*(w-1)+Number(r.weekday)-1))
      }
      for (const d of dates) {
        if (!/^\d{4}-\d\d-\d\d$/.test(d)||shift(d,0)!==d) throw Error('请检查日期')
        const {kind,title,campus,location,teacher,seat} = r
        items.push({kind,title:title.trim(),campus,location,teacher,seat,startTime:d+'T'+r.start,endTime:d+'T'+r.end})
      }
    } catch (e) { throw Error('第 '+(index+1)+' 行：'+e.message) }
  })
  if (items.length>800) throw Error('每次最多导入 800 条，请分批操作')
  return items.sort((a,b)=>a.startTime.localeCompare(b.startTime))
}

export async function screenshot(file) {
  const bitmap = await createImageBitmap(file)
  try {
    const canvas = document.createElement('canvas')
    const scale = Math.min(1,2800/Math.max(bitmap.width,bitmap.height))
    canvas.width = bitmap.width*scale
    canvas.height = bitmap.height*scale
    const ctx = canvas.getContext('2d')
    ctx.fillStyle='white'
    ctx.fillRect(0,0,canvas.width,canvas.height)
    ctx.drawImage(bitmap,0,0,canvas.width,canvas.height)
    for (const quality of [.95,.85,.7,.5]) {
      const blob = await new Promise(resolve=>canvas.toBlob(resolve,'image/jpeg',quality))
      if (blob && blob.size<950000) return blob
    }
    throw Error('图片太大，请裁剪后上传')
  } finally { bitmap.close() }
}

export async function confirmSchedule(api,activity) {
  try {
    const {data}=await api.get('/me/schedule')
    const match=data.find(e=>overlaps(e,activity))
    return !match || confirm('与「'+match.title+'」时间冲突，仍要加入活动吗？')
  } catch {
    return confirm('暂时无法核对个人日程，仍要加入活动吗？')
  }
}
