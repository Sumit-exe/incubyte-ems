import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useParams } from 'react-router'
import { toast } from 'sonner'
import { SelectField, TextField } from '@/components/Field'
import { Problem } from '@/components/Problem'
import { Badge } from '@/components/ui/badge'
import { LinkButton } from '@/components/LinkButton'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Skeleton } from '@/components/ui/skeleton'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { api, ApiError, formValues } from '@/lib/api'
import type { FormValues } from '@/lib/api'
import { date, money, REASONS, toOptions } from '@/lib/format'
import type { Employee, SalaryEntry } from '@/lib/types'
import { useReference } from '@/lib/useReference'

const STATES: Record<SalaryEntry['state'], string> = {
  CURRENT: 'Current',
  SCHEDULED: 'Scheduled',
  REPLACED: 'Corrected',
  PAST: '',
}

export function EmployeePage() {
  const { id = '' } = useParams()
  const { countryName } = useReference()
  const [changing, setChanging] = useState(false)
  const employee = useQuery({ queryKey: ['employee', id], queryFn: () => api.employee(id) })
  const salaries = useQuery({ queryKey: ['salaries', id], queryFn: () => api.salaries(id) })

  if (employee.error) return <Problem error={employee.error} />
  if (!employee.data) return <Skeleton className="h-96" />
  const person = employee.data

  return (
    <div className="grid grid-cols-1 gap-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="flex items-center gap-3 text-2xl font-semibold">
            {person.fullName}
            {!person.active && <Badge variant="secondary">Left</Badge>}
          </h1>
          <p className="mt-1 text-muted-foreground">
            {person.jobTitle}, {person.level} · {person.department} · {countryName(person.countryCode)}
          </p>
        </div>
        <LinkButton to={`/employees/${id}/edit`} variant="outline">
          Edit details
        </LinkButton>
      </div>

      <dl className="grid gap-x-8 gap-y-4 rounded-xl border bg-background p-6 sm:grid-cols-2 lg:grid-cols-4">
        <Detail label="Yearly salary today">
          {person.annualAmount !== null && person.currency
            ? money(person.annualAmount, person.currency)
            : 'Not started yet'}
        </Detail>
        <Detail label="Employee code">{person.employeeCode}</Detail>
        <Detail label="Email">{person.email}</Detail>
        <Detail label="Employed">
          {date(person.hireDate)}
          {person.terminationDate ? ` to ${date(person.terminationDate)}` : ' to present'}
        </Detail>
      </dl>

      <section>
        <div className="mb-3 flex items-center justify-between gap-4">
          <h2 className="text-lg font-semibold">Salary history</h2>
          <Button onClick={() => setChanging(true)}>Change salary</Button>
        </div>
        <Problem error={salaries.error} />
        <div className="rounded-xl border bg-background">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>From</TableHead>
                <TableHead>Reason</TableHead>
                <TableHead>Changed by</TableHead>
                <TableHead className="text-right">Yearly salary</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {salaries.data?.map((entry) => (
                <TableRow key={entry.id} className={entry.state === 'REPLACED' ? 'text-muted-foreground' : ''}>
                  <TableCell>
                    {date(entry.effectiveDate)}{' '}
                    {STATES[entry.state] && (
                      <Badge variant={entry.state === 'CURRENT' ? 'default' : 'secondary'}>{STATES[entry.state]}</Badge>
                    )}
                  </TableCell>
                  <TableCell>{REASONS[entry.reason]}</TableCell>
                  <TableCell>{entry.createdBy ?? '–'}</TableCell>
                  <TableCell
                    className={`text-right tabular-nums ${entry.state === 'REPLACED' ? 'line-through' : ''}`}
                  >
                    {money(entry.annualAmount, entry.currency)}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
      </section>

      <Dialog open={changing} onOpenChange={setChanging}>
        <DialogContent>
          <ChangeSalary person={person} currency={salaries.data?.[0]?.currency} onDone={() => setChanging(false)} />
        </DialogContent>
      </Dialog>
    </div>
  )
}

function Detail({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div className="min-w-0">
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="mt-0.5 font-medium break-words">{children}</dd>
    </div>
  )
}

function ChangeSalary({ person, currency, onDone }: { person: Employee; currency?: string; onDone: () => void }) {
  const queryClient = useQueryClient()
  const { currencies } = useReference()
  const save = useMutation({
    mutationFn: (values: FormValues) => api.changeSalary(String(person.id), values),
    onSuccess: async () => {
      await queryClient.invalidateQueries()
      toast.success('Salary change saved')
      onDone()
    },
  })
  const errors = save.error instanceof ApiError ? save.error.fields : {}

  return (
    <form
      noValidate
      className="grid gap-4"
      onSubmit={(event) => {
        event.preventDefault()
        save.mutate(formValues(event.currentTarget))
      }}
    >
      <DialogHeader>
        <DialogTitle>Change salary for {person.fullName}</DialogTitle>
        <DialogDescription>
          This adds an entry to the history. To fix a mistake, use the same date and the reason Correction.
        </DialogDescription>
      </DialogHeader>
      <Problem error={save.error} />
      <div className="grid gap-4 sm:grid-cols-2">
        <TextField label="New yearly salary" name="annualAmount" type="number" min="0" step="0.01" errors={errors} />
        <SelectField
          label="Currency"
          name="currency"
          options={toOptions(currencies)}
          defaultValue={currency}
          errors={errors}
        />
        <TextField
          label="Takes effect"
          name="effectiveDate"
          type="date"
          hint="A future date schedules it."
          errors={errors}
        />
        <SelectField
          label="Reason"
          name="reason"
          options={(['MERIT', 'PROMOTION', 'MARKET_ADJUSTMENT', 'CORRECTION'] as const).map((reason) => ({
            value: reason,
            label: REASONS[reason],
          }))}
          errors={errors}
        />
      </div>
      <div className="flex justify-end gap-2">
        <Button variant="outline" onClick={onDone}>
          Cancel
        </Button>
        <Button type="submit" disabled={save.isPending}>
          {save.isPending ? 'Saving…' : 'Save change'}
        </Button>
      </div>
    </form>
  )
}
