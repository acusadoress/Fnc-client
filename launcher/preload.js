'use strict';
const { contextBridge, ipcRenderer } = require('electron');

function on(channel, cb) {
  const handler = (_e, data) => cb(data);
  ipcRenderer.on(channel, handler);
  return () => ipcRenderer.removeListener(channel, handler);
}

contextBridge.exposeInMainWorld('fnc', {
  minimize: () => ipcRenderer.send('win:minimize'),
  close: () => ipcRenderer.send('win:close'),

  appInfo: () => ipcRenderer.invoke('app:info'),
  getSettings: () => ipcRenderer.invoke('settings:get'),
  setSettings: (patch) => ipcRenderer.invoke('settings:set', patch),
  pickJava: () => ipcRenderer.invoke('settings:pickJava'),
  openFolder: (which) => ipcRenderer.invoke('folder:open', which),

  listAccounts: () => ipcRenderer.invoke('accounts:list'),
  addAccount: () => ipcRenderer.invoke('accounts:add'),
  removeAccount: (uuid) => ipcRenderer.invoke('accounts:remove', uuid),
  selectAccount: (uuid) => ipcRenderer.invoke('accounts:select', uuid),

  uploadSkin: (bytes, variant) => ipcRenderer.invoke('skin:upload', { bytes, variant }),
  listCapes: () => ipcRenderer.invoke('capes:list'),
  getProfile: () => ipcRenderer.invoke('profile:get'),
  setCape: (id) => ipcRenderer.invoke('capes:set', id),
  deviceLoginStart: () => ipcRenderer.invoke('accounts:deviceStart'),
  deviceLoginCancel: () => ipcRenderer.invoke('accounts:deviceCancel'),
  onDeviceLoginDone: (cb) => on('accounts:deviceDone', cb),
  openLink: (url) => ipcRenderer.invoke('link:open', url),

  launch: (version) => ipcRenderer.invoke('game:launch', version),
  kill: () => ipcRenderer.invoke('game:kill'),
  getLogs: () => ipcRenderer.invoke('game:logs'),

  onStatus: (cb) => on('game:status', cb),
  onLog: (cb) => on('game:log', cb),
  onStarted: (cb) => on('game:started', cb),
  onExit: (cb) => on('game:exit', cb),
});
