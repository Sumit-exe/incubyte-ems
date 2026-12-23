export type Values = Record<string, string>
export type Errors = Record<string, string>

/** Returns a message for the person, or undefined when the value is fine. */
type Rule = (value: string, values: Values) => string | undefined
export type Rules = Record<string, Rule>

// These repeat the server's checks to answer faster. The server still decides.
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const AMOUNT = /^\d{1,12}(\.\d{1,2})?$/

/** Runs rules in order and reports the first problem. */
const all =
  (...rules: Rule[]): Rule =>
  (value, values) => {
    for (const rule of rules) {
      const message = rule(value, values)
      if (message) return message
    }
  }

const required =
  (message: string): Rule =>
  (value) =>
    value.trim() ? undefined : message

const atMost =
  (length: number): Rule =>
  (value) =>
    value.length > length ? `Use at most ${length} characters.` : undefined

const email: Rule = all(
  required('Enter an email.'),
  (value) => (EMAIL.test(value.trim()) ? undefined : 'Enter a valid email address.'),
  atMost(254),
)

const amount: Rule = all(
  required('Enter the salary.'),
  (value) => (AMOUNT.test(value) ? undefined : 'Enter a positive amount with at most two decimal places.'),
  (value) => (Number(value) > 0 ? undefined : 'Salary must be more than zero.'),
)

export const loginRules: Rules = {
  username: required('Enter your email or username.'),
  password: required('Enter your password.'),
}

export const registerRules: Rules = {
  fullName: all(required('Enter your name.'), atMost(200)),
  email,
  password: all(required('Choose a password.'), (value) =>
    value.length < 10 ? 'Use at least 10 characters.' : undefined,
  ),
  confirmPassword: all(required('Enter the password again.'), (value, values) =>
    value === values.password ? undefined : 'The passwords do not match.',
  ),
}

export const profileRules: Rules = { fullName: registerRules.fullName }

const detailRules: Rules = {
  fullName: all(required('Enter a name.'), atMost(200)),
  employeeCode: all(required('Enter an employee code.'), atMost(20)),
  email,
  jobTitle: all(required('Enter a job title.'), atMost(100)),
  department: required('Choose a department.'),
  level: required('Choose a level.'),
  countryCode: required('Choose a country.'),
}

export const hireRules: Rules = {
  ...detailRules,
  hireDate: required('Enter the hire date.'),
  annualAmount: amount,
  currency: required('Choose a currency.'),
}

/** Dates are yyyy-mm-dd, so comparing them as text compares them in time. */
export const editRules = (hireDate: string): Rules => ({
  ...detailRules,
  terminationDate: (value) =>
    value && value < hireDate ? 'The last day cannot be before the hire date.' : undefined,
})

/** @param datesTaken dates that already have a salary entry, which only a correction may reuse */
export const raiseRules = (hireDate: string, lastDay: string | null, datesTaken: string[]): Rules => ({
  annualAmount: amount,
  currency: required('Choose a currency.'),
  effectiveDate: all(
    required('Enter the date it takes effect.'),
    (value) =>
      value < hireDate || (lastDay && value > lastDay)
        ? "The date must fall within the person's employment."
        : undefined,
    (value) =>
      datesTaken.includes(value) ? 'There is already an entry on this date. Correct that one instead.' : undefined,
  ),
  reason: required('Choose a reason.'),
})

export const correctionRules = (recorded: { annualAmount: number; currency: string }): Rules => ({
  annualAmount: all(amount, (value, values) =>
    Number(value) === recorded.annualAmount && values.currency === recorded.currency
      ? 'This is already the recorded salary.'
      : undefined,
  ),
  currency: required('Choose a currency.'),
})

export const leaveRules = (hireDate: string): Rules => ({
  terminationDate: all(required('Enter the last day.'), (value) =>
    value < hireDate ? 'The last day cannot be before the hire date.' : undefined,
  ),
})

export function validate(rules: Rules, values: Values): Errors {
  const errors: Errors = {}
  for (const [name, rule] of Object.entries(rules)) {
    const message = rule(values[name] ?? '', values)
    if (message) errors[name] = message
  }
  return errors
}
