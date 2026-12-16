import { BasePage } from '@zeppos/zml/base-page'
import { createWidget, widget, prop, setStatusBarVisible } from '@zos/ui'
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
  FOOTER_STYLE
} from './index.style'

const STORAGE_KEY_DELAY = 'clickcam_delay_sec'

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
      footerText: 'Toque p/ bater'
    },

    onInit() {
      this.localStorage = new LocalStorage()
      this.vibrator = new Vibrator()
      this.countdownTimer = null
      this.resetTimer = null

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

      createWidget(widget.TEXT, TITLE_STYLE)

      this.statusBadge = createWidget(widget.BUTTON, {
        ...STATUS_BADGE_STYLE,
        click_func: () => {
          this.pingPhone()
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

      this.footerWidget = createWidget(widget.TEXT, FOOTER_STYLE)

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
      this.renderStatusBadge()

      this.request({
        method: 'PING'
      })
        .then((res) => {
          if (res && res.ok) {
            const ready = Boolean(res.cameraReady ?? res.accessibilityEnabled)
            this.state.phoneStatus = ready ? 'ready' : 'camera_not_ready'
            this.state.cameraMode = res.mode === 'video' ? 'video' : 'photo'
            this.state.recording = Boolean(res.recording)
          } else {
            this.state.phoneStatus = 'offline'
          }
          this.renderUI()
        })
        .catch(() => {
          this.state.phoneStatus = 'offline'
          this.renderStatusBadge()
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
                this.state.footerText = 'Toque p/ gravar'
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
              this.state.footerText = 'Toque p/ bater'
              this.renderUI()
            }, 1200)
            return
          }

          const errCode = res && res.error
          this.state.phase = 'idle'
          if (errCode === 'camera_not_ready' || errCode === 'accessibility_off') {
            this.state.phoneStatus = 'camera_not_ready'
            this.state.footerText = 'Permita a câmera'
          } else {
            this.state.phoneStatus = 'offline'
            this.state.footerText = 'Abra o ClickCam'
          }
          this.vibrate(VIBRATOR_SCENE_SHORT_STRONG)
          this.renderUI()
        })
        .catch(() => {
          this.state.phase = 'idle'
          this.state.phoneStatus = 'offline'
          this.state.footerText = 'Sem resposta do cel.'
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
        text = 'App offline'
        color = COLORS.statusOffline
      }

      this.statusBadge.setProperty(prop.MORE, {
        text,
        color
      })
    },

    renderUI() {
      this.renderStatusBadge()

      if (this.shutterBtn) {
        const phase = this.state.phase
        if (phase === 'counting') {
          this.shutterBtn.setProperty(prop.MORE, {
            text: `${this.state.remaining}`,
            text_size: 84,
            normal_color: COLORS.countdown,
            press_color: COLORS.countdownPress
          })
        } else if (phase === 'sending') {
          this.shutterBtn.setProperty(prop.MORE, {
            text: '...',
            text_size: 50,
            normal_color: COLORS.sending,
            press_color: COLORS.sending
          })
        } else if (phase === 'success') {
          this.shutterBtn.setProperty(prop.MORE, {
            text: 'OK!',
            text_size: 50,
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

      if (this.footerWidget) {
        this.footerWidget.setProperty(prop.TEXT, this.state.footerText)
      }
    },

    onDestroy() {
      this.clearCountdownTimer()
      if (this.resetTimer) {
        clearTimeout(this.resetTimer)
        this.resetTimer = null
      }
      try {
        this.vibrator.stop()
      } catch (_err) {}
    }
  })
)
