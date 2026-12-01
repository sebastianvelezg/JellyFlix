import assert from 'node:assert/strict'
import { createServer, type Server } from 'node:http'
import type { AddressInfo } from 'node:net'
import { describe, it } from 'node:test'
import type { Manifest, Ratings } from '../../contract/index.ts'
import { createApp } from '../src/app.ts'
import type { Config } from '../src/config.ts'
import { openDb } from '../src/db/db.ts'
import { createJellyfinClient } from '../src/jellyfin/client.ts'
import { createRatingsService, mdblistRatings, tmdbRating } from '../src/modules/ratings/service.ts'
import { fakeJellyfin } from './fakeJellyfin.ts'

const TMDB_KEY = 'tmdb-key-SECRET-123'
const MDB_KEY = 'mdb-key-SECRET-456'

const config: Config = {
  port: 0,
  host: '127.0.0.1',
  jellyfinUrl: 'http://jellyfin.test',
  apiKey: undefined,
  modules: ['ratings'],
  dataDir: ':memory:',
  origins: ['*'],
  trustProxy: false,
  seerrUrl: undefined,
  seerrApiKey: undefined,
  ratings: { tmdbKey: TMDB_KEY, mdblistKey: MDB_KEY },
  version: '0.0.0-test',
}

/** A stand-in for TMDb and MDBList: records what was asked and answers from what is set. */
function fakeSites() {
  const calls: Array<{ url: string; headers: Record<string, string> }> = []
  const state = { tmdb: 200 as number, mdblist: 200 as number }
  const fetch = async (url: string, init?: RequestInit): Promise<Response> => {
    calls.push({ url, headers: (init?.headers ?? {}) as Record<string, string> })
    const json = (status: number, body: unknown) => new Response(JSON.stringify(body), { status, headers: { 'content-type': 'application/json' } })
    if (url.startsWith('https://api.themoviedb.org/')) return state.tmdb === 200 ? json(200, { vote_average: 8.24, vote_count: 25000 }) : json(state.tmdb, {})
    if (url.startsWith('https://api.mdblist.com/')) {
      return state.mdblist === 200
        ? json(200, { ratings: [{ source: 'imdb', score: 87, votes: 2000000 }, { source: 'tomatoes', score: 83 }, { source: 'tomatoesaudience', score: 90 }, { source: 'metacritic', score: 73 }, { source: 'imdb', score: 1 }, { source: 'trakt', score: 'x' }] })
        : json(state.mdblist, {})
    }
    return json(404, {})
  }
  return { fetch, calls, state }
}

const USER = { id: 'u-ben', name: 'Ben', isAdmin: false, token: 'tok-ben' }

