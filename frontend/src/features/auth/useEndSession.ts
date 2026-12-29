import { useQueryClient } from '@tanstack/react-query'
import { useCallback } from 'react'
import { useNavigate } from 'react-router'

export function useEndSession() {
  const queryClient = useQueryClient()
  const navigate = useNavigate()

  return useCallback(() => {
    queryClient.clear()
    navigate('/login', { replace: true })
  }, [navigate, queryClient])
}
