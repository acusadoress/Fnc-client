# Servidor do ícone FNC

Faz o ícone **FNC** aparecer no nome de quem usa o FNC Client. Roda de graça no Cloudflare.

## Passo a passo (uns 10 minutos)

1. Crie uma conta grátis em **dash.cloudflare.com**.
2. No menu da esquerda: **Storage & Databases → D1 SQL Database → Create**. Nome: `fnc-users` → **Create**.
3. Abra o banco criado → aba **Console** → cole o conteúdo de `schema.sql` → **Execute**.
4. No menu da esquerda: **Compute (Workers) → Workers & Pages → Create → Start with Hello World** (ou "Create Worker").
   Nome: `fnc-users` → **Deploy**.
5. Clique em **Edit code**, apague tudo, cole o conteúdo de `worker.js` → **Deploy**.
6. Volte no Worker → **Settings → Bindings → Add → D1 database**.
   Variable name: `DB` · Database: `fnc-users` → **Save/Deploy**.
7. Copie o link do Worker (algo como `https://fnc-users.SEU-NOME.workers.dev`). Abrindo no navegador deve aparecer `{"ok":true,...}`.
8. No GitHub, abra `mod-common/src/main/java/com/fnc/client/FNCMod.java`, clique no lápis e troque
   `public static final String API_URL = "";` por
   `public static final String API_URL = "https://fnc-users.SEU-NOME.workers.dev";`
   → **Commit changes**. O build gera o client novo com o ícone funcionando para todo mundo.

O plano grátis aguenta cerca de 100 a 200 jogadores com o FNC aberto ao mesmo tempo.
Só o nick e o horário do último aviso ficam salvos (apagados depois de 1 dia).
