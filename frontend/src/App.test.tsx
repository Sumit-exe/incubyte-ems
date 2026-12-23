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

const hired = {
  id: 1,
  annualAmount: 45000,
  currency: 'GBP',
  effectiveDate: '2023-01-10',
  reason: 'HIRE',
  state: 'PAST',
  createdBy: 'hr.manager',
}
const raise = { ...hired, id: 2, annualAmount: 50000, effectiveDate: '2024-04-01', reason: 'MERIT', state: 'CURRENT' }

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
        byLevel: [],
        history: [],
        lastYear: { joined: 0, departed: 0, raises: 0 },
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
    'GET /employees/7/salaries': { body: [raise, hired] },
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
  localStorage.clear()
  document.documentElement.classList.remove('dark')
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
/** Opens a dropdown and picks an option by its text. */
async function choose(label: string, option: string) {
  fireEvent.click(await screen.findByLabelText(label))
  const item = within(await screen.findByRole('listbox')).getByText(option)
  fireEvent.pointerDown(item) // a click only counts when it also started on the option
  fireEvent.click(item)
  await waitFor(() => expect(screen.queryByRole('listbox')).toBeNull())
}

/** Opens a calendar and picks a day, given as year, month and the day's full name. */
async function pick(label: string, year: string, month: string, day: string) {
  fireEvent.click(await screen.findByLabelText(label))
  await choose('Year', year)
  await choose('Month', month)
  fireEvent.click(screen.getByLabelText(day))
  await waitFor(() => expect(screen.queryByRole('grid')).toBeNull())
}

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
  expect(await screen.findByText('Approve Asha Rao?')).toBeTruthy()
  expect(sent('PUT', '/users/2/access')).toBeUndefined()
  click('Approve')

  await waitFor(() => expect(sent('PUT', '/users/2/access')?.body).toEqual({ allowed: true }))
})

test.each([
  { status: 'ACTIVE', action: 'Remove access', allowed: false },
  { status: 'REVOKED', action: 'Give access', allowed: true },
  { status: 'PENDING', action: 'Decline', allowed: false },
])('$action asks first, and cancelling changes nothing', async ({ status, action, allowed }) => {
  replies['GET /users'] = { body: [admin, { ...asha, status }] }
  replies['PUT /users/2/access'] = { body: asha }
  open('/access', admin)

  fireEvent.click(await screen.findByRole('button', { name: `${action} Asha Rao` }))
  click('Cancel')
  await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
  expect(sent('PUT', '/users/2/access')).toBeUndefined()

  click(`${action} Asha Rao`)
  click(action)
  await waitFor(() => expect(sent('PUT', '/users/2/access')?.body).toEqual({ allowed }))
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
  await choose('Country', 'United Kingdom')
  type('Full name', 'Cara Lee')
  type('Employee code', 'E7')
  type('Email', 'cara@acme.example')
  type('Job title', 'Analyst')
  await choose('Department', 'Sales')
  await choose('Level', 'L2')
  await pick('Hire date', '2024', 'January', '10 Jan 2024')
  type('Starting yearly salary', '50000')
  click('Hire employee')

  expect(await screen.findByText('Another employee already has this code.')).toBeTruthy()
  expect(screen.getByLabelText('Employee code').getAttribute('aria-invalid')).toBe('true')
  expect(sent('POST', '/employees')?.body).toMatchObject({ currency: 'GBP', employeeCode: 'E7' })
})

const value = (label: string) => (screen.getByLabelText(label) as HTMLInputElement).value

test('a raise by percentage works out and sends the new salary', async () => {
  replies['POST /employees/7/salaries'] = { status: 201, body: [] }
  open('/employees/7', asha)
  fireEvent.click(await screen.findByRole('button', { name: 'Give raise' }))
  fireEvent.change(await screen.findByLabelText('Raise by (%)'), { target: { value: '10' } })
  expect(value('New yearly salary')).toBe('55000')
  await pick('Takes effect', '2026', 'April', '1 Apr 2026')
  click('Save raise')

  await waitFor(() =>
    expect(sent('POST', '/employees/7/salaries')?.body).toEqual({
      annualAmount: '55000',
      currency: 'GBP',
      effectiveDate: '2026-04-01',
      reason: 'MERIT',
    }),
  )
})

