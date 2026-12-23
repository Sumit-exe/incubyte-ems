import { expect, test } from 'vitest'
import { monthsBefore, problemWith } from './period'

test('goes back whole months, and stays in a shorter month', () => {
  expect(monthsBefore('2026-06-30', 12)).toBe('2025-06-30')
  expect(monthsBefore('2026-03-31', 1)).toBe('2026-02-28')
  expect(monthsBefore('2024-02-29', 12)).toBe('2023-02-28')
  expect(monthsBefore('2026-01-15', 6)).toBe('2025-07-15')
})

test('explains a period that cannot be shown', () => {
  const now = '2026-06-30'
  expect(problemWith({ from: '2026-01-01', to: '2026-06-30' }, now)).toBeUndefined()
  expect(problemWith({ from: '2016-06-30', to: '2026-06-30' }, now)).toBeUndefined()
  expect(problemWith({ from: '', to: '2026-06-30' }, now)).toBe('Choose both dates.')
  expect(problemWith({ from: '2026-01-01', to: '2026-07-01' }, now)).toContain('future')
  expect(problemWith({ from: '2026-06-30', to: '2026-06-30' }, now)).toContain('before')
  expect(problemWith({ from: '0002-01-01', to: '2026-06-30' }, now)).toContain('10 years')
})
