'use strict';
// Login com conta Microsoft original do Minecraft:
// Microsoft (OAuth) -> Xbox Live -> XSTS -> Minecraft Services -> perfil.
const { BrowserWindow } = require('electron');
const { fetchWithTimeout } = require('./download');

// Client ID publico usado por launchers de terceiros com o redirect "desktop" da Microsoft.
// Se voce tiver um Client ID proprio aprovado pela Mojang, coloque na variavel FNC_MS_CLIENT_ID.
const CLIENT_ID = process.env.FNC_MS_CLIENT_ID || '00000000402b5328';
const REDIRECT_URI = 'https://login.live.com/oauth20_desktop.srf';
const SCOPE = 'service::user.auth.xboxlive.com::MBI_SSL';

const XERR = {
  2148916233: 'Esta conta Microsoft nao tem perfil Xbox. Entre em xbox.com uma vez para criar e tente de novo.',
  2148916235: 'Xbox Live nao esta disponivel no seu pais.',
  2148916236: 'A conta precisa de verificacao de idade (Coreia do Sul).',
  2148916237: 'A conta precisa de verificacao de idade (Coreia do Sul).',
  2148916238: 'Conta de menor de idade: um adulto precisa adiciona-la a uma Familia Microsoft.',
};

async function postForm(url, form) {
  const res = await fetchWithTimeout(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams(form).toString(),
  }, 30000);
  const json = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(json.error_description || json.error || `Erro HTTP ${res.status} no login Microsoft`);
  }
  return json;
}

async function postJson(url, body, extraHeaders = {}) {
  const res = await fetchWithTimeout(url, {
    method: 'POST',
    headers: Object.assign({ 'Content-Type': 'application/json', Accept: 'application/json' }, extraHeaders),
    body: JSON.stringify(body),
  }, 30000);
  const text = await res.text();
  let json = {};
  try { json = text ? JSON.parse(text) : {}; } catch (_) { json = {}; }
  return { ok: res.ok, status: res.status, json };
}

/** Abre a janela de login da Microsoft e devolve o "code" de autorizacao. */
function getAuthCode(parent) {
  return new Promise((resolve, reject) => {
    const url = 'https://login.live.com/oauth20_authorize.srf?' + new URLSearchParams({
      client_id: CLIENT_ID,
      response_type: 'code',
      redirect_uri: REDIRECT_URI,
      scope: SCOPE,
      prompt: 'select_account',
    }).toString();

    const win = new BrowserWindow({
      width: 520,
      height: 680,
      parent: parent || undefined,
      modal: !!parent,
      title: 'Entrar com Microsoft - FNC Client',
      autoHideMenuBar: true,
      backgroundColor: '#ffffff',
      webPreferences: {
        // Sessao temporaria: permite adicionar contas diferentes
        partition: 'fnc-msauth-' + Date.now(),
        nodeIntegration: false,
        contextIsolation: true,
        sandbox: true,
      },
    });

    let finished = false;
    const finish = (err, code) => {
      if (finished) return;
      finished = true;
      if (!win.isDestroyed()) win.destroy();
      if (err) reject(err);
      else resolve(code);
    };

    const check = (navUrl) => {
      if (!navUrl || !navUrl.startsWith(REDIRECT_URI)) return false;
      const u = new URL(navUrl);
      const code = u.searchParams.get('code');
      const error = u.searchParams.get('error');
      if (code) finish(null, code);
      else if (error) finish(new Error(u.searchParams.get('error_description') || error));
      else finish(new Error('Login cancelado.'));
      return true;
    };

    win.webContents.on('will-redirect', (e, navUrl) => {
      if (check(navUrl)) e.preventDefault();
    });
    win.webContents.on('will-navigate', (e, navUrl) => {
      if (check(navUrl)) e.preventDefault();
    });
    win.webContents.on('did-navigate', (_e, navUrl) => check(navUrl));
    win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
    win.on('closed', () => finish(new Error('Login cancelado.')));
    win.loadURL(url).catch((e) => {
      // ERR_ABORTED acontece quando cancelamos o redirect de proposito
      if (!finished && !String(e.message).includes('ERR_ABORTED')) {
        finish(new Error('Nao foi possivel abrir a pagina de login: ' + e.message));
      }
    });
  });
}

async function msTokenFromCode(code) {
  return postForm('https://login.live.com/oauth20_token.srf', {
    client_id: CLIENT_ID,
    code,
    grant_type: 'authorization_code',
    redirect_uri: REDIRECT_URI,
    scope: SCOPE,
  });
}

async function msTokenFromRefresh(refreshToken) {
  return postForm('https://login.live.com/oauth20_token.srf', {
    client_id: CLIENT_ID,
    refresh_token: refreshToken,
    grant_type: 'refresh_token',
    redirect_uri: REDIRECT_URI,
    scope: SCOPE,
  });
}

