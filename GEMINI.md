# ClickCam — Amazfit + Android Companion (v1.5.0)

Projeto multilíngue (**Inglês** padrão, **Português** e **Espanhol**) para disparar fotos e vídeos na câmera do smartphone Android (**Poco X8 Pro / HyperOS** e demais Android 8.0+) remotamente a partir de smartwatches **Amazfit** (Zepp OS 3.0+, quadrados e redondos), utilizando **CameraX oficial** no Android (`ImageCapture` + `VideoCapture`), **Google AdMob** (Banner + Anúncio Premiado com sistema de créditos: `10` iniciais, `+5` acumuláveis por anúncio), consentimento **UMP/GDPR** + compra única **"Remover anúncios / Pro Ilimitado"** via **Google Play Billing**, e interface responsiva no relógio com QR Code + manual integrados.

## Arquitetura

```text
[Amazfit Watch (square / round) — watch-app/page/index.js]
   │  Bluetooth / ZML (this.request: PING | TRIGGER_SHUTTER)
   ▼
[App Zepp no Android — watch-app/app-side/index.js]
   │  HTTP Loopback (http://127.0.0.1:8765)
   ▼
[ClickCam Android — android-companion/]
   ├─ MainActivity (CameraX PreviewView + ImageCapture + VideoCapture, saldo de créditos, Banner AdMob)
   ├─ RewardedAdManager (Google AdMob Rewarded Ad: +5 créditos acumuláveis por anúncio)
   ├─ ConsentManager (Google UMP SDK 3.0.0: consentimento GDPR e opções de privacidade)
   ├─ BillingManager (Google Play Billing: compra única "clickcam_remove_ads")
   ├─ GridOverlayView & FocusRingView (grade 3x3 + anel de foco animado)
   ├─ LocalHttpServer (127.0.0.1:8765, ativo enquanto o app está aberto)
   └─ MediaStore (DCIM/Camera — galeria principal do celular)
```

## Estrutura do Repositório

- `.gitignore` — Ignora `node_modules/`, `dist/`, `.zeus/`, `.gradle/`, `build/`, `local.properties`, `keystore.properties`, `admob.properties`, `*.jks`, `*.keystore`.
- `GEMINI.md` — Documentação viva da arquitetura, estrutura e convenções do projeto.
- `README.md` — Guia completo de compilação, uso e publicação na Zepp App Store e Google Play Store.
- `docs/` — Site estático para GitHub Pages (`privacy-policy.html` trilíngue PT/EN/ES, `index.html`, `app-ads.txt`).
- `store-assets/` — Materiais visuais e textos prontos da Play Store (`play-store-icon-512.png`, `feature-graphic-1024x500.png`, `screenshot-1-camera.png`, `screenshot-2-video.png`, `screenshot-3-timer.png`, `screenshot-4-controls.png`, `play-store-listing.md`).
- `watch-app/` — Mini-programa Zepp OS v1.5.0 (`code: 8`, `appId: 1142025`, JavaScript / `@zeppos/zml@0.0.43` + `@zeppos/zeus-cli`, i18n via `@zos/i18n` em `en-US`, `pt-BR`, `pt-PT`, `es-ES`).
  - **Convenção de versão:** incrementar o patch (`x.y.Z`) e `version.code` / `versionCode` a cada modificação testada nos dispositivos.
  - **Pin obrigatório:** `@zeppos/zml` está fixado em `0.0.43` porque a `0.0.50` contém class field `set=new Set` que gera `SyntaxError: invalid property name` no `@zeppos/qjsc` durante `zeus preview`.
  - `app.json` — Manifesto `configVersion: "v3"` com targets **`square`** (`designWidth: 390`: Bip 6, Active, Active 2 Square, GTS 4, Cheetah Square, Bip 5, Bip Max) e **`round`** (`designWidth: 480`: Balance 1/2/3/Ultra, T-Rex 3/Pro/Ultra, Active 2/Max/3, GTR 4, Cheetah Pro/Round, Falcon, Active Edge).
  - `app.js` — Entry point (`BaseApp`).
  - `app-side/index.js` — Side Service (`BaseSideService`) que traduz requisições ZML para HTTP `127.0.0.1:8765`.
  - `page/i18n/` — Arquivos `.po` (`en-US.po`, `pt-BR.po`, `pt-PT.po`, `es-ES.po`).
  - `page/index.js` & `page/index.style.js` — UI responsiva via `@zos/device` (`getDeviceInfo()` para telas quadradas e redondas), modos Foto/REC/PARAR, saldo de créditos (`Ready (10)` / `Pronto (10)` / `Listo (10)` / `Pro ∞`), presets grandes (`0s`, `3s`, `5s`, `10s`), botão abrindo `widget.QRCODE` (Google Play Store) e manual de 3 passos na própria página, vibração e `LocalStorage`.
  - `assets/square/icon.png` (`124×124`) & `assets/round/icon.png` (`248×248`) — Ícones do app no relógio.