test('typing the new salary shows the percentage, unless the currency differs', async () => {
  open('/employees/7', asha)
  fireEvent.click(await screen.findByRole('button', { name: 'Give raise' }))
  fireEvent.change(await screen.findByLabelText('New yearly salary'), { target: { value: '60000' } })
  expect(value('Raise by (%)')).toBe('20')

  await choose('Currency', 'USD')
  expect(value('Raise by (%)')).toBe('')
  expect(value('New yearly salary')).toBe('60000')
})

test('a raise on a date that already has an entry is stopped, and the message clears', async () => {
  open('/employees/7', asha)
  fireEvent.click(await screen.findByRole('button', { name: 'Give raise' }))
  await pick('Takes effect', '2024', 'April', '1 Apr 2024')
  click('Save raise')
  expect(screen.getByText(/already an entry on this date/)).toBeTruthy()
  expect(screen.getByText('Enter the salary.')).toBeTruthy()

  type('Raise by (%)', '5')
  expect(screen.queryByText('Enter the salary.')).toBeNull()
  expect(sent('POST', '/employees/7/salaries')).toBeUndefined()
})

test('correcting an entry keeps its date', async () => {
  replies['POST /employees/7/salaries'] = { status: 201, body: [] }
  open('/employees/7', asha)
  fireEvent.click(await screen.findByRole('button', { name: 'Correct the salary from 10 Jan 2023' }))
  fireEvent.change(await screen.findByLabelText('Correct yearly salary'), { target: { value: '46000' } })
  click('Save correction')

  await waitFor(() =>
    expect(sent('POST', '/employees/7/salaries')?.body).toEqual({
      annualAmount: '46000',
      currency: 'GBP',
      effectiveDate: '2023-01-10',
      reason: 'CORRECTION',
    }),
  )
})

async function act(action: string) {
  fireEvent.click(await screen.findByRole('button', { name: 'Actions for Ben Hall' }))
  fireEvent.click(await screen.findByRole('menuitem', { name: action }))
}

test('someone can be marked as leaving from the directory', async () => {
  replies['PUT /employees/7'] = { body: { ...employee, terminationDate: '2026-06-30' } }
  open('/employees', asha)
  await act('Mark as leaving')
  await pick('Last day', '2026', 'June', '30 Jun 2026')
  click('Save last day')

  await waitFor(() =>
    expect(sent('PUT', '/employees/7')?.body).toMatchObject({ employeeCode: 'E7', terminationDate: '2026-06-30' }),
  )
})

test('leaving can be undone, and nobody who left is offered a raise', async () => {
  const left = { ...employee, active: false, terminationDate: '2024-06-30' }
  replies['GET /employees/7'] = { body: left }
  replies['PUT /employees/7'] = { body: employee }
  open('/employees/7', asha)
  await screen.findByText('Left')
  expect(screen.queryByRole('button', { name: 'Give raise' })).toBeNull()
  await act('Undo leaving')
  fireEvent.click(await screen.findByRole('button', { name: 'Undo leaving' }))

  await waitFor(() => expect(sent('PUT', '/employees/7')?.body).toMatchObject({ terminationDate: null }))
})

test('the directory sorts by column and moves between pages', async () => {
  replies['GET /employees'] = { body: { items: [employee], total: 10_000, page: 0, size: 25 } }
  open('/employees', asha)

  fireEvent.click(await screen.findByRole('button', { name: 'Page 400' }))
  await waitFor(() => expect(sent('GET', '/employees?page=399')).toBeTruthy())
  click('Hired')
  await waitFor(() => expect(sent('GET', '/employees?sort=hireDate')).toBeTruthy())
  click('Hired')
  await waitFor(() => expect(sent('GET', '/employees?sort=hireDate&descending=true')).toBeTruthy())
  expect(screen.getByRole('columnheader', { name: 'Hired' }).getAttribute('aria-sort')).toBe('descending')
})

