import { useState } from 'react'
import { Field, NumberField } from './Fields'
import { paymentMonths, paymentTypeLabel, paymentTypes } from './labels'
import type { PaymentFieldsProps, PaymentType } from './types'

function CycleFields({ item, errors }: PaymentFieldsProps) {
  return (
    <fieldset className="settings-block">
      <legend>결제 주기</legend>
      <p className="setting-hint">
        마감일은 이용 기간의 마지막 날이고, 결제일은 카드값이 빠져나가는 날이에요.
      </p>
      <div className="cycle-fields grid gap-2">
        <NumberField name="closingDay" label="마감일" value={item?.closingDay} placeholder="31" unit="일" errors={errors} />
        <Field name="paymentMonthOffset" label="결제월" errors={errors}>
          <select
            className="setting-input"
            id="paymentMonthOffset"
            name="paymentMonthOffset"
            defaultValue={item?.paymentMonthOffset ?? 1}
            aria-describedby="paymentMonthOffset-error"
          >
            {paymentMonths.map((month, index) => <option key={month} value={index}>{month}</option>)}
          </select>
        </Field>
        <NumberField name="paymentDay" label="결제일" value={item?.paymentDay} placeholder="14" unit="일" errors={errors} />
      </div>
      <p className="cycle-example">
        1일~말일 사용, 다음 달 14일 결제라면<br />
        마감일 31 · 결제월 다음 달 · 결제일 14
      </p>
    </fieldset>
  )
}

function AnnualFeeFields({ item, errors }: PaymentFieldsProps) {
  return (
    <fieldset className="settings-block">
      <legend>연회비 <span>선택</span></legend>
      <p className="setting-hint">연회비가 있으면 금액과 청구 월·일을 함께 입력해 주세요.</p>
      <NumberField name="annualFee" label="연회비 금액" value={item?.annualFee} unit="원" errors={errors} />
      <div className="grid grid-cols-2 gap-3">
        <NumberField name="annualFeeMonth" label="청구 월" value={item?.annualFeeMonth} unit="월" errors={errors} />
        <NumberField name="annualFeeDay" label="청구 일" value={item?.annualFeeDay} unit="일" errors={errors} />
      </div>
    </fieldset>
  )
}

export function PaymentFields({ item, errors }: PaymentFieldsProps) {
  const [type, setType] = useState<PaymentType | undefined>(item?.type)
  const isCard = type === 'CREDIT' || type === 'DEBIT'
  const typeError = errors.find((error) => error.field === 'type')

  return (
    <>
      <fieldset className="payment-type" data-invalid={!!typeError || undefined}>
        <legend>종류</legend>
        {item ? (
          <>
            <input type="hidden" name="type" value={item.type} />
            <p className="fixed-type">{paymentTypeLabel(item.type)} · 등록 후 변경할 수 없어요.</p>
          </>
        ) : (
          <div className="grid grid-cols-2 gap-2">
            {paymentTypes.map(({ label, value }) => (
              <label key={value}>
                <input type="radio" name="type" value={value} checked={type === value}
                  onChange={() => setType(value)} />
                {label}
              </label>
            ))}
          </div>
        )}
        {typeError && <p className="setting-error" role="alert">{typeError.message}</p>}
      </fieldset>
      {type === 'CREDIT' && <CycleFields item={item} errors={errors} />}
      {isCard && (
        <NumberField
          name="performanceTarget"
          label="월 실적 목표 (선택)"
          value={item?.performanceTarget}
          placeholder="목표 없음"
          unit="원"
          errors={errors}
        />
      )}
      <Field name="performanceBenefit" label="혜택 메모 (선택)" errors={errors}>
        <textarea
          className="setting-input"
          id="performanceBenefit"
          name="performanceBenefit"
          defaultValue={item?.performanceBenefit ?? ''}
          placeholder="예) 커피 10% 할인"
          aria-describedby="performanceBenefit-error"
          rows={2}
        />
      </Field>
      {isCard && <AnnualFeeFields item={item} errors={errors} />}
    </>
  )
}
