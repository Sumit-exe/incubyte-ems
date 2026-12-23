import { useQuery } from '@tanstack/react-query'
import { api } from './api'
import type { Reference } from './types'

const EMPTY: Reference = { countries: [], currencies: [], departments: [], levels: [] }

/** Choices for forms and filters. They change only when the API is redeployed. */
export function useReference() {
  const { data = EMPTY } = useQuery({ queryKey: ['reference'], queryFn: api.reference, staleTime: Infinity })
  return {
    ...data,
    countryName: (code: string) => data.countries.find((country) => country.code === code)?.name ?? code,
    countryOptions: data.countries.map((country) => ({ value: country.code, label: country.name })),
  }
}
