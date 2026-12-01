import type { Wrapped } from '../../../../contract/index.ts'
import { limiter } from '../../http/limiter.ts'
import { HttpError, type AuthUser } from '../../http/router.ts'
import type { JellyfinClient } from '../../jellyfin/client.ts'
import { buildWrapped, parsePeriod, type PlayedDto } from './build.ts'

const PAGE = 500
/** Per person: enough for years of watching, and bounded so a huge history is still quick. */
const MAX_TITLES = 6000
const MAX_PEOPLE = 25
const KEEP_MS = 10 * 60_000
const ASK_LIMIT = { count: 20, windowMs: 60_000 }

export interface WrappedService {
  get(user: AuthUser, period: string, scope: 'me' | 'household'): Promise<Wrapped>
}

type Query = Record<string, string | number | boolean | string[] | undefined>

export function createWrappedService(jellyfin: JellyfinClient, now: () => number = Date.now): WrappedService {
  const kept = new Map<string, { value: Wrapped; expires: number }>()
  const asked = limiter(ASK_LIMIT, now)
  const running = new Map<string, Promise<Wrapped>>()

  /**
   * The titles a person played, the latest first, as far back as the period starts (the list is in order of last play, so reading
   * stops at the first title older than the period). `ask` is the call to make (the person's own token, or the container's key).
   */
  async function played(ask: (query: Query) => Promise<{ Items?: PlayedDto[] }>, userId: string, from: number): Promise<{ titles: PlayedDto[]; truncated: boolean }> {
    const titles: PlayedDto[] = []
    for (let start = 0; start < MAX_TITLES; start += PAGE) {
      const page = await ask({
        userId,
        recursive: true,
        includeItemTypes: ['Movie', 'Episode'],
        filters: ['IsPlayed'],
        sortBy: 'DatePlayed',
        sortOrder: 'Descending',
        fields: ['Genres'],
        enableUserData: true,
        enableImages: false,
        startIndex: start,
        limit: PAGE,
      })
      const got = page.Items ?? []
      titles.push(...got)
      const last = got.at(-1)?.UserData?.LastPlayedDate
      const oldest = last ? Date.parse(last) : NaN
      if (got.length < PAGE || (Number.isFinite(oldest) && oldest < from)) return { titles, truncated: false }
    }
    return { titles, truncated: true }
  }

  async function compute(user: AuthUser, period: string, scope: 'me' | 'household', from: number): Promise<Wrapped> {
    let value: Wrapped | null
    if (scope === 'me') {
      const mine = await played((q) => jellyfin.get(`/Items`, user.token, q), user.id, from)
      value = buildWrapped(mine.titles, period, 'me', mine.truncated)
    } else {
      if (!jellyfin.hasServiceKey) throw new HttpError(409, 'Seeing everybody together needs a Jellyfin API key (JELLYFIN_API_KEY) in the modules container.')
      const users = await jellyfin.getAsService<Array<{ Id?: string; Name?: string }>>('/Users')
      const everyone = users.filter((u): u is { Id: string; Name: string } => !!u.Id && !!u.Name).slice(0, MAX_PEOPLE)
      const all: PlayedDto[] = []
      const people: NonNullable<Wrapped['people']> = []
      let truncated = false
      for (const person of everyone) {
        const theirs = await played((q) => jellyfin.getAsService(`/Items`, q), person.Id, from)
        truncated ||= theirs.truncated
        const own = buildWrapped(theirs.titles, period, 'me', theirs.truncated)
        if (own && own.movies + own.episodes > 0) people.push({ name: person.Name, titles: own.movies + own.episodes, hours: own.hours })
        all.push(...theirs.titles)
      }
      people.sort((a, b) => b.hours - a.hours || a.name.localeCompare(b.name))
      value = buildWrapped(all, period, 'household', truncated, people)
    }
    if (!value) throw new HttpError(400, 'That period is not valid.')
    return value
  }

  return {
    async get(user, period, scope) {
      const range = parsePeriod(period)
      if (!range) throw new HttpError(400, 'The period must be a year such as 2026, or a month such as 2026-11.')
      if (scope === 'household' && !user.isAdmin) throw new HttpError(403, 'Only an administrator can see everybody’s together.')
      const key = `${scope === 'me' ? user.id : 'household'}|${period}`
      const hit = kept.get(key)
      if (hit && hit.expires > now()) return hit.value
      asked(user.id)
      // The same question asked again while it is being read waits for that one.
      const going = running.get(key)
      if (going) return going
      const job = compute(user, period, scope, range.from)
        .then((value) => {
          kept.delete(key)
          while (kept.size >= 200) kept.delete(kept.keys().next().value as string)
          kept.set(key, { value, expires: now() + KEEP_MS })
          return value
        })
        .finally(() => running.delete(key))
      running.set(key, job)
      return job
    },
  }
}
