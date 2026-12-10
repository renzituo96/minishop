import DOMPurify from 'dompurify'

const ALLOWED_TAGS = [
  'div', 'p', 'br', 'span',
  'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
  'ul', 'ol', 'li',
  'strong', 'b', 'em', 'i', 'u', 's', 'del',
  'blockquote', 'hr',
  'table', 'thead', 'tbody', 'tfoot', 'tr', 'th', 'td',
  'img', 'a'
]

const ALLOWED_ATTR = [
  'class', 'src', 'alt', 'title', 'width', 'height',
  'href', 'target', 'rel', 'colspan', 'rowspan'
]

// 仅允许 http/https 与单斜杠站内相对路径，拒绝 javascript:/data:/vbscript: 及 // 协议相对路径
const SAFE_URI_REGEXP = /^(?:https?:\/\/|\/(?!\/))/i

let hookRegistered = false

function ensureHooks() {
  if (hookRegistered || typeof window === 'undefined') {
    return
  }
  DOMPurify.addHook('afterSanitizeAttributes', (node) => {
    if (node.tagName === 'A') {
      const target = node.getAttribute('target')
      if (target && target !== '_blank' && target !== '_self') {
        node.removeAttribute('target')
      }
      node.setAttribute('rel', 'noopener noreferrer')
    }
    if (node.tagName === 'IMG') {
      const src = node.getAttribute('src')?.trim() || ''
      if (!SAFE_URI_REGEXP.test(src)) {
        node.remove()
      }
    }
  })
  hookRegistered = true
}

/**
 * 富文本 HTML 前端二次清洗（与后端 Jsoup 白名单共同构成纵深防御）。
 */
export function sanitizeHtml(raw?: string | null): string {
  if (!raw) {
    return ''
  }
  ensureHooks()
  return DOMPurify.sanitize(raw, {
    ALLOWED_TAGS,
    ALLOWED_ATTR,
    ALLOW_DATA_ATTR: false,
    ALLOWED_URI_REGEXP: SAFE_URI_REGEXP
  })
}
