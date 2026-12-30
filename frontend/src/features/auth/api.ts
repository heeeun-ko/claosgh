import { api } from '../../shared/api/client'
import type { Credentials, SessionUser, Signup } from './types'

const sessionChannel = typeof BroadcastChannel === 'undefined'
  ? null
  : new BroadcastChannel('claosgh-logout')

export function onOtherTabLogout(handler: () => void) {
  sessionChannel?.addEventListener('message', handler)
  return () => sessionChannel?.removeEventListener('message', handler)
}

export function getSession(signal: AbortSignal) {
  return api<SessionUser>('/api/auth/me', { signal })
}

export function login(credentials: Credentials) {
  return api('/api/auth/login', { method: 'POST', body: credentials })
}

export function signup(details: Signup) {
  return api<SessionUser>('/api/auth/signup', { method: 'POST', body: details })
}

export async function logout() {
  await api('/api/auth/logout', { method: 'POST' })
  sessionChannel?.postMessage('logout')
}
