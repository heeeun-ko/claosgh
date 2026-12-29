import { Link } from 'react-router'
import { Icon } from '../../shared/components/Icon'
import { formatDate } from '../../shared/date'
import { formatWon } from '../../shared/money'
import { percent } from './summary'
import type { BreakdownProps, Group } from './types'

function GroupIcon({ group }: { group: Group }) {
  if (group.color) return <span className="stat-dot" style={{ backgroundColor: group.color }} />
  const icon = !group.type ? 'minus' : group.type === 'CASH' ? 'cash'
    : group.type === 'TRANSFER' ? 'transfer' : 'card'
  return <span className="stat-icon"><Icon name={icon} /></span>
}

export function Breakdown({ title, groups, total }: BreakdownProps) {
  return (
    <section className="stat-section">
      <h2 className="text-lg font-bold">{title}</h2>
      <ul className="stat-list">
        {groups.map((group) => (
          <li key={group.id}>
            <details>
              <summary>
                <GroupIcon group={group} />
                <span className="min-w-0 flex-1">
                  <span className="flex items-baseline justify-between gap-2">
                    <span className="min-w-0 font-semibold">{group.name}</span>
                    <strong className="stat-amount">{formatWon(group.total)}</strong>
                  </span>
                  <span className="stat-track">
                    <span style={{ width: `${group.total / total * 100}%` }} />
                  </span>
                  <span className="stat-hint flex justify-between gap-2">
                    <span>{group.expenses.length}건</span>
                    <span>{percent(group.total, total)}</span>
                  </span>
                </span>
                <Icon name="down" />
              </summary>
              <ul className="stat-expenses">
                {group.expenses.map((expense) => (
                  <li key={expense.id}>
                    <Link
                      to={`/expenses/${expense.id}/edit`}
                      aria-label={`${expense.title} ${formatWon(expense.myAmount)} 수정`}
                    >
                      <span className="min-w-0 flex-1">
                        {expense.title}
                        <span className="stat-hint">{formatDate(expense.usedDate)}</span>
                      </span>
                      <strong className="stat-amount">{formatWon(expense.myAmount)}</strong>
                      <Icon name="edit" />
                    </Link>
                  </li>
                ))}
              </ul>
            </details>
          </li>
        ))}
      </ul>
    </section>
  )
}
