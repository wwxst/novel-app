// Local read-only query helper for pulled SQLite snapshots (node:sqlite).
// Usage: node q.mjs <dbPath> "<sql>"   |  node q.mjs <dbPath> --tables
import { DatabaseSync } from 'node:sqlite';
import { existsSync } from 'node:fs';

const dbPath = process.argv[2];
const sql = process.argv[3];
if (!dbPath || !existsSync(dbPath)) {
  console.error('missing db:', dbPath);
  process.exit(2);
}
const db = new DatabaseSync(dbPath, { readOnly: true });
if (sql === '--tables') {
  const rows = db.prepare("select type,name,tbl_name from sqlite_master where type in ('table','index','view') order by type,name").all();
  for (const r of rows) console.log(`${r.type}|${r.name}|${r.tbl_name}`);
} else {
  const stmt = db.prepare(sql);
  const rows = stmt.all();
  for (const r of rows) console.log(JSON.stringify(r));
}
db.close();
