import { useState } from 'react'
import { Icon } from '../../shared/components/Icon'
import { formatDate } from '../../shared/date'
import { formatWon } from '../../shared/money'
import { PaymentEditor } from './ExpenseDialogs'
import type { CardPayment, PaymentListProps } from './types'

export function PaymentList({ expense, changed, disabled }: PaymentListProps) {
  const [editing, setEditing] = useState<CardPayment | null>(null)
  if (!expense.cardPayments.length) return null

  return (
    <section className="expense-payments">
      <h2 className="text-lg font-bold">카드 결제 회차</h2>
      {changed && <p className="expense-hint">지출을 먼저 저장하면 새 회차를 수정할 수 있어요.</p>}
      <ul className="expense-list">
        {expense.cardPayments.map((payment) => (
          <li key={payment.id}>
            <button
              type="button"
              disabled={disabled || changed}
              onClick={() => setEditing(payment)}
              aria-label={`${payment.installmentNo}회차 ${formatDate(payment.dueDate)} ${formatWon(payment.amount)} 수정`}
            >
              <span className="flex-1">
                <strong>{payment.installmentNo}/{expense.installmentMonths}회차</strong>
                <span className="expense-hint">{formatDate(payment.dueDate)}</span>
              </span>
              <strong>{formatWon(payment.amount)}</strong>
              <Icon name="edit" />
            </button>
          </li>
        ))}
      </ul>
      {editing && (
        <PaymentEditor payment={editing} expenseId={expense.id} onClose={() => setEditing(null)} />
      )}
    </section>
  )
}
