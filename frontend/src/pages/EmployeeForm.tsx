import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import { toast } from 'sonner'
import { SelectField, TextField } from '@/components/Field'
import { Problem } from '@/components/Problem'
import { LinkButton } from '@/components/LinkButton'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { api, ApiError, formValues } from '@/lib/api'
import type { FormValues } from '@/lib/api'
import { toOptions } from '@/lib/format'
import type { Employee } from '@/lib/types'
import { useReference } from '@/lib/useReference'

export function AddEmployee() {
  return <EmployeeForm />
}

export function EditEmployee() {
  const { id = '' } = useParams()
  const employee = useQuery({ queryKey: ['employee', id], queryFn: () => api.employee(id) })
  if (employee.error) return <Problem error={employee.error} />
  if (!employee.data) return <Skeleton className="h-96" />
  return <EmployeeForm employee={employee.data} />
}

function EmployeeForm({ employee }: { employee?: Employee }) {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { countries, countryOptions, currencies, departments, levels } = useReference()
  const [currency, setCurrency] = useState('')

  const save = useMutation({
    mutationFn: (values: FormValues) =>
      employee ? api.updateEmployee(String(employee.id), values) : api.hire(values),
    onSuccess: async (saved) => {
      await queryClient.invalidateQueries()
      toast.success(employee ? 'Changes saved' : `${saved.fullName} added`)
      navigate(`/employees/${saved.id}`)
    },
  })
  const errors = save.error instanceof ApiError ? save.error.fields : {}

  // The choices must be there first, or a saved value would not be selected.
  if (countries.length === 0) return <Skeleton className="h-96" />

  return (
    <div className="mx-auto max-w-2xl">
      <h1 className="text-2xl font-semibold">{employee ? `Edit ${employee.fullName}` : 'Add employee'}</h1>
      <form
        noValidate
        className="mt-6 grid gap-6 rounded-xl border bg-background p-6"
        onSubmit={(event) => {
          event.preventDefault()
          save.mutate(formValues(event.currentTarget))
        }}
      >
        <Problem error={save.error} />
        <div className="grid gap-4 sm:grid-cols-2">
          <TextField label="Full name" name="fullName" defaultValue={employee?.fullName} errors={errors} />
          <TextField label="Employee code" name="employeeCode" defaultValue={employee?.employeeCode} errors={errors} />
          <TextField label="Email" name="email" type="email" defaultValue={employee?.email} errors={errors} />
          <TextField label="Job title" name="jobTitle" defaultValue={employee?.jobTitle} errors={errors} />
          <SelectField
            label="Department"
            name="department"
            placeholder="Choose…"
            options={toOptions(departments)}
            defaultValue={employee?.department}
            errors={errors}
          />
          <SelectField
            label="Level"
            name="level"
            placeholder="Choose…"
            options={toOptions(levels)}
            defaultValue={employee?.level}
            errors={errors}
          />
          <SelectField
            label="Country"
            name="countryCode"
            placeholder="Choose…"
            options={countryOptions}
            defaultValue={employee?.countryCode}
            onChange={(event) =>
              setCurrency(countries.find((country) => country.code === event.target.value)?.currency ?? '')
            }
            errors={errors}
          />
          {employee ? (
            <TextField
              label="Last day"
              name="terminationDate"
              type="date"
              defaultValue={employee.terminationDate ?? ''}
              hint="Leave empty unless they are leaving."
              errors={errors}
            />
          ) : (
            <TextField label="Hire date" name="hireDate" type="date" errors={errors} />
          )}
          {!employee && (
            <>
              <TextField
                label="Starting yearly salary"
                name="annualAmount"
                type="number"
                min="0"
                step="0.01"
                hint="Before tax, for a full-time year."
                errors={errors}
              />
              <SelectField
                label="Currency"
                name="currency"
                placeholder="Choose…"
                options={toOptions(currencies)}
                value={currency}
                onChange={(event) => setCurrency(event.target.value)}
                errors={errors}
              />
            </>
          )}
        </div>
        <div className="flex justify-end gap-2">
          <LinkButton
            to={employee ? `/employees/${employee.id}` : '/employees'}
            variant="outline">
            Cancel
          </LinkButton>
          <Button type="submit" disabled={save.isPending}>
            {save.isPending ? 'Saving…' : employee ? 'Save changes' : 'Add employee'}
          </Button>
        </div>
      </form>
    </div>
  )
}
