import type { HealthCheck, HealthCheckId, HealthIssue } from '../../../../contract/index.ts'

/** What Jellyfin says about a stream of a file (only what is used). */
export interface StreamDto {
  Type?: string
  Codec?: string
  Language?: string
  BitDepth?: number
}

/** What Jellyfin says about an item (only what is used). */
export interface HealthDto {
  Id?: string
  Name?: string
  Type?: string
  ProductionYear?: number
  ImageTags?: Record<string, string>
  ProviderIds?: Record<string, string>
  SeriesId?: string
  SeriesName?: string
  MediaStreams?: StreamDto[]
}

/** How many examples of each problem are listed (the count is of all of them). */
export const SAMPLES = 30

/** The codes Jellyfin may use for a language, from the two letters the app uses. */
const LANGUAGE_CODES: Record<string, string[]> = {
  en: ['eng'],
  es: ['spa'],
  pt: ['por'],
  fr: ['fra', 'fre'],
  de: ['deu', 'ger'],
  it: ['ita'],
}

/** The ISO 639-2 codes that count as a language ("spa", or "es"), or null when it is not one the module knows how to check. */
export function languageCodes(language: string): string[] | null {
  const key = language.toLowerCase()
  if (LANGUAGE_CODES[key]) return LANGUAGE_CODES[key]!
  for (const codes of Object.values(LANGUAGE_CODES)) if (codes.includes(key)) return codes
  return /^[a-z]{3}$/.test(key) ? [key] : null
}

const PLAYS_ANYWHERE_VIDEO = new Set(['h264', 'hevc', 'h265', 'vp9', 'av1'])
const HARD_AUDIO = new Set(['dts', 'truehd', 'dca', 'mlp'])

/** Why most players could not play the file as it is, or null when they could. A guess from the codecs. */
export function convertReason(streams: StreamDto[] | undefined): string | null {
  const video = streams?.find((s) => s.Type === 'Video')
  if (!video) return null
  const codec = (video.Codec ?? '').toLowerCase()
  if (codec && !PLAYS_ANYWHERE_VIDEO.has(codec)) return `${codec.toUpperCase()} video`
  if (codec === 'h264' && (video.BitDepth ?? 8) > 8) return '10-bit H.264 video'
  const audio = streams?.find((s) => s.Type === 'Audio')
  const sound = (audio?.Codec ?? '').toLowerCase()
  if (HARD_AUDIO.has(sound)) return `${sound.toUpperCase()} audio`
  return null
}

const hasSubtitleIn = (streams: StreamDto[] | undefined, codes: string[]): boolean =>
  (streams ?? []).some((s) => s.Type === 'Subtitle' && codes.includes((s.Language ?? '').toLowerCase()))

const hasVideo = (streams: StreamDto[] | undefined): boolean => (streams ?? []).some((s) => s.Type === 'Video')

const byName = (a: HealthIssue, b: HealthIssue): number => a.name.localeCompare(b.name)

const check = (id: HealthCheckId, issues: HealthIssue[]): HealthCheck => ({ id, count: issues.length, samples: [...issues].sort(byName).slice(0, SAMPLES) })

const issue = (dto: HealthDto, kind: 'Movie' | 'Series', detail?: string): HealthIssue | null =>
  dto.Id && dto.Name ? { id: dto.Id, name: dto.Name, ...(dto.ProductionYear ? { year: dto.ProductionYear } : {}), kind, ...(detail ? { detail } : {}) } : null

const kindOf = (dto: HealthDto): 'Movie' | 'Series' => (dto.Type === 'Series' ? 'Series' : 'Movie')

/** Movies and series with no cover. */
export function noPoster(titles: readonly HealthDto[]): HealthCheck {
  return check('noPoster', titles.flatMap((t) => (!t.ImageTags?.Primary ? [issue(t, kindOf(t))].filter((x) => x !== null) : [])))
}

