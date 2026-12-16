// Runs Code.gs outside Google, on a Sheet in memory, and serves it the way Apps Script does.
// For the tests here only: the real thing is checked with live.mjs.
import fs from 'node:fs'
import http from 'node:http'
import vm from 'node:vm'

const source = fs.readFileSync(new URL('../Code.gs', import.meta.url), 'utf8')

/** A Sheet with the given rows per tab, and the script's functions on it. */
export function fakeGoogle(tabs = {}) {
  const log = [], said = [], cache = new Map()
  let locked = false
  const g = { log, said, cache, tabs, busy: false }

  const range = (rows, row, col, n, m) => {
    const each = fn => { for (let r = 0; r < n; r++) for (let c = 0; c < m; c++) fn(r, c) }
    const self = {
      getDisplayValues: () => { log.push('read'); return Array.from({ length: n }, (_, r) => Array.from({ length: m }, (_, c) => String(rows[row - 1 + r]?.[col - 1 + c] ?? ''))) },
      setValues: v => { log.push('write'); each((r, c) => { (rows[row - 1 + r] ??= [])[col - 1 + c] = v[r][c] instanceof Date || Object.prototype.toString.call(v[r][c]) === '[object Date]' ? v[r][c].toISOString() : v[r][c] }); return self },
      setFontWeight: () => self, setNumberFormat: () => self, setNote: () => self,
    }
    return self
  }
  const sheet = name => {
    const rows = tabs[name]
    return rows && {
      getLastRow: () => rows.length,
      getMaxRows: () => Math.max(1000, rows.length),
      insertRowsAfter() {}, setFrozenRows() {}, setColumnWidth() {},
      getRange: (row, col, n, m) => typeof row === 'string' ? range(rows, 1, 1, 1, 1) : range(rows, row, col, n ?? 1, m ?? 1),
    }
  }
  const context = vm.createContext({
    SpreadsheetApp: {
      getActiveSpreadsheet: () => ({ getSheetByName: sheet, insertSheet: name => { tabs[name] = []; return sheet(name) }, getSpreadsheetTimeZone: () => 'Asia/Kolkata' }),
      flush: () => log.push('flush'),
      getUi: () => ({ alert: t => said.push(t) }),
    },
    LockService: {
      getScriptLock: () => ({
        tryLock: () => { if (g.busy || locked) return false; locked = true; log.push('lock'); return true },
        releaseLock: () => { locked = false; log.push('unlock') },
      }),
    },
    CacheService: { getScriptCache: () => ({ get: k => cache.get(k) ?? null, put: (k, v) => cache.set(k, v), remove: k => cache.delete(k) }) },
    ContentService: { MimeType: { JSON: 'json' }, createTextOutput: text => ({ text, setMimeType() { return this } }) },
    Utilities: { formatDate: d => d.toISOString() },
  })
  vm.runInContext(source, context)
  g.script = context
  g.get = p => JSON.parse(context.doGet({ parameter: p }).text)
  g.post = p => JSON.parse(context.doPost({ parameter: p }).text)
  return g
}

/** Over HTTP: every answer is a redirect to a page that holds it once, as script.google.com does. */
export function serve(g, port = 0) {
  const pages = new Map()
  let n = 0
  const server = http.createServer((req, res) => {
    const url = new URL(req.url, 'http://x')
    if (url.pathname === '/echo') {
      const page = req.method === 'GET' && pages.get(url.searchParams.get('key'))
      res.writeHead(page ? 200 : 405, { 'Content-Type': 'application/json' }).end(page || '')
      return
    }
    let body = ''
    req.on('data', d => { body += d }).on('end', () => {
      const fields = Object.fromEntries(new URLSearchParams(req.method === 'POST' ? body : url.search))
      pages.set(String(++n), JSON.stringify(req.method === 'POST' ? g.post(fields) : g.get(fields)))
      res.writeHead(302, { Location: `/echo?key=${n}` }).end()
    })
  })
  return new Promise(done => server.listen(port, () => done(server)))
}
