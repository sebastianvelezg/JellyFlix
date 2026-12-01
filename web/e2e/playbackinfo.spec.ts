import { expect, test } from '@playwright/test'
import type { MockServer } from '../test/mock/mockJellyfin'
import { player, signIn, startMock, waitPlaying } from './helpers'

/** The playback info panel (key I), in real Chrome against the mock server. */
let mock: MockServer
test.afterEach(async () => {
  await mock?.close()
})

test('the I key shows how the file is delivered, and hides it again', async ({ page }) => {
  mock = await startMock({ movieCount: 3 })
  await signIn(page, mock)
  await page.goto('/#/play/m0001')
  await waitPlaying(page)
  await player(page).focus()
  await expect(page.getByTestId('playback-info')).toHaveCount(0)
  await page.keyboard.press('i')
  const panel = page.getByTestId('playback-info')
  await expect(panel).toContainText('Plays as it is')
  await expect(panel).toContainText('Original file')
  await expect(panel).toContainText('Buffered')
  await page.keyboard.press('i')
  await expect(panel).toHaveCount(0)
})
