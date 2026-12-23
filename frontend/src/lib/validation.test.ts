import { expect, test } from 'vitest'
import { editRules, hireRules, registerRules, raiseRules, validate } from './validation'

const salary = { annualAmount: '50000', currency: 'USD', effectiveDate: '2024-05-01', reason: 'MERIT' }
const check = (changes: object, lastDay: string | null = null) =>
  Object.keys(validate(raiseRules('2024-01-10', lastDay, []), { ...salary, ...changes }))

test.each(['', '0', '-5', '1.234', '1e5', 'abc'])('rejects the salary "%s"', (annualAmount) => {
  expect(check({ annualAmount })).toEqual(['annualAmount'])
})

test.each(['1', '50000', '50000.5', '50000.25'])('accepts the salary "%s"', (annualAmount) => {
  expect(check({ annualAmount })).toEqual([])
})

test('a salary change must fall within the employment, first and last day included', () => {
  expect(check({ effectiveDate: '2024-01-09' })).toEqual(['effectiveDate'])
  expect(check({ effectiveDate: '2024-01-10' })).toEqual([])
  expect(check({ effectiveDate: '2024-06-30' }, '2024-06-30')).toEqual([])
  expect(check({ effectiveDate: '2024-07-01' }, '2024-06-30')).toEqual(['effectiveDate'])
})

test.each(['plain', 'a@b', 'a b@c.com', '@c.com'])('rejects the email "%s"', (email) => {
  expect(validate(registerRules, { email }).email).toBe('Enter a valid email address.')
})

test('every field needed to hire someone is required', () => {
  expect(Object.keys(validate(hireRules, {}))).toEqual(Object.keys(hireRules))
})

test('the last day is optional but cannot come before the hire date', () => {
  const lastDay = (terminationDate: string) => validate(editRules('2024-01-10'), { terminationDate }).terminationDate
  expect(lastDay('')).toBeUndefined()
  expect(lastDay('2024-01-10')).toBeUndefined()
  expect(lastDay('2024-01-09')).toBe('The last day cannot be before the hire date.')
})
