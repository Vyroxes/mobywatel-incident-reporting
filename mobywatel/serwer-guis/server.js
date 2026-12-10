// Makieta backendu mObywatela: przyjmuje zgłoszenia z aplikacji i przekazuje je do API zgłoszeń.
// Autoryzacja do API: OAuth 2.0 client credentials, uwierzytelnienie klienta private_key_jwt (ES256),
// tokeny powiązane z kluczem przez DPoP (RFC 9449). Klucz prywatny jest tylko tutaj — nigdy w telefonie.
// Bez zależności — wystarczy Node.js 20+. Uruchomienie: node server.js
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');

const PORT = Number(process.env.PORT) || 3000;
const API_URL = (process.env.REPORTS_API_URL || 'http://localhost:8090').replace(/\/$/, '');
const TOKEN_URL = process.env.TOKEN_URL || 'http://localhost:8181/realms/mobywatel-incident-reporting/protocol/openid-connect/token';
// Adres połączenia, gdy publiczny TOKEN_URL jest stąd nieosiągalny, np. w sieci Dockera. Keycloak sprawdza
// aud asercji z adresem publicznym, a htu dowodu DPoP z adresem, na który przyszło żądanie.
const TOKEN_INTERNAL_URL = process.env.TOKEN_INTERNAL_URL || TOKEN_URL;
const CLIENT_ID = process.env.CLIENT_ID || 'mobywatel-backend';
const KEYS_DIR = path.join(__dirname, 'dane', 'klucze');
const MAX_BODY = 30 * 1024 * 1024;
const SUBMISSION_WINDOW_MS = 60_000;
const MAX_SUBMISSIONS_PER_IP = 30;
const MAX_TRACKED_ADDRESSES = 10_000;
const DEVICE_KEY = /^[A-Za-z0-9-]{16,128}$/;
const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'Content-Type, X-Reporter-Key, ngrok-skip-browser-warning',
  'Access-Control-Allow-Methods': 'GET,POST',
};

const httpError = (status, message) => Object.assign(new Error(message), { status });
const log = (message) => console.log(`[${new Date().toISOString()}] ${message}`);

// ---------- klucze ----------

fs.mkdirSync(KEYS_DIR, { recursive: true });

/** Odcisk klucza JWK (RFC 7638) — kid klucza klienta. */
const thumbprint = ({ crv, kty, x, y }) =>
  crypto.createHash('sha256').update(JSON.stringify({ crv, kty, x, y })).digest('base64url');

/** Klucz EC P-256 zapisany na dysku; tworzony przy pierwszym starcie. */
function loadOrCreateKey(name) {
  const file = path.join(KEYS_DIR, `${name}.jwk.json`);
  if (!fs.existsSync(file)) {
    const { privateKey } = crypto.generateKeyPairSync('ec', { namedCurve: 'P-256' });
    fs.writeFileSync(file, JSON.stringify(privateKey.export({ format: 'jwk' })), { mode: 0o600 });
  }
  const jwk = JSON.parse(fs.readFileSync(file, 'utf8'));
  const publicJwk = { kty: jwk.kty, crv: jwk.crv, x: jwk.x, y: jwk.y };
  return { privateKey: crypto.createPrivateKey({ key: jwk, format: 'jwk' }), publicJwk, kid: thumbprint(publicJwk) };
}

function loadOrCreateSecret(name) {
  const file = path.join(KEYS_DIR, name);
  if (!fs.existsSync(file)) fs.writeFileSync(file, crypto.randomBytes(32).toString('base64url'), { mode: 0o600 });
  return fs.readFileSync(file, 'utf8').trim();
}

const clientKey = loadOrCreateKey('client');
const dpopKey = loadOrCreateKey('dpop');
const pseudonymSecret = loadOrCreateSecret('pseudonym-secret');

const b64url = (value) => Buffer.from(JSON.stringify(value)).toString('base64url');
const now = () => Math.floor(Date.now() / 1000);

function signJwt(header, payload, key) {
  const input = `${b64url(header)}.${b64url(payload)}`;
  const signature = crypto.sign('sha256', Buffer.from(input), { key, dsaEncoding: 'ieee-p1363' });
  return `${input}.${signature.toString('base64url')}`;
}

/** private_key_jwt (RFC 7523): asercja klienta podpisana jego kluczem prywatnym. */
function clientAssertion() {
  return signJwt(
    { alg: 'ES256', typ: 'JWT', kid: clientKey.kid },
    { iss: CLIENT_ID, sub: CLIENT_ID, aud: TOKEN_URL, jti: crypto.randomUUID(), iat: now(), exp: now() + 60 },
    clientKey.privateKey,
  );
}

