# Guia Pronto para Submissão — Google Play Console (`com.clickcam.companion`)

Use os textos e respostas abaixo para preencher o painel do Google Play Console sem erros.

---

## 1. Arquivos Visuais Gerados (`store-assets/`)
- **Ícone do app (512×512 PNG, RGB opaco):** [`play-store-icon-512.png`](./play-store-icon-512.png)
- **Gráfico de recursos / Feature Graphic (1024×500 PNG, RGB opaco):** [`feature-graphic-1024x500.png`](./feature-graphic-1024x500.png)
- **Capturas de tela de smartphone (4 prontas em `1080×1920` RGB, sem fotos pessoais):**
  - [`screenshot-1-camera.png`](./screenshot-1-camera.png)
  - [`screenshot-2-video.png`](./screenshot-2-video.png)
  - [`screenshot-3-timer.png`](./screenshot-3-timer.png)
  - [`screenshot-4-controls.png`](./screenshot-4-controls.png)

---

## 2. Detalhes do App (Português — Brasil / `pt-BR`)
- **Nome do app (máx. 30 caracteres):**
  `ClickCam - Câmera Amazfit` *(25 caracteres)*
- **Descrição curta (máx. 80 caracteres):**
  `Disparador remoto de fotos e vídeos para celular controlado pelo Amazfit.` *(73 caracteres)*
- **Descrição completa:**
  ```text
  O ClickCam transforma seu smartwatch Amazfit em um disparador remoto sem fio para a câmera do seu celular Android — ideal para selfies, fotos em grupo, tripés e gravações de vídeo à distância.

  Principais recursos:
  • Disparo instantâneo (0s) ou com temporizador rápido (3s, 5s e 10s) direto no relógio
  • Suporte a Fotos e Gravação de Vídeo (REC / PARAR) com retorno tátil no pulso
  • Câmera nativa baseada em CameraX com foco por toque, controle de exposição (EV), flash, grade 3x3 e zoom (0.6x / 1x / 2x)
  • Correção automática de orientação via acelerômetro e salvamento direto na galeria principal (DCIM/Camera)
  • Funciona localmente via conexão segura entre o app Zepp no celular e o ClickCam

  Como usar:
  1. Instale também o mini-app ClickCam no seu relógio pela Zepp App Store.
  2. Abra o ClickCam no celular e conceda permissão de Câmera (e Microfone para vídeos com áudio).
  3. Abra o ClickCam no relógio, escolha o timer e toque no botão de disparo.

  Sem anúncios invasivos durante o disparo ou gravação — e com opção de compra única para remover todos os anúncios permanentemente.
  ```

---

## 3. Store Listing (English — United States / `en-US`)
- **App name (max 30 chars):**
  `ClickCam - Amazfit Camera` *(25 chars)*
- **Short description (max 80 chars):**
  `Remote photo and video camera shutter controlled from your Amazfit watch.` *(73 chars)*
- **Full description:**
  ```text
  ClickCam turns your Amazfit smartwatch into a wireless remote camera shutter for your Android phone — ideal for hands-free selfies, group photos, tripod shots, and remote video recording.

  Key features:
  • Instant shutter (0s) or quick countdown timer presets (3s, 5s, 10s) directly from your wrist
  • Photo capture and Video recording (REC / STOP) with haptic feedback on your watch
  • Native CameraX viewfinder with tap-to-focus, exposure slider (EV), flash modes, 3x3 grid, and zoom presets
  • Automatic accelerometer-aware photo/video orientation and direct saving to your main Gallery (DCIM/Camera)
  • Privacy-friendly local communication between the Zepp app on your phone and ClickCam

  How to use:
  1. Install the ClickCam watch app from the Zepp App Store on your Amazfit watch.
  2. Open ClickCam on your Android phone and grant Camera permission (plus Microphone for video audio).
  3. Open ClickCam on your watch, pick a timer, and tap the shutter button.

  Optional one-time purchase available for unlimited captures and an ad-free experience.
  ```

---

## 3B. Ficha de la tienda (Español — `es-419` / `es-ES`)
- **Nombre de la aplicación (máx. 30 caracteres):**
  `ClickCam - Cámara Amazfit` *(25 caracteres)*
- **Descripción breve (máx. 80 caracteres):**
  `Disparador remoto de fotos y videos para móvil controlado por Amazfit.` *(70 caracteres)*
