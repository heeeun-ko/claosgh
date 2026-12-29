import { LedgerIllustration } from './LedgerIllustration'
import type { ComingSoonProps } from './types'

export function ComingSoon({ title, picture, children }: ComingSoonProps) {
  return (
    <section className="m-auto grid grid-rows-[auto_auto_minmax(2rem,auto)] justify-items-center px-5 pt-6 pb-14 text-center">
      <title>{`${title} | CLAOSGH`}</title>
      <LedgerIllustration picture={picture} />
      <h1 className="mt-6 text-2xl font-bold tracking-tight">{title} 준비 중</h1>
      {children && <p className="page-description mt-2 text-balance">{children}</p>}
    </section>
  )
}
