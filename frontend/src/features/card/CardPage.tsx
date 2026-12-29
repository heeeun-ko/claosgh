import { useQuery } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router'
import { Icon } from '../../shared/components/Icon'
import { RequestError } from '../../shared/components/RequestError'
import { isDate, today } from '../../shared/date'
import { formatWon } from '../../shared/money'
import { calendarQuery } from '../calendar/api'
import { formatMonth, monthOf, shiftMonth } from '../calendar/month'
import { CardItem } from './CardItem'
import { cardsQuery } from './api'
import '../calendar/calendar.css'
import './card.css'

export function CardPage() {
  const [params, setParams] = useSearchParams()
  const param = params.get('month')
  const month = param && isDate(`${param}-01`) ? param : monthOf(today())
  const next = shiftMonth(month, 1)
  const summary = useQuery(cardsQuery(month))
  // 카드 요약의 연회비는 오늘 기준 다음 청구일이라, 조회 월에 나가는 연회비는 캘린더에서 가져온다.
  const calendar = useQuery(calendarQuery(month))

  function select(value: string) {
    setParams({ month: value }, { replace: true })
  }

  return (
    <section className="card-page flex-1 px-5 pt-3 pb-10">
      <title>카드 | CLAOSGH</title>
      <header className="flex items-center justify-between gap-1">
        <h1 className="text-2xl font-bold" aria-live="polite">{formatMonth(month)}</h1>
        <div className="calendar-move flex items-center">
          <button type="button" className="calendar-today whitespace-nowrap" onClick={() => select(monthOf(today()))}>이번 달</button>
          <button type="button" aria-label="이전 달" onClick={() => select(shiftMonth(month, -1))}>
            <Icon name="left" />
          </button>
          <button type="button" aria-label="다음 달" onClick={() => select(next)}><Icon name="right" /></button>
        </div>
      </header>
      <dl className="card-total grid grid-cols-2">
        <div>
          <dt>{Number(month.slice(5))}월 카드값</dt>
          <dd>{summary.data ? formatWon(summary.data.totalDueThisMonth) : '-'}</dd>
        </div>
        <div>
          <dt>{Number(next.slice(5))}월 카드값</dt>
          <dd>{summary.data ? formatWon(summary.data.totalDueNextMonth) : '-'}</dd>
        </div>
      </dl>
      {summary.isPending && <p role="status" className="card-empty">카드 정보를 불러오고 있어요.</p>}
      {summary.isError && <RequestError error={summary.error} retry={() => summary.refetch()} />}
      {summary.data && calendar.isError && (
        <RequestError error={calendar.error} retry={() => calendar.refetch()} />
      )}
      {summary.data && (summary.data.cards.length > 0 ? (
        <ul className="grid gap-3">
          {summary.data.cards.map((card) => (
            <CardItem
              key={`${month}-${card.paymentMethodId}`}
              card={card}
              month={month}
              fee={calendar.data?.annualFees.find(({ paymentMethodId }) => paymentMethodId === card.paymentMethodId)}
            />
          ))}
        </ul>
      ) : (
        <Link className="card-empty" to="/settings">
          사용 중인 카드가 없어요. 설정에서 추가해 주세요.
        </Link>
      ))}
    </section>
  )
}
