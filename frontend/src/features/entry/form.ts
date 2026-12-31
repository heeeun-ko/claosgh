import { ApiError } from '../../shared/api/client'
import { isDate } from '../../shared/date'
import type { CategoryType } from '../settings/types'
import type { Entry, EntryDraft, Expense, ExpenseInput, IncomeInput } from './types'

export function entryDate(entry: Entry) {
  return 'receivedDate' in entry ? entry.receivedDate : entry.usedDate
}

export function initialDraft(date: string, entry?: Entry): EntryDraft {
  const expense = entry && 'usedDate' in entry ? entry : undefined
  return {
    amount: entry ? String(entry.amount) : '',
    categoryId: entry?.category.id ?? null,
    title: entry?.title ?? '',
    date: entry ? entryDate(entry) : date,
    paymentMethodId: entry?.paymentMethod?.id ?? null,
    installmentMonths: expense?.installmentMonths ?? 1,
    personIds: expense?.persons.map(({ id }) => id) ?? [],
    performanceExcluded: expense?.performanceExcluded ?? false,
    memo: entry?.memo ?? '',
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

export function entryInput(type: CategoryType, draft: EntryDraft): IncomeInput | ExpenseInput {
  const amount = readAmount(draft.amount)
  if (draft.categoryId === null) invalid('categoryId', '카테고리를 선택해 주세요.')
  if (!draft.title.trim()) invalid('title', type === 'INCOME' ? '수입 내용을 입력해 주세요.' : '지출 내용을 입력해 주세요.')
  if (!isDate(draft.date)) invalid(type === 'INCOME' ? 'receivedDate' : 'usedDate', '날짜를 확인해 주세요.')
  const common = {
    title: draft.title.trim(),
    amount,
    categoryId: draft.categoryId,
    paymentMethodId: draft.paymentMethodId,
    memo: draft.memo || null,
  }
  if (type === 'INCOME') return { ...common, receivedDate: draft.date }
  if (amount < draft.installmentMonths) invalid('amount', '결제 금액은 할부 개월 수 이상이어야 해요.')
  return {
    ...common,
    usedDate: draft.date,
    installmentMonths: draft.installmentMonths,
    performanceExcluded: draft.performanceExcluded,
    personIds: [...new Set(draft.personIds)],
  }
}

export function resetsPayments(draft: EntryDraft, expense: Expense) {
  return Number(draft.amount) !== expense.amount || draft.date !== expense.usedDate
    || draft.paymentMethodId !== (expense.paymentMethod?.id ?? null)
    || draft.installmentMonths !== expense.installmentMonths
}

export function fieldError(error: unknown, name: string) {
  if (!(error instanceof ApiError)) return ''
  return error.errors.filter(({ field }) => field === name || field.startsWith(`${name}[`))
    .map(({ message }) => message).join(' ')
}
