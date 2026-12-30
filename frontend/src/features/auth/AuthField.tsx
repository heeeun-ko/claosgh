import { Icon } from '../../shared/components/Icon'
import type { AuthFieldProps } from './types'

export function AuthField({
  name, label, icon, type = 'text', autoComplete, placeholder, error,
}: AuthFieldProps) {
  return (
    <div>
      <label htmlFor={name} className="mb-2 block text-sm font-semibold">
        {label}{name === 'birthday' && <span className="auth-optional"> (선택)</span>}
      </label>
      <div className="login-input flex items-center gap-3">
        <Icon name={icon} />
        <input
          id={name}
          name={name}
          type={type}
          autoComplete={autoComplete}
          autoCapitalize="none"
          spellCheck={false}
          required={name !== 'birthday'}
          minLength={autoComplete === 'new-password' ? 8 : undefined}
          maxLength={name === 'name' || name === 'email' ? 255 : undefined}
          placeholder={placeholder}
          aria-invalid={!!error}
          aria-describedby={error ? `${name}-errors` : undefined}
        />
      </div>
      {error && (
        <p id={`${name}-errors`} className="field-error mt-1.5 text-sm">{error}</p>
      )}
    </div>
  )
}
