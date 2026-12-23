import { TextField } from '@/components/Field'
import { api } from '@/lib/api'
import type { FormValues } from '@/lib/api'
import { date } from '@/lib/format'
import { notify } from '@/lib/notify'
import { withLastDay } from '@/lib/person'
import type { Employee } from '@/lib/types'
import { useForm } from '@/lib/useForm'
import { useSave } from '@/lib/useSave'
import { leaveRules } from '@/lib/validation'
import { FormButtons, FormDialog } from './FormDialog'

export function LeaveDialog({ person, onClose }: { person: Employee; onClose: () => void }) {
  const save = useSave(
    ({ terminationDate }: FormValues) => api.updateEmployee(String(person.id), withLastDay(person, terminationDate)),
    (saved) => {
      notify.success(`Last day for ${saved.fullName} set to ${date(saved.terminationDate!)}`)
      onClose()
    },
  )
  const { errors, formProps } = useForm(leaveRules(person.hireDate), save.mutate)

  return (
    <FormDialog
      title={`${person.fullName} is leaving`}
      text="Their record and salary history are kept, and this can be undone. After the last day they no longer count towards payroll."
      onClose={onClose}
    >
      <form className="grid gap-4" {...formProps}>
        <TextField label="Last day" name="terminationDate" type="date" autoFocus errors={errors} />
        <FormButtons action="Save last day" saving={save.isPending} onCancel={onClose} />
      </form>
    </FormDialog>
  )
}
