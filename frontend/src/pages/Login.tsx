import { useMutation } from '@tanstack/react-query'
import { Link, Navigate, useLocation } from 'react-router'
import { AuthLayout } from '@/components/AuthLayout'
import { TextField } from '@/components/Field'
import { Problem } from '@/components/Problem'
import { Button } from '@/components/ui/button'
import { api } from '@/lib/api'
import { useAuth } from '@/lib/auth'
import { DEMO_ACCOUNT } from '@/lib/demo'
import { useForm } from '@/lib/useForm'
import { loginRules } from '@/lib/validation'

export function Login() {
  const { user, signIn } = useAuth()
  const from = (useLocation().state as { from?: string } | null)?.from
  const login = useMutation({ mutationFn: api.login, onSuccess: signIn })
  const { errors, formProps } = useForm(loginRules, login.mutate)

  if (user) return <Navigate to={from ?? '/dashboard'} replace />

  return (
    <AuthLayout title="Sign in" intro="Use the account the HR Manager approved.">
      <form className="grid gap-4" {...formProps}>
        <Problem error={login.error} />
        <TextField label="Email or username" name="username" autoComplete="username" autoFocus errors={errors} />
        <TextField label="Password" name="password" type="password" autoComplete="current-password" errors={errors} />
        <Button type="submit" size="lg" disabled={login.isPending}>
          {login.isPending ? 'Signing in…' : 'Sign in'}
        </Button>
      </form>
      <section aria-label="Demo account" className="mt-6 rounded-xl bg-primary/10 p-4 text-sm">
        <h2 className="font-semibold text-primary">Reviewing this project?</h2>
        <p className="mt-1">Use the demo HR Manager. No account or approval needed, and all data is made up.</p>
        <dl className="mt-3 grid grid-cols-[auto_1fr] gap-x-4 gap-y-1">
          <dt className="text-muted-foreground">Username</dt>
          <dd className="font-mono select-all">{DEMO_ACCOUNT.username}</dd>
          <dt className="text-muted-foreground">Password</dt>
          <dd className="font-mono select-all">{DEMO_ACCOUNT.password}</dd>
        </dl>
        <Button
          variant="outline"
          className="mt-3 w-full"
          disabled={login.isPending}
          onClick={() => login.mutate(DEMO_ACCOUNT)}
        >
          Sign in with the demo account
        </Button>
      </section>
      <p className="mt-6 text-sm text-muted-foreground">
        No account yet?{' '}
        <Link to="/register" className="font-medium text-primary underline-offset-4 hover:underline">
          Request access
        </Link>
      </p>
    </AuthLayout>
  )
}
