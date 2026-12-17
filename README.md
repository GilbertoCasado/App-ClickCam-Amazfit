# ClickCam — Amazfit + Android CameraX (v1.5.0)

Câmera remota para smartphones **Android** controlada diretamente pelo seu smartwatch **Amazfit** (Zepp OS 3.0+ — modelos quadrados e redondos), com suporte multilíngue (**Inglês** padrão, **Português** e **Espanhol**), baseada em **CameraX oficial** do Google, com **Google AdMob** (Banner + Anúncio Premiado com créditos: `10` iniciais e `+5` acumuláveis por anúncio), consentimento **UMP/GDPR** + compra única **"Pro Ilimitado / Remover anúncios"** via **Google Play Billing** e **Política de Privacidade** pronta para publicação nas lojas.

---

## Funcionalidades

### No relógio (`watch-app/` — Zepp OS v1.5.0, `appId: 1142025`)
- **Idiomas integrados:** detecta automaticamente **Inglês (padrão)**, **Português (BR/PT)** e **Espanhol**.
- **Layout responsivo (quadrados e redondos):** adapta automaticamente para **Amazfit Bip 6**, **Bip 5**, **Bip Max**, **Active / Active 2 / Active 3 / Max**, **GTS 4**, **Balance 1/2/3/Ultra**, **T-Rex 3 / Pro / Ultra**, **GTR 4**, **Cheetah** e **Falcon**.
- **Saldo de créditos sincronizado:** exibe no badge do relógio `Pronto (10)`, `Pro ∞` ou `0 créditos`.
- **Disparo instantâneo (`0s`)** e **timer rápido** com 4 botões grandes (`0s`, `3s`, `5s`, `10s`).
- **Suporte automático a Foto e Vídeo:** exibe **FOTO** no modo Foto, ou **REC / PARAR** no modo Vídeo.
- **Manual e QR Code integrados:** se o app do celular não estiver aberto/instalado, exibe o QR Code direto para a **Google Play Store** + mini manual de 3 passos na própria tela do relógio.

### No celular (`android-companion/` — Kotlin + CameraX v1.5.0)
- **Três idiomas automáticos:** interface traduzida para **Inglês** (fallback global), **Português** e **Espanhol**.
- **Visual imersivo estilo câmera nativa:**
  - **Barra superior:** Flash (`Off`, `Auto`, `On`, `Lanterna`), Timer (`Off`, `3s`, `5s`, `10s`), Proporção (`3:4`, `9:16`, `Full`), pill de **créditos** (`10 cr` / `PRO ∞`), gaveta expansível (Grade 3×3, Som, **Pro Ilimitado**, **+5 créditos**, **Privacidade**, **Opções de anúncios** GDPR quando exigido e status do relógio) e ícone de conexão.
  - **Viewfinder interativo:** pinça para zoom + cápsula dinâmica (`0.6`, `1×`, `2`), toque para focar, exposição (`±` / EV) e grade 3×3.
  - **Deck inferior:** alternância **Vídeo / Foto**, miniatura real arredondada, obturador duplo-anel, troca de lente e **banner AdMob discreto** abaixo dos controles (nunca sobrepõe o visor; oculto durante gravação e para usuários Pro).
- **Orientação automática via acelerômetro (`OrientationEventListener`):** fotos, vídeos e ícones acompanham a posição física do celular.
- **Salvamento na galeria principal (`DCIM/Camera` via `MediaStore`).**

---

## Como Compilar e Testar

### 1. App Android (`android-companion/`)
```bash
cd android-companion
./gradlew testDebugUnitTest assembleDebug bundleRelease
```
- APK de debug: `android-companion/app/build/outputs/apk/debug/app-debug.apk`
- AAB de release (Google Play): `android-companion/app/build/outputs/bundle/release/app-release.aab`

#### Configuração de Produção (AdMob e Assinatura — arquivos locais não versionados)
> Veja também os modelos [`android-companion/admob.properties.example`](./android-companion/admob.properties.example), [`android-companion/keystore.properties.example`](./android-companion/keystore.properties.example) e o guia pronto de publicação em [`store-assets/play-store-listing.md`](./store-assets/play-store-listing.md).

1. Crie `android-companion/admob.properties` com seus IDs reais do AdMob:
   ```properties
   ADMOB_APP_ID=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
   ADMOB_BANNER_ID=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
   ADMOB_REWARDED_ID=ca-app-pub-XXXXXXXXXXXXXXXX/WWWWWWWWWW
   ```
   *(Sem esse arquivo, o app usa os IDs oficiais de teste do Google AdMob com segurança.)*
2. Crie `android-companion/keystore.properties` apontando para sua chave de upload (`.jks`) antes de gerar o `.aab` final da Play Store:
   ```properties
   storeFile=upload-keystore.jks
   storePassword=SUA_SENHA
   keyAlias=clickcam
   keyPassword=SUA_SENHA
   ```
3. Crie na Google Play Console o produto único (compra no app / INAPP) com ID **`clickcam_remove_ads`**.

### 2. App do Relógio (`watch-app/`)
> `@zeppos/zml` está fixado em `0.0.43` por compatibilidade com o compilador QuickJS (`@zeppos/qjsc`) durante o `zeus preview`.

```bash
cd watch-app
npm install
npm run build
```
- Para publicação na **Zepp App Store**: cadastre o app em `console.zepp.com`, coloque o `appId` gerado em `watch-app/app.json`, rode `npm run build` e envie o `.zab` gerado em `watch-app/dist/`.
- Para testar localmente no Bip 6: `npx zeus preview -t "Amazfit Bip 6" --local --host <IP>`.

---

## Política de Privacidade (GitHub Pages)
Disponível em [`docs/privacy-policy.html`](./docs/privacy-policy.html) (Português e English), pronta para ser usada na Google Play Console e na Zepp Developer Console via GitHub Pages:
`https://gilbertocasado.github.io/App-ClickCam-Amazfit/privacy-policy.html`
