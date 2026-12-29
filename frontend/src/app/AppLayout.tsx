import { Outlet } from 'react-router'
import { BottomNav } from './BottomNav'

export function AppLayout() {
  return (
    <div className="app-shell mx-auto flex min-h-dvh flex-col">
      <header className="app-header flex items-center gap-2">
        <svg aria-hidden="true" width="32" height="32" viewBox="0 0 32 32">
          <rect width="32" height="32" rx="10" fill="var(--accent)" />
          <path
            d="M23 9.5h-9a6.5 6.5 0 0 0 0 13h9"
            stroke="var(--surface)"
            strokeWidth="3.5"
            strokeLinecap="round"
            fill="none"
          />
          <rect x="16" y="13.25" width="10" height="5.5" rx="2.75" fill="var(--surface)" />
          <circle cx="19" cy="16" r="1.2" fill="var(--accent)" />
        </svg>
        <span className="text-xl font-extrabold tracking-tight">CLAOSGH</span>
      </header>
      <main className="flex flex-1 flex-col">
        <Outlet />
      </main>
      <BottomNav />
    </div>
  )
}
