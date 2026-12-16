/**
 * Gives out Google Play promo codes from this Sheet, one per phone, to apps that use Publishly Kit's
 * kit-drops. The setup guide is next to this file: drops-sheet/README.md.
 *
 * The Sheet stays private. People can only reach the two functions doGet and doPost, once you have
 * deployed this as a web app:
 *
 *   GET  ?drop=winter                  {"total":50,"left":12}, with "status":"soon" or "over" outside its times
 *   POST drop=winter&phone=<a number>  {"code":"..."} or {"status":"soon" | "gone" | "over" | "busy"}
 *
 * The same phone gets the same code again. Nothing is given before a drop's start, whatever the app says.
 *
 * @OnlyCurrentDoc
 */

var CODES = 'Codes'; // code, drop, given to, given at
var DROPS = 'Drops'; // id, start, end

// ---------------------------------------------------------------- what the phones ask

function doGet(e) {
  var drop = param_(e, 'drop');
  if (!drop) return reply_({ status: 'ok', note: 'It works. Put this address in drops.json as "codes".' });
  return reply_(count_(drop, new Date()));
}

function doPost(e) {
  return reply_(give_(param_(e, 'drop'), param_(e, 'phone'), new Date()));
}

/** How many codes a drop has and how many are left. Kept for 20 seconds, as many phones ask at once. */
function count_(drop, now) {
  var cache = CacheService.getScriptCache();
  var kept = cache.get(cacheKey_(drop));
  var known = kept ? JSON.parse(kept) : null;
  if (!known) {
    var times = times_(drop);
    if (times.note) return { status: 'unknown', note: times.note };
    var mine = codes_().filter(function (row) { return row.drop === drop; });
    known = {
      total: mine.length,
      left: mine.filter(function (row) { return !row.phone; }).length,
      start: times.start,
      end: times.end
    };
    cache.put(cacheKey_(drop), JSON.stringify(known), 20);
  }
  var answer = { total: known.total, left: known.left };
  if (now.getTime() < known.start) answer.status = 'soon';
  else if (known.end && now.getTime() >= known.end) answer.status = 'over';
  return answer;
}

/** This phone's code: the one it has already, or the next free one. */
function give_(drop, phone, now) {
  if (!drop) return { status: 'unknown', note: 'No drop in the request.' };
  // The kit sends a random UUID. Checked, because it is written into the Sheet
  if (!/^[A-Za-z0-9][A-Za-z0-9-]{7,63}$/.test(phone)) return { status: 'unknown', note: 'No phone in the request.' };

  // One phone at a time from here, or two would get the same code
  var lock = LockService.getScriptLock();
  if (!lock.tryLock(20000)) return { status: 'busy' };
  try {
    var times = times_(drop);
    if (times.note) return { status: 'unknown', note: times.note };
    if (now.getTime() < times.start) return { status: 'soon' };

    var mine = codes_().filter(function (row) { return row.drop === drop; });
    var had = mine.filter(function (row) { return row.phone === phone; })[0];
    if (had) return { code: had.code };
    if (times.end && now.getTime() >= times.end) return { status: 'over' };

    var free = mine.filter(function (row) { return !row.phone; })[0];
    if (!free) return { status: 'gone' };
    sheet_(CODES).getRange(free.row, 3, 1, 2).setValues([[phone, now]]);
    // Written before the next phone gets its turn and before this one hears its code
    SpreadsheetApp.flush();
    CacheService.getScriptCache().remove(cacheKey_(drop));
    return { code: free.code };
  } finally {
    lock.releaseLock();
  }
}

// ---------------------------------------------------------------- reading the two tabs

function codes_() {
  return rows_(CODES, 4).map(function (cells, i) {
    return { row: i + 2, code: cells[0], drop: cells[1], phone: cells[2] };
  }).filter(function (row) { return isCode_(row.code); });
}

