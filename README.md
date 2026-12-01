# Totv Retro

Emulador de consoles clássicos para **Android TV / Fire TV**, feito para ser aberto pelo app **Totv**.
Licença **GPL-3.0-or-later** (veja `LICENSE`). É um projeto independente: não contém nem importa código do Totv;
a comunicação é só pela API HTTP de jogos do servidor Totv e por uma *intent* explícita.

- Pacote: `app.totv.retro` · minSdk 23 · targetSdk 35 · ABIs `armeabi-v7a` e `arm64-v8a`
- Emulação: [LibretroDroid](https://github.com/Swordfish90/LibretroDroid) **0.14.0** + núcleos libretro embutidos
- Plataformas: NES, Game Boy / Color, Game Boy Advance, Master System / Game Gear, PC Engine, SNES (supafaust) e
  Mega Drive (blastem) e **PlayStation 1** (pcsx_rearmed; **precisa de uma BIOS fornecida por você**, veja abaixo; desempenho
no armv7 ainda não medido). **SNES e Mega Drive podem perder quadros em jogos pesados em aparelhos fracos**
  (benchmark no Fire TV armv7: 57–59 fps em homebrew).

Sem um jogo, o ícone do Totv Retro só mostra a tela "Abra um jogo pelo app Totv".

## Como o Totv abre um jogo

Intent explícita, pacote `app.totv.retro`, ação `app.totv.retro.action.PLAY`, extras:

| Extra | Tipo | |
|---|---|---|
| `server` | String | URL base do servidor Totv |
| `token` | String | token de jogador (escopo de um jogo, 6 h) |
| `itemId` | Long | item (jogo) |
| `mediaId` | Long, opcional | versão/dump (padrão: a primeira) |
| `stateId` | Long, opcional | estado para retomar |
| `title`, `platform`, `userName` | String | |

Ao fechar devolve `RESULT_OK` com o extra `playedMs` (Long). A API usada está descrita em `docs/games-api.md` do
Totv (plataformas, ROM/BIOS, saves, sessões).

O que o app faz: consulta plataformas e o item, baixa BIOS (se listadas) e a ROM (cache em `cache/roms`, limite de
1 GB, o mais antigo sai primeiro; `?extract=1` para zips), escolhe o núcleo da plataforma (preferência do servidor
em `cores.android`, filtrada pelo que está embutido; no GBA: gpSP no armv7 e mGBA no arm64), carrega a SRAM e o
estado (só se o núcleo do estado for o mesmo), registra a sessão (`start`, `heartbeat` a cada 30 s, `stop`),
salva estado automático + miniatura ao sair/ir para a Home e a cada 5 min, e envia a SRAM ao sair e a cada 60 s
se mudou.

## Controles

- **Gamepad:** direcional / analógico esquerdo, A/B/X/Y (A à direita, como no SNES), L/R, Start, Select.
  **Select + Start** abre o menu (o botão Guide/Mode também).
- **Controle remoto (Fire TV):** direcionais, OK = A, Play/Pause = Start, Menu = Select, **Voltar** = menu.
  Um gamepad é recomendado (o app mostra um aviso quando não há nenhum).
- **Menu (Voltar fecha a camada mais interna):** Continuar, Salvar estado (slots 1–9 com miniatura), Carregar
  estado, Reiniciar, Avanço rápido, Proporção (original/esticar), Filtro (nítido, suave, CRT, LCD, pixel art; salvo por
  plataforma), Rebobinar (segure **L2**; ligado por padrão nos 8/16 bits, desligado no PS1; salvo por plataforma),
  Trocar disco (jogos de vários discos), Controles, Sair.

## PlayStation 1

- Núcleo pcsx_rearmed (GPL-2.0). Extensões `.cue`, `.bin`, `.chd`, `.pbp`, `.m3u`; plataforma `psx`.
- **BIOS:** o app não traz nenhuma. Coloque `scph5501.bin` (ou `scph1001.bin` / `scph7001.bin`) na pasta de BIOS do
  servidor Totv e liste-a em `/api/games/platforms` (plataforma `psx`); o app baixa de `/api/games/bios/psx/<arquivo>`.
- **Vários discos:** quando a versão tem `discs[]`, o app baixa todos os discos, gera um `.m3u` local e o menu ganha
  "Trocar disco".
- **Rebobinar** guarda estados serializados (limite de 32 MB); estados do PS1 são grandes demais, então fica desligado.

## Assinatura e plugin do Totv

O Totv guarda o SHA-256 do certificado de assinatura do Totv Retro (setting `plugin.totv-retro.signature`, 64 caracteres
hex) e só abre jogos se o APK instalado na TV tiver esse mesmo certificado. O admin do Totv pode copiar o valor
gerado por este comando e colá-lo na setting:

```bash
tools/cert-fingerprint.sh app/build/outputs/apk/release/app-release.apk        # a partir do APK (apksigner)
KEYSTORE=~/.config/totv/totv-release.jks KEY_ALIAS=<alias> tools/cert-fingerprint.sh   # a partir do keystore (keytool)
```

O script imprime só o fingerprint; no modo keystore exporte `KEYSTORE_PASSWORD` (ou digite quando o `keytool` pedir).
O valor depende da chave usada: um APK assinado com a chave de debug dá outro fingerprint. O contrato de plugin é
declarado no manifesto (`app.totv.plugin.contract` = 1, `app.totv.plugin.capabilities` = `games.tv`) e a constante
`PLUGIN_CONTRACT` em `PlayRequest.kt` precisa acompanhá-lo. A intent `PLAY` aceita o extra `contract` (Int; ausente = 1);
um valor maior que o conhecido, ou inválido, não abre o jogo: a tela mostra o erro e o resultado é `RESULT_CANCELED`.

## Compilar

Requisitos: JDK 17, Android SDK (plataforma 35), acesso à internet.

```bash
export JAVA_HOME=/caminho/do/jdk17 ANDROID_HOME=$HOME/Android/Sdk
tools/fetch-cores.sh            # baixa os núcleos (confere SHA256 de tools/cores.lock) para cores/base/
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease  # app/build/outputs/apk/release/app-release.apk
```

**Assinatura:** `keystore.properties` na raiz (ignorado pelo git) com `storeFile`, `storePassword`, `keyAlias`,
`keyPassword`. Sem ele, o release é assinado com a chave de debug. Crie uma chave própria com `keytool`.

**Núcleo alternativo de Mega Drive (clownmdemu, AGPL-3.0, fora do APK por padrão):**

```bash
tools/fetch-cores.sh --extra
./gradlew :app:assembleRelease -PretroExtraCores=clownmdemu
```

O blastem continua sendo o preferido; o clownmdemu só é usado se o servidor o listar antes e ele estiver embutido, ou
se o blastem faltar. Em tempo de execução, o app usa o que estiver embutido; plataformas sem núcleo mostram um erro claro.

## Testes

`app/src/test`: cliente da API (um servidor falso em um *interceptor* do OkHttp, sem sockets), seleção de núcleo,
cache de ROMs, mapeamento de controles.

## Estrutura

```
app/src/main/java/app/totv/retro/
  api/    cliente HTTP da API de jogos (modelos + TotvApi)
  core/   seleção de núcleo (CoreSelector) e registro dos embutidos
  cache/  cache LRU de ROMs
  play/   PlayActivity (emulação, saves, sessão), preparação (rede/disco), parse da intent
  input/  gamepad/controle remoto -> joypad libretro
  ui/     tokens visuais próprios, componentes e menu de jogo
tools/    fetch-cores.sh + cores.lock (hashes dos núcleos)
```

Veja `THIRD_PARTY.md` para licenças, origem e hashes dos núcleos embutidos.
