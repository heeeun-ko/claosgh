import type { CategoryType } from '../../features/settings/types'

type Props = {
  label: string
  value: CategoryType
  onChange: (value: CategoryType) => void
  disabled?: boolean
}

export function EntryTypeSwitch({ label, value, onChange, disabled }: Props) {
  return (
    <div className="entry-type" role="group" aria-label={label}>
      {(['EXPENSE', 'INCOME'] as const).map((type) => (
        <button
          key={type}
          type="button"
          aria-pressed={value === type}
          disabled={disabled}
          onClick={() => { if (value !== type) onChange(type) }}
        >
          {type === 'EXPENSE' ? '지출' : '수입'}
        </button>
      ))}
    </div>
  )
}
