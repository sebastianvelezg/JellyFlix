import { cleanup, fireEvent, render, screen, within } from '@testing-library/react'
import type { ReactNode } from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Session } from '../../../core'
import { ModulesProvider, useModules } from '../ModulesProvider'
import { HealthPage } from './HealthPage'

const manifest = { api: 1, version: '0.1.0', serverTime: 1, user: { id: 'u', name: 'U', isAdmin: true }, modules: [{ id: 'health', version: 1, state: 'ready' }], serviceKey: false }
const session = { serverUrl: 'http://jf.test', userId: 'u', userName: 'U', accessToken: 'tok' } as unknown as Session
const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status })

const scan = {
  generatedAt: 1,
  scanned: 120,
  truncated: false,
  language: 'eng',
  checks: [
    { id: 'noPoster', count: 1, samples: [{ id: 'abc1', name: 'Plain Film', year: 2001, kind: 'Movie' }] },
    { id: 'noSubtitles', count: 0, samples: [] },
    { id: 'duplicates', count: 2, samples: [{ id: 'abc2', name: 'Heat', kind: 'Movie', detail: '2 copies' }] },
    { id: 'missingEpisodes', count: 1, samples: [{ id: 'abc3', name: 'Show', kind: 'Series', detail: '3 episodes missing' }] },
    { id: 'likelyConverted', count: 0, samples: [] },
  ],
}

function WhenReady({ children }: { children: ReactNode }) {
  return useModules().state.status === 'ready' ? <>{children}</> : null
}

let asks = 0

beforeEach(() => {
  asks = 0
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
    const path = new URL(String(input)).pathname
    if (path === '/v1/manifest') return json(manifest)
    if (path === '/v1/library-health') {
      asks += 1
      // The first asks find the scan still being made; the next one finds it done.
      return asks < 2 ? json({ scanning: true, scanned: 120 }) : json(scan)
    }
    return json({ error: 'nope' }, 404)
  })
})
afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
  delete window.JELLYFLIX_CONFIG
})

describe('the library health page', () => {
  it('lists each check with its count, says when one found nothing, and opens a title from it', async () => {
    window.JELLYFLIX_CONFIG = { modulesUrl: 'http://modules.test:8097' }
    const go = vi.fn()
    render(
      <ModulesProvider token="tok">
        <WhenReady>
          <HealthPage session={session} go={go} />
        </WhenReady>
      </ModulesProvider>,
    )
    // While the scan runs the page says how far it is, and asks again by itself.
    expect(await screen.findByText('Scanning the library… 120 items read.')).toBeInTheDocument()
    const noCover = await screen.findByRole('region', { name: 'No cover' }, { timeout: 8000 })
    expect(screen.getByText('Scanned 120 items.')).toBeInTheDocument()
    expect(within(screen.getByRole('region', { name: 'Duplicates' })).getByText('2 copies')).toBeInTheDocument()
    expect(within(screen.getByRole('region', { name: 'No subtitles in your language' })).getByText('Nothing found.')).toBeInTheDocument()
    fireEvent.click(within(noCover).getByRole('button', { name: /Plain Film/ }))
    expect(go).toHaveBeenCalledWith({ page: 'movie', id: 'abc1' })
    fireEvent.click(within(screen.getByRole('region', { name: 'Missing episodes' })).getByRole('button', { name: /Show/ }))
    expect(go).toHaveBeenCalledWith({ page: 'show', id: 'abc3' })
  })
})
