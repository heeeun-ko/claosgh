import { queryOptions, useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '../../shared/api/client'
import type { Resource, Setting, SettingInput, SettingsMap } from './types'

export function settingsQuery<K extends Resource>(resource: K, includeInactive = false) {
  return queryOptions({
    queryKey: ['settings', resource, { includeInactive }],
    queryFn: ({ signal }) => api<SettingsMap[K][]>(
      `/api/${resource}?includeInactive=${includeInactive}`,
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

export function toggleSetting(resource: Resource, item: Setting) {
  return api<Setting>(`/api/${resource}/${item.id}/active`, {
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
    onSuccess: () => client.invalidateQueries({ queryKey: ['settings', resource] }),
  })
}

export function useSettingOrder(resource: Resource) {
  const client = useQueryClient()
  return useMutation({
    mutationFn: (ordered: Setting[]) => api<void>(`/api/${resource}/order`, {
      method: 'PATCH',
      body: { ids: ordered.map((item) => item.id) },
    }),
    networkMode: 'always',
    retry: false,
    onSettled: () => client.invalidateQueries({ queryKey: ['settings', resource] }),
  })
}
