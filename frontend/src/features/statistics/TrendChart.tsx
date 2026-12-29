import { formatWon } from '../../shared/money'
import { formatMonth } from '../calendar/month'
import type { TrendChartProps } from './types'

const compact = new Intl.NumberFormat('ko-KR', { notation: 'compact' })

export function TrendChart({ months, selected, onSelect }: TrendChartProps) {
  const max = Math.max(...months.map(({ total }) => total), 1)
  return (
    <ul className="trend-chart grid grid-cols-6">
      {months.map(({ month, total }) => (
        <li key={month}>
          <button
            type="button"
            aria-label={`${formatMonth(month)} 지출 ${formatWon(total)}`}
            aria-pressed={month === selected}
            onClick={() => onSelect(month)}
          >
            <span className="trend-value">{compact.format(total)}</span>
            <span className="trend-track">
              <span className="trend-bar" style={{ height: `${total / max * 100}%` }} />
            </span>
            <span className="trend-month">{Number(month.slice(5))}월</span>
          </button>
        </li>
      ))}
    </ul>
  )
}
