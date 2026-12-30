import { CalendarPage } from '../features/calendar/CalendarPage'
import { CardPage } from '../features/card/CardPage'
import { ExpensePage } from '../features/expense/ExpensePage'
import { SettingsPage } from '../features/settings/SettingsPage'
import { StatisticsPage } from '../features/statistics/StatisticsPage'

export const tabs = [
  { to: '/calendar', label: '캘린더', icon: 'calendar', Page: CalendarPage },
  { to: '/statistics', label: '통계', icon: 'chart', Page: StatisticsPage },
  { to: '/expenses/new', label: '입력', icon: 'plus', Page: ExpensePage },
  { to: '/cards', label: '카드', icon: 'card', Page: CardPage },
  { to: '/settings', label: '설정', icon: 'settings', Page: SettingsPage },
] as const
