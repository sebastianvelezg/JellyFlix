import { expect, test } from '@playwright/test'
import type { MockServer } from '../test/mock/mockJellyfin'
import { signIn, startMock } from './helpers'

/**
 * How much the first screen costs, against the production build and the mock server. The size budget (`npm run size`) says how big the files
 * are; this says how many are asked for before the home page shows and how long it takes, so a change that makes the app wait on a long chain of
 * downloads, or on something it does not need yet, fails here. The time budget is wide on purpose (a shared CI runner is slow and noisy); the
 * counts are exact.
 */
let mock: MockServer
test.afterEach(async () => {
  await mock?.close()
})

test('the home page shows with few downloads and without waiting for what is not needed yet', async ({ page }) => {
  mock = await startMock({ movieCount: 12, seriesCount: 3, musicArtists: 2, collections: 3 })
  await signIn(page, mock, { start: '/' })
  await page.goto('about:blank')

  const scripts: string[] = []
  page.on('request', (request) => {
    if (request.resourceType() === 'script') scripts.push(new URL(request.url()).pathname.split('/').pop() ?? '')
  })
  const started = Date.now()
  await page.goto('/')
  await expect(page.getByRole('region', { name: 'Latest movies' })).toBeVisible()
  const shown = Date.now() - started
  const before = [...scripts]

  // What the first screen needs, not what the browser fetches at its leisure afterwards.
  const heavy = ['hls', 'pdf', 'jassub', 'worker-']
  expect(before.filter((name) => heavy.some((h) => name.startsWith(h))), before.join(', ')).toEqual([])
  expect(before.length, `scripts asked for before the home page: ${before.join(', ')}`).toBeLessThanOrEqual(34)
  console.log(`home page shown after ${shown} ms, ${before.length} scripts`)
  expect(shown).toBeLessThan(8_000)
})