test('clearing filters keeps the search', async () => {
  open('/employees?search=ben&country=GB', asha)
  await screen.findByText('Ben Hall')
  click('Clear filters')

  await waitFor(() => expect(sent('GET', '/employees?search=ben')).toBeTruthy())
  expect(value('Search employees')).toBe('ben')
})

function usePhone() {
  vi.stubGlobal('matchMedia', () => ({ matches: true, addEventListener: () => {}, removeEventListener: () => {} }))
}

test('on a phone the pages are in a menu', async () => {
  usePhone()
  open('/dashboard', admin)
  expect(screen.queryByRole('link', { name: 'Employees' })).toBeNull()
  click('Menu')
  fireEvent.click(await screen.findByRole('menuitem', { name: 'Employees' }))

  expect(await screen.findByRole('list', { name: 'Employees' })).toBeTruthy()
  expect(screen.queryByRole('table')).toBeNull()
})

test('on a phone filters open in a dialog, and can be removed one by one', async () => {
  usePhone()
  open('/employees', asha)
  await screen.findByText('Ben Hall')
  click('Filters')
  await choose('Country', 'United Kingdom')
  await choose('Sort', 'Newest first')
  await waitFor(() => expect(sent('GET', '/employees?country=GB&sort=hireDate&descending=true')).toBeTruthy())
  fireEvent.click(await screen.findByRole('button', { name: 'Show 1 person' }))

  await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
  click('Remove filter United Kingdom')
  await waitFor(() => expect(sent('GET', '/employees?sort=hireDate&descending=true')).toBeTruthy())
})

test('the footer links to the project', () => {
  open('/')
  expect(screen.getByRole('link', { name: 'LinkedIn' }).getAttribute('href')).toContain('linkedin.com/in/')
  expect(screen.getByRole('link', { name: 'GitHub project' }).getAttribute('href')).toContain('github.com')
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
  click('Approve')

  expect(await screen.findByText('Something went wrong. Try again in a moment.')).toBeTruthy()
})

test('exports everyone who matches the filters, and says so', async () => {
  replies['GET /employees/export'] = { body: 'excel' }
  const createObjectURL = vi.spyOn(URL, 'createObjectURL').mockReturnValue('blob:excel')
  const saved = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
  open('/employees?department=Sales&sort=hireDate', admin)
  await screen.findByText('Ben Hall')

  click('Export Excel')

  expect(await screen.findByText('Employees exported')).toBeTruthy()
  const call = calls.find((one) => one.path.startsWith('/employees/export'))
  expect(call).toMatchObject({ path: '/employees/export?department=Sales&sort=hireDate', token: 'Bearer saved-token' })
  expect(createObjectURL).toHaveBeenCalledOnce()
  expect((saved.mock.contexts[0] as HTMLAnchorElement).download).toMatch(/^employees-\d{4}-\d\d-\d\d\.xlsx$/)
  vi.restoreAllMocks()
})

test('dark mode can be switched on and is remembered', () => {
  open('/')
  click('Switch to dark mode')
  expect(document.documentElement.classList.contains('dark')).toBe(true)
  expect(localStorage.getItem('ems:theme')).toBe('dark')

  click('Switch to light mode')
  expect(document.documentElement.classList.contains('dark')).toBe(false)
})

function showFigures() {
  const group = { employees: 2, payrollUsd: 110_000, minUsd: 50_000, medianUsd: 55_000, maxUsd: 60_000 }
  replies['GET /insights/summary'] = {
    body: {
      totals: group,
      ratesAsOf: '2026-01-01',
      byCountry: [{ ...group, name: 'GB' }],
      byDepartment: [{ ...group, name: 'Sales' }],
      byLevel: [{ ...group, name: 'L2' }],
      history: [
        { date: '2025-06-30', employees: 1, payrollUsd: 100_000 },
        { date: '2025-12-30', employees: 1, payrollUsd: 104_000 },
        { date: '2026-06-30', employees: 2, payrollUsd: 110_000 },
      ],
      lastYear: { joined: 1, departed: 0, raises: 3 },
      recentChanges: [],
    },
  }
}

