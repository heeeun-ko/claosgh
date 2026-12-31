import { ApiError } from '../../shared/api/client'
import { paymentTypes } from './labels'
import type { CategoryType, Resource, Setting, SettingInput } from './types'

function invalid(field: string, message: string): never {
  throw new ApiError(400, { detail: '입력값을 확인해 주세요.', errors: [{ field, message }] })
}

function text(form: FormData, name: string) {
  return String(form.get(name) ?? '').trim()
}

function integer(form: FormData, name: string) {
  const value = text(form, name)
  if (!value) return null
  if (!/^-?\d+$/.test(value)) invalid(name, '정수로 입력해 주세요.')
  const number = Number(value)
  if (!Number.isSafeInteger(number)) invalid(name, '입력한 숫자가 너무 큽니다.')
  return number
}

export function readSetting(resource: Resource, form: FormData, categoryType: CategoryType, item?: Setting): SettingInput {
  const name = text(form, 'name')
  if (!name) invalid('name', '이름을 입력해 주세요.')
  if (resource === 'persons') return { resource, body: { name } }
  if (resource === 'categories') {
    return {
      resource,
      body: {
        type: categoryType,
        name,
        color: text(form, 'color'),
        sortOrder: item?.sortOrder ?? null,
      },
    }
  }

  const type = paymentTypes.find((option) => option.value === form.get('type'))?.value
  if (!type) invalid('type', '결제수단 종류를 선택해 주세요.')
  const credit = type === 'CREDIT'
  const card = credit || type === 'DEBIT'
  return {
    resource,
    body: {
      name,
      type,
      closingDay: credit ? integer(form, 'closingDay') : null,
      paymentDay: credit ? integer(form, 'paymentDay') : null,
      paymentMonthOffset: credit ? integer(form, 'paymentMonthOffset') : null,
      performanceTarget: card ? integer(form, 'performanceTarget') : null,
      performanceBenefit: text(form, 'performanceBenefit') || null,
      annualFee: card ? integer(form, 'annualFee') : null,
      annualFeeMonth: card ? integer(form, 'annualFeeMonth') : null,
      annualFeeDay: card ? integer(form, 'annualFeeDay') : null,
    },
  }
}
