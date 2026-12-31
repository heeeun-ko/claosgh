import { queryOptions, useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '../../shared/api/client'
import type { CategoryType } from '../settings/types'
import { entryInput, readAmount } from './form'
import type { CardPayment, Entry, EntryDraft, Expense } from './types'

const options = { networkMode: 'always', retry: false } as const
const resource = (type: CategoryType) => type === 'INCOME' ? 'incomes' : 'expenses'
const detailKey = (type: CategoryType, id?: number) => [resource(type), 'detail', id] as const

export function entryQuery(type: CategoryType, id?: number) {
  return queryOptions({
    ...options,
    queryKey: detailKey(type, id),
    enabled: id !== undefined,
    refetchOnWindowFocus: false,
    queryFn: ({ signal }) => api<Entry>(`/api/${resource(type)}/${id}`, { signal }),
  })
}

function useRefreshEntries(type: CategoryType) {
  const client = useQueryClient()
  return () => Promise.all([
    client.invalidateQueries({ queryKey: [resource(type), 'list'] }),
    client.invalidateQueries({ queryKey: ['calendar'] }),
    ...(type === 'EXPENSE' ? [
      client.invalidateQueries({ queryKey: ['cards'] }),
      client.invalidateQueries({ queryKey: ['card-payments'] }),
    ] : []),
  ])
}

export function useSaveEntry(type: CategoryType, id?: number) {
  const client = useQueryClient()
  const refresh = useRefreshEntries(type)
  return useMutation({
    ...options,
    mutationFn: (draft: EntryDraft) => {
      const body = entryInput(type, draft)
      return id === undefined
        ? api<Entry>(`/api/${resource(type)}`, { method: 'POST', body })
        : api<Entry>(`/api/${resource(type)}/${id}`, { method: 'PUT', body })
    },
    onSuccess: (saved) => {
      client.setQueryData(detailKey(type, saved.id), saved)
      return refresh()
    },
  })
}

export function useDeleteEntry(type: CategoryType, id: number) {
  const client = useQueryClient()
  const refresh = useRefreshEntries(type)
  return useMutation({
    ...options,
    mutationFn: () => api<void>(`/api/${resource(type)}/${id}`, { method: 'DELETE' }),
    onSuccess: async () => {
      await refresh()
      client.removeQueries({ queryKey: detailKey(type, id) })
    },
  })
}

export function useSavePayment(expenseId: number, paymentId: number) {
  const client = useQueryClient()
  const refresh = useRefreshEntries('EXPENSE')
  return useMutation({
    ...options,
    mutationFn: (value: string) => api<CardPayment>(`/api/card-payments/${paymentId}`, {
      method: 'PATCH',
      body: { amount: readAmount(value) },
    }),
    onSuccess: (saved) => {
      // 다른 지출 입력값을 편집 중이어도 서버가 확정한 해당 회차만 교체한다.
      client.setQueryData<Expense>(detailKey('EXPENSE', expenseId), (expense) => expense && ({
        ...expense,
        cardPayments: expense.cardPayments.map((item) => item.id === saved.id ? saved : item),
      }))
      return refresh()
    },
  })
}
