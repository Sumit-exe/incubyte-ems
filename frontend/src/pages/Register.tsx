import { useMutation } from '@tanstack/react-query'
import { Link } from 'react-router'
import { AuthLayout } from '@/components/AuthLayout'
import { TextField } from '@/components/Field'
import { LinkButton } from '@/components/LinkButton'
import { Button } from '@/components/ui/button'
import { api } from '@/lib/api'
import { notify } from '@/lib/notify'
import { useForm } from '@/lib/useForm'
import { registerRules } from '@/lib/validation'

export function Register() {
  const register = useMutation({
    mutationFn: api.register,
    onSuccess: () => notify.success('Request sent to the HR Manager'),
  })
  const { errors, formProps } = useForm(registerRules, register.mutate)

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
      <form className="grid gap-4" {...formProps}>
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
        <TextField
          label="Confirm password"
          name="confirmPassword"
          type="password"
          autoComplete="new-password"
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
