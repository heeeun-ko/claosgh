import { groupDigits } from '../../shared/money'
import type { AmountProps } from './types'

export function AmountInput({ value, onChange, label, focus }: AmountProps) {
  return (
    <label className="expense-amount">
      <span>{label}</span>
      <input
        type="text"
        aria-label={label}
        autoFocus={focus}
        inputMode="numeric"
        autoComplete="off"
        placeholder="0"
        value={groupDigits(value)}
        onChange={({ currentTarget }) => {
          const digits = currentTarget.value.replaceAll(',', '')
          if (!/^\d*$/.test(digits)) return
          const end = currentTarget.selectionStart ?? currentTarget.value.length
          const right = currentTarget.value.slice(end).replaceAll(',', '').length
          onChange(digits)
          // 천 단위 쉼표가 붙거나 빠져도 편집하던 자리에 커서를 둔다.
          if (right) {
            requestAnimationFrame(() => {
              const caret = currentTarget.value.length - groupDigits('0'.repeat(right)).length
              currentTarget.setSelectionRange(caret, caret)
            })
          }
        }}
      />
      <strong>원</strong>
    </label>
  )
}
