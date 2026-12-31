import { useQuery } from '@tanstack/react-query'
import { useEffect } from 'react'
import { useSearchParams } from 'react-router'
import { Icon } from '../../shared/components/Icon'
import { RequestError } from '../../shared/components/RequestError'
import { isDate, today } from '../../shared/date'
import { formatWon } from '../../shared/money'
import { DayDetail } from './DayDetail'
import { MonthGrid } from './MonthGrid'
import { calendarQuery } from './api'
import { formatMonth, monthOf, shiftMonth } from './month'
import './calendar.css'

export function CalendarPage() {
  const [params, setParams] = useSearchParams()
  const date = params.get('date')
  const selected = isDate(date) ? date : today()
  const month = monthOf(selected)
  const calendar = useQuery(calendarQuery(month))

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [])

  function select(next: string) {
    setParams({ date: next }, { replace: true })
  }

  function moveMonth(offset: number) {
    const next = shiftMonth(month, offset)
    const now = today()
    select(monthOf(now) === next ? now : `${next}-01`)
  }

  return (
    <section className="calendar-page flex-1 px-5 pt-3 pb-10">
      <title>캘린더 | CLAOSGH</title>
      <header className="flex items-center justify-between gap-2">
        <h1 className="text-2xl font-bold" aria-live="polite">{formatMonth(month)}</h1>
        <div className="calendar-move flex items-center">
          {month !== monthOf(today()) && (
            <button type="button" className="calendar-today" onClick={() => select(today())}>오늘</button>
          )}
          <button type="button" aria-label="이전 달" onClick={() => moveMonth(-1)}><Icon name="left" /></button>
          <button type="button" aria-label="다음 달" onClick={() => moveMonth(1)}><Icon name="right" /></button>
        </div>
      </header>
      <div className="calendar-total">
        <p>
          <span>이달의 지출</span>
          <strong>{calendar.data ? formatWon(calendar.data.totalSpent) : '-'}</strong>
        </p>
        <p>
          <span>이달의 수입</span>
          <strong className="calendar-income">
            {calendar.data?.totalIncome !== undefined ? formatWon(calendar.data.totalIncome) : '-'}
          </strong>
        </p>
      </div>
      {calendar.isError && <RequestError error={calendar.error} retry={() => calendar.refetch()} />}
      <MonthGrid month={month} selected={selected} calendar={calendar.data} onSelect={select} />
      <DayDetail key={selected} date={selected} calendar={calendar.data} />
    </section>
  )
}
