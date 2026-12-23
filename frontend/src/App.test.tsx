import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { toast } from 'sonner'
import { App } from './App'
import { saveSession } from './lib/session'
import type { User } from './lib/types'
import { Providers } from './Providers'

type Reply = { status?: number; body: unknown }
type Call = { path: string; method: string; body: unknown; token: string | null }

let replies: Record<string, Reply>
let calls: Call[]

const admin: User = {
  id: 1,
  username: 'hr.manager',
  fullName: 'HR Manager',
  role: 'ADMIN',
  status: 'ACTIVE',
  createdAt: '2026-01-01T00:00:00Z',
}
const asha: User = { ...admin, id: 2, username: 'asha@example.com', fullName: 'Asha Rao', role: 'USER' }

const employee = {
  id: 7,
  employeeCode: 'E7',
  fullName: 'Ben Hall',
  email: 'ben@acme.example',
  countryCode: 'GB',
  department: 'Sales',
  jobTitle: 'Analyst',
  level: 'L2',
  hireDate: '2023-01-10',
  terminationDate: null,
  active: true,
  annualAmount: 50000,
  currency: 'GBP',
}

/** A stand-in API: replies by "METHOD /path", ignoring the query. */
beforeEach(() => {
  calls = []
  replies = {
    'GET /health': { body: {} },
    'GET /users': { body: [admin] },
    'GET /insights/summary': {
      body: {
        totals: { employees: 0, payrollUsd: 0, medianUsd: null },
        ratesAsOf: '2026-01-01',
        byCountry: [],
        byDepartment: [],
        recentChanges: [],
      },
    },
    'GET /reference': {
      body: {
        countries: [{ code: 'GB', name: 'United Kingdom', currency: 'GBP' }],
        currencies: ['GBP', 'USD'],
        departments: ['Sales'],
        levels: ['L2'],
      },
    },
    'GET /employees': { body: { items: [employee], total: 1, page: 0, size: 25 } },
    'GET /employees/7': { body: employee },
    'GET /employees/7/salaries': { body: [] },
  }
  vi.stubGlobal('fetch', async (url: string, init: RequestInit = {}) => {
    const { pathname, search } = new URL(url)
    const path = pathname.replace('/api', '')
    const method = init.method ?? 'GET'
    calls.push({
      path: path + search,
      method,
      body: init.body ? JSON.parse(init.body as string) : undefined,
      token: new Headers(init.headers).get('Authorization'),
    })
    const reply = replies[`${method} ${path}`] ?? { status: 404, body: { detail: `No reply for ${method} ${path}` } }
    return new Response(JSON.stringify(reply.body), { status: reply.status ?? 200 })
  })
})

afterEach(() => {
  cleanup()
  toast.dismiss()
  sessionStorage.clear()
  vi.unstubAllGlobals()
})

function open(path: string, user?: User) {
  if (user) saveSession({ token: 'saved-token', user })
  render(
    <Providers>
      <MemoryRouter initialEntries={[path]}>
        <App />
      </MemoryRouter>
    </Providers>,
  )
}

const type = (label: string, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } })
const click = (name: string) => fireEvent.click(screen.getByRole('button', { name }))
const sent = (method: string, path: string) => calls.find((call) => call.method === method && call.path === path)

test('a protected page asks for sign in, then opens', async () => {
  replies['POST /auth/login'] = { body: { token: 'new-token', user: asha } }
  open('/employees')

  type('Email or username', 'asha@example.com')
  type('Password', 'correct horse')
  click('Sign in')

  expect(await screen.findByText('Ben Hall')).toBeTruthy()
  expect(calls.find((call) => call.path.startsWith('/employees'))?.token).toBe('Bearer new-token')
})

test('signing in explains that the account is still waiting', async () => {
  replies['POST /auth/login'] = { status: 403, body: { detail: 'Your account is waiting for approval.' } }
  open('/login')
  type('Email or username', 'asha@example.com')
  type('Password', 'correct horse')
  click('Sign in')

  expect((await screen.findByRole('alert')).textContent).toContain('waiting for approval')
})

test('registering tells the person to wait for approval', async () => {
  replies['POST /auth/register'] = { status: 201, body: { ...asha, status: 'PENDING' } }
  open('/register')
  type('Full name', 'Asha Rao')
  type('Work email', 'asha@example.com')
  type('Password', 'correct horse')
  type('Confirm password', 'correct horse')
  click('Request access')

  expect(await screen.findByText('Request sent')).toBeTruthy()
  expect(sent('POST', '/auth/register')?.body).toEqual({
    fullName: 'Asha Rao',
    email: 'asha@example.com',
    password: 'correct horse',
  })
})

