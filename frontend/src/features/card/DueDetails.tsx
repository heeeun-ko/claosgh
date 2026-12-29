import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { Icon } from '../../shared/components/Icon'
import { RequestError } from '../../shared/components/RequestError'
import { formatDate } from '../../shared/date'
import { formatWon } from '../../shared/money'
import { cardPaymentsQuery } from './api'
import type { DueDetailsProps } from './types'

export function DueDetails({ cardId, month, due }: DueDetailsProps) {
  const [open, setOpen] = useState(false)
  const list = useQuery(cardPaymentsQuery(month, cardId, open))
  return (
    <details className="card-due" onToggle={(event) => setOpen(event.currentTarget.open)}>
      <summary>
        <span className="min-w-0 flex-1">
          {Number(month.slice(5))}월 결제
          <span className="card-hint">{formatDate(due.dueDate)}</span>
        </span>
        <strong>{formatWon(due.amount)}</strong>
        <Icon name="down" />
      </summary>
      {list.isPending && <p role="status" className="card-hint pb-3">결제 내역을 불러오고 있어요.</p>}
      {list.isError && <RequestError error={list.error} retry={() => list.refetch()} />}
      {list.data && (
        <ul>
          {list.data.payments.map((payment) => (
            <li key={payment.id}>
              <Link
                to={`/expenses/${payment.expenseId}/edit`}
                aria-label={`${payment.title} ${payment.installmentNo}회차 ${formatWon(payment.amount)} 수정`}
              >
                <span className="min-w-0 flex-1">
                  {payment.title}
                  <span className="card-hint">
                    {payment.installmentMonths > 1
                      ? `${payment.installmentNo}/${payment.installmentMonths}회차` : '일시불'}
                    {payment.dueDate !== due.dueDate && ` · ${formatDate(payment.dueDate)} 결제`}
                  </span>
                </span>
                <strong>{formatWon(payment.amount)}</strong>
                <Icon name="edit" />
              </Link>
            </li>
          ))}
        </ul>
      )}
    </details>
  )
}
