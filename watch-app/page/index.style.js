import { align, text_style } from '@zos/ui'

export const SCREEN_WIDTH = 390
export const SCREEN_HEIGHT = 450

export const COLORS = {
  bg: 0x000000,
  surface: 0x1c1c1e,
  surfaceActive: 0x0a84ff,
  primary: 0x0a84ff,
  primaryPress: 0x0060df,
  countdown: 0xff453a,
  countdownPress: 0xd70015,
  sending: 0xff9f0a,
  success: 0x30d158,
  textPrimary: 0xffffff,
  textSecondary: 0xaeaeb2,
  statusOk: 0x30d158,
  statusOffline: 0xff9f0a,
  statusConnecting: 0x8e8e93
}

export const TITLE_STYLE = {
  x: 20,
  y: 18,
  w: 165,
  h: 40,
  color: COLORS.textPrimary,
  text_size: 28,
  align_h: align.LEFT,
  align_v: align.CENTER_V,
  text_style: text_style.NONE,
  text: 'ClickCam'
}

export const STATUS_BADGE_STYLE = {
  x: 190,
  y: 20,
  w: 180,
  h: 38,
  radius: 19,
  normal_color: COLORS.surface,
  press_color: 0x2c2c2e,
  color: COLORS.statusConnecting,
  text_size: 20,
  text: 'Conectando...'
}

export const SHUTTER_BUTTON_STYLE = {
  x: 90,
  y: 72,
  w: 210,
  h: 210,
  radius: 105,
  normal_color: COLORS.primary,
  press_color: COLORS.primaryPress,
  color: COLORS.textPrimary,
  text_size: 44,
  text: 'FOTO'
}

export const CANCEL_HINT_STYLE = {
  x: 24,
  y: 288,
  w: 342,
  h: 26,
  color: COLORS.textSecondary,
  text_size: 19,
  align_h: align.CENTER_H,
  align_v: align.CENTER_V,
  text_style: text_style.NONE,
  text: ''
}

export const PRESET_VALUES = [0, 3, 5, 10]

export function getPresetButtonStyle(index, label) {
  const gap = 8
  const startX = 15
  const btnW = 84
  return {
    x: startX + index * (btnW + gap),
    y: 322,
    w: btnW,
    h: 74,
    radius: 18,
    normal_color: COLORS.surface,
    press_color: 0x2c2c2e,
    color: COLORS.textPrimary,
    text_size: 26,
    text: label
  }
}

export const FOOTER_STYLE = {
  x: 20,
  y: 406,
  w: 350,
  h: 30,
  color: COLORS.textSecondary,
  text_size: 20,
  align_h: align.CENTER_H,
  align_v: align.CENTER_V,
  text_style: text_style.NONE,
  text: 'Toque p/ bater'
}