test('the HR Manager approves someone who is waiting', async () => {
  replies['GET /users'] = { body: [admin, { ...asha, status: 'PENDING' }] }
  replies['PUT /users/2/access'] = { body: asha }
  open('/access', admin)

  fireEvent.click(await screen.findByRole('button', { name: 'Approve Asha Rao' }))

  await waitFor(() => expect(sent('PUT', '/users/2/access')?.body).toEqual({ allowed: true }))
})

test('other users cannot open the access page', async () => {
  open('/access', asha)

  expect(await screen.findByText('No employees yet')).toBeTruthy()
  expect(screen.queryByRole('link', { name: 'Access' })).toBeNull()
})

test('losing access returns the person to sign in', async () => {
  replies['GET /insights/summary'] = { status: 401, body: {} }
  open('/dashboard', asha)

  expect(await screen.findByLabelText('Password')).toBeTruthy()
  expect(sessionStorage.length).toBe(0)
})

test('searching waits for a pause in typing, then filters', async () => {
  open('/employees', asha)
  await screen.findByText('Ben Hall')

  type('Search employees', 'b')
  type('Search employees', 'ben')

  await waitFor(() => expect(sent('GET', '/employees?search=ben')).toBeTruthy())
  expect(sent('GET', '/employees?search=b')).toBeUndefined()
})

test('adding an employee suggests the local currency and shows errors by field', async () => {
  replies['POST /employees'] = {
    status: 400,
    body: { detail: 'Check the highlighted fields.', errors: { employeeCode: 'Another employee already has this code.' } },
  }
  open('/employees/new', asha)
  fireEvent.change(await screen.findByLabelText('Country'), { target: { value: 'GB' } })
  type('Full name', 'Cara Lee')
  type('Employee code', 'E7')
  type('Email', 'cara@acme.example')
  type('Job title', 'Analyst')
  type('Department', 'Sales')
  type('Level', 'L2')
  type('Hire date', '2024-01-10')
  type('Starting yearly salary', '50000')
  click('Add employee')

  expect(await screen.findByText('Another employee already has this code.')).toBeTruthy()
  expect(screen.getByLabelText('Employee code').getAttribute('aria-invalid')).toBe('true')
  expect(sent('POST', '/employees')?.body).toMatchObject({ currency: 'GBP', employeeCode: 'E7' })
})

test('changing a salary sends the new entry', async () => {
  replies['POST /employees/7/salaries'] = { status: 201, body: [] }
  open('/employees/7', asha)
  fireEvent.click(await screen.findByRole('button', { name: 'Change salary' }))
  fireEvent.change(await screen.findByLabelText('New yearly salary'), { target: { value: '55000' } })
  type('Takes effect', '2026-04-01')
  click('Save change')

  await waitFor(() =>
    expect(sent('POST', '/employees/7/salaries')?.body).toMatchObject({
      annualAmount: '55000',
      effectiveDate: '2026-04-01',
      reason: 'MERIT',
    }),
  )
})

test('an incomplete form is not sent, and says what is missing', async () => {
  open('/register')
  type('Password', 'short')
  type('Confirm password', 'different')
  click('Request access')

  expect(screen.getByText('Enter your name.')).toBeTruthy()
  expect(screen.getByText('Use at least 10 characters.')).toBeTruthy()
  expect(screen.getByText('The passwords do not match.')).toBeTruthy()
  expect(await screen.findByText('Check the highlighted fields.')).toBeTruthy()
  expect(document.activeElement).toBe(screen.getByLabelText('Full name'))
  expect(sent('POST', '/auth/register')).toBeUndefined()

  type('Full name', 'Asha Rao')
  expect(screen.queryByText('Enter your name.')).toBeNull()
  expect(screen.getByText('Use at least 10 characters.')).toBeTruthy()
})

test('signing out asks first', async () => {
  open('/dashboard', asha)
  click('Sign out')
  fireEvent.click(await screen.findByRole('button', { name: 'Cancel' }))
  await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
  expect(sessionStorage.length).toBe(1)

  click('Sign out')
  const dialog = await screen.findByRole('dialog')
  fireEvent.click(within(dialog).getByRole('button', { name: 'Sign out' }))

  expect(await screen.findByLabelText('Password')).toBeTruthy()
  expect(await screen.findByText('Signed out')).toBeTruthy()
  expect(sessionStorage.length).toBe(0)
})

test('a failed save is announced', async () => {
  replies['GET /users'] = { body: [admin, { ...asha, status: 'PENDING' }] }
  replies['PUT /users/2/access'] = { status: 500, body: {} }
  open('/access', admin)
  fireEvent.click(await screen.findByRole('button', { name: 'Approve Asha Rao' }))

  expect(await screen.findByText('Something went wrong. Try again in a moment.')).toBeTruthy()
})
