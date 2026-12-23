import { useId, useRef, useState } from 'react'
import type { ComponentProps, ReactNode, Ref } from 'react'
import { DatePicker } from '@/components/ui/date-picker'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import type { Option } from '@/components/ui/select'

type Shared = { label: string; name: string; errors?: Record<string, string>; hint?: string }

export function TextField({ label, name, errors, hint, ...input }: Shared & ComponentProps<'input'>) {
  return (
    <Labelled label={label} error={errors?.[name]} hint={hint}>
      {(aria) => <Input name={name} {...aria} {...input} />}
    </Labelled>
  )
}

/** Either keeps its own value, from `defaultValue`, or shows the `value` it is given. */
type Picked = { value?: string; defaultValue?: string; onChange?: (value: string) => void }

export function SelectField({
  label,
  name,
  errors,
  hint,
  options,
  placeholder,
  ...picked
}: Shared & Picked & { options: Option[]; placeholder?: string }) {
  return (
    <Labelled label={label} error={errors?.[name]} hint={hint}>
      {(aria) => (
        <FormValue name={name} {...picked}>
          {(control) => (
            <Select className="w-full" options={options} placeholder={placeholder} {...control} {...aria} />
          )}
        </FormValue>
      )}
    </Labelled>
  )
}

export function DateField({ label, name, errors, hint, clearable, ...picked }: Shared & Picked & { clearable?: boolean }) {
  return (
    <Labelled label={label} error={errors?.[name]} hint={hint}>
      {(aria) => (
        <FormValue name={name} {...picked}>
          {(control) => <DatePicker className="w-full" clearable={clearable} {...control} {...aria} />}
        </FormValue>
      )}
    </Labelled>
  )
}

type Control = { value: string; onChange: (value: string) => void; triggerRef: Ref<HTMLButtonElement> }

/**
 * Lets a dropdown or calendar, which are buttons, take part in a form like an input. A choice goes
 * through a hidden input, so the form reads it and hears about the change in the usual way.
 */
function FormValue({
  name,
  value,
  defaultValue = '',
  onChange,
  children,
}: Picked & { name: string; children: (control: Control) => ReactNode }) {
  const [own, setOwn] = useState(defaultValue)
  const input = useRef<HTMLInputElement>(null)
  const trigger = useRef<HTMLButtonElement>(null)
  const shown = value ?? own

  function choose(next: string) {
    if (!input.current) return
    // React ignores a value set directly, so this uses the browser's own setter.
    Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value')?.set?.call(input.current, next)
    input.current.dispatchEvent(new Event('input', { bubbles: true }))
  }

  return (
    <div className="relative grid">
      <input
        ref={input}
        name={name}
        value={shown}
        onChange={(event) => {
          setOwn(event.target.value)
          onChange?.(event.target.value)
        }}
        onFocus={() => trigger.current?.focus()} // the form focuses the first field that needs attention
        tabIndex={-1}
        aria-hidden
        className="pointer-events-none absolute inset-0 -z-10 opacity-0"
      />
      {children({ value: shown, onChange: choose, triggerRef: trigger })}
    </div>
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
