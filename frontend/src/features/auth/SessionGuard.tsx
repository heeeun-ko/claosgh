import { useQuery } from '@tanstack/react-query'
import { useEffect } from 'react'
import { Navigate, Outlet, useLocation } from 'react-router'
import { ApiError, onUnauthorized } from '../../shared/api/client'
import { RequestError } from '../../shared/components/RequestError'
import { getSession, onOtherTabLogout } from './api'
import { useEndSession } from './useEndSession'

export function SessionGuard({ guestOnly = false }: { guestOnly?: boolean }) {
  const { pathname, search } = useLocation()
  const endSession = useEndSession()
  useEffect(() => {
    if (!guestOnly) return onUnauthorized(endSession)
  }, [guestOnly, endSession])
  useEffect(() => {
    if (!guestOnly) return onOtherTabLogout(endSession)
  }, [guestOnly, endSession])

  const session = useQuery({
    queryKey: ['auth', 'me', guestOnly],
    queryFn: ({ signal }) => getSession(signal),
    retry: false,
    networkMode: 'always',
    refetchOnWindowFocus: !guestOnly,
    gcTime: 0,
  })

  if (session.isSuccess) {
    if (!guestOnly) return <Outlet />
    // 기존 /?date=... 북마크의 선택 날짜도 유지한다.
    return <Navigate to={{ pathname: '/calendar', search: pathname === '/' ? search : '' }} replace />
  }
  if (session.error instanceof ApiError && session.error.status === 401) {
    return guestOnly ? <Outlet /> : <Navigate to="/login" replace />
  }
  if (guestOnly && pathname === '/' && session.isError) return <Outlet />

  return (
    <main className="app-shell mx-auto grid min-h-dvh place-items-center px-6 text-center">
      <title>로그인 확인 | CLAOSGH</title>
      {session.isError ? (
        <RequestError error={session.error} retry={() => session.refetch()} />
      ) : (
        <p role="status">로그인 상태를 확인하고 있어요.</p>
      )}
    </main>
  )
}
