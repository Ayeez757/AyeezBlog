const PROD_TWIKOO_URL = 'https://twikoo.ayeez.cn'
const TWIKOO_HOSTNAME = (() => {
  try {
    return new URL(PROD_TWIKOO_URL).hostname
  } catch {
    return 'twikoo.ayeez.cn'
  }
})()

function getTwikooEnvId() {
  if (typeof window === 'undefined') return PROD_TWIKOO_URL
  const host = window.location.hostname
  if (host === TWIKOO_HOSTNAME) return PROD_TWIKOO_URL
  return `${window.location.origin}/twikoo-proxy/`
}

export function htmlToText(html) {
  const s = (html || '').toString()
  if (!s) return ''
  if (typeof document === 'undefined') return s
  // 评论来自第三方，只在惰性的模板中解析 HTML，避免触发资源事件。
  const template = document.createElement('template')
  template.innerHTML = s
  return template.content.textContent.trim()
}

export function mapCommentPathToPagePath(raw) {
  const s = (raw || '').toString()
  if (!s) return s
  // 友链页：Twikoo 历史评论聚合在 /link，但实际页面是 /links
  if (s === '/link') return '/links'
  return s
}

export function twikooKeysForUrl(rawUrl) {
  const pagePath = mapCommentPathToPagePath(rawUrl)
  const origin = window.location.origin
  const raw = (rawUrl || '').toString()

  const keys = new Set()
  if (raw) keys.add(raw)
  if (pagePath && pagePath !== raw) keys.add(pagePath)
  const rawIsAbs = raw.startsWith('http://') || raw.startsWith('https://')
  const pagePathIsAbs = pagePath && (pagePath.startsWith('http://') || pagePath.startsWith('https://'))
  if (raw && !rawIsAbs) keys.add(`${origin}${raw}`)
  if (pagePath && pagePath !== raw && !pagePathIsAbs) keys.add(`${origin}${pagePath}`)

  return Array.from(keys).filter(Boolean)
}

export async function twikooCommentGet({ url, before }) {
  const payload = { event: 'COMMENT_GET', url }
  if (before) payload.before = before
  const envId = getTwikooEnvId()

  const r = await fetch(envId, {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify(payload),
  })

  if (!r.ok) {
    let detail = ''
    try {
      detail = await r.text()
    } catch (_) {}
    throw new Error(`Twikoo 请求失败：${r.status}${detail ? ` ${detail}` : ''}`)
  }
  return await r.json()
}
