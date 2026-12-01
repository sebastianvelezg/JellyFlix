import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { HttpError } from '../src/http/router.ts'
import type { LibraryHealth } from '../../contract/index.ts'
import type { JellyfinClient } from '../src/jellyfin/client.ts'
import { convertReason, duplicates, languageCodes, likelyConverted, missingEpisodes, noPoster, noSubtitles, type HealthDto } from '../src/modules/health/analyze.ts'
import { createHealthService } from '../src/modules/health/service.ts'

const video = (codec: string, bitDepth = 8) => ({ Type: 'Video', Codec: codec, BitDepth: bitDepth })
const audio = (codec: string) => ({ Type: 'Audio', Codec: codec })
const sub = (language: string) => ({ Type: 'Subtitle', Language: language })

describe('what the library health looks for', () => {
  it('knows the codes of a language and refuses what is not one', () => {
    assert.deepEqual(languageCodes('es'), ['spa'])
    assert.deepEqual(languageCodes('fre'), ['fra', 'fre'])
    assert.deepEqual(languageCodes('jpn'), ['jpn'])
    assert.equal(languageCodes('español'), null)
    assert.equal(languageCodes('1'), null)
  })

  it('finds titles with no cover', () => {
    const found = noPoster([
      { Id: 'a', Name: 'With', Type: 'Movie', ImageTags: { Primary: 'x' } },
      { Id: 'b', Name: 'Without', Type: 'Movie', ProductionYear: 2001, ImageTags: {} },
      { Id: 'c', Name: 'Show', Type: 'Series' },
    ])
    assert.equal(found.count, 2)
    assert.deepEqual(found.samples.map((s) => [s.id, s.kind]), [['c', 'Series'], ['b', 'Movie']])
  })

  it('finds the same title twice by TMDb id, or by name and year, and not a remake', () => {
    const found = duplicates([
      { Id: '1', Name: 'Heat', Type: 'Movie', ProductionYear: 1995, ProviderIds: { Tmdb: '949' } },
      { Id: '2', Name: 'Heat (1080p)', Type: 'Movie', ProductionYear: 1995, ProviderIds: { Tmdb: '949' } },
      { Id: '3', Name: 'Alien', Type: 'Movie', ProductionYear: 1979 },
      { Id: '4', Name: 'alien', Type: 'Movie', ProductionYear: 1979 },
      { Id: '5', Name: 'Dune', Type: 'Movie', ProductionYear: 1984 },
      { Id: '6', Name: 'Dune', Type: 'Movie', ProductionYear: 2021 },
      { Id: '7', Name: 'Heat', Type: 'Series', ProviderIds: { Tmdb: '949' } },
    ])
    assert.equal(found.count, 2)
    assert.ok(found.samples.every((s) => s.detail === '2 copies'))
  })

  it('counts missing episodes per series', () => {
    const found = missingEpisodes([
      { SeriesId: 's1', SeriesName: 'Show' },
      { SeriesId: 's1', SeriesName: 'Show' },
      { SeriesId: 's2', SeriesName: 'Other' },
      { Name: 'no series' },
    ])
    assert.equal(found.count, 2)
    assert.equal(found.samples.find((s) => s.id === 's1')?.detail, '2 episodes missing')
    assert.equal(found.samples.find((s) => s.id === 's2')?.detail, '1 episode missing')
  })

  it('lists a movie without a subtitle in the language, and a series once with how many episodes', () => {
    const files: HealthDto[] = [
      { Id: 'm1', Name: 'Has', Type: 'Movie', MediaStreams: [video('h264'), sub('spa')] },
      { Id: 'm2', Name: 'Lacks', Type: 'Movie', MediaStreams: [video('h264'), sub('eng')] },
      { Id: 'm3', Name: 'Music', Type: 'Movie', MediaStreams: [audio('aac')] },
      { Id: 'e1', Name: 'E1', Type: 'Episode', SeriesId: 's', SeriesName: 'Show', MediaStreams: [video('h264')] },
      { Id: 'e2', Name: 'E2', Type: 'Episode', SeriesId: 's', SeriesName: 'Show', MediaStreams: [video('h264'), sub('spa')] },
      { Id: 'e3', Name: 'E3', Type: 'Episode', SeriesId: 's', SeriesName: 'Show', MediaStreams: [video('h264')] },
    ]
    const found = noSubtitles(files, ['spa'])
    assert.equal(found.count, 2)
    assert.deepEqual(found.samples.map((s) => [s.id, s.detail]), [['m2', undefined], ['s', '2 episodes']])
  })

  it('guesses which files most players would convert, and why', () => {
    assert.equal(convertReason([video('h264'), audio('aac')]), null)
    assert.equal(convertReason([video('hevc', 10), audio('eac3')]), null)
    assert.equal(convertReason([video('mpeg4'), audio('aac')]), 'MPEG4 video')
    assert.equal(convertReason([video('h264', 10)]), '10-bit H.264 video')
    assert.equal(convertReason([video('h264'), audio('truehd')]), 'TRUEHD audio')
    assert.equal(convertReason([audio('flac')]), null)
    const found = likelyConverted([
      { Id: 'm', Name: 'Old', Type: 'Movie', MediaStreams: [video('mpeg2video')] },
      { Id: 'e1', Name: 'E1', Type: 'Episode', SeriesId: 's', SeriesName: 'Show', MediaStreams: [video('h264'), audio('dts')] },
      { Id: 'e2', Name: 'E2', Type: 'Episode', SeriesId: 's', SeriesName: 'Show', MediaStreams: [video('h264'), audio('dts')] },
    ])
    assert.equal(found.count, 2)
    assert.equal(found.samples.find((s) => s.id === 's')?.detail, 'DTS audio (2 episodes)')
  })
})

