// 1515 Client Server - keine Abhaengigkeiten, nur Node.js >= 18
const fs = require('fs'), path = require('path'), crypto = require('crypto'), os = require('os');
const PORT = process.env.PORT || 3000;
const CLIENT_VERSION = '2.0.0';
const CLIENT_FILE = '1515client-';
// Adresse, unter der der Client den Server erreicht (auch fuer /client.properties)
const PUBLIC_URL = process.env.PUBLIC_URL || ('http://localhost:' + PORT);
const DB_FILE = path.join(os.tmpdir(), 'db.json');

// ---- Dauerhafte Ablage ----
// Mit Upstash Redis (Vercel Marketplace -> Upstash) bleiben Nutzer und Sitzungen erhalten.
// Erkannt werden beide ueblichen Variablensaetze:
const KV_URL = process.env.KV_REST_API_URL || process.env.UPSTASH_REDIS_REST_URL || '';
const KV_TOKEN = process.env.KV_REST_API_TOKEN || process.env.UPSTASH_REDIS_REST_TOKEN || '';
const DB_KEY = '1515client:db';
const useKV = Boolean(KV_URL && KV_TOKEN);

async function kvGet(key) {
  const r = await fetch(`${KV_URL}/get/${encodeURIComponent(key)}`, {
    headers: { Authorization: `Bearer ${KV_TOKEN}` },
  });
  if (!r.ok) throw new Error('KV get ' + r.status);
  const j = await r.json();
  return j.result || null;
}
async function kvSet(key, value) {
  const r = await fetch(`${KV_URL}/set/${encodeURIComponent(key)}`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${KV_TOKEN}`, 'Content-Type': 'text/plain' },
    body: value,
  });
  if (!r.ok) throw new Error('KV set ' + r.status);
}
// Ordner mit den Seiten: beim Vercel-Deploy liegt ../server/public eine Ebene hoeher
const PUBLIC_DIR = (() => {
  const candidates = [
    path.join(process.cwd(), 'server', 'public'),
    path.join(__dirname, '..', '..', 'server', 'public'),
    path.join(__dirname, 'public')
  ];
  for (const c of candidates) { try { if (fs.existsSync(c)) return c; } catch {} }
  return candidates[0];
})();
let db = { users: {}, tokens: {}, logins: [] };
try { db = JSON.parse(fs.readFileSync(DB_FILE, 'utf8')); } catch {}
let pendingSave = null;
const save = () => {
  const json = JSON.stringify(db, null, 1);
  try { fs.writeFileSync(DB_FILE, json); } catch {}
  if (!useKV) return;
  // nicht blockierend, aber Schreibvorgaenge werden gebuendelt
  if (pendingSave) return;
  pendingSave = setTimeout(() => {
    pendingSave = null;
    kvSet(DB_KEY, JSON.stringify(db)).catch(() => {});
  }, 50);
};
const saveNow = async () => {
  const json = JSON.stringify(db, null, 1);
  try { fs.writeFileSync(DB_FILE, json); } catch {}
  if (useKV) await kvSet(DB_KEY, json).catch(() => {});
};

/** Beim Start: Datenbank aus KV laden (dauerhaft) - sonst aus /tmp. */
async function loadDb() {
  if (useKV) {
    try {
      const raw = await kvGet(DB_KEY);
      if (raw) { db = JSON.parse(raw); return; }
    } catch (e) { /* faellt auf /tmp zurueck */ }
  }
  try { db = JSON.parse(fs.readFileSync(DB_FILE, 'utf8')); } catch {}
}
const now = () => new Date().toISOString();

function hash(pw, salt) { return crypto.scryptSync(pw, salt, 64).toString('hex'); }
function makeUser(name, pw, admin) {
  const salt = crypto.randomBytes(16).toString('hex');
  return { name, salt, hash: hash(pw, salt), admin: !!admin, banned: false,
           created: now(), lastSeen: null, mcName: null, loginCount: 0 };
}
function checkPw(u, pw) {
  const a = Buffer.from(hash(pw, u.salt), 'hex'), b = Buffer.from(u.hash, 'hex');
  return a.length === b.length && crypto.timingSafeEqual(a, b);
}

// Admin-Account (fest): novaFynn1515 / testnova1  (Anmeldename bleibt so)
const ADMIN_NAME = 'novafynn1515';
const ADMIN_PASS = 'testnova1';
{
  const existing = db.users[ADMIN_NAME];
  if (!existing) {
    db.users[ADMIN_NAME] = makeUser(ADMIN_NAME, ADMIN_PASS, true);
    save();
    console.log(`Admin-Account angelegt: ${ADMIN_NAME}`);
  } else {
    existing.admin = true;
    existing.banned = false;
    if (!checkPw(existing, ADMIN_PASS)) {
      const salt = crypto.randomBytes(16).toString('hex');
      existing.salt = salt; existing.hash = hash(ADMIN_PASS, salt);
    }
    save();
  }
}

// einfaches Rate-Limit: 20 Auth-Anfragen pro Minute und IP
const hits = new Map();
function limited(ip) {
  const t = Date.now(), arr = (hits.get(ip) || []).filter(x => t - x < 60000);
  arr.push(t); hits.set(ip, arr); return arr.length > 20;
}

function body(req) {
  return new Promise(res => {
    let d = ''; req.on('data', c => { d += c; if (d.length > 10000) req.destroy(); });
    req.on('end', () => { try { res(JSON.parse(d || '{}')); } catch { res({}); } });
  });
}
const send = (res, code, obj) => { res.writeHead(code, { 'Content-Type': 'application/json' }); res.end(JSON.stringify(obj)); };
function authUser(req, adminOnly) {
  const t = (req.headers.authorization || '').replace('Bearer ', '');
  const s = db.tokens[t]; if (!s) return null;
  const u = db.users[s.user]; if (!u || u.banned) return null;
  if (adminOnly && !u.admin) return null;
  // Admin-Token bleiben gueltig (Admin-Panel)
  if (s.kind === 'admin') return u;
  // Token ist nur gueltig, solange er die aktive Sitzung ist und die Sitzung lebt
  if (u.session && u.session.token && u.session.token !== t) return null;
  if (!isOnline(u)) {
    // Sitzung ist abgelaufen (Tab/Spiel zu): Zugang freigeben
    endSession(u);
    return null;
  }
  return u;
}
// "online" = angemeldet, Token gueltig, Ping frisch.
// Client (Spiel) meldet sich alle 10 s -> 20 s Fenster: Spiel zu = sofort frei.
// Web (Browser) meldet sich alle 15 s -> 45 s Fenster.
const CLIENT_WINDOW_MS = 20 * 1000;
const WEB_WINDOW_MS = 45 * 1000;
function sessionKind(u) {
  if (!u || !u.session) return 'client';
  return u.session.kind === 'web' ? 'web' : 'client';
}
function isOnline(u) {
  if (!u || !u.session || !u.session.active || !u.session.token) return false;
  if (!db.tokens[u.session.token]) return false;
  const t = Date.parse(u.lastSeen || 0);
  const win = sessionKind(u) === 'web' ? WEB_WINDOW_MS : CLIENT_WINDOW_MS;
  return Date.now() - t < win;
}
/** Beendet die Sitzung eines Zugangs und macht ihn sofort wieder frei. */
function endSession(u) {
  if (!u || !u.session) return;
  if (u.session.token) delete db.tokens[u.session.token];
  u.session.active = false;
  u.session.token = null;
  save();
}

function newToken(u, kind) {
  const t = crypto.randomBytes(32).toString('hex');
  db.tokens[t] = { user: u.name, kind, created: now() };
  return t;
}

const NAME_RE = /^[A-Za-z0-9_]{3,16}$/;
const MC_RE = /^[A-Za-z0-9_]{1,16}$/;

async function handler(req, res) {
  const ip = req.socket.remoteAddress, url = req.url.split('?')[0];
  // Health-Check fuer start.js
  if (req.method === 'GET' && url === '/api/health') {
    return send(res, 200, { name: '1515client-server', ok: true, port: Number(PORT) });
  }
  if (req.method === 'GET' && url === '/client.properties') {
    res.writeHead(200, { 'Content-Type': 'text/plain; charset=utf-8' });
    return res.end(`server_url=${PUBLIC_URL}\n`);
  }
  // Dashboard nur mit aktiver Anmeldung - sonst zur Zugang-Seite
  if (req.method === 'GET' && url === '/dashboard') {
    const cookieToken = (req.headers.cookie || '').match(/(?:^|;\s*)1515_session=([^;]+)/);
    const t = cookieToken ? decodeURIComponent(cookieToken[1]) : null;
    const s = t ? db.tokens[t] : null;
    const u = s ? db.users[s.user] : null;
    const ok = u && !u.banned && u.session && u.session.kind === 'web'
      && u.session.token === t && isOnline(u);
    if (!ok) {
      if (u && u.session && u.session.kind === 'web' && !isOnline(u)) endSession(u);
      res.writeHead(302, { Location: '/zugang?login=1' });
      return res.end();
    }
    const f = path.join(PUBLIC_DIR, 'dashboard.html');
    res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
    return res.end(fs.readFileSync(f));
  }
  // SEO-Dateien (robots.txt / sitemap.xml) und Google-Bestaetigung aus public/ ausliefern
  if (req.method === 'GET' && (/^\/(robots\.txt|sitemap\.xml|google[a-z0-9]*\.html)$/.test(url))) {
    const f = path.join(PUBLIC_DIR, url.slice(1));
    if (fs.existsSync(f)) {
      const type = url.endsWith('.xml') ? 'application/xml; charset=utf-8'
        : url.endsWith('.txt') ? 'text/plain; charset=utf-8' : 'text/html; charset=utf-8';
      res.writeHead(200, { 'Content-Type': type });
      return res.end(fs.readFileSync(f));
    }
  }
  if (req.method === 'GET' && ['/', '/admin', '/konto', '/modules', '/zugang', '/discord'].includes(url)) {
    const file = { '/': 'index.html', '/admin': 'admin.html', '/konto': 'konto.html',
                   '/dashboard': 'dashboard.html', '/modules': 'modules.html', '/zugang': 'zugang.html',
                   '/discord': 'discord.html' }[url];
    const f = path.join(PUBLIC_DIR, file);
    res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' }); return res.end(fs.readFileSync(f));
  }
  const getRoutes = ['/api/admin/data', '/api/online', '/download/client.jar', '/api/version', '/api/modules'];
  if (req.method !== 'POST' && !(req.method === 'GET' && getRoutes.includes(url))) return send(res, 404, { error: 'not found' });
  const b = req.method === 'POST' ? await body(req) : {};
  const authRoute = ['/api/register', '/api/login', '/api/admin/login'].includes(url);
  if (authRoute && limited(ip)) return send(res, 429, { error: 'Zu viele Versuche, warte kurz.' });

  if (url === '/api/register') {
    return send(res, 403, { error: 'Zugang gibt es nur direkt bei fynn1515 (Discord)' });
  }
  if (url === '/api/login' || url === '/api/admin/login') {
    const n = String(b.username || '').toLowerCase(), u = db.users[n];
    if (!u || !checkPw(u, String(b.password || ''))) return send(res, 401, { error: 'Falscher Benutzername oder Passwort' });
    if (u.banned) return send(res, 403, { error: 'Dieser Account ist gesperrt' });
    if (url === '/api/admin/login') {
      if (!u.admin) return send(res, 403, { error: 'Kein Admin' });
      const t = newToken(u, 'admin'); save(); return send(res, 200, { token: t });
    }
    const mc = MC_RE.test(String(b.mcName || '')) ? String(b.mcName) : null;
    // Ein Zugang = eine Person/Geraet: gleiche Geraete-ID darf die Sitzung uebernehmen,
    // ein anderes Geraet bekommt einen Fehler, solange der Zugang laeuft.
    const dev = String(b.device || '').slice(0, 64) || null;
    const kind = b.web ? 'web' : 'client';
    if (!isOnline(u) && u.session && u.session.token) {
      endSession(u); // alte, abgelaufene Sitzung aufraeumen
    }
    if (isOnline(u) && u.session && u.session.token) {
      const sameDevice = dev && u.session.device && dev === u.session.device;
      const sameKind = sessionKind(u) === kind;
      // Regel: ein Zugang = ein Geraet. Das Dashboard (Web) darf aber jederzeit
      // zusaetzlich zum laufenden Spiel geoeffnet werden - es zeigt nur Infos.
      // Gesperrt wird nur das Spiel, wenn derselbe Zugang schon im Spiel laeuft
      // (egal auf welchem Geraet) oder das Dashboard auf einem anderen Geraet offen ist.
      const otherWebOnOtherDevice = sessionKind(u) === 'web' && !sameDevice;
      const gameAlreadyRunning = kind === 'client' && sessionKind(u) === 'client';
      if (otherWebOnOtherDevice || gameAlreadyRunning) {
        return send(res, 409, { error: 'Dieser Zugang laeuft schon im Spiel - ein Zugang = ein Spieler. Erst im Spiel auf "Abmelden" (Ende-Taste), dann neu anmelden.' });
      }
      delete db.tokens[u.session.token];
    }
    // Reihenfolge wichtig: neue Nutzer haben noch keine session (null) -
    // erst anlegen, dann Felder setzen.
    if (!u.session) u.session = { since: now(), token: null };
    u.session.device = dev;
    u.lastSeen = now(); u.mcName = mc; u.loginCount++;
    const sess = u.session;
    sess.since = now(); sess.mcName = mc; sess.active = true;
    db.logins.push({ user: u.name, mcName: mc, time: now() });
    if (db.logins.length > 5000) db.logins.shift();
    const t = newToken(u, kind); sess.token = t; sess.kind = kind; save();
    const headers = {};
    if (kind === 'web') {
      headers['Set-Cookie'] = '1515_session=' + t + '; Path=/; SameSite=Lax; Max-Age=86400';
    }
    res.writeHead(200, { 'Content-Type': 'application/json', ...headers });
    return res.end(JSON.stringify({ token: t, user: u.name, kind, message: u.message || null }));
  }
  if (url === '/api/version') {
    const f = path.join(process.cwd(), 'server', 'download', CLIENT_FILE + CLIENT_VERSION + '.jar');
    let size = 0, updated = null;
    try { const st = fs.statSync(f); size = st.size; updated = st.mtime.toISOString(); } catch (e) {}
    return send(res, 200, { version: CLIENT_VERSION, file: CLIENT_FILE + CLIENT_VERSION + '.jar',
                            size, updated, mc: '1.21.11', loader: 'Fabric' });
  }
  if (url === '/api/password') {
    const u = authUser(req); if (!u) return send(res, 401, { error: 'ungueltig' });
    const neu = String(b.password || '');
    if (neu.length < 6 || neu.length > 100) return send(res, 400, { error: 'Passwort: mindestens 6 Zeichen' });
    const salt = crypto.randomBytes(16).toString('hex');
    u.salt = salt; u.hash = hash(neu, salt); save();
    return send(res, 200, { ok: true });
  }
  if (url === '/api/ping') {
    const t = (req.headers.authorization || '').replace('Bearer ', '');
    const u = authUser(req); if (!u) return send(res, 401, { error: 'ungueltig' });
    // Wurde die Sitzung woanders uebernommen, ist dieser Token nicht mehr aktiv
    if (u.session && u.session.token && u.session.token !== t) {
      delete db.tokens[t]; save();
      return send(res, 401, { error: 'Auf einem anderen Gerät angemeldet' });
    }
    u.lastSeen = now();
    if (u.session) u.session.active = true;
    // Spielzustand aus dem Client (Menue / Singleplayer / Multiplayer-Server)
    if (b && typeof b.mode === 'string') {
        u.session.mode = ['menu', 'singleplayer', 'multiplayer'].includes(b.mode) ? b.mode : 'menu';
        u.session.server = String(b.server || '').slice(0, 120);
        u.session.world = String(b.world || '').slice(0, 120);
        u.session.clientVersion = String(b.version || '').slice(0, 20);
        u.session.modeSince = u.session.modeSince && u.session.modeKey === u.session.mode + '|' + u.session.server
            ? u.session.modeSince : now();
        u.session.modeKey = u.session.mode + '|' + u.session.server;
    }
    save();
    return send(res, 200, { ok: true, version: CLIENT_VERSION, user: u.name });
  }
  if (url === '/api/logout') {
    let t = (req.headers.authorization || '').replace('Bearer ', '');
    const logoutBody = b;
    if (!t && logoutBody.token) t = String(logoutBody.token); // Tab geschlossen (sendBeacon)
    const s = db.tokens[t];
    if (s) {
      const u = db.users[s.user];
      if (u && u.session) { u.session.active = false; u.session.token = null; }
      delete db.tokens[t]; save();
    }
    res.writeHead(200, { 'Content-Type': 'application/json',
      'Set-Cookie': '1515_session=; Path=/; SameSite=Lax; Max-Age=0' });
    return res.end(JSON.stringify({ ok: true }));
  }
  if (url === '/download/client.jar') {
    // Download gibt es nur mit gueltigem Login
    if (!authUser(req)) return send(res, 401, { error: 'Bitte erst anmelden' });
    const f = path.join(process.cwd(), 'server', 'download', CLIENT_FILE + CLIENT_VERSION + '.jar');
    if (!fs.existsSync(f)) return send(res, 404, { error: 'Datei fehlt' });
    res.writeHead(200, { 'Content-Type': 'application/java-archive',
      'Content-Disposition': 'attachment; filename="' + CLIENT_FILE + CLIENT_VERSION + '.jar"' });
    return res.end(fs.readFileSync(f));
  }
  if (url === '/api/modules') {
    // Module kommen direkt aus modules.json - Client und Webseite nutzen dieselbe Liste
    const f = path.join(process.cwd(), 'server', 'modules.json');
    if (!fs.existsSync(f)) return send(res, 404, { error: 'modules.json fehlt' });
    res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
    return res.end(fs.readFileSync(f));
  }
  if (url === '/api/online') {
    if (!authUser(req, true)) return send(res, 401, { error: 'nur fuer Admins' });
    const online = Object.values(db.users).filter(isOnline)
      .map(u => ({ name: u.name, mcName: u.session.mcName, since: u.session.since, lastSeen: u.lastSeen,
                   kind: sessionKind(u), mode: u.session.mode || 'menu', server: u.session.server || '',
                   world: u.session.world || '', modeSince: u.session.modeSince || u.session.since,
                   clientVersion: u.session.clientVersion || '' }));
    return send(res, 200, { online, count: online.length, registered: Object.keys(db.users).length });
  }
  if (url === '/api/admin/data') {
    if (!authUser(req, true)) return send(res, 401, { error: 'nicht erlaubt' });
    const users = Object.values(db.users).map(({ salt, hash, ...r }) => ({
      ...r,
      online: isOnline(db.users[r.name]),
      since: r.session ? r.session.since : null,
      kind: r.session ? sessionKind(db.users[r.name]) : null,
      mode: r.session ? (r.session.mode || 'menu') : null,
      server: r.session ? (r.session.server || '') : '',
      world: r.session ? (r.session.world || '') : '',
      modeSince: r.session ? (r.session.modeSince || r.session.since) : null,
      clientVersion: r.session ? (r.session.clientVersion || '') : '',
    }));
    const onlineCount = users.filter(u => u.online).length;
    return send(res, 200, { users, onlineCount, logins: db.logins.slice(-200).reverse() });
  }
  if (url === '/api/admin/ban') {
    if (!authUser(req, true)) return send(res, 401, { error: 'nicht erlaubt' });
    const u = db.users[String(b.username || '').toLowerCase()];
    if (!u || u.admin) return send(res, 400, { error: 'nicht moeglich' });
    u.banned = !!b.banned;
    if (u.banned) for (const t in db.tokens) if (db.tokens[t].user === u.name) delete db.tokens[t];
    save(); return send(res, 200, { ok: true });
  }
  if (url === '/api/admin/user') {
    if (!authUser(req, true)) return send(res, 401, { error: 'nicht erlaubt' });
    const n = String(b.username || '').toLowerCase(), pw = String(b.password || '');
    if (!NAME_RE.test(n)) return send(res, 400, { error: 'Name: 3-16 Zeichen (a-z, 0-9, _)' });
    if (pw.length < 1 || pw.length > 100) return send(res, 400, { error: 'Bitte ein Passwort eingeben' });
    if (db.users[n]) return send(res, 409, { error: 'Diesen Namen gibt es schon' });
    db.users[n] = makeUser(n, pw, false);
    save();
    return send(res, 200, { ok: true, username: n });
  }
  if (url === '/api/admin/password') {
    if (!authUser(req, true)) return send(res, 401, { error: 'nicht erlaubt' });
    const u = db.users[String(b.username || '').toLowerCase()];
    if (!u) return send(res, 400, { error: 'unbekannt' });
    const pw = String(b.password || '');
    if (pw.length < 1 || pw.length > 100) return send(res, 400, { error: 'Bitte ein Passwort eingeben' });
    const salt = crypto.randomBytes(16).toString('hex');
    u.salt = salt; u.hash = hash(pw, salt);
    u.banned = false;
    save(); return send(res, 200, { ok: true });
  }
  if (url === '/api/admin/delete') {
    if (!authUser(req, true)) return send(res, 401, { error: 'nicht erlaubt' });
    const n = String(b.username || '').toLowerCase(), u = db.users[n];
    if (!u || u.admin) return send(res, 400, { error: 'nicht moeglich' });
    delete db.users[n];
    for (const t in db.tokens) if (db.tokens[t].user === n) delete db.tokens[t];
    save(); return send(res, 200, { ok: true });
  }
  if (url === '/api/admin/message') {
    if (!authUser(req, true)) return send(res, 401, { error: 'nicht erlaubt' });
    const u = db.users[String(b.username || '').toLowerCase()];
    if (!u) return send(res, 400, { error: 'unbekannt' });
    u.message = String(b.message || '').slice(0, 200) || null;
    save(); return send(res, 200, { ok: true });
  }
  send(res, 404, { error: 'not found' });
}

// ---- Vercel: als Serverless-Funktion exportieren ----
let dbReady = null;
module.exports = async (req, res) => {
  req.url = req.url || '/';
  if (!dbReady) dbReady = loadDb();
  await dbReady;
  return handler(req, res);
};
