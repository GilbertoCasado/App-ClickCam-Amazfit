import { align, text_style } from '@zos/ui'
import { getDeviceInfo } from '@zos/device'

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
  amber: 0xf5b841,
  helpBg: 0x2b2110,
  footerBg: 0x161618,
  textPrimary: 0xffffff,
  textSecondary: 0xaeaeb2,
  statusOk: 0x30d158,
  statusOffline: 0xff9f0a,
  statusConnecting: 0x8e8e93
}

export const PRESET_VALUES = [0, 3, 5, 10]

export function getScreenMetrics() {
  try {
    const info = getDeviceInfo() || {}
    return {
      width: Number(info.width) || 390,
      height: Number(info.height) || 450,
      isRound: Number(info.screenShape) === 1
    }
  } catch (_err) {
    return { width: 390, height: 450, isRound: false }
  }
}

export function buildLayoutStyles(metrics = getScreenMetrics()) {
  const { width, height, isRound } = metrics

  if (isRound) {
    const r = Math.round
    const statusW = r(width * 0.46)
    const statusH = r(height * 0.092)
    const shutterSize = r(width * 0.42)
    const presetRowW = r(width * 0.78)
    const gap = r(width * 0.018)
    const btnW = Math.floor((presetRowW - gap * 3) / 4)
    const presetStartX = Math.floor((width - (btnW * 4 + gap * 3)) / 2)
    const presetY = r(height * 0.625)
    const presetH = r(height * 0.13)
    const footerW = r(width * 0.56)
    const footerH = r(height * 0.096)

    const qrSize = r(width * 0.36)
    const qrPad = r(width * 0.025)
    const qrBgSize = qrSize + qrPad * 2
    const qrX = Math.floor((width - qrSize) / 2)
    const qrBgX = Math.floor((width - qrBgSize) / 2)
    const qrBgY = r(height * 0.145)
    const qrY = qrBgY + qrPad

    return {
      width,
      height,
      isRound: true,
      bgRect: { x: 0, y: 0, w: width, h: height, color: COLORS.bg },
      title: null,
      statusBadge: {
        x: Math.floor((width - statusW) / 2),
        y: r(height * 0.052),
        w: statusW,
        h: statusH,
        radius: Math.floor(statusH / 2),
        normal_color: COLORS.surface,
        press_color: 0x2c2c2e,
        color: COLORS.statusConnecting,
        text_size: r(width * 0.044),
        text: 'Conectando...'
      },
      shutterButton: {
        x: Math.floor((width - shutterSize) / 2),
        y: r(height * 0.165),
        w: shutterSize,
        h: shutterSize,
        radius: Math.floor(shutterSize / 2),
        normal_color: COLORS.primary,
        press_color: COLORS.primaryPress,
        color: COLORS.textPrimary,
        text_size: r(width * 0.092),
        text: 'FOTO'
      },
      shutterSizes: {
        countdown: r(width * 0.165),
        status: r(width * 0.1),
        normal: r(width * 0.092),
        compact: r(width * 0.078)
      },
      cancelHint: {
        x: Math.floor((width - r(width * 0.64)) / 2),
        y: r(height * 0.575),
        w: r(width * 0.64),
        h: r(height * 0.048),
        color: COLORS.textSecondary,
        text_size: r(width * 0.036),
        align_h: align.CENTER_H,
        align_v: align.CENTER_V,
        text_style: text_style.NONE,
        text: ''
      },
      getPresetButton: (index, label) => ({
        x: presetStartX + index * (btnW + gap),
        y: presetY,
        w: btnW,
        h: presetH,
        radius: r(width * 0.036),
        normal_color: COLORS.surface,
        press_color: 0x2c2c2e,
        color: COLORS.textPrimary,
        text_size: r(width * 0.052),
        text: label
      }),
      footerButton: {
        x: Math.floor((width - footerW) / 2),
        y: r(height * 0.785),
        w: footerW,
        h: footerH,
        radius: Math.floor(footerH / 2),
        normal_color: COLORS.footerBg,
        press_color: 0x2c2c2e,
        color: COLORS.textSecondary,
        text_size: r(width * 0.038),
        text: 'QR / Manual'
      },
      help: {
        title: {
          x: Math.floor((width - r(width * 0.66)) / 2),
          y: r(height * 0.055),
          w: r(width * 0.66),
          h: r(height * 0.075),
          color: COLORS.textPrimary,
          text_size: r(width * 0.046),
          align_h: align.CENTER_H,
          align_v: align.CENTER_V,
          text_style: text_style.NONE
        },
        qr: {
          x: qrX,
          y: qrY,
          w: qrSize,
          h: qrSize,
          bg_x: qrBgX,
          bg_y: qrBgY,
          bg_w: qrBgSize,
          bg_h: qrBgSize,
          bg_radius: r(width * 0.034)
        },
        manual: {
          x: Math.floor((width - r(width * 0.74)) / 2),
          y: qrBgY + qrBgSize + r(height * 0.025),
          w: r(width * 0.74),
          h: r(height * 0.2),
          color: 0xd1d1d6,
          text_size: r(width * 0.036),
          align_h: align.CENTER_H,
          align_v: align.TOP,
          text_style: text_style.WRAP,
          text: '1. Leia o QR e instale o ClickCam\n2. Abra no cel. e libere a câmera\n3. Volte aqui e toque em FOTO'
        },
        closeBtn: {
          x: Math.floor((width - r(width * 0.54)) / 2),
          y: r(height * 0.795),
          w: r(width * 0.54),
          h: r(height * 0.105),
          radius: r(height * 0.052),
          normal_color: COLORS.primary,
          press_color: COLORS.primaryPress,
          color: COLORS.textPrimary,
          text_size: r(width * 0.042),
          text: 'Fechar e Testar'
        }
      }
    }
  }

  // Rectangular / Square watches (reference 390x450 Bip 6, scaled cleanly for Bip 5 / Bip Max / Active)
  const sx = width / 390
  const sy = height / 450
  const rx = (v) => Math.round(v * sx)
  const ry = (v) => Math.round(v * sy)
  const sf = Math.min(sx, sy)
  const rf = (v) => Math.round(v * sf)

  const shutterSize = rf(200)
  const gap = rx(8)
  const startX = rx(15)
  const btnW = rx(84)

  return {
    width,
    height,
    isRound: false,
    bgRect: { x: 0, y: 0, w: width, h: height, color: COLORS.bg },
    title: {
      x: rx(20),
      y: ry(24),
      w: rx(148),
      h: ry(44),
      color: COLORS.textPrimary,
      text_size: rf(28),
      align_h: align.LEFT,
      align_v: align.CENTER_V,
      text_style: text_style.NONE,
      text: 'ClickCam'
    },
    statusBadge: {
      x: rx(174),
      y: ry(22),
      w: rx(196),
      h: ry(48),
      radius: ry(24),
      normal_color: COLORS.surface,
      press_color: 0x2c2c2e,
      color: COLORS.statusConnecting,
      text_size: rf(20),
      text: 'Conectando...'
    },
    shutterButton: {
      x: Math.floor((width - shutterSize) / 2),
      y: ry(78),
      w: shutterSize,
      h: shutterSize,
      radius: Math.floor(shutterSize / 2),
      normal_color: COLORS.primary,
      press_color: COLORS.primaryPress,
      color: COLORS.textPrimary,
      text_size: rf(44),
      text: 'FOTO'
    },
    shutterSizes: {
      countdown: rf(80),
      status: rf(48),
      normal: rf(44),
      compact: rf(38)
    },
    cancelHint: {
      x: rx(20),
      y: ry(282),
      w: rx(350),
      h: ry(24),
      color: COLORS.textSecondary,
      text_size: rf(18),
      align_h: align.CENTER_H,
      align_v: align.CENTER_V,
      text_style: text_style.NONE,
      text: ''
    },
    getPresetButton: (index, label) => ({
      x: startX + index * (btnW + gap),
      y: ry(312),
      w: btnW,
      h: ry(70),
      radius: rf(18),
      normal_color: COLORS.surface,
      press_color: 0x2c2c2e,
      color: COLORS.textPrimary,
      text_size: rf(26),
      text: label
    }),
    footerButton: {
      x: rx(24),
      y: ry(392),
      w: rx(342),
      h: ry(46),
      radius: rf(16),
      normal_color: COLORS.footerBg,
      press_color: 0x2c2c2e,
      color: COLORS.textSecondary,
      text_size: rf(19),
      text: 'QR Code e Manual'
    },
    help: {
      title: {
        x: rx(20),
        y: ry(16),
        w: rx(350),
        h: ry(34),
        color: COLORS.textPrimary,
        text_size: rf(24),
        align_h: align.CENTER_H,
        align_v: align.CENTER_V,
        text_style: text_style.NONE
      },
      qr: {
        x: Math.floor((width - rf(180)) / 2),
        y: ry(70),
        w: rf(180),
        h: rf(180),
        bg_x: Math.floor((width - rf(208)) / 2),
        bg_y: ry(56),
        bg_w: rf(208),
        bg_h: rf(208),
        bg_radius: rf(16)
      },
      manual: {
        x: rx(20),
        y: ry(272),
        w: rx(350),
        h: ry(100),
        color: 0xd1d1d6,
        text_size: rf(18),
        align_h: align.LEFT,
        align_v: align.TOP,
        text_style: text_style.WRAP,
        text: '1. Leia o QR e instale o ClickCam\n2. Abra no celular e libere a câmera\n3. Volte aqui e toque em FOTO'
      },
      closeBtn: {
        x: rx(45),
        y: ry(382),
        w: rx(300),
        h: ry(52),
        radius: rf(26),
        normal_color: COLORS.primary,
        press_color: COLORS.primaryPress,
        color: COLORS.textPrimary,
        text_size: rf(21),
        text: 'Fechar e Testar'
      }
    }
  }
}
