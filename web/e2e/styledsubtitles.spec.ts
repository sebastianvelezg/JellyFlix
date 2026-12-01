import { expect, test, type Page } from '@playwright/test'
import type { MockServer } from '../test/mock/mockJellyfin'
import { openSettings, signIn, startMock, waitPlaying } from './helpers'

/**
 * Styled (.ass) subtitles in real Chrome against the mock server, whose styled track is one red line near the top of the picture.
 * Proves that the original script is asked for and drawn by the renderer (not converted), and that the converted text is the
 * way out when the renderer or the script is not available.
 */
let mock: MockServer
test.afterEach(async () => {
  await mock?.close()
})

/** How many clearly red pixels the picture has now (the line of the styled track is pure red; the test video has none). */
async function redPixels(page: Page): Promise<number> {
  const shot = (await page.screenshot()).toString('base64')
  return page.evaluate(async (b64) => {
    const img = new Image()
    img.src = `data:image/png;base64,${b64}`
    await img.decode()
    const canvas = document.createElement('canvas')
    canvas.width = img.width
    canvas.height = img.height
    const ctx = canvas.getContext('2d') as CanvasRenderingContext2D
    ctx.drawImage(img, 0, 0)
    const { data } = ctx.getImageData(0, 0, img.width, img.height)
    let count = 0
    for (let i = 0; i < data.length; i += 4) if ((data[i] as number) > 200 && (data[i + 1] as number) < 50 && (data[i + 2] as number) < 50) count += 1
    return count
  }, shot)
}

async function chooseJapanese(page: Page) {
  await page.goto('/#/play/m0001')
  await waitPlaying(page)
  const settings = await openSettings(page, 'Subtitles')
  await settings.getByLabel(/Japanese/).check()
  await page.keyboard.press('Escape')
}

test('a styled track is asked for as it is and drawn with its own colour', async ({ page }) => {
  mock = await startMock({ movieCount: 3, styledSubtitle: true })
  await signIn(page, mock)
  const before = await redPixels(page)
  await chooseJapanese(page)
  await expect.poll(() => redPixels(page), { timeout: 20_000 }).toBeGreaterThan(before + 300)
  expect(mock.requests.some((r) => /Subtitles\/10\/Stream\.ass$/.test(r.path))).toBe(true)
  expect(mock.requests.some((r) => /Subtitles\/10\/Stream\.vtt$/.test(r.path))).toBe(false)
  await expect(page.getByTestId('subtitles')).toBeEmpty()
})

test('when the server will not give the script as it is, the converted text is shown instead', async ({ page }) => {
  mock = await startMock({ movieCount: 3, styledSubtitle: 'plain-only' })
  await signIn(page, mock)
  await chooseJapanese(page)
  await expect(page.getByTestId('subtitles')).toContainText('Mock subtitle line')
})

test('with "Keep the style" turned off, a styled track looks like any other', async ({ page }) => {
  mock = await startMock({ movieCount: 3, styledSubtitle: true })
  await signIn(page, mock)
  await page.evaluate(() => {
    const key = Object.keys(localStorage).find((k) => k.startsWith('jellyflix.player')) ?? 'jellyflix.player'
    localStorage.setItem(key, JSON.stringify({ ...JSON.parse(localStorage.getItem(key) ?? '{}'), styledSubtitles: false }))
  })
  await chooseJapanese(page)
  await expect(page.getByTestId('subtitles')).toContainText('Mock subtitle line')
  expect(mock.requests.some((r) => /Subtitles\/10\/Stream\.ass$/.test(r.path))).toBe(false)
})
