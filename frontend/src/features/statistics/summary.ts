import { monthOf } from '../calendar/month'
import type { Expense } from '../expense/types'
import type { Group, MonthTotal } from './types'

// 캘린더의 월 합계와 같도록 실적 제외 지출도 포함해 내 몫을 더한다.
export function sumExpenses(expenses: Expense[]) {
  return expenses.reduce((sum, { myAmount }) => sum + myAmount, 0)
}

export function inMonth(expenses: Expense[], month: string) {
  return expenses.filter(({ usedDate }) => monthOf(usedDate) === month)
}

export function monthTotals(expenses: Expense[], months: string[]): MonthTotal[] {
  return months.map((month) => ({ month, total: sumExpenses(inMonth(expenses, month)) }))
}

function groupBy(expenses: Expense[], describe: (expense: Expense) => Omit<Group, 'total' | 'expenses'>) {
  const groups = new Map<number | null, Group>()
  for (const expense of expenses) {
    const info = describe(expense)
    const group = groups.get(info.id) ?? { ...info, total: 0, expenses: [] }
    group.total += expense.myAmount
    group.expenses.push(expense)
    groups.set(info.id, group)
  }
  return [...groups.values()].sort((a, b) => b.total - a.total)
}

export function byCategory(expenses: Expense[]) {
  return groupBy(expenses, ({ category }) => category)
}

export function byPaymentMethod(expenses: Expense[]) {
  return groupBy(expenses, ({ paymentMethod }) => paymentMethod ?? { id: null, name: '미지정' })
}

export function percent(amount: number, total: number) {
  const rate = amount / total * 100
  return rate < 1 ? '1% 미만' : `${Math.round(rate)}%`
}
