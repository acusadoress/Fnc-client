'use strict';
// Armazena configuracoes e contas do launcher (tokens criptografados com o DPAPI do Windows).
const fs = require('fs');
const path = require('path');
const { app, safeStorage } = require('electron');

const DEFAULT_SETTINGS = {
  version: '1.8.9',
  ramMb: 2048,
  javaPath: '',
  width: 854,
  height: 480,
  fullscreen: false,
  closeOnLaunch: false,
  highPriority: true,
  extraJvmArgs: '',
  autoConnect: '',
  activeAccount: null,
};

function dataFile() {
  return path.join(app.getPath('userData'), 'fnc-launcher.json');
}

function readJson(file, fallback) {
  try {
    return JSON.parse(fs.readFileSync(file, 'utf8'));
  } catch (_) {
    return fallback;
  }
}

function writeJsonAtomic(file, obj) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  const tmp = file + '.tmp';
  fs.writeFileSync(tmp, JSON.stringify(obj, null, 2), 'utf8');
  fs.renameSync(tmp, file);
}

let cache = null;

function load() {
  if (cache) return cache;
  const raw = readJson(dataFile(), {});
  cache = {
    settings: Object.assign({}, DEFAULT_SETTINGS, raw.settings || {}),
    accounts: Array.isArray(raw.accounts) ? raw.accounts : [],
  };
  return cache;
}

function save() {
  if (!cache) return;
  writeJsonAtomic(dataFile(), cache);
}

function encrypt(text) {
  if (!text) return '';
  if (safeStorage.isEncryptionAvailable()) {
    return 'enc:' + safeStorage.encryptString(text).toString('base64');
  }
  return 'b64:' + Buffer.from(text, 'utf8').toString('base64');
}

function decrypt(value) {
  if (!value) return '';
  try {
    if (value.startsWith('enc:')) {
      return safeStorage.decryptString(Buffer.from(value.slice(4), 'base64'));
    }
    if (value.startsWith('b64:')) {
      return Buffer.from(value.slice(4), 'base64').toString('utf8');
    }
  } catch (_) {
    return '';
  }
  return '';
}

function getSettings() {
  return Object.assign({}, load().settings);
}

function setSettings(patch) {
  const s = load().settings;
  // activeAccount so muda por setActiveAccount (precisa ser uma conta existente)
  const allowed = Object.keys(DEFAULT_SETTINGS).filter((k) => k !== 'activeAccount');
  for (const k of Object.keys(patch || {})) {
    if (allowed.includes(k)) s[k] = patch[k];
  }
  // Validacao
  s.ramMb = Math.min(16384, Math.max(1024, parseInt(s.ramMb, 10) || 2048));
  s.width = Math.min(7680, Math.max(320, parseInt(s.width, 10) || 854));
  s.height = Math.min(4320, Math.max(240, parseInt(s.height, 10) || 480));
  if (!['1.8.9', '1.7.10'].includes(s.version)) s.version = '1.8.9';
  s.fullscreen = !!s.fullscreen;
  s.closeOnLaunch = !!s.closeOnLaunch;
  s.highPriority = !!s.highPriority;
  s.javaPath = String(s.javaPath || '').trim();
  s.extraJvmArgs = String(s.extraJvmArgs || '').trim();
  s.autoConnect = String(s.autoConnect || '').trim();
  save();
  return getSettings();
}

/** Contas sem segredos (para mostrar na interface). */
function publicAccounts() {
  return load().accounts.map((a) => ({ uuid: a.uuid, name: a.name, type: 'microsoft' }));
}

function getAccount(uuid) {
  const a = load().accounts.find((x) => x.uuid === uuid);
  if (!a) return null;
  return {
    uuid: a.uuid,
    name: a.name,
    msRefreshToken: decrypt(a.msRefreshToken),
    mcAccessToken: decrypt(a.mcAccessToken),
    mcExpiresAt: a.mcExpiresAt || 0,
    msClientId: a.msClientId || null,
  };
}

function upsertAccount(acc) {
  const data = load();
  const entry = {
    uuid: acc.uuid,
    name: acc.name,
    msRefreshToken: encrypt(acc.msRefreshToken),
    mcAccessToken: encrypt(acc.mcAccessToken),
    mcExpiresAt: acc.mcExpiresAt || 0,
    msClientId: acc.msClientId || null,
  };
  const i = data.accounts.findIndex((x) => x.uuid === acc.uuid);
  if (i >= 0) data.accounts[i] = entry;
  else data.accounts.push(entry);
  if (!data.settings.activeAccount) data.settings.activeAccount = acc.uuid;
  save();
}

function removeAccount(uuid) {
  const data = load();
  data.accounts = data.accounts.filter((x) => x.uuid !== uuid);
  if (data.settings.activeAccount === uuid) {
    data.settings.activeAccount = data.accounts.length ? data.accounts[0].uuid : null;
  }
  save();
}

function setActiveAccount(uuid) {
  const data = load();
  if (data.accounts.some((x) => x.uuid === uuid)) {
    data.settings.activeAccount = uuid;
    save();
  }
}

module.exports = {
  getSettings,
  setSettings,
  publicAccounts,
  getAccount,
  upsertAccount,
  removeAccount,
  setActiveAccount,
};
