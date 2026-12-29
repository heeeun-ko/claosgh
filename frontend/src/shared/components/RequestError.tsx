import { ApiError, connectionError } from '../api/client'
import type { RequestErrorProps } from './types'

export function RequestError({ error, retry }: RequestErrorProps) {
  const message = error instanceof ApiError ? error.message : connectionError
  const bodyErrors = error instanceof ApiError
    ? error.errors.filter(({ field }) => field === 'body').map(({ message }) => message)
    : []

  return (
    <div className="request-error">
      <p role="alert">{[message, ...bodyErrors].join(' ')}</p>
      {retry && (
        <button type="button" className="retry-button" onClick={retry}>
          다시 시도
        </button>
      )}
    </div>
  )
}
