// Stanowisko do nagrania testu end-to-end: telefon (Expo web) obok Mailpita i logów Springa.
// Strona i aplikacja mają ten sam adres (localhost:8098), więc strona może podać
// lokalizację „telefonu” i zmierzyć czas od wysłania zgłoszenia do maila.
// Okienko poczty ma własny adres (localhost:8097): Mailpit i strona sprawy z linku w mailu pod jednym
// adresem, więc linki do sprawy i do mapy otwierają się w tym samym okienku zamiast w nowej karcie.
// Bez zależności. Uruchomienie w Dockerze: e2e/compose.yaml.
import http from 'node:http';
import net from 'node:net';
import { spawn } from 'node:child_process';
import { readFile } from 'node:fs/promises';

const PORT = 8098;
const MAIL_PORT = 8097;
const PHONE = new URL(process.env.PHONE_URL || 'http://localhost:8081');
const MAILPIT = new URL(process.env.MAILPIT_URL || 'http://localhost:8025');
const BACKEND = new URL(process.env.BACKEND_URL || 'http://localhost:8090');
const LOG_FILE = process.env.LOG_FILE || '/logs/app.log';
const PAGE = new URL('./e2e.html', import.meta.url);

// Wstrzykiwane do Mailpita i strony sprawy: link do sprawy albo do mapy OpenStreetMap otwiera się w okienku
// poczty (mapa w wersji do osadzania), a strona e2e dostaje adres, pod który wraca strzałka „wstecz”.
const LINKS_IN_PANE = `
(() => {
  const MAP_SPAN = 0.006;
  const sameOrigin = frame => { try { return Boolean(frame.location.href); } catch { return false; } };
  const openIn = href => {
    const url = new URL(href, location.href);
    if (url.pathname === '/delegation.html') return { kind: 'case', href: url.pathname + url.search };
    if (!url.hostname.endsWith('openstreetmap.org') || !url.searchParams.has('mlat')) return null;
    const lat = Number(url.searchParams.get('mlat'));
    const lon = Number(url.searchParams.get('mlon'));
    const bbox = [lon - 1.6 * MAP_SPAN, lat - MAP_SPAN, lon + 1.6 * MAP_SPAN, lat + MAP_SPAN].join(',');
    return { kind: 'map', href: 'https://www.openstreetmap.org/export/embed.html?layer=mapnik&bbox=' + bbox + '&marker=' + lat + ',' + lon };
  };
  document.addEventListener('click', event => {
    const link = event.target.closest && event.target.closest('a[href]');
    const open = link && openIn(link.href);
    if (!open) return;
    event.preventDefault();
    event.stopPropagation();
    // Okienko to najwyższa ramka z tego samego adresu. Nad nim jest strona e2e (inny port), a nad nią może być
    // jeszcze prezentacja, więc nie można szukać od window.top.
    let pane = window;
    while (pane.parent !== pane && sameOrigin(pane.parent)) pane = pane.parent;
    pane.parent.postMessage({ e2e: 'opened', kind: open.kind, back: pane.location.href }, '*');
    pane.location.href = open.href;
  }, true);
})();`;

const isCasePath = path => path.startsWith('/delegation.html') || path.startsWith('/api/delegations/');

function withLinkScript(html, contentSecurityPolicy = '') {
  const nonce = /'nonce-([^']+)'/.exec(contentSecurityPolicy)?.[1];
  return html.replace('</head>', `<script${nonce ? ` nonce="${nonce}"` : ''}>${LINKS_IN_PANE}</script></head>`);
}

// Przekazuje żądanie dalej. `host` podmienia nagłówek Host, `injectLinks` dokłada skrypt do stron HTML.
// X-Frame-Options znika, bo strona sprawy z backendu zabrania osadzania, a tu ma się pokazać w okienku.
function forward(req, res, target, { host, injectLinks = false } = {}) {
  const headers = { ...req.headers, ...(host && { host }) };
  if (injectLinks) delete headers['accept-encoding'];
  const upstream = http.request({ host: target.hostname, port: target.port || 80, path: req.url, method: req.method, headers }, answer => {
    const out = { ...answer.headers };
    delete out['x-frame-options'];
    if (!injectLinks || !String(out['content-type'] ?? '').startsWith('text/html')) {
      res.writeHead(answer.statusCode, out);
      return answer.pipe(res);
    }
    delete out['transfer-encoding'];
    const chunks = [];
    answer.on('data', chunk => chunks.push(chunk)).on('end', () => {
      const body = Buffer.from(withLinkScript(Buffer.concat(chunks).toString('utf8'), out['content-security-policy']));
      res.writeHead(answer.statusCode, { ...out, 'content-length': body.length });
      res.end(body);
    });
  });
  upstream.on('error', error => { res.writeHead(502); res.end(String(error)); });
  req.pipe(upstream);
}

const forwardUpgrade = (target, host) => (req, socket, head) => {
  const upstream = net.connect(target.port || 80, target.hostname, () => {
    const headers = { ...req.headers, ...(host && { host }) };
    const lines = Object.entries(headers).map(([key, value]) => `${key}: ${value}`);
    upstream.write(`${req.method} ${req.url} HTTP/1.1\r\n${lines.join('\r\n')}\r\n\r\n`);
    upstream.write(head);
    socket.pipe(upstream).pipe(socket);
  });
  upstream.on('error', () => socket.destroy());
  socket.on('error', () => upstream.destroy());
};

// Logi Springa jako Server-Sent Events: każda linia pliku logu to jedno zdarzenie. Plik jest we wspólnym wolumenie,
// więc nie trzeba dawać kontenerowi dostępu do Dockera; `-F` czyta dalej po rotacji pliku i restarcie API.
function streamSpringLogs(req, res) {
  res.writeHead(200, { 'Content-Type': 'text/event-stream; charset=utf-8', 'Cache-Control': 'no-store', Connection: 'keep-alive' });
  const send = line => res.write(`data: ${JSON.stringify(line)}\n\n`);
  const tail = spawn('tail', ['-n', '60', '-F', LOG_FILE], { stdio: ['ignore', 'pipe', 'inherit'] });
  let rest = '';
  tail.stdout.setEncoding('utf8').on('data', chunk => {
    const parts = (rest + chunk).split(/\r?\n/);
    rest = parts.pop();
    parts.filter(Boolean).forEach(send);
  });
  tail.on('error', error => send(`tail: ${error.message}`));
  tail.on('close', () => res.end()); // przeglądarka połączy się ponownie
  req.on('close', () => tail.kill());
}

http.createServer(async (req, res) => {
  if (req.url === '/logs') return streamSpringLogs(req, res);
  if (req.url === '/e2e.html') {
    res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-store' });
    return res.end(await readFile(PAGE));
  }
  forward(req, res, PHONE, { host: PHONE.host });
}).on('upgrade', forwardUpgrade(PHONE, PHONE.host))
  .listen(PORT, () => console.log(`E2E: http://localhost:${PORT}/e2e.html`));

http.createServer((req, res) => forward(req, res, isCasePath(req.url) ? BACKEND : MAILPIT, { injectLinks: true }))
  .on('upgrade', forwardUpgrade(MAILPIT))
  .listen(MAIL_PORT, () => console.log(`Okienko poczty: http://localhost:${MAIL_PORT}/`));
