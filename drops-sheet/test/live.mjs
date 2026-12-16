// Tries your deployed Sheet the way phones do, several at the same moment. Use a drop made for testing: it takes codes.
//   node drops-sheet/test/live.mjs "https://script.google.com/macros/s/…/exec" test 3
// With 2 made-up codes in the drop and 3 phones it checks two phones at once, the last code, and the same code again.
import { randomUUID } from 'node:crypto'
import { pathToFileURL } from 'node:url'

async function ask(url, options) {
  const answer = await fetch(url, options) // follows Google's redirect with GET, as the kit does
  const text = await answer.text()
  try { return JSON.parse(text) } catch { throw new Error(`HTTP ${answer.status}, and not JSON: ${text.replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim().slice(0, 150)}`) }
}

export async function tryPhones(address, drop, phones, say = console.log) {
  const problems = []
  const count = () => ask(`${address}?drop=${encodeURIComponent(drop)}`)
  const claim = phone => ask(address, { method: 'POST', body: new URLSearchParams({ drop, phone }) })

  const before = await count()
  say('Before:', JSON.stringify(before))
  if (before.status === 'soon') {
    const early = await claim(randomUUID())
    say('A claim before the start:', JSON.stringify(early))
    if (early.status !== 'soon') problems.push('It should answer "soon" before the start.')
    return { codes: 0, gone: 0, problems }
  }
  if (!(before.left >= 0) || before.status) return { codes: 0, gone: 0, problems: ['The drop is not running: ' + JSON.stringify(before)] }

  const ids = Array.from({ length: phones }, () => randomUUID())
  const first = await Promise.all(ids.map(claim))
  first.forEach((a, i) => say(`Phone ${i + 1}:`, a.code ? `a code ending in …${a.code.slice(-3)}` : JSON.stringify(a)))
  const codes = first.map(a => a.code).filter(Boolean)
  const gone = first.filter(a => a.status === 'gone').length
  if (new Set(codes).size !== codes.length) problems.push('Two phones got the same code.')
  if (first.some(a => a.status === 'busy')) problems.push('Some phones were told "busy". The app tries again by itself, but run this again with fewer phones.')
  else if (codes.length !== Math.min(phones, before.left)) problems.push(`${Math.min(phones, before.left)} phones should have got a code, ${codes.length} did.`)

  const again = await Promise.all(ids.map(claim))
  if (again.some((a, i) => first[i].code && a.code !== first[i].code)) problems.push('A phone that asked again got something else.')
  const after = await count()
  say('After:', JSON.stringify(after))
  if (after.left !== before.left - codes.length) problems.push(`The count says ${after.left} left, it should be ${before.left - codes.length}.`)
  return { codes: codes.length, gone, problems }
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const [, , address, drop, phones = '2'] = process.argv
  if (!address || !drop) {
    console.error('node live.mjs <web app address> <drop id> [phones]')
    process.exit(2)
  }
  const { codes, gone, problems } = await tryPhones(address, drop, Number(phones))
  console.log(problems.length ? 'Problems:\n- ' + problems.join('\n- ') : `Good: ${codes} codes given, ${gone} phones too late, and asking again gave the same codes.`)
  process.exit(problems.length ? 1 : 0)
}
