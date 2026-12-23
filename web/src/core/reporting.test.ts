// @vitest-environment node
import { describe, expect, it, vi } from 'vitest'
import type { Session } from './jellyfin'
import type { PlaybackPlan } from './playback'
import { buildReportBody, PlaybackReporter, stopReported } from './reporting'

const reportPlaybackStopped = vi.fn<() => Promise<unknown>>()
vi.mock('@jellyfin/sdk/lib/utils/api/session-api', () => ({ getSessionApi: () => ({ reportPlaybackStopped }) }))

const plan: PlaybackPlan = {
  itemId: 'item1',
  mediaSourceId: 'ms1',
  playSessionId: 'ps1',
  playMethod: 'DirectPlay',
  protocol: 'direct',
  mediaType: 'video',
  url: 'http://h/x',
  audioTracks: [],
  subtitleTracks: [],
  audioIndex: 1,
  transcodeReasons: [],
}

describe('buildReportBody', () => {
  it('maps player state to Jellyfin fields', () => {
    const body = buildReportBody(plan, { positionSeconds: 12.5, paused: true, muted: false, volume: 0.5 }, { audioIndex: 1 })
    expect(body).toMatchObject({
      ItemId: 'item1',
      MediaSourceId: 'ms1',
      PlaySessionId: 'ps1',
      PlayMethod: 'DirectPlay',
      PositionTicks: 125_000_000,
      IsPaused: true,
      IsMuted: false,
      VolumeLevel: 50,
      CanSeek: true,
      AudioStreamIndex: 1,
      SubtitleStreamIndex: -1,
    })
  })

  it('reports the selected subtitle', () => {
    const body = buildReportBody(plan, { positionSeconds: 0, paused: false, muted: true, volume: 1 }, { subtitleIndex: 3 })
    expect(body.SubtitleStreamIndex).toBe(3)
    expect(body.IsMuted).toBe(true)
  })
})

describe('waiting for the server to note where a title stopped', () => {
  const state = { positionSeconds: 851, paused: true, muted: false, volume: 1 }
  const session = { api: {}, serverUrl: 'http://h' } as unknown as Session

  it('lasts as long as the server takes to answer', async () => {
    let answer = (): void => undefined
    reportPlaybackStopped.mockImplementation(() => new Promise<void>((resolve) => { answer = resolve }))
    void new PlaybackReporter(session, plan).stop(state)
    let noted = false
    const waiting = stopReported('item1').then(() => { noted = true })
    await new Promise((resolve) => setTimeout(resolve, 5))
    expect(noted).toBe(false)
    answer()
    await waiting
    expect(noted).toBe(true)
  })

  it('is no wait for another title, for one already noted, nor when the report failed', async () => {
    await stopReported('item2')
    await stopReported('item1')
    reportPlaybackStopped.mockRejectedValue(new Error('offline'))
    await new PlaybackReporter(session, plan).stop(state)
    await stopReported('item1')
  })
})
