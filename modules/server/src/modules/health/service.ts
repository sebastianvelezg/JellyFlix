import type { LibraryHealth, LibraryHealthPending } from '../../../../contract/index.ts'
import { limiter } from '../../http/limiter.ts'
import { HttpError, type AuthUser } from '../../http/router.ts'
import type { JellyfinClient } from '../../jellyfin/client.ts'
import { duplicates, languageCodes, likelyConverted, missingEpisodes, noPoster, noSubtitles, type HealthDto } from './analyze.ts'

/** A scan reads a question's items a page at a time, a few pages together, up to the limit, so a very large library cannot fill the memory. */
const PAGE = 500
const PAGES_TOGETHER = 4
/** The most items read for each of the three questions. */
const MAX_ITEMS = 20_000
const KEEP_MS = 15 * 60_000
/** How many languages' scans are kept at once. */
const MAX_KEPT = 8
const SCAN_LIMIT = { count: 6, windowMs: 60_000 }

export interface HealthService {
  /**
   * The scan of the library for a language: the answer when there is a recent one, else `{ scanning: true }` at once (a scan of a big
   * library takes minutes, so the app asks again until it is done). The first ask starts it.
   */
  scan(user: AuthUser, language: string): Promise<LibraryHealth | LibraryHealthPending>
}

type Query = Record<string, string | number | boolean | string[] | undefined>

interface Job {
  progress: { scanned: number }
  error?: HttpError
}

export function createHealthService(jellyfin: JellyfinClient, now: () => number = () => Math.floor(Date.now() / 1000)): HealthService {
  const kept = new Map<string, { value: LibraryHealth; expires: number }>()
  const running = new Map<string, Job>()
  const failed = new Map<string, HttpError>()
  const asked = limiter(SCAN_LIMIT, () => now() * 1000)

  /** Every item of a question, up to the limit: the first page says how many there are, and the rest come a few at a time. */
  async function readAll(user: AuthUser, query: Query, progress: { scanned: number }): Promise<{ items: HealthDto[]; truncated: boolean }> {
    const page = (start: number) => jellyfin.get<{ Items?: HealthDto[]; TotalRecordCount?: number }>('/Items', user.token, { ...query, userId: user.id, recursive: true, startIndex: start, limit: PAGE })
    const first = await page(0)
    const items = [...(first.Items ?? [])]
    progress.scanned += items.length
    const total = typeof first.TotalRecordCount === 'number' ? first.TotalRecordCount : items.length
    const wanted = Math.min(total, MAX_ITEMS)
    const starts: number[] = []
    for (let start = PAGE; start < wanted; start += PAGE) starts.push(start)
    for (let i = 0; i < starts.length; i += PAGES_TOGETHER) {
      const batch = await Promise.all(starts.slice(i, i + PAGES_TOGETHER).map(page))
      for (const got of batch) {
        items.push(...(got.Items ?? []))
        progress.scanned += got.Items?.length ?? 0
      }
    }
    return { items: items.slice(0, MAX_ITEMS), truncated: total > MAX_ITEMS }
  }

  async function build(user: AuthUser, language: string, codes: string[], progress: { scanned: number }): Promise<LibraryHealth> {
    const titles = await readAll(user, { includeItemTypes: ['Movie', 'Series'], fields: ['ProviderIds'] }, progress)
    const missing = await readAll(user, { includeItemTypes: ['Episode'], isMissing: true }, progress).catch(() => ({ items: [] as HealthDto[], truncated: false }))
    const files = await readAll(user, { includeItemTypes: ['Movie', 'Episode'], fields: ['MediaStreams'] }, progress)
    return {
      generatedAt: now(),
      scanned: titles.items.length + files.items.length + missing.items.length,
      truncated: titles.truncated || files.truncated || missing.truncated,
      language,
      checks: [noPoster(titles.items), noSubtitles(files.items, codes), duplicates(titles.items), missingEpisodes(missing.items), likelyConverted(files.items)],
    }
  }

  return {
    async scan(user, language) {
      if (!user.isAdmin) throw new HttpError(403, 'Only an administrator can do that.')
      const codes = languageCodes(language)
      if (!codes) throw new HttpError(400, 'That is not a language code.')
      const key = codes[0]!
      const hit = kept.get(key)
      if (hit && hit.expires > Date.now()) return hit.value
      const failure = failed.get(key)
      if (failure) {
        failed.delete(key)
        throw failure
      }
      // One scan at a time for a language: asking again while it runs only says how far it is.
      const going = running.get(key)
      if (going) return { scanning: true, scanned: going.progress.scanned }
      asked(user.id)
      const job: Job = { progress: { scanned: 0 } }
      running.set(key, job)
      void build(user, key, codes, job.progress)
        .then((value) => {
          kept.delete(key)
          while (kept.size >= MAX_KEPT) kept.delete(kept.keys().next().value as string)
          kept.set(key, { value, expires: Date.now() + KEEP_MS })
        })
        .catch((e: unknown) => {
          failed.set(key, e instanceof HttpError ? e : new HttpError(502, 'The scan of the library failed.'))
        })
        .finally(() => running.delete(key))
      return { scanning: true, scanned: 0 }
    },
  }
}