test('the dashboard shows growth, and the trend can be read without a mouse', async () => {
  showFigures()
  open('/dashboard', admin)

  expect(await screen.findByText('+10.0%')).toBeTruthy()
  expect(screen.getByText('1 joined, 0 left in 12 months')).toBeTruthy()
  const chart = screen.getByRole('slider', { name: 'Payroll over time' })
  expect(chart.getAttribute('aria-valuetext')).toBe('30 Jun 2026: $110,000, 2 people')
  fireEvent.keyDown(chart, { key: 'ArrowLeft' })
  expect(chart.getAttribute('aria-valuetext')).toBe('30 Dec 2025: $104,000, 1 person')

  click('Show table')
  expect(within(screen.getByRole('table', { name: 'Payroll over time' })).getAllByRole('row')).toHaveLength(4)
})

const role = { jobTitle: 'Analyst', level: 'L2', employees: 6, currency: 'GBP', minimum: 40000, median: 50000, maximum: 90000 }

test('typical pay shows the range for the chosen job title and country', async () => {
  replies['GET /insights/roles'] = { body: [role, { ...role, jobTitle: 'Designer', median: 61000 }] }
  open('/insights?country=GB&role=Designer', admin)

  expect(await screen.findByText('Designer, United Kingdom')).toBeTruthy()
  expect(screen.getByText('£40,000 to £90,000')).toBeTruthy()
  expect(sent('GET', '/insights/roles?country=GB')).toBeTruthy()

  click('Analyst')
  expect(await screen.findByText('Analyst, United Kingdom')).toBeTruthy()
})

test('people far from their peers can be narrowed to one side, and open their own page', async () => {
  const outlier = {
    ...employee,
    employeeId: 7,
    peerMedian: 80000,
    peers: 12,
    differencePercent: -37.5,
  }
  replies['GET /insights/outliers'] = { body: { items: [outlier], total: 1, page: 0, size: 25 } }
  open('/insights/peers', admin)

  expect(await screen.findByText('37.5% below')).toBeTruthy()
  expect(screen.getByText('£80,000')).toBeTruthy()
  expect(screen.getByRole('link', { name: 'Ben Hall' }).getAttribute('href')).toBe('/employees/7')

  await choose('Compared with peers', 'Paid below peers')
  await waitFor(() => expect(sent('GET', '/insights/outliers?position=BELOW')).toBeTruthy())
})

test('the list of unchanged salaries says so when it is empty', async () => {
  replies['GET /insights/unchanged'] = { body: { items: [], total: 0, page: 0, size: 25 } }
  open('/insights/unchanged', admin)

  expect(await screen.findByText('Everyone has had a salary change in the last 18 months.')).toBeTruthy()
})

test('a page that cannot be shown says so, and the rest still works', async () => {
  vi.spyOn(console, 'error').mockImplementation(() => {}) // React reports the crash as well
  const totals = { employees: 2, payrollUsd: 110_000, medianUsd: 55_000 }
  // What an API from before the payroll trend answers.
  replies['GET /insights/summary'] = { body: { totals, ratesAsOf: '2026-01-01', byCountry: [], byDepartment: [], recentChanges: [] } }
  open('/dashboard', admin)

  expect(await screen.findByText('This page could not be shown')).toBeTruthy()
  fireEvent.click(screen.getByRole('link', { name: 'Employees' }))
  expect(await screen.findByText('Ben Hall')).toBeTruthy()
  vi.restoreAllMocks()
})

