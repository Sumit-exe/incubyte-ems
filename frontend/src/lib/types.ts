export type User = {
  id: number
  username: string
  fullName: string
  role: 'ADMIN' | 'USER'
  status: 'PENDING' | 'ACTIVE' | 'REVOKED'
  createdAt: string
}

export type Employee = {
  id: number
  employeeCode: string
  fullName: string
  email: string
  countryCode: string
  department: string
  jobTitle: string
  level: string
  hireDate: string
  terminationDate: string | null
  active: boolean
  annualAmount: number | null
  currency: string | null
}

export type Page<T> = { items: T[]; total: number; page: number; size: number }

export type SalaryReason = 'HIRE' | 'MERIT' | 'PROMOTION' | 'MARKET_ADJUSTMENT' | 'CORRECTION'

export type SalaryEntry = {
  id: number
  annualAmount: number
  currency: string
  effectiveDate: string
  reason: SalaryReason
  state: 'CURRENT' | 'SCHEDULED' | 'REPLACED' | 'PAST'
  createdBy: string | null
}

export type Reference = {
  countries: { code: string; name: string; currency: string }[]
  currencies: string[]
  departments: string[]
  levels: string[]
}

export type PayGroup = {
  name: string
  employees: number
  payrollUsd: number
  minUsd: number
  medianUsd: number
  maxUsd: number
}

/** Pay today for one job title and level in one country. */
export type RolePay = {
  jobTitle: string
  level: string
  employees: number
  currency: string
  minimum: number
  median: number
  maximum: number
}

type Listed = {
  employeeId: number
  employeeCode: string
  fullName: string
  countryCode: string
  department: string
  jobTitle: string
  level: string
  annualAmount: number
  currency: string
}

/** Someone paid far from the people doing the same job. The median is in their own currency. */
export type PayOutlier = Listed & { peerMedian: number; peers: number; differencePercent: number }

export type UnchangedPay = Listed & { unchangedSince: string }

export type PayrollPoint = { date: string; employees: number; payrollUsd: number }

export type Summary = {
  totals: { employees: number; payrollUsd: number; medianUsd: number | null }
  ratesAsOf: string
  byCountry: PayGroup[]
  byDepartment: PayGroup[]
  byLevel: PayGroup[]
  /** The same day in each of the last twelve months, ending today. */
  history: PayrollPoint[]
  lastYear: { joined: number; departed: number; raises: number }
  recentChanges: {
    employeeId: number
    fullName: string
    reason: SalaryReason
    annualAmount: number
    currency: string
    effectiveDate: string
  }[]
}
