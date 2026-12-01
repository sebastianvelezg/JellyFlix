import type { ExternalRating, RatingSource, Ratings, SeerrMediaType } from '../../../../contract/index.ts'
import { limiter } from '../../http/limiter.ts'
import { HttpError, type AuthUser } from '../../http/router.ts'
import type { FetchLike } from '../../jellyfin/client.ts'

const TMDB_BASE = 'https://api.themoviedb.org/3'
const MDBLIST_BASE = 'https://api.mdblist.com'
const TIMEOUT_MS = 6000
const MAX_BYTES = 1024 * 1024
/** A score changes slowly: a day is plenty, and it keeps the sites' limits far away. */
const KEEP_MS = 24 * 60 * 60_000
/** An answer that is missing a site is tried again sooner. */
const PARTIAL_KEEP_MS = 5 * 60_000
const MAX_TITLES = 3000
const READ_LIMIT = { count: 240, windowMs: 60_000 }

export interface RatingsKeys {
  tmdbKey: string | undefined
  mdblistKey: string | undefined
}

export interface RatingsService {
  /** Whether at least one site is set up. */
  readonly configured: boolean
  get(user: AuthUser, type: SeerrMediaType, tmdbId: number): Promise<Ratings>
}

/** A score from 1 to 100, or nothing when what the site sent is not a sensible number. */
const percent = (value: unknown, scale: number): number | undefined => {
  if (typeof value !== 'number' || !Number.isFinite(value) || value <= 0) return undefined
  const out = Math.round((value / scale) * 100)
  return out >= 1 && out <= 100 ? out : undefined
}

const votesOf = (value: unknown): number | undefined => (typeof value === 'number' && Number.isInteger(value) && value > 0 && value < 1e9 ? value : undefined)

/** The sources MDBList names that this module shows (the others, such as audience scores, are left out). */
const MDBLIST_SOURCES: Record<string, RatingSource> = { imdb: 'imdb', tomatoes: 'rottenTomatoes', metacritic: 'metacritic', trakt: 'trakt', letterboxd: 'letterboxd' }

/** TMDb's own score (0 to 10); a title with no votes has none. */
export function tmdbRating(raw: unknown): ExternalRating[] {
  const o = (raw && typeof raw === 'object' ? raw : {}) as { vote_average?: unknown; vote_count?: unknown }
  const votes = votesOf(o.vote_count)
  const score = votes ? percent(o.vote_average, 10) : undefined
  return score === undefined ? [] : [{ source: 'tmdb', score, ...(votes ? { votes } : {}) }]
}

/** What MDBList gathers: a list of `{ source, score, votes }`, where `score` is already 0 to 100. */
export function mdblistRatings(raw: unknown): ExternalRating[] {
  const list = raw && typeof raw === 'object' ? (raw as { ratings?: unknown }).ratings : undefined
  if (!Array.isArray(list)) return []
  const out: ExternalRating[] = []
  for (const row of list.slice(0, 40)) {
    const r = (row && typeof row === 'object' ? row : {}) as { source?: unknown; score?: unknown; votes?: unknown }
    const source = typeof r.source === 'string' ? MDBLIST_SOURCES[r.source.toLowerCase()] : undefined
    const score = percent(r.score, 100)
    if (!source || score === undefined || out.some((x) => x.source === source)) continue
    const votes = votesOf(r.votes)
    out.push({ source, score, ...(votes ? { votes } : {}) })
  }
  return out
}

/** One GET with a short patience, no redirect (it could carry a key elsewhere) and a limit on the size of the answer. */
async function getJson(fetchImpl: FetchLike, url: string, headers: Record<string, string>): Promise<unknown> {
  const res = await fetchImpl(url, { headers: { accept: 'application/json', ...headers }, redirect: 'manual', signal: AbortSignal.timeout(TIMEOUT_MS) })
  if (res.status === 404) return {}
  if (!res.ok) throw new Error(`HTTP ${res.status}`)
  const length = Number(res.headers.get('content-length') ?? 0)
  if (length > MAX_BYTES) throw new Error('too big')
  if (!res.body) return {}
  // Read by pieces and stop at the limit: an answer with no (or a false) length cannot fill the memory.
  const reader = res.body.getReader()
  const chunks: Uint8Array[] = []
  let total = 0
  for (;;) {
    const { done, value } = await reader.read()
    if (done) break
    total += value.byteLength
    if (total > MAX_BYTES) {
      await reader.cancel().catch(() => undefined)
      throw new Error('too big')
    }
    chunks.push(value)
  }
  return JSON.parse(Buffer.concat(chunks).toString('utf8'))
}

export function createRatingsService(keys: RatingsKeys, fetchImpl: FetchLike = fetch, now: () => number = Date.now): RatingsService {
  const kept = new Map<string, { value: Ratings; expires: number }>()
  const asked = limiter(READ_LIMIT, now)
  const configured = !!(keys.tmdbKey || keys.mdblistKey)

  async function fromTmdb(type: SeerrMediaType, id: number, key: string): Promise<ExternalRating[]> {
    // A "read access token" (long, with dots) goes in a header; the older short key goes in the address.
    const token = key.includes('.')
    const url = `${TMDB_BASE}/${type}/${id}${token ? '' : `?api_key=${encodeURIComponent(key)}`}`
    return tmdbRating(await getJson(fetchImpl, url, token ? { authorization: `Bearer ${key}` } : {}))
  }

  async function fromMdblist(type: SeerrMediaType, id: number, key: string): Promise<ExternalRating[]> {
    const url = `${MDBLIST_BASE}/tmdb/${type === 'tv' ? 'show' : 'movie'}/${id}?apikey=${encodeURIComponent(key)}`
    return mdblistRatings(await getJson(fetchImpl, url, {}))
  }

  return {
    configured,
    async get(user, type, tmdbId) {
      if (!configured) throw new HttpError(409, 'No ratings site is set up in the modules container.')
      asked(user.id)
      const cacheKey = `${type}:${tmdbId}`
      const hit = kept.get(cacheKey)
      if (hit && hit.expires > now()) return hit.value
      const jobs: Array<Promise<ExternalRating[]>> = []
      if (keys.mdblistKey) jobs.push(fromMdblist(type, tmdbId, keys.mdblistKey))
      if (keys.tmdbKey) jobs.push(fromTmdb(type, tmdbId, keys.tmdbKey))
      const settled = await Promise.allSettled(jobs)
      const ok = settled.filter((r): r is PromiseFulfilledResult<ExternalRating[]> => r.status === 'fulfilled')
      // Every site failed (as against "nobody has scored it"): nothing is kept, and the app is told.
      if (ok.length === 0) throw new HttpError(502, 'The ratings sites did not answer.')
      const merged: ExternalRating[] = []
      for (const list of ok) for (const r of list.value) if (!merged.some((x) => x.source === r.source)) merged.push(r)
      const value: Ratings = { ratings: merged }
      kept.delete(cacheKey)
      while (kept.size >= MAX_TITLES) kept.delete(kept.keys().next().value as string)
      kept.set(cacheKey, { value, expires: now() + (ok.length < settled.length ? PARTIAL_KEEP_MS : KEEP_MS) })
      return value
    },
  }
}
