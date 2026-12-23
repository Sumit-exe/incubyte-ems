import { Select } from '@/components/ui/select'
import type { Option } from '@/components/ui/select'

type Props = {
  label: string
  value: string
  options: Option[]
  /** Text for no filter. Leave out when something must be chosen. */
  all?: string
  onChange: (value: string) => void
}

export function FilterSelect({ label, all, options, ...select }: Props) {
  return (
    <Select
      aria-label={label}
      className="max-md:w-full"
      options={all ? [{ value: '', label: all }, ...options] : options}
      {...select}
    />
  )
}
