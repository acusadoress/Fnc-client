'use strict';
// Downloads com verificacao SHA-1, varias tentativas, espelhos e paralelismo.
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { Readable } = require('stream');
const { pipeline } = require('stream/promises');

const USER_AGENT = 'FNC-Client/1.0.0';

function sha1File(file) {
  return new Promise((resolve, reject) => {
    const h = crypto.createHash('sha1');
    fs.createReadStream(file)
      .on('error', reject)
      .on('data', (d) => h.update(d))
      .on('end', () => resolve(h.digest('hex')));
  });
}

async function isValid(file, sha1, size) {
  try {
    const st = await fs.promises.stat(file);
    if (!st.isFile()) return false;
    if (typeof size === 'number' && size > 0 && st.size !== size) return false;
    if (sha1) return (await sha1File(file)) === sha1.toLowerCase();
    return st.size > 0;
  } catch (_) {
    return false;
  }
}

async function fetchWithTimeout(url, opts = {}, timeoutMs = 60000, externalCtrl = null) {
  const ctrl = externalCtrl || new AbortController();
  const t = setTimeout(() => ctrl.abort(), timeoutMs);
  try {
    return await fetch(url, Object.assign({}, opts, {
      signal: ctrl.signal,
      headers: Object.assign({ 'User-Agent': USER_AGENT }, opts.headers || {}),
    }));
  } finally {
    clearTimeout(t);
  }
}

async function getJson(url) {
  let lastErr;
  for (let attempt = 0; attempt < 3; attempt++) {
    try {
      const res = await fetchWithTimeout(url, {}, 30000);
      if (!res.ok) throw new Error(`HTTP ${res.status} em ${url}`);
      return await res.json();
    } catch (e) {
      lastErr = e;
      await sleep(800 * (attempt + 1));
    }
  }
  throw lastErr;
}

function sleep(ms) {
  return new Promise((r) => setTimeout(r, ms));
}

/**
 * Baixa um arquivo. urls pode ser string ou lista (espelhos tentados em ordem).
 * Pula se o arquivo ja existe e bate com sha1/size.
 */
async function downloadFile(urls, dest, { sha1, size, quickCheck } = {}) {
  // quickCheck: arquivo ja existente com o tamanho certo e aceito sem recalcular o hash
  // (o hash ja foi conferido quando o arquivo foi baixado)
  if (quickCheck && typeof size === 'number' && size > 0) {
    try {
      const st = await fs.promises.stat(dest);
      if (st.isFile() && st.size === size) return false;
    } catch (_) { /* nao existe */ }
  } else if (await isValid(dest, sha1, size)) {
    return false;
  }
  const list = (Array.isArray(urls) ? urls : [urls]).filter(Boolean);
  await fs.promises.mkdir(path.dirname(dest), { recursive: true });
  const tmp = `${dest}.${process.pid}.${Math.random().toString(36).slice(2)}.part`;
  let lastErr = new Error('Nenhuma URL para ' + path.basename(dest));
  for (const url of list) {
    for (let attempt = 0; attempt < 3; attempt++) {
      try {
        const ctrl = new AbortController();
        const res = await fetchWithTimeout(url, {}, 60000, ctrl);
        if (res.status === 404) throw Object.assign(new Error(`404 em ${url}`), { notFound: true });
        if (!res.ok || !res.body) throw new Error(`HTTP ${res.status} em ${url}`);
        // Cancela se ficar 45 s sem receber nenhum dado
        let idle = setTimeout(() => ctrl.abort(), 45000);
        const body = Readable.fromWeb(res.body);
        body.on('data', () => {
          clearTimeout(idle);
          idle = setTimeout(() => ctrl.abort(), 45000);
        });
        try {
          await pipeline(body, fs.createWriteStream(tmp));
        } finally {
          clearTimeout(idle);
        }
        if (sha1 && (await sha1File(tmp)) !== sha1.toLowerCase()) {
          throw new Error(`SHA-1 invalido em ${url}`);
        }
        await fs.promises.rename(tmp, dest);
        return true;
      } catch (e) {
        lastErr = e;
        await fs.promises.rm(tmp, { force: true }).catch(() => {});
        if (e.notFound) break; // tenta o proximo espelho
        await sleep(700 * (attempt + 1));
      }
    }
  }
  throw lastErr;
}

/** Executa tarefas com limite de paralelismo. onProgress(feitas, total). */
async function runPool(tasks, concurrency, onProgress) {
  let next = 0;
  let done = 0;
  const total = tasks.length;
  const errors = [];
  async function worker() {
    while (next < total) {
      const i = next++;
      try {
        await tasks[i]();
      } catch (e) {
        errors.push(e);
      }
      done++;
      if (onProgress) onProgress(done, total);
    }
  }
  const workers = [];
  for (let i = 0; i < Math.min(concurrency, total); i++) workers.push(worker());
  await Promise.all(workers);
  if (errors.length) {
    const e = errors[0];
    e.message = `${errors.length} download(s) falharam. Primeiro erro: ${e.message}`;
    throw e;
  }
}

module.exports = { downloadFile, getJson, runPool, isValid, sha1File, fetchWithTimeout };
