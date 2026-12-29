import { queryOptions, useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '../../shared/api/client'
import { expenseInput, readAmount } from './form'
import type { CardPayment, Expense, ExpenseDraft } from './types'

const options = { networkMode: 'always', retry: false } as const
const detailKey = (id?: number) => ['expenses', 'detail', id] as const

export function expenseQuery(id?: number) {
  return queryOptions({
    ...options,
    queryKey: detailKey(id),
    enabled: id !== undefined,
    refetchOnWindowFocus: false,
    queryFn: ({ signal }) => api<Expense>(`/api/expenses/${id}`, { signal }),
  })
}

function useRefreshExpenses() {
  const client = useQueryClient()
  return () => Promise.all([
    client.invalidateQueries({ queryKey: ['expenses', 'list'] }),
    client.invalidateQueries({ queryKey: ['calendar'] }),
    client.invalidateQueries({ queryKey: ['cards'] }),
    client.invalidateQueries({ queryKey: ['card-payments'] }),
  ])
}

export function useSaveExpense(id?: number) {
  const client = useQueryClient()
  const refresh = useRefreshExpenses()
  return useMutation({
    ...options,
    mutationFn: (draft: ExpenseDraft) => {
      const body = expenseInput(draft)
      return id === undefined
        ? api<Expense>('/api/expenses', { method: 'POST', body })
        : api<Expense>(`/api/expenses/${id}`, { method: 'PUT', body })
    },
    onSuccess: (saved) => {
      client.setQueryData(detailKey(saved.id), saved)
      return refresh()
    },
  })
}

export function useDeleteExpense(id: number) {
  const client = useQueryClient()
  const refresh = useRefreshExpenses()
  return useMutation({
    ...options,
    mutationFn: () => api<void>(`/api/expenses/${id}`, { method: 'DELETE' }),
    onSuccess: async () => {
      await refresh()
      client.removeQueries({ queryKey: detailKey(id) })
    },
  })
}

export function useSavePayment(expenseId: number, paymentId: number) {
  const client = useQueryClient()
  const refresh = useRefreshExpenses()
  return useMutation({
    ...options,
    mutationFn: (value: string) => api<CardPayment>(`/api/card-payments/${paymentId}`, {
      method: 'PATCH',
      body: { amount: readAmount(value) },
    }),
    onSuccess: (saved) => {
      // 다른 지출 입력값을 편집 중이어도 서버가 확정한 해당 회차만 교체한다.
      client.setQueryData<Expense>(detailKey(expenseId), (expense) => expense && ({
        ...expense,
        cardPayments: expense.cardPayments.map((item) => item.id === saved.id ? saved : item),
      }))
      return refresh()
    },
  })
}