/** The same movie or series twice: by TMDb id when there is one, else by name and year. One entry per group, saying how many copies. */
export function duplicates(titles: readonly HealthDto[]): HealthCheck {
  const groups = new Map<string, HealthDto[]>()
  for (const t of titles) {
    if (!t.Id || !t.Name) continue
    const tmdb = t.ProviderIds?.Tmdb ?? t.ProviderIds?.tmdb
    const key = `${kindOf(t)}:${tmdb ? `tmdb:${tmdb}` : `name:${t.Name.trim().toLowerCase()}:${t.ProductionYear ?? ''}`}`
    groups.set(key, [...(groups.get(key) ?? []), t])
  }
  const out: HealthIssue[] = []
  for (const group of groups.values()) {
    if (group.length < 2) continue
    const first = issue(group[0]!, kindOf(group[0]!), `${group.length} copies`)
    if (first) out.push(first)
  }
  return check('duplicates', out)
}

/** Per series: how many episodes Jellyfin lists as missing. */
export function missingEpisodes(missing: readonly HealthDto[]): HealthCheck {
  const bySeries = new Map<string, { name: string; count: number }>()
  for (const e of missing) {
    if (!e.SeriesId || !e.SeriesName) continue
    const seen = bySeries.get(e.SeriesId)
    if (seen) seen.count += 1
    else bySeries.set(e.SeriesId, { name: e.SeriesName, count: 1 })
  }
  return check(
    'missingEpisodes',
    [...bySeries.entries()].map(([id, v]) => ({ id, name: v.name, kind: 'Series' as const, detail: `${v.count} ${v.count === 1 ? 'episode' : 'episodes'} missing` })),
  )
}

/**
 * Movies and episodes with a video and no subtitle in the language. A movie is listed itself; a series once, when any of its episodes
 * lacks it (with how many do).
 */
export function noSubtitles(files: readonly HealthDto[], codes: string[]): HealthCheck {
  const out: HealthIssue[] = []
  const series = new Map<string, { name: string; count: number }>()
  for (const f of files) {
    if (!hasVideo(f.MediaStreams) || hasSubtitleIn(f.MediaStreams, codes)) continue
    if (f.Type === 'Episode') {
      if (!f.SeriesId || !f.SeriesName) continue
      const seen = series.get(f.SeriesId)
      if (seen) seen.count += 1
      else series.set(f.SeriesId, { name: f.SeriesName, count: 1 })
    } else {
      const one = issue(f, 'Movie')
      if (one) out.push(one)
    }
  }
  for (const [id, v] of series) out.push({ id, name: v.name, kind: 'Series', detail: `${v.count} ${v.count === 1 ? 'episode' : 'episodes'}` })
  return check('noSubtitles', out)
}

/** Movies and episodes that most players would convert. A series is listed once, with why (the commonest reason) and how many episodes. */
export function likelyConverted(files: readonly HealthDto[]): HealthCheck {
  const out: HealthIssue[] = []
  const series = new Map<string, { name: string; reasons: Map<string, number>; count: number }>()
  for (const f of files) {
    const why = convertReason(f.MediaStreams)
    if (!why) continue
    if (f.Type === 'Episode') {
      if (!f.SeriesId || !f.SeriesName) continue
      const entry = series.get(f.SeriesId) ?? { name: f.SeriesName, reasons: new Map<string, number>(), count: 0 }
      entry.count += 1
      entry.reasons.set(why, (entry.reasons.get(why) ?? 0) + 1)
      series.set(f.SeriesId, entry)
    } else {
      const one = issue(f, 'Movie', why)
      if (one) out.push(one)
    }
  }
  for (const [id, v] of series) {
    const top = [...v.reasons.entries()].sort((a, b) => b[1] - a[1])[0]?.[0] ?? ''
    out.push({ id, name: v.name, kind: 'Series', detail: `${top} (${v.count} ${v.count === 1 ? 'episode' : 'episodes'})` })
  }
  return check('likelyConverted', out)
}
