import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { Icon } from '../../shared/components/Icon'
import { RequestError } from '../../shared/components/RequestError'
import { formatWon } from '../../shared/money'
import { DeleteExpenseDialog } from '../expense/ExpenseDialogs'
import type { Expense } from '../expense/types'
import { dayExpensesQuery } from './api'
import { formatDay } from './month'
import type { DayDetailProps } from './types'

function description({ category, paymentMethod, installmentMonths, persons }: Expense) {
  return [
    category.name,
    paymentMethod?.name,
    installmentMonths > 1 && `${installmentMonths}개월 할부`,
    persons.length > 0 && `${persons.map(({ name }) => name).join(', ')} 함께`,
  ].filter(Boolean).join(' · ')
}

export function DayDetail({ date, calendar }: DayDetailProps) {
  const [deleting, setDeleting] = useState<Expense | null>(null)
  const expenses = useQuery(dayExpensesQuery(date))
  const items = expenses.data ?? []
  const total = items.reduce((sum, { myAmount }) => sum + myAmount, 0)
  const birthday = calendar?.birthday === date
  const schedules = [
    ...(calendar?.cardPayments ?? []).map((item) => ({ ...item, label: '카드 결제', icon: 'card' as const })),
    ...(calendar?.annualFees ?? []).map((item) => ({ ...item, label: '연회비', icon: 'receipt' as const })),
  ].filter(({ dueDate }) => dueDate === date)

  return (
    <section className="calendar-detail" aria-labelledby="day-title">
      <h2 id="day-title" className="text-lg font-bold">{formatDay(date)}</h2>
      {birthday && <p className="calendar-birthday"><Icon name="cake" />생일이에요</p>}

      <div className="calendar-group flex items-center justify-between gap-2">
        <h3>지출 {expenses.data && <span>{items.length}</span>}</h3>
        {items.length > 0 && <strong>{formatWon(total)}</strong>}
      </div>
      {expenses.isPending && <p role="status" className="calendar-empty">지출을 불러오고 있어요.</p>}
      {expenses.isError && <RequestError error={expenses.error} retry={() => expenses.refetch()} />}
      {expenses.data && (items.length > 0 ? (
        <ul className="calendar-list">
          {items.map((expense) => (
            <li key={expense.id}>
              <Link
                to={`/expenses/${expense.id}/edit`}
                aria-label={`${expense.title} ${formatWon(expense.myAmount)} 수정`}
              >
                <span className="calendar-dot" style={{ backgroundColor: expense.category.color }} />
                <span className="min-w-0 flex-1">
                  <strong>{expense.title}</strong>
                  <span className="calendar-hint">{description(expense)}</span>
                </span>
                <strong>{formatWon(expense.myAmount)}</strong>
                <Icon name="edit" />
              </Link>
              <button
                type="button"
                className="calendar-delete"
                aria-label={`${expense.title} ${formatWon(expense.myAmount)} 삭제`}
                onClick={() => setDeleting(expense)}
              >
                <Icon name="trash" />
              </button>
            </li>
          ))}
        </ul>
      ) : (
        <p className="calendar-empty">이날은 지출이 없어요.</p>
      ))}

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
        <DeleteExpenseDialog
          expense={deleting}
          onClose={() => setDeleting(null)}
          onDeleted={() => setDeleting(null)}
        />
      )}
    </section>
  )
}