- **Descripción completa:**
  ```text
  ClickCam convierte tu reloj inteligente Amazfit en un disparador remoto inalámbrico para la cámara de tu teléfono Android — ideal para selfies, fotos en grupo, trípodes y grabaciones de video a distancia.

  Funciones principales:
  • Disparo instantáneo (0s) o temporizador rápido (3s, 5s, 10s) directamente desde tu muñeca
  • Captura de fotos y grabación de video (REC / PARAR) con vibración de respuesta en el reloj
  • Visor nativo basado en CameraX con enfoque táctil, control de exposición (EV), modos de flash, cuadrícula 3x3 y zoom (0.6x / 1x / 2x)
  • Corrección automática de orientación por acelerómetro y guardado directo en tu Galería principal (DCIM/Camera)
  • Comunicación local segura entre la app Zepp de tu teléfono y ClickCam

  Cómo usar:
  1. Instala también la mini-app ClickCam en tu reloj desde la Zepp App Store.
  2. Abre ClickCam en tu móvil Android y concede el permiso de Cámara (y Micrófono para video con audio).
  3. Abre ClickCam en tu reloj, elige el temporizador y toca el botón de disparo.

  Compra única opcional disponible para uso ilimitado y sin anuncios.
  ```

---

## 4. Política de Privacidade & `app-ads.txt`
- **URL da Política de Privacidade:**
  `https://gilbertocasado.github.io/App-ClickCam-Amazfit/privacy-policy.html`
- **Site do desenvolvedor (Play Console → Detalhes da loja):**
  - Se você criar o repositório público `GilbertoCasado.github.io` no GitHub com o arquivo `app-ads.txt` na raiz, use:
    `https://gilbertocasado.github.io`
  - Assim, o verificador do AdMob encontrará `https://gilbertocasado.github.io/app-ads.txt` automaticamente.

---

## 5. Produto no App (Compra Única "Remover anúncios")
No menu **Monetizar com o Google Play → Produtos → Produtos no app → Criar produto**:
- **ID do produto:** `clickcam_remove_ads` *(exatamente assim, minúsculo e com underline)*
- **Nome:** `Remover anúncios (ClickCam Pro)`
- **Descrição:** `Remove permanentemente os banners de publicidade do ClickCam.`
- **Preço sugerido:** R$ 9,90 (ou USD 1.99)
- Lembre-se de clicar em **Ativar** após salvar o produto.

---

## 6. Respostas para os Questionários ("Conteúdo do app")
- **Anúncios:** **Sim**, meu app contém anúncios.
- **ID de publicidade (`AD_ID`):** **Sim**, meu app usa o ID de publicidade para **Publicidade ou marketing** (via Google AdMob SDK).
- **Segurança dos dados (Data Safety):**
  - Coleta ou compartilha dados? **Sim** (por causa do SDK de terceiros Google AdMob / Google Play Billing).
  - O app em si **não coleta nem envia fotos/vídeos**; marque apenas os tipos coletados automaticamente pelo SDK do AdMob para publicidade/análise/prevenção a fraudes:
    - **ID do dispositivo ou outros IDs** (coletado e compartilhado, efêmero/criptografado em trânsito, finalidade: Publicidade ou marketing / Análise / Prevenção a fraudes).
    - **Informações e desempenho do app** (registros de falhas / diagnósticos do SDK do AdMob, se aplicável).
    - **Histórico de compras** (gerenciado pelo Google Play Billing para restaurar `clickcam_remove_ads`).
  - Dados criptografados em trânsito? **Sim** (TLS/HTTPS usado pelo AdMob e Play Billing; nenhuma foto sai do dispositivo).
  - O usuário pode solicitar exclusão de dados? Informar que não há conta de usuário nem armazenamento em servidor próprio (`Não se aplica` / exclusão local pelo usuário).
- **Público-alvo e conteúdo (IARC):**
  - Categoria sugerida: **Fotografia** (`Photography`).
  - Faixa etária: **13+ / Público geral** (não marcar crianças menores de 13 anos para evitar restrições de anúncios infantis no AdMob).
- **Acesso ao app (App Access):** todas as funcionalidades estão disponíveis sem login ou conta.

---

## 7. Passo Final Antes de Subir o `.aab` para Produção
Depois que você criar o app, o bloco de **Banner** e o bloco **Premiado (Rewarded)** no painel do Google AdMob (`https://admob.google.com`):
1. Abra o arquivo local `android-companion/admob.properties` (ele é privado e ignorado pelo Git), preencha seus 3 IDs reais (inclusive `ADMOB_REWARDED_ID`):
   ```properties
   ADMOB_APP_ID=ca-app-pub-SEU_ID_REAL~SEU_APP_ID
   ADMOB_BANNER_ID=ca-app-pub-SEU_ID_REAL/SEU_BANNER_ID
   ADMOB_REWARDED_ID=ca-app-pub-SEU_ID_REAL/SEU_BLOCO_PREMIADO
   ```
2. Gere novamente o pacote `.aab` oficial já assinado com sua chave `upload-keystore.jks`:
   ```bash
   cd android-companion && ./gradlew bundleRelease
   ```
3. Envie o arquivo gerado em `android-companion/app/build/outputs/bundle/release/app-release.aab` no Google Play Console.
