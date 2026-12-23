import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select'

type Props = {
  label: string
  value: string
  options: { value: string; label: string }[]
  /** Text for no filter. Leave out when something must be chosen. */
  all?: string
  onChange: (value: string) => void
}

export function FilterSelect({ label, value, options, all, onChange }: Props) {
  return (
    <NativeSelect
      aria-label={label}
      className="max-md:w-full"
      value={value}
      onChange={(event) => onChange(event.target.value)}
    >
      {all && <NativeSelectOption value="">{all}</NativeSelectOption>}
      {options.map((option) => (
        <NativeSelectOption key={option.value} value={option.value}>
          {option.label}
        </NativeSelectOption>
      ))}
    </NativeSelect>
  )
}
