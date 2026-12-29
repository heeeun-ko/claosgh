import { queryOptions } from '@tanstack/react-query'
import { api } from '../../shared/api/client'
import { monthDates } from '../calendar/month'
import type { Expense } from '../expense/types'

export function periodExpensesQuery(fromMonth: string, toMonth: string) {
  const from = `${fromMonth}-01`
  const to = monthDates(toMonth).at(-1)!
  return queryOptions({
    networkMode: 'always',
    retry: false,
    queryKey: ['expenses', 'list', { from, to }],
    queryFn: async ({ signal }) => ({
      month: toMonth,
      expenses: await api<Expense[]>(`/api/expenses?from=${from}&to=${to}`, { signal }),
    }),
  })
}
