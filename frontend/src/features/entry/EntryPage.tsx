import { useQuery } from '@tanstack/react-query'
import { Link, useParams, useSearchParams } from 'react-router'
import { ApiError } from '../../shared/api/client'
import { RequestError } from '../../shared/components/RequestError'
import { isDate, today } from '../../shared/date'
import type { CategoryType } from '../settings/types'
import { EntryForm } from './EntryForm'
import { entryQuery } from './api'
import './entry.css'

export function EntryPage({ type = 'EXPENSE' }: { type?: CategoryType }) {
  const { id } = useParams()
  const [params] = useSearchParams()
  const date = params.get('date')
  const editing = id !== undefined
  const label = type === 'INCOME' ? '수입' : '지출'
  const validId = editing && /^[1-9]\d*$/.test(id) && Number.isSafeInteger(Number(id))
  const detail = useQuery(entryQuery(type, validId ? Number(id) : undefined))
  const missing = editing && (!validId || (detail.error instanceof ApiError && detail.error.status === 404))

  return (
    <section className="expense-page flex-1 px-5 pt-3 pb-10">
      <title>{`${label} ${editing ? '수정' : '입력'} | CLAOSGH`}</title>
      {missing ? (
        <div className="expense-empty">
          <p role="alert">{detail.error?.message ?? `${label}을 찾을 수 없어요.`}</p>
          <Link to="/calendar" replace>캘린더로 돌아가기</Link>
        </div>
      ) : detail.isError ? (
        <RequestError error={detail.error} retry={() => detail.refetch()} />
      ) : editing && (!detail.data || !detail.isFetchedAfterMount) ? (
        <p role="status" className="expense-empty">{label} 정보를 불러오고 있어요.</p>
      ) : (
        <EntryForm
          key={editing ? `${type}-${id}` : date}
          type={type}
          date={isDate(date) ? date : today()}
          entry={detail.data}
        />
      )}
    </section>
  )
}
