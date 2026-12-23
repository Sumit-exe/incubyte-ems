import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { SelectField, TextField } from '@/components/Field'
import { Problem } from '@/components/Problem'
import { Skeleton } from '@/components/ui/skeleton'
import { api } from '@/lib/api'
import type { FormValues } from '@/lib/api'
import { date, money, REASONS, toOptions } from '@/lib/format'
import { notify } from '@/lib/notify'
import { percentBetween, raisedBy, salaryOn, today } from '@/lib/salary'
import type { Employee, SalaryEntry } from '@/lib/types'
import { useForm } from '@/lib/useForm'
import { useReference } from '@/lib/useReference'
import { useSave } from '@/lib/useSave'
import { raiseRules } from '@/lib/validation'
import { FormButtons, FormDialog } from './FormDialog'

const RAISE_REASONS = (['MERIT', 'PROMOTION', 'MARKET_ADJUSTMENT'] as const).map((reason) => ({
  value: reason,
  label: REASONS[reason],
}))

type Props = { person: Employee; onClose: () => void }

export function RaiseDialog({ person, onClose }: Props) {
  const id = String(person.id)
  const history = useQuery({ queryKey: ['salaries', id], queryFn: () => api.salaries(id) })
  const { currencies } = useReference()
  return (
    <FormDialog
      title={`Raise for ${person.fullName}`}
      text="Adds an entry to the salary history. Nothing is overwritten."
      onClose={onClose}
    >
      <Problem error={history.error} />
      {history.data && currencies.length > 0 ? (
        <RaiseForm person={person} history={history.data} currencies={currencies} onClose={onClose} />
      ) : (
        !history.error && <Skeleton className="h-72" />
      )}
    </FormDialog>
  )
}

function RaiseForm({
  person,
  history,
  currencies,
  onClose,
}: Props & { history: SalaryEntry[]; currencies: string[] }) {
  const [effectiveDate, setEffectiveDate] = useState(() => {
    const now = today()
    return now < person.hireDate ? '' : now
  })
  const before = salaryOn(history, effectiveDate || today()) ?? history.at(-1)
  const [currency, setCurrency] = useState(before?.currency ?? '')
  // Only the field typed in last is kept. The other follows from it, also when the date changes.
  const [typed, setTyped] = useState<{ field: 'percent' | 'amount'; text: string }>({ field: 'percent', text: '' })
  const [reason, setReason] = useState('MERIT')

  const comparable = before !== undefined && before.currency === currency
  const amount =
    typed.field === 'amount' ? typed.text : comparable ? raisedBy(before.annualAmount, typed.text) : ''
  const percent =
    typed.field === 'percent' ? typed.text : comparable ? percentBetween(before.annualAmount, typed.text) : ''

  const save = useSave(
    ({ percent: _percent, ...entry }: FormValues) => api.changeSalary(String(person.id), entry),
    () => {
      notify.success(
        effectiveDate > today()
          ? `Raise for ${person.fullName} scheduled for ${date(effectiveDate)}`
          : `Raise for ${person.fullName} saved`,
      )
      onClose()
    },
  )
  const datesTaken = history.map((entry) => entry.effectiveDate)
  const { errors, clearError, formProps } = useForm(
    raiseRules(person.hireDate, person.terminationDate, datesTaken),
    save.mutate,
  )
  const later = history.findLast((entry) => entry.state !== 'REPLACED' && entry.effectiveDate > effectiveDate)

  return (
    <form className="grid gap-4" {...formProps}>
      <div className="grid gap-4 sm:grid-cols-2">
        <TextField
          label="Raise by (%)"
          name="percent"
          type="number"
          step="0.01"
          autoFocus
          disabled={!comparable}
          hint={comparable ? undefined : 'Needs the same currency.'}
          value={comparable ? percent : ''}
          onChange={(event) => {
            setTyped({ field: 'percent', text: event.target.value })
            clearError('annualAmount')
          }}
        />
        <TextField
          label="New yearly salary"
          name="annualAmount"
          type="number"
          min="0"
          step="0.01"
          value={amount}
          onChange={(event) => setTyped({ field: 'amount', text: event.target.value })}
          errors={errors}
        />
        <TextField
          label="Takes effect"
          name="effectiveDate"
          type="date"
          value={effectiveDate}
          onChange={(event) => setEffectiveDate(event.target.value)}
          hint={effectiveDate > today() ? 'Scheduled for this date.' : undefined}
          errors={errors}
        />
        <SelectField
          label="Currency"
          name="currency"
          options={toOptions(currencies)}
          value={currency}
          onChange={(event) => setCurrency(event.target.value)}
          errors={errors}
        />
        <div className="sm:col-span-2">
          <SelectField
            label="Reason"
            name="reason"
            options={RAISE_REASONS}
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            hint={reason === 'PROMOTION' ? 'Update the job title or level under Edit details.' : undefined}
            errors={errors}
          />
        </div>
      </div>
      {before && (
        <div className="grid gap-1 rounded-lg bg-muted/60 px-3 py-2.5" aria-live="polite">
          <Preview before={before} amount={Number(amount)} currency={currency} />
          {later && effectiveDate && (
            <p className="text-muted-foreground">
              {money(later.annualAmount, later.currency)} still applies from {date(later.effectiveDate)}.
            </p>
          )}
        </div>
      )}
      <FormButtons action="Save raise" saving={save.isPending} onCancel={onClose} />
    </form>
  )
}

function Preview({ before, amount, currency }: { before: SalaryEntry; amount: number; currency: string }) {
  const from = money(before.annualAmount, before.currency)
  if (!(amount > 0)) return <p>Salary now: {from}</p>
  const difference = Math.round((amount - before.annualAmount) * 100) / 100
  return (
    <p>
      {from} → <span className="font-semibold">{money(amount, currency)}</span>
      {before.currency === currency && difference !== 0 && (
        <span className={difference < 0 ? 'text-destructive' : 'text-primary'}>
          {' '}
          ({difference > 0 ? '+' : ''}
          {money(difference, currency)} a year)
        </span>
      )}
    </p>
  )
}
