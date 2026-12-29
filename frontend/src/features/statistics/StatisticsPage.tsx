import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router'
import { Icon } from '../../shared/components/Icon'
import { RequestError } from '../../shared/components/RequestError'
import { isDate, today } from '../../shared/date'
import { formatWon } from '../../shared/money'
import { formatMonth, monthOf, shiftMonth } from '../calendar/month'
import { Breakdown } from './Breakdown'
import { TrendChart } from './TrendChart'
import { periodExpensesQuery } from './api'
import { byCategory, byPaymentMethod, inMonth, monthTotals } from './summary'
import '../calendar/calendar.css'
import './statistics.css'

function comparison(total: number, previous: number, previousMonth: string) {
  const name = `${Number(previousMonth.slice(5))}월`
  if (total === previous) return `${name}과 같아요`
  return `${name}보다 ${formatWon(Math.abs(total - previous))} ${total > previous ? '더' : '덜'} 썼어요`
}

export function StatisticsPage() {
  const [params, setParams] = useSearchParams()
  const param = params.get('month')
  const month = param && isDate(`${param}-01`) ? param : monthOf(today())
  // 다음 달을 불러오는 동안 이전 내용을 두어 화면이 접혔다 펴지지 않게 한다. 표시 월은 받은 자료를 따른다.
  const list = useQuery({
    ...periodExpensesQuery(shiftMonth(month, -5), month),
    placeholderData: keepPreviousData,
  })
  const { month: shown, expenses: loaded } = list.data ?? { month, expenses: [] }
  const months = [-5, -4, -3, -2, -1, 0].map((offset) => shiftMonth(shown, offset))
  const totals = monthTotals(loaded, months)
  const [previous, current] = totals.slice(-2)
  const expenses = inMonth(loaded, shown)

  function select(value: string) {
    setParams({ month: value }, { replace: true })
  }

  return (
    <section className="stat-page flex-1 px-5 pt-3 pb-10">
      <title>통계 | CLAOSGH</title>
      <header className="flex items-center justify-between gap-1">
        <h1 className="text-2xl font-bold" aria-live="polite">{formatMonth(month)}</h1>
        <div className="calendar-move flex items-center">
          {month !== monthOf(today()) && (
            <button
              type="button"
              className="calendar-today whitespace-nowrap"
              onClick={() => select(monthOf(today()))}
            >
              이번 달
            </button>
          )}
          <button type="button" aria-label="이전 달" onClick={() => select(shiftMonth(month, -1))}>
            <Icon name="left" />
          </button>
          <button type="button" aria-label="다음 달" onClick={() => select(shiftMonth(month, 1))}>
            <Icon name="right" />
          </button>
        </div>
      </header>
      <div className="stat-total">
        <p>이달의 지출</p>
        <strong>{list.data ? formatWon(current.total) : '-'}</strong>
        {list.data && <p className="stat-hint">{comparison(current.total, previous.total, previous.month)}</p>}
      </div>
      {list.isPending && <p role="status" className="stat-empty">통계를 불러오고 있어요.</p>}
      {list.isError && <RequestError error={list.error} retry={() => list.refetch()} />}
      {list.data && (
        <>
          <section className="stat-section">
            <h2 className="text-lg font-bold">최근 6개월</h2>
            <TrendChart months={totals} selected={shown} onSelect={select} />
          </section>
          {expenses.length > 0 ? (
            <>
              <Breakdown
                key={`category-${shown}`}
                title="카테고리별"
                groups={byCategory(expenses)}
                total={current.total}
              />
              <Breakdown
                key={`method-${shown}`}
                title="결제수단별"
                groups={byPaymentMethod(expenses)}
                total={current.total}
              />
            </>
          ) : (
            <p className="stat-empty">이달은 지출이 없어요.</p>
          )}
        </>
      )}
    </section>
  )
}
