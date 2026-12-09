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
3. No jogo, aperte **Shift direito**: aparece o logo do FNC com o botão **MODS** e você pode arrastar os HUDs na tela.
   Em **MODS** cada mod tem **HABILITADO/DESABILITADO** e **OPÇÕES**. No menu do jogo (ESC) também tem o botão **FNC Options...**.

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
- **Visual / FPS:** Fullbright, sem fogo na tela, sem abóbora na tela, FPS limitado quando o jogo está minimizado, Alterador de Tempo, Alterador de Clima, Hitbox, Bordas de Chunk
- **Extras:** Mira personalizada, Relógio, Tempo de Jogo, Uso de Memória, Contador de Dias, Saturação, Teclas de Atalho de Texto
- **Novos:** Animações 1.7 (block-hit, arco, comer — na 1.8.9), Motion Blur, Tela Esticada (4:3, 5:4, 3:2, 16:10 ou personalizada), Alterador de Tempo com Dia/Noite, Alterador de Clima (sol, chuva, tempestade), ícone **FNC** no nome de quem usa o client
- **Interface:** menu principal do FNC (com botões Mush e KaizenMC), menu do jogo transparente, placar personalizável (esconder números vermelhos, escala — só na 1.8.9), tela de carregamento preta com o logo FNC
- **Launcher:** entrar direto no Mush (`jogar.mush.com.br`) ou KaizenMC (`kaizenmc.gg`), configuração gráfica otimizada no primeiro uso, Java com G1GC ajustado, prioridade alta no Windows, troca de skin da conta.

Sem cosméticos (capas, chapéus), como pedido. Nenhum mod dá vantagem proibida: o Reach Display só **mostra** a distância, e o Perspective recalcula a mira com a rotação real do personagem.

## Ícone FNC no nome

O ícone aparece no nome de quem também está com o FNC aberto (só quem usa o FNC vê).
Para funcionar entre jogadores diferentes é preciso colocar no ar o servidor da pasta `server`
(grátis no Cloudflare). O passo a passo está em `server/LEIA-ME.md`. Sem ele, só o seu próprio ícone aparece (no F5).

## Login

Na aba **Trocar Conta** dá para entrar de dois jeitos: pela janela da Microsoft ou **com link**
(abre microsoft.com/link em qualquer aparelho e digita o código que o launcher mostra).
Em **Troca de Skin** aparecem as capas oficiais que a sua conta já tem, para escolher qual usar.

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
