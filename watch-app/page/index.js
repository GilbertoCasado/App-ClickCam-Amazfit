import { BasePage } from '@zeppos/zml/base-page'
import {
  createWidget,
  deleteWidget,
  widget,
  prop,
  align,
  text_style,
  setStatusBarVisible
} from '@zos/ui'
import {
  Vibrator,
  VIBRATOR_SCENE_SHORT_LIGHT,
  VIBRATOR_SCENE_SHORT_STRONG,
  VIBRATOR_SCENE_NOTIFICATION
} from '@zos/sensor'
import { setPageBrightTime } from '@zos/display'
import { LocalStorage } from '@zos/storage'
import {
  COLORS,
  TITLE_STYLE,
  STATUS_BADGE_STYLE,
  SHUTTER_BUTTON_STYLE,
  CANCEL_HINT_STYLE,
  PRESET_VALUES,
  getPresetButtonStyle,
  FOOTER_BUTTON_STYLE
} from './index.style'

const STORAGE_KEY_DELAY = 'clickcam_delay_sec'
const PLAY_STORE_URL = 'https://play.google.com/store/apps/details?id=com.clickcam.companion'

function sanitizeDelay(val) {
  const num = Number(val)
  return PRESET_VALUES.includes(num) ? num : 0
}

Page(
  BasePage({
    state: {
      delay: 0,
      remaining: 0,
      phase: 'idle', // 'idle' | 'counting' | 'sending' | 'success'
      phoneStatus: 'connecting', // 'connecting' | 'ready' | 'camera_not_ready' | 'offline'
      cameraMode: 'photo', // 'photo' | 'video'
      recording: false,
      showingHelp: false,
      footerText: 'QR Code e Manual'
    },

    onInit() {
      this.localStorage = new LocalStorage()
      this.vibrator = new Vibrator()
      this.countdownTimer = null
      this.resetTimer = null
      this.mainWidgets = []
      this.helpWidgets = []

      const savedDelay = this.localStorage.getItem(STORAGE_KEY_DELAY, 0)
      this.state.delay = sanitizeDelay(savedDelay)

      try {
        setPageBrightTime({ brightTime: 60000 })
      } catch (_err) {}
    },

    build() {
      try {
        setStatusBarVisible(false)
      } catch (_err) {}

      createWidget(widget.FILL_RECT, {
        x: 0,
        y: 0,
        w: 390,
        h: 450,
        color: COLORS.bg
      })

      this.titleWidget = createWidget(widget.TEXT, TITLE_STYLE)

      this.statusBadge = createWidget(widget.BUTTON, {
        ...STATUS_BADGE_STYLE,
        click_func: () => {
          if (this.state.phoneStatus === 'offline' || this.state.phoneStatus === 'camera_not_ready') {
            this.openHelp()
          } else {
            this.vibrate(VIBRATOR_SCENE_SHORT_LIGHT)
            this.pingPhone()
          }
        }
      })

      this.shutterBtn = createWidget(widget.BUTTON, {
        ...SHUTTER_BUTTON_STYLE,
        click_func: () => {
          this.onShutterPressed()
        }
      })

      this.cancelHint = createWidget(widget.TEXT, CANCEL_HINT_STYLE)

      this.presetButtons = PRESET_VALUES.map((sec, idx) => {
        const label = `${sec}s`
        return {
          value: sec,
          widget: createWidget(widget.BUTTON, {
            ...getPresetButtonStyle(idx, label),
            click_func: () => {
              this.setDelay(sec)
            }
          })
        }
      })

      this.footerBtn = createWidget(widget.BUTTON, {
        ...FOOTER_BUTTON_STYLE,
        click_func: () => {
          this.openHelp()
        }
      })

      this.mainWidgets = [
        this.titleWidget,
        this.statusBadge,
        this.shutterBtn,
        this.cancelHint,
        ...this.presetButtons.map((item) => item.widget),
        this.footerBtn
      ]

      this.renderUI()
      this.pingPhone()
    },

    onResume() {
      if (!this.state.showingHelp) {
        this.pingPhone()
      }
    },

    openHelp() {
      if (this.state.showingHelp) return
      if (this.state.phase === 'counting') {
        this.cancelCountdown()
      }

      this.vibrate(VIBRATOR_SCENE_SHORT_LIGHT)
      this.state.showingHelp = true

      this.mainWidgets.forEach((w) => {
        try {
          w.setProperty(prop.VISIBLE, false)
        } catch (_err) {}
      })

      const title = createWidget(widget.TEXT, {
        x: 20,
        y: 16,
        w: 350,
        h: 34,
        color: COLORS.textPrimary,
        text_size: 24,
        align_h: align.CENTER_H,
        align_v: align.CENTER_V,
        text_style: text_style.NONE,
        text: 'Instalar App (v1.2.1)'
      })

      const qr = createWidget(widget.QRCODE, {
        content: PLAY_STORE_URL,
        x: 105,
        y: 70,
        w: 180,
        h: 180,
        bg_x: 91,
        bg_y: 56,
        bg_w: 208,
        bg_h: 208,
        bg_radius: 16
      })

      const manual = createWidget(widget.TEXT, {
        x: 20,
        y: 272,
        w: 350,
        h: 100,
        color: 0xd1d1d6,
        text_size: 18,
        align_h: align.LEFT,
        align_v: align.TOP,
        text_style: text_style.WRAP,
        text: '1. Leia o QR e instale o ClickCam\n2. Abra no celular e libere a câmera\n3. Volte aqui e toque em FOTO'
      })

      const closeBtn = createWidget(widget.BUTTON, {
        x: 45,
        y: 382,
        w: 300,
        h: 52,
        radius: 26,
        normal_color: COLORS.primary,
        press_color: COLORS.primaryPress,
        color: COLORS.textPrimary,
        text_size: 21,
        text: 'Fechar e Testar',
        click_func: () => {
          this.closeHelp()
        }
      })

      this.helpWidgets = [title, qr, manual, closeBtn]
    },

    closeHelp() {
      if (!this.state.showingHelp) return
      this.vibrate(VIBRATOR_SCENE_SHORT_LIGHT)

      this.helpWidgets.forEach((w) => {
        try {
          deleteWidget(w)
        } catch (_err) {}
      })
      this.helpWidgets = []
      this.state.showingHelp = false

      this.mainWidgets.forEach((w) => {
        try {
          w.setProperty(prop.VISIBLE, true)
        } catch (_err) {}
      })

      this.renderUI()
      this.pingPhone()
    },

    vibrate(scene) {
      try {
        this.vibrator.stop()
        this.vibrator.setMode(scene)
        this.vibrator.start()
      } catch (_err) {}
    },

    setDelay(nextDelay) {
      if (this.state.phase === 'counting' || this.state.phase === 'sending') {
        return
      }
      const valid = sanitizeDelay(nextDelay)
      this.state.delay = valid
      try {
        this.localStorage.setItem(STORAGE_KEY_DELAY, valid)
      } catch (_err) {}
      this.vibrate(VIBRATOR_SCENE_SHORT_LIGHT)
      this.renderUI()
    },

    onShutterPressed() {
      if (this.state.phase === 'sending') {
        return
      }

      if (this.state.phase === 'counting') {
        this.cancelCountdown()
        return
      }

      if (this.resetTimer) {
        clearTimeout(this.resetTimer)
        this.resetTimer = null
      }

      if (this.state.delay === 0) {
        this.triggerShutter()
      } else {
        this.startCountdown()
      }
    },

    startCountdown() {
      const total = this.state.delay
      this.state.phase = 'counting'
      this.state.remaining = total
      this.state.footerText = 'Contando...'

      try {
        setPageBrightTime({ brightTime: (total + 15) * 1000 })
      } catch (_err) {}

      this.vibrate(VIBRATOR_SCENE_SHORT_LIGHT)
      this.renderUI()

      this.countdownTimer = setInterval(() => {
        this.state.remaining -= 1

        if (this.state.remaining <= 0) {
          this.clearCountdownTimer()
          this.triggerShutter()
          return
        }

        if (this.state.remaining <= 3 || total <= 5) {
          this.vibrate(VIBRATOR_SCENE_SHORT_LIGHT)
        }
        this.renderUI()
      }, 1000)
    },

    cancelCountdown() {
      this.clearCountdownTimer()
      this.state.phase = 'idle'
      this.state.remaining = 0
      this.state.footerText = 'Cancelado'
      this.vibrate(VIBRATOR_SCENE_SHORT_LIGHT)
      this.renderUI()
    },

    clearCountdownTimer() {
      if (this.countdownTimer) {
        clearInterval(this.countdownTimer)
        this.countdownTimer = null
      }
    },

    pingPhone() {
      this.state.phoneStatus = 'connecting'
      this.renderUI()

      this.request({
        method: 'PING'
      })
        .then((res) => {
          if (res && res.ok) {
            const ready = Boolean(res.cameraReady ?? res.accessibilityEnabled)
            this.state.phoneStatus = ready ? 'ready' : 'camera_not_ready'
            this.state.cameraMode = res.mode === 'video' ? 'video' : 'photo'
            this.state.recording = Boolean(res.recording)
            this.state.footerText = ready ? 'QR Code e Manual' : 'Permita a câmera no cel.'
          } else {
            this.state.phoneStatus = 'offline'
            this.state.footerText = 'Abrir QR Code e Manual'
          }
          this.renderUI()
        })
        .catch(() => {
          this.state.phoneStatus = 'offline'
          this.state.footerText = 'Abrir QR Code e Manual'
          this.renderUI()
        })
    },

    triggerShutter() {
      this.state.phase = 'sending'
      this.state.footerText = 'Disparando...'
      this.renderUI()

      this.request({
        method: 'TRIGGER_SHUTTER',
        params: {
          delay: this.state.delay
        }
      })
        .then((res) => {
          if (res && res.ok) {
            this.state.phoneStatus = 'ready'
            if (res.method === 'camerax_video_start') {
              this.state.cameraMode = 'video'
              this.state.recording = true
              this.state.phase = 'idle'
              this.state.footerText = 'Gravando vídeo...'
              this.vibrate(VIBRATOR_SCENE_NOTIFICATION)
              this.renderUI()
              return
            }
            if (res.method === 'camerax_video_stop') {
              this.state.cameraMode = 'video'
              this.state.recording = false
              this.state.phase = 'success'
              this.state.footerText = 'Vídeo salvo!'
              this.vibrate(VIBRATOR_SCENE_NOTIFICATION)
              this.renderUI()

              this.resetTimer = setTimeout(() => {
                this.state.phase = 'idle'
                this.state.footerText = 'QR Code e Manual'
                this.renderUI()
              }, 1200)
              return
            }

            this.state.phase = 'success'
            this.state.footerText = 'Foto disparada!'
            this.vibrate(VIBRATOR_SCENE_NOTIFICATION)
            this.renderUI()

            this.resetTimer = setTimeout(() => {
              this.state.phase = 'idle'
              this.state.footerText = 'QR Code e Manual'
              this.renderUI()
            }, 1200)
            return
          }

          const errCode = res && res.error
          this.state.phase = 'idle'
          if (errCode === 'camera_not_ready' || errCode === 'accessibility_off') {
            this.state.phoneStatus = 'camera_not_ready'
            this.state.footerText = 'Permita a câmera no cel.'
          } else {
            this.state.phoneStatus = 'offline'
            this.state.footerText = 'Abrir QR Code e Manual'
          }
          this.vibrate(VIBRATOR_SCENE_SHORT_STRONG)
          this.renderUI()
        })
        .catch(() => {
          this.state.phase = 'idle'
          this.state.phoneStatus = 'offline'
          this.state.footerText = 'Abrir QR Code e Manual'
          this.vibrate(VIBRATOR_SCENE_SHORT_STRONG)
          this.renderUI()
        })
    },

    renderStatusBadge() {
      if (!this.statusBadge) return
      let text = 'Conectando...'
      let color = COLORS.statusConnecting

      if (this.state.phoneStatus === 'ready') {
        text = 'Pronto'
        color = COLORS.statusOk
      } else if (this.state.phoneStatus === 'camera_not_ready') {
        text = 'Sem Câmera'
        color = COLORS.statusOffline
      } else if (this.state.phoneStatus === 'offline') {
        text = 'Instalar ?'
        color = COLORS.statusOffline
      }

      this.statusBadge.setProperty(prop.MORE, {
        text,
        color
      })
    },

    renderUI() {
      if (this.state.showingHelp) return
      this.renderStatusBadge()

      if (this.shutterBtn) {
        const phase = this.state.phase
        if (phase === 'counting') {
          this.shutterBtn.setProperty(prop.MORE, {
            text: `${this.state.remaining}`,
            text_size: 80,
            normal_color: COLORS.countdown,
            press_color: COLORS.countdownPress
          })
        } else if (phase === 'sending') {
          this.shutterBtn.setProperty(prop.MORE, {
            text: '...',
            text_size: 48,
            normal_color: COLORS.sending,
            press_color: COLORS.sending
          })
        } else if (phase === 'success') {
          this.shutterBtn.setProperty(prop.MORE, {
            text: 'OK!',
            text_size: 48,
            normal_color: COLORS.success,
            press_color: COLORS.success
          })
        } else if (this.state.cameraMode === 'video') {
          if (this.state.recording) {
            this.shutterBtn.setProperty(prop.MORE, {
              text: 'PARAR',
              text_size: 38,
              normal_color: COLORS.countdown,
              press_color: COLORS.countdownPress
            })
          } else {
            const btnText = this.state.delay === 0 ? 'REC' : `REC\n${this.state.delay}s`
            this.shutterBtn.setProperty(prop.MORE, {
              text: btnText,
              text_size: this.state.delay === 0 ? 44 : 38,
              normal_color: COLORS.countdown,
              press_color: COLORS.countdownPress
            })
          }
        } else {
          const btnText = this.state.delay === 0 ? 'FOTO' : `FOTO\n${this.state.delay}s`
          this.shutterBtn.setProperty(prop.MORE, {
            text: btnText,
            text_size: this.state.delay === 0 ? 44 : 38,
            normal_color: COLORS.primary,
            press_color: COLORS.primaryPress
          })
        }
      }

      if (this.cancelHint) {
        this.cancelHint.setProperty(
          prop.TEXT,
          this.state.phase === 'counting' ? 'Toque para cancelar' : ''
        )
      }

      if (this.presetButtons) {
        this.presetButtons.forEach((item) => {
          const isActive = item.value === this.state.delay
          item.widget.setProperty(prop.MORE, {
            normal_color: isActive ? COLORS.surfaceActive : COLORS.surface
          })
        })
      }

      if (this.footerBtn) {
        const isOffline =
          this.state.phoneStatus === 'offline' || this.state.phoneStatus === 'camera_not_ready'
        this.footerBtn.setProperty(prop.MORE, {
          text: this.state.footerText,
          normal_color: isOffline ? COLORS.helpBg : COLORS.footerBg,
          color: isOffline ? COLORS.amber : COLORS.textSecondary
        })
      }
    },

    onDestroy() {
      this.clearCountdownTimer()
      if (this.resetTimer) {
        clearTimeout(this.resetTimer)
        this.resetTimer = null
      }
      this.helpWidgets.forEach((w) => {
        try {
          deleteWidget(w)
        } catch (_err) {}
      })
      this.helpWidgets = []
      try {
        this.vibrator.stop()
      } catch (_err) {}
    }
  })
)
