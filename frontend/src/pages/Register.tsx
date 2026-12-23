import { useMutation } from '@tanstack/react-query'
import { Link } from 'react-router'
import { AuthLayout } from '@/components/AuthLayout'
import { TextField } from '@/components/Field'
import { Problem } from '@/components/Problem'
import { LinkButton } from '@/components/LinkButton'
import { Button } from '@/components/ui/button'
import { api, ApiError, formValues } from '@/lib/api'

export function Register() {
  const register = useMutation({ mutationFn: api.register })
  const errors = register.error instanceof ApiError ? register.error.fields : {}

  if (register.isSuccess) {
    return (
      <AuthLayout
        title="Request sent"
        intro={`The HR Manager needs to approve ${register.data.username}. You can sign in once they have.`}
      >
        <LinkButton to="/login" variant="outline">
          Go to sign in
        </LinkButton>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout title="Request access" intro="The HR Manager approves each account before it can be used.">
      <form
        noValidate
        className="grid gap-4"
        onSubmit={(event) => {
          event.preventDefault()
          register.mutate(formValues(event.currentTarget))
        }}
      >
        <Problem error={register.error} />
        <TextField label="Full name" name="fullName" autoComplete="name" autoFocus errors={errors} />
        <TextField label="Work email" name="email" type="email" autoComplete="email" errors={errors} />
        <TextField
          label="Password"
          name="password"
          type="password"
          autoComplete="new-password"
          hint="At least 10 characters."
          errors={errors}
        />
        <Button type="submit" size="lg" disabled={register.isPending}>
          {register.isPending ? 'Sending…' : 'Request access'}
        </Button>
      </form>
      <p className="mt-6 text-sm text-muted-foreground">
        Already approved?{' '}
        <Link to="/login" className="font-medium text-primary underline-offset-4 hover:underline">
          Sign in
        </Link>
      </p>
    </AuthLayout>
  )
}
