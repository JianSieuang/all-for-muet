// MUET Writing Kit server: serves the study page and keeps progress in SQLite.
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const { DatabaseSync } = require('node:sqlite');

const PORT = Number(process.env.PORT || 8080);
const DATA_DIR = process.env.DATA_DIR || path.join(__dirname, 'data');
const PASSWORD = process.env.APP_PASSWORD || '';
const PROFILE = process.env.PROFILE || 'me';
const PUBLIC = path.join(__dirname, 'public');
const TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.webmanifest': 'application/manifest+json',
  '.png': 'image/png',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
};

fs.mkdirSync(DATA_DIR, { recursive: true });
const db = new DatabaseSync(path.join(DATA_DIR, 'progress.db'));
db.exec(`
  PRAGMA journal_mode = WAL;
  CREATE TABLE IF NOT EXISTS progress (
    profile TEXT PRIMARY KEY,
    data    TEXT NOT NULL,
    updated INTEGER NOT NULL
  );
  CREATE TABLE IF NOT EXISTS results (
    id      TEXT PRIMARY KEY,
    profile TEXT NOT NULL,
    at      INTEGER NOT NULL,
    kind    TEXT NOT NULL,   -- v = vocabulary, g = grammar
    label   TEXT NOT NULL,
    score   INTEGER NOT NULL,
    total   INTEGER NOT NULL,
    wrong   TEXT NOT NULL    -- JSON array
  );
  CREATE INDEX IF NOT EXISTS results_at ON results (profile, at);
`);
const getProgress = db.prepare('SELECT data, updated FROM progress WHERE profile = ?');
const putProgress = db.prepare(`INSERT INTO progress (profile, data, updated) VALUES (?, ?, ?)
  ON CONFLICT(profile) DO UPDATE SET data = excluded.data, updated = excluded.updated`);
const addResult = db.prepare(`INSERT OR IGNORE INTO results (id, profile, at, kind, label, score, total, wrong)
  VALUES (?, ?, ?, ?, ?, ?, ?, ?)`);
const listResults = db.prepare('SELECT id, at, kind, label, score, total, wrong FROM results WHERE profile = ? ORDER BY at DESC LIMIT ?');

const send = (res, code, body, type = 'application/json; charset=utf-8') => {
  res.writeHead(code, { 'content-type': type, 'cache-control': 'no-store', 'x-content-type-options': 'nosniff' });
  res.end(typeof body === 'string' || Buffer.isBuffer(body) ? body : JSON.stringify(body));
};

const authorised = req => {
  if (!PASSWORD) return true;
  const m = /^Basic (.+)$/.exec(req.headers.authorization || '');
  if (!m) return false;
  const pass = Buffer.from(m[1], 'base64').toString().split(':').slice(1).join(':');
  const a = Buffer.from(pass), b = Buffer.from(PASSWORD);
  return a.length === b.length && crypto.timingSafeEqual(a, b);
};

const readBody = req => new Promise((resolve, reject) => {
  let size = 0; const chunks = [];
  req.on('data', c => { size += c.length; if (size > 2_000_000) { reject(new Error('too large')); req.destroy(); } else chunks.push(c); });
  req.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
  req.on('error', reject);
});

const clean = d => ({
  known: Array.isArray(d.known) ? d.known.filter(x => typeof x === 'string').slice(0, 5000) : [],
  best: d.best && typeof d.best === 'object' ? d.best : {},
  gbest: d.gbest && typeof d.gbest === 'object' ? d.gbest : {},
  chk: Array.isArray(d.chk) ? d.chk.map(Boolean).slice(0, 50) : [],
  hist: Array.isArray(d.hist) ? d.hist.filter(h => h && typeof h === 'object' && typeof h.id === 'string').slice(-200) : [],
  lv: d.lv && typeof d.lv === 'object'
    ? { now: String(d.lv.now || '').slice(0, 8), goal: String(d.lv.goal || '').slice(0, 8), at: Number(d.lv.at) || 0 }
    : undefined,
  updated: Number(d.updated) || Date.now(),
});

const server = http.createServer(async (req, res) => {
  try {
    const url = new URL(req.url, 'http://localhost');
    const p = url.pathname;

    // Docker's health check calls this without a password; it reveals nothing.
    if (p === '/api/health') return send(res, 200, { ok: true });

    if (!authorised(req)) {
      res.writeHead(401, { 'www-authenticate': 'Basic realm="MUET Writing Kit"' });
      return res.end('Password required');
    }

    if (p === '/api/progress' && req.method === 'GET') {
      const row = getProgress.get(PROFILE);
      return send(res, 200, { data: row ? JSON.parse(row.data) : null });
    }

    if (p === '/api/progress' && req.method === 'PUT') {
      let d;
      try { d = clean(JSON.parse(await readBody(req))); } catch { return send(res, 400, { error: 'bad body' }); }
      db.exec('BEGIN');
      try {
        putProgress.run(PROFILE, JSON.stringify(d), d.updated);
        for (const h of d.hist) {
          addResult.run(h.id, PROFILE, Number(h.at) || 0, h.k === 'g' ? 'g' : 'v', String(h.l || ''),
            Number(h.s) || 0, Number(h.n) || 0, JSON.stringify(Array.isArray(h.w) ? h.w : []));
        }
        db.exec('COMMIT');
      } catch (e) { db.exec('ROLLBACK'); throw e; }
      return send(res, 200, { ok: true, updated: d.updated });
    }

    if (p === '/api/results' && req.method === 'GET') {
      const limit = Math.min(Number(url.searchParams.get('limit')) || 100, 1000);
      const rows = listResults.all(PROFILE, limit).map(r => ({ ...r, wrong: JSON.parse(r.wrong) }));
      return send(res, 200, { results: rows });
    }

    if (req.method === 'GET' || req.method === 'HEAD') {
      const file = path.normalize(path.join(PUBLIC, p === '/' ? 'index.html' : decodeURIComponent(p)));
      const type = TYPES[path.extname(file)];
      if (type && file.startsWith(PUBLIC + path.sep) && fs.existsSync(file) && fs.statSync(file).isFile()) {
        res.writeHead(200, {
          'content-type': type,
          'cache-control': type.startsWith('text/html') ? 'no-cache' : 'public, max-age=86400',
          'x-content-type-options': 'nosniff',
        });
        return req.method === 'HEAD' ? res.end() : fs.createReadStream(file).pipe(res);
      }
    }

    return send(res, 404, { error: 'not found' });
  } catch (e) {
    console.error(e);
    return send(res, 500, { error: 'server error' });
  }
});

server.listen(PORT, () => console.log(`MUET Writing Kit on http://localhost:${PORT} (data in ${DATA_DIR})`));
for (const sig of ['SIGINT', 'SIGTERM']) process.on(sig, () => { server.close(); db.close(); process.exit(0); });
