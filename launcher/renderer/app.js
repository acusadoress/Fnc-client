'use strict';
/* global fnc */
(() => {
  const $ = (s) => document.querySelector(s);
  const $$ = (s) => Array.from(document.querySelectorAll(s));

  const state = {
    settings: null,
    accounts: [],
    active: null,
    version: '1.8.9',
    running: false,
    busy: false,
    history: [],
    page: 'home',
  };

  // ---------- Utilidades ----------
  function toast(msg, type) {
    const el = document.createElement('div');
    el.className = 'toast' + (type ? ' ' + type : '');
    el.textContent = msg;
    $('#toasts').appendChild(el);
    setTimeout(() => el.remove(), type === 'err' ? 9000 : 4500);
  }

  function skinUrl(kind, uuid, size) {
    const id = uuid || 'MHF_Steve';
    // cache-buster para atualizar depois de trocar a skin
    return `https://mc-heads.net/${kind}/${encodeURIComponent(id)}/${size}?t=${state.skinStamp || 0}`;
  }

  // Esconde imagens de skin que nao carregaram (sem internet)
  document.addEventListener('error', (e) => {
    if (e.target && e.target.tagName === 'IMG') e.target.classList.add('broken');
  }, true);
  document.addEventListener('load', (e) => {
    if (e.target && e.target.tagName === 'IMG') e.target.classList.remove('broken');
  }, true);

  function activeAccount() {
    return state.accounts.find((a) => a.uuid === state.active) || null;
  }

  // ---------- Splash: FUDOSOS -> FNC ----------
  function runSplash() {
    const splash = $('#splash');
    const w1 = $('#splash-1');
    const w2 = $('#splash-2');
    let finished = false;
    const timers = [];
    const end = () => {
      if (finished) return;
      finished = true;
      timers.forEach(clearTimeout);
      splash.classList.add('done');
      setTimeout(() => splash.remove(), 600);
    };
    splash.addEventListener('click', end);
    timers.push(setTimeout(() => w1.classList.add('show'), 150));
    timers.push(setTimeout(() => w1.classList.remove('show'), 1450));
    timers.push(setTimeout(() => w2.classList.add('show'), 2050));
    timers.push(setTimeout(() => w2.classList.remove('show'), 3300));
    timers.push(setTimeout(end, 3700));
  }

  // ---------- Fundo (floresta em blocos, gerada em canvas) ----------
  function drawBackground() {
    const c = $('#bg');
    const dpr = window.devicePixelRatio || 1;
    const W = window.innerWidth;
    const H = window.innerHeight;
    c.width = Math.floor(W * dpr);
    c.height = Math.floor(H * dpr);
    const g = c.getContext('2d');
    g.setTransform(dpr, 0, 0, dpr, 0, 0);
    const grad = g.createLinearGradient(0, 0, 0, H);
    grad.addColorStop(0, '#1b1b1b');
    grad.addColorStop(0.55, '#0c0c0c');
    grad.addColorStop(1, '#030303');
    g.fillStyle = grad;
    g.fillRect(0, 0, W, H);

    // gerador pseudo-aleatorio fixo (mesmo desenho sempre)
    let seed = 1337;
    const rnd = () => ((seed = (seed * 16807) % 2147483647) / 2147483647);
    const B = 18; // tamanho do bloco

    // nuvens quadradas
    for (let i = 0; i < 14; i++) {
      const x = rnd() * W;
      const y = 40 + rnd() * H * 0.25;
      g.fillStyle = `rgba(255,255,255,${0.03 + rnd() * 0.05})`;
      for (let k = 0; k < 6; k++) g.fillRect(x + k * B * 1.4, y + (k % 2) * B * 0.5, B * 2.2, B);
    }
    // lua quadrada
    g.fillStyle = 'rgba(235,235,235,.85)';
    g.fillRect(W * 0.7, H * 0.13, 36, 36);
    g.fillStyle = 'rgba(180,180,180,.6)';
    g.fillRect(W * 0.7 + 8, H * 0.13 + 8, 8, 8);
    g.fillRect(W * 0.7 + 22, H * 0.13 + 20, 6, 6);

    // arvores em 3 camadas (mais escuras na frente)
    const layers = [
      { base: H * 0.62, color: 'rgba(60,60,60,.55)', scale: 0.7 },
      { base: H * 0.78, color: 'rgba(32,32,32,.8)', scale: 0.9 },
      { base: H * 0.98, color: 'rgba(12,12,12,.95)', scale: 1.15 },
    ];
    for (const L of layers) {
      const b = Math.round(B * L.scale);
      let x = -rnd() * 80;
      while (x < W + 100) {
        const trunkH = (4 + Math.floor(rnd() * 5)) * b;
        const crown = (3 + Math.floor(rnd() * 3)) * b;
        g.fillStyle = L.color;
        g.fillRect(x + crown / 2 - b / 2, L.base - trunkH, b, trunkH);
        for (let yy = 0; yy < crown; yy += b) {
          for (let xx = 0; xx < crown; xx += b) {
            if (rnd() < 0.86) g.fillRect(x + xx, L.base - trunkH - crown + yy + b, b, b);
          }
        }
        x += crown + rnd() * 70 + 10;
      }
      g.fillRect(0, L.base, W, H - L.base);
    }
  }

  // ---------- Navegacao ----------
  function goto(page, fromBack) {
    if (!document.getElementById('page-' + page)) return;
    if (!fromBack && state.page !== page) state.history.push(state.page);
    state.page = page;
    $$('.page').forEach((p) => p.classList.toggle('active', p.id === 'page-' + page));
    $$('.snav, .tnav').forEach((b) => b.classList.toggle('active', b.dataset.page === page));
    if (page === 'settings') fillSettings();
  }

  // ---------- Contas ----------
  async function refreshAccounts() {
    const r = await fnc.listAccounts();
    state.accounts = r.accounts;
    state.active = r.active;
    renderAccounts();
    refreshCapes();
  }

  function renderAccounts() {
    const acc = activeAccount();
    $('#cur-name').textContent = acc ? acc.name : 'Nenhuma conta';
    $('#cur-type').textContent = acc ? 'Conta Microsoft' : 'Adicione uma conta Microsoft';
    $('#cur-dot').classList.toggle('off', !acc);
    $('#cur-dot2').classList.toggle('off', !acc);
    const uuid = acc ? acc.uuid : null;
    $('#cur-body').src = skinUrl('body', uuid, 90);
    $('#cur-head').src = skinUrl('avatar', uuid, 48);
    $('#ver-body').src = skinUrl('body', uuid, 180);
    $('#mini-skin-img').src = skinUrl('body', uuid, 90);
    $('#skin-page-body').src = skinUrl('body', uuid, 260);

    // lista pequena (home)
    const mini = $('#mini-accounts');
    mini.textContent = '';
    if (!state.accounts.length) {
      const e = document.createElement('div');
      e.className = 'empty';
      e.textContent = 'Nenhuma conta vinculada.';
      mini.appendChild(e);
    }
    for (const a of state.accounts) mini.appendChild(miniAccountRow(a));

    // lista completa (pagina Trocar Conta)
    const list = $('#account-list');
    list.textContent = '';
    if (!state.accounts.length) {
      const e = document.createElement('div');
      e.className = 'empty';
      e.textContent = 'Nenhuma conta ainda. Clique em "Adicionar Conta Microsoft".';
      list.appendChild(e);
    }
    for (const a of state.accounts) {
      const row = document.createElement('div');
      row.className = 'acc-row' + (a.uuid === state.active ? ' active' : '');
      const img = document.createElement('img');
      img.src = skinUrl('avatar', a.uuid, 44);
      const meta = document.createElement('div');
      meta.className = 'meta';
      const b = document.createElement('b');
      b.textContent = a.name;
      const sm = document.createElement('small');
      sm.textContent = a.uuid === state.active ? 'Conta Microsoft • em uso' : 'Conta Microsoft';
      meta.append(b, sm);
      row.append(img, meta);
      if (a.uuid !== state.active) {
        const use = document.createElement('button');
        use.className = 'btn-dark small';
        use.textContent = 'Usar';
        use.onclick = () => selectAccount(a.uuid);
        row.appendChild(use);
      }
      const rm = document.createElement('button');
      rm.className = 'btn-dark small';
      rm.textContent = 'Remover';
      rm.onclick = () => removeAccount(a);
      row.appendChild(rm);
      list.appendChild(row);
    }
  }

  function miniAccountRow(a) {
    const row = document.createElement('div');
    row.className = 'mini-acc';
    row.innerHTML = '<svg class="ms"><use href="#i-ms"/></svg>';
    const meta = document.createElement('div');
    meta.className = 'meta';
    const l1 = document.createElement('div');
    l1.className = 'l1';
    const dot = document.createElement('span');
    dot.className = 'dot-inline' + (a.uuid === state.active ? '' : ' off');
    dot.style.width = dot.style.height = '9px';
    l1.append(dot, document.createTextNode('Conta Microsoft'));
    const sm = document.createElement('small');
    const dot2 = dot.cloneNode();
    sm.append(dot2, document.createTextNode(a.name));
    meta.append(l1, sm);
    const menu = document.createElement('div');
    menu.className = 'menu';
    menu.innerHTML = '<svg class="ic"><use href="#i-dots"/></svg>';
    menu.onclick = (ev) => {
      ev.stopPropagation();
      closeDropdowns();
      const dd = document.createElement('div');
      dd.className = 'dd';
      const use = document.createElement('button');
      use.textContent = 'Usar esta conta';
      use.onclick = (e2) => { e2.stopPropagation(); closeDropdowns(); selectAccount(a.uuid); };
      const rm = document.createElement('button');
      rm.textContent = 'Remover';
      rm.onclick = (e2) => { e2.stopPropagation(); closeDropdowns(); removeAccount(a); };
      dd.append(use, rm);
      menu.appendChild(dd);
    };
    row.append(meta, menu);
    return row;
  }

  function closeDropdowns() {
    $$('.dd').forEach((d) => d.remove());
  }

  async function selectAccount(uuid) {
    await fnc.selectAccount(uuid);
    await refreshAccounts();
    toast('Conta selecionada.', 'ok');
  }

  async function removeAccount(a) {
    if (!window.confirm(`Remover a conta ${a.name} do FNC Client?`)) return;
    await fnc.removeAccount(a.uuid);
    await refreshAccounts();
  }

  function showLoginChoice() {
    $('#modal-login').classList.remove('hidden');
  }

  // ---------- Login por link (codigo) ----------
  let deviceUrl = 'https://www.microsoft.com/link';
  let deviceCode = '';
  async function startDeviceLogin() {
    $('#modal-login').classList.add('hidden');
    $('#modal-device').classList.remove('hidden');
    $('#device-code').textContent = '--------';
    $('#device-status').textContent = 'Gerando código...';
    const r = await fnc.deviceLoginStart();
    if (!r.ok) {
      $('#device-status').textContent = 'Erro: ' + r.error;
      return;
    }
    deviceUrl = r.verificationUri;
    deviceCode = r.userCode;
    $('#device-code').textContent = r.userCode;
    $('#device-url').textContent = r.verificationUri.replace(/^https:\/\/(www\.)?/, '');
    $('#device-status').textContent = `Aguardando você entrar... (o código vale ${Math.round(r.expiresIn / 60)} minutos)`;
  }

  function closeDeviceLogin() {
    $('#modal-device').classList.add('hidden');
    fnc.deviceLoginCancel();
  }

  // ---------- Capas ----------
  async function refreshCapes() {
    const targets = [$('#capes-page'), $('#capes-home')];
    if (!activeAccount()) {
      targets.forEach((t) => { t.innerHTML = '<div class="empty">Adicione uma conta para ver suas capas.</div>'; });
      return;
    }
    const r = await fnc.listCapes();
    targets.forEach((t) => { t.textContent = ''; });
    if (!r.ok) {
      targets.forEach((t) => { t.innerHTML = '<div class="empty"></div>'; t.firstChild.textContent = r.error; });
      return;
    }
    if (!r.capes.length) {
      targets.forEach((t) => { t.innerHTML = '<div class="empty">Sua conta não tem nenhuma capa.</div>'; });
      return;
    }
    const anyActive = r.capes.some((c) => c.active);
    for (const t of targets) {
      t.appendChild(capeCard(null, 'Nenhuma', '', !anyActive));
      for (const c of r.capes) t.appendChild(capeCard(c.id, c.alias, c.url, c.active));
    }
  }

  function capeCard(id, label, url, active) {
    const el = document.createElement('div');
    el.className = 'cape' + (active ? ' active' : '');
    const img = document.createElement('div');
    if (url) {
      img.className = 'front';
      img.style.backgroundImage = `url("${url}")`;
    } else {
      img.className = 'none';
      img.textContent = '×';
    }
    const name = document.createElement('span');
    name.textContent = label;
    el.append(img, name);
    el.title = active ? 'Capa em uso' : 'Clique para usar';
    el.onclick = async () => {
      if (active) return;
      const r = await fnc.setCape(id);
      if (r.ok) {
        toast(id ? `Capa "${label}" ativada!` : 'Capa escondida.', 'ok');
        refreshCapes();
      } else {
        toast(r.error, 'err');
      }
    };
    return el;
  }

  let adding = false;
  async function addAccount() {
    if (adding) return;
    adding = true;
    try {
      const r = await fnc.addAccount();
      if (r.ok) {
        toast(`Bem-vindo, ${r.account.name}!`, 'ok');
        await refreshAccounts();
      } else if (r.error !== 'Login cancelado.') {
        toast(r.error, 'err');
      }
    } finally {
      adding = false;
    }
  }

  // ---------- Versao ----------
  function selectVersion(v, save) {
    state.version = v;
    $$('.ver-opt').forEach((b) => b.classList.toggle('selected', b.dataset.version === v));
    $('#ver-info-text').textContent = v === '1.8.9'
      ? 'Minecraft 1.8.9 + Forge — ideal para BedWars e PvP.'
      : 'Minecraft 1.7.10 + Forge — PvP clássico e HG.';
    if (save) fnc.setSettings({ version: v }).then((s) => { state.settings = s; });
  }

  // ---------- Jogar ----------
  function setPlayButton(text, progress) {
    $('#play-text').textContent = text;
    $('#play-fill').style.width = progress == null ? '0%' : Math.round(progress * 100) + '%';
  }

  async function play() {
    if (state.busy) return;
    if (state.running) {
      toast('O jogo já está aberto.', '');
      return;
    }
    if (!activeAccount()) {
      toast('Adicione sua conta Microsoft original antes de jogar.', 'err');
      goto('accounts');
      return;
    }
    state.busy = true;
    const btn = $('#btn-play');
    btn.disabled = true;
    btn.classList.add('running');
    $('#btn-continue').disabled = true;
    setPlayButton('PREPARANDO...', 0);
    $('#play-status').textContent = '';
    try {
      const r = await fnc.launch(state.version);
      if (!r.ok) {
        toast(r.error, 'err');
        $('#play-status').textContent = 'Falhou: ' + r.error;
        resetPlayButton();
      }
    } catch (e) {
      toast(String(e && e.message ? e.message : e), 'err');
      resetPlayButton();
    } finally {
      state.busy = false;
      $('#btn-continue').disabled = false;
    }
  }

  function resetPlayButton() {
    const btn = $('#btn-play');
    btn.disabled = false;
    btn.classList.remove('running');
    setPlayButton('INICIAR', null);
  }

  // ---------- Configuracoes ----------
  function fillSettings() {
    const s = state.settings;
    if (!s) return;
    $('#set-ram').value = s.ramMb;
    $('#ram-label').textContent = s.ramMb + ' MB';
    $('#set-priority').checked = s.highPriority;
    $('#set-fullscreen').checked = s.fullscreen;
    $('#set-width').value = s.width;
    $('#set-height').value = s.height;
    $('#set-close').checked = s.closeOnLaunch;
    $('#set-server').value = s.autoConnect;
    $('#set-java').value = s.javaPath;
    $('#set-jvm').value = s.extraJvmArgs;
  }

  async function saveSettings() {
    state.settings = await fnc.setSettings({
      ramMb: parseInt($('#set-ram').value, 10),
      highPriority: $('#set-priority').checked,
      fullscreen: $('#set-fullscreen').checked,
      width: parseInt($('#set-width').value, 10),
      height: parseInt($('#set-height').value, 10),
      closeOnLaunch: $('#set-close').checked,
      autoConnect: $('#set-server').value,
      javaPath: $('#set-java').value,
      extraJvmArgs: $('#set-jvm').value,
    });
    fillSettings();
    toast('Configurações salvas.', 'ok');
  }

  // ---------- Skin ----------
  let skinBytes = null;
  async function onSkinFile(ev) {
    const f = ev.target.files && ev.target.files[0];
    skinBytes = null;
    if (!f) return;
    $('#skin-file-name').textContent = f.name;
    skinBytes = new Uint8Array(await f.arrayBuffer());
    // mostra a imagem escolhida
    const url = URL.createObjectURL(f);
    const img = $('#skin-page-body');
    img.onload = () => URL.revokeObjectURL(url);
    img.src = url;
  }

  async function uploadSkin() {
    if (!activeAccount()) return toast('Adicione uma conta primeiro.', 'err');
    if (!skinBytes) return toast('Escolha um arquivo PNG de skin.', 'err');
    const variant = ($('input[name=variant]:checked') || {}).value || 'classic';
    const btn = $('#btn-upload-skin');
    btn.disabled = true;
    btn.textContent = 'Enviando...';
    try {
      const r = await fnc.uploadSkin(skinBytes, variant);
      if (r.ok) {
        toast('Skin trocada com sucesso!', 'ok');
        state.skinStamp = Date.now();
        setTimeout(renderAccounts, 4000);
      } else {
        toast(r.error, 'err');
      }
    } finally {
      btn.disabled = false;
      btn.textContent = 'Enviar skin';
    }
  }

  // ---------- Logs ----------
  const logEl = () => $('#logs');
  let logLines = [];
  function appendLog(line) {
    logLines.push(line);
    if (logLines.length > 3000) logLines = logLines.slice(-3000);
    if (!$('#modal-logs').classList.contains('hidden')) {
      const el = logEl();
      const atBottom = el.scrollTop + el.clientHeight >= el.scrollHeight - 30;
      el.textContent += line + '\n';
      if (atBottom) el.scrollTop = el.scrollHeight;
    }
  }
  async function openLogs() {
    logLines = await fnc.getLogs();
    logEl().textContent = logLines.join('\n') + (logLines.length ? '\n' : 'Nenhum log ainda. Inicie o jogo.');
    $('#modal-logs').classList.remove('hidden');
    logEl().scrollTop = logEl().scrollHeight;
  }

  // ---------- Eventos ----------
  function bind() {
    $('#btn-min').onclick = () => fnc.minimize();
    $('#btn-close').onclick = () => fnc.close();
    $$('.snav, .tnav').forEach((b) => { b.onclick = () => goto(b.dataset.page); });
    $$('[data-goto]').forEach((b) => { b.onclick = () => goto(b.dataset.goto); });
    $$('.ver-opt').forEach((b) => { b.onclick = () => selectVersion(b.dataset.version, true); });
    $('#btn-play').onclick = play;
    $('#btn-continue').onclick = play;
    $('#btn-back').onclick = () => {
      const prev = state.history.pop();
      if (prev) goto(prev, true);
      else toast('Você já está na tela inicial.', '');
    };
    $$('.tab').forEach((t) => {
      t.onclick = () => {
        $$('.tab').forEach((x) => x.classList.toggle('active', x === t));
        $$('.tabpage').forEach((p) => p.classList.toggle('active', p.id === 'tab-' + t.dataset.tab));
      };
    });
    $('#btn-add-mini').onclick = showLoginChoice;
    $('#btn-add-account').onclick = addAccount;
    $('#btn-add-link').onclick = startDeviceLogin;
    $('#choice-window').onclick = () => { $('#modal-login').classList.add('hidden'); addAccount(); };
    $('#choice-link').onclick = startDeviceLogin;
    $('#btn-login-close').onclick = () => $('#modal-login').classList.add('hidden');
    $('#btn-device-close').onclick = closeDeviceLogin;
    $('#btn-device-open').onclick = () => fnc.openLink(deviceUrl);
    $('#btn-device-copy').onclick = async () => {
      if (!deviceCode) return;
      try {
        await navigator.clipboard.writeText(deviceCode);
        toast('Código copiado!', 'ok');
      } catch (_) {
        toast('Não consegui copiar, digite o código manualmente.', 'err');
      }
    };
    fnc.onDeviceLoginDone(async (d) => {
      if (d.ok) {
        $('#modal-device').classList.add('hidden');
        toast(`Bem-vindo, ${d.account.name}!`, 'ok');
        await refreshAccounts();
      } else {
        $('#device-status').textContent = 'Erro: ' + d.error;
      }
    });
    document.addEventListener('click', closeDropdowns);

    $('#set-ram').oninput = (e) => { $('#ram-label').textContent = e.target.value + ' MB'; };
    $('#btn-save').onclick = saveSettings;
    $('#btn-pick-java').onclick = async () => {
      const p = await fnc.pickJava();
      if (p) $('#set-java').value = p;
    };
    $$('.chip').forEach((c) => { c.onclick = () => { $('#set-server').value = c.dataset.server; }; });
    $('#btn-open-game').onclick = () => fnc.openFolder('root');
    $('#btn-open-mods').onclick = () => fnc.openFolder('mods');
    $('#btn-logs').onclick = openLogs;
    $('#btn-logs-close').onclick = () => $('#modal-logs').classList.add('hidden');

    $('#skin-file').onchange = onSkinFile;
    $('#btn-upload-skin').onclick = uploadSkin;

    fnc.onStatus((st) => {
      setPlayButton(st.text.length > 26 ? 'PREPARANDO...' : st.text.toUpperCase(), st.progress);
      $('#play-status').textContent = st.text;
    });
    fnc.onLog(appendLog);
    fnc.onStarted((d) => {
      state.running = true;
      setPlayButton('JOGANDO ' + d.version, null);
      $('#play-status').textContent = 'Minecraft aberto. Bom jogo!';
    });
    fnc.onExit((d) => {
      state.running = false;
      resetPlayButton();
      if (d.code !== 0 && d.code !== null) {
        $('#play-status').textContent = `O jogo fechou com erro (código ${d.code}). Veja os logs em Configurações.`;
        toast('O Minecraft fechou com erro. Abra Configurações → Ver logs.', 'err');
      } else {
        $('#play-status').textContent = '';
      }
    });

    let t;
    window.addEventListener('resize', () => {
      clearTimeout(t);
      t = setTimeout(drawBackground, 120);
    });
  }

  async function init() {
    runSplash();
    drawBackground();
    bind();
    const info = await fnc.appInfo();
    $('#appver').textContent = `FNC Client v${info.version}`;
    $('#about-ver').textContent = 'v' + info.version;
    state.running = info.running;
    state.settings = await fnc.getSettings();
    selectVersion(state.settings.version, false);
    await refreshAccounts();
    if (state.running) setPlayButton('JOGANDO', null);
  }

  init().catch((e) => toast('Erro ao iniciar: ' + e.message, 'err'));
})();
