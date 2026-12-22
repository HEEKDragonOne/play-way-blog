const WEEKDAYS = ['日', '一', '二', '三', '四', '五', '六']

export function parseDate(value) {
  if (value instanceof Date) return value
  const [datePart, timePart = '00:00:00'] = String(value).trim().split(/\s+/)
  const [y, m, d] = datePart.split('-').map(Number)
  const [hh = 0, mm = 0, ss = 0] = timePart.split(':').map(Number)
  return new Date(y, m - 1, d, hh, mm, ss)
}

function pad(n) {
  return String(n).padStart(2, '0')
}

function dayPeriod(hours) {
  if (hours < 5) return '凌晨'
  if (hours < 8) return '早上'
  if (hours < 11) return '上午'
  if (hours < 13) return '中午'
  if (hours < 18) return '下午'
  return '晚上'
}

export function formatDate(value, format = 'YYYY-MM-DD') {
  const date = parseDate(value)
  const y = date.getFullYear()
  const m = date.getMonth() + 1
  const d = date.getDate()
  const hh = date.getHours()
  const mm = date.getMinutes()
  const ss = date.getSeconds()

  if (format.includes('LL')) {
    let result = `${y}年${m}月${d}日`
    if (format.includes('a')) {
      result += ` ${dayPeriod(hh)}`
    }
    return result
  }

  return format
    .replace('YYYY', String(y))
    .replace('MM', pad(m))
    .replace('DD', pad(d))
    .replace('HH', pad(hh))
    .replace('mm', pad(mm))
    .replace('ss', pad(ss))
    .replace('M', String(m))
    .replace('D', String(d))
    .replace('ddd', `星期${WEEKDAYS[date.getDay()]}`)
}

export function formatMonthDay(value) {
  const date = parseDate(value)
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function formatYear(value) {
  return String(parseDate(value).getFullYear())
}

export function compareDate(a, b) {
  return parseDate(a).getTime() - parseDate(b).getTime()
}