/** {start, end} of a drop in milliseconds, or {note} saying what is wrong with its row. */
function times_(drop) {
  var row = rows_(DROPS, 3).filter(function (cells) { return cells[0] === drop; })[0];
  if (!row) return { note: 'The Drops tab has no drop with the id "' + drop + '".' };
  var start = time_(row[1]);
  var end = row[2] ? time_(row[2]) : null;
  if (!start) return { note: 'The start of "' + drop + '" is not a time like 2026-12-20T14:00:00Z.' };
  if (row[2] && !end) return { note: 'The end of "' + drop + '" is not a time like 2026-12-21T14:00:00Z.' };
  return { start: start, end: end };
}

/** The rows under the titles, as the text you see in the cells. */
function rows_(name, columns) {
  var sheet = sheet_(name);
  var last = sheet.getLastRow();
  if (last < 2) return [];
  return sheet.getRange(2, 1, last - 1, columns).getDisplayValues().map(function (cells) {
    return cells.map(function (cell) { return String(cell).trim(); });
  });
}

function sheet_(name) {
  var sheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName(name);
  if (!sheet) throw new Error('There is no "' + name + '" tab. Run setUp once.');
  return sheet;
}

/** A time in UTC as milliseconds, or null: the same text as in drops.json, with or without the Z. */
function time_(text) {
  var parts = /^(\d{4}-\d\d-\d\d)[T ](\d\d:\d\d)(:\d\d)?(?:\.\d+)?(Z|[+-]\d\d:\d\d)?$/.exec(String(text).trim());
  if (!parts) return null;
  var at = new Date(parts[1] + 'T' + parts[2] + (parts[3] || ':00') + (parts[4] || 'Z')).getTime();
  return isNaN(at) ? null : at;
}

/** A Play code is letters and digits only. The titles of a CSV are not one. */
function isCode_(text) {
  return /^[A-Za-z0-9]{10,30}$/.test(text) && !/^(promo|promotion|redeem|redemption)codes?$/i.test(text);
}

function param_(e, name) {
  return String((e && e.parameter && e.parameter[name]) || '').trim().slice(0, 100);
}

function cacheKey_(drop) {
  return 'count:' + drop;
}

function reply_(answer) {
  return ContentService.createTextOutput(JSON.stringify(answer)).setMimeType(ContentService.MimeType.JSON);
}

// ---------------------------------------------------------------- the menu in the Sheet

function onOpen() {
  SpreadsheetApp.getUi().createMenu('Code drops')
    .addItem('1. Set up the tabs', 'setUp')
    .addItem('2. Add codes from Play Console…', 'askForCodes')
    .addItem('3. Check this Sheet', 'check')
    .addToUi();
}

/** Makes the two tabs. Safe to run again: tabs that are there stay as they are. */
function setUp() {
  var book = SpreadsheetApp.getActiveSpreadsheet();
  var made = [
    [CODES, ['code', 'drop', 'given to', 'given at'], [260, 120, 300, 160]],
    [DROPS, ['id', 'start', 'end'], [160, 200, 200]]
  ].filter(function (tab) {
    if (book.getSheetByName(tab[0])) return false;
    var sheet = book.insertSheet(tab[0]);
    sheet.getRange(1, 1, 1, tab[1].length).setValues([tab[1]]).setFontWeight('bold');
    sheet.setFrozenRows(1);
    tab[2].forEach(function (width, i) { sheet.setColumnWidth(i + 1, width); });
    // As plain text, or Google turns some codes into numbers and some times into dates
    sheet.getRange(1, 1, sheet.getMaxRows(), 3).setNumberFormat('@');
    if (tab[0] === DROPS) sheet.getRange('B1').setNote('In UTC, the same text as in drops.json: 2026-12-20T14:00:00Z');
    return true;
  });
  tell_(made.length ? 'The tabs are ready. Next: "Add codes from Play Console".' : 'The tabs were there already.');
}

