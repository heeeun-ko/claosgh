import { Icon } from './Icon'
import type { LedgerIllustrationProps } from './types'

const pictures = {
  calendar: (
    <g fill="var(--mint)">
      {[0, 1, 2].map((row) =>
        [0, 1, 2, 3, 4].map((col) => (
          <rect
            key={row * 5 + col}
            x={col * 20}
            y={row * 18}
            width="13"
            height="12"
            rx="3.5"
            fill={row === 1 && col === 2 ? 'var(--accent)' : undefined}
          />
        )),
      )}
    </g>
  ),
  chart: (
    <g fill="var(--accent)">
      <rect x="4" y="30" width="16" height="18" rx="4" fill="var(--mint)" />
      <rect x="26" y="14" width="16" height="34" rx="4" />
      <rect x="48" y="22" width="16" height="26" rx="4" fill="var(--mint)" />
      <rect x="70" width="16" height="48" rx="4" />
    </g>
  ),
  receipt: (
    <path d="M5 6h78M5 24h58M5 42h31" stroke="var(--mint)" strokeWidth="10" strokeLinecap="round" />
  ),
  card: <g transform="translate(16 0)"><Icon name="card" /></g>,
  settings: <g transform="translate(16 0)"><Icon name="settings" /></g>,
}

export function LedgerIllustration({ picture }: LedgerIllustrationProps) {
  return (
    <svg aria-hidden="true" className="ledger-art" viewBox="0 0 240 184">
      <defs>
        <linearGradient id="cover" x2="1" y2="1">
          <stop stopColor="var(--accent-light)" />
          <stop offset="1" stopColor="var(--accent)" />
        </linearGradient>
        <linearGradient id="coin" x2=".75" y2="1">
          <stop stopColor="var(--accent-light)" />
          <stop offset="1" stopColor="var(--accent-dark)" />
        </linearGradient>
      </defs>
      <ellipse cx="123" cy="161" rx="83" ry="7" fill="var(--accent-soft)" />
      <path
        fill="var(--accent-light)"
        d="M199 32q0 12 12 12-12 0-12 12 0-12-12-12 12 0 12-12M28 99q0 8 8 8-8 0-8 8 0-8-8-8 8 0 8-8"
      />
      <circle cx="38" cy="55" r="4" fill="var(--mint)" />
      <circle cx="214" cy="89" r="3" fill="var(--mint)" />
      <rect x="59" y="34" width="126" height="110" rx="17" fill="var(--mint)" transform="rotate(10 122 89)" />
      <g transform="rotate(-7 112 90)">
        <rect x="46" y="39" width="130" height="112" rx="17" fill="var(--mint)" />
        <rect x="46" y="32" width="130" height="113" rx="17" fill="var(--surface)" stroke="var(--mint)" strokeWidth="2" />
        <path d="M45 65V49a18 18 0 0 1 18-18h96a18 18 0 0 1 18 18v16Z" fill="url(#cover)" />
        <path d="M78 24v17m66-17v17" stroke="var(--ink)" strokeWidth="9" strokeLinecap="round" />
        <g transform="translate(65 81)" color="var(--accent)" fontSize="50">
          {pictures[picture]}
        </g>
      </g>
      <g transform="rotate(10 174 132)">
        <circle cx="178" cy="135" r="29" fill="var(--accent-dark)" />
        <circle cx="174" cy="132" r="29" fill="url(#coin)" />
        <circle cx="174" cy="132" r="24" fill="none" stroke="var(--mint)" strokeOpacity=".45" strokeWidth="1.5" />
        <path d="m161 123 6 19 7-19 7 19 6-19m-28 8h30" stroke="var(--surface)" strokeWidth="3.5" strokeLinecap="round" strokeLinejoin="round" fill="none" />
      </g>
    </svg>
  )
}
