import { ComingSoon } from '../../shared/components/ComingSoon'
import { LogoutButton } from '../auth/LogoutButton'

export function SettingsPage() {
  return (
    <>
      <ComingSoon title="설정" picture="settings">
        결제수단과 카테고리, 사람을 관리해요.
      </ComingSoon>
      <LogoutButton />
    </>
  )
}
