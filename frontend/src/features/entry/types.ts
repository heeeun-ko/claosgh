import type { ReactNode } from 'react'
import type { Category, CategoryType, PaymentMethod, Person } from '../settings/types'

export type CardPayment = {
  id: number
  installmentNo: number
  amount: number
  dueDate: string
}

type EntryInput = {
  title: string
  amount: number
  categoryId: number
  paymentMethodId: number | null
  memo: string | null
}

export type IncomeInput = EntryInput & { receivedDate: string }

export type ExpenseInput = EntryInput & {
  usedDate: string
  installmentMonths: number
  performanceExcluded: boolean
  personIds: number[]
}

type EntryDetails = {
  id: number
  category: Pick<Category, 'id' | 'name' | 'color'>
  paymentMethod: Pick<PaymentMethod, 'id' | 'name' | 'type'> | null
}

export type Income = Omit<IncomeInput, 'categoryId' | 'paymentMethodId'> & EntryDetails
export type Expense = Omit<ExpenseInput, 'categoryId' | 'paymentMethodId' | 'personIds'> & EntryDetails & {
  myAmount: number
  persons: Pick<Person, 'id' | 'name'>[]
  cardPayments: CardPayment[]
}

export type Entry = Expense | Income

export type EntryDraft = Omit<ExpenseInput, 'amount' | 'categoryId' | 'memo' | 'usedDate'> & {
  date: string
  amount: string
  categoryId: number | null
  memo: string
}

export type EntryFormProps = {
  type: CategoryType
  entry?: Entry
  date: string
}

export type EntryFieldsProps = {
  type: CategoryType
  categories: Category[]
  methods: PaymentMethod[]
  persons: Person[]
  draft: EntryDraft
  change: (patch: Partial<EntryDraft>) => void
  error: unknown
}

export type AmountProps = {
  value: string
  onChange: (value: string) => void
  label: string
  focus: boolean
}

export type ChoiceProps = {
  label: string
  options: (Person & { color?: string })[]
  selected: number[]
  onSelect: (id: number) => void
  error: string
}

export type PaymentListProps = {
  expense: Expense
  disabled: boolean
  changed: boolean
}

export type PaymentPickerProps = {
  label: string
  methods: PaymentMethod[]
  selected?: PaymentMethod
  onSelect: (method?: PaymentMethod) => void
}

export type DialogProps = {
  title: string
  busy: boolean
  onClose: () => void
  children: ReactNode
}

export type PaymentEditorProps = {
  payment: CardPayment
  expenseId: number
  onClose: () => void
}

export type DeleteProps = {
  entry: Entry
  onClose: () => void
  onDeleted: () => void
}