/** Dowód DPoP dla jednego żądania; z tokenem dochodzi skrót ath. */
function dpopProof(method, url, accessToken) {
  const payload = { jti: crypto.randomUUID(), htm: method, htu: url.split('?')[0], iat: now() };
  if (accessToken) payload.ath = crypto.createHash('sha256').update(accessToken).digest('base64url');
  return signJwt({ alg: 'ES256', typ: 'dpop+jwt', jwk: dpopKey.publicJwk }, payload, dpopKey.privateKey);
}

// ---------- token i API ----------

let token = null;

async function fetchOrUnavailable(url, init, message) {
  try {
    return await fetch(url, init);
  } catch {
    throw httpError(502, message);
  }
}

async function accessToken() {
  if (token && token.expiresAt - 30 > now()) return token.value;
  const res = await fetchOrUnavailable(TOKEN_INTERNAL_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded', DPoP: dpopProof('POST', TOKEN_INTERNAL_URL) },
    body: new URLSearchParams({
      grant_type: 'client_credentials',
      client_id: CLIENT_ID,
      client_assertion_type: 'urn:ietf:params:oauth:client-assertion-type:jwt-bearer',
      client_assertion: clientAssertion(),
    }),
  }, 'Serwer autoryzacji nie odpowiada');
  const body = await res.json().catch(() => ({}));
  if (!res.ok || body.token_type?.toLowerCase() !== 'dpop') {
    throw httpError(502, `Serwer autoryzacji odmówił tokenu: ${res.status} ${body.error || ''} ${body.error_description || ''}`);
  }
  token = { value: body.access_token, expiresAt: now() + body.expires_in };
  log(`Nowy token DPoP (scope: ${body.scope}, ważny ${body.expires_in} s)`);
  return token.value;
}

/** Wywołanie API zgłoszeń z tokenem DPoP i świeżym dowodem DPoP. */
async function callApi(method, pathAndQuery, { headers = {}, body } = {}) {
  const url = `${API_URL}${pathAndQuery}`;
  const access = await accessToken();
  const res = await fetchOrUnavailable(url, {
    method,
    headers: { ...headers, Authorization: `DPoP ${access}`, DPoP: dpopProof(method, url, access) },
    body,
  }, 'API zgłoszeń nie odpowiada');
  if (res.status === 401) token = null;
  return res;
}

/**
 * Pseudonim użytkownika dla API zgłoszeń (parowany identyfikator, nie PESEL).
 * W makiecie zamiast sesji zalogowanego użytkownika mObywatela jest anonimowy klucz telefonu.
 */
function pseudonymOf(req) {
  const deviceKey = req.headers['x-reporter-key'];
  if (typeof deviceKey !== 'string' || !DEVICE_KEY.test(deviceKey)) throw httpError(401, 'Brak klucza urządzenia');
  return `mob-${crypto.createHmac('sha256', pseudonymSecret).update(deviceKey).digest('hex').slice(0, 40)}`;
}

// ---------- HTTP ----------

const submissionsByIp = new Map();
let submissionWindowEndsAt = 0;

function checkSubmissionLimit(req, res) {
  const timestamp = Date.now();
  if (timestamp >= submissionWindowEndsAt) {
    submissionsByIp.clear();
    submissionWindowEndsAt = timestamp + SUBMISSION_WINDOW_MS;
  }

  const address = req.socket.remoteAddress;
  const count = submissionsByIp.get(address) ?? 0;
  if (count >= MAX_SUBMISSIONS_PER_IP || (count === 0 && submissionsByIp.size >= MAX_TRACKED_ADDRESSES)) {
    res.setHeader('Retry-After', Math.ceil((submissionWindowEndsAt - timestamp) / 1000));
    throw httpError(429, 'Za dużo prób wysłania zgłoszenia. Spróbuj ponownie za chwilę.');
  }
  submissionsByIp.set(address, count + 1);
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on('data', (chunk) => {
      size += chunk.length;
      if (size <= MAX_BODY) chunks.push(chunk);
    });
    req.on('end', () => {
      if (size > MAX_BODY) reject(httpError(413, 'Zgłoszenie jest za duże'));
      else resolve(Buffer.concat(chunks).toString('utf8'));
    });
    req.on('error', reject);
  });
}

