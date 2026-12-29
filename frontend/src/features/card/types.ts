import type { ScheduledAmount } from '../calendar/types'
import type { PaymentType } from '../settings/types'

export type CardPerformance = {
  used: number
  target: number | null
  remaining: number | null
  achieved: boolean | null
  rate: number | null
  benefit: string | null
}

export type MonthlyDue = { amount: number; dueDate: string }

export type CardSummary = {
  paymentMethodId: number
  name: string
  type: Extract<PaymentType, 'CREDIT' | 'DEBIT'>
  performance: CardPerformance
  dueThisMonth: MonthlyDue | null
  dueNextMonth: MonthlyDue | null
  annualFee: { amount: number; nextDate: string; daysLeft: number } | null
}

export type CardsSummary = {
  month: string
  totalDueThisMonth: number
  totalDueNextMonth: number
  cards: CardSummary[]
}

export type PaymentItem = {
  id: number
  installmentNo: number
  installmentMonths: number
  amount: number
  dueDate: string
  expenseId: number
  title: string
  usedDate: string
  paymentMethodId: number
  paymentMethodName: string
}

export type MonthlyPayments = {
  month: string
  totalAmount: number
  payments: PaymentItem[]
}

export type CardItemProps = {
  card: CardSummary
  month: string
  fee?: ScheduledAmount
}

export type DueDetailsProps = {
  cardId: number
  month: string
  due: MonthlyDue
}
