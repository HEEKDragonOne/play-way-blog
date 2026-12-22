export function stripMarkdown(source) {
  return String(source)
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/!\[[^\]]*\]\([^)]*\)/g, ' ')
    .replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
    .replace(/<[^>]+>/g, ' ')
    .replace(/[#>*`~\-|]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
}

export function countWords(source) {
  return stripMarkdown(source).replace(/[\s\r\n]/g, '').length
}

export function formatWordCount(count) {
  if (count > 9999) return `${Math.round(count / 1000)}k`
  if (count > 999) return `${Math.round(count / 100) / 10}k`
  return String(count)
}

export function min2read(source, awl = 2, wpm = 60) {
  return Math.floor(countWords(source) / (awl * wpm)) + 1
}
