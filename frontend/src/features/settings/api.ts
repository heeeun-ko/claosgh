import { queryOptions, useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '../../shared/api/client'
import type { CategoryType, Resource, Setting, SettingInput, SettingsMap } from './types'

function typeQuery(resource: Resource, type: CategoryType) {
  return resource === 'categories' ? `?type=${type}` : ''
}

export function settingsQuery<K extends Resource>(resource: K, includeInactive = false, categoryType: CategoryType = 'EXPENSE') {
  const type = resource === 'categories' ? categoryType : undefined
  return queryOptions({
    queryKey: ['settings', resource, { includeInactive, type }],
    queryFn: ({ signal }) => api<SettingsMap[K][]>(
      `/api/${resource}?includeInactive=${includeInactive}${type ? `&type=${type}` : ''}`,
      { signal },
    ),
    retry: false,
    networkMode: 'always',
  })
}

export function saveSetting({ resource, body }: SettingInput, id?: number) {
  return id === undefined
    ? api<Setting>(`/api/${resource}`, { method: 'POST', body })
    : api<Setting>(`/api/${resource}/${id}`, { method: 'PUT', body })
}

export function toggleSetting(resource: Resource, item: Setting, type: CategoryType) {
  return api<Setting>(`/api/${resource}/${item.id}/active${typeQuery(resource, type)}`, {
    method: 'PATCH',
    body: { active: !item.active },
  })
}

export function useSettingMutation<T>(resource: Resource, save: (data: T) => Promise<Setting>) {
  const client = useQueryClient()
  return useMutation({
    mutationFn: save,
    retry: false,
    networkMode: 'always',
    onSuccess: (item) => {
      const refresh = [client.invalidateQueries({ queryKey: ['settings', resource] })]
      if ('color' in item) {
        refresh.push(client.invalidateQueries({ queryKey: [item.type === 'INCOME' ? 'incomes' : 'expenses'] }))
      } else {
        refresh.push(client.invalidateQueries({ queryKey: ['expenses'] }))
        if (resource === 'payment-methods') refresh.push(client.invalidateQueries({ queryKey: ['incomes'] }))
      }
      return Promise.all(refresh)
    },
  })
}

export function useDeleteSetting(resource: Resource, id: number, type: CategoryType) {
  const client = useQueryClient()
  return useMutation({
    mutationFn: () => api<void>(`/api/${resource}/${id}${typeQuery(resource, type)}`, { method: 'DELETE' }),
    networkMode: 'always',
    retry: false,
    onSettled: () => Promise.all([
      client.invalidateQueries({ queryKey: ['settings', resource] }),
      ...(resource === 'payment-methods' ? [client.invalidateQueries({ queryKey: ['cards'] })] : []),
    ]),
  })
}

export function useSettingOrder(resource: Resource, type: CategoryType) {
  const client = useQueryClient()
  return useMutation({
    mutationFn: (ordered: Setting[]) => api<void>(`/api/${resource}/order${typeQuery(resource, type)}`, {
      method: 'PATCH',
      body: { ids: ordered.map((item) => item.id) },
    }),
    networkMode: 'always',
    retry: false,
    onSettled: () => client.invalidateQueries({ queryKey: ['settings', resource] }),
  })
}
