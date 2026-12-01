import { describe, expect, it, vi } from 'vitest'
import { toMovieDetails } from '../details'
import type { ModulesClient } from './client'
import { saveFinalists } from './match'
import { getRatings, sortRatings } from './ratings'

describe('the ratings calls', () => {
  it('ask for a movie or a series by its TMDb id', async () => {
    const get = vi.fn<(path: string) => Promise<{ ratings: never[] }>>(async () => ({ ratings: [] }))
    const c = { baseUrl: 'http://m.test', get } as unknown as ModulesClient
    await getRatings(c, 'movie', 603)
    await getRatings(c, 'tv', 1396)
    expect(get.mock.calls.map((x) => x[0])).toEqual(['/v1/ratings/movie/603', '/v1/ratings/tv/1396'])
  })

  it('show the sites in a fixed order and drop a score that is not sensible', () => {
    const sorted = sortRatings([
      { source: 'tmdb', score: 82 },
      { source: 'metacritic', score: 73 },
      { source: 'imdb', score: 87, votes: 10 },
      { source: 'trakt', score: 0 },
      { source: 'trakt', score: 140 },
    ])
    expect(sorted.map((r) => r.source)).toEqual(['imdb', 'metacritic', 'tmdb'])
  })
})

describe('saving the finalists of a Match', () => {
  it('posts to the room it names, with the id encoded', async () => {
    const post = vi.fn<(path: string) => Promise<{ playlistId: string; name: string }>>(async () => ({ playlistId: 'pl1', name: 'Match 2026-11-26' }))
    await saveFinalists({ baseUrl: 'http://m.test', post } as unknown as ModulesClient, 'room/1')
    expect(post.mock.calls[0]?.[0]).toBe('/v1/match/rooms/room%2F1/save')
  })
})

describe('the TMDb id of a title', () => {
  const dto = (ids: Record<string, string> | undefined) => ({ Id: 'abc', Name: 'The Matrix', Type: 'Movie', ProviderIds: ids }) as never
  it('is read from the provider ids when it is a plain number', () => {
    expect(toMovieDetails(dto({ Tmdb: '603', Imdb: 'tt0133093' }))?.tmdbId).toBe(603)
  })
  it('is left out when it is missing or is not a number', () => {
    expect(toMovieDetails(dto(undefined))?.tmdbId).toBeUndefined()
    expect(toMovieDetails(dto({ Tmdb: '12/../x' }))?.tmdbId).toBeUndefined()
    expect(toMovieDetails(dto({ Tmdb: '0' }))?.tmdbId).toBeUndefined()
  })
})
