import { useQuery } from '@tanstack/react-query'
import { useEffect } from 'react'
import { Outlet } from 'react-router'
import { onUnauthorized } from '../../shared/api/client'
import { RequestError } from '../../shared/components/RequestError'
import { getSession, onOtherTabLogout } from './api'
import { useEndSession } from './useEndSession'

export function SessionGuard() {
  const endSession = useEndSession()
  useEffect(() => onUnauthorized(endSession), [endSession])
  useEffect(() => onOtherTabLogout(endSession), [endSession])

  const session = useQuery({
    queryKey: ['auth', 'me'],
    queryFn: ({ signal }) => getSession(signal),
    retry: false,
    networkMode: 'always',
  })

  if (session.isSuccess) return <Outlet />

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
