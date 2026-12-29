export type ApiPath = `/api/${string}`

export type RequestOptions = {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
  signal?: AbortSignal
}

export type FieldError = {
  field: string
  message: string
}

export type ProblemDetail = {
  detail?: string
  code?: string
  errors?: FieldError[]
}
