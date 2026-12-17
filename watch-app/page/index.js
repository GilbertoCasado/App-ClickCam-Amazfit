import { BasePage } from '@zeppos/zml/base-page'
import {
  createWidget,
  deleteWidget,
  widget,
  prop,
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
import { getText } from '@zos/i18n'
import {
  COLORS,
  PRESET_VALUES,
  buildLayoutStyles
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
      credits: null,
      isPro: false,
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
      this.layout = buildLayoutStyles()

      this.state.footerText = this.layout.isRound
        ? getText('footer_help_round')
        : getText('footer_help_square')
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

      const L = this.layout
      createWidget(widget.FILL_RECT, L.bgRect)

      this.titleWidget = L.title ? createWidget(widget.TEXT, L.title) : null

      this.statusBadge = createWidget(widget.BUTTON, {
        ...L.statusBadge,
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
        ...L.shutterButton,
        click_func: () => {
          this.onShutterPressed()
        }
      })

      this.cancelHint = createWidget(widget.TEXT, L.cancelHint)

      this.presetButtons = PRESET_VALUES.map((sec, idx) => {
        const label = `${sec}s`
        return {
          value: sec,
          widget: createWidget(widget.BUTTON, {
            ...L.getPresetButton(idx, label),
            click_func: () => {
              this.setDelay(sec)
            }
          })
        }
      })

      this.footerBtn = createWidget(widget.BUTTON, {
        ...L.footerButton,
        click_func: () => {
          this.openHelp()
        }
      })

      this.mainWidgets = [
        ...(this.titleWidget ? [this.titleWidget] : []),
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

    defaultFooterText() {
      return this.layout && this.layout.isRound
        ? getText('footer_help_round')
        : getText('footer_help_square')
    },

    offlineFooterText() {
      return this.layout && this.layout.isRound
        ? getText('footer_install_round')
        : getText('footer_install_square')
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

      const H = this.layout.help
      const title = createWidget(widget.TEXT, {
        ...H.title,
        text: getText('help_title')
      })

      const qr = createWidget(widget.QRCODE, {
        content: PLAY_STORE_URL,
        ...H.qr
      })

      const manual = createWidget(widget.TEXT, H.manual)

      const closeBtn = createWidget(widget.BUTTON, {
        ...H.closeBtn,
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
      this.state.footerText = getText('footer_counting')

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
      this.state.footerText = getText('footer_cancelled')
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
            this.state.credits = typeof res.credits === 'number' ? res.credits : null
            this.state.isPro = Boolean(res.isPro)
            if (!ready) {
              this.state.footerText = getText('footer_allow_camera')
            } else if (!this.state.isPro && this.state.credits === 0) {
              this.state.footerText = getText('footer_recharge')
            } else {
              this.state.footerText = this.defaultFooterText()
            }
          } else {
            this.state.phoneStatus = 'offline'
            this.state.footerText = this.offlineFooterText()
          }
          this.renderUI()
        })
        .catch(() => {
          this.state.phoneStatus = 'offline'
          this.state.footerText = this.offlineFooterText()
          this.renderUI()
        })
    },

    triggerShutter() {
      this.state.phase = 'sending'
      this.state.footerText = getText('footer_sending')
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
            if (typeof res.credits === 'number') {
              this.state.credits = res.credits
            }
            this.state.isPro = Boolean(res.isPro)
            if (res.method === 'camerax_video_start') {
              this.state.cameraMode = 'video'
              this.state.recording = true
              this.state.phase = 'idle'
              this.state.footerText = getText('footer_video_recording')
              this.vibrate(VIBRATOR_SCENE_NOTIFICATION)
              this.renderUI()
              return
            }
            if (res.method === 'camerax_video_stop') {
              this.state.cameraMode = 'video'
              this.state.recording = false
              this.state.phase = 'success'
              this.state.footerText = getText('footer_video_saved')
              this.vibrate(VIBRATOR_SCENE_NOTIFICATION)
              this.renderUI()

              this.resetTimer = setTimeout(() => {
                this.state.phase = 'idle'
                this.state.footerText = this.defaultFooterText()
                this.renderUI()
              }, 1200)
              return
            }

            this.state.phase = 'success'
            this.state.footerText = getText('footer_photo_done')
            this.vibrate(VIBRATOR_SCENE_NOTIFICATION)
            this.renderUI()

            this.resetTimer = setTimeout(() => {
              this.state.phase = 'idle'
              this.state.footerText = this.defaultFooterText()
              this.renderUI()
            }, 1200)
            return
          }

          const errCode = res && res.error
          this.state.phase = 'idle'
          if (errCode === 'no_credits') {
            this.state.phoneStatus = 'ready'
            this.state.credits = 0
            this.state.isPro = false
            this.state.footerText = getText('footer_recharge')
          } else if (errCode === 'camera_not_ready' || errCode === 'accessibility_off') {
            this.state.phoneStatus = 'camera_not_ready'
            this.state.footerText = getText('footer_allow_camera')
          } else {
            this.state.phoneStatus = 'offline'
            this.state.footerText = this.offlineFooterText()
          }
          this.vibrate(VIBRATOR_SCENE_SHORT_STRONG)
          this.renderUI()
        })
        .catch(() => {
          this.state.phase = 'idle'
          this.state.phoneStatus = 'offline'
          this.state.footerText = this.offlineFooterText()
          this.vibrate(VIBRATOR_SCENE_SHORT_STRONG)
          this.renderUI()
        })
    },

    renderStatusBadge() {
      if (!this.statusBadge) return
      let text = getText('status_connecting')
      let color = COLORS.statusConnecting

      if (this.state.phoneStatus === 'ready') {
        if (this.state.isPro) {
          text = getText('status_pro')
          color = COLORS.statusOk
        } else if (this.state.credits === 0) {
          text = getText('status_no_credits')
          color = COLORS.statusOffline
        } else if (typeof this.state.credits === 'number') {
          text = `${getText('status_ready')} (${this.state.credits})`
          color = COLORS.statusOk
        } else {
          text = getText('status_ready')
          color = COLORS.statusOk
        }
      } else if (this.state.phoneStatus === 'camera_not_ready') {
        text = getText('status_no_camera')
        color = COLORS.statusOffline
      } else if (this.state.phoneStatus === 'offline') {
        text = getText('status_install')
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

      const sizes = this.layout.shutterSizes
      if (this.shutterBtn) {
        const phase = this.state.phase
        if (phase === 'counting') {
          this.shutterBtn.setProperty(prop.MORE, {
            text: `${this.state.remaining}`,
            text_size: sizes.countdown,
            normal_color: COLORS.countdown,
            press_color: COLORS.countdownPress
          })
        } else if (phase === 'sending') {
          this.shutterBtn.setProperty(prop.MORE, {
            text: '...',
            text_size: sizes.status,
            normal_color: COLORS.sending,
            press_color: COLORS.sending
          })
        } else if (phase === 'success') {
          this.shutterBtn.setProperty(prop.MORE, {
            text: 'OK!',
            text_size: sizes.status,
            normal_color: COLORS.success,
            press_color: COLORS.success
          })
        } else if (this.state.cameraMode === 'video') {
          if (this.state.recording) {
            this.shutterBtn.setProperty(prop.MORE, {
              text: getText('btn_stop'),
              text_size: sizes.compact,
              normal_color: COLORS.countdown,
              press_color: COLORS.countdownPress
            })
          } else {
            const recLbl = getText('btn_rec')
            const btnText = this.state.delay === 0 ? recLbl : `${recLbl}\n${this.state.delay}s`
            this.shutterBtn.setProperty(prop.MORE, {
              text: btnText,
              text_size: this.state.delay === 0 ? sizes.normal : sizes.compact,
              normal_color: COLORS.countdown,
              press_color: COLORS.countdownPress
            })
          }
        } else {
          const photoLbl = getText('btn_photo')
          const btnText = this.state.delay === 0 ? photoLbl : `${photoLbl}\n${this.state.delay}s`
          this.shutterBtn.setProperty(prop.MORE, {
            text: btnText,
            text_size: this.state.delay === 0 ? sizes.normal : sizes.compact,
            normal_color: COLORS.primary,
            press_color: COLORS.primaryPress
          })
        }
      }

      if (this.cancelHint) {
        this.cancelHint.setProperty(
          prop.TEXT,
          this.state.phase === 'counting' ? getText('cancel_hint') : ''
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