function parseJson(text) {
  try {
    return JSON.parse(text);
  } catch {
    throw httpError(400, 'Niepoprawny JSON');
  }
}

function send(res, status, body, type = 'application/json; charset=utf-8') {
  res.writeHead(status, { 'Content-Type': type, ...CORS });
  res.end(Buffer.isBuffer(body) ? body : JSON.stringify(body));
}

/** Odczyt z API w imieniu użytkownika; odpowiedź (JSON albo zdjęcie) idzie do aplikacji bez zmian. */
async function forward(req, res, pathAndQuery) {
  const apiRes = await callApi('GET', pathAndQuery, { headers: { 'X-User-Id': pseudonymOf(req) } });
  const type = apiRes.headers.get('content-type') || 'application/json';
  send(res, apiRes.status, Buffer.from(await apiRes.arrayBuffer()), type);
}

function reportForm({ zdjecie, lokalizacja }) {
  const form = new FormData();
  form.append('photo', new Blob([Buffer.from(zdjecie, 'base64')], { type: 'image/jpeg' }), 'zgloszenie.jpg');
  form.append('latitude', String(lokalizacja.latitude));
  form.append('longitude', String(lokalizacja.longitude));
  if (typeof lokalizacja.address === 'string') form.append('address', lokalizacja.address);
  return form;
}

async function createReport(req, res) {
  const userId = pseudonymOf(req);
  checkSubmissionLimit(req, res);
  const report = parseJson(await readBody(req));
  const place = report?.lokalizacja;
  if (typeof report?.zdjecie !== 'string' || typeof place?.latitude !== 'number' || typeof place?.longitude !== 'number') {
    throw httpError(400, 'Wymagane pola: zdjecie, lokalizacja.latitude, lokalizacja.longitude');
  }
  const idempotencyKey = typeof report.idKlucz === 'string' ? report.idKlucz : crypto.randomUUID();
  const apiRes = await callApi('POST', '/api/v1/reports', {
    headers: { 'X-User-Id': userId, 'Idempotency-Key': idempotencyKey },
    body: reportForm(report),
  });
  const body = await apiRes.json().catch(() => ({}));
  if (!apiRes.ok) return send(res, apiRes.status, { error: body.detail || 'Nie udało się przekazać zgłoszenia' });
  log(`Przekazano ${body.number}`);
  send(res, apiRes.status === 202 ? 201 : 200, body);
}

async function handle(req, res) {
  const { pathname, searchParams } = new URL(req.url, 'http://localhost');
  if (req.method === 'OPTIONS') {
    res.writeHead(204, CORS);
    return res.end();
  }
  if (req.method === 'GET' && pathname === '/jwks.json') {
    return send(res, 200, { keys: [{ ...clientKey.publicJwk, kid: clientKey.kid, use: 'sig', alg: 'ES256' }] });
  }
  const [api, resource, id, photo, ...rest] = pathname.split('/').filter(Boolean);
  if (api !== 'api' || resource !== 'zgloszenia' || rest.length > 0) throw httpError(404, 'Nie znaleziono');
  if (req.method === 'POST' && !id) return createReport(req, res);
  if (req.method !== 'GET' || !id) throw httpError(404, 'Nie znaleziono');
  if (id === 'moje' && !photo) {
    const page = searchParams.get('page') ?? '0';
    if (!/^\d{1,9}$/.test(page)) throw httpError(400, 'Nieprawidłowy numer strony');
    return forward(req, res, `/api/v1/reports?size=50&page=${page}`);
  }
  if (!photo) return forward(req, res, `/api/v1/reports/${encodeURIComponent(id)}`);
  if (photo === 'zdjecie-po') return forward(req, res, `/api/v1/reports/${encodeURIComponent(id)}/after-photo`);
  throw httpError(404, 'Nie znaleziono');
}

const server = http.createServer((req, res) => {
  handle(req, res).catch((e) => {
    if (e.status) log(e.message);
    else console.error(e);
    send(res, e.status || 500, { error: e.status ? e.message : 'Błąd serwera' });
  });
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`Makieta backendu mObywatela działa na porcie ${PORT}`);
  console.log(`  API zgłoszeń: ${API_URL}, serwer autoryzacji: ${TOKEN_URL}, klient: ${CLIENT_ID}`);
  console.log(`  JWKS dla Keycloaka: http://localhost:${PORT}/jwks.json (kid ${clientKey.kid})`);
});