/** Do token Microsoft ate o perfil do Minecraft. */
async function minecraftFromMs(msAccessToken) {
  // 1) Xbox Live (tenta o ticket puro e, se recusado, com prefixo "d=")
  const xblRequest = (ticket) => postJson('https://user.auth.xboxlive.com/user/authenticate', {
    Properties: { AuthMethod: 'RPS', SiteName: 'user.auth.xboxlive.com', RpsTicket: ticket },
    RelyingParty: 'http://auth.xboxlive.com',
    TokenType: 'JWT',
  });
  let xbl = await xblRequest(msAccessToken);
  if (!xbl.ok || !xbl.json.Token) xbl = await xblRequest('d=' + msAccessToken);
  if (!xbl.ok || !xbl.json.Token) throw new Error(`Falha no Xbox Live (HTTP ${xbl.status}).`);
  const uhs = xbl.json.DisplayClaims && xbl.json.DisplayClaims.xui && xbl.json.DisplayClaims.xui[0]
    ? xbl.json.DisplayClaims.xui[0].uhs : null;

  // 2) XSTS
  const xsts = await postJson('https://xsts.auth.xboxlive.com/xsts/authorize', {
    Properties: { SandboxId: 'RETAIL', UserTokens: [xbl.json.Token] },
    RelyingParty: 'rp://api.minecraftservices.com/',
    TokenType: 'JWT',
  });
  if (!xsts.ok) {
    const code = xsts.json && xsts.json.XErr;
    throw new Error(XERR[code] || `Falha no XSTS (HTTP ${xsts.status}${code ? ', XErr ' + code : ''}).`);
  }
  const userHash = uhs || (xsts.json.DisplayClaims && xsts.json.DisplayClaims.xui[0].uhs);

  // 3) Minecraft Services
  const mc = await postJson('https://api.minecraftservices.com/authentication/login_with_xbox', {
    identityToken: `XBL3.0 x=${userHash};${xsts.json.Token}`,
  });
  if (!mc.ok || !mc.json.access_token) {
    throw new Error(`Falha ao entrar no Minecraft (HTTP ${mc.status}). Tente novamente em alguns minutos.`);
  }

  // 4) Perfil (confirma que a conta tem o jogo original)
  const prof = await fetchWithTimeout('https://api.minecraftservices.com/minecraft/profile', {
    headers: { Authorization: `Bearer ${mc.json.access_token}` },
  }, 30000);
  if (prof.status === 404) throw new Error('Esta conta nao possui Minecraft Java Edition original.');
  if (!prof.ok) throw new Error(`Nao foi possivel ler o perfil (HTTP ${prof.status}).`);
  const profile = await prof.json();

  return {
    uuid: profile.id,
    name: profile.name,
    mcAccessToken: mc.json.access_token,
    mcExpiresAt: Date.now() + ((mc.json.expires_in || 86400) - 300) * 1000,
    skins: profile.skins || [],
  };
}

/** Fluxo completo de "Adicionar conta". */
async function loginInteractive(parentWindow) {
  const code = await getAuthCode(parentWindow);
  const ms = await msTokenFromCode(code);
  const mc = await minecraftFromMs(ms.access_token);
  return Object.assign(mc, { msRefreshToken: ms.refresh_token });
}

/** Garante um token valido do Minecraft (renova se expirou). */
async function ensureValid(account) {
  if (account.mcAccessToken && account.mcExpiresAt > Date.now()) return account;
  if (!account.msRefreshToken) throw new Error('Sessao expirada. Remova a conta e entre novamente.');
  let ms;
  try {
    ms = await msTokenFromRefresh(account.msRefreshToken);
  } catch (e) {
    throw new Error('Sessao da Microsoft expirada. Remova e adicione a conta novamente. (' + e.message + ')');
  }
  const mc = await minecraftFromMs(ms.access_token);
  return Object.assign({}, account, mc, { msRefreshToken: ms.refresh_token || account.msRefreshToken });
}

/** Troca a skin da conta (PNG 64x64 ou 64x32). variant: 'classic' | 'slim' */
async function uploadSkin(accessToken, pngBytes, variant) {
  const form = new FormData();
  form.append('variant', variant === 'slim' ? 'slim' : 'classic');
  form.append('file', new Blob([pngBytes], { type: 'image/png' }), 'skin.png');
  const res = await fetchWithTimeout('https://api.minecraftservices.com/minecraft/profile/skins', {
    method: 'POST',
    headers: { Authorization: `Bearer ${accessToken}` },
    body: form,
  }, 60000);
  if (res.status === 401) throw new Error('Sessao expirada, tente novamente.');
  if (!res.ok) {
    const t = await res.text().catch(() => '');
    throw new Error(`A Mojang recusou a skin (HTTP ${res.status}). ${t.slice(0, 200)}`);
  }
  return true;
}

module.exports = { loginInteractive, ensureValid, uploadSkin };
