'use strict';
// Monta a linha de comando e inicia o Minecraft com Java 8 otimizado.
const os = require('os');
const path = require('path');
const { spawn } = require('child_process');

/** Flags de JVM para FPS estavel (G1GC com pausas curtas, recomendadas pela Mojang). */
function optimizedJvmArgs(ramMb) {
  const xmx = Math.max(1024, ramMb | 0);
  const xms = Math.min(xmx, Math.max(512, Math.floor(xmx / 2)));
  return [
    `-Xmx${xmx}M`,
    `-Xms${xms}M`,
    '-XX:+UseG1GC',
    '-XX:+UnlockExperimentalVMOptions',
    '-XX:G1NewSizePercent=20',
    '-XX:G1ReservePercent=20',
    '-XX:MaxGCPauseMillis=50',
    '-XX:G1HeapRegionSize=16M',
    '-XX:+DisableExplicitGC',
    '-XX:-OmitStackTraceInFastThrow',
    '-Djava.net.preferIPv4Stack=true',
    '-Dfml.ignoreInvalidMinecraftCertificates=true',
    '-Dfml.ignorePatchDiscrepancies=true',
    '-Dlog4j2.formatMsgNoLookups=true',
  ];
}

/** Divide argumentos extras respeitando aspas. */
function splitArgs(str) {
  const out = [];
  const re = /"([^"]*)"|(\S+)/g;
  let m;
  while ((m = re.exec(str || '')) !== null) out.push(m[1] !== undefined ? m[1] : m[2]);
  return out;
}

function parseServer(addr) {
  if (!addr) return null;
  const s = addr.trim();
  if (!s) return null;
  const m = s.match(/^([^:\s]+)(?::(\d{1,5}))?$/);
  if (!m) return null;
  return { host: m[1], port: m[2] || '25565' };
}

/**
 * @param install resultado de Installer.install()
 * @param account { uuid, name, mcAccessToken }
 * @param settings configuracoes do launcher
 * @param hooks { onLog(line), onExit(code) }
 */
function launch(install, account, settings, hooks) {
  const p = install.paths;
  const vars = {
    auth_player_name: account.name,
    version_name: `FNC-${settings.version}`,
    game_directory: p.instance,
    assets_root: install.assetsRoot,
    game_assets: install.gameAssets,
    assets_index_name: install.assetIndex,
    auth_uuid: account.uuid,
    auth_access_token: account.mcAccessToken,
    auth_session: `token:${account.mcAccessToken}:${account.uuid}`,
    user_properties: '{}',
    user_type: 'mojang',
    version_type: 'release',
  };

  // Substitui ${variaveis} token por token (caminhos com espaco continuam um argumento so)
  const gameArgs = splitArgs(install.minecraftArguments).map((a) =>
    a.replace(/\$\{([a-z_]+)\}/g, (all, k) => (k in vars ? vars[k] : all)));

  gameArgs.push('--width', String(settings.width), '--height', String(settings.height));
  if (settings.fullscreen) gameArgs.push('--fullscreen');
  // O Forge 1.8.9 ignora --server/--port: o mod do FNC le esta propriedade e conecta sozinho
  const server = parseServer(settings.autoConnect);

  const jvmArgs = optimizedJvmArgs(settings.ramMb);
  jvmArgs.push(`-Djava.library.path=${p.natives}`);
  jvmArgs.push('-Dminecraft.launcher.brand=fnc-client', '-Dminecraft.launcher.version=1.0.0');
  if (server) jvmArgs.push(`-Dfnc.server=${server.host}:${server.port}`);
  if (install.logConfig) {
    jvmArgs.push(install.logConfig.argument.replace('${path}', install.logConfig.file));
  }
  jvmArgs.push(...splitArgs(settings.extraJvmArgs));
  jvmArgs.push('-cp', install.classpath.join(path.delimiter));

  const args = [...jvmArgs, install.mainClass, ...gameArgs];

  // Log sem o token
  const safe = args.map((a) => (a === account.mcAccessToken ? '********' : a));
  hooks.onLog && hooks.onLog(`[FNC] Iniciando: ${install.java} ${safe.join(' ')}`);

  const child = spawn(install.java, args, {
    cwd: p.instance,
    windowsHide: false,
    stdio: ['ignore', 'pipe', 'pipe'],
  });

  if (settings.highPriority) {
    try {
      os.setPriority(child.pid, os.constants.priority.PRIORITY_ABOVE_NORMAL);
    } catch (_) {
      // sem permissao: segue normal
    }
  }

  const token = account.mcAccessToken;
  const forward = (buf) => {
    for (const line of buf.toString('utf8').split(/\r?\n/)) {
      if (line.trim()) hooks.onLog && hooks.onLog(token ? line.split(token).join('********') : line);
    }
  };
  let exited = false;
  const exitOnce = (code) => {
    if (exited) return;
    exited = true;
    hooks.onExit && hooks.onExit(code);
  };
  child.stdout.on('data', forward);
  child.stderr.on('data', forward);
  child.on('error', (e) => {
    hooks.onLog && hooks.onLog('[FNC] Erro ao iniciar o Java: ' + e.message);
    exitOnce(-1);
  });
  child.on('exit', (code) => exitOnce(code));
  return child;
}

module.exports = { launch, optimizedJvmArgs, splitArgs, parseServer };
