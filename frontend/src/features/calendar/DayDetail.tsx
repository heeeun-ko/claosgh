import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { Icon } from '../../shared/components/Icon'
import { RequestError } from '../../shared/components/RequestError'
import { formatWon } from '../../shared/money'
import { DeleteEntryDialog } from '../entry/EntryDialogs'
import type { Entry } from '../entry/types'
import { dayEntriesQuery } from './api'
import { formatDay } from './month'
import type { DayDetailProps } from './types'

function description(entry: Entry) {
  const parts = [entry.category.name, entry.paymentMethod?.name]
  if ('usedDate' in entry) {
    if (entry.installmentMonths > 1) parts.push(`${entry.installmentMonths}개월 할부`)
    if (entry.persons.length > 0) parts.push(`${entry.persons.map(({ name }) => name).join(', ')} 함께`)
  }
  return parts.filter(Boolean).join(' · ')
}

function amountOf(entry: Entry) {
  return 'myAmount' in entry ? entry.myAmount : entry.amount
}

function DayEntries({ items, onDelete }: { items: Entry[]; onDelete: (item: Entry) => void }) {
  if (!items.length) return null
  const income = 'receivedDate' in items[0]
  const label = income ? '수입' : '지출'
  const total = items.reduce((sum, entry) => sum + amountOf(entry), 0)
  const color = income ? 'calendar-income' : undefined

  return (
    <>
      <div className="calendar-group flex items-center justify-between gap-2">
        <h3>{label} <span>{items.length}</span></h3>
        <strong className={color}>{formatWon(total)}</strong>
      </div>
      <ul className="calendar-list">
        {items.map((entry) => {
          const amount = formatWon(amountOf(entry))
          const name = `${label} ${entry.title} ${amount}`
          return (
            <li key={entry.id}>
              <Link
                to={`/${income ? 'incomes' : 'expenses'}/${entry.id}/edit`}
                aria-label={`${name} 수정`}
              >
                <span className="calendar-dot" style={{ backgroundColor: entry.category.color }} />
                <span className="min-w-0 flex-1">
                  <strong>{entry.title}</strong>
                  <span className="calendar-hint">{description(entry)}</span>
                </span>
                <strong className={color}>{income && '+'}{amount}</strong>
                <Icon name="edit" />
              </Link>
              <button
                type="button"
                className="calendar-delete"
                aria-label={`${name} 삭제`}
                onClick={() => onDelete(entry)}
              >
                <Icon name="trash" />
              </button>
            </li>
          )
        })}
      </ul>
    </>
  )
}

export function DayDetail({ date, calendar }: DayDetailProps) {
  const [deleting, setDeleting] = useState<Entry | null>(null)
  const expenses = useQuery(dayEntriesQuery('expenses', date))
  const incomes = useQuery(dayEntriesQuery('incomes', date))
  const birthday = calendar?.birthday === date
  const schedules = [
    ...(calendar?.cardPayments ?? []).map((item) => ({ ...item, label: '카드 결제', icon: 'card' as const })),
    ...(calendar?.annualFees ?? []).map((item) => ({ ...item, label: '연회비', icon: 'receipt' as const })),
  ].filter(({ dueDate }) => dueDate === date)

  return (
    <section className="calendar-detail" aria-labelledby="day-title">
      <h2 id="day-title" className="text-lg font-bold">{formatDay(date)}</h2>
      {birthday && <p className="calendar-birthday"><Icon name="cake" />생일이에요</p>}

      {expenses.isPending && <p role="status" className="calendar-empty">지출을 불러오고 있어요.</p>}
      {expenses.isError && <RequestError error={expenses.error} retry={() => expenses.refetch()} />}
      {expenses.data && <DayEntries items={expenses.data} onDelete={setDeleting} />}
      {incomes.isPending && <p role="status" className="calendar-empty">수입을 불러오고 있어요.</p>}
      {incomes.isError && <RequestError error={incomes.error} retry={() => incomes.refetch()} />}
      {incomes.data && <DayEntries items={incomes.data} onDelete={setDeleting} />}
      {expenses.data?.length === 0 && incomes.data?.length === 0 && (
        <p className="calendar-empty">이날은 지출과 수입이 없어요.</p>
      )}

      {schedules.length > 0 && (
        <>
          <div className="calendar-group">
            <h3>결제 일정 <span>{schedules.length}</span></h3>
            <p className="calendar-hint">지출 합계에는 포함되지 않아요.</p>
          </div>
          <ul className="calendar-list">
            {schedules.map(({ paymentMethodId, name, amount, label, icon }) => (
              <li key={`${icon}-${paymentMethodId}`}>
                <span className="calendar-icon"><Icon name={icon} /></span>
                <span className="min-w-0 flex-1">
                  <strong>{name}</strong>
                  <span className="calendar-hint">{label}</span>
                </span>
                <strong>{formatWon(amount)}</strong>
              </li>
            ))}
          </ul>
        </>
      )}
      {deleting && (
        <DeleteEntryDialog
          entry={deleting}
          onClose={() => setDeleting(null)}
          onDeleted={() => setDeleting(null)}
        />
      )}
    </section>
  )
}
