import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { RequestError } from '../../shared/components/RequestError'
import { Icon } from '../../shared/components/Icon'
import { DeleteExpenseDialog } from './ExpenseDialogs'
import { ExpenseFields } from './ExpenseFields'
import { PaymentList } from './PaymentList'
import { useSaveExpense } from './api'
import { initialDraft, resetsPayments } from './form'
import type { ExpenseDraft, ExpenseFormProps } from './types'

function calendarPath(date: string) {
  return `/?date=${date}`
}

export function ExpenseForm({ expense, date, ...choices }: ExpenseFormProps) {
  const [draft, setDraft] = useState(() => initialDraft(date, expense))
  const [deleting, setDeleting] = useState(false)
  const form = useRef<HTMLFormElement>(null)
  const save = useSaveExpense(expense?.id)
  const navigate = useNavigate()
  const reset = !!expense?.cardPayments.length && resetsPayments(draft, expense)

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [])

  useEffect(() => {
    if (!expense && save.isSuccess) {
      form.current?.querySelector<HTMLInputElement>('.expense-amount input')?.focus({ preventScroll: true })
      window.scrollTo(0, 0)
    }
  }, [expense, save.isSuccess])

  useEffect(() => {
    if (save.isError) {
      form.current?.querySelector('.expense-error, .request-error')?.scrollIntoView({ block: 'center' })
    }
  }, [save.isError])

  function change(patch: Partial<ExpenseDraft>) {
    if (save.isError || save.isSuccess) save.reset()
    setDraft((current) => ({ ...current, ...patch }))
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (save.isPending || !choices.categories.length) return
    save.mutate(draft, {
      onSuccess: (saved) => {
        if (expense) {
          navigate(calendarPath(saved.usedDate), { replace: true })
        } else {
          setDraft(initialDraft(saved.usedDate))
        }
      },
    })
  }

  return (
    <>
      <header className="expense-heading flex items-center justify-between">
        <h1 className="text-2xl font-bold">{expense ? '지출 수정' : '지출 입력'}</h1>
        {expense ? (
          <button className="delete-expense" type="button" disabled={save.isPending} onClick={() => setDeleting(true)}>
            <Icon name="trash" /> 삭제
          </button>
        ) : (
          <span className="expense-saved" role="status">
            {save.isSuccess && <><Icon name="check" /> 저장했어요</>}
          </span>
        )}
      </header>
      <form ref={form} onSubmit={submit} noValidate>
        <fieldset className="expense-body" disabled={save.isPending}>
          <ExpenseFields {...choices} draft={draft} change={change} error={save.error} />
        </fieldset>
        {save.isError && <RequestError error={save.error} />}
        <div className="expense-save">
          {reset && <p className="expense-warning" role="alert">저장하면 직접 수정한 회차 금액도 초기화돼요.</p>}
          <div className="expense-actions">
            {expense && <Link to={calendarPath(expense.usedDate)} replace>취소</Link>}
            <button
              type="submit"
              className="expense-primary"
              disabled={save.isPending || !choices.categories.length}
            >
              {save.isPending ? '저장 중' : save.isError ? '다시 시도' : expense ? '수정 저장' : '지출 저장'}
            </button>
          </div>
        </div>
      </form>
      {expense && <PaymentList expense={expense} changed={reset} disabled={save.isPending} />}
      {deleting && expense && (
        <DeleteExpenseDialog
          expense={expense}
          onClose={() => setDeleting(false)}
          onDeleted={() => navigate(calendarPath(expense.usedDate), { replace: true })}
        />
      )}
    </>
  )
}
