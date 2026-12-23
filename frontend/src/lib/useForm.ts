import { useState } from 'react'
import type { FormEvent } from 'react'
import { ApiError } from './api'
import type { FormValues } from './api'
import { notify } from './notify'
import { validate } from './validation'
import type { Errors, Rules, Values } from './validation'

type Submit = (values: FormValues, options: { onError: (error: Error) => void }) => void

const read = (form: HTMLFormElement) => Object.fromEntries(new FormData(form)) as Values

/**
 * Checks a form before sending it, and shows the server's messages the same way.
 * A message goes away as soon as its field is put right.
 */
export function useForm(rules: Rules, submit: Submit) {
  const [errors, setErrors] = useState<Errors>({})

  function show(form: HTMLFormElement, found: Errors) {
    setErrors(found)
    const first = Array.from(form.elements).find((element) => (element as HTMLInputElement).name in found)
    ;(first as HTMLElement | undefined)?.focus()
  }

  return {
    errors,
    /** For a field that is filled in by changing another one. */
    clearError: (name: string) => setErrors(({ [name]: _cleared, ...rest }) => rest),
    formProps: {
      noValidate: true, // our messages, not the browser's
      onSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()
        const form = event.currentTarget
        const values = read(form)
        const found = validate(rules, values)
        show(form, found)
        if (Object.keys(found).length > 0) {
          notify.checkFields()
          return
        }
        notify.clearProblems()
        // Empty inputs become null, so optional dates can be cleared.
        const body = Object.fromEntries(Object.entries(values).map(([name, value]) => [name, value || null]))
        submit(body, { onError: (error) => show(form, error instanceof ApiError ? error.fields : {}) })
      },
      onChange(event: FormEvent<HTMLFormElement>) {
        if (Object.keys(errors).length === 0) return
        const changed = (event.target as HTMLInputElement).name
        const found = validate(rules, read(event.currentTarget))
        setErrors((current) => {
          const next: Errors = {}
          for (const name of Object.keys(current)) {
            // Server messages stay until their own field changes.
            const message = found[name] ?? (name === changed ? undefined : current[name])
            if (message && (name !== 'confirmPassword' || found[name])) next[name] = message
          }
          return next
        })
      },
    },
  }
}