describe('the library health scan', () => {
  const admin = { id: 'u-admin', name: 'Ana', isAdmin: true, token: 'tok-admin' }
  const reader = { id: 'u-ben', name: 'Ben', isAdmin: false, token: 'tok-ben' }

  function library(items: HealthDto[]) {
    const asked: Array<Record<string, unknown>> = []
    const client = {
      hasServiceKey: false,
      getAsService: () => Promise.reject(new Error('not used')),
      post: () => Promise.reject(new Error('not used')),
      get: async <T>(_path: string, _token: string, query?: Record<string, unknown>): Promise<T> => {
        asked.push(query ?? {})
        const types = (query?.includeItemTypes ?? []) as string[]
        const list = items.filter((i) => types.includes(i.Type ?? '') && (query?.isMissing ? i.Name === 'missing' : i.Name !== 'missing'))
        const start = Number(query?.startIndex ?? 0)
        const limit = Number(query?.limit ?? 100)
        return { Items: list.slice(start, start + limit), TotalRecordCount: list.length } as T
      },
    } as unknown as JellyfinClient
    return { client, asked }
  }

  /** The scan is made behind the answer: the first ask says "scanning", and asking again gives the result when it is done. */
  async function done(service: ReturnType<typeof createHealthService>, language: string): Promise<LibraryHealth> {
    for (let i = 0; i < 200; i += 1) {
      const answer = await service.scan(admin, language)
      if (!('scanning' in answer)) return answer
      await new Promise((resolve) => setTimeout(resolve, 5))
    }
    throw new Error('the scan did not finish')
  }

  it('is for administrators, needs a real language and remembers a scan for a while', async () => {
    const { client, asked } = library([{ Id: 'a', Name: 'A', Type: 'Movie', MediaStreams: [video('h264')] }])
    const service = createHealthService(client, () => 1000)
    await assert.rejects(service.scan(reader, 'eng'), (e) => e instanceof HttpError && e.status === 403)
    await assert.rejects(service.scan(admin, 'xx1'), (e) => e instanceof HttpError && e.status === 400)
    assert.deepEqual(await service.scan(admin, 'es'), { scanning: true, scanned: 0 }, 'the first ask starts it and does not wait')
    const first = await done(service, 'es')
    assert.equal(first.language, 'spa')
    assert.equal(first.generatedAt, 1000)
    assert.deepEqual(first.checks.map((c) => c.id), ['noPoster', 'noSubtitles', 'duplicates', 'missingEpisodes', 'likelyConverted'])
    const calls = asked.length
    await service.scan(admin, 'spa')
    assert.equal(asked.length, calls, 'the second scan is from memory')
    for (const q of asked) assert.equal(q.userId, 'u-admin')
  })

  it('reads in pages, and says when the library was bigger than a scan reads', async () => {
    const many = Array.from({ length: 1200 }, (_, i) => ({ Id: `m${i}`, Name: `Movie ${i}`, Type: 'Movie', ImageTags: { Primary: 'x' } }) as HealthDto)
    const { client, asked } = library(many)
    const scan = await done(createHealthService(client), 'eng')
    assert.equal(scan.truncated, false)
    assert.ok(asked.some((q) => q.startIndex === 500))
    assert.equal(scan.checks.find((c) => c.id === 'noPoster')?.count, 0)
  })

  it('says how far a scan is while it runs, and tells a failure once', async () => {
    let release: () => void = () => undefined
    const gate = new Promise<void>((resolve) => {
      release = resolve
    })
    const slow = { hasServiceKey: false, getAsService: () => Promise.reject(new Error('x')), post: () => Promise.reject(new Error('x')), get: async () => { await gate; return { Items: [], TotalRecordCount: 0 } } } as unknown as JellyfinClient
    const service = createHealthService(slow)
    await service.scan(admin, 'eng')
    const during = await service.scan(admin, 'eng')
    assert.ok('scanning' in during)
    release()
    assert.ok(!('scanning' in (await done(service, 'eng'))))
    const broken = { hasServiceKey: false, getAsService: () => Promise.reject(new Error('x')), post: () => Promise.reject(new Error('x')), get: async () => { throw new HttpError(502, 'Jellyfin did not answer.') } } as unknown as JellyfinClient
    const failing = createHealthService(broken)
    await failing.scan(admin, 'eng')
    await new Promise((resolve) => setTimeout(resolve, 20))
    await assert.rejects(failing.scan(admin, 'eng'), /did not answer/)
  })
})
