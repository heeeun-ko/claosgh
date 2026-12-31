import { useQuery } from '@tanstack/react-query'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { EntryTypeSwitch } from '../../shared/components/EntryTypeSwitch'
import { Icon } from '../../shared/components/Icon'
import { RequestError } from '../../shared/components/RequestError'
import { settingsQuery } from '../settings/api'
import type { CategoryType } from '../settings/types'
import { DeleteEntryDialog } from './EntryDialogs'
import { EntryFields } from './EntryFields'
import { PaymentList } from './PaymentList'
import { useSaveEntry } from './api'
import { entryDate, initialDraft, resetsPayments } from './form'
import type { EntryDraft, EntryFormProps } from './types'

function calendarPath(date: string) {
  return `/calendar?date=${date}`
}

export function EntryForm({ type, entry, date }: EntryFormProps) {
  const income = type === 'INCOME'
  const label = income ? '수입' : '지출'
  const expense = entry && 'usedDate' in entry ? entry : undefined
  const categories = useQuery(settingsQuery('categories', !!entry, type))
  const methods = useQuery(settingsQuery('payment-methods', !!entry))
  const people = useQuery({ ...settingsQuery('persons', !!entry), enabled: !income })
  const failed = (income ? [categories, methods] : [categories, methods, people])
    .find((query) => query.isError && !query.data)
  const available = categories.data?.filter((item) => item.active || item.id === entry?.category.id) ?? []
  const ready = categories.data && methods.data && (income || !!people.data)
  // 입력 도중 유형을 바꿔도 각 양식의 금액과 선택 항목을 따로 유지한다.
  const [drafts, setDrafts] = useState(() => ({
    EXPENSE: initialDraft(date, expense),
    INCOME: initialDraft(date, income ? entry : undefined),
  }))
  const draft = drafts[type]
  const [deleting, setDeleting] = useState(false)
  const form = useRef<HTMLFormElement>(null)
  const save = useSaveEntry(type, entry?.id)
  const navigate = useNavigate()
  const { search } = useLocation()
  const reset = !!expense?.cardPayments.length && resetsPayments(draft, expense)
  const disabled = save.isPending || !ready || !available.length

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [])

  useEffect(() => {
    if (save.isError) {
      form.current?.querySelector('.expense-error, .request-error')?.scrollIntoView({ block: 'center' })
    }
  }, [save.isError])

  function switchType(next: CategoryType) {
    save.reset()
    navigate({ pathname: next === 'INCOME' ? '/incomes/new' : '/expenses/new', search }, { replace: true })
  }

  function change(patch: Partial<EntryDraft>) {
    if (save.isError) save.reset()
    setDrafts((current) => ({ ...current, [type]: { ...current[type], ...patch } }))
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (disabled) return
    save.mutate(draft, {
      onSuccess: (saved) => navigate(calendarPath(entryDate(saved)), { replace: true }),
    })
  }

  return (
    <>
      <header className="expense-heading flex items-center justify-between gap-2">
        <h1 className="text-2xl font-bold">{label} {entry ? '수정' : '입력'}</h1>
        {entry ? (
          <button className="delete-expense" type="button" disabled={save.isPending} onClick={() => setDeleting(true)}>
            <Icon name="trash" /> 삭제
          </button>
        ) : (
          <EntryTypeSwitch label="입력 유형" value={type} onChange={switchType} disabled={save.isPending} />
        )}
      </header>
      {failed ? (
        <RequestError error={failed.error} retry={() => failed.refetch()} />
      ) : !ready ? (
        <p role="status" className="expense-empty">{label} 정보를 불러오고 있어요.</p>
      ) : (
        <form ref={form} onSubmit={submit} noValidate>
          <fieldset className="expense-body" disabled={save.isPending}>
            <EntryFields
              type={type}
              draft={draft}
              change={change}
              error={save.error}
              categories={available}
              methods={methods.data.filter((item) =>
                (item.active || item.id === entry?.paymentMethod?.id)
                && (!income || item.type === 'CASH' || item.type === 'TRANSFER'))}
              persons={people.data?.filter((item) =>
                item.active || expense?.persons.some(({ id }) => id === item.id)) ?? []}
            />
          </fieldset>
          {save.isError && <RequestError error={save.error} />}
          <div className="expense-save">
            {reset && <p className="expense-warning" role="alert">저장하면 직접 수정한 회차 금액도 초기화돼요.</p>}
            <div className="expense-actions">
              {entry && <Link to={calendarPath(entryDate(entry))} replace>취소</Link>}
              <button type="submit" className="expense-primary" disabled={disabled}>
                {save.isPending ? '저장 중' : save.isError ? '다시 시도' : entry ? '수정 저장' : `${label} 저장`}
              </button>
            </div>
          </div>
        </form>
      )}
      {expense && <PaymentList expense={expense} changed={reset} disabled={save.isPending} />}
      {deleting && entry && (
        <DeleteEntryDialog
          entry={entry}
          onClose={() => setDeleting(false)}
          onDeleted={() => navigate(calendarPath(entryDate(entry)), { replace: true })}
        />
      )}
    </>
  )
}