describe('the ratings module', () => {
  it('turns each site’s scale into 0 to 100 and leaves out what is not a sensible score', () => {
    assert.deepEqual(tmdbRating({ vote_average: 8.24, vote_count: 25000 }), [{ source: 'tmdb', score: 82, votes: 25000 }])
    assert.deepEqual(tmdbRating({ vote_average: 0, vote_count: 0 }), [])
    assert.deepEqual(tmdbRating({ vote_average: 'x', vote_count: 3 }), [])
    assert.deepEqual(tmdbRating(null), [])
    const mdb = mdblistRatings({ ratings: [{ source: 'imdb', score: 87, votes: 12 }, { source: 'tomatoes', score: 83 }, { source: 'tomatoesaudience', score: 90 }, { source: 'imdb', score: 5 }, { source: 'trakt', score: 'x' }, { source: 'metacritic', score: 140 }] })
    assert.deepEqual(mdb, [{ source: 'imdb', score: 87, votes: 12 }, { source: 'rottenTomatoes', score: 83 }])
    assert.deepEqual(mdblistRatings({ ratings: 'no' }), [])
  })

  it('joins both sites, once per source, and remembers the answer for a day', async () => {
    const sites = fakeSites()
    let t = 1_000_000
    const service = createRatingsService({ tmdbKey: TMDB_KEY, mdblistKey: MDB_KEY }, sites.fetch, () => t)
    const first = await service.get(USER, 'movie', 603)
    assert.deepEqual(first.ratings.map((r) => r.source), ['imdb', 'rottenTomatoes', 'metacritic', 'tmdb'])
    const asked = sites.calls.length
    assert.equal(asked, 2)
    await service.get(USER, 'movie', 603)
    assert.equal(sites.calls.length, asked, 'the second look is from memory')
    t += 25 * 60 * 60_000
    await service.get(USER, 'movie', 603)
    assert.equal(sites.calls.length, asked + 2, 'a day later it asks again')
  })

  it('asks for a series as "tv" on TMDb and "show" on MDBList, and keeps each key where its site wants it', async () => {
    const sites = fakeSites()
    await createRatingsService({ tmdbKey: TMDB_KEY, mdblistKey: MDB_KEY }, sites.fetch).get(USER, 'tv', 1396)
    const urls = sites.calls.map((c) => c.url)
    assert.ok(urls.includes(`https://api.mdblist.com/tmdb/show/1396?apikey=${MDB_KEY}`))
    assert.ok(urls.includes(`https://api.themoviedb.org/3/tv/1396?api_key=${TMDB_KEY}`))
    const bearer = fakeSites()
    await createRatingsService({ tmdbKey: 'aaa.bbb.ccc', mdblistKey: undefined }, bearer.fetch).get(USER, 'movie', 1)
    assert.equal(bearer.calls[0]?.url, 'https://api.themoviedb.org/3/movie/1')
    assert.equal(bearer.calls[0]?.headers.authorization, 'Bearer aaa.bbb.ccc')
  })

  it('still answers with one site when the other fails, and says so only when all fail', async () => {
    const sites = fakeSites()
    sites.state.mdblist = 500
    const service = createRatingsService({ tmdbKey: TMDB_KEY, mdblistKey: MDB_KEY }, sites.fetch)
    assert.deepEqual((await service.get(USER, 'movie', 1)).ratings.map((r) => r.source), ['tmdb'])
    sites.state.tmdb = 500
    await assert.rejects(createRatingsService({ tmdbKey: TMDB_KEY, mdblistKey: MDB_KEY }, sites.fetch).get(USER, 'movie', 2), /did not answer/)
    // A title a site does not know (404) is "nobody has scored it", not a failure.
    sites.state.tmdb = 404
    sites.state.mdblist = 404
    assert.deepEqual((await createRatingsService({ tmdbKey: TMDB_KEY, mdblistKey: MDB_KEY }, sites.fetch).get(USER, 'movie', 3)).ratings, [])
  })

  it('stops reading an answer that has no length and keeps going past the limit', async () => {
    const big = async (): Promise<Response> => new Response(new ReadableStream({ start(c) { c.enqueue(new Uint8Array(700 * 1024)); c.enqueue(new Uint8Array(700 * 1024)); c.close() } }), { status: 200 })
    await assert.rejects(createRatingsService({ tmdbKey: TMDB_KEY, mdblistKey: undefined }, big).get(USER, 'movie', 1), /did not answer/)
  })

  it('is on the manifest, waits for a key, has no routes without one, and never says a key', async () => {
    const sites = fakeSites()
    const run = async (c: Config) => {
      const app = createApp({ config: c, db: openDb(':memory:'), jellyfin: createJellyfinClient(c.jellyfinUrl, undefined, fakeJellyfin().fetch), ratingsFetch: sites.fetch })
      const server: Server = createServer((req, res) => void app.handler(req, res))
      await new Promise<void>((resolve) => server.listen(0, '127.0.0.1', resolve))
      const base = `http://127.0.0.1:${(server.address() as AddressInfo).port}`
      const call = async (path: string, token: string | null) => {
        const res = await fetch(base + path, { headers: token ? { authorization: `MediaBrowser Token="${token}"` } : {} })
        const text = await res.text()
        return { status: res.status, text, body: text ? JSON.parse(text) : undefined }
      }
      return { call, close: () => server.close() }
    }
    const on = await run(config)
    const manifest = await on.call('/v1/manifest', 'tok-ben')
    assert.deepEqual((manifest.body as Manifest).modules, [{ id: 'ratings', version: 1, state: 'ready' }])
    assert.equal((await on.call('/v1/ratings/movie/603', null)).status, 401)
    const got = await on.call('/v1/ratings/movie/603', 'tok-ben')
    assert.equal(got.status, 200)
    assert.equal((got.body as Ratings).ratings.length, 4)
    assert.ok(!got.text.includes(TMDB_KEY) && !got.text.includes(MDB_KEY))
    for (const bad of ['/v1/ratings/book/1', '/v1/ratings/movie/abc', '/v1/ratings/movie/0', '/v1/ratings/movie/1234567890']) assert.equal((await on.call(bad, 'tok-ben')).status, 400, bad)
    on.close()

    const bare = await run({ ...config, ratings: { tmdbKey: undefined, mdblistKey: undefined } })
    assert.equal(((await bare.call('/v1/manifest', 'tok-ben')).body as Manifest).modules[0]?.state, 'needs-setup')
    assert.equal((await bare.call('/v1/ratings/movie/603', 'tok-ben')).status, 404)
    bare.close()
  })
})
