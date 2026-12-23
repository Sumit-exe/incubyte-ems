import { loadSession } from './session'
import type { Session } from './session'
import type { Employee, Page, Reference, SalaryEntry, Summary, User } from './types'

/** Sent on window when the server no longer accepts the session. */
export const SESSION_ENDED = 'ems:session-ended'

export class ApiError extends Error {
  status: number
  /** Messages by field name, for showing next to inputs. */
  fields: Record<string, string>

  constructor(status: number, message: string, fields: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.fields = fields
  }
}

async function request<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  const token = loadSession()?.token
  const headers: Record<string, string> = {}
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let response: Response
  try {
    response = await fetch(import.meta.env.VITE_API_BASE_URL + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'The server cannot be reached. Try again in a moment.')
  }
  if (response.ok) return (await response.json()) as T

  if (response.status === 401 && token) window.dispatchEvent(new Event(SESSION_ENDED))
  const problem = await response.json().catch(() => ({}))
  throw new ApiError(
    response.status,
    problem.detail ?? 'Something went wrong. Try again in a moment.',
    problem.errors,
  )
}

export type FormValues = Record<string, FormDataEntryValue | null>

export const api = {
  login: (values: FormValues) => request<Session>('/auth/login', 'POST', values),
  register: (values: FormValues) => request<User>('/auth/register', 'POST', values),

  users: () => request<User[]>('/users'),
  setAccess: (id: number, allowed: boolean) => request<User>(`/users/${id}/access`, 'PUT', { allowed }),

  reference: () => request<Reference>('/reference'),
  summary: () => request<Summary>('/insights/summary'),

  employees: (query: URLSearchParams) => request<Page<Employee>>(`/employees?${query}`),
  employee: (id: string) => request<Employee>(`/employees/${id}`),
  hire: (values: FormValues) => request<Employee>('/employees', 'POST', values),
  updateEmployee: (id: string, values: FormValues) => request<Employee>(`/employees/${id}`, 'PUT', values),

  salaries: (id: string) => request<SalaryEntry[]>(`/employees/${id}/salaries`),
  changeSalary: (id: string, values: FormValues) =>
    request<SalaryEntry[]>(`/employees/${id}/salaries`, 'POST', values),
}

/** Reads a form; empty inputs become null, so optional dates can be cleared. */
export function formValues(form: HTMLFormElement): FormValues {
  return Object.fromEntries([...new FormData(form)].map(([name, value]) => [name, value === '' ? null : value]))
}
