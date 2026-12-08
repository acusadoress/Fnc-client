# FNC Client

Client de PvP para **Minecraft 1.8.9 e 1.7.10** (Forge) com launcher próprio para **Windows 10/11 x64**.
Login com conta **Microsoft original**, interface preta e branca, mods de PvP/BedWars/HG e FPS estável.

## Como gerar o .exe (jeito mais fácil: GitHub, de graça)

1. Crie uma conta em github.com e um repositório novo (pode ser privado).
2. Envie todos os arquivos desta pasta para o repositório (botão **Add file → Upload files**, arraste a pasta inteira, inclusive a pasta `.github`).
3. Abra a aba **Actions** → **Build FNC Client** → **Run workflow**.
4. Espere uns 10–15 minutos. No fim, clique na execução e baixe o artefato **FNC-Client-Windows**.
5. Dentro do zip vêm dois arquivos:
   - `FNC-Client-1.0.0-x64-nsis.exe` → instalador (cria atalho na área de trabalho)
   - `FNC-Client-1.0.0-x64-portable.exe` → roda direto sem instalar

## Build local no Windows (alternativa)

Instale JDK 17, JDK 8 (Temurin), Gradle 8.8 e Node.js 20. Ajuste o caminho do JDK 8 em `build-windows.bat` e execute-o.
O instalador sai em `launcher\dist\`.

## Como usar

1. Abra o FNC Client → **Trocar Conta → Adicionar Conta Microsoft** (login na página oficial da Microsoft).
2. Escolha **1.8.9** ou **1.7.10** e clique em **INICIAR**.
   Na primeira vez ele baixa o Minecraft, o Forge e o Java 8 sozinho (uns 300 MB).
3. No jogo, aperte **Shift direito** para abrir o menu do FNC (ligar/desligar mods e **Editar HUD**).

| Tecla | Função |
|---|---|
| Shift direito | Menu do FNC |
| Alt esquerdo (segurar) | Perspective / Freelook |
| C (segurar) | Zoom (rodinha ajusta, até 10x) |
| Ctrl | Toggle Sprint |

As teclas podem ser trocadas em Opções → Controles → "FNC Client".

## Mods incluídos

- **PvP:** No Hurt Cam, Perspective (Freelook), Zoom, Toggle Sprint, Toggle Sneak, Reach Display, Combo Counter
- **HUD:** FPS, CPS, Ping, Coordenadas, Keystrokes, Armor Status, Potion Status
- **BedWars (Mush / KaizenMC):** contador de ferro/ouro/diamante/esmeralda/lã, timer em cima da TNT, Auto GG
- **HG:** contador de sopas e recraft (potes, cogumelos, cacau)
- **Visual / FPS:** Fullbright, sem fogo na tela, sem abóbora na tela, FPS limitado quando o jogo está minimizado
- **Launcher:** entrar direto no Mush (`jogar.mush.com.br`) ou KaizenMC (`kaizenmc.gg`), configuração gráfica otimizada no primeiro uso, Java com G1GC ajustado, prioridade alta no Windows, troca de skin da conta.

Sem cosméticos (capas, chapéus), como pedido. Nenhum mod dá vantagem proibida: o Reach Display só **mostra** a distância, e o Perspective recalcula a mira com a rotação real do personagem.

## Auto GG

Desligado por padrão. As frases que disparam o "gg" ficam em
`%APPDATA%\.fnc\instances\<versão>\config\fnc-client.json` → `autoGGTriggers`. Se o servidor usa outra frase de vitória, é só adicionar lá.

## Onde ficam os arquivos

`%APPDATA%\.fnc` — bibliotecas, assets, Java e uma pasta por versão em `instances\` (cada uma com sua pasta `mods`, onde dá para colocar OptiFine, por exemplo).

## Estrutura do projeto

```
mod-common/   código dos mods (compartilhado entre as duas versões)
mod-1.8.9/    build Forge 1.8.9 + camada de compatibilidade
mod-1.7.10/   build Forge 1.7.10 + camada de compatibilidade
launcher/     launcher Electron (interface, login Microsoft, instalador, inicialização)
.github/      build automático que gera o .exe
```

## Observações

- O login usa o Client ID público da Microsoft usado por outros launchers. Se um dia a Microsoft bloquear, registre um app no Azure, peça aprovação da Mojang e defina a variável de ambiente `FNC_MS_CLIENT_ID`.
- O timer de TNT usa o tempo padrão do Minecraft (4 s). Se o servidor muda o tempo da TNT, o número pode ficar um pouco diferente.
- Se usar Java próprio em Configurações, precisa ser **Java 8** (Forge 1.7.10/1.8.9 não roda em Java 17+).
