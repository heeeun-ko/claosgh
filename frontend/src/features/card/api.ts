import { queryOptions } from '@tanstack/react-query'
import { api } from '../../shared/api/client'
import type { Calendar } from '../calendar/types'
import type { CardsSummary, MonthlyPayments } from './types'

const options = { networkMode: 'always', retry: false } as const

export function cardsQuery(month: string) {
  return queryOptions({
    ...options,
    queryKey: ['cards', month],
    // 카드 요약의 연회비는 오늘 기준 다음 청구일이라, 조회 월에 나가는 연회비는 캘린더에서 함께 받는다.
    queryFn: async ({ signal }) => {
      const [summary, { annualFees }] = await Promise.all([
        api<CardsSummary>(`/api/cards/summary?month=${month}`, { signal }),
        api<Calendar>(`/api/calendar?month=${month}`, { signal }),
      ])
      return { ...summary, annualFees }
    },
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
