import test from 'node:test'
import assert from 'node:assert/strict'
import { expand, weeks, overlaps } from './src/schedule.js'

test('interleaved teaching weeks and gaps',()=>{
  assert.deepEqual(weeks('2,6~16(双)周'),[2,6,8,10,12,14,16])
  assert.deepEqual(weeks('1-5单,7-8'),[1,3,5,7,8])
  assert.throws(()=>weeks('6-2'))
})
test('course expansion and dated exam cross a year boundary',()=>{
  const course={kind:'course',title:'A',weekday:2,weeks:'1,3',start:'09:00',end:'10:00'}
  const exam={kind:'exam',title:'B',date:'2027-01-05',start:'09:30',end:'11:00'}
  const items=expand([course,exam],'2026-12-21')
  assert.deepEqual(items.map(a=>a.startTime),['2026-12-22T09:00','2027-01-05T09:00','2027-01-05T09:30'])
  assert.ok(overlaps(items[1],items[2]))
  assert.ok(!overlaps(items[0],items[2]))
  assert.throws(()=>expand([course],'2026-12-22'))
  assert.throws(()=>expand([{...exam,end:'09:30'}]))
})
