import { useEffect, useRef, useState, type FormEvent } from 'react'
import { ApiError } from '../../shared/api/client'
import { Icon } from '../../shared/components/Icon'
import { RequestError } from '../../shared/components/RequestError'
import { saveSetting, useSettingMutation } from './api'
import { DeleteSettingDialog } from './DeleteSettingDialog'
import { CategoryFields, Field } from './Fields'
import { readSetting } from './form'
import { sections } from './labels'
import { PaymentFields } from './PaymentFields'
import type { EditorProps } from './types'

export function SettingEditor({ resource, categoryType, item, close }: EditorProps) {
  const dialog = useRef<HTMLDialogElement>(null)
  const [deleting, setDeleting] = useState(false)
  const label = resource === 'categories'
    ? `${categoryType === 'INCOME' ? '수입' : '지출'} 카테고리`
    : sections.find((section) => section.resource === resource)?.label
  const save = useSettingMutation(resource, (data: FormData) =>
    saveSetting(readSetting(resource, data, categoryType, item), item?.id),
  )
  const errors = save.error instanceof ApiError ? save.error.errors : []

  useEffect(() => {
    const element = dialog.current!
    element.showModal()
    return () => element.close()
  }, [])

  useEffect(() => {
    if (save.isError) {
      dialog.current?.querySelector('.setting-error')?.scrollIntoView({ block: 'center' })
    }
  }, [save.isError])

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!save.isPending) save.mutate(new FormData(event.currentTarget), { onSuccess: close })
  }

  return (
    <dialog
      className="setting-dialog"
      ref={dialog}
      aria-labelledby="setting-title"
      onCancel={(event) => {
        if (event.target !== event.currentTarget) return
        event.preventDefault()
        if (!save.isPending) close()
      }}
    >
      <form onSubmit={submit} noValidate>
        <header className="flex items-center justify-between">
          <h2 id="setting-title" className="text-xl font-bold">{label} {item ? '수정' : '추가'}</h2>
          <button type="button" aria-label="닫기" onClick={close} disabled={save.isPending}>
            <Icon name="close" />
          </button>
        </header>
        <div className="setting-scroll">
          <fieldset
            className="setting-body"
            disabled={save.isPending}
            onChange={() => { if (save.isError) save.reset() }}
          >
            <Field name="name" label="이름" errors={errors}>
              <input
                className="setting-input"
                id="name"
                name="name"
                defaultValue={item?.name ?? ''}
                maxLength={255}
                placeholder={`${label} 이름을 입력해 주세요`}
                aria-describedby="name-error"
                required
              />
            </Field>
            {resource === 'categories' && (
              <CategoryFields item={item && 'color' in item ? item : undefined} errors={errors} />
            )}
            {resource === 'payment-methods' && (
              <PaymentFields item={item && 'closingDay' in item ? item : undefined} errors={errors} />
            )}
          </fieldset>
        </div>
        <footer>
          {save.isError && <RequestError error={save.error} />}
          <div className="setting-actions">
            {item && (
              <button type="button" className="setting-delete" disabled={save.isPending} onClick={() => setDeleting(true)}>
                삭제
              </button>
            )}
            <button type="submit" className="settings-primary" disabled={save.isPending}>
              {save.isPending ? '저장 중' : save.isError ? '다시 시도' : '저장'}
            </button>
          </div>
        </footer>
      </form>
      {deleting && item && (
        <DeleteSettingDialog
          resource={resource}
          categoryType={categoryType}
          item={item}
          onClose={() => setDeleting(false)}
          onDone={close}
        />
      )}
    </dialog>
  )
}
