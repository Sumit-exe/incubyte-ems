import { Component } from 'react'
import type { ReactNode } from 'react'
import { Button } from '@/components/ui/button'

type Props = {
  /** Another address gets another try. */
  path: string
  children: ReactNode
}

/** Without this, React removes the whole site when one page fails. Only a class can catch that. */
export class PageErrorBoundary extends Component<Props, { failed: boolean }> {
  state = { failed: false }

  static getDerivedStateFromError() {
    return { failed: true }
  }

  componentDidUpdate(previous: Props) {
    if (this.state.failed && previous.path !== this.props.path) this.setState({ failed: false })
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
