import type { FormValues } from './api'
import { date } from './format'
import { today } from './salary'
import type { Employee } from './types'

/** Worth pointing out about someone, or undefined for an ordinary active employee. */
export function statusOf(person: Employee) {
  if (!person.active) return 'Left'
  if (person.terminationDate) return `Leaving ${date(person.terminationDate)}`
  if (person.hireDate > today()) return `Starts ${date(person.hireDate)}`
}

export function employedText({ hireDate, terminationDate }: Employee) {
  if (terminationDate) return `${date(hireDate)} to ${date(terminationDate)}`
  return hireDate > today() ? `From ${date(hireDate)}` : `${date(hireDate)} to present`
}

/** The API replaces the whole record, so everything else is sent back as it was. */
export function withLastDay(person: Employee, terminationDate: string | null): FormValues {
  const { employeeCode, fullName, email, countryCode, department, jobTitle, level } = person
  return { employeeCode, fullName, email, countryCode, department, jobTitle, level, terminationDate }
}
