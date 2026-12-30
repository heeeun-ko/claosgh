import { Navigate, Route, Routes } from 'react-router'
import { HomePage } from '../features/auth/HomePage'
import { LoginPage } from '../features/auth/LoginPage'
import { SessionGuard } from '../features/auth/SessionGuard'
import { SignupPage } from '../features/auth/SignupPage'
import { ExpensePage } from '../features/expense/ExpensePage'
import { AppLayout } from './AppLayout'
import { tabs } from './tabs'

export function App() {
  return (
    <Routes>
      <Route element={<SessionGuard guestOnly />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/signup" element={<SignupPage />} />
      </Route>
      <Route element={<SessionGuard />}>
        <Route element={<AppLayout />}>
          <Route path="/expenses/:id/edit" element={<ExpensePage />} />
          {tabs.map(({ to, Page }) => (
            <Route key={to} path={to} element={<Page />} />
          ))}
          <Route path="*" element={<Navigate to="/calendar" replace />} />
        </Route>
      </Route>
    </Routes>
  )
}