- `android-companion/` — App Android em Kotlin (`com.clickcam.companion`, `minSdk = 26`, `targetSdk = 35`, `versionCode = 7`, `versionName = "1.5.0"`, CameraX `1.4.2`, AdMob `23.6.0`, UMP `3.0.0`, Play Billing `7.1.1`, recursos `values/` EN padrão, `values-pt/` e `values-es/`).
  - `admob.properties.example` & `keystore.properties.example` — Modelos versionados para configuração local de produção (`admob.properties`, `keystore.properties` e `*.jks` ficam fora do Git).
  - `app/src/main/java/com/clickcam/companion/CameraConfig.kt` — Enums `CameraLens`, `FlashSetting`, `CaptureMode`, `AspectRatioMode`, `PhoneTimer`, `CaptureResult`, `ZoomPresetHelper`, `OrientationHelper` e geradores de nome (`DCIM/Camera`).
  - `app/src/main/java/com/clickcam/companion/MonetizationConfig.kt` — Constantes de produto (`clickcam_remove_ads`), `INITIAL_CREDITS = 10`, `REWARDED_AD_CREDITS = 5`, URL da Política de Privacidade, `CreditPolicy`, `AdVisibilityPolicy` e `AdMobReleaseValidator`.
  - `app/src/main/java/com/clickcam/companion/RewardedAdManager.kt` — Pré-carregamento e exibição de Anúncio Premiado AdMob (`ADMOB_REWARDED_ID`).
  - `app/src/main/java/com/clickcam/companion/ConsentManager.kt` — Wrapper do Google UMP SDK (`3.0.0`) para coleta de consentimento GDPR e formulário de opções de anúncios.
  - `app/src/main/java/com/clickcam/companion/BillingManager.kt` — Cliente Google Play Billing 7.x (`PendingPurchasesParams` + `acknowledgePurchase`).
  - `app/src/main/java/com/clickcam/companion/ClickCamPrefs.kt` — Preferências (`port = 8765`, lente, flash, modo, proporção, timer, grade, som, `ads_removed`, `capture_credits`, última mídia) e log recente.
  - `app/src/main/java/com/clickcam/companion/GridOverlayView.kt` — Grade 3×3 sobre o viewfinder.
  - `app/src/main/java/com/clickcam/companion/FocusRingView.kt` — Anel âmbar animado para toque-para-focar.
  - `app/src/main/java/com/clickcam/companion/LocalHttpServer.kt` — Servidor `ServerSocket` restrito a `127.0.0.1` (`GET /ping`, `POST /shutter`, `POST /switch-lens`).
  - `app/src/main/java/com/clickcam/companion/MainActivity.kt` — Câmera CameraX estilo HyperOS, `OrientationEventListener`, pill de créditos no topo, banner AdMob abaixo do deck inferior (oculto para Pro e durante vídeo), recarga por anúncio premiado, botões "Pro Ilimitado", "+5 créditos" e "Privacidade" na gaveta superior.
  - `app/src/test/java/com/clickcam/companion/` — Testes unitários (`CameraConfigTest.kt`, `LocalHttpServerTest.kt`, `MonetizationConfigTest.kt`).

## Contrato HTTP Local (`127.0.0.1:8765`)

- `GET /ping` → `200 OK` `{ "ok": true, "service": "clickcam", "version": "1.5.0", "cameraReady": <bool>, "accessibilityEnabled": <bool>, "lens": "back" | "front", "flash": "off" | "auto" | "on" | "torch", "mode": "photo" | "video", "recording": <bool>, "credits": <int>, "isPro": <bool> }`
- `POST /shutter` (ou `GET /shutter`) →
  - Foto (`200 OK`): `{ "ok": true, "method": "camerax", "detail": "Foto salva na Galeria", "recording": false, "credits": <int>, "isPro": <bool>, "savedUri": "<content://...>" }`
  - Vídeo (`200 OK`): `{ "ok": true, "method": "camerax_video_start" | "camerax_video_stop", "detail": "...", "recording": <bool>, "credits": <int>, "isPro": <bool> }`
  - Sem créditos (`403 Forbidden`): `{ "ok": false, "error": "no_credits", "method": "no_credits", "detail": "...", "credits": 0, "isPro": false }`
  - Indisponível (`503 Service Unavailable`): `{ "ok": false, "error": "camera_not_ready", "detail": "..." }`
- `POST /switch-lens` → `200 OK` `{ "ok": true, "lens": "back" | "front" }`

## Comandos Principais

### Watch App (`watch-app/`)
- Instalar dependências: `cd watch-app && npm install`
- Gerar pacote `.zab`: `cd watch-app && npm run build`
- Gerar QR Code para testar no Bip 6: `cd watch-app && npx zeus preview -t "Amazfit Bip 6" --local --host <IP>`

### Android Companion (`android-companion/`)
- Rodar testes unitários, gerar APK debug e AAB release:
  `cd android-companion && ./gradlew testDebugUnitTest assembleDebug bundleRelease`
- Saídas:
  - Debug APK: `android-companion/app/build/outputs/apk/debug/app-debug.apk`
  - Release AAB: `android-companion/app/build/outputs/bundle/release/app-release.aab`
