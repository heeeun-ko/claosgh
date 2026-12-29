import { useState } from 'react'
import type { CategoryFieldsProps, FieldProps, NumberFieldProps } from './types'

export function Field({ name, label, errors, children }: FieldProps) {
  const messages = errors.filter((error) => error.field === name).map((error) => error.message)
  return (
    <div className="settings-field" data-invalid={messages.length > 0 || undefined}>
      <label htmlFor={name}>{label}</label>
      {children}
      {messages.length > 0 && (
        <p id={`${name}-error`} className="setting-error" role="alert">{messages.join(' ')}</p>
      )}
    </div>
  )
}

export function NumberField({ name, value, unit, placeholder, ...field }: NumberFieldProps) {
  const [amount, setAmount] = useState(String(value ?? ''))
  const isMoney = unit === '원'
  return (
    <Field {...field} name={name}>
      <div className="setting-input flex items-center gap-1">
        {isMoney && <input type="hidden" name={name} value={amount} />}
        <input
          id={name}
          name={isMoney ? undefined : name}
          inputMode="numeric"
          placeholder={placeholder}
          aria-describedby={`${name}-error`}
          {...(isMoney ? {
            value: amount.replace(/\B(?=(\d{3})+(?!\d))/g, ','),
            onChange: (event) => setAmount(event.target.value.replaceAll(',', '')),
          } : { defaultValue: value ?? '' })}
        />
        {unit && <span>{unit}</span>}
      </div>
    </Field>
  )
}

export function CategoryFields({ item, errors }: CategoryFieldsProps) {
  const [color, setColor] = useState(item?.color ?? '#0D9488')
  return (
    <Field label="색상" name="color" errors={errors}>
      <div className="setting-input flex items-center gap-3">
        <input
          aria-label="색상 선택"
          type="color"
          value={/^#[\da-f]{6}$/i.test(color) ? color : '#0D9488'}
          onChange={(event) => setColor(event.target.value.toUpperCase())}
        />
        <input
          id="color"
          name="color"
          maxLength={7}
          value={color}
          onChange={(event) => setColor(event.target.value)}
          spellCheck={false}
          aria-describedby="color-error"
        />
      </div>
    </Field>
  )
}
