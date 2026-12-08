'use strict';
// Instala Minecraft (vanilla + Forge), assets, Java 8 e o mod do FNC para 1.8.9 e 1.7.10.
const fs = require('fs');
const path = require('path');
const AdmZip = require('adm-zip');
const { downloadFile, getJson, runPool, fetchWithTimeout } = require('./download');

const MANIFEST_URL = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const RESOURCES_URL = 'https://resources.download.minecraft.net/';
const MOJANG_LIBS = 'https://libraries.minecraft.net/';
const FORGE_MAVEN = 'https://maven.minecraftforge.net/';
const MAVEN_CENTRAL = 'https://repo1.maven.org/maven2/';
const JAVA8_URL = 'https://api.adoptium.net/v3/binary/latest/8/ga/windows/x64/jre/hotspot/normal/eclipse?project=jdk';

const FORGE = {
  '1.8.9': '1.8.9-11.15.1.2318-1.8.9',
  '1.7.10': '1.7.10-10.13.4.1614-1.7.10',
};

const MOD_FILES = {
  '1.8.9': 'fnc-mod-1.8.9.jar',
  '1.7.10': 'fnc-mod-1.7.10.jar',
};

/** Pasta raiz: %APPDATA%\.fnc */
function rootDir(app) {
  return path.join(app.getPath('appData'), '.fnc');
}

function paths(app, version) {
  const root = rootDir(app);
  return {
    root,
    libraries: path.join(root, 'libraries'),
    assets: path.join(root, 'assets'),
    versions: path.join(root, 'versions'),
    runtime: path.join(root, 'runtime'),
    instance: path.join(root, 'instances', version),
    natives: path.join(root, 'instances', version, 'natives'),
    mods: path.join(root, 'instances', version, 'mods'),
  };
}

/** "grupo:artefato:versao[:classificador]" -> caminho maven */
function mavenPath(name) {
  let ext = 'jar';
  let n = name;
  const at = n.indexOf('@');
  if (at >= 0) {
    ext = n.slice(at + 1);
    n = n.slice(0, at);
  }
  const parts = n.split(':');
  const [group, artifact, version] = parts;
  const classifier = parts[3];
  const file = `${artifact}-${version}${classifier ? '-' + classifier : ''}.${ext}`;
  return [...group.split('.'), artifact, version, file].join('/');
}

function libKey(name) {
  const p = name.split('@')[0].split(':');
  return `${p[0]}:${p[1]}${p[3] ? ':' + p[3] : ''}`;
}

function libVersion(name) {
  return name.split('@')[0].split(':')[2];
}

/** Avalia as regras de SO do version.json (estamos sempre no Windows x64). */
function rulesAllow(rules) {
  if (!Array.isArray(rules) || rules.length === 0) return true;
  let allowed = false;
  for (const r of rules) {
    let matches = true;
    if (r.os) {
      if (r.os.name && r.os.name !== 'windows') matches = false;
      if (r.os.arch && r.os.arch !== 'x86_64' && r.os.arch !== 'x64') matches = false;
    }
    if (r.features) matches = false; // features (demo, resolucao custom...) nao usamos
    if (matches) allowed = r.action === 'allow';
  }
  return allowed;
}

