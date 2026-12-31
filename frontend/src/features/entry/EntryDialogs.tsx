import { useEffect, useRef, useState } from 'react'
import { RequestError } from '../../shared/components/RequestError'
import { formatDate } from '../../shared/date'
import { formatWon } from '../../shared/money'
import { AmountInput } from './AmountInput'
import { useDeleteEntry, useSavePayment } from './api'
import { fieldError } from './form'
import type { DeleteProps, DialogProps, PaymentEditorProps } from './types'

function EntryDialog({ title, children, busy, onClose }: DialogProps) {
  const dialog = useRef<HTMLDialogElement>(null)
  useEffect(() => {
    const element = dialog.current!
    element.showModal()
    element.querySelector('input')?.select()
    return () => element.close()
  }, [])

  return (
    <dialog
      ref={dialog}
      className="expense-dialog"
      aria-labelledby="dialog-title"
      onCancel={(event) => {
        event.preventDefault()
        if (!busy) onClose()
      }}
    >
      <h2 className="text-xl font-bold" id="dialog-title">{title}</h2>
      {children}
    </dialog>
  )
}

export function DeleteEntryDialog({ entry, onClose, onDeleted }: DeleteProps) {
  const income = 'receivedDate' in entry
  const label = income ? '수입' : '지출'
  const remove = useDeleteEntry(income ? 'INCOME' : 'EXPENSE', entry.id)
  return (
    <EntryDialog title={`${label}을 삭제할까요?`} busy={remove.isPending} onClose={onClose}>
      <p className="my-3 font-semibold">{entry.title} · {formatWon(entry.amount)}</p>
      <p className="expense-hint">
        {!income && entry.cardPayments.length > 0 && '카드 결제 회차도 함께 삭제됩니다. '}
        삭제한 {label}은 복구할 수 없어요.
      </p>
      {remove.isError && <RequestError error={remove.error} />}
      <div className="expense-actions">
        <button type="button" onClick={onClose} disabled={remove.isPending}>취소</button>
        <button
          type="button"
          className="expense-danger"
          disabled={remove.isPending}
          onClick={() => {
            if (!remove.isPending) remove.mutate(undefined, { onSuccess: onDeleted })
          }}
        >
          {remove.isPending ? '삭제 중' : remove.isError ? '다시 시도' : '삭제'}
        </button>
      </div>
    </EntryDialog>
  )
}

export function PaymentEditor({ payment, expenseId, onClose }: PaymentEditorProps) {
  const [amount, setAmount] = useState(String(payment.amount))
  const save = useSavePayment(expenseId, payment.id)
  return (
    <EntryDialog title={`${payment.installmentNo}회차 금액 수정`} busy={save.isPending} onClose={onClose}>
      <form onSubmit={(event) => {
        event.preventDefault()
        if (!save.isPending) save.mutate(amount, { onSuccess: onClose })
      }}>
        <p className="expense-hint">{formatDate(payment.dueDate)} 결제 예정</p>
        <fieldset disabled={save.isPending} className="mt-4">
          <AmountInput value={amount} onChange={setAmount} label="회차 금액" focus />
          <p className="expense-hint">이번 회차에만 바로 반영됩니다. 지출 금액과 다른 회차는 그대로 유지돼요.</p>
          {save.isError && (
            <>
              <RequestError error={save.error} />
              <p className="expense-error">{fieldError(save.error, 'amount')}</p>
            </>
          )}
          <div className="expense-actions">
            <button type="button" onClick={onClose}>취소</button>
            <button type="submit" className="expense-primary">
              {save.isPending ? '저장 중' : save.isError ? '다시 시도' : '회차 저장'}
            </button>
          </div>
        </fieldset>
      </form>
    </EntryDialog>
  )
}
