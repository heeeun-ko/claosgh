export type Credentials = {
  email: string
  password: string
}

export type LoginPhase = 'idle' | 'submitting' | 'authenticated'

export type SessionUser = {
  id: number
  email: string
  name: string
  birthday: string | null
}

export type LoginFieldProps = {
  name: keyof Credentials
  label: string
  errors: string[]
}
