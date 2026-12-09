'use strict';
// FNC Client - processo principal do Electron
const { app, BrowserWindow, ipcMain, shell, dialog } = require('electron');
const path = require('path');
const fs = require('fs');
const store = require('./src/store');
const auth = require('./src/auth');
const { Installer, rootDir, paths } = require('./src/installer');
const { launch } = require('./src/launcher');

let win = null;
let gameProcess = null;
let busy = false;
const logBuffer = [];

// So uma janela do launcher por vez
const gotLock = app.requestSingleInstanceLock();
if (!gotLock) {
  app.quit();
} else {
  app.on('second-instance', () => {
    if (win) {
      if (win.isMinimized()) win.restore();
      win.show();
      win.focus();
    }
  });
}

function createWindow() {
  win = new BrowserWindow({
    width: 1180,
    height: 720,
    minWidth: 1000,
    minHeight: 640,
    frame: false,
    backgroundColor: '#050505',
    show: false,
    title: 'FNC Client',
    icon: path.join(__dirname, 'build', 'icon.ico'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
    },
  });
  win.removeMenu();
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
  win.once('ready-to-show', () => win.show());
  // Links externos abrem no navegador padrao
  win.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https:\/\//.test(url)) shell.openExternal(url);
    return { action: 'deny' };
  });
  win.webContents.on('will-navigate', (e, url) => {
    if (!url.startsWith('file://')) e.preventDefault();
  });
  win.on('closed', () => {
    win = null;
  });
}

if (gotLock) app.whenReady().then(createWindow);
app.on('window-all-closed', () => {
  // Fecha o launcher mesmo com o jogo aberto (o jogo continua rodando)
  app.quit();
});

function send(channel, payload) {
  if (win && !win.isDestroyed()) win.webContents.send(channel, payload);
}

function log(line) {
  logBuffer.push(line);
  if (logBuffer.length > 3000) logBuffer.splice(0, logBuffer.length - 3000);
  send('game:log', line);
}

// ---------- Janela ----------
ipcMain.on('win:minimize', () => win && win.minimize());
ipcMain.on('win:close', () => win && win.close());

// ---------- Configuracoes ----------
ipcMain.handle('settings:get', () => store.getSettings());
ipcMain.handle('settings:set', (_e, patch) => store.setSettings(patch));
ipcMain.handle('app:info', () => ({
  version: app.getVersion(),
  gameDir: rootDir(app),
  running: !!gameProcess,
}));

ipcMain.handle('settings:pickJava', async () => {
  const r = await dialog.showOpenDialog(win, {
    title: 'Escolha o javaw.exe (Java 8)',
    filters: [{ name: 'Java', extensions: ['exe'] }],
    properties: ['openFile'],
  });
  return r.canceled || !r.filePaths[0] ? null : r.filePaths[0];
});

ipcMain.handle('folder:open', (_e, which) => {
  const s = store.getSettings();
  const p = paths(app, s.version);
  const target = which === 'mods' ? p.mods : which === 'instance' ? p.instance : p.root;
  fs.mkdirSync(target, { recursive: true });
  return shell.openPath(target);
});

// ---------- Contas ----------
ipcMain.handle('accounts:list', () => ({
  accounts: store.publicAccounts(),
  active: store.getSettings().activeAccount,
}));

ipcMain.handle('accounts:add', async () => {
  try {
    const acc = await auth.loginInteractive(win);
    store.upsertAccount(acc);
    store.setActiveAccount(acc.uuid);
    return { ok: true, account: { uuid: acc.uuid, name: acc.name } };
  } catch (e) {
    return { ok: false, error: e.message };
  }
});

// Login por link (codigo): o jogador abre microsoft.com/link e digita o codigo
let deviceLogin = null; // { cancelled }
ipcMain.handle('accounts:deviceStart', async () => {
  if (deviceLogin) deviceLogin.cancelled = true;
  const ctl = { cancelled: false };
  deviceLogin = ctl;
  let session;
  try {
    session = await auth.startDeviceLogin();
  } catch (e) {
    deviceLogin = null;
    return { ok: false, error: e.message };
  }
  auth.finishDeviceLogin(session, () => ctl.cancelled)
    .then((acc) => {
      if (ctl.cancelled) return;
      store.upsertAccount(acc);
      store.setActiveAccount(acc.uuid);
      send('accounts:deviceDone', { ok: true, account: { uuid: acc.uuid, name: acc.name } });
    })
    .catch((e) => {
      if (!ctl.cancelled) send('accounts:deviceDone', { ok: false, error: e.message });
    })
    .finally(() => {
      if (deviceLogin === ctl) deviceLogin = null;
    });
  return {
    ok: true,
    userCode: session.userCode,
    verificationUri: session.verificationUri,
    expiresIn: Math.round((session.expiresAt - Date.now()) / 1000),
  };
});

