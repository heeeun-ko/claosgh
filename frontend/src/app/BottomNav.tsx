import { NavLink, useLocation, useSearchParams } from 'react-router'
import { isDate } from '../shared/date'
import { Icon } from '../shared/components/Icon'
import { tabs } from './tabs'

export function BottomNav() {
  const { pathname, search } = useLocation()
  const [params] = useSearchParams()
  const date = pathname === '/calendar' ? params.get('date') : null
  const inputPath = pathname === '/incomes/new' || pathname === '/expenses/new'
    ? pathname + search
    : isDate(date) ? `/expenses/new?date=${date}` : '/expenses/new'
  return (
    <nav className="bottom-nav sticky bottom-0 grid grid-cols-5" aria-label="하단 메뉴">
      {tabs.map(({ to, label, icon }) => (
        <NavLink
          key={to}
          to={icon === 'plus' ? inputPath : to}
          className="nav-item relative flex flex-col items-center justify-center"
        >
          <span className={icon === 'plus' ? 'add-icon' : 'nav-icon'}>
            <Icon name={icon} />
          </span>
          <span>{label}</span>
        </NavLink>
      ))}
    </nav>
  )
}
