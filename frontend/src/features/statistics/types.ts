import type { Expense } from '../expense/types'
import type { PaymentType } from '../settings/types'

export type MonthTotal = { month: string; total: number }

export type Group = {
  id: number | null
  name: string
  color?: string
  type?: PaymentType
  total: number
  expenses: Expense[]
}

export type TrendChartProps = {
  months: MonthTotal[]
  selected: string
  onSelect: (month: string) => void
}

export type BreakdownProps = {
  title: string
  groups: Group[]
  total: number
}
