import { expect, test, type Page } from '@playwright/test'
import type { MockServer } from '../test/mock/mockJellyfin'
import { signIn, startMock } from './helpers'

/** The equalizer and the volume leveling of the music, in real Chrome against the mock server (its songs are a steady tone, 6 dB over target). */
let mock: MockServer
test.afterEach(async () => {
  await mock?.close()
})

const audio = (page: Page) => page.getByTestId('music-audio')
const tabs = (page: Page) => page.getByRole('navigation', { name: 'Sections' })
const stored = (page: Page) => page.evaluate(() => JSON.parse(localStorage.getItem('jellyflix.player') ?? '{}'))

async function playASong(page: Page) {
  await tabs(page).getByRole('button', { name: 'Music' }).click()
  await page.getByRole('region', { name: 'Recently added' }).getByRole('button', { name: 'Open album Album 001-1' }).click()
  await page.getByRole('button', { name: /^Play Song 1\.1 by/ }).click()
  await page.waitForFunction(() => {
    const a = document.querySelector<HTMLAudioElement>('[data-testid=music-audio]')
    return !!a && !a.paused && a.currentTime > 0.5 && a.readyState >= 3
  })
}

async function openPlaybackSettings(page: Page) {
  await page.evaluate(() => (location.hash = '#/settings'))
  await page.getByRole('tab', { name: 'Playback' }).click()
}

test('equalizer: a preset sends the sound through the audio graph, the song plays on, and the choice is remembered', async ({ page }) => {
  mock = await startMock({ movieCount: 3, musicArtists: 3 })
  await signIn(page, mock)
  await playASong(page)
  await expect(audio(page)).not.toHaveAttribute('crossorigin', 'anonymous') // nothing needs the graph yet

  await openPlaybackSettings(page)
  await page.getByRole('combobox', { name: 'Equalizer' }).selectOption('bass')
  expect((await stored(page)).eqPreset).toBe('bass')

  // The song is loaded again so its sound can go through the filters; it plays on and is not silent.
  await expect(audio(page)).toHaveAttribute('crossorigin', 'anonymous', { timeout: 15_000 })
  await expect.poll(() => audio(page).evaluate((a: HTMLAudioElement) => !a.paused && a.currentTime > 0.3 && a.volume > 0)).toBe(true)

  // Moving one band makes the preset a custom one that keeps the others.
  await page.getByRole('slider', { name: 'Gain at 1 kHz' }).fill('4')
  const saved = await stored(page)
  expect(saved.eqPreset).toBe('custom')
  expect(saved.eqCustom[5]).toBe(4)
  expect(saved.eqCustom[0]).toBe(6) // the bass boost's own first band

  await page.reload()
  await openPlaybackSettings(page)
  await expect(page.getByRole('combobox', { name: 'Equalizer' })).toHaveValue('custom')
  await expect(page.getByRole('slider', { name: 'Gain at 1 kHz' })).toHaveValue('4')
})

test('volume leveling: a song the server measured as loud is turned down, and it comes back when switched off', async ({ page }) => {
  mock = await startMock({ movieCount: 3, musicArtists: 3 })
  await signIn(page, mock)
  await playASong(page)
  const volume = () => audio(page).evaluate((a: HTMLAudioElement) => a.volume)
  expect(await volume()).toBeCloseTo(1, 2)

  await openPlaybackSettings(page)
  await page.getByRole('switch', { name: 'Even out the volume of songs' }).check()
  await expect.poll(volume).toBeCloseTo(0.501, 2) // -6 dB

  await page.getByRole('switch', { name: 'Even out the volume of songs' }).uncheck()
  await expect.poll(volume).toBeCloseTo(1, 2)
})
