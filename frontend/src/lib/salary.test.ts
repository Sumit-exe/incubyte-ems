import { expect, test } from 'vitest'
import { pagesToShow } from './pages'
import { changeFromPrevious, percentBetween, raisedBy, salaryOn } from './salary'
import type { SalaryEntry } from './types'

const entry = (id: number, effectiveDate: string, annualAmount: number, more: Partial<SalaryEntry> = {}) =>
  ({ id, effectiveDate, annualAmount, currency: 'USD', reason: 'MERIT', state: 'PAST', createdBy: 'hr', ...more }) as SalaryEntry

// Newest first, as the API sends it.
const hired = entry(1, '2023-01-10', 50_000)
const mistake = entry(2, '2024-04-01', 500_000, { state: 'REPLACED' })
const corrected = entry(3, '2024-04-01', 55_000, { state: 'CURRENT' })
const planned = entry(4, '2999-01-01', 60_000, { state: 'SCHEDULED' })
const history = [planned, corrected, mistake, hired]

test('the salary on a date ignores corrected mistakes and later entries', () => {
  expect(salaryOn(history, '2024-03-31')).toBe(hired)
  expect(salaryOn(history, '2024-04-01')).toBe(corrected)
  expect(salaryOn(history, '2999-01-01')).toBe(planned)
  expect(salaryOn(history, '2020-01-01')).toBeUndefined()
})

test('a percentage and an amount convert into each other, to the cent', () => {
  expect(raisedBy(102_000, '5')).toBe('107100')
  expect(raisedBy(33_333.33, '3.5')).toBe('34500')
  expect(raisedBy(50_000, '-10')).toBe('45000')
  expect(percentBetween(50_000, '55000')).toBe('10')
  expect(percentBetween(30_000, '31000')).toBe('3.33')
})

test('an unfinished number converts to nothing', () => {
  expect(raisedBy(50_000, '')).toBe('')
  expect(raisedBy(50_000, '-')).toBe('')
  expect(percentBetween(50_000, ' ')).toBe('')
})

test('each entry is compared with the one it followed', () => {
  expect(changeFromPrevious(history, corrected)).toBeCloseTo(10)
  expect(changeFromPrevious(history, mistake)).toBeUndefined()
  expect(changeFromPrevious(history, hired)).toBeUndefined()
  const moved = entry(5, '2025-01-01', 40_000, { currency: 'EUR' })
  expect(changeFromPrevious([moved, ...history], moved)).toBeUndefined()
})

test.each([
  [0, 0, [0]],
  [1, 2, [0, 1, 2]],
  [0, 399, [0, 1, 2, 3, 4, 'gap', 399]],
  [3, 399, [0, 1, 2, 3, 4, 'gap', 399]],
  [200, 399, [0, 'gap', 199, 200, 201, 'gap', 399]],
  [399, 399, [0, 'gap', 395, 396, 397, 398, 399]],
])('page %i of %i offers nearby pages and both ends', (current, last, expected) => {
  expect(pagesToShow(current, last)).toEqual(expected)
})
