import { useEffect, useRef, type KeyboardEvent } from 'react'
import { Icon } from '../../shared/components/Icon'
import { paymentTypeLabel } from '../settings/labels'
import type { PaymentMethod } from '../settings/types'
import type { PaymentPickerProps } from './types'
import './payment-picker.css'

function MethodName({ method }: { method?: PaymentMethod }) {
  const type = method && paymentTypeLabel(method.type)
  const icon = !method ? 'minus' : method.type === 'CASH' ? 'cash'
    : method.type === 'TRANSFER' ? 'transfer' : 'card'
  return (
    <>
      <span className="method-icon"><Icon name={icon} /></span>
      <span className="method-text">
        <span>{method?.name ?? '미지정'}</span>
        {method && type && !method.name.endsWith(type) && <small>{type}</small>}
        {method && !method.active && <small>숨김</small>}
      </span>
    </>
  )
}

function moveFocus(event: KeyboardEvent<HTMLDivElement>) {
  if (!['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(event.key)) return
  event.preventDefault()
  const options = Array.from(event.currentTarget.querySelectorAll('button'))
  const index = options.findIndex((button) => button === document.activeElement)
  const next = event.key === 'Home' ? 0 : event.key === 'End' ? options.length - 1
    : index + (event.key === 'ArrowDown' ? 1 : -1)
  options[(next + options.length) % options.length].focus()
}

export function PaymentPicker({ methods, selected, onSelect, label }: PaymentPickerProps) {
  const trigger = useRef<HTMLButtonElement>(null)
  const dialog = useRef<HTMLDialogElement>(null)

  function position() {
    const rect = trigger.current?.getBoundingClientRect()
    const menu = dialog.current
    if (!rect || !menu?.open) return
    const below = window.innerHeight - rect.bottom
    const above = rect.top > below
    menu.toggleAttribute('data-above', above)
    menu.style.setProperty('--method-right', `${window.innerWidth - rect.right}px`)
    menu.style.setProperty('--method-offset', `${(above ? window.innerHeight - rect.top : rect.bottom) + 6}px`)
    menu.style.setProperty('--method-height', `${Math.max(rect.top, below) - 22}px`)
  }

  useEffect(() => {
    window.addEventListener('resize', position)
    return () => window.removeEventListener('resize', position)
  }, [])

  function open() {
    const menu = dialog.current
    if (!menu) return
    menu.showModal()
    position()
    const target = selected ? '[aria-pressed="true"]' : '.method-choices button'
    menu.querySelector<HTMLButtonElement>(target)?.focus()
  }

  return (
    <>
      <button
        type="button"
        className="method-trigger"
        ref={trigger}
        aria-haspopup="dialog"
        onClick={open}
      >
        {label}
        <span className="method-value">
          {selected ? <MethodName method={selected} /> : <span>미지정</span>}
          <Icon name="down" />
        </span>
      </button>
      <dialog
        className="method-menu"
        ref={dialog}
        aria-labelledby="method-title"
        onClick={(event) => {
          if (event.target === event.currentTarget) event.currentTarget.close()
        }}
      >
        <div className="method-panel">
          <header>
            <h2 id="method-title">{label} 선택</h2>
            <button type="button" aria-label="닫기" onClick={() => dialog.current?.close()}>
              <Icon name="close" />
            </button>
          </header>
          <div className="method-choices" onKeyDown={moveFocus}>
            {[...methods, undefined].map((method) => {
              const checked = method?.id === selected?.id
              return (
                <button
                  type="button"
                  key={method?.id ?? 'none'}
                  aria-pressed={checked}
                  onClick={() => {
                    onSelect(method)
                    dialog.current?.close()
                  }}
                >
                  <MethodName method={method} />
                  {checked && <Icon name="check" />}
                </button>
              )
            })}
          </div>
        </div>
      </dialog>
    </>
  )
}
