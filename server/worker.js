// Servidor do icone FNC (Cloudflare Workers + D1, plano gratuito).
// POST /ping  { "name": "seunick", "check": ["nick1", "nick2", ...] }
//   -> marca "seunick" como online com o FNC e responde quais nicks de "check" estao com o FNC.
// So guarda: nick + horario do ultimo aviso. Apaga quem sumiu ha mais de 1 dia.

const ONLINE_MS = 3 * 60 * 1000;   // conta como "usando FNC" se avisou nos ultimos 3 min
const WRITE_EVERY_MS = 90 * 1000;  // so grava de novo depois de 90 s (economiza o limite gratis)
const NAME_RE = /^[a-z0-9_]{2,16}$/;

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' },
  });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === 'GET' && url.pathname === '/') return json({ ok: true, service: 'fnc-users' });
    if (request.method !== 'POST' || url.pathname !== '/ping') return json({ error: 'not found' }, 404);

    let body;
    try {
      body = await request.json();
    } catch (_) {
      return json({ error: 'json invalido' }, 400);
    }
    const name = String(body.name || '').toLowerCase();
    if (!NAME_RE.test(name)) return json({ error: 'nick invalido' }, 400);
    const now = Date.now();

    // Grava/atualiza so se o ultimo registro for antigo
    await env.DB.prepare(
      'INSERT INTO users (name, last) VALUES (?1, ?2) ' +
      'ON CONFLICT(name) DO UPDATE SET last = excluded.last WHERE users.last < ?3'
    ).bind(name, now, now - WRITE_EVERY_MS).run();

    const check = Array.isArray(body.check)
      ? [...new Set(body.check.map((n) => String(n).toLowerCase()).filter((n) => NAME_RE.test(n)))].slice(0, 200)
      : [];
    let users = [];
    if (check.length) {
      const marks = check.map((_, i) => '?' + (i + 2)).join(',');
      const res = await env.DB.prepare(`SELECT name FROM users WHERE last > ?1 AND name IN (${marks})`)
        .bind(now - ONLINE_MS, ...check).all();
      users = (res.results || []).map((r) => r.name);
    }

    // Limpeza ocasional (1 em cada 200 pedidos)
    if (Math.random() < 0.005) {
      await env.DB.prepare('DELETE FROM users WHERE last < ?1').bind(now - 24 * 60 * 60 * 1000).run();
    }
    return json({ users });
  },
};
