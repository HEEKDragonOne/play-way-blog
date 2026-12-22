import MarkdownIt from 'markdown-it'
import hljs from 'highlight.js/lib/core'
import bash from 'highlight.js/lib/languages/bash'
import css from 'highlight.js/lib/languages/css'
import java from 'highlight.js/lib/languages/java'
import javascript from 'highlight.js/lib/languages/javascript'
import json from 'highlight.js/lib/languages/json'
import markdown from 'highlight.js/lib/languages/markdown'
import python from 'highlight.js/lib/languages/python'
import sql from 'highlight.js/lib/languages/sql'
import typescript from 'highlight.js/lib/languages/typescript'
import xml from 'highlight.js/lib/languages/xml'
import yaml from 'highlight.js/lib/languages/yaml'

hljs.registerLanguage('bash', bash)
hljs.registerLanguage('css', css)
hljs.registerLanguage('java', java)
hljs.registerLanguage('javascript', javascript)
hljs.registerLanguage('js', javascript)
hljs.registerLanguage('json', json)
hljs.registerLanguage('markdown', markdown)
hljs.registerLanguage('md', markdown)
hljs.registerLanguage('python', python)
hljs.registerLanguage('sql', sql)
hljs.registerLanguage('typescript', typescript)
hljs.registerLanguage('ts', typescript)
hljs.registerLanguage('html', xml)
hljs.registerLanguage('xml', xml)
hljs.registerLanguage('yaml', yaml)
hljs.registerLanguage('yml', yaml)

const slugCount = new Map()

function resetSlugCount() {
  slugCount.clear()
}

function slugify(text) {
  const base = String(text)
    .replace(/<[^>]+>/g, '')
    .trim()
    .toLowerCase()
    .replace(/\s+/g, '-')
    .replace(/[^\w\u4e00-\u9fa5-]/g, '')
  const count = slugCount.get(base) || 0
  slugCount.set(base, count + 1)
  return count === 0 ? base : `${base}-${count}`
}

function escapeHtml(text) {
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function highlight(code, lang) {
  if (lang && hljs.getLanguage(lang)) {
    try {
      return hljs.highlight(code, { language: lang, ignoreIllegals: true }).value
    } catch {
      /* fall through */
    }
  }
  return escapeHtml(code)
}

const md = new MarkdownIt({
  html: true,
  linkify: true,
  breaks: false,
  typographer: false,
})

md.renderer.rules.fence = (tokens, idx) => {
  const token = tokens[idx]
  const code = token.content.replace(/\n$/, '')
  const info = (token.info || '').trim()
  const lang = info.split(/\s+/)[0].toLowerCase()
  const language = lang || 'text'
  const highlighted = highlight(code, lang)
  const lineCount = code.split('\n').length

  const gutter = Array.from({ length: lineCount }, (_, index) => `<span class="line">${index + 1}</span>`).join('<br>')

  return (
    `<figure class="highlight mac-code ${escapeHtml(language)}" data-language="${escapeHtml(language)}">` +
    '<div class="code-header">' +
    '<span class="mac-dots" aria-hidden="true">' +
    '<i class="mac-dot mac-dot-red"></i><i class="mac-dot mac-dot-yellow"></i><i class="mac-dot mac-dot-green"></i>' +
    '</span>' +
    '<div class="code-actions">' +
    `<span class="code-lang">${escapeHtml(language.toUpperCase())}</span>` +
    '<button type="button" class="code-action copy-btn" aria-label="复制代码">复制代码</button>' +
    '<button type="button" class="code-action code-toggle" aria-label="折叠代码"><span class="code-chevron"></span></button>' +
    '</div>' +
    '</div>' +
    '<div class="code-body">' +
    '<table><tr>' +
    `<td class="gutter"><pre>${gutter}</pre></td>` +
    `<td class="code"><pre><code class="hljs ${escapeHtml(language)}">${highlighted}</code></pre></td>` +
    '</tr></table>' +
    '</div>' +
    '</figure>'
  )
}

const defaultLinkOpen = md.renderer.rules.link_open || ((tokens, idx, options, env, self) => self.renderToken(tokens, idx, options))

md.renderer.rules.link_open = (tokens, idx, options, env, self) => {
  const token = tokens[idx]
  const href = token.attrGet('href') || ''
  if (/^https?:\/\//.test(href)) {
    token.attrSet('target', '_blank')
    token.attrSet('rel', 'noopener noreferrer')
  }
  env.inLink = true
  return defaultLinkOpen(tokens, idx, options, env, self)
}

const defaultLinkClose = md.renderer.rules.link_close || ((tokens, idx, options, env, self) => self.renderToken(tokens, idx, options))

md.renderer.rules.link_close = (tokens, idx, options, env, self) => {
  env.inLink = false
  return defaultLinkClose(tokens, idx, options, env, self)
}

md.renderer.rules.image = (tokens, idx, options, env) => {
  const token = tokens[idx]
  const src = token.attrGet('src') || ''
  const alt = token.content || ''
  const title = token.attrGet('title') || ''
  const caption = title || alt
  const image = `<img src="${escapeHtml(src)}" alt="${escapeHtml(alt)}" loading="lazy">`

  if (env.inLink) return image

  const figure =
    `<a class="fancybox" href="${escapeHtml(src)}" data-caption="${escapeHtml(caption)}">${image}</a>`
  const figcaption = caption ? `<figcaption class="image-caption">${escapeHtml(caption)}</figcaption>` : ''
  return figure + figcaption
}

md.renderer.rules.heading_open = (tokens, idx, options, env, self) => {
  const token = tokens[idx]
  const inline = tokens[idx + 1]
  const text = inline && inline.content ? inline.content : ''
  const id = slugify(text)
  token.attrSet('id', id)
  const level = token.tag
  const anchor = `<a class="anchorjs-link anchorjs-link-left" href="#${encodeURIComponent(id)}" aria-label="Anchor"></a>`
  return `<${level} id="${escapeHtml(id)}">${anchor}`
}

export function renderMarkdown(source) {
  resetSlugCount()
  return md.render(source || '')
}
