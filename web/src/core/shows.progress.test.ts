import { describe, expect, it } from 'vitest'
import { seasonProgress } from './shows'

describe('seasonProgress', () => {
  it('counts what has been watched from what is left', () => {
    expect(seasonProgress({ episodeCount: 10, unwatchedCount: 7 })).toEqual({ watched: 3, total: 10, complete: false })
  })
  it('knows a season that is done and one that is untouched', () => {
    expect(seasonProgress({ episodeCount: 8, unwatchedCount: 0 })).toEqual({ watched: 8, total: 8, complete: true })
    expect(seasonProgress({ episodeCount: 8, unwatchedCount: 8 })).toEqual({ watched: 0, total: 8, complete: false })
  })
  it('keeps nonsense inside the season', () => {
    expect(seasonProgress({ episodeCount: 5, unwatchedCount: 9 })).toEqual({ watched: 0, total: 5, complete: false })
    expect(seasonProgress({ episodeCount: 5, unwatchedCount: -2 })).toEqual({ watched: 5, total: 5, complete: true })
  })
  it('says nothing when the server gave no counts or the season is empty', () => {
    expect(seasonProgress({})).toBeNull()
    expect(seasonProgress({ episodeCount: 6 })).toBeNull()
    expect(seasonProgress({ episodeCount: 0, unwatchedCount: 0 })).toBeNull()
  })
})
