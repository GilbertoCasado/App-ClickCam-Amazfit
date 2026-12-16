# ClickCam — Amazfit Bip 6 + Android Companion

Projeto de uso pessoal para disparar a câmera nativa de smartphones Android (**Poco X8 Pro / HyperOS**) remotamente a partir do smartwatch **Amazfit Bip 6** (Zepp OS 5.0), com suporte a disparo instantâneo (`0s`) e timer configurável (`0s`–`30s`, com presets `0s`, `3s`, `5s`, `10s`).

## Arquitetura

```text
[Amazfit Bip 6 — watch-app/page/index.js]
   │  Bluetooth / ZML (this.request: PING | TRIGGER_SHUTTER)
   ▼
[App Zepp no Android — watch-app/app-side/index.js]
   │  HTTP Loopback (http://127.0.0.1:8765)
   ▼
[ClickCam Companion — android-companion/]
   ├─ ClickCamForegroundService + LocalHttpServer (127.0.0.1:8765)
   ├─ ShutterAccessibilityService (clique automático no obturador ou gesto calibrado)
   └─ ClickCamTileService (atalho rápido nos Quick Settings)
   ▼
[App de Câmera Nativo]
```

## Estrutura do Repositório

- `.gitignore` — Ignora `node_modules/`, `dist/`, `.zeus/`, `.gradle/`, `build/`, `local.properties`.
- `GEMINI.md` — Documentação viva da arquitetura, estrutura e convenções do projeto.
- `README.md` — Guia prático de instalação e configuração no Amazfit Bip 6 e Poco X8 Pro.
- `watch-app/` — Mini-programa Zepp OS (JavaScript / `@zeppos/zml@0.0.43` + `@zeppos/zeus-cli`).
  - **Pin obrigatório:** `@zeppos/zml` está fixado em `0.0.43` porque a `0.0.50` contém class field `set=new Set` que gera `SyntaxError: invalid property name` no `@zeppos/qjsc` durante `zeus preview`.
  - `app.json` — Manifesto `configVersion: "v3"` mirando `bip-6` (`deviceSource`: `9765120`, `9765121`, `10158337`; `designWidth: 390`).
  - `app.js` — Entry point (`BaseApp`).
  - `app-side/index.js` — Side Service (`BaseSideService`) que traduz requisições ZML para HTTP `127.0.0.1:8765`.
  - `page/index.js` & `page/index.style.js` — UI AMOLED 390×450 (`BasePage`), timer, presets, ajuste `−`/`+`, vibração e `LocalStorage`.
  - `assets/bip-6/icon.png` — Ícone `124×124` do app no relógio.
- `android-companion/` — App Android leve em Kotlin (`com.clickcam.companion`, `minSdk = 26`, `targetSdk = 35`).
  - `app/src/main/java/com/clickcam/companion/ClickCamPrefs.kt` — Preferências (`port = 8765`, `TriggerMode`, coordenadas `%`) e log recente em memória.
  - `app/src/main/java/com/clickcam/companion/ShutterMatcher.kt` — Regras de reconhecimento do botão de obturador e cálculo de coordenadas retrato/paisagem.
  - `app/src/main/java/com/clickcam/companion/ShutterAccessibilityService.kt` — Busca o nó do obturador (`ACTION_CLICK`) e faz fallback para `dispatchGesture` na posição calibrada.
  - `app/src/main/java/com/clickcam/companion/LocalHttpServer.kt` — Servidor `ServerSocket` restrito a `127.0.0.1` (`GET /ping`, `POST /shutter`).
  - `app/src/main/java/com/clickcam/companion/ClickCamForegroundService.kt` — Mantém o servidor local ativo (`foregroundServiceType="specialUse"`).
  - `app/src/main/java/com/clickcam/companion/ClickCamTileService.kt` — Quick Settings Tile para ligar/desligar o serviço.
  - `app/src/main/java/com/clickcam/companion/MainActivity.kt` — Painel de status, permissões, calibração X/Y, teste de 4s e log recente.
  - `app/src/test/java/com/clickcam/companion/` — Testes unitários (`ShutterMatcherTest.kt`, `LocalHttpServerTest.kt`).

## Contrato HTTP Local (`127.0.0.1:8765`)

- `GET /ping` → `200 OK` `{ "ok": true, "service": "clickcam", "accessibilityEnabled": <bool>, "mode": "AUTO_THEN_TAP" | "FIXED_TAP" }`
- `POST /shutter` (ou `GET /shutter`) →
  - `200 OK` `{ "ok": true, "method": "<accessibility_click|accessibility_bounds_tap|gesture_tap>", "detail": "..." }`
  - `503 Service Unavailable` `{ "ok": false, "error": "accessibility_off", "detail": "..." }`

## Comandos Principais

### Watch App (`watch-app/`)
- Instalar dependências: `cd watch-app && npm install`
- Gerar pacote `.zab`: `cd watch-app && npm run build`
- Gerar QR Code para instalar direto no Bip 6: `cd watch-app && npm run preview` (ou em rede local: `cd watch-app && npx zeus preview -t "Amazfit Bip 6" --local --host <IP>`)

### Android Companion (`android-companion/`)
- Rodar testes unitários e gerar APK de debug: `cd android-companion && ./gradlew testDebugUnitTest assembleDebug`
- Saída do APK: `android-companion/app/build/outputs/apk/debug/app-debug.apk`
