import { Navigate, Route, Routes } from 'react-router'
import { AppLayout } from './AppLayout'
import { tabs } from './tabs'

export function App() {
  return (
    <Routes>
      <Route element={<AppLayout />}>
        {tabs.map(({ to, Page }) => (
          <Route key={to} path={to} element={<Page />} />
        ))}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  )
}