ipcMain.handle('accounts:deviceCancel', () => {
  if (deviceLogin) deviceLogin.cancelled = true;
  deviceLogin = null;
  return true;
});

ipcMain.handle('link:open', (_e, url) => {
  // So abre links da Microsoft (login)
  if (/^https:\/\/(www\.)?(microsoft\.com|login\.live\.com|aka\.ms)(\/|$)/.test(String(url))) shell.openExternal(url);
  return true;
});

ipcMain.handle('accounts:remove', (_e, uuid) => {
  store.removeAccount(uuid);
  return true;
});

ipcMain.handle('accounts:select', (_e, uuid) => {
  store.setActiveAccount(uuid);
  return true;
});

async function activeAccountFresh() {
  const s = store.getSettings();
  if (!s.activeAccount) throw new Error('Adicione uma conta Microsoft antes de jogar.');
  const acc = store.getAccount(s.activeAccount);
  if (!acc) throw new Error('Conta nao encontrada. Adicione novamente.');
  const fresh = await auth.ensureValid(acc);
  if (fresh !== acc) store.upsertAccount(fresh);
  return fresh;
}

// ---------- Skin ----------
ipcMain.handle('skin:upload', async (_e, { bytes, variant }) => {
  try {
    if (!bytes || bytes.length < 100 || bytes.length > 1024 * 1024) throw new Error('Arquivo de skin invalido.');
    const buf = Buffer.from(bytes);
    // Assinatura PNG + dimensoes (64x64 ou 64x32)
    if (buf.readUInt32BE(0) !== 0x89504e47) throw new Error('A skin precisa ser um arquivo PNG.');
    const w = buf.readUInt32BE(16);
    const h = buf.readUInt32BE(20);
    if (w !== 64 || (h !== 64 && h !== 32)) throw new Error(`A skin precisa ter 64x64 ou 64x32 pixels (essa tem ${w}x${h}).`);
    const acc = await activeAccountFresh();
    await auth.uploadSkin(acc.mcAccessToken, buf, variant);
    return { ok: true };
  } catch (e) {
    return { ok: false, error: e.message };
  }
});

// ---------- Capas (so as que a conta possui) ----------
ipcMain.handle('capes:list', async () => {
  try {
    const acc = await activeAccountFresh();
    return { ok: true, capes: await auth.listCapes(acc.mcAccessToken) };
  } catch (e) {
    return { ok: false, error: e.message };
  }
});

ipcMain.handle('profile:get', async () => {
  try {
    const acc = await activeAccountFresh();
    return Object.assign({ ok: true }, await auth.profileForPreview(acc.mcAccessToken));
  } catch (e) {
    return { ok: false, error: e.message };
  }
});

ipcMain.handle('capes:set', async (_e, capeId) => {
  try {
    const acc = await activeAccountFresh();
    await auth.setCape(acc.mcAccessToken, capeId || null);
    return { ok: true };
  } catch (e) {
    return { ok: false, error: e.message };
  }
});

// ---------- Jogo ----------
ipcMain.handle('game:logs', () => logBuffer.slice());

ipcMain.handle('game:launch', async (_e, version) => {
  if (busy) return { ok: false, error: 'Ja estou preparando o jogo, aguarde.' };
  if (gameProcess) return { ok: false, error: 'O jogo ja esta aberto.' };
  busy = true;
  try {
    const settings = store.setSettings({ version });
    const account = await activeAccountFresh();
    const installer = new Installer(app, settings.version, (st) => send('game:status', st));
    const install = await installer.install(settings);

    send('game:status', { text: 'Abrindo o Minecraft...', progress: 1 });
    logBuffer.length = 0;
    gameProcess = launch(install, account, settings, {
      onLog: log,
      onExit: (code) => {
        gameProcess = null;
        send('game:exit', { code });
        if (win && !win.isDestroyed()) {
          win.show();
          if (code !== 0 && code !== null) win.focus();
        }
      },
    });
    send('game:started', { version: settings.version });
    if (win && !win.isDestroyed()) {
      if (settings.closeOnLaunch) win.hide();
      else win.minimize();
    }
    return { ok: true };
  } catch (e) {
    log('[FNC] ' + (e.stack || e.message));
    return { ok: false, error: e.message };
  } finally {
    busy = false;
  }
});

ipcMain.handle('game:kill', () => {
  if (gameProcess) {
    gameProcess.kill();
    return true;
  }
  return false;
});
