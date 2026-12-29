export type IconProps = {
  name: 'calendar' | 'chart' | 'plus' | 'card' | 'settings'
}

export type LedgerIllustrationProps = {
  picture: 'calendar' | 'chart' | 'receipt' | 'card' | 'settings'
}

export type ComingSoonProps = LedgerIllustrationProps & {
  title: string
  children?: string
}
