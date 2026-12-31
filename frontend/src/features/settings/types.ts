import type { ReactNode } from 'react'
import type { FieldError } from '../../shared/api/types'

export type PaymentType = 'CREDIT' | 'DEBIT' | 'TRANSFER' | 'CASH'

export type PaymentMethodInput = {
  name: string
  type: PaymentType
  closingDay: number | null
  paymentDay: number | null
  paymentMonthOffset: number | null
  performanceTarget: number | null
  performanceBenefit: string | null
  annualFee: number | null
  annualFeeMonth: number | null
  annualFeeDay: number | null
}

type SettingBase = { id: number; name: string; active: boolean; sortOrder: number }

export type PaymentMethod = SettingBase & PaymentMethodInput
export type CategoryType = 'EXPENSE' | 'INCOME'
export type Category = SettingBase & { type: CategoryType; color: string }
export type Person = SettingBase

export type SettingsMap = {
  'payment-methods': PaymentMethod
  categories: Category
  persons: Person
}

export type Resource = keyof SettingsMap
export type Setting = SettingsMap[Resource]

export type SettingInput =
  | { resource: 'payment-methods'; body: PaymentMethodInput }
  | { resource: 'categories'; body: { type: CategoryType; name: string; color: string; sortOrder: number | null } }
  | { resource: 'persons'; body: { name: string } }

export type EditorProps = {
  resource: Resource
  categoryType: CategoryType
  item?: Setting
  close: () => void
}

export type DeleteSettingProps = {
  resource: Resource
  categoryType: CategoryType
  item: Setting
  onClose: () => void
  onDone: () => void
}

export type FieldProps = {
  name: string
  label: string
  errors: FieldError[]
  children: ReactNode
}

export type PaymentFieldsProps = { item?: PaymentMethod; errors: FieldError[] }
export type CategoryFieldsProps = { item?: Category; errors: FieldError[] }

export type NumberFieldProps = Omit<FieldProps, 'children'> & {
  value?: number | null
  unit?: string
  placeholder?: string
}

export type ListProps = {
  items: Setting[]
  busy: boolean
  edit: (item: Setting) => void
  toggle: (item: Setting) => void
  move?: (from: number, to: number) => void
}

export type DragPreview = { from: number; to: number; offset: number; height: number }
