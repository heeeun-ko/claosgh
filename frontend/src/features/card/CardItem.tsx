import { Icon } from '../../shared/components/Icon'
import { formatDate } from '../../shared/date'
import { formatWon } from '../../shared/money'
import { shiftMonth } from '../calendar/month'
import { paymentTypeLabel } from '../settings/labels'
import { DueDetails } from './DueDetails'
import type { CardItemProps, CardPerformance } from './types'

function Performance({ performance }: { performance: CardPerformance }) {
  const { used, target, remaining, achieved, rate, benefit } = performance
  return (
    <div className="card-performance">
      <p className="flex items-baseline justify-between gap-2">
        <span>실적</span>
        <span className="text-right">
          <strong>{formatWon(used)}</strong>
          {target !== null && <span className="card-hint-inline"> / {formatWon(target)}</span>}
        </span>
      </p>
      {target === null ? (
        <p className="card-hint">실적 목표가 없는 카드예요.</p>
      ) : (
        <>
          <div
            className="card-progress"
            role="progressbar"
            aria-label="실적 달성률"
            aria-valuenow={rate ?? 0}
          >
            <span style={{ width: `${rate ?? 0}%` }} />
          </div>
          <p className="card-progress-text flex justify-between gap-2" data-achieved={achieved || undefined}>
            <span>{rate}%</span>
            <span>{achieved ? '실적을 채웠어요' : `${formatWon(remaining ?? 0)} 남았어요`}</span>
          </p>
        </>
      )}
      {benefit && <p className="card-benefit">{benefit}</p>}
    </div>
  )
}

export function CardItem({ card, month, fee }: CardItemProps) {
  const { paymentMethodId: cardId, name, type, performance, dueThisMonth, dueNextMonth, annualFee } = card
  return (
    <li className="card-item">
      <h2 className="flex items-center gap-3">
        <span className="card-icon"><Icon name="card" /></span>
        <span className="min-w-0 flex-1">
          {name}
          <span className="card-hint">{paymentTypeLabel(type)}</span>
        </span>
      </h2>
      <Performance performance={performance} />
      {dueThisMonth && <DueDetails cardId={cardId} month={month} due={dueThisMonth} />}
      {dueNextMonth && <DueDetails cardId={cardId} month={shiftMonth(month, 1)} due={dueNextMonth} />}
      {fee && (
        <p className="card-fee">
          <span className="min-w-0 flex-1">
            연회비
            <span className="card-hint">
              {formatDate(fee.dueDate)}
              {annualFee?.nextDate === fee.dueDate
                && ` · ${annualFee.daysLeft === 0 ? '오늘' : `${annualFee.daysLeft}일 남음`}`}
            </span>
          </span>
          <strong>{formatWon(fee.amount)}</strong>
        </p>
      )}
    </li>
  )
}
