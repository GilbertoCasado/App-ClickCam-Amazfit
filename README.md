# ClickCam — Amazfit Bip 6 + Android Companion

Controle remoto de câmera para smartphones **Android** (testado no **Poco X8 Pro / HyperOS**) a partir do smartwatch **Amazfit Bip 6** (Zepp OS 5.0).

Permite abrir o app de câmera nativo do celular e disparar fotos à distância com **um clique instantâneo (`0s`)** ou com **timer configurável (`0s` a `30s`)** — ideal para apoiar o celular e tirar fotos sem segurá-lo.

---

## Funcionalidades

### No relógio (`watch-app/` — Zepp OS)
- **Disparo instantâneo (`0s`):** toque em **FOTO** para acionar a câmera imediatamente.
- **Timer configurável (`0s` a `30s`):**
  - Presets rápidos: **`0s`**, **`3s`**, **`5s`**, **`10s`**.
  - Ajuste fino: botões **`−`** e **`+`** (preferência salva localmente via `LocalStorage`).
  - Contagem regressiva em tela cheia, vibração de aviso e **cancelamento com 1 toque** durante a contagem.
- **Indicador de status em tempo real:** exibe se o app Android está `Pronto`, `Sem Acessib.` ou `App offline` (toque no selo para revalidar).
- **Interface AMOLED (390×450):** alto contraste em fundo preto puro, mantendo a tela acesa durante a contagem.

### No celular (`android-companion/` — Kotlin / Android)
- **Ponte HTTP local segura:** servidor `ServerSocket` escutando exclusivamente em loopback (`127.0.0.1:8765`), sem tráfego externo ou internet.
- **Disparo inteligente da câmera nativa:**
  - **Automático + Toque Fallback (padrão):** procura o botão do obturador da câmera aberta via `AccessibilityService` (`ACTION_CLICK`) e, caso não encontre, executa toque calibrado via `dispatchGesture`.
  - **Toque em posição fixa:** sliders configuráveis de **X%** (`50%` padrão) e **Y%** (`86%` padrão), com rotação automática para modo paisagem.
- **Atalho nos Quick Settings:** bloco **ClickCam** para ligar/desligar o serviço direto da central de controle.
- **Auto-teste integrado:** botão **Testar Disparo (abre câmera e clica em 4s)** para calibrar sem precisar do relógio.

---

## Arquitetura

```text
[Amazfit Bip 6 — watch-app/page/index.js]
   │  Bluetooth / ZML (PING | TRIGGER_SHUTTER)
   ▼
[App Zepp no Android — watch-app/app-side/index.js]
   │  HTTP Loopback (http://127.0.0.1:8765)
   ▼
[ClickCam Companion — android-companion/]
   ├─ ClickCamForegroundService + LocalHttpServer (127.0.0.1:8765)
   ├─ ShutterAccessibilityService (clica no obturador ou despacha gesto)
   └─ ClickCamTileService (atalho rápido nos Quick Settings)
   ▼
[App de Câmera Nativo do Android]
```

### Contrato HTTP Local (`127.0.0.1:8765`)

| Rota | Resposta de Sucesso | Erros |
| :--- | :--- | :--- |
| `GET /ping` | `200 OK` `{"ok":true,"service":"clickcam","accessibilityEnabled":true,"mode":"AUTO_THEN_TAP"}` | — |
| `POST /shutter` (ou `GET /shutter`) | `200 OK` `{"ok":true,"method":"accessibility_click \| accessibility_bounds_tap \| gesture_tap","detail":"..."}` | `503` `{"ok":false,"error":"accessibility_off"}` |

---

## Estrutura do Projeto

