import { NavLink } from 'react-router'
import { Icon } from '../shared/components/Icon'
import { tabs } from './tabs'

export function BottomNav() {
  return (
    <nav className="bottom-nav sticky bottom-0 grid grid-cols-5" aria-label="하단 메뉴">
      {tabs.map(({ to, label, icon }) => (
        <NavLink
          key={to}
          to={to}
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
