import type { Period } from './period'
import { loadSession } from './session'
import type { Session } from './session'
import type { Employee, Page, PayOutlier, PayrollPoint, Reference, RolePay, SalaryEntry, Summary, UnchangedPay, User } from './types'

/** Sent on window when the server no longer accepts the session. */
export const SESSION_ENDED = 'ems:session-ended'

export class ApiError extends Error {
  status: number
  /** Messages by field name, for showing next to inputs. */
  fields: Record<string, string>
  /** The server stopped accepting this session. */
  sessionEnded: boolean

  constructor(status: number, message: string, fields: Record<string, string> = {}, sessionEnded = false) {
    super(message)
    this.status = status
    this.fields = fields
    this.sessionEnded = sessionEnded
  }
}

async function send(path: string, method = 'GET', body?: unknown): Promise<Response> {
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
  if (response.ok) return response

  const sessionEnded = response.status === 401 && token !== undefined
  if (sessionEnded) window.dispatchEvent(new Event(SESSION_ENDED))
  const problem = await response.json().catch(() => ({}))
  throw new ApiError(
    response.status,
    problem.detail ?? 'Something went wrong. Try again in a moment.',
    problem.errors,
    sessionEnded,
  )
}

async function request<T>(path: string, method?: string, body?: unknown): Promise<T> {
  return (await (await send(path, method, body)).json()) as T
}

export type FormValues = Record<string, string | null>

export const api = {
  login: (values: FormValues) => request<Session>('/auth/login', 'POST', values),
  register: ({ fullName, email, password }: FormValues) =>
    request<User>('/auth/register', 'POST', { fullName, email, password }),

  users: () => request<User[]>('/users'),
  profile: () => request<User>('/profile'),
  updateProfile: ({ fullName }: FormValues) => request<User>('/profile', 'PUT', { fullName }),
  setAccess: (id: number, allowed: boolean) => request<User>(`/users/${id}/access`, 'PUT', { allowed }),

  reference: () => request<Reference>('/reference'),
  summary: () => request<Summary>('/insights/summary'),
  payroll: (period: Period) => request<PayrollPoint[]>(`/insights/payroll?${new URLSearchParams(period)}`),
  rolePay: (country: string) => request<RolePay[]>(`/insights/roles?${new URLSearchParams({ country })}`),
  outliers: (query: URLSearchParams) => request<Page<PayOutlier>>(`/insights/outliers?${query}`),
  unchangedPay: (query: URLSearchParams) => request<Page<UnchangedPay>>(`/insights/unchanged?${query}`),

  employees: (query: URLSearchParams) => request<Page<Employee>>(`/employees?${query}`),
  /** Everyone who matches the filters, as an Excel file. */
  exportEmployees: async (query: URLSearchParams) => (await send(`/employees/export?${query}`)).blob(),
  employee: (id: string) => request<Employee>(`/employees/${id}`),
  hire: (values: FormValues) => request<Employee>('/employees', 'POST', values),
  updateEmployee: (id: string, values: FormValues) => request<Employee>(`/employees/${id}`, 'PUT', values),

  salaries: (id: string) => request<SalaryEntry[]>(`/employees/${id}/salaries`),
  changeSalary: (id: string, values: FormValues) =>
    request<SalaryEntry[]>(`/employees/${id}/salaries`, 'POST', values),
}
