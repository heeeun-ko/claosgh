import { useEffect, useRef } from 'react'
import { ApiError } from '../../shared/api/client'
import { RequestError } from '../../shared/components/RequestError'
import { toggleSetting, useDeleteSetting, useSettingMutation } from './api'
import { sections } from './labels'
import type { DeleteSettingProps, Setting } from './types'

export function DeleteSettingDialog({ resource, categoryType, item, onClose, onDone }: DeleteSettingProps) {
  const dialog = useRef<HTMLDialogElement>(null)
  const label = sections.find((section) => section.resource === resource)?.label
  const remove = useDeleteSetting(resource, item.id, categoryType)
  const hide = useSettingMutation(resource, (setting: Setting) => toggleSetting(resource, setting, categoryType))
  const busy = remove.isPending || hide.isPending
  const inUse = remove.error instanceof ApiError && remove.error.code === 'SETTING_IN_USE'
  const error = hide.error ?? remove.error

  useEffect(() => {
    const element = dialog.current!
    element.showModal()
    return () => element.close()
  }, [])

  return (
    <dialog
      ref={dialog}
      className="setting-confirm"
      aria-labelledby="delete-setting-title"
      onCancel={(event) => {
        event.preventDefault()
        if (!busy) onClose()
      }}
    >
      <h2 id="delete-setting-title" className="text-xl font-bold">
        {inUse ? '삭제할 수 없어요' : `${label}${resource === 'categories' ? '를' : '을'} 삭제할까요?`}
      </h2>
      <p className="mt-3 font-semibold">{item.name}</p>
      {!inUse && <p className="setting-hint">삭제하면 복구할 수 없어요.</p>}
      {error && <RequestError error={error} />}
      <div className="setting-actions">
        <button type="button" onClick={onClose} disabled={busy}>{inUse ? '닫기' : '취소'}</button>
        {!inUse ? (
          <button
            type="button"
            className="setting-danger"
            disabled={busy}
            onClick={() => remove.mutate(undefined, { onSuccess: onDone })}
          >
            {remove.isPending ? '삭제 중' : remove.isError ? '다시 시도' : '삭제'}
          </button>
        ) : item.active && (
          <button
            type="button"
            className="settings-primary"
            disabled={busy}
            onClick={() => hide.mutate(item, { onSuccess: onDone })}
          >
            {hide.isPending ? '숨기는 중' : '숨기기'}
          </button>
        )}
      </div>
    </dialog>
  )
}
