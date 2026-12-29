export function groupDigits(value: string) {
  return value.replace(/\B(?=(\d{3})+(?!\d))/g, ',')
}

export function formatWon(amount: number) {
  return `${amount.toLocaleString('ko-KR')}원`
}