```text
App-ClickCam-Amazfit/
├── .gitignore
├── GEMINI.md                        # Referência técnica viva da arquitetura e convenções
├── README.md
├── watch-app/                       # Mini-programa Zepp OS (JavaScript)
│   ├── app.json                     # Manifesto configVersion v3 (Amazfit Bip 6 / 390x450)
│   ├── app.js                       # Entry point (BaseApp)
│   ├── package.json                 # @zeppos/zml@0.0.43 + @zeppos/zeus-cli
│   ├── assets/bip-6/icon.png        # Ícone 124x124
│   ├── app-side/index.js            # Side Service (ponte ZML -> HTTP 127.0.0.1:8765)
│   └── page/
│       ├── index.js                 # Lógica da tela do relógio, timer, vibração e storage
│       └── index.style.js           # Layout AMOLED 390x450
└── android-companion/               # App Android leve em Kotlin (minSdk 26 / targetSdk 35)
    ├── build.gradle.kts
    ├── settings.gradle.kts
    └── app/
        ├── build.gradle.kts
        └── src/
            ├── main/
            │   ├── AndroidManifest.xml
            │   ├── res/
            │   └── java/com/clickcam/companion/
            │       ├── ClickCamPrefs.kt
            │       ├── ShutterMatcher.kt
            │       ├── ShutterAccessibilityService.kt
            │       ├── LocalHttpServer.kt
            │       ├── ClickCamForegroundService.kt
            │       ├── ClickCamTileService.kt
            │       └── MainActivity.kt
            └── test/java/com/clickcam/companion/
                ├── ShutterMatcherTest.kt
                └── LocalHttpServerTest.kt
```

---

## Como Compilar, Testar e Instalar

### Pré-requisitos
- **Watch App:** Node.js 18+ e npm.
- **Android Companion:** JDK 17 e Android SDK (API 35).

### 1. Android Companion (`android-companion/`)

```bash
cd android-companion
./gradlew testDebugUnitTest assembleDebug
```

O APK de debug é gerado em:
`android-companion/app/build/outputs/apk/debug/app-debug.apk`

Para instalar via USB/Wi-Fi com `adb`:
```bash
adb install -r android-companion/app/build/outputs/apk/debug/app-debug.apk
```

#### Configuração no celular (Android / HyperOS / Poco)
1. **Acessibilidade:**
   - Em **Configurações → Apps → Gerenciar apps → ClickCam Companion**, toque nos **3 pontinhos** e ative **Permitir configurações restritas** *(Android 13+ / HyperOS quando instalado fora da Play Store)*.
   - No **ClickCam Companion**, toque em **Abrir Acessibilidade → Apps transferidos → ClickCam — Disparador de Câmera** e ative.
2. **Segundo plano:** toque em **Desativar Otimização de Bateria (HyperOS)** dentro do app (recomendado também manter **Início automático** e **Sem restrições** de bateria no **Zepp** e no **ClickCam Companion**).
3. **Ativar e testar:** toque em **Ligar Serviço** (ou use o Quick Settings Tile **ClickCam**) e valide com **Testar Disparo**.

### 2. Watch App (`watch-app/`)

> **Nota técnica:** a dependência `@zeppos/zml` está fixada em `0.0.43` porque a versão `0.0.50` usa class fields (`set=new Set`) incompatíveis com o compilador QuickJS (`@zeppos/qjsc`) usado no `zeus preview`.

```bash
cd watch-app
npm install
npm run build
```

Para instalar direto no **Amazfit Bip 6** via rede local:
1. No app **Zepp** do celular: **Perfil → Configurações → Sobre** → toque **7 vezes** no ícone da Zepp para habilitar o **Modo Desenvolvedor**.
2. Rode no PC (substituindo pelo IP da sua máquina na rede Wi-Fi):
   ```bash
   npx zeus preview -t "Amazfit Bip 6" --local --host 192.168.1.3
   ```
3. No app **Zepp**, abra a aba do **Amazfit Bip 6 → Modo Desenvolvedor**, toque no ícone de **Escanear** e leia o QR Code exibido no terminal.

---

## Roadmap (Evolução para Publicação nas Lojas)

- [ ] **Google Play Store:** substituir ou oferecer modo principal sem `AccessibilityService` (ex.: câmera embutida com **CameraX** no Android Companion), pois a política do Google restringe `AccessibilityService` exclusivamente a apps de acessibilidade assistiva.
- [ ] **Zepp App Store:** registrar `appId` oficial no Zepp Developer Console, adaptar layout/targets para mais modelos Zepp OS além do Amazfit Bip 6 e incluir política de privacidade e capturas da loja.
- [ ] **Recursos extras:** suporte a gravação de vídeo, disparo por botão físico do relógio e envio opcional de miniatura da última foto capturada.
