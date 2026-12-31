import { queryOptions } from '@tanstack/react-query'
import { api } from '../../shared/api/client'
import type { Expense, Income } from '../entry/types'
import type { Calendar } from './types'

const options = { networkMode: 'always', retry: false } as const

export function calendarQuery(month: string) {
  return queryOptions({
    ...options,
    queryKey: ['calendar', month],
    queryFn: ({ signal }) => api<Calendar>(`/api/calendar?month=${month}`, { signal }),
  })
}

export function dayEntriesQuery(resource: 'expenses' | 'incomes', date: string) {
  return queryOptions({
    ...options,
    queryKey: [resource, 'list', { from: date, to: date }],
    queryFn: ({ signal }) => api<Expense[] | Income[]>(`/api/${resource}?from=${date}&to=${date}`, { signal }),
  })
}
