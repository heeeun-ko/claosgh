import { useQuery } from '@tanstack/react-query'
import { Link, useLocation, useParams, useSearchParams } from 'react-router'
import { ApiError } from '../../shared/api/client'
import { RequestError } from '../../shared/components/RequestError'
import { isDate, today } from '../../shared/date'
import { settingsQuery } from '../settings/api'
import { ExpenseForm } from './ExpenseForm'
import { expenseQuery } from './api'
import './expense.css'

export function ExpensePage() {
  const { id } = useParams()
  const [params] = useSearchParams()
  const location = useLocation()
  const date = params.get('date')
  const editing = id !== undefined
  const validId = editing && /^[1-9]\d*$/.test(id) && Number.isSafeInteger(Number(id))
  const detail = useQuery(expenseQuery(validId ? Number(id) : undefined))
  const categories = useQuery(settingsQuery('categories', editing))
  const methods = useQuery(settingsQuery('payment-methods', editing))
  const people = useQuery(settingsQuery('persons', editing))
  const failed = detail.isError ? detail : [categories, methods, people].find((query) => query.isError && !query.data)
  const expense = detail.data
  const missing = editing && (!validId || (detail.error instanceof ApiError && detail.error.status === 404))

  return (
    <section className="expense-page flex-1 px-5 pt-3 pb-10">
      <title>{`${editing ? '지출 수정' : '지출 입력'} | CLAOSGH`}</title>
      {missing ? (
        <div className="expense-empty">
          <p role="alert">{detail.error?.message ?? '지출을 찾을 수 없어요.'}</p>
          <Link to="/calendar" replace>캘린더로 돌아가기</Link>
        </div>
      ) : failed ? (
        <RequestError error={failed.error} retry={() => failed.refetch()} />
      ) : !categories.data || !methods.data || !people.data || (editing && (!expense || !detail.isFetchedAfterMount)) ? (
        <p role="status" className="expense-empty">지출 정보를 불러오고 있어요.</p>
      ) : (
        <ExpenseForm
          key={location.key}
          date={isDate(date) ? date : today()}
          expense={expense}
          categories={categories.data.filter((item) => item.active || item.id === expense?.category.id)}
          methods={methods.data.filter((item) => item.active || item.id === expense?.paymentMethod?.id)}
          persons={people.data.filter((item) => item.active || expense?.persons.some(({ id }) => id === item.id))}
        />
      )}
    </section>
  )
}
