import type { IconProps } from './types'

const icons = {
  check: <path d="m5 12 4 4 10-10" strokeWidth="2.5" />,
  trash: <path d="M3 6h18M9 6V3h6v3m-10 0 1 15h12l1-15m-9 4v7m4-7v7" />,
  grip: <path strokeWidth="3.2" d="M9 5h.01M15 5h.01M9 12h.01M15 12h.01M9 19h.01M15 19h.01" />,
  up: <path d="m6 15 6-6 6 6" />,
  down: <path d="m6 9 6 6 6-6" />,
  left: <path d="m15 6-6 6 6 6" />,
  right: <path d="m9 6 6 6-6 6" />,
  receipt: <path d="M5 2.5v19l2.5-1.8 2.2 1.8 2.3-1.8 2.3 1.8 2.2-1.8 2.5 1.8v-19ZM9 8h6m-6 4.5h6" />,
  cake: <path d="M4 21v-8a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v8M2.5 21h19M4 15.5c2.7 2 5.3 2 8 0 2.7 2 5.3 2 8 0M12 11V7m0-4v.5" />,
  cash: (
    <>
      <rect x="2" y="5" width="20" height="14" rx="3" />
      <circle cx="12" cy="12" r="3" />
      <path d="M5.5 12h.1m12.8 0h.1" />
    </>
  ),
  transfer: <path d="M3 8h18l-5-5M21 16H3l5 5" />,
  person: (
    <>
      <circle cx="12" cy="7.5" r="4" />
      <path d="M4.5 21v-1.5a5 5 0 0 1 5-5h5a5 5 0 0 1 5 5V21" />
    </>
  ),
  edit: <path d="m15 5 4 4M4 20l4.5-.9L21 6.6a1.8 1.8 0 0 0 0-2.5l-1.2-1.2a1.8 1.8 0 0 0-2.5 0L4.9 15.4Z" />,
  eye: (
    <>
      <path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12Z" />
      <circle cx="12" cy="12" r="3" />
    </>
  ),
  eyeOff: (
    <>
      <path d="M3 3l18 18M6.4 6.4A16 16 0 0 0 2 12s3.5 7 10 7a10 10 0 0 0 5.6-1.6M10 5.2a10 10 0 0 1 2-.2c6.5 0 10 7 10 7a16 16 0 0 1-2.2 3.2" />
      <path d="M9.9 9.9a3 3 0 0 0 4.2 4.2" />
    </>
  ),
  close: <path d="M5 5l14 14M19 5 5 19" />,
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
  minus: <path d="M5 12h14" />,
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
