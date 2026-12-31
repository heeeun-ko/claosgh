export type DailySpending = { date: string; spent: number; count: number }

export type DailyIncome = { date: string; amount: number; count: number }

export type ScheduledAmount = {
  paymentMethodId: number
  name: string
  dueDate: string
  amount: number
}

export type Calendar = {
  month: string
  totalSpent: number
  days: DailySpending[]
  totalIncome: number
  incomeDays: DailyIncome[]
  cardPayments: ScheduledAmount[]
  annualFees: ScheduledAmount[]
  birthday: string | null
}

export type MonthGridProps = {
  month: string
  selected: string
  calendar?: Calendar
  onSelect: (date: string) => void
}

export type DayDetailProps = {
  date: string
  calendar?: Calendar
}
