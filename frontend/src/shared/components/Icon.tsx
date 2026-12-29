import type { IconProps } from './types'

const icons = {
  email: (
    <>
      <rect x="2.5" y="4.5" width="19" height="15" rx="3" />
      <path d="m3 7 7.8 5.6a2 2 0 0 0 2.4 0L21 7" />
    </>
  ),
  lock: (
    <>
      <rect x="4.5" y="10" width="15" height="11" rx="3" />
      <path d="M7.5 10V7a4.5 4.5 0 1 1 9 0v3M12 15v2" />
    </>
  ),
  logout: (
    <path d="M10 3.5H6a3 3 0 0 0-3 3v11a3 3 0 0 0 3 3h4M9 12h12m-5-5 5 5-5 5" />
  ),
  calendar: (
    <>
      <rect x="3" y="4.5" width="18" height="17" rx="3.5" />
      <path d="M7.5 2.5v4m9-4v4M3 9.5h18M8 14h2m4 0h2m-8 3.5h2" />
    </>
  ),
  chart: (
    <>
      <rect x="3" y="12" width="4" height="9" rx="1.5" />
      <rect x="10" y="7.5" width="4" height="13.5" rx="1.5" />
      <rect x="17" y="3" width="4" height="18" rx="1.5" />
    </>
  ),
  plus: <path d="M12 4v16M4 12h16" />,
  card: (
    <>
      <rect x="2" y="4.5" width="20" height="15" rx="3" />
      <path d="M2 9.5h20M6 15h4" />
    </>
  ),
  settings: (
    <>
      <path d="m9.5 4 .7-2h3.6l.7 2 2.5 1.5 2.2-.4L21 8.3 19.5 10v4l1.5 1.7-1.8 3.2-2.2-.4-2.5 1.5-.7 2h-3.6l-.7-2L7 18.5l-2.2.4L3 15.7 4.5 14v-4L3 8.3l1.8-3.2 2.2.4Z" />
      <circle cx="12" cy="12" r="3.25" />
    </>
  ),
}

export function Icon({ name }: IconProps) {
  return (
    <svg
      aria-hidden="true"
      width="1em"
      height="1em"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      {icons[name]}
    </svg>
  )
}
