import { ApiError } from '../../shared/api/client'
import { isDate } from '../../shared/date'
import type { Expense, ExpenseDraft, ExpenseInput } from './types'

export function initialDraft(date: string, expense?: Expense): ExpenseDraft {
  return {
    amount: expense ? String(expense.amount) : '',
    categoryId: expense?.category.id ?? null,
    title: expense?.title ?? '',
    usedDate: expense?.usedDate ?? date,
    paymentMethodId: expense?.paymentMethod?.id ?? null,
    installmentMonths: expense?.installmentMonths ?? 1,
    personIds: expense?.persons.map(({ id }) => id) ?? [],
    performanceExcluded: expense?.performanceExcluded ?? false,
    memo: expense?.memo ?? '',
  }
}

function invalid(field: string, message: string): never {
  throw new ApiError(400, { detail: '입력값을 확인해 주세요.', errors: [{ field, message }] })
}

export function readAmount(value: string) {
  const amount = Number(value)
  if (!/^\d+$/.test(value) || amount < 1) invalid('amount', '1원 이상 입력해 주세요.')
  if (!Number.isSafeInteger(amount)) invalid('amount', '금액이 너무 큽니다.')
  return amount
}

export function expenseInput(draft: ExpenseDraft): ExpenseInput {
  const amount = readAmount(draft.amount)
  if (draft.categoryId === null) invalid('categoryId', '카테고리를 선택해 주세요.')
  if (!draft.title.trim()) invalid('title', '지출 내용을 입력해 주세요.')
  if (!isDate(draft.usedDate)) invalid('usedDate', '날짜를 확인해 주세요.')
  if (amount < draft.installmentMonths) invalid('amount', '결제 금액은 할부 개월 수 이상이어야 해요.')
  // PUT은 전체 교체다. 응답 전용 값과 결제 회차는 포함하지 않는다.
  return {
    title: draft.title.trim(),
    amount,
    usedDate: draft.usedDate,
    categoryId: draft.categoryId,
    paymentMethodId: draft.paymentMethodId,
    installmentMonths: draft.installmentMonths,
    performanceExcluded: draft.performanceExcluded,
    personIds: [...new Set(draft.personIds)],
    memo: draft.memo || null,
  }
}

export function resetsPayments(draft: ExpenseDraft, expense: Expense) {
  return Number(draft.amount) !== expense.amount || draft.usedDate !== expense.usedDate
    || draft.paymentMethodId !== (expense.paymentMethod?.id ?? null)
    || draft.installmentMonths !== expense.installmentMonths
}

export function fieldError(error: unknown, name: string) {
  if (!(error instanceof ApiError)) return ''
  return error.errors.filter(({ field }) => field === name || field.startsWith(`${name}[`))
    .map(({ message }) => message).join(' ')
}
