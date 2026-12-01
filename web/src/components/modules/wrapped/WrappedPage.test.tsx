import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import type { ReactNode } from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Session } from '../../../core'
import { wrappedPeriod, wrappedYears } from '../../../core/modules'
import { ModulesProvider, useModules } from '../ModulesProvider'
import { cardLines, WrappedPage } from './WrappedPage'

const manifest = { api: 1, version: '0.1.0', serverTime: 1, user: { id: 'u', name: 'U', isAdmin: true }, modules: [{ id: 'wrapped', version: 1, state: 'ready' }], serviceKey: true }
const session = { serverUrl: 'http://jf.test', userId: 'u', userName: 'U', accessToken: 'tok' } as unknown as Session
const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status })

const wrapped = {
  period: '2026',
  scope: 'me',
  movies: 4,
  episodes: 30,
  hours: 61.5,
  topGenres: [{ name: 'Comedy', count: 20 }],
  topSeries: [{ name: 'Show', count: 25, id: 'abc3' }],
  topMovies: [{ name: 'Heat', count: 3, id: 'abc1' }],
  months: Array.from({ length: 12 }, (_, i) => ({ month: `2026-${String(i + 1).padStart(2, '0')}`, count: i })),
  truncated: false,
}

let asked: string[] = []

function WhenReady({ children }: { children: ReactNode }) {
  return useModules().state.status === 'ready' ? <>{children}</> : null
}

beforeEach(() => {
  asked = []
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
    const url = new URL(String(input))
    if (url.pathname === '/v1/manifest') return json(manifest)
    if (url.pathname === '/v1/wrapped') {
      asked.push(url.search)
      return json(wrapped)
    }
    return json({ error: 'nope' }, 404)
  })
})
afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
  delete window.JELLYFLIX_CONFIG
})

describe('Wrapped', () => {
  it('builds periods and offers this year and the three before', () => {
    expect(wrappedPeriod(2026, 0)).toBe('2026')
    expect(wrappedPeriod(2026, 3)).toBe('2026-03')
    expect(wrappedYears(new Date('2026-11-26T00:00:00Z'))).toEqual([2026, 2025, 2024, 2023])
  })

  it('writes the picture to share from the figures', () => {
    const lines = cardLines(wrapped as never, '2026').map((l) => l.text)
    expect(lines).toContain('61.5 hours')
    expect(lines).toContain('4 movies · 30 episodes')
    expect(lines).toContain('Show · 25')
  })

  it('shows the figures of the year, asks again for a month, and opens a series from the ranking', async () => {
    window.JELLYFLIX_CONFIG = { modulesUrl: 'http://modules.test:8097' }
    const go = vi.fn()
    render(
      <ModulesProvider token="tok">
        <WhenReady>
          <WrappedPage session={session} go={go} />
        </WhenReady>
      </ModulesProvider>,
    )
    const series = await screen.findByRole('region', { name: 'Top series' })
    expect(screen.getByText('61.5 hours')).toBeInTheDocument()
    fireEvent.click(within(series).getByRole('button', { name: /Show/ }))
    expect(go).toHaveBeenCalledWith({ page: 'show', id: 'abc3' })
    fireEvent.change(screen.getByLabelText('Month'), { target: { value: '3' } })
    await waitFor(() => expect(asked.some((q) => /period=\d{4}-03/.test(q))).toBe(true))
    // An administrator can see everybody together.
    expect(screen.getByLabelText('Whose')).toBeInTheDocument()
  })
})
