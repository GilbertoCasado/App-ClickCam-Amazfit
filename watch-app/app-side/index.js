import { BaseSideService } from '@zeppos/zml/base-side'

const COMPANION_BASE_URL = 'http://127.0.0.1:8765'
const REQUEST_TIMEOUT_MS = 9000

function parseBody(body) {
  if (!body) return {}
  if (typeof body === 'string') {
    try {
      return JSON.parse(body)
    } catch (_err) {
      return { raw: body }
    }
  }
  return body
}

function fetchWithTimeout(options, timeoutMs = REQUEST_TIMEOUT_MS) {
  return Promise.race([
    fetch(options),
    new Promise((_, reject) => {
      setTimeout(() => reject(new Error('timeout')), timeoutMs)
    })
  ])
}

async function handlePing(res) {
  try {
    const response = await fetchWithTimeout({
      url: `${COMPANION_BASE_URL}/ping`,
      method: 'GET',
      headers: {
        Accept: 'application/json'
      }
    })
    const data = parseBody(response && response.body)
    const cameraReady = Boolean(data.cameraReady ?? data.accessibilityEnabled)
    res(null, {
      ok: Boolean(data.ok),
      cameraReady,
      lens: data.lens || 'back',
      flash: data.flash || 'auto',
      mode: data.mode || 'photo',
      recording: Boolean(data.recording),
      credits: typeof data.credits === 'number' ? data.credits : null,
      isPro: Boolean(data.isPro)
    })
  } catch (err) {
    res(null, {
      ok: false,
      error: 'offline',
      detail: err ? String(err.message || err) : 'unreachable'
    })
  }
}

async function handleTriggerShutter(params, res) {
  try {
    const delay = Number(params && params.delay) || 0
    const response = await fetchWithTimeout({
      url: `${COMPANION_BASE_URL}/shutter`,
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json'
      },
      body: JSON.stringify({
        source: 'bip6',
        delay
      })
    })
    const status = Number((response && response.status) || 200)
    const data = parseBody(response && response.body)

    if (status >= 200 && status < 300 && data.ok) {
      res(null, {
        ok: true,
        method: data.method || 'unknown',
        detail: data.detail || 'Disparo enviado',
        recording: Boolean(data.recording),
        credits: typeof data.credits === 'number' ? data.credits : null,
        isPro: Boolean(data.isPro)
      })
      return
    }

    res(null, {
      ok: false,
      error: data.error || (status === 403 ? 'no_credits' : status === 503 ? 'camera_not_ready' : 'companion_error'),
      detail: data.detail || `HTTP ${status}`,
      credits: typeof data.credits === 'number' ? data.credits : null,
      isPro: Boolean(data.isPro)
    })
  } catch (err) {
    res(null, {
      ok: false,
      error: 'offline',
      detail: err ? String(err.message || err) : 'unreachable'
    })
  }
}

AppSideService(
  BaseSideService({
    onInit() {},
    onRequest(req, res) {
      const method = req && req.method
      if (method === 'PING') {
        handlePing(res)
        return
      }
      if (method === 'TRIGGER_SHUTTER') {
        handleTriggerShutter(req && req.params, res)
        return
      }
      res(null, {
        ok: false,
        error: 'unknown_method',
        detail: `Unsupported method: ${String(method)}`
      })
    },
    onRun() {},
    onDestroy() {}
  })
)
