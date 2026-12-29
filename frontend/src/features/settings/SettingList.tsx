import { useState } from 'react'
import { Icon } from '../../shared/components/Icon'
import { paymentMonths, paymentTypeLabel } from './labels'
import type { ListProps, Setting } from './types'
import { useSettingDrag } from './useSettingDrag'

function ItemIcon({ item }: { item: Setting }) {
  if ('color' in item) {
    return <span className="category-dot" style={{ backgroundColor: item.color }} />
  }
  if (!('type' in item)) return <Icon name="person" />
  if (item.type === 'CASH') return <Icon name="cash" />
  if (item.type === 'TRANSFER') return <Icon name="transfer" />
  return <Icon name="card" />
}

function description(item: Setting) {
  if (!('closingDay' in item)) return null
  const type = paymentTypeLabel(item.type)
  if (item.type === 'CREDIT' && item.paymentMonthOffset !== null) {
    return `${type} · ${paymentMonths[item.paymentMonthOffset]} ${item.paymentDay}일 결제`
  }
  return item.name === type ? null : type
}

export function SettingList({ items, busy, edit, toggle, move }: ListProps) {
  const [expanded, setExpanded] = useState<number | null>(null)
  const drag = useSettingDrag(move)
  return (
    <ul className={move ? 'settings-list sortable' : 'settings-list'} aria-busy={busy}>
      {items.map((item, index) => {
        const detail = description(item)
        const action = item.active ? '숨기기' : '다시 사용'
        const showArrows = expanded === item.id
        return (
          <li
            key={item.id}
            className="flex items-center gap-2"
            style={drag.rowStyle(index)}
            data-dragging={drag.dragging === index || undefined}
          >
            {move && (
              <button
                className="order-handle"
                aria-label={`${item.name} 순서 변경`}
                aria-expanded={showArrows}
                aria-keyshortcuts="ArrowUp ArrowDown"
                aria-disabled={busy}
                onPointerDown={(event) => { if (!busy) drag.start(event, index) }}
                onClick={(event) => {
                  if (busy || (event.detail && drag.dragged.current)) return
                  setExpanded(showArrows ? null : item.id)
                }}
                onKeyDown={(event) => {
                  if (event.key === 'Escape') setExpanded(null)
                  if (event.key !== 'ArrowUp' && event.key !== 'ArrowDown') return
                  event.preventDefault()
                  if (drag.dragging === undefined) move(index, index + (event.key === 'ArrowUp' ? -1 : 1))
                }}
              >
                <Icon name="grip" />
              </button>
            )}
            <button
              className="setting-row flex min-w-0 flex-1 items-center gap-3 text-left"
              aria-label={`${item.name} 수정`}
              onClick={() => edit(item)}
              disabled={busy}
            >
              <span className="setting-icon"><ItemIcon item={item} /></span>
              <span className="min-w-0 flex-1 font-semibold">
                {item.name}
                {detail && <span className="setting-detail">{detail}</span>}
              </span>
              <Icon name="edit" />
            </button>
            {move && showArrows ? (
              <div className="order-arrows flex">
                <button
                  aria-label={`${item.name} 위로 이동`}
                  onClick={() => move(index, index - 1)}
                  disabled={busy || index === 0}
                >
                  <Icon name="up" />
                </button>
                <button
                  aria-label={`${item.name} 아래로 이동`}
                  onClick={() => move(index, index + 1)}
                  disabled={busy || index === items.length - 1}
                >
                  <Icon name="down" />
                </button>
              </div>
            ) : (
              <button
                className="setting-toggle"
                aria-label={`${item.name} ${action}`}
                title={action}
                onClick={() => toggle(item)}
                disabled={busy}
              >
                <Icon name={item.active ? 'eyeOff' : 'eye'} />
              </button>
            )}
          </li>
        )
      })}
    </ul>
  )
}
