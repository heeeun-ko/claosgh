import { Link } from 'react-router'
import { Icon } from '../../shared/components/Icon'
import { AmountInput } from './AmountInput'
import { PaymentPicker } from './PaymentPicker'
import { fieldError } from './form'
import type { ChoiceProps, EntryFieldsProps } from './types'

function Choices({ label, options, selected, onSelect, error }: ChoiceProps) {
  return (
    <fieldset className="expense-choices">
      <legend>{label}</legend>
      <div className="flex flex-wrap gap-2">
        {options.map(({ id, name, color, active }) => {
          const checked = selected.includes(id)
          return (
            <button
              key={id}
              type="button"
              className="expense-chip"
              aria-pressed={checked}
              onClick={() => onSelect(id)}
            >
              {color && <span style={{ backgroundColor: color }} />}
              {name}{!active && ' (숨김)'}
              {checked && <Icon name="check" />}
            </button>
          )
        })}
      </div>
      {error && <p className="expense-error" role="alert">{error}</p>}
    </fieldset>
  )
}

export function EntryFields({
  type, categories, methods, persons, draft, change, error,
}: EntryFieldsProps) {
  const income = type === 'INCOME'
  const selectedMethod = methods.find(({ id }) => id === draft.paymentMethodId)
  const message = (name: string) => {
    const text = fieldError(error, name)
    return text && <p className="expense-error" role="alert">{text}</p>
  }
  return (
    <>
      <div>
        <AmountInput
          label="금액"
          value={draft.amount}
          onChange={(amount) => change({ amount })}
          focus
        />
        {message('amount')}
      </div>
      {categories.length > 0 ? (
        <Choices
          label="카테고리"
          options={categories}
          selected={draft.categoryId === null ? [] : [draft.categoryId]}
          onSelect={(categoryId) => change({ categoryId })}
          error={fieldError(error, 'categoryId')}
        />
      ) : (
        <Link className="expense-empty" to={`/settings?tab=categories&type=${type}`}>
          사용 중인 카테고리가 없어요. 설정에서 추가해 주세요.
        </Link>
      )}
      <div>
        <label className="expense-field">
          내용
          <input
            type="text"
            maxLength={255}
            placeholder={income ? '예) 12월 급여' : '예) 점심 식사'}
            value={draft.title}
            onChange={(event) => change({ title: event.target.value })}
          />
        </label>
        {message('title')}
      </div>
      <div className="expense-options">
        <label>
          {income ? '입금일' : '날짜'}
          <input
            type="date"
            min="0001-01-01"
            max="9999-12-31"
            value={draft.date}
            onChange={(event) => change({ date: event.target.value })}
          />
        </label>
        {message(income ? 'receivedDate' : 'usedDate')}
        <PaymentPicker
          label={income ? '입금 수단' : '결제수단'}
          methods={methods}
          selected={selectedMethod}
          onSelect={(method) => change({
            paymentMethodId: method?.id ?? null,
            installmentMonths: method?.type === 'CREDIT' ? draft.installmentMonths : 1,
          })}
        />
        {message('paymentMethodId')}
        {!income && selectedMethod?.type === 'CREDIT' && (
          <label>
            할부
            <select
              value={draft.installmentMonths}
              onChange={(event) => change({ installmentMonths: Number(event.target.value) })}
            >
              <option value={1}>일시불</option>
              {Array.from({ length: 35 }, (_, i) => (
                <option key={i + 2} value={i + 2}>{i + 2}개월</option>
              ))}
            </select>
          </label>
        )}
        {message('installmentMonths')}
      </div>
      {!income && (
        <>
          {persons.length > 0 ? (
            <Choices
              label="함께 쓴 사람"
              options={persons}
              selected={draft.personIds}
              onSelect={(id) => change({
                personIds: draft.personIds.includes(id)
                  ? draft.personIds.filter((personId) => personId !== id)
                  : [...draft.personIds, id],
              })}
              error={fieldError(error, 'personIds')}
            />
          ) : (
            <div>
              <p className="font-semibold">함께 쓴 사람</p>
              <p className="expense-hint">설정에서 사람을 추가하면 여기서 선택할 수 있어요.</p>
            </div>
          )}
          <div>
            <label className="expense-switch">
              카드 실적 제외
              <input
                type="checkbox"
                role="switch"
                checked={draft.performanceExcluded}
                onChange={(event) => change({ performanceExcluded: event.target.checked })}
              />
            </label>
            {message('performanceExcluded')}
          </div>
        </>
      )}
      <div>
        <label className="expense-field">
          메모
          <textarea
            rows={2}
            placeholder="선택 입력"
            value={draft.memo}
            onChange={(event) => change({ memo: event.target.value })}
          />
        </label>
        {message('memo')}
      </div>
    </>
  )
}
