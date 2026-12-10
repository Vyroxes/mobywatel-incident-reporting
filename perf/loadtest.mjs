// Test obciążenia API zgłoszeń: pełna droga zgłoszenia (DPoP, API, AI, rejestry, reguły, e-mail).
// Działa jak makieta mObywatela (te same klucze), ale bez jej limitu na IP. Każde zgłoszenie ma inny
// pseudonim użytkownika, żeby nie wpaść w limit 20 zgłoszeń na godzinę na osobę.
// Uruchomienie w sieci Compose (patrz perf/run.ps1):
//   node /perf/loadtest.mjs --n 200 --label 9b-200
import fs from 'node:fs';
import crypto from 'node:crypto';

const arg = (name, def) => { const i = process.argv.indexOf('--' + name); return i > 0 ? process.argv[i + 1] : def; };
const N = Number(arg('n', 10));
const CONCURRENCY = Number(arg('concurrency', N));
const LABEL = arg('label', 'run');
const SEQUENTIAL = process.argv.includes('--sequential');
const LAT = Number(arg('lat', 50.856412));
const LON = Number(arg('lon', 20.596837));
const PHOTO = fs.readFileSync(arg('photo', '/perf/wrak.jpg'));
const API = (process.env.API_URL || 'http://backend:8090').replace(/\/$/, '');
const TOKEN_URL = process.env.TOKEN_URL || 'http://localhost:8181/realms/mobywatel-incident-reporting/protocol/openid-connect/token';
const TOKEN_INTERNAL_URL = process.env.TOKEN_INTERNAL_URL || 'http://keycloak:8181/realms/mobywatel-incident-reporting/protocol/openid-connect/token';
const KEYS = process.env.KEYS_DIR || '/keys';
const CLIENT_ID = 'mobywatel-backend';
const FINAL = new Set(['DELEGATED', 'ACCEPTED', 'RESOLVED', 'NEEDS_REVIEW', 'NOT_PUBLIC_ROAD', 'REJECTED', 'CANCELLED']);
const TIMEOUT_MS = Number(arg('timeout-min', 90)) * 60_000;

const thumb = ({ crv, kty, x, y }) => crypto.createHash('sha256').update(JSON.stringify({ crv, kty, x, y })).digest('base64url');
function key(name) {
  const jwk = JSON.parse(fs.readFileSync(`${KEYS}/${name}.jwk.json`, 'utf8'));
  const pub = { kty: jwk.kty, crv: jwk.crv, x: jwk.x, y: jwk.y };
  return { priv: crypto.createPrivateKey({ key: jwk, format: 'jwk' }), pub, kid: thumb(pub) };
}
const clientKey = key('client'), dpopKey = key('dpop');
const b64 = v => Buffer.from(JSON.stringify(v)).toString('base64url');
const now = () => Math.floor(Date.now() / 1000);
const sign = (h, p, k) => { const i = `${b64(h)}.${b64(p)}`; return `${i}.${crypto.sign('sha256', Buffer.from(i), { key: k, dsaEncoding: 'ieee-p1363' }).toString('base64url')}`; };
const proof = (m, url, at) => sign({ alg: 'ES256', typ: 'dpop+jwt', jwk: dpopKey.pub },
  { jti: crypto.randomUUID(), htm: m, htu: url.split('?')[0], iat: now(), ...(at && { ath: crypto.createHash('sha256').update(at).digest('base64url') }) }, dpopKey.priv);

