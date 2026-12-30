import { useQuery } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation } from 'react-router'
import { ApiError, refreshCsrf } from '../../shared/api/client'
import { LedgerIllustration } from '../../shared/components/LedgerIllustration'
import { RequestError } from '../../shared/components/RequestError'
import { login } from './api'
import './login.css'
import { AuthField } from './AuthField'
import type { Credentials, LoginPhase } from './types'

export function LoginPage() {
  const { state } = useLocation()
  const [phase, setPhase] = useState<LoginPhase>('idle')
  const [error, setError] = useState<unknown>(null)
  const authenticated = phase === 'authenticated'

  // 로그아웃 후 화면 진입 시와 로그인 성공 직후에 각각 발급한다.
  // 발급 실패 시 로그인 요청 없이 CSRF만 재시도하고, 토큰 자체는 캐시하지 않는다.
  const csrf = useQuery({
    queryKey: ['auth', 'csrf-ready', authenticated],
    queryFn: async ({ signal }) => {
      await refreshCsrf(signal)
      return true
    },
    retry: false,
    networkMode: 'always',
    refetchOnWindowFocus: false,
    gcTime: 0,
  })

  if (authenticated && csrf.isSuccess) return <Navigate to="/calendar" replace />

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (phase !== 'idle' || !csrf.isSuccess) return

    const form = event.currentTarget
    const data = new FormData(form)
    setPhase('submitting')
    setError(null)
    try {
      await login({
        email: String(data.get('email')).trim(),
        password: String(data.get('password')),
      })
      form.reset()
      setPhase('authenticated')
    } catch (failure) {
      setError(failure)
      setPhase('idle')
    }
  }

  function errorFor(name: keyof Credentials) {
    if (error instanceof ApiError) return error.errors.find(({ field }) => field === name)?.message
  }

  const shouldRetry = error != null && (!(error instanceof ApiError) || error.status >= 500)
  const pending = phase !== 'idle'

  return (
    <main className="login-page grid min-h-dvh place-items-center">
      <title>로그인 | CLAOSGH</title>
      <div className="login-panel w-full">
        <div className="login-heading flex flex-col items-center">
          <Link to="/" aria-label="메인으로 돌아가기"><LedgerIllustration picture="calendar" /></Link>
          <h1 className="mt-3 text-3xl font-extrabold tracking-tight">
            CLAOSGH<span className="sr-only"> 로그인</span>
          </h1>
        </div>
        {state?.signedUp && (
          <p className="signup-success" role="status">회원가입이 완료됐어요. 로그인해 주세요.</p>
        )}
        <form onSubmit={handleSubmit} onInput={() => setError(null)} noValidate>
          <fieldset className="grid gap-5" disabled={pending}>
            <AuthField name="email" label="이메일" icon="email" type="email" autoComplete="username"
              placeholder="이메일을 입력해 주세요" error={errorFor('email')} />
            <AuthField name="password" label="비밀번호" icon="lock" type="password" autoComplete="current-password"
              placeholder="비밀번호를 입력해 주세요" error={errorFor('password')} />
          </fieldset>
          {error != null && <RequestError error={error} />}
          {csrf.isError ? (
            <RequestError error={csrf.error} retry={() => csrf.refetch()} />
          ) : (
            <button className="login-button w-full" type="submit" disabled={pending || !csrf.isSuccess}>
              {pending ? '로그인 중' : csrf.isPending ? '불러오는 중' : shouldRetry ? '다시 시도' : '로그인'}
            </button>
          )}
        </form>
        <p className="auth-link">처음이신가요? <Link to="/signup">회원가입</Link></p>
      </div>
    </main>
  )
}
