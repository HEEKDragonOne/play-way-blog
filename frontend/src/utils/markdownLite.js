import MarkdownIt from 'markdown-it'

/**
 * 轻量 Markdown 渲染：用于公告等短文本卡片。
 *
 * 与 utils/markdown.js 的区别：不加载 highlight.js 及其语言包，
 * 避免在首页同步 bundle 中引入约 175KB 的高亮代码（首页不需要代码高亮）。
 * 同时关闭原始 HTML，防止后台配置的公告内容注入脚本。
 */
const md = new MarkdownIt({
  html: false,
  linkify: true,
  breaks: false,
  typographer: false,
})

export function renderMarkdownLite(source) {
  return md.render(source || '')
}
