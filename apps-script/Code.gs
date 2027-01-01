const TOKEN = 'CHANGE_ME';  // type the same value in the app
const HEADER = ['Hash','Exam','No','Question','Option A','Option B','Option C','Option D','Option E',
  'Correct Answer','Explanation','Subject','Updated'];

function doPost(e) {
  const data = JSON.parse(e.postData.contents);
  if (data.token !== TOKEN) return reply(false);
  const lock = LockService.getScriptLock();
  lock.waitLock(30000);
  try {
    const book = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = book.getSheetByName('Questions') || book.insertSheet('Questions');
    if (sheet.getLastRow() === 0) sheet.appendRow(HEADER);
    const hashes = sheet.getRange(1, 1, sheet.getLastRow(), 1).getValues().map(r => r[0]);
    data.questions.forEach(q => {
      const row = [q.hash, q.exams.join('; '), q.number || '', q.question, ...['A','B','C','D','E'].map(k => q.options[k] || ''),
        q.correct_answer, q.explanation, q.subject, new Date()]
        .map(v => typeof v === 'string' && /^[=+\-@]/.test(v) ? "'" + v : v);
      let at = hashes.indexOf(q.hash);
      if (at < 0) { at = hashes.length; hashes.push(q.hash); }
      sheet.getRange(at + 1, 1, 1, row.length).setValues([row]);
    });
    if (sheet.getLastRow() > 2) {
      sheet.getRange(2, 1, sheet.getLastRow() - 1, HEADER.length)
        .sort([{column: 2, ascending: true}, {column: 3, ascending: true}]);
    }
    return reply(true);
  } finally {
    lock.releaseLock();
  }
}

function reply(ok) {
  return ContentService.createTextOutput(JSON.stringify({ok: ok}))
    .setMimeType(ContentService.MimeType.JSON);
}

function doGet() {
  return ContentService.createTextOutput('Question Collector script is running');
}
