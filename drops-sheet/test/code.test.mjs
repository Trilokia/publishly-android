// node --test drops-sheet/test/code.test.mjs
import assert from 'node:assert/strict'
import { test } from 'node:test'
import { fakeGoogle, serve } from './fake-google.mjs'
import { tryPhones } from './live.mjs'

const A = 'ABCD1234EFGH5678IJKL901', B = 'ABCD1234EFGH5678IJKL902', C = 'ABCD1234EFGH5678IJKL903'
const iso = hours => new Date(Date.now() + hours * 36e5).toISOString().replace(/\.\d+Z/, 'Z')
const phone = n => `0000000${n}-1111-4222-8333-444444444444`
const sheet = (start, end, codes = [[A, 'winter', '', ''], [B, 'winter', '', '']]) => fakeGoogle({
  Codes: [['code', 'drop', 'given to', 'given at'], ...codes],
  Drops: [['id', 'start', 'end'], ['winter', start, end]],
})

test('each phone gets one code, and the same one again', () => {
  const g = sheet(iso(-1), iso(1))
  assert.deepEqual(g.post({ drop: 'winter', phone: phone(1) }), { code: A })
  assert.deepEqual(g.post({ drop: 'winter', phone: phone(2) }), { code: B })
  assert.deepEqual(g.post({ drop: 'winter', phone: phone(1) }), { code: A })
  assert.deepEqual(g.post({ drop: 'winter', phone: phone(3) }), { status: 'gone' })
  assert.equal(g.tabs.Codes[1][2], phone(1))
  assert.match(g.tabs.Codes[1][3], /^\d{4}-\d\d-\d\dT/)
})

test('a code is written before anyone else gets a turn', () => {
  const g = sheet(iso(-1), '')
  g.post({ drop: 'winter', phone: phone(1) })
  assert.deepEqual(g.log, ['lock', 'read', 'read', 'write', 'flush', 'unlock'])
})

test('nothing before the start, nothing new after the end', () => {
  const early = sheet(iso(1), iso(2))
  assert.deepEqual(early.post({ drop: 'winter', phone: phone(1) }), { status: 'soon' })
  assert.deepEqual(early.get({ drop: 'winter' }), { total: 2, left: 2, status: 'soon' })
  const late = sheet(iso(-2), iso(-1), [[A, 'winter', phone(1), 'x'], [B, 'winter', '', '']])
  assert.deepEqual(late.post({ drop: 'winter', phone: phone(2) }), { status: 'over' })
  assert.deepEqual(late.post({ drop: 'winter', phone: phone(1) }), { code: A }, 'its own code, still')
  assert.deepEqual(late.get({ drop: 'winter' }), { total: 2, left: 1, status: 'over' })
})

test('the count follows the codes', () => {
  const g = sheet(iso(-1), '')
  assert.deepEqual(g.get({ drop: 'winter' }), { total: 2, left: 2 })
  g.post({ drop: 'winter', phone: phone(1) })
  assert.deepEqual(g.get({ drop: 'winter' }), { total: 2, left: 1 })
})

test('the codes of another drop are not given', () => {
  const g = sheet(iso(-1), '', [[A, 'summer', '', ''], [B, '', '', ''], ['Promo code', 'winter', '', ''], [C, 'winter', '', '']])
  assert.deepEqual(g.get({ drop: 'winter' }), { total: 1, left: 1 })
  assert.deepEqual(g.post({ drop: 'winter', phone: phone(1) }), { code: C })
})

test('too many at once is "busy", and the lock is always given back', () => {
  const g = sheet(iso(-1), '')
  g.busy = true
  assert.deepEqual(g.post({ drop: 'winter', phone: phone(1) }), { status: 'busy' })
  g.busy = false
  delete g.tabs.Codes
  assert.throws(() => g.post({ drop: 'winter', phone: phone(1) }), /Codes/)
  assert.equal(g.log.at(-1), 'unlock')
})

test('a request that makes no sense gets no code and writes nothing', () => {
  const g = sheet(iso(-1), '')
  for (const p of [{}, { drop: 'winter' }, { drop: 'winter', phone: '=IMPORTXML(1)' }, { drop: 'winter', phone: 'x' }, { drop: 'nope', phone: phone(1) }]) {
    assert.equal(g.post(p).status, 'unknown')
  }
  assert.ok(!g.log.includes('write'))
  assert.match(g.get({ drop: 'nope' }).note, /no drop with the id "nope"/)
  assert.equal(g.get({}).status, 'ok')
})

test('times as in drops.json, in UTC also without the Z', () => {
  const { time_ } = fakeGoogle().script
  const at = Date.UTC(2026, 11, 20, 14)
  for (const t of ['2026-12-20T14:00:00Z', '2026-12-20T19:30:00+05:30', '2026-12-20T14:00:00', '2026-12-20 14:00', '2026-12-20T14:00:00.000Z']) assert.equal(time_(t), at, t)
  for (const t of ['', 'tonight', '20/12/2026 14:00', '2026-13-20T14:00:00Z']) assert.equal(time_(t), null, t)
  assert.match(sheet('tonight', '').post({ drop: 'winter', phone: phone(1) }).note, /start/)
})

test('the CSV: titles, quotes, other columns, a BOM, repeats', () => {
  const g = fakeGoogle()
  g.script.setUp()
  assert.deepEqual(g.tabs.Codes, [['code', 'drop', 'given to', 'given at']])
  const csv = `\uFEFFPromo code,Expires\r\nabcd1234efgh5678ijkl901,2026-12-31\n"${B}"\n${A}\n\nnot a code\n`
  assert.match(g.script.addCodes(' winter ', csv), /^2 codes added for "winter"\. 1 were there already/)
  assert.deepEqual(g.tabs.Codes.slice(1).map(r => r.slice(0, 2)), [[A, 'winter'], [B, 'winter']])
  assert.throws(() => g.script.addCodes('winter', csv), /already/)
  assert.throws(() => g.script.addCodes('', csv), /id of the drop/)
  assert.throws(() => g.script.addCodes('winter', 'hello'), /No codes/)
})

test('"Check this Sheet" says what is wrong', () => {
  const g = sheet(iso(-1), '', [[A, 'winter', '', ''], [B, 'wintre', '', '']])
  g.tabs.Drops.push(['spring', 'soon', ''])
  g.script.check()
  assert.match(g.said[0], /winter: 1 of 1 codes left/)
  assert.match(g.said[0], /spring: The start of "spring" is not a time/)
  assert.match(g.said[0], /1 codes are for a drop that is not in the Drops tab/)
})

test('the live check passes on a good Sheet, over HTTP with the redirect', async () => {
  const g = sheet(iso(-1), iso(1))
  const server = await serve(g)
  try {
    const result = await tryPhones(`http://127.0.0.1:${server.address().port}/exec`, 'winter', 3, () => {})
    assert.deepEqual(result, { codes: 2, gone: 1, problems: [] })
  } finally { server.close() }
})