function askForCodes() {
  var page = '<style>body{font:14px Arial,sans-serif}label{display:block;margin:12px 0 4px}input,textarea{width:100%;box-sizing:border-box;padding:6px}'
    + 'button{margin-top:14px;padding:8px 18px}</style>'
    + '<label>For which drop? (its id, for example winter)</label><input id="drop">'
    + '<label>The CSV from Play Console</label><input id="file" type="file" accept=".csv,.txt">'
    + '<label>or paste the codes, one per line</label><textarea id="text" rows="5"></textarea>'
    + '<button id="add">Add codes</button><p id="say"></p>'
    + '<script>var $=function(id){return document.getElementById(id)};'
    + '$("file").onchange=function(){var r=new FileReader();r.onload=function(){$("text").value=r.result};r.readAsText($("file").files[0])};'
    + '$("add").onclick=function(){$("add").disabled=true;$("say").textContent="Adding…";'
    + 'var done=function(t){$("say").textContent=t.message||t;$("add").disabled=false};'
    + 'google.script.run.withSuccessHandler(done).withFailureHandler(done).addCodes($("drop").value,$("text").value)}</scr' + 'ipt>';
  SpreadsheetApp.getUi().showModalDialog(HtmlService.createHtmlOutput(page).setWidth(420).setHeight(360), 'Add codes');
}

/** Puts the codes of a CSV (or one per line) under the others, for one drop. Codes that are there already are left out. */
function addCodes(drop, text) {
  drop = String(drop || '').trim();
  if (!drop) throw new Error('Write the id of the drop first.');
  var sheet = sheet_(CODES);
  var known = {};
  rows_(CODES, 1).forEach(function (cells) { known[cells[0].toUpperCase()] = true; });
  var repeated = 0;
  var fresh = [];
  String(text || '').replace(/^\uFEFF/, '').split(/\r\n|\r|\n/).forEach(function (line) {
    // The first cell of the line that looks like a code, wherever Play Console puts it
    var code = line.split(/[,;\t]/).map(function (cell) { return cell.replace(/^[\s"']+|[\s"']+$/g, ''); }).filter(isCode_)[0];
    if (!code) return;
    code = code.toUpperCase();
    if (known[code]) { repeated++; return; }
    known[code] = true;
    fresh.push([code, drop]);
  });
  if (!fresh.length) throw new Error(repeated ? 'All of these codes are in the Sheet already.' : 'No codes found in that.');
  var room = sheet.getLastRow() + fresh.length - sheet.getMaxRows();
  if (room > 0) sheet.insertRowsAfter(sheet.getMaxRows(), room);
  var place = sheet.getRange(sheet.getLastRow() + 1, 1, fresh.length, 2);
  place.setNumberFormat('@');
  place.setValues(fresh);
  SpreadsheetApp.flush();
  CacheService.getScriptCache().remove(cacheKey_(drop));
  return fresh.length + ' codes added for "' + drop + '".' + (repeated ? ' ' + repeated + ' were there already.' : '');
}

/** Says where each drop stands, and what is wrong in the two tabs. */
function check() {
  var zone = SpreadsheetApp.getActiveSpreadsheet().getSpreadsheetTimeZone();
  var show = function (at) { return Utilities.formatDate(new Date(at), zone, 'd MMM yyyy, HH:mm'); };
  var ids = rows_(DROPS, 1).map(function (cells) { return cells[0]; }).filter(String);
  var all = codes_();
  var lines = ids.map(function (id) {
    CacheService.getScriptCache().remove(cacheKey_(id));
    var times = times_(id);
    if (times.note) return id + ': ' + times.note;
    var count = count_(id, new Date());
    return id + ': ' + count.left + ' of ' + count.total + ' codes left, ' + show(times.start) + (times.end ? ' to ' + show(times.end) : ', no end')
      + ' (' + zone + '), ' + ({ soon: 'not started', over: 'over' }[count.status] || 'giving out codes now');
  });
  var lost = all.filter(function (row) { return ids.indexOf(row.drop) < 0; }).length;
  if (lost) lines.push(lost + ' codes are for a drop that is not in the Drops tab. Nobody can get them.');
  tell_(lines.join('\n\n') || 'The Drops tab is empty. Write the id and the start of your drop there.');
}

function tell_(text) {
  SpreadsheetApp.getUi().alert(text);
}
