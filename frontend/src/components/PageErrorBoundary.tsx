import { Component } from 'react'
import type { ReactNode } from 'react'
import { Button } from '@/components/ui/button'

type Props = {
  /** Another address gets another try. */
  path: string
  children: ReactNode
}

type State = { failed: boolean; path: string }

/** Without this, React removes the whole site when one page fails. Only a class can catch that. */
export class PageErrorBoundary extends Component<Props, State> {
  state: State = { failed: false, path: this.props.path }

  static getDerivedStateFromError() {
    return { failed: true }
  }

  static getDerivedStateFromProps({ path }: Props, state: State) {
    return path === state.path ? null : { failed: false, path }
  }

  render() {
    if (!this.state.failed) return this.props.children
    return (
      <div
        role="alert"
        className="grid place-items-center gap-4 rounded-2xl border border-dashed bg-card px-6 py-20 text-center"
      >
        <div>
          <h1 className="text-xl font-semibold">This page could not be shown</h1>
          <p className="mt-1 max-w-md text-pretty text-muted-foreground">
            The website and the API may be on different versions. If one was just updated, wait a few minutes, then
            reload.
          </p>
        </div>
        <Button onClick={() => window.location.reload()}>Reload</Button>
      </div>
    )
  }
}
