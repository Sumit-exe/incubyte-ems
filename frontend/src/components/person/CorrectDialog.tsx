import { SelectField, TextField } from '@/components/Field'
import { api } from '@/lib/api'
import type { FormValues } from '@/lib/api'
import { date, toOptions } from '@/lib/format'
import { notify } from '@/lib/notify'
import type { Employee, SalaryEntry } from '@/lib/types'
import { useForm } from '@/lib/useForm'
import { useReference } from '@/lib/useReference'
import { useSave } from '@/lib/useSave'
import { correctionRules } from '@/lib/validation'
import { FormButtons, FormDialog } from './FormDialog'

/** Fixes one entry. The mistake stays in the history, crossed out. */
export function CorrectDialog({
  person,
  entry,
  onClose,
}: {
  person: Employee
  entry: SalaryEntry
  onClose: () => void
}) {
  const { currencies } = useReference()
  const save = useSave(
    (values: FormValues) =>
      api.changeSalary(String(person.id), {
        ...values,
        effectiveDate: entry.effectiveDate,
        reason: 'CORRECTION',
      }),
    () => {
      notify.success(`Salary from ${date(entry.effectiveDate)} corrected`)
      onClose()
    },
  )
  const { errors, formProps } = useForm(correctionRules(entry), save.mutate)

  return (
    <FormDialog
      title={`Correct the salary from ${date(entry.effectiveDate)}`}
      text="Use this when the wrong amount was entered. The old amount stays in the history, crossed out."
      onClose={onClose}
    >
      <form className="grid gap-4" {...formProps}>
        <div className="grid gap-4 sm:grid-cols-2">
          <TextField
            label="Correct yearly salary"
            name="annualAmount"
            type="number"
            min="0"
            step="0.01"
            autoFocus
            defaultValue={entry.annualAmount}
            errors={errors}
          />
          <SelectField
            label="Currency"
            name="currency"
            options={toOptions(currencies)}
            defaultValue={entry.currency}
            errors={errors}
          />
        </div>
        <FormButtons action="Save correction" saving={save.isPending} onCancel={onClose} />
      </form>
    </FormDialog>
  )
}
