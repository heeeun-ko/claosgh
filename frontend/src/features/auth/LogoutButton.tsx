import { useMutation } from '@tanstack/react-query'
import { Icon } from '../../shared/components/Icon'
import { RequestError } from '../../shared/components/RequestError'
import { logout } from './api'
import { useEndSession } from './useEndSession'

export function LogoutButton() {
  const endSession = useEndSession()
  const { mutate, isPending, error } = useMutation({
    mutationFn: logout,
    onSuccess: endSession,
    retry: false,
    networkMode: 'always',
  })

  return (
    <div className="px-5 pb-10">
      {error && <RequestError error={error} />}
      <button
        type="button"
        className="logout-button flex w-full items-center justify-center gap-2"
        onClick={() => mutate()}
        disabled={isPending}
      >
        <Icon name="logout" />
        {isPending ? '로그아웃 중' : error ? '로그아웃 다시 시도' : '로그아웃'}
      </button>
    </div>
  )
}
