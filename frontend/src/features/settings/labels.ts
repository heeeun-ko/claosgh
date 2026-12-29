import type { PaymentType, Resource } from './types'

export const sections = [
  { resource: 'payment-methods', label: '결제수단' },
  { resource: 'categories', label: '카테고리' },
  { resource: 'persons', label: '사람' },
] as const satisfies readonly { resource: Resource; label: string }[]

export const paymentTypes = [
  { value: 'CREDIT', label: '신용카드' },
  { value: 'DEBIT', label: '체크카드' },
  { value: 'TRANSFER', label: '계좌이체' },
  { value: 'CASH', label: '현금' },
] as const satisfies readonly { value: PaymentType; label: string }[]

export const paymentMonths = ['같은 달', '다음 달', '다다음 달']

export function paymentTypeLabel(type: PaymentType) {
  return paymentTypes.find((option) => option.value === type)?.label
}
