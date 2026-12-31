import type { ApiPath, FieldError, ProblemDetail, RequestOptions } from './types'

export const connectionError = '서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.'

export class ApiError extends Error {
  readonly status: number
  readonly code?: string
  readonly errors: FieldError[]

  constructor(status: number, problem: ProblemDetail) {
    super(problem.detail || connectionError)
    this.status = status
    this.code = problem.code
    this.errors = problem.errors ?? []
  }
}

const sessionEvents = new EventTarget()

export function onUnauthorized(handler: () => void) {
  sessionEvents.addEventListener('unauthorized', handler)
  return () => sessionEvents.removeEventListener('unauthorized', handler)
}

function readCsrfCookie() {
  const prefix = 'XSRF-TOKEN='
  const cookie = document.cookie.split('; ').find((item) => item.startsWith(prefix))
  return cookie && decodeURIComponent(cookie.slice(prefix.length))
}

export async function refreshCsrf(signal?: AbortSignal) {
  await api('/api/auth/csrf', { signal })
  const token = readCsrfCookie()
  if (!token) {
    throw new ApiError(0, { detail: '보안 쿠키를 확인할 수 없습니다. 쿠키 허용 여부를 확인해 주세요.' })
  }
  return token
}

export async function api<T = void>(
  path: ApiPath,
  { method = 'GET', body, signal }: RequestOptions = {},
): Promise<T> {
  const headers = new Headers({ 'Accept-Language': 'ko' })
  if (body !== undefined) headers.set('Content-Type', 'application/json')
  if (method !== 'GET') {
    const token = readCsrfCookie() || await refreshCsrf(signal)
    headers.set('X-XSRF-TOKEN', token)
  }

  const response = await fetch(path, {
    method,
    headers,
    credentials: 'same-origin',
    cache: 'no-store',
    body: JSON.stringify(body),
    signal,
  })

  if (!response.ok) {
    const problem: ProblemDetail | null = await response.json().catch(() => null)
    if (response.status === 401 && path !== '/api/auth/login' && !signal?.aborted) {
      sessionEvents.dispatchEvent(new Event('unauthorized'))
    }
    throw new ApiError(response.status, problem ?? {})
  }

  if (response.status === 204) return undefined as T
  return response.json()
}
