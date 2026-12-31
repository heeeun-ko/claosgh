import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { EntryTypeSwitch } from '../../shared/components/EntryTypeSwitch'
import { Icon } from '../../shared/components/Icon'
import { RequestError } from '../../shared/components/RequestError'
import { LogoutButton } from '../auth/LogoutButton'
import { settingsQuery, toggleSetting, useSettingMutation, useSettingOrder } from './api'
import { sections } from './labels'
import { SettingEditor } from './SettingEditor'
import { SettingList } from './SettingList'
import type { CategoryType, Setting } from './types'
import './settings.css'

export function SettingsPage() {
  const [params] = useSearchParams()
  const section = sections.find(({ resource }) => resource === params.get('tab')) ?? sections[0]
  const categoryType = section.resource === 'categories' && params.get('type') === 'INCOME' ? 'INCOME' : 'EXPENSE'
  return <SettingsSection key={`${section.resource}-${categoryType}`} {...section} categoryType={categoryType} />
}

function SettingsSection({ resource, label, categoryType }: typeof sections[number] & { categoryType: CategoryType }) {
  const [, setParams] = useSearchParams()
  const [editor, setEditor] = useState<Setting | 'new' | null>(null)
  const list = useQuery(settingsQuery(resource, true, categoryType))
  const toggle = useSettingMutation(resource, (item: Setting) => toggleSetting(resource, item, categoryType))
  const order = useSettingOrder(resource, categoryType)
  const items = list.data ?? []
  const active = order.isPending ? order.variables : items.filter((item) => item.active)
  const hidden = items.filter((item) => !item.active)
  const sortable = active.length > 1
  const busy = toggle.isPending || order.isPending
  const actions = {
    busy,
    edit: setEditor,
    toggle: (item: Setting) => {
      order.reset()
      toggle.mutate(item)
    },
  }

  function move(from: number, to: number) {
    if (busy || from === to || to < 0 || to >= active.length) return
    const next = [...active]
    const [item] = next.splice(from, 1)
    next.splice(to, 0, item)
    toggle.reset()
    order.mutate(next)
  }

  return (
    <>
      <title>{`${label} 설정 | CLAOSGH`}</title>
      <section className="settings-section flex-1 px-5 pt-3 pb-10">
        <div className="flex items-center justify-between gap-2">
          <h1 className="text-2xl font-bold">설정</h1>
          <button
            className="settings-primary flex items-center gap-1.5"
            onClick={() => setEditor('new')}
            disabled={busy}
          >
            <Icon name="plus" />{label} 추가
          </button>
        </div>
        <nav aria-label="설정 항목" className="settings-tabs mt-5 grid grid-cols-3 gap-1 p-1">
          {sections.map((tab) => (
            <Link
              key={tab.resource}
              to={tab === sections[0] ? '/settings' : `?tab=${tab.resource}`}
              aria-current={tab.resource === resource ? 'page' : undefined}
            >
              {tab.label}
            </Link>
          ))}
        </nav>
        {resource === 'categories' && (
          <div className="category-type">
            <EntryTypeSwitch
              label="카테고리 유형"
              value={categoryType}
              disabled={busy}
              onChange={(type) => setParams({ tab: resource, type }, { replace: true })}
            />
          </div>
        )}
        {list.isPending && <p role="status" className="settings-empty">목록을 불러오고 있어요.</p>}
        {list.isError && <RequestError error={list.error} retry={() => list.refetch()} />}
        {toggle.isError && toggle.variables && (
          <RequestError error={toggle.error} retry={() => toggle.mutate(toggle.variables)} />
        )}
        {order.isError && list.isSuccess && (
          <RequestError
            error={order.error}
            retry={() => {
              const ids = new Set(active.map((item) => item.id))
              if (ids.size === order.variables.length && order.variables.every((item) => ids.has(item.id))) {
                order.mutate(order.variables)
              } else {
                order.reset()
                list.refetch()
              }
            }}
          />
        )}
        {list.isSuccess && (
          <>
            <div className="settings-group flex items-center justify-between gap-2">
              <h2>사용 중 <span>{active.length}</span></h2>
              {sortable && (
                <p className="order-hint" role="status">
                  {order.isPending ? '순서를 저장하고 있어요.' : '손잡이를 끌거나 눌러 순서 변경'}
                </p>
              )}
            </div>
            {active.length ? (
              <SettingList items={active} move={sortable ? move : undefined} {...actions} />
            ) : (
              <p className="settings-empty">
                {resource === 'categories' ? '사용 중인 카테고리가 없어요.'
                  : resource === 'persons' ? '함께 쓴 사람이 없어요.' : '사용 중인 결제수단이 없어요.'}
              </p>
            )}
            {hidden.length > 0 && (
              <details className="hidden-settings">
                <summary>
                  숨긴 항목 <span>{hidden.length}</span>
                  <Icon name="down" />
                </summary>
                <SettingList items={hidden} {...actions} />
              </details>
            )}
          </>
        )}
      </section>
      <LogoutButton />
      {editor && (
        <SettingEditor
          resource={resource}
          categoryType={categoryType}
          item={editor === 'new' ? undefined : editor}
          close={() => setEditor(null)}
        />
      )}
    </>
  )
}
