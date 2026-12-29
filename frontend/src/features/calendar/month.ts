export const weekdays = ['일', '월', '화', '수', '목', '금', '토']

export function monthOf(date: string) {
  return date.slice(0, 7)
}

export function shiftMonth(month: string, offset: number) {
  const [year, value] = month.split('-').map(Number)
  const index = year * 12 + value - 1 + offset
  return `${String(Math.floor(index / 12)).padStart(4, '0')}-${String(index % 12 + 1).padStart(2, '0')}`
}

export function monthDates(month: string) {
  const [year, value] = month.split('-').map(Number)
  return Array.from(
    { length: new Date(year, value, 0).getDate() },
    (_, i) => `${month}-${String(i + 1).padStart(2, '0')}`,
  )
}

export function weekdayOf(date: string) {
  const [year, month, day] = date.split('-').map(Number)
  return new Date(year, month - 1, day).getDay()
}

export function formatMonth(month: string) {
  const [year, value] = month.split('-').map(Number)
  return `${year}년 ${value}월`
}

export function formatDay(date: string) {
  const [, month, day] = date.split('-').map(Number)
  return `${month}월 ${day}일 ${weekdays[weekdayOf(date)]}요일`
}