function fixForgeUrl(url) {
  if (!url) return null;
  return url
    .replace(/^http:\/\//, 'https://')
    .replace('https://files.minecraftforge.net/maven/', FORGE_MAVEN);
}

class Installer {
  constructor(app, version, onStatus) {
    if (!FORGE[version]) throw new Error('Versao nao suportada: ' + version);
    this.app = app;
    this.version = version;
    this.p = paths(app, version);
    this.onStatus = onStatus || (() => {});
  }

  status(text, progress) {
    this.onStatus({ text, progress: typeof progress === 'number' ? progress : null });
  }

  async install(settings) {
    const v = this.version;
    for (const d of Object.values(this.p)) fs.mkdirSync(d, { recursive: true });

    this.status('Lendo versoes da Mojang...', 0);
    const vanilla = await this.vanillaJson();

    this.status(`Baixando Minecraft ${v}...`, 0.02);
    const clientJar = path.join(this.p.versions, v, `${v}.jar`);
    await downloadFile(vanilla.downloads.client.url, clientJar, {
      sha1: vanilla.downloads.client.sha1, size: vanilla.downloads.client.size,
    });

    this.status('Instalando Forge...', 0.05);
    const forge = await this.installForge();

    const libs = this.collectLibraries(vanilla, forge);
    await this.downloadLibraries(libs);
    await this.extractNatives(vanilla);

    const assetInfo = await this.downloadAssets(vanilla);
    const logConfig = await this.downloadLogConfig(vanilla);

    this.status('Instalando FNC mod...', 0.93);
    this.installMod();
    this.installSplash();
    this.writeDefaultOptions();

    this.status('Verificando Java 8...', 0.95);
    const java = await this.ensureJava(settings.javaPath);

    this.status('Pronto!', 1);
    const classpath = libs.filter((l) => !l.nativesOnly).map((l) => l.file);
    classpath.push(clientJar);
    return {
      java,
      classpath,
      mainClass: forge.versionInfo.mainClass,
      minecraftArguments: forge.versionInfo.minecraftArguments,
      assetIndex: assetInfo.id,
      assetsRoot: this.p.assets,
      gameAssets: assetInfo.gameAssets,
      logConfig,
      paths: this.p,
    };
  }

  async vanillaJson() {
    const file = path.join(this.p.versions, this.version, `${this.version}.json`);
    try {
      const manifest = await getJson(MANIFEST_URL);
      const entry = manifest.versions.find((x) => x.id === this.version);
      if (!entry) throw new Error('Versao nao encontrada no manifesto da Mojang');
      await downloadFile(entry.url, file, { sha1: entry.sha1 });
    } catch (e) {
      // Sem internet: usa o que ja estiver baixado
      if (!fs.existsSync(file)) throw new Error('Sem conexao com a Mojang: ' + e.message);
    }
    return JSON.parse(fs.readFileSync(file, 'utf8'));
  }

  async installForge() {
    const fv = FORGE[this.version];
    const installer = path.join(this.p.versions, `forge-${fv}`, `forge-${fv}-installer.jar`);
    const profileFile = path.join(this.p.versions, `forge-${fv}`, 'install_profile.json');
    const url = `${FORGE_MAVEN}net/minecraftforge/forge/${fv}/forge-${fv}-installer.jar`;

    if (!fs.existsSync(profileFile)) {
      await downloadFile(url, installer);
      const zip = new AdmZip(installer);
      const entry = zip.getEntry('install_profile.json');
      if (!entry) throw new Error('Instalador do Forge invalido (sem install_profile.json)');
      const profile = JSON.parse(zip.readAsText(entry));
      const universalEntry = zip.getEntry(profile.install.filePath);
      if (!universalEntry) throw new Error('Instalador do Forge invalido (sem universal jar)');
      const universalDest = path.join(this.p.libraries, mavenPath(profile.install.path));
      fs.mkdirSync(path.dirname(universalDest), { recursive: true });
      fs.writeFileSync(universalDest, zip.readFile(universalEntry));
      fs.writeFileSync(profileFile, JSON.stringify(profile, null, 2));
      fs.rmSync(installer, { force: true });
    }
    const profile = JSON.parse(fs.readFileSync(profileFile, 'utf8'));
    const universal = path.join(this.p.libraries, mavenPath(profile.install.path));
    if (!fs.existsSync(universal)) {
      // Arquivo apagado: reinstala
      fs.rmSync(profileFile, { force: true });
      return this.installForge();
    }
    return { versionInfo: profile.versionInfo, universalName: profile.install.path };
  }

  /** Junta bibliotecas do vanilla e do Forge sem duplicar (versao do Forge vence). */
  collectLibraries(vanilla, forge) {
    const forgeInfo = forge.versionInfo;
    const map = new Map();

    for (const lib of vanilla.libraries || []) {
      if (!rulesAllow(lib.rules)) continue;
      const art = lib.downloads && lib.downloads.artifact;
      if (lib.natives && !art) continue; // so natives, tratado em extractNatives
      const rel = art && art.path ? art.path : mavenPath(lib.name);
      map.set(libKey(lib.name), {
        name: lib.name,
        file: path.join(this.p.libraries, rel),
        urls: [art && art.url ? art.url : MOJANG_LIBS + rel],
        sha1: art ? art.sha1 : undefined,
        size: art ? art.size : undefined,
      });
    }

    for (const lib of forgeInfo.libraries || []) {
      if (lib.clientreq === false) continue;
      if (lib.natives) continue;
      if (!rulesAllow(lib.rules)) continue;
      const key = libKey(lib.name);
      const existing = map.get(key);
      if (existing && libVersion(existing.name) === libVersion(lib.name)) continue; // igual ao vanilla
      const rel = mavenPath(lib.name);
      const isForge = lib.name === forge.universalName;
      const primary = fixForgeUrl(lib.url);
      const urls = isForge ? [] : [primary ? primary + rel : null, MOJANG_LIBS + rel, FORGE_MAVEN + rel, MAVEN_CENTRAL + rel]
        .filter((u, i, a) => u && a.indexOf(u) === i);
      map.set(key, {
        name: lib.name,
        file: path.join(this.p.libraries, rel),
        urls,
        local: isForge, // extraido do instalador
      });
    }
    return [...map.values()];
  }

  async downloadLibraries(libs) {
    const tasks = libs.filter((l) => !l.local).map((l) => () => downloadFile(l.urls, l.file, { sha1: l.sha1, size: l.size, quickCheck: true }));
    await runPool(tasks, 8, (d, t) => this.status(`Baixando bibliotecas ${d}/${t}`, 0.05 + 0.2 * (d / t)));
  }

  async extractNatives(vanilla) {
    this.status('Extraindo natives...', 0.26);
    const dir = this.p.natives;
    try {
      fs.rmSync(dir, { recursive: true, force: true });
    } catch (_) {
      // DLLs em uso (jogo ja aberto nesta versao): reaproveita os natives existentes
      return;
    }
    fs.mkdirSync(dir, { recursive: true });
    for (const lib of vanilla.libraries || []) {
      if (!lib.natives || !lib.natives.windows || !rulesAllow(lib.rules)) continue;
      const classifier = lib.natives.windows.replace('${arch}', '64');
      const info = lib.downloads && lib.downloads.classifiers && lib.downloads.classifiers[classifier];
      if (!info) continue;
      const file = path.join(this.p.libraries, info.path);
      await downloadFile(info.url, file, { sha1: info.sha1, size: info.size });
      const exclude = (lib.extract && lib.extract.exclude) || ['META-INF/'];
      const zip = new AdmZip(file);
      for (const entry of zip.getEntries()) {
        if (entry.isDirectory) continue;
        if (exclude.some((ex) => entry.entryName.startsWith(ex))) continue;
        const out = path.join(dir, path.basename(entry.entryName));
        fs.writeFileSync(out, entry.getData());
      }
    }
  }

  async downloadAssets(vanilla) {
    const ai = vanilla.assetIndex;
    const indexFile = path.join(this.p.assets, 'indexes', `${ai.id}.json`);
    this.status('Baixando indice de assets...', 0.28);
    await downloadFile(ai.url, indexFile, { sha1: ai.sha1, size: ai.size });
    const index = JSON.parse(fs.readFileSync(indexFile, 'utf8'));
    const objects = Object.entries(index.objects || {});
    const virtual = !!index.virtual;
    const mapToResources = !!index.map_to_resources;
    const virtualDir = path.join(this.p.assets, 'virtual', ai.id);

    const tasks = objects.map(([name, obj]) => async () => {
      const sub = obj.hash.slice(0, 2);
      const file = path.join(this.p.assets, 'objects', sub, obj.hash);
      await downloadFile(RESOURCES_URL + sub + '/' + obj.hash, file, { sha1: obj.hash, size: obj.size, quickCheck: true });
      if (virtual || mapToResources) {
        const target = mapToResources
          ? path.join(this.p.instance, 'resources', name)
          : path.join(virtualDir, name);
        if (!fs.existsSync(target)) {
          fs.mkdirSync(path.dirname(target), { recursive: true });
          fs.copyFileSync(file, target);
        }
      }
    });
    await runPool(tasks, 24, (d, t) => this.status(`Baixando assets ${d}/${t}`, 0.3 + 0.6 * (d / t)));
    return { id: ai.id, gameAssets: virtual ? virtualDir : this.p.assets };
  }

  /** Config do log4j corrigida pela Mojang (protege contra o Log4Shell). */
  async downloadLogConfig(vanilla) {
    const lc = vanilla.logging && vanilla.logging.client;
    if (!lc || !lc.file) return null;
    const file = path.join(this.p.assets, 'log_configs', lc.file.id);
    await downloadFile(lc.file.url, file, { sha1: lc.file.sha1, size: lc.file.size });
    return { argument: lc.argument, file };
  }

  installMod() {
    const name = MOD_FILES[this.version];
    const src = this.app.isPackaged
      ? path.join(process.resourcesPath, 'mods', name)
      : path.join(__dirname, '..', 'resources', 'mods', name);
    if (!fs.existsSync(src)) {
      throw new Error(`O arquivo do mod (${name}) nao veio junto com o launcher. Gere o build completo (veja o README).`);
    }
    // Remove versoes antigas do mod FNC (sem mexer em outros mods do usuario)
    for (const f of fs.readdirSync(this.p.mods)) {
      if (/^fnc-mod-.*\.jar$/i.test(f) && f !== name) fs.rmSync(path.join(this.p.mods, f), { force: true });
    }
    fs.copyFileSync(src, path.join(this.p.mods, name));
  }

  /**
   * Tela de carregamento do FNC: o Forge le config/splash.properties e as imagens
   * de resources.zip (fundo preto, logo FNC, barras brancas).
   */
  installSplash() {
    const srcDir = this.app.isPackaged
      ? path.join(process.resourcesPath, 'splash')
      : path.join(__dirname, '..', 'resources', 'splash');
    const logo = path.join(srcDir, 'logo.png');
    const blank = path.join(srcDir, 'blank.png');
    const cfgDir = path.join(this.p.instance, 'config');
    const propsFile = path.join(cfgDir, 'splash.properties');
    const stateFile = path.join(cfgDir, 'fnc-splash-state.json');
    const SPLASH_VERSION = 2;
    try {
      fs.mkdirSync(cfgDir, { recursive: true });
      let state = {};
      try { state = JSON.parse(fs.readFileSync(stateFile, 'utf8')); } catch (_) { state = {}; }
      if (state.version !== SPLASH_VERSION) state = { version: SPLASH_VERSION, writtenAt: 0, disabled: false };

      // Se o jogo crashou na tela de carregamento depois da ultima vez, desliga ela
      if (!state.disabled && state.writtenAt && this.splashCrashedSince(state.writtenAt)) state.disabled = true;

      const hasImages = fs.existsSync(logo) && fs.existsSync(blank);
      const enabled = hasImages && !state.disabled;
      if (enabled) {
        // O Forge 1.8.9 usa "resourcePackPath" como pasta OU arquivo: criamos os dois
        const folder = path.join(this.p.instance, 'fnc-splash');
        const tex = path.join(folder, 'assets', 'fnc', 'textures');
        fs.mkdirSync(tex, { recursive: true });
        fs.writeFileSync(path.join(folder, 'pack.mcmeta'), JSON.stringify({ pack: { pack_format: 1, description: 'FNC Client splash' } }));
        fs.copyFileSync(logo, path.join(tex, 'logo.png'));
        fs.copyFileSync(blank, path.join(tex, 'blank.png'));
        const zip = new AdmZip();
        zip.addFile('pack.mcmeta', Buffer.from(JSON.stringify({ pack: { pack_format: 1, description: 'FNC Client splash' } })));
        zip.addFile('assets/fnc/textures/logo.png', fs.readFileSync(logo));
        zip.addFile('assets/fnc/textures/blank.png', fs.readFileSync(blank));
        zip.writeZip(path.join(this.p.instance, 'fnc-splash.zip'));
      }

      const props = [
        '# Tela de carregamento do FNC Client (gerado pelo launcher)',
        `enabled=${enabled}`,
        'rotate=false',
        'showMemory=false',
        'logoOffset=0',
        'background=0x000000',
        'font=0xFFFFFF',
        'barBorder=0xFFFFFF',
        'bar=0xFFFFFF',
        'barBackground=0x111111',
        'resourcePackPath=fnc-splash',
        'logoTexture=fnc:textures/logo.png',
        'forgeTexture=fnc:textures/blank.png',
      ];
      if (!enabled) props.splice(1, props.length - 1, 'enabled=false');
      fs.writeFileSync(propsFile, props.join('\n') + '\n', 'utf8');
      state.writtenAt = Date.now();
      fs.writeFileSync(stateFile, JSON.stringify(state));
    } catch (e) {
      // A tela de carregamento e so visual: nunca impede o jogo de abrir
      try { fs.writeFileSync(propsFile, 'enabled=false\n', 'utf8'); } catch (_) { /* ignora */ }
      this.status('Aviso: tela de carregamento desligada (' + e.message + ')', 0.93);
    }
  }

  /** Procura crash da tela de carregamento (SplashProgress) mais novo que "since". */
  splashCrashedSince(since) {
    const dir = path.join(this.p.instance, 'crash-reports');
    try {
      for (const f of fs.readdirSync(dir)) {
        const file = path.join(dir, f);
        const st = fs.statSync(file);
        if (!st.isFile() || st.mtimeMs <= since) continue;
        const txt = fs.readFileSync(file, 'utf8');
        if (txt.includes('SplashProgress')) return true;
      }
    } catch (_) {
      // sem pasta de crash: nada a fazer
    }
    return false;
  }

  /** Configuracoes otimizadas para FPS estavel (so na primeira vez). */
  writeDefaultOptions() {
    const file = path.join(this.p.instance, 'options.txt');
    if (fs.existsSync(file)) return;
    const common = [
      'lang:pt_BR',
      'renderDistance:8',
      'fancyGraphics:false',
      'ao:0',
      'particles:2',
      'enableVsync:false',
      'maxFps:260',
      'mipmapLevels:0',
      'fboEnable:true',
      'guiScale:2',
      'viewBobbing:true',
      'anaglyph3d:false',
      'snooperEnabled:false',
    ];
    const extra = this.version === '1.8.9'
      ? ['renderClouds:false', 'useVbo:true', 'entityShadows:false']
      : ['clouds:false'];
    fs.writeFileSync(file, common.concat(extra).join('\n') + '\n', 'utf8');
  }

  /** Java 8 (obrigatorio para Forge 1.7.10/1.8.9). Baixa o Temurin 8 se precisar. */
  async ensureJava(customPath) {
    if (customPath) {
      if (fs.existsSync(customPath)) return customPath;
      throw new Error('O Java configurado nao existe: ' + customPath);
    }
    const dir = path.join(this.p.runtime, 'java8');
    const found = findJavaw(dir);
    if (found) return found;

    this.status('Baixando Java 8 (so na primeira vez)...', 0.96);
    const zipFile = path.join(this.p.runtime, 'java8.zip');
    fs.rmSync(dir, { recursive: true, force: true });
    await downloadFile(JAVA8_URL, zipFile);
    this.status('Extraindo Java 8...', 0.98);
    try {
      const zip = new AdmZip(zipFile);
      zip.extractAllTo(dir, true);
    } catch (e) {
      fs.rmSync(zipFile, { force: true });
      throw new Error('Falha ao extrair o Java: ' + e.message);
    }
    fs.rmSync(zipFile, { force: true });
    const javaw = findJavaw(dir);
    if (!javaw) throw new Error('Java 8 baixado, mas javaw.exe nao foi encontrado.');
    return javaw;
  }
}

function findJavaw(dir, depth = 0) {
  if (depth > 3 || !fs.existsSync(dir)) return null;
  const direct = path.join(dir, 'bin', 'javaw.exe');
  if (fs.existsSync(direct)) return direct;
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    if (e.isDirectory()) {
      const r = findJavaw(path.join(dir, e.name), depth + 1);
      if (r) return r;
    }
  }
  return null;
}

module.exports = { Installer, rootDir, paths, mavenPath, rulesAllow, libKey, fetchWithTimeout };
