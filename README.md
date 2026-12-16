# ClickCam — Amazfit Bip 6 + Android CameraX (v1.2.0)

Câmera remota para smartphones **Android** controlada diretamente pelo smartwatch **Amazfit Bip 6** (Zepp OS 5.0), com interface estilo HyperOS/Xiaomi baseada em **CameraX oficial** do Google (pronta para publicação na Google Play Store, sem `AccessibilityService` nem `ForegroundService`).

---

## Funcionalidades

### No relógio (`watch-app/` — Zepp OS)
- **Disparo instantâneo (`0s`)** e **timer rápido** com 4 botões grandes (`0s`, `3s`, `5s`, `10s`).
- **Suporte automático a Foto e Vídeo:** exibe **FOTO** quando o celular está no modo Foto, ou **REC / PARAR** quando o celular está no modo Vídeo.
- **Manual e QR Code integrados:** se o app do celular não estiver aberto/instalado, o badge superior (`Instalar ?`) e o botão largo no rodapé (`Abrir QR Code e Manual`) exibem um **QR Code direto para a Google Play Store** + mini manual de 3 passos na própria tela do relógio.
- **Cancelamento com 1 toque** durante a contagem regressiva + feedback tátil com vibração.

### No celular (`android-companion/` — Kotlin + CameraX)
- **Visual imersivo estilo câmera nativa (fundo preto `#000000`, destaque âmbar `#F5B841`):**
  - **Barra superior:** Flash (`Off`, `Auto`, `On`, `Lanterna`), Timer no celular (`Off`, `3s`, `5s`, `10s`), Proporção (`3:4`, `9:16`, `Full`), gaveta expansível (Grade 3×3, Som do obturador e status do Bip 6) e ícone de status do relógio.
  - **Viewfinder interativo:** pinça para zoom + cápsula de zoom dinâmica (`0.6`, `1×`, `2`), toque para focar com anel âmbar animado, controle de exposição (`±` / EV) e grade 3×3.
  - **Deck inferior:** alternância entre **Vídeo** e **Foto**, miniatura real arredondada da última foto/vídeo com acesso à Galeria, botão obturador duplo-anel e botão circular para trocar entre câmera traseira e frontal.
- **Orientação automática via acelerômetro (`OrientationEventListener`):** fotos, vídeos e ícones acompanham automaticamente a posição física do celular (retrato ou paisagem).
- **Salvamento direto na galeria principal (`MediaStore`):** fotos e vídeos vão direto para `DCIM/Camera`.

---

## Arquitetura

```text
[Amazfit Bip 6 — watch-app/page/index.js]
   │  Bluetooth / ZML (PING | TRIGGER_SHUTTER)
   ▼
[App Zepp no Android — watch-app/app-side/index.js]
   │  HTTP Loopback (http://127.0.0.1:8765)
   ▼
[ClickCam Android — android-companion/]
   ├─ MainActivity (CameraX PreviewView + ImageCapture + VideoCapture)
   ├─ LocalHttpServer (127.0.0.1:8765)
   └─ MediaStore (DCIM/Camera)
```

---

## Como Compilar e Testar

### 1. App Android (`android-companion/`)
```bash
cd android-companion
./gradlew testDebugUnitTest assembleDebug
```
APK gerado em `android-companion/app/build/outputs/apk/debug/app-debug.apk`.

Instalar via ADB:
```bash
adb install -r android-companion/app/build/outputs/apk/debug/app-debug.apk
```

### 2. App do Relógio (`watch-app/`)
> `@zeppos/zml` está fixado em `0.0.43` por compatibilidade com o compilador QuickJS (`@zeppos/qjsc`) durante o `zeus preview`.

```bash
cd watch-app
npm install
npm run build
npx zeus preview -t "Amazfit Bip 6" --local --host 192.168.1.3
```
No app **Zepp**, abra **Amazfit Bip 6 → Modo Desenvolvedor → Escanear** e leia o QR Code exibido no terminal.
