import { Icon } from '../../shared/components/Icon'
import { formatDate, today } from '../../shared/date'
import { formatWon } from '../../shared/money'
import { monthDates, weekdayOf, weekdays } from './month'
import type { MonthGridProps } from './types'

const compact = new Intl.NumberFormat('ko-KR', { notation: 'compact' })

// 좁은 칸에서 넘치지 않도록 100만 원부터 만 단위로 줄인다. 정확한 금액은 상세와 aria-label에 있다.
function shortAmount(amount: number) {
  return amount < 1_000_000 ? amount.toLocaleString('ko-KR') : compact.format(amount)
}

export function MonthGrid({ month, selected, calendar, onSelect }: MonthGridProps) {
  const now = today()
  const dates = monthDates(month)
  return (
    <>
      <div className="calendar-weekdays grid grid-cols-7" aria-hidden="true">
        {weekdays.map((weekday) => <span key={weekday}>{weekday}</span>)}
      </div>
      <div className="calendar-grid grid grid-cols-7" role="group" aria-label="날짜 선택">
        {dates.map((date, index) => {
          const spent = calendar?.days.find((day) => day.date === date)?.spent
          const payment = calendar?.cardPayments.some(({ dueDate }) => dueDate === date)
          const fee = calendar?.annualFees.some(({ dueDate }) => dueDate === date)
          const birthday = calendar?.birthday === date
          const label = [
            formatDate(date),
            spent !== undefined && `지출 ${formatWon(spent)}`,
            payment && '카드 결제',
            fee && '연회비',
            birthday && '생일',
          ].filter(Boolean).join(', ')
          return (
            <button
              key={date}
              type="button"
              className="calendar-day"
              style={index === 0 ? { gridColumnStart: weekdayOf(date) + 1 } : undefined}
              aria-label={label}
              aria-pressed={date === selected}
              aria-current={date === now ? 'date' : undefined}
              onClick={() => onSelect(date)}
            >
              <span className="calendar-number">{index + 1}</span>
              <span className="calendar-spent">{spent !== undefined && shortAmount(spent)}</span>
              <span className="calendar-marks">
                {payment && <Icon name="card" />}
                {fee && <Icon name="receipt" />}
                {birthday && <Icon name="cake" />}
              </span>
            </button>
          )
        })}
      </div>
      <ul className="calendar-legend flex flex-wrap justify-end">
        <li><Icon name="card" />카드 결제</li>
        <li><Icon name="receipt" />연회비</li>
        <li><Icon name="cake" />생일</li>
      </ul>
    </>
  )
}
