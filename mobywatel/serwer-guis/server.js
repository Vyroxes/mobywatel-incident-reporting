const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');

const PORT = Number(process.env.PORT) || 3000;
const SAMPLES_DIR = path.join(__dirname, '..', '..', 'docs', 'api');
const MAX_BODY = 30 * 1024 * 1024;
const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'Content-Type',
  'Access-Control-Allow-Methods': 'GET,POST',
};

const sample = (name) => JSON.parse(fs.readFileSync(path.join(SAMPLES_DIR, name), 'utf8'));
const httpError = (status, message) => Object.assign(new Error(message), { status });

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

function send(res, status, body) {
  res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8', ...CORS });
  res.end(JSON.stringify(body));
}

async function createReport(req, res) {
  const report = parseJson(await readBody(req));
  if (typeof report?.zdjecie !== 'string' || report.zdjecie === '') throw httpError(400, 'Wymagane pole: zdjecie');
  const created = sample('submit-report.json');
  const place = report.lokalizacja ? 'z lokalizacją' : 'bez lokalizacji';
  console.log(`[${new Date().toISOString()}] Przyjęto zdjęcie ${place}, odpowiedź: ${created.number}`);
  send(res, 201, created);
}

async function handle(req, res) {
  const { pathname } = new URL(req.url, 'http://localhost');
  const [api, resource, id, ...rest] = pathname.split('/').filter(Boolean);
  if (req.method === 'OPTIONS') {
    res.writeHead(204, CORS);
    return res.end();
  }
  if (api !== 'api' || resource !== 'zgloszenia' || rest.length > 0) throw httpError(404, 'Nie znaleziono');
  if (req.method === 'POST' && !id) return createReport(req, res);
  if (req.method === 'GET' && id === 'moje') return send(res, 200, sample('reports.json'));
  if (req.method === 'GET' && id === sample('report-details.json').id) return send(res, 200, sample('report-details.json'));
  throw httpError(404, 'Nie znaleziono');
}

const server = http.createServer((req, res) => {
  handle(req, res).catch((e) => {
    if (!e.status) console.error(e);
    send(res, e.status || 500, { error: e.status ? e.message : 'Błąd serwera' });
  });
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`Makieta backendu mObywatela działa na porcie ${PORT} (przykłady z ${SAMPLES_DIR})`);
});