test('the payroll trend can show another period', async () => {
  showFigures()
  replies['GET /insights/payroll'] = {
    body: [
      { date: '2024-01-15', employees: 5, payrollUsd: 70_000 },
      { date: '2024-02-15', employees: 5, payrollUsd: 71_000 },
    ],
  }
  open('/dashboard', admin)
  await screen.findByLabelText('Period')
  expect(calls.some((call) => call.path.startsWith('/insights/payroll'))).toBe(false) // came with the dashboard

  await choose('Period', 'Custom dates')
  await pick('To', '2024', 'February', '15 Feb 2024')
  expect(screen.getByText('The start date must be before the end date.')).toBeTruthy()
  expect(calls.some((call) => call.path.includes('2024-02-15'))).toBe(false)

  await pick('From', '2024', 'January', '15 Jan 2024')
  await waitFor(() => expect(sent('GET', '/insights/payroll?from=2024-01-15&to=2024-02-15')).toBeTruthy())
  await waitFor(() =>
    expect(screen.getByRole('slider').getAttribute('aria-valuetext')).toBe('15 Feb 2024: $71,000, 5 people'),
  )
})

test('a dashboard figure explains itself, and each country shows its share', async () => {
  showFigures()
  open('/dashboard', admin)

  fireEvent.click(await screen.findByRole('button', { name: 'About Payroll by country' }))
  expect(await screen.findByText(/All countries together make 100%/)).toBeTruthy()
  expect(screen.getAllByText('$110K a year for 2 people')).toHaveLength(2)

  click('Show details: Payroll by country')
  const row = within(screen.getByRole('table', { name: 'Payroll by country' })).getAllByRole('row')[1]
  expect(row.textContent).toBe('United Kingdom2$110K$50K$55K$60K')
})

test('people can change their own name', async () => {
  replies['GET /profile'] = { body: asha }
  replies['PUT /profile'] = { body: { ...asha, fullName: 'Asha Iyer' } }
  open('/dashboard', asha)
  fireEvent.click(await screen.findByRole('link', { name: 'Asha Rao' }))
  expect(await screen.findByText('Team member')).toBeTruthy()

  type('Full name', ' ')
  click('Save name')
  expect(await screen.findByText('Enter your name.')).toBeTruthy()

  type('Full name', 'Asha Iyer')
  click('Save name')
  expect(await screen.findByRole('link', { name: 'Asha Iyer' })).toBeTruthy()
  expect(sent('PUT', '/profile')?.body).toEqual({ fullName: 'Asha Iyer' })
})

test('a reviewer signs in with the demo account in one click', async () => {
  replies['POST /auth/login'] = { body: { token: 'new-token', user: admin } }
  open('/login')
  click('Sign in with the demo account')

  expect(await screen.findByText('No employees yet')).toBeTruthy()
  expect(sent('POST', '/auth/login')?.body).toEqual({ username: 'hr.manager', password: 'Admin@1234' })
})

test('a date can be chosen with the keyboard, and removed again', async () => {
  replies['PUT /employees/7'] = { body: employee }
  replies['GET /employees/7'] = { body: { ...employee, terminationDate: '2026-02-27' } }
  open('/employees/7/edit', asha)
  fireEvent.click(await screen.findByLabelText('Last day'))
  const grid = await screen.findByRole('grid')
  fireEvent.keyDown(grid, { key: 'ArrowRight' })
  fireEvent.keyDown(grid, { key: 'ArrowRight' })
  expect(document.activeElement?.getAttribute('aria-label')).toBe('1 Mar 2026')
  fireEvent.keyDown(grid, { key: 'PageUp' })
  fireEvent.click(document.activeElement!)
  await waitFor(() => expect(screen.getByLabelText('Last day').textContent).toBe('1 Feb 2026'))

  fireEvent.click(screen.getByLabelText('Last day'))
  fireEvent.click(await screen.findByRole('button', { name: 'Clear date' }))
  click('Save changes')
  await waitFor(() => expect(sent('PUT', '/employees/7')?.body).toMatchObject({ terminationDate: null, level: 'L2' }))
})
