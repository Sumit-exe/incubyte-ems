import { useId } from 'react'
import type { ComponentProps, ReactNode } from 'react'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select'

type Shared = { label: string; name: string; errors?: Record<string, string>; hint?: string }

export function TextField({ label, name, errors, hint, ...input }: Shared & ComponentProps<'input'>) {
  return (
    <Labelled label={label} error={errors?.[name]} hint={hint}>
      {(aria) => <Input name={name} {...aria} {...input} />}
    </Labelled>
  )
}

type Option = { value: string; label: string }

export function SelectField({
  label,
  name,
  errors,
  hint,
  options,
  placeholder,
  size: _size,
  ...select
}: Shared & ComponentProps<'select'> & { options: Option[]; placeholder?: string }) {
  return (
    <Labelled label={label} error={errors?.[name]} hint={hint}>
      {(aria) => (
        <NativeSelect name={name} className="w-full" {...aria} {...select}>
          {placeholder && <NativeSelectOption value="">{placeholder}</NativeSelectOption>}
          {options.map((option) => (
            <NativeSelectOption key={option.value} value={option.value}>
              {option.label}
            </NativeSelectOption>
          ))}
        </NativeSelect>
      )}
    </Labelled>
  )
}

type Aria = { id: string; 'aria-invalid'?: true; 'aria-describedby'?: string }

function Labelled({
  label,
  error,
  hint,
  children,
}: {
  label: string
  error?: string
  hint?: string
  children: (aria: Aria) => ReactNode
}) {
  const id = useId()
  const note = error ?? hint
  return (
    <div className="grid content-start gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      {children({
        id,
        'aria-invalid': error ? true : undefined,
        'aria-describedby': note ? `${id}-note` : undefined,
      })}
      {note && (
        <p id={`${id}-note`} className={error ? 'text-sm text-destructive' : 'text-sm text-muted-foreground'}>
          {note}
        </p>
      )}
    </div>
  )
}
