import { queryOptions } from '@tanstack/react-query'
import { api } from '../../shared/api/client'
import type { CardsSummary, MonthlyPayments } from './types'

const options = { networkMode: 'always', retry: false } as const

export function cardsQuery(month: string) {
  return queryOptions({
    ...options,
    queryKey: ['cards', month],
    queryFn: ({ signal }) => api<CardsSummary>(`/api/cards/summary?month=${month}`, { signal }),
  })
}

export function cardPaymentsQuery(month: string, cardId: number, enabled: boolean) {
  return queryOptions({
    ...options,
    enabled,
    queryKey: ['card-payments', month, cardId],
    queryFn: ({ signal }) => api<MonthlyPayments>(
      `/api/card-payments?month=${month}&paymentMethodId=${cardId}`,
      { signal },
    ),
  })
}
