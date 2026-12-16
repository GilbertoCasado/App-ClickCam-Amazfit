# ClickCam — Amazfit Bip 6 + Android Companion (v1.2.0)

Projeto para disparar fotos e vídeos na câmera do smartphone Android (**Poco X8 Pro / HyperOS**) remotamente a partir do smartwatch **Amazfit Bip 6** (Zepp OS 5.0), utilizando **CameraX oficial** no Android (`ImageCapture` + `VideoCapture`, compatível com as políticas da Google Play Store, sem `AccessibilityService` nem `ForegroundService`), com interface inspirada na câmera nativa HyperOS e timer por presets (`0s`, `3s`, `5s`, `10s`).

## Arquitetura

```text
[Amazfit Bip 6 — watch-app/page/index.js]
   │  Bluetooth / ZML (this.request: PING | TRIGGER_SHUTTER)
   ▼
[App Zepp no Android — watch-app/app-side/index.js]
   │  HTTP Loopback (http://127.0.0.1:8765)
   ▼
[ClickCam Android — android-companion/]
   ├─ MainActivity (CameraX PreviewView + ImageCapture + VideoCapture, estilo HyperOS)
   ├─ GridOverlayView & FocusRingView (grade 3x3 + anel de foco animado)
   ├─ LocalHttpServer (127.0.0.1:8765, ativo enquanto o app está aberto)
   └─ MediaStore (DCIM/Camera — galeria principal do celular)
```

## Estrutura do Repositório

- `.gitignore` — Ignora `node_modules/`, `dist/`, `.zeus/`, `.gradle/`, `build/`, `local.properties`.
- `GEMINI.md` — Documentação viva da arquitetura, estrutura e convenções do projeto.
- `README.md` — Guia prático de instalação, compilação e uso no Amazfit Bip 6 e Android.
- `watch-app/` — Mini-programa Zepp OS v1.2.1 (`code: 4`, JavaScript / `@zeppos/zml@0.0.43` + `@zeppos/zeus-cli`).
  - **Convenção de versão:** incrementar o patch (`x.y.Z`) e `version.code` / `versionCode` a cada modificação testada nos dispositivos.
  - **Pin obrigatório:** `@zeppos/zml` está fixado em `0.0.43` porque a `0.0.50` contém class field `set=new Set` que gera `SyntaxError: invalid property name` no `@zeppos/qjsc` durante `zeus preview`.
  - `app.json` — Manifesto `configVersion: "v3"` mirando `bip-6` (`deviceSource`: `9765120`, `9765121`, `10158337`; `designWidth: 390`).
  - `app.js` — Entry point (`BaseApp`).
  - `app-side/index.js` — Side Service (`BaseSideService`) que traduz requisições ZML para HTTP `127.0.0.1:8765`.
  - `page/index.js` & `page/index.style.js` — UI AMOLED 390×450 (`BasePage`), modos Foto/REC/PARAR, botão principal amplo (`200×200`), presets grandes (`0s`, `3s`, `5s`, `10s`), badge `Instalar ?` + botão largo inferior abrindo `widget.QRCODE` (Google Play Store) e manual de 3 passos na própria página, vibração e `LocalStorage`.
  - `assets/bip-6/icon.png` — Ícone `124×124` do app no relógio.
- `android-companion/` — App Android em Kotlin (`com.clickcam.companion`, `minSdk = 26`, `targetSdk = 35`, `versionCode = 3`, `versionName = "1.2.0"`, CameraX `1.4.2`).
  - `app/src/main/java/com/clickcam/companion/CameraConfig.kt` — Enums `CameraLens`, `FlashSetting`, `CaptureMode`, `AspectRatioMode`, `PhoneTimer`, `CaptureResult`, `ZoomPresetHelper`, `OrientationHelper` e geradores de nome de foto/vídeo (`DCIM/Camera`).
  - `app/src/main/java/com/clickcam/companion/ClickCamPrefs.kt` — Preferências (`port = 8765`, lente, flash, modo, proporção, timer, grade, som, última mídia) e log recente.
  - `app/src/main/java/com/clickcam/companion/GridOverlayView.kt` — Grade 3×3 sobre o viewfinder.
  - `app/src/main/java/com/clickcam/companion/FocusRingView.kt` — Anel âmbar animado para toque-para-focar.
  - `app/src/main/java/com/clickcam/companion/LocalHttpServer.kt` — Servidor `ServerSocket` restrito a `127.0.0.1` (`GET /ping`, `POST /shutter`, `POST /switch-lens`).
  - `app/src/main/java/com/clickcam/companion/MainActivity.kt` — Câmera CameraX estilo HyperOS (`PreviewView`, `ImageCapture`, `VideoCapture`, `OrientationEventListener` para rotação automática de fotos/vídeos e ícones, pinça para zoom + pílulas `0.6`/`1×`/`2`, controle de exposição EV, gaveta superior, miniatura real da Galeria, obturador duplo-anel e servidor local).
  - `app/src/main/res/drawable/` — Ícones vetoriais da câmera (`ic_flash_*`, `ic_timer`, `ic_watch`, `ic_exposure`, `ic_grid`, `ic_flip_camera`, `ic_chevron_*`, `ic_sound_*`).
  - `app/src/test/java/com/clickcam/companion/` — Testes unitários (`CameraConfigTest.kt`, `LocalHttpServerTest.kt`).

## Contrato HTTP Local (`127.0.0.1:8765`)

- `GET /ping` → `200 OK` `{ "ok": true, "service": "clickcam", "version": "1.2.0", "cameraReady": <bool>, "accessibilityEnabled": <bool>, "lens": "back" | "front", "flash": "off" | "auto" | "on" | "torch", "mode": "photo" | "video", "recording": <bool> }`
- `POST /shutter` (ou `GET /shutter`) →
  - Foto (`200 OK`): `{ "ok": true, "method": "camerax", "detail": "Foto salva na Galeria", "recording": false, "savedUri": "<content://...>" }`
  - Vídeo (`200 OK`): `{ "ok": true, "method": "camerax_video_start" | "camerax_video_stop", "detail": "...", "recording": <bool> }`
  - Indisponível (`503 Service Unavailable`): `{ "ok": false, "error": "camera_not_ready", "detail": "..." }`
- `POST /switch-lens` → `200 OK` `{ "ok": true, "lens": "back" | "front" }`

## Comandos Principais

### Watch App (`watch-app/`)
- Instalar dependências: `cd watch-app && npm install`
- Gerar pacote `.zab`: `cd watch-app && npm run build`
- Gerar QR Code para instalar direto no Bip 6: `cd watch-app && npm run preview` (ou em rede local: `cd watch-app && npx zeus preview -t "Amazfit Bip 6" --local --host <IP>`)

### Android Companion (`android-companion/`)
- Rodar testes unitários e gerar APK de debug: `cd android-companion && ./gradlew testDebugUnitTest assembleDebug`
- Saída do APK: `android-companion/app/build/outputs/apk/debug/app-debug.apk`
