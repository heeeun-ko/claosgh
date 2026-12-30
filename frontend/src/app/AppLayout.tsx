import { Outlet } from 'react-router'
import { BottomNav } from './BottomNav'
import { Brand } from '../shared/components/Brand'

export function AppLayout() {
  return (
    <div className="app-shell mx-auto flex min-h-dvh flex-col">
      <header className="app-header">
        <Brand />
      </header>
      <main className="flex flex-1 flex-col">
        <Outlet />
      </main>
      <BottomNav />
    </div>
  )
}
