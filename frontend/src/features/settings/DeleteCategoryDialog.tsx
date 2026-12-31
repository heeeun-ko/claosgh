import { useEffect, useRef } from 'react'
import { ApiError } from '../../shared/api/client'
import { RequestError } from '../../shared/components/RequestError'
import { toggleSetting, useDeleteCategory, useSettingMutation } from './api'
import type { Category, DeleteCategoryProps } from './types'

export function DeleteCategoryDialog({ item, onClose, onDone }: DeleteCategoryProps) {
  const dialog = useRef<HTMLDialogElement>(null)
  const remove = useDeleteCategory(item)
  const hide = useSettingMutation('categories', (category: Category) =>
    toggleSetting('categories', category, category.type),
  )
  const busy = remove.isPending || hide.isPending
  const inUse = remove.error instanceof ApiError && remove.error.code === 'CATEGORY_IN_USE'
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
      aria-labelledby="delete-category-title"
      onCancel={(event) => {
        event.preventDefault()
        if (!busy) onClose()
      }}
    >
      <h2 id="delete-category-title" className="text-xl font-bold">
        {inUse ? '삭제할 수 없는 카테고리예요' : '카테고리를 삭제할까요?'}
      </h2>
      <p className="mt-3 font-semibold">{item.name}</p>
      {!inUse && <p className="setting-hint">삭제한 카테고리는 복구할 수 없어요.</p>}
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
