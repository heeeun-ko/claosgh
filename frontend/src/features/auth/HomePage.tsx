import { Link } from 'react-router'
import { Brand } from '../../shared/components/Brand'
import { Icon } from '../../shared/components/Icon'
import { LedgerIllustration } from '../../shared/components/LedgerIllustration'
import './home.css'

const steps = [
  { icon: 'settings', title: '결제수단 설정', detail: '자주 쓰는 카드를 등록해요.' },
  { icon: 'plus', title: '지출 입력', detail: '금액과 사용처를 기록해요.' },
  { icon: 'calendar', title: '캘린더와 통계', detail: '일별 지출과 월별 추이를 살펴봐요.' },
  { icon: 'card', title: '카드값 확인', detail: '실적과 다음 달에 낼 돈을 확인해요.' },
] as const

export function HomePage() {
  return (
    <div className="app-shell home-page mx-auto min-h-dvh">
      <title>CLAOSGH | 클라오스 가계부</title>
      <header className="app-header flex items-center justify-between">
        <Brand />
        <Link className="home-login" to="/login">로그인</Link>
      </header>
      <main>
        <section className="home-intro flex flex-col items-center text-center">
          <LedgerIllustration picture="calendar" />
          <h1>오늘 쓴 돈부터<br /><span>다음 달 카드값까지</span></h1>
          <p>지출과 카드 실적을 한눈에 보는 가계부</p>
          <Link to="/signup" className="home-signup flex items-center justify-center gap-2">
            회원가입 <Icon name="right" />
          </Link>
        </section>
        <section className="home-guide">
          <h2 className="text-xl font-bold tracking-tight">클라오스 사용법</h2>
          <ol className="mt-4 grid grid-cols-2 gap-3" role="list">
            {steps.map(({ icon, title, detail }, index) => (
              <li key={icon}>
                <div className="flex items-center justify-between">
                  <Icon name={icon} />
                  <span className="text-sm font-bold">{String(index + 1).padStart(2, '0')}</span>
                </div>
                <h3 className="mt-3 font-bold">{title}</h3>
                <p className="mt-1 text-sm">{detail}</p>
              </li>
            ))}
          </ol>
        </section>
      </main>
    </div>
  )
}
