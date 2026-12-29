import { useEffect, useRef, useState, type PointerEvent } from 'react'
import type { DragPreview, ListProps } from './types'

export function useSettingDrag(move: ListProps['move']) {
  const [preview, setPreview] = useState<DragPreview | null>(null)
  const dragged = useRef(false)
  const cleanup = useRef<(() => void) | null>(null)
  useEffect(() => () => cleanup.current?.(), [])

  function start(event: PointerEvent<HTMLButtonElement>, from: number) {
    if (!move || !event.isPrimary || event.button !== 0 || cleanup.current) return
    const button: HTMLButtonElement = event.currentTarget
    const list = button.closest('ul')
    if (!list) return
    const rows = Array.from(list.children, (row) => row.getBoundingClientRect())
    const { top, bottom, height } = rows[from]
    const startY = event.clientY + window.scrollY
    const viewportEnd = document.querySelector('.bottom-nav')?.getBoundingClientRect().top
      ?? window.innerHeight
    const { pointerId } = event
    const controller = new AbortController()
    const options = { signal: controller.signal }
    let frame = 0
    let to = from
    dragged.current = false
    button.setPointerCapture(pointerId)

    function update(y: number) {
      cancelAnimationFrame(frame)
      const delta = y + window.scrollY - startY
      if (!dragged.current && Math.abs(delta) < 5) return
      dragged.current = true
      const min = rows[0].top - top
      const max = rows[rows.length - 1].bottom - bottom
      const offset = Math.max(min, Math.min(max, delta))
      // 변환 전 각 행의 중앙을 넘을 때 옆 자리를 비운다.
      to = from
      while (to > 0 && top + offset < rows[to - 1].top + rows[to - 1].height / 2) to--
      while (to < rows.length - 1 && bottom + offset > rows[to + 1].top + rows[to + 1].height / 2) to++
      setPreview({ from, to, offset, height })

      const step = y < 56 && offset > min ? -8 : y > viewportEnd - 56 && offset < max ? 8 : 0
      if (step) {
        frame = requestAnimationFrame(() => {
          const before = window.scrollY
          window.scrollBy(0, step)
          if (window.scrollY !== before) update(y)
        })
      }
    }

    function cancel() {
      controller.abort()
      cancelAnimationFrame(frame)
      if (button.hasPointerCapture(pointerId)) button.releasePointerCapture(pointerId)
      cleanup.current = null
      setPreview(null)
    }

    cleanup.current = cancel
    button.addEventListener('pointermove', (e) => {
      if (e.pointerId === pointerId) update(e.clientY)
    }, options)
    button.addEventListener('pointerup', (e) => {
      if (e.pointerId !== pointerId) return
      update(e.clientY)
      cancel()
      if (from !== to) move(from, to)
    }, options)
    button.addEventListener('lostpointercapture', cancel, options)
    button.addEventListener('pointercancel', cancel, options)
    window.addEventListener('blur', cancel, options)
    window.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') cancel()
    }, options)
  }

  function rowStyle(index: number) {
    if (!preview) return
    const { from, to, offset, height } = preview
    if (index === from) return { transform: `translateY(${offset}px)` }
    if (index > from && index <= to) return { transform: `translateY(-${height}px)` }
    if (index < from && index >= to) return { transform: `translateY(${height}px)` }
  }

  return { start, dragged, rowStyle, dragging: preview?.from }
}
