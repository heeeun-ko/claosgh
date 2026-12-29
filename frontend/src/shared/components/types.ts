export type IconProps = {
  name: 'calendar' | 'chart' | 'plus' | 'card' | 'settings' | 'email' | 'lock' | 'logout'
    | 'cash' | 'transfer' | 'person' | 'edit' | 'eye' | 'eyeOff' | 'close' | 'grip' | 'up' | 'down'
    | 'check' | 'trash' | 'minus' | 'left' | 'right' | 'receipt' | 'cake'
}

export type LedgerIllustrationProps = {
  picture: 'calendar' | 'chart' | 'receipt' | 'card' | 'settings'
}

export type ComingSoonProps = LedgerIllustrationProps & {
  title: string
  children?: string
}

export type RequestErrorProps = {
  error: unknown
  retry?: () => void
}
