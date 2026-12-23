import { act, cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { App } from './App'

const fetchMock = vi.fn<typeof fetch>()
const up = () => Promise.resolve(new Response('{"status":"UP"}'))
const down = () => Promise.reject(new TypeError('Failed to fetch'))

beforeEach(() => {
  vi.useFakeTimers()
  vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => {
  cleanup()
  vi.useRealTimers()
  vi.unstubAllGlobals()
  fetchMock.mockReset()
})

const wait = (ms: number) => act(() => vi.advanceTimersByTimeAsync(ms))

test('connects to the configured API', async () => {
  fetchMock.mockImplementation(up)
  render(<App />)
  await wait(0)

  expect(fetchMock.mock.calls[0][0]).toBe('http://api.test/api/health')
  expect(screen.getByRole('status').textContent).toContain('Connected.')
})

test('keeps trying while the server wakes up', async () => {
  fetchMock.mockImplementationOnce(down).mockImplementation(up)
  render(<App />)
  await wait(0)
  expect(screen.getByRole('status').textContent).toContain('Connecting')

  await wait(5_000)
  expect(screen.getByRole('status').textContent).toContain('Connected.')
})

test('stops after five minutes and lets the user try again', async () => {
  fetchMock.mockImplementation(down)
  render(<App />)
  await wait(6 * 60_000)
  expect(screen.getByRole('status').textContent).toContain('not responding')

  fetchMock.mockImplementation(up)
  fireEvent.click(screen.getByRole('button', { name: 'Try again' }))
  await wait(0)
  expect(screen.getByRole('status').textContent).toContain('Connected.')
})
