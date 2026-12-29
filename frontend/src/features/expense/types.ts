import type { ReactNode } from 'react'
import type { Category, PaymentMethod, Person } from '../settings/types'

export type CardPayment = {
  id: number
  installmentNo: number
  amount: number
  dueDate: string
}

export type ExpenseInput = {
  title: string
  amount: number
  usedDate: string
  categoryId: number
  paymentMethodId: number | null
  installmentMonths: number
  performanceExcluded: boolean
  personIds: number[]
  memo: string | null
}

export type Expense = Omit<ExpenseInput, 'categoryId' | 'paymentMethodId' | 'personIds'> & {
  id: number
  myAmount: number
  category: Pick<Category, 'id' | 'name' | 'color'>
  paymentMethod: Pick<PaymentMethod, 'id' | 'name' | 'type'> | null
  persons: Pick<Person, 'id' | 'name'>[]
  cardPayments: CardPayment[]
}

export type ExpenseDraft = Omit<ExpenseInput, 'amount' | 'categoryId' | 'memo'> & {
  amount: string
  categoryId: number | null
  memo: string
}

export type ExpenseFormProps = {
  expense?: Expense
  date: string
  categories: Category[]
  methods: PaymentMethod[]
  persons: Person[]
}

export type ExpenseFieldsProps = Omit<ExpenseFormProps, 'date' | 'expense'> & {
  draft: ExpenseDraft
  change: (patch: Partial<ExpenseDraft>) => void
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
  expense: Expense
  onClose: () => void
  onDeleted: () => void
}
