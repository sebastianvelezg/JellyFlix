import type { Wrapped, WrappedRank } from '../../../../contract/index.ts'

/** What Jellyfin says about a title somebody has played (only what is used). */
export interface PlayedDto {
  Id?: string
  Name?: string
  Type?: string
  SeriesId?: string
  SeriesName?: string
  RunTimeTicks?: number
  Genres?: string[]
  UserData?: { LastPlayedDate?: string; PlayCount?: number }
}

const TICKS_PER_HOUR = 10_000_000 * 3600
const TOP = 5

/** "2026" (a year) or "2026-11" (a month), else null. */
export function parsePeriod(text: string): { kind: 'year' | 'month'; from: number; to: number; year: number } | null {
  const year = /^(\d{4})$/.exec(text)
  if (year) {
    const y = Number(year[1])
    if (y < 2000 || y > 2100) return null
    return { kind: 'year', from: Date.UTC(y, 0, 1), to: Date.UTC(y + 1, 0, 1), year: y }
  }
  const month = /^(\d{4})-(0[1-9]|1[0-2])$/.exec(text)
  if (month) {
    const y = Number(month[1])
    const m = Number(month[2])
    if (y < 2000 || y > 2100) return null
    return { kind: 'month', from: Date.UTC(y, m - 1, 1), to: Date.UTC(y, m, 1), year: y }
  }
  return null
}

const top = (counts: Map<string, { count: number; id?: string }>): WrappedRank[] =>
  [...counts.entries()]
    .map(([name, v]) => ({ name, count: v.count, ...(v.id ? { id: v.id } : {}) }))
    .sort((a, b) => b.count - a.count || a.name.localeCompare(b.name))
    .slice(0, TOP)

/** When a title was last played (ms since the epoch), or null. */
const playedAt = (dto: PlayedDto): number | null => {
  const t = dto.UserData?.LastPlayedDate ? Date.parse(dto.UserData.LastPlayedDate) : NaN
  return Number.isFinite(t) ? t : null
}

/** Pure: the figures of a period from the titles somebody (or everybody) played. Only titles last played inside the period count. */
export function buildWrapped(titles: readonly PlayedDto[], period: string, scope: 'me' | 'household', truncated: boolean, people?: Wrapped['people']): Wrapped | null {
  const range = parsePeriod(period)
  if (!range) return null
  const genres = new Map<string, { count: number }>()
  const series = new Map<string, { count: number; id?: string }>()
  const movies = new Map<string, { count: number; id?: string }>()
  const perMonth = new Array<number>(12).fill(0)
  let movieCount = 0
  let episodeCount = 0
  let ticks = 0
  for (const t of titles) {
    const at = playedAt(t)
    if (at === null || at < range.from || at >= range.to) continue
    if (t.Type === 'Movie') {
      movieCount += 1
      const plays = Math.max(1, t.UserData?.PlayCount ?? 1)
      if (t.Name) movies.set(t.Name, { count: (movies.get(t.Name)?.count ?? 0) + plays, ...(t.Id ? { id: t.Id } : {}) })
    } else if (t.Type === 'Episode') {
      episodeCount += 1
      if (t.SeriesName) series.set(t.SeriesName, { count: (series.get(t.SeriesName)?.count ?? 0) + 1, ...(t.SeriesId ? { id: t.SeriesId } : {}) })
    } else continue
    ticks += t.RunTimeTicks ?? 0
    perMonth[new Date(at).getUTCMonth()]! += 1
    for (const g of t.Genres ?? []) if (g) genres.set(g, { count: (genres.get(g)?.count ?? 0) + 1 })
  }
  return {
    period,
    scope,
    movies: movieCount,
    episodes: episodeCount,
    hours: Math.round((ticks / TICKS_PER_HOUR) * 10) / 10,
    topGenres: top(genres),
    topSeries: top(series),
    topMovies: top(movies),
    ...(range.kind === 'year' ? { months: perMonth.map((count, i) => ({ month: `${range.year}-${String(i + 1).padStart(2, '0')}`, count })) } : {}),
    ...(people ? { people } : {}),
    truncated,
  }
}
