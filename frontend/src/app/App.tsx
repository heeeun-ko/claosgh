import { Navigate, Route, Routes } from 'react-router'
import { LoginPage } from '../features/auth/LoginPage'
import { SessionGuard } from '../features/auth/SessionGuard'
import { ExpensePage } from '../features/expense/ExpensePage'
import { AppLayout } from './AppLayout'
import { tabs } from './tabs'

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<SessionGuard />}>
        <Route element={<AppLayout />}>
          <Route path="/expenses/:id/edit" element={<ExpensePage />} />
          {tabs.map(({ to, Page }) => (
            <Route key={to} path={to} element={<Page />} />
          ))}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Route>
    </Routes>
  )
}