let token, pending;
async function access() {
  if (token && token.exp - 30 > now()) return token.v;
  if (pending) return pending;
  pending = fetchToken().finally(() => { pending = null; });
  return pending;
}
async function fetchToken() {
  const res = await fetch(TOKEN_INTERNAL_URL, { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded', DPoP: proof('POST', TOKEN_INTERNAL_URL) },
    body: new URLSearchParams({ grant_type: 'client_credentials', client_id: CLIENT_ID,
      client_assertion_type: 'urn:ietf:params:oauth:client-assertion-type:jwt-bearer',
      client_assertion: sign({ alg: 'ES256', typ: 'JWT', kid: clientKey.kid }, { iss: CLIENT_ID, sub: CLIENT_ID, aud: TOKEN_URL, jti: crypto.randomUUID(), iat: now(), exp: now() + 60 }, clientKey.priv) }) });
  const body = await res.json();
  if (!res.ok) throw new Error('token: ' + res.status + ' ' + JSON.stringify(body));
  token = { v: body.access_token, exp: now() + body.expires_in };
  return token.v;
}
async function api(method, path, headers = {}, body) {
  const at = await access();
  return fetch(API + path, { method, body, headers: { ...headers, Authorization: `DPoP ${at}`, DPoP: proof(method, API + path, at) } });
}

const run = crypto.randomBytes(3).toString('hex');
const items = [];
async function submit(i) {
  const user = `perf-${run}-${i}`;
  const form = new FormData();
  form.append('photo', new Blob([PHOTO], { type: 'image/jpeg' }), 'wrak.jpg');
  form.append('latitude', String(LAT)); form.append('longitude', String(LON));
  const t0 = Date.now();
  const res = await api('POST', '/api/v1/reports', { 'X-User-Id': user, 'Idempotency-Key': crypto.randomUUID() }, form);
  const body = await res.json().catch(() => ({}));
  const it = { i, user, t0, accepted: Date.now(), acceptMs: Date.now() - t0, http: res.status, id: body.id, number: body.number };
  items.push(it);
  if (!body.id) { it.status = 'HTTP_' + res.status; it.done = Date.now(); return it; }
  while (Date.now() - t0 < TIMEOUT_MS) {
    await new Promise(r => setTimeout(r, 500));
    const r = await api('GET', `/api/v1/reports/${body.id}`, { 'X-User-Id': user });
    if (!r.ok) continue;
    const d = await r.json();
    if (FINAL.has(d.status)) {
      Object.assign(it, { done: Date.now(), status: d.status, category: d.category, reason: d.decision?.reason ?? d.decision?.routingReason,
        to: d.delegations?.map(x => x.institutionName ?? x.institution ?? x.target).join(';') });
      return it;
    }
  }
  it.status = 'TIMEOUT'; it.done = Date.now(); return it;
}

await access();
const started = Date.now();
if (SEQUENTIAL) { for (let i = 0; i < N; i++) await submit(i); }
else {
  let next = 0;
  await Promise.all(Array.from({ length: Math.min(CONCURRENCY, N) }, async () => { while (next < N) await submit(next++); }));
}
const end = Math.max(...items.map(x => x.done));
const pct = (a, p) => { const s = [...a].sort((x, y) => x - y); return s[Math.min(s.length - 1, Math.floor(p * s.length))]; };
const e2e = items.map(x => x.done - x.t0);
const acc = items.map(x => x.acceptMs);
const count = k => items.reduce((m, x) => (m[x[k]] = (m[x[k]] || 0) + 1, m), {});
const firstAccepted = Math.max(...items.map(x => x.accepted));
const summary = {
  label: LABEL, n: N, concurrency: SEQUENTIAL ? 1 : CONCURRENCY, startedAt: new Date(started).toISOString(),
  wallS: +((end - started) / 1000).toFixed(1), perHour: Math.round(N / ((end - started) / 3_600_000)),
  acceptAllS: +((firstAccepted - started) / 1000).toFixed(2), acceptP95Ms: pct(acc, 0.95), acceptMaxMs: Math.max(...acc),
  e2eMinS: +(Math.min(...e2e) / 1000).toFixed(1), e2eMedianS: +(pct(e2e, 0.5) / 1000).toFixed(1), e2eMaxS: +(Math.max(...e2e) / 1000).toFixed(1),
  status: count('status'), category: count('category'), to: count('to'),
};
console.log(JSON.stringify(summary, null, 2));
fs.mkdirSync('/perf/results', { recursive: true });
fs.writeFileSync(`/perf/results/${LABEL}.json`, JSON.stringify({ summary, items }, null, 2));
