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
  x: 105,
  y: 74,
  w: 180,
  h: 180,
  radius: 90,
  normal_color: COLORS.primary,
  press_color: COLORS.primaryPress,
  color: COLORS.textPrimary,
  text_size: 40,
  text: 'FOTO'
}

export const CANCEL_HINT_STYLE = {
  x: 24,
  y: 256,
  w: 342,
  h: 24,
  color: COLORS.textSecondary,
  text_size: 18,
  align_h: align.CENTER_H,
  align_v: align.CENTER_V,
  text_style: text_style.NONE,
  text: ''
}

export const PRESET_VALUES = [0, 3, 5, 10]

export function getPresetButtonStyle(index, label) {
  const gap = 10
  const startX = 20
  const btnW = 80
  return {
    x: startX + index * (btnW + gap),
    y: 284,
    w: btnW,
    h: 50,
    radius: 14,
    normal_color: COLORS.surface,
    press_color: 0x2c2c2e,
    color: COLORS.textPrimary,
    text_size: 22,
    text: label
  }
}

export const MINUS_BUTTON_STYLE = {
  x: 20,
  y: 348,
  w: 84,
  h: 56,
  radius: 16,
  normal_color: COLORS.surface,
  press_color: 0x2c2c2e,
  color: COLORS.textPrimary,
  text_size: 32,
  text: '−'
}

export const DELAY_LABEL_STYLE = {
  x: 110,
  y: 348,
  w: 170,
  h: 56,
  color: COLORS.textPrimary,
  text_size: 24,
  align_h: align.CENTER_H,
  align_v: align.CENTER_V,
  text_style: text_style.NONE,
  text: 'Instantâneo'
}

export const PLUS_BUTTON_STYLE = {
  x: 286,
  y: 348,
  w: 84,
  h: 56,
  radius: 16,
  normal_color: COLORS.surface,
  press_color: 0x2c2c2e,
  color: COLORS.textPrimary,
  text_size: 32,
  text: '+'
}

export const FOOTER_STYLE = {
  x: 20,
  y: 412,
  w: 350,
  h: 28,
  color: COLORS.textSecondary,
  text_size: 18,
  align_h: align.CENTER_H,
  align_v: align.CENTER_V,
  text_style: text_style.NONE,
  text: 'Toque p/ bater'
}
