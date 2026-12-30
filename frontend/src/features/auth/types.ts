import type { IconProps } from '../../shared/components/types'

export type Credentials = {
  email: string
  password: string
}

export type Signup = Credentials & {
  name: string
  birthday: string | null
}

export type LoginPhase = 'idle' | 'submitting' | 'authenticated'

export type SessionUser = {
  id: number
  email: string
  name: string
  birthday: string | null
}

export type AuthFieldProps = {
  name: keyof Signup | 'passwordConfirm'
  label: string
  icon: IconProps['name']
  type?: 'text' | 'email' | 'password' | 'date'
  autoComplete: string
  placeholder?: string
  error?: string
}
