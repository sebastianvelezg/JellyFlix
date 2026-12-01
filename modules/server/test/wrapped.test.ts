import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { HttpError } from '../src/http/router.ts'
import type { JellyfinClient } from '../src/jellyfin/client.ts'
import { buildWrapped, parsePeriod, type PlayedDto } from '../src/modules/wrapped/build.ts'
import { createWrappedService } from '../src/modules/wrapped/service.ts'

const HOUR = 10_000_000 * 3600
const movie = (id: string, name: string, date: string, plays = 1, hours = 2, genres: string[] = ['Drama']): PlayedDto => ({ Id: id, Name: name, Type: 'Movie', RunTimeTicks: hours * HOUR, Genres: genres, UserData: { LastPlayedDate: date, PlayCount: plays } })
const episode = (id: string, series: string, date: string): PlayedDto => ({ Id: id, Name: `E ${id}`, Type: 'Episode', SeriesId: `s-${series}`, SeriesName: series, RunTimeTicks: HOUR / 2, Genres: ['Comedy'], UserData: { LastPlayedDate: date, PlayCount: 1 } })

describe('the Wrapped figures', () => {
  it('reads a year or a month and nothing else', () => {
    assert.equal(parsePeriod('2026')?.kind, 'year')
    assert.equal(parsePeriod('2026-11')?.kind, 'month')
    for (const bad of ['', '26', '2026-13', '2026-1', '1999', '2026-11-01', 'abc']) assert.equal(parsePeriod(bad), null, bad)
  })

  it('counts only titles last played inside the period, with hours, genres, series and months', () => {
    const titles = [
      movie('m1', 'Heat', '2026-02-10T20:00:00Z', 3),
      movie('m2', 'Alien', '2026-11-03T20:00:00Z', 1, 1, ['Horror']),
      movie('m3', 'Old', '2025-12-31T23:59:59Z'),
      episode('e1', 'Show', '2026-02-11T20:00:00Z'),
      episode('e2', 'Show', '2026-11-04T20:00:00Z'),
      episode('e3', 'Other', '2027-01-01T00:00:00Z'),
      { Id: 'x', Name: 'Song', Type: 'Audio', UserData: { LastPlayedDate: '2026-03-01T00:00:00Z' } },
    ]
    const year = buildWrapped(titles, '2026', 'me', false)!
    assert.equal(year.movies, 2)
    assert.equal(year.episodes, 2)
    assert.equal(year.hours, 4)
    assert.deepEqual(year.topSeries, [{ name: 'Show', count: 2, id: 's-Show' }])
    assert.deepEqual(year.topMovies.map((m) => [m.name, m.count]), [['Heat', 3], ['Alien', 1]])
    assert.deepEqual(year.topGenres.map((g) => [g.name, g.count]), [['Comedy', 2], ['Drama', 1], ['Horror', 1]])
    assert.equal(year.months?.length, 12)
    assert.equal(year.months?.[1]?.count, 2)
    assert.equal(year.months?.[10]?.count, 2)
    const month = buildWrapped(titles, '2026-11', 'me', false)!
    assert.equal(month.movies + month.episodes, 2)
    assert.equal(month.months, undefined)
  })

  it('gives nothing for a period that is not valid', () => {
    assert.equal(buildWrapped([], 'soon', 'me', false), null)
  })
})

describe('the Wrapped service', () => {
  const admin = { id: 'u-admin', name: 'Ana', isAdmin: true, token: 'tok-admin' }
  const reader = { id: 'u-ben', name: 'Ben', isAdmin: false, token: 'tok-ben' }
  const history: Record<string, PlayedDto[]> = {
    'u-admin': [movie('m1', 'Heat', '2026-05-01T10:00:00Z'), movie('m0', 'Older', '2024-05-01T10:00:00Z')],
    'u-ben': [episode('e1', 'Show', '2026-06-01T10:00:00Z'), episode('e2', 'Show', '2026-06-02T10:00:00Z')],
  }
  function client(withKey = true) {
    const asked: Array<{ as: string; userId: unknown }> = []
    const answer = (as: string, query?: Record<string, unknown>) => {
      asked.push({ as, userId: query?.userId })
      return { Items: history[String(query?.userId)] ?? [] }
    }
    const c = {
      hasServiceKey: withKey,
      post: () => Promise.reject(new Error('not used')),
      get: async (_path: string, token: string, query?: Record<string, unknown>) => answer(token, query),
      getAsService: async (path: string, query?: Record<string, unknown>) => (path === '/Users' ? [{ Id: 'u-admin', Name: 'Ana' }, { Id: 'u-ben', Name: 'Ben' }] : answer('service', query)),
    } as unknown as JellyfinClient
    return { c, asked }
  }

  it('reads a person with their own token and keeps the answer for a while', async () => {
    const { c, asked } = client()
    const service = createWrappedService(c)
    const mine = await service.get(admin, '2026', 'me')
    assert.equal(mine.movies, 1)
    assert.equal(mine.truncated, false)
    assert.deepEqual(asked, [{ as: 'tok-admin', userId: 'u-admin' }])
    await service.get(admin, '2026', 'me')
    assert.equal(asked.length, 1)
  })

  it('shows everybody together only to an administrator, with the container’s key, and says who watched how much', async () => {
    const { c, asked } = client()
    const service = createWrappedService(c)
    await assert.rejects(service.get(reader, '2026', 'household'), (e) => e instanceof HttpError && e.status === 403)
    const home = await service.get(admin, '2026', 'household')
    assert.equal(home.scope, 'household')
    assert.equal(home.movies, 1)
    assert.equal(home.episodes, 2)
    assert.deepEqual(home.people?.map((p) => [p.name, p.titles]), [['Ana', 1], ['Ben', 2]])
    assert.ok(asked.every((a) => a.as === 'service'))
    const without = createWrappedService(client(false).c)
    await assert.rejects(without.get(admin, '2026', 'household'), (e) => e instanceof HttpError && e.status === 409)
  })

  it('reads the history once when the same thing is asked twice at the same time', async () => {
    const { c, asked } = client()
    const service = createWrappedService(c)
    await Promise.all([service.get(admin, '2026', 'me'), service.get(admin, '2026', 'me')])
    assert.equal(asked.length, 1)
  })

  it('refuses a period that is not a year or a month', async () => {
    await assert.rejects(createWrappedService(client().c).get(admin, 'last week', 'me'), (e) => e instanceof HttpError && e.status === 400)
  })
})
