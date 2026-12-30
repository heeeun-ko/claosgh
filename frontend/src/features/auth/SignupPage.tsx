import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { ApiError } from '../../shared/api/client'
import { Icon } from '../../shared/components/Icon'
import { RequestError } from '../../shared/components/RequestError'
import { signup } from './api'
import { AuthField } from './AuthField'
import type { AuthFieldProps, Signup } from './types'
import './login.css'

const fields: AuthFieldProps[] = [
  { name: 'email', label: '이메일', icon: 'email', type: 'email', autoComplete: 'username', placeholder: '이메일을 입력해 주세요' },
  { name: 'password', label: '비밀번호', icon: 'lock', type: 'password', autoComplete: 'new-password', placeholder: '8자 이상 입력해 주세요' },
  { name: 'passwordConfirm', label: '비밀번호 확인', icon: 'lock', type: 'password', autoComplete: 'new-password', placeholder: '한 번 더 입력해 주세요' },
  { name: 'name', label: '이름', icon: 'person', autoComplete: 'name', placeholder: '이름을 입력해 주세요' },
  { name: 'birthday', label: '생일', icon: 'cake', type: 'date', autoComplete: 'bday' },
]

type Errors = Partial<Record<AuthFieldProps['name'], string>>

function validate(details: Signup, confirm: string, form: HTMLFormElement) {
  const errors: Errors = {}
  if (!details.email || !form.querySelector<HTMLInputElement>('#email')?.validity.valid) {
    errors.email = '올바른 이메일을 입력해 주세요.'
  }
  if (!details.password.trim() || details.password.length < 8) errors.password = '비밀번호는 8자 이상 입력해 주세요.'
  if (!confirm || details.password !== confirm) errors.passwordConfirm = '비밀번호가 일치하지 않아요.'
  if (!details.name) errors.name = '이름을 입력해 주세요.'
  if (!form.querySelector<HTMLInputElement>('#birthday')?.validity.valid) errors.birthday = '생일을 확인해 주세요.'
  return errors
}

export function SignupPage() {
  const navigate = useNavigate()
  const form = useRef<HTMLFormElement>(null)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<unknown>(null)
  const [errors, setErrors] = useState<Errors>({})

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [])

  useEffect(() => {
    form.current?.querySelector<HTMLInputElement>('[aria-invalid="true"]')?.focus()
  }, [errors])

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (pending) return
    const data = new FormData(event.currentTarget)
    const details: Signup = {
      email: String(data.get('email')).trim(),
      password: String(data.get('password')),
      name: String(data.get('name')).trim(),
      birthday: String(data.get('birthday')) || null,
    }
    const issues = validate(details, String(data.get('passwordConfirm')), event.currentTarget)
    setErrors(issues)
    setError(null)
    if (Object.keys(issues).length) return

    setPending(true)
    try {
      await signup(details)
      form.current?.reset()
      navigate('/login', { replace: true, state: { signedUp: true } })
    } catch (failure) {
      if (failure instanceof ApiError) {
        setErrors(Object.fromEntries(failure.errors.map(({ field, message }) => [field, message])))
      }
      setError(failure)
      setPending(false)
    }
  }

  return (
    <main className="login-page grid min-h-dvh place-items-center">
      <title>회원가입 | CLAOSGH</title>
      <div className="login-panel signup-panel w-full">
        <header className="relative mb-6 flex min-h-11 items-center justify-center">
          <Link to="/" className="signup-back" aria-label="메인으로 돌아가기"><Icon name="left" /></Link>
          <h1 className="text-2xl font-bold">회원가입</h1>
        </header>
        <form ref={form} onSubmit={submit} noValidate onInput={() => {
          setError(null)
          if (Object.keys(errors).length) setErrors({})
        }}>
          <fieldset className="grid gap-4" disabled={pending}>
            {fields.map((field) => <AuthField key={field.name} {...field} error={errors[field.name]} />)}
          </fieldset>
          {error != null && <RequestError error={error} />}
          <button type="submit" className="login-button w-full" disabled={pending}>
            {pending ? '가입 중' : '회원가입'}
          </button>
        </form>
        <p className="auth-link">이미 계정이 있으신가요? <Link to="/login">로그인</Link></p>
      </div>
    </main>
  )
}
