import { Icon } from '../../shared/components/Icon'
import type { LoginFieldProps } from './types'

export function LoginField({ name, label, errors }: LoginFieldProps) {
  const isEmail = name === 'email'
  return (
    <div>
      <label htmlFor={name} className="mb-2 block text-sm font-semibold">{label}</label>
      <div className="login-input flex items-center gap-3">
        <Icon name={isEmail ? 'email' : 'lock'} />
        <input
          id={name}
          name={name}
          type={name}
          autoComplete={isEmail ? 'username' : 'current-password'}
          autoCapitalize="none"
          spellCheck={false}
          required
          placeholder={isEmail ? '이메일을 입력해 주세요' : '비밀번호를 입력해 주세요'}
          aria-invalid={errors.length > 0}
          aria-describedby={errors.length ? `${name}-errors` : undefined}
        />
      </div>
      {errors.length > 0 && (
        <p id={`${name}-errors`} className="field-error mt-1.5 text-sm">{errors.join(' ')}</p>
      )}
    </div>
  )
}
